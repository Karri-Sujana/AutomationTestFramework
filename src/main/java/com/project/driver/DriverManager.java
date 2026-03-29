package com.project.driver;

import com.project.utils.LoggerManager;
import org.openqa.selenium.WebDriver;

/**
 * Thread-safe WebDriver container using {@link ThreadLocal}.
 *
 * <p>Each test thread gets its own isolated WebDriver instance.
 * This is the cornerstone of safe parallel execution across 500+ testers.</p>
 *
 * <p><strong>Contract:</strong>
 * <ul>
 *   <li>Call {@link #setDriver(WebDriver)} once per thread before any test action.</li>
 *   <li>Call {@link #removeDriver()} in an @AfterMethod / finally block to prevent leaks.</li>
 * </ul>
 */
public final class DriverManager {

    private static final ThreadLocal<WebDriver> DRIVER_THREAD_LOCAL = new ThreadLocal<>();

    private DriverManager() {}

    /**
     * Retrieve the WebDriver for the current thread.
     *
     * @throws IllegalStateException if no driver has been set for this thread
     */
    public static WebDriver getDriver() {
        WebDriver driver = DRIVER_THREAD_LOCAL.get();
        if (driver == null) {
            throw new IllegalStateException(
                "No WebDriver found for thread [" + Thread.currentThread().getName() + "]. " +
                "Ensure DriverFactory.createDriver() has been called in @BeforeMethod."
            );
        }
        return driver;
    }

    /**
     * Bind a WebDriver to the current thread.
     */
    public static void setDriver(WebDriver driver) {
        if (driver == null) {
            throw new IllegalArgumentException("Cannot bind a null WebDriver to ThreadLocal.");
        }
        DRIVER_THREAD_LOCAL.set(driver);
        LoggerManager.debug("WebDriver bound to thread [" + Thread.currentThread().getName() + "]");
    }

    /**
     * Quit the driver and remove it from the ThreadLocal.
     * Must be called in cleanup to avoid thread pool leaks.
     */
    public static void removeDriver() {
        WebDriver driver = DRIVER_THREAD_LOCAL.get();
        if (driver != null) {
            try {
                driver.quit();
                LoggerManager.debug("WebDriver quit for thread [" + Thread.currentThread().getName() + "]");
            } catch (Exception e) {
                LoggerManager.warn("Error quitting WebDriver: " + e.getMessage());
            } finally {
                DRIVER_THREAD_LOCAL.remove();
            }
        }
    }

    /**
     * Returns true if a driver is currently bound to this thread.
     */
    public static boolean hasDriver() {
        return DRIVER_THREAD_LOCAL.get() != null;
    }
}
