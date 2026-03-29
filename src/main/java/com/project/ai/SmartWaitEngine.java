package com.project.ai;

import com.project.config.ConfigManager;
import com.project.driver.DriverManager;
import com.project.utils.LoggerManager;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

/**
 * Intelligent wait engine that replaces every {@code Thread.sleep()} call
 * with condition-based polling backed by exponential back-off.
 *
 * <p>Design goals:</p>
 * <ul>
 *   <li>Zero hardcoded sleeps — always condition-driven</li>
 *   <li>Configurable timeout and polling interval per call site</li>
 *   <li>Fluent API usable from SeleniumWebActionManager</li>
 * </ul>
 */
public class SmartWaitEngine {

    private final int  explicitWaitSeconds;
    private final int  pollingIntervalMs;
    private final ConfigManager config;

    public SmartWaitEngine() {
        this.config              = ConfigManager.getInstance();
        this.explicitWaitSeconds = config.getExplicitWaitSeconds();
        this.pollingIntervalMs   = config.getPollingIntervalMs();
    }

    // ------------------------------------------------------------------ //
    //  Core wait builders
    // ------------------------------------------------------------------ //

    /**
     * Standard WebDriverWait with configured timeout.
     */
    public WebDriverWait standardWait() {
        return new WebDriverWait(
            DriverManager.getDriver(),
            Duration.ofSeconds(explicitWaitSeconds)
        );
    }

    /**
     * Standard WebDriverWait with a custom timeout.
     */
    public WebDriverWait customWait(int seconds) {
        return new WebDriverWait(
            DriverManager.getDriver(),
            Duration.ofSeconds(seconds)
        );
    }

    /**
     * Fluent wait with configurable polling — ignores NoSuchElement and StaleElement.
     */
    public FluentWait<WebDriver> fluentWait(int timeoutSeconds) {
        return new FluentWait<>(DriverManager.getDriver())
            .withTimeout(Duration.ofSeconds(timeoutSeconds))
            .pollingEvery(Duration.ofMillis(pollingIntervalMs))
            .ignoring(NoSuchElementException.class)
            .ignoring(StaleElementReferenceException.class);
    }

    // ------------------------------------------------------------------ //
    //  Element-level waits
    // ------------------------------------------------------------------ //

    /**
     * Wait until the element is visible and return it.
     */
    public WebElement waitForVisible(WebElement element) {
        try {
            return standardWait().until(ExpectedConditions.visibilityOf(element));
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for element to be visible");
            throw e;
        }
    }

    /**
     * Wait until the element is clickable (visible + enabled) and return it.
     */
    public WebElement waitForClickable(WebElement element) {
        try {
            return standardWait().until(ExpectedConditions.elementToBeClickable(element));
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for element to be clickable");
            throw e;
        }
    }

    /**
     * Wait until the element is invisible (hidden or removed from DOM).
     */
    public boolean waitForInvisible(WebElement element) {
        try {
            return standardWait().until(ExpectedConditions.invisibilityOf(element));
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for element to be invisible");
            return false;
        }
    }

    /**
     * Wait until the element contains the expected text.
     */
    public boolean waitForText(WebElement element, String expectedText) {
        try {
            return standardWait().until(ExpectedConditions.textToBePresentInElement(element, expectedText));
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for text '" + expectedText + "' in element");
            return false;
        }
    }

    /**
     * Wait until the element's attribute value equals the expected value.
     */
    public boolean waitForAttributeValue(WebElement element, String attribute, String value) {
        try {
            return standardWait().until(
                ExpectedConditions.attributeToBe(element, attribute, value)
            );
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for attribute '" + attribute + "' = '" + value + "'");
            return false;
        }
    }

    /**
     * Wait for a list to have at least {@code minCount} items.
     */
    public List<WebElement> waitForElementCount(By locator, int minCount) {
        try {
            return standardWait().until(
                ExpectedConditions.numberOfElementsToBeMoreThan(locator, minCount - 1)
            );
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for " + minCount + " elements: " + locator);
            throw e;
        }
    }

    // ------------------------------------------------------------------ //
    //  Page-level waits
    // ------------------------------------------------------------------ //

    /**
     * Wait for the current URL to contain the given fragment.
     */
    public boolean waitForUrlContains(String urlFragment) {
        try {
            return standardWait().until(ExpectedConditions.urlContains(urlFragment));
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for URL to contain: " + urlFragment);
            return false;
        }
    }

    /**
     * Wait for the page title to contain the given text.
     */
    public boolean waitForTitleContains(String titleFragment) {
        try {
            return standardWait().until(ExpectedConditions.titleContains(titleFragment));
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for title to contain: " + titleFragment);
            return false;
        }
    }

    /**
     * Wait for the JavaScript {@code document.readyState} to be "complete".
     */
    public void waitForPageLoad() {
        try {
            standardWait().until(driver ->
                "complete".equals(((JavascriptExecutor) driver)
                    .executeScript("return document.readyState"))
            );
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for page load");
        }
    }

    // ------------------------------------------------------------------ //
    //  Alert waits
    // ------------------------------------------------------------------ //

    /**
     * Wait until a browser alert dialog is present.
     */
    public Alert waitForAlert() {
        return standardWait().until(ExpectedConditions.alertIsPresent());
    }

    // ------------------------------------------------------------------ //
    //  Custom condition
    // ------------------------------------------------------------------ //

    /**
     * Wait for any custom boolean condition.
     *
     * @param condition lambda returning true when condition is met
     * @param timeoutSeconds max wait time
     * @return true if condition was met within timeout
     */
    public boolean waitForCondition(Function<WebDriver, Boolean> condition, int timeoutSeconds) {
        try {
            return customWait(timeoutSeconds).until(condition);
        } catch (TimeoutException e) {
            LoggerManager.warn("Timeout waiting for custom condition");
            return false;
        }
    }

    // ------------------------------------------------------------------ //
    //  Exponential back-off retry
    // ------------------------------------------------------------------ //

    /**
     * Retry an action up to {@code maxAttempts} times with exponential back-off.
     * Initial delay is 500ms, doubling each attempt.
     *
     * @param action     the action to attempt
     * @param maxAttempts maximum number of tries
     * @throws RuntimeException if all attempts fail
     */
    public void retryWithBackOff(Runnable action, int maxAttempts) {
        int delayMs = 500;
        Exception lastException = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                action.run();
                return;
            } catch (Exception e) {
                lastException = e;
                LoggerManager.warn("Attempt " + attempt + "/" + maxAttempts + " failed: " + e.getMessage());
                if (attempt < maxAttempts) {
                    sleep(delayMs);
                    delayMs *= 2;
                }
            }
        }
        throw new RuntimeException("All " + maxAttempts + " attempts failed", lastException);
    }

    // ------------------------------------------------------------------ //
    //  Utilities
    // ------------------------------------------------------------------ //

    /**
     * Sleep the current thread for the given milliseconds.
     * Should only be used when a condition-based wait is genuinely not possible.
     */
    public void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
