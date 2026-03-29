package com.project.driver;

import com.project.config.ConfigManager;
import com.project.utils.LoggerManager;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

import java.util.Set;

/**
 * High-level browser utility operations.
 *
 * <p>Provides convenience methods for navigation, window management,
 * cookie handling, and JavaScript execution on top of the thread-local driver.</p>
 */
public final class BrowserManager {

    private static final ConfigManager CONFIG = ConfigManager.getInstance();

    private BrowserManager() {}

    // ------------------------------------------------------------------ //
    //  Navigation
    // ------------------------------------------------------------------ //

    public static void navigateTo(String url) {
        LoggerManager.step("Navigate to: " + url);
        DriverManager.getDriver().get(url);
    }

    public static void navigateToBaseUrl() {
        navigateTo(CONFIG.getBaseUrl());
    }

    public static void navigateBack() {
        DriverManager.getDriver().navigate().back();
    }

    public static void navigateForward() {
        DriverManager.getDriver().navigate().forward();
    }

    public static void refreshPage() {
        DriverManager.getDriver().navigate().refresh();
        LoggerManager.debug("Page refreshed");
    }

    public static String getCurrentUrl() {
        return DriverManager.getDriver().getCurrentUrl();
    }

    public static String getPageTitle() {
        return DriverManager.getDriver().getTitle();
    }

    // ------------------------------------------------------------------ //
    //  Window management
    // ------------------------------------------------------------------ //

    public static void maximizeWindow() {
        DriverManager.getDriver().manage().window().maximize();
    }

    public static void setWindowSize(int width, int height) {
        DriverManager.getDriver().manage().window().setSize(new Dimension(width, height));
    }

    public static String getWindowHandle() {
        return DriverManager.getDriver().getWindowHandle();
    }

    public static Set<String> getAllWindowHandles() {
        return DriverManager.getDriver().getWindowHandles();
    }

    public static void switchToWindow(String handle) {
        DriverManager.getDriver().switchTo().window(handle);
        LoggerManager.debug("Switched to window: " + handle);
    }

    public static void switchToNewWindow() {
        WebDriver driver = DriverManager.getDriver();
        String original = driver.getWindowHandle();
        for (String handle : driver.getWindowHandles()) {
            if (!handle.equals(original)) {
                driver.switchTo().window(handle);
                LoggerManager.debug("Switched to new window: " + handle);
                return;
            }
        }
    }

    public static void closeCurrentWindow() {
        DriverManager.getDriver().close();
    }

    // ------------------------------------------------------------------ //
    //  Frames
    // ------------------------------------------------------------------ //

    public static void switchToFrame(int index) {
        DriverManager.getDriver().switchTo().frame(index);
    }

    public static void switchToFrame(String nameOrId) {
        DriverManager.getDriver().switchTo().frame(nameOrId);
    }

    public static void switchToDefaultContent() {
        DriverManager.getDriver().switchTo().defaultContent();
    }

    // ------------------------------------------------------------------ //
    //  Cookies
    // ------------------------------------------------------------------ //

    public static void addCookie(Cookie cookie) {
        DriverManager.getDriver().manage().addCookie(cookie);
    }

    public static void deleteCookieNamed(String name) {
        DriverManager.getDriver().manage().deleteCookieNamed(name);
    }

    public static void deleteAllCookies() {
        DriverManager.getDriver().manage().deleteAllCookies();
        LoggerManager.debug("All cookies deleted");
    }

    public static Cookie getCookieNamed(String name) {
        return DriverManager.getDriver().manage().getCookieNamed(name);
    }

    // ------------------------------------------------------------------ //
    //  JavaScript
    // ------------------------------------------------------------------ //

    public static Object executeScript(String script, Object... args) {
        return ((JavascriptExecutor) DriverManager.getDriver()).executeScript(script, args);
    }

    public static Object executeAsyncScript(String script, Object... args) {
        return ((JavascriptExecutor) DriverManager.getDriver()).executeAsyncScript(script, args);
    }

    public static void scrollToTop() {
        executeScript("window.scrollTo(0, 0);");
    }

    public static void scrollToBottom() {
        executeScript("window.scrollTo(0, document.body.scrollHeight);");
    }

    public static void scrollByPixels(int x, int y) {
        executeScript("window.scrollBy(arguments[0], arguments[1]);", x, y);
    }

    // ------------------------------------------------------------------ //
    //  Page state
    // ------------------------------------------------------------------ //

    public static boolean isPageReady() {
        String readyState = (String) executeScript("return document.readyState;");
        return "complete".equals(readyState);
    }

    public static void waitForPageToLoad() {
        long start = System.currentTimeMillis();
        long timeout = CONFIG.getPageLoadTimeoutSeconds() * 1000L;
        while (!isPageReady()) {
            if (System.currentTimeMillis() - start > timeout) {
                LoggerManager.warn("Page load timeout exceeded");
                break;
            }
            try { Thread.sleep(200); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }
}
