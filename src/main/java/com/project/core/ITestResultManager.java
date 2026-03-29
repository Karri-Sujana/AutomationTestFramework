package com.project.core;

import org.openqa.selenium.WebDriver;

/**
 * Contract for all test result and reporting implementations.
 *
 * <p>Both {@code AllureResultManager} and {@code ExtentResultManager}
 * implement this interface. {@code ReportManager} selects the active
 * implementation(s) at runtime based on {@code TestReportType}.</p>
 */
public interface ITestResultManager {

    /**
     * Called once before any tests run to initialise the report.
     *
     * @param suiteName the top-level suite name
     */
    void initReport(String suiteName);

    /**
     * Called at the start of each test to create an entry in the report.
     *
     * @param testName  unique test identifier
     * @param testClass fully-qualified class name
     */
    void startTest(String testName, String testClass);

    /**
     * Mark the current test as passed.
     *
     * @param message optional pass message
     */
    void logPass(String message);

    /**
     * Mark the current test as failed.
     *
     * @param message   failure description
     * @param throwable the underlying exception (may be null)
     */
    void logFail(String message, Throwable throwable);

    /**
     * Mark the current test as skipped.
     *
     * @param message reason for skip
     */
    void logSkip(String message);

    /**
     * Log an informational step within the current test.
     *
     * @param stepDescription human-readable description
     */
    void logStep(String stepDescription);

    /**
     * Attach a screenshot to the current test entry.
     *
     * @param screenshotPath absolute or relative path to the image file
     * @param title          label shown in the report
     */
    void attachScreenshot(String screenshotPath, String title);

    /**
     * Attach arbitrary text content (e.g. JSON payloads, logs).
     *
     * @param title   attachment label
     * @param content the text content
     */
    void attachText(String title, String content);

    /**
     * Called at the end of each test.
     */
    void endTest();

    /**
     * Called once after all tests complete to flush and write the report.
     */
    void flushReport();

    /**
     * Add a category tag to the current test (used for grouping in reports).
     *
     * @param category tag name
     */
    void addCategory(String category);

    /**
     * Set the author/owner of the current test.
     *
     * @param author tester name or team name
     */
    void setAuthor(String author);
}
