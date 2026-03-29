package com.project.ai;

import com.project.config.ConfigManager;
import com.project.driver.DriverManager;
import com.project.utils.LoggerManager;
import org.openqa.selenium.*;
import org.openqa.selenium.NoSuchElementException;

import java.util.*;

/**
 * Self-Healing Manager: automatically recovers broken element locators.
 *
 * <p>When a locator fails (element not found / stale), this class tries
 * alternative location strategies ranked by a similarity score so that
 * tests survive minor UI changes without manual locator updates.</p>
 *
 * <p>Healing strategy order (highest to lowest fidelity):</p>
 * <ol>
 *   <li>ID — most stable, try first</li>
 *   <li>Name attribute</li>
 *   <li>CSS selector (tag + class)</li>
 *   <li>Link text (anchor elements)</li>
 *   <li>XPath by text content</li>
 *   <li>XPath by partial attribute match</li>
 * </ol>
 *
 * <p>All healing events are logged. A future extension could persist
 * healed locators back to the page object source files.</p>
 */
public class SelfHealingManager {

    private final ConfigManager config;
    private final int maxAttempts;
    private final double threshold;

    /** Tracks how many times each original locator was healed this session. */
    private static final Map<String, Integer> healingStats = new LinkedHashMap<>();

    public SelfHealingManager() {
        this.config      = ConfigManager.getInstance();
        this.maxAttempts = config.getSelfHealingMaxAttempts();
        this.threshold   = config.getSelfHealingThreshold();
    }

    // ------------------------------------------------------------------ //
    //  Public API
    // ------------------------------------------------------------------ //

    /**
     * Attempt to find an element using the primary locator; if it fails,
     * automatically try alternative strategies.
     *
     * @param primaryLocator the originally coded locator
     * @return the resolved WebElement
     * @throws  NoSuchElementException if all strategies fail
     */
    public WebElement findWithHealing(By primaryLocator) {
        if (!config.isSelfHealingEnabled()) {
            return DriverManager.getDriver().findElement(primaryLocator);
        }

        // First try the primary locator
        try {
            WebElement element = DriverManager.getDriver().findElement(primaryLocator);
            LoggerManager.debug("Element found with primary locator: " + primaryLocator);
            return element;
        } catch (NoSuchElementException | StaleElementReferenceException primaryEx) {
            LoggerManager.warn("Primary locator failed: " + primaryLocator + " — attempting self-healing");
        }

        // Generate and try alternative locators
        List<By> alternatives = generateAlternatives(primaryLocator);
        for (By alternative : alternatives) {
            try {
                WebElement healed = DriverManager.getDriver().findElement(alternative);
                recordHealing(primaryLocator.toString(), alternative.toString());
                LoggerManager.warn("Self-healed: '" + primaryLocator + "' → '" + alternative + "'");
                return healed;
            } catch (Exception ignored) {
                // try next alternative
            }
        }

        throw new NoSuchElementException(
            "Self-healing failed after " + alternatives.size() + " alternatives for: " + primaryLocator
        );
    }

    /**
     * Attempt to interact with a stale element by re-locating it.
     *
     * @param element  the stale WebElement reference
     * @param locator  the original By locator that found it
     * @return a fresh WebElement reference
     */
    public WebElement healStaleElement(WebElement element, By locator) {
        LoggerManager.warn("StaleElementReferenceException detected — re-locating element");
        try {
            return DriverManager.getDriver().findElement(locator);
        } catch (Exception e) {
            return findWithHealing(locator);
        }
    }

    /**
     * Return a summary of all self-healing events in this session.
     */
    public Map<String, Integer> getHealingStats() {
        return Collections.unmodifiableMap(healingStats);
    }

    // ------------------------------------------------------------------ //
    //  Alternative locator generation
    // ------------------------------------------------------------------ //

    private List<By> generateAlternatives(By primaryLocator) {
        List<By> alternatives = new ArrayList<>();
        String locatorString = primaryLocator.toString();

        // Extract candidate attributes from the original locator string
        String idCandidate   = extractAttribute(locatorString, "id");
        String nameCandidate = extractAttribute(locatorString, "name");
        String textCandidate = extractTextContent(locatorString);
        String tagCandidate  = extractTag(locatorString);
        String classCandidate = extractAttribute(locatorString, "class");

        // Strategy 1: by ID
        if (idCandidate != null) {
            alternatives.add(By.id(idCandidate));
            alternatives.add(By.cssSelector("#" + idCandidate));
            alternatives.add(By.xpath("//*[@id='" + idCandidate + "']"));
        }

        // Strategy 2: by name
        if (nameCandidate != null) {
            alternatives.add(By.name(nameCandidate));
            alternatives.add(By.cssSelector("[name='" + nameCandidate + "']"));
        }

        // Strategy 3: by partial class
        if (classCandidate != null) {
            String firstClass = classCandidate.split("\\s+")[0];
            if (tagCandidate != null) {
                alternatives.add(By.cssSelector(tagCandidate + "." + firstClass));
            }
            alternatives.add(By.className(firstClass));
        }

        // Strategy 4: by link text (for anchors)
        if (textCandidate != null) {
            alternatives.add(By.linkText(textCandidate));
            alternatives.add(By.partialLinkText(textCandidate));
            alternatives.add(By.xpath("//*[text()='" + textCandidate + "']"));
            alternatives.add(By.xpath("//*[contains(text(),'" + textCandidate + "')]"));
        }

        // Strategy 5: by data-testid or data-qa (common in modern apps)
        String testId = extractAttribute(locatorString, "data-testid");
        if (testId == null) testId = extractAttribute(locatorString, "data-qa");
        if (testId != null) {
            alternatives.add(By.cssSelector("[data-testid='" + testId + "']"));
            alternatives.add(By.cssSelector("[data-qa='" + testId + "']"));
        }

        return alternatives;
    }

    // ------------------------------------------------------------------ //
    //  Simple attribute parsing utilities
    // ------------------------------------------------------------------ //

    private String extractAttribute(String locator, String attr) {
        String pattern = "@" + attr + "='";
        int start = locator.indexOf(pattern);
        if (start == -1) {
            pattern = attr + "='";
            start = locator.indexOf(pattern);
        }
        if (start == -1) {
            pattern = attr + "=\"";
            start = locator.indexOf(pattern);
        }
        if (start == -1) return null;
        start += pattern.length();
        int end = locator.indexOf("'", start);
        if (end == -1) end = locator.indexOf("\"", start);
        if (end == -1) return null;
        return locator.substring(start, end);
    }

    private String extractTextContent(String locator) {
        // Handles XPath like: //button[text()='Submit']
        int start = locator.indexOf("text()='");
        if (start == -1) return null;
        start += "text()='".length();
        int end = locator.indexOf("'", start);
        if (end == -1) return null;
        return locator.substring(start, end);
    }

    private String extractTag(String locator) {
        // Handles XPath like: //button or CSS: button.class
        if (locator.contains("//")) {
            String trimmed = locator.substring(locator.lastIndexOf("//") + 2);
            if (trimmed.contains("[")) trimmed = trimmed.substring(0, trimmed.indexOf("["));
            if (!trimmed.isBlank() && !trimmed.equals("*")) return trimmed;
        }
        return null;
    }

    private void recordHealing(String original, String healed) {
        healingStats.merge(original + " → " + healed, 1, Integer::sum);
    }
}
