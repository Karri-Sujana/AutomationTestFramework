package com.project.utils;

import com.project.ai.SmartWaitEngine;
import com.project.driver.DriverManager;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.FluentWait;

import java.time.Duration;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Function;

/**
 * WaitUtils — Part 18: explicit/fluent waits only (zero Thread.sleep, zero implicit wait).
 *
 * Provides static shortcuts to SmartWaitEngine for use by components and utilities.
 *
 * Design:
 *   - All waits are condition-based (ExpectedConditions or custom lambda)
 *   - FluentWait used for unstable/polling scenarios
 *   - ImplicitWait is set to 0 in DriverFactory (config: implicit.wait.seconds=0)
 */
public final class WaitUtils {

    private WaitUtils() {}

    private static SmartWaitEngine engine() { return new SmartWaitEngine(); }

    // ── Element waits ─────────────────────────────────────────────────────
    public static WebElement forVisible(WebElement element)   { return engine().waitForVisible(element); }
    public static WebElement forClickable(WebElement element) { return engine().waitForClickable(element); }
    public static boolean    forInvisible(WebElement element) { return engine().waitForInvisible(element); }
    public static boolean    forText(WebElement element, String text) { return engine().waitForText(element, text); }
    public static List<WebElement> forElementCount(By locator, int minCount) {
        return engine().waitForElementCount(locator, minCount);
    }

    // ── Page waits ────────────────────────────────────────────────────────
    public static void    forPageLoad()                          { engine().waitForPageLoad(); }
    public static boolean forUrlContains(String fragment)        { return engine().waitForUrlContains(fragment); }
    public static boolean forTitleContains(String fragment)      { return engine().waitForTitleContains(fragment); }

    // ── Alert waits ───────────────────────────────────────────────────────
    public static Alert forAlert() { return engine().waitForAlert(); }

    // ── Custom condition ──────────────────────────────────────────────────
    public static boolean forCondition(Function<WebDriver, Boolean> condition, int seconds) {
        return engine().waitForCondition(condition, seconds);
    }

    /**
     * Fluent wait for unstable elements — polls every 500ms, ignores NoSuchElement.
     * Use for elements that appear/disappear rapidly (animations, AJAX loaders).
     */
    public static WebElement fluentWait(By locator, int timeoutSeconds) {
        FluentWait<WebDriver> wait = new FluentWait<>(DriverManager.getDriver())
            .withTimeout(Duration.ofSeconds(timeoutSeconds))
            .pollingEvery(Duration.ofMillis(500))
            .ignoring(NoSuchElementException.class)
            .ignoring(org.openqa.selenium.StaleElementReferenceException.class);
        return wait.until(d -> d.findElement(locator));
    }
}
