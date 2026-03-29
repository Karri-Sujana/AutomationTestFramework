package com.project.engine;

import com.project.ai.FailureAnalyzer;
import com.project.config.ConfigManager;
import com.project.driver.DriverFactory;
import com.project.driver.DriverManager;
import com.project.reporting.ReportManager;
import com.project.utils.LoggerManager;
import com.project.utils.ScreenRecordingUtils;
import com.project.utils.ScreenshotUtils;
import org.testng.ITestResult;

/**
 * TestManager — per-test lifecycle coordinator.
 *
 * PART 3 FIX — Driver lifecycle modes:
 *   driver.lifecycle=method  → driver created/quit per @Test  (default)
 *   driver.lifecycle=class   → driver created once per class  (TestManager.initClassDriver / quitClassDriver)
 *   driver.lifecycle=suite   → driver created once per suite  (TestManager.initSuiteDriver / quitSuiteDriver)
 *
 * BaseTest calls the appropriate methods based on the configured lifecycle.
 */
public final class TestManager {

    private static final ConfigManager   CONFIG   = ConfigManager.getInstance();
    private static final ReportManager   REPORT   = ReportManager.getInstance();
    private static final FailureAnalyzer ANALYZER = new FailureAnalyzer();

    private TestManager() {}

    // ================================================================== //
    //  Suite-level driver (lifecycle=suite)
    // ================================================================== //

    public static void initSuiteDriver() {
        if (!DriverManager.hasDriver()) {
            DriverManager.setDriver(DriverFactory.createDriver());
            LoggerManager.info("[DriverLifecycle] Suite-level driver created");
        }
    }

    public static void quitSuiteDriver() {
        DriverManager.removeDriver();
        LoggerManager.info("[DriverLifecycle] Suite-level driver quit");
    }

    // ================================================================== //
    //  Class-level driver (lifecycle=class)
    // ================================================================== //

    public static void initClassDriver(String className) {
        if (!DriverManager.hasDriver()) {
            DriverManager.setDriver(DriverFactory.createDriver());
            LoggerManager.info("[DriverLifecycle] Class-level driver created for: " + className);
        }
    }

    public static void quitClassDriver(String className) {
        DriverManager.removeDriver();
        LoggerManager.info("[DriverLifecycle] Class-level driver quit for: " + className);
    }

    // ================================================================== //
    //  Method-level driver (lifecycle=method — default)
    // ================================================================== //

    public static void beforeTest(String testName, String className) {
        LoggerManager.setTestContext(testName, className);
        LoggerManager.testStart(testName);

        // Only create driver for method lifecycle (suite/class lifecycle handled by BaseTest)
        if (isMethodLifecycle() && !DriverManager.hasDriver()) {
            DriverManager.setDriver(DriverFactory.createDriver());
        }

        REPORT.startTest(testName, className);

        if (CONFIG.isScreenRecordingEnabled()) {
            ScreenRecordingUtils.startRecording(testName);
        }
    }

    public static void afterTest(ITestResult result) {
        String testName = result.getName();
        int    status   = result.getStatus();

        try {
            switch (status) {
                case ITestResult.SUCCESS: handlePass(testName); break;
                case ITestResult.FAILURE: handleFailure(testName, result.getThrowable()); break;
                case ITestResult.SKIP:    handleSkip(testName, result.getThrowable());    break;
                default: REPORT.logStep("Unknown status: " + status);
            }
        } finally {
            stopRecording(testName, status);
            REPORT.endTest();
            // Only quit driver for method lifecycle
            if (isMethodLifecycle()) {
                DriverManager.removeDriver();
            }
            LoggerManager.testEnd(testName, statusLabel(status),
                System.currentTimeMillis() - result.getStartMillis());
            LoggerManager.clearTestContext();
        }
    }

    // ------------------------------------------------------------------ //
    //  Result handlers
    // ------------------------------------------------------------------ //

    private static void handlePass(String testName) {
        String screenshotPath = ScreenshotUtils.captureOnPass(testName);
        if (screenshotPath != null) REPORT.attachScreenshot(screenshotPath, "Pass Screenshot");
        REPORT.logPass("PASS: " + testName);
        LoggerManager.pass(testName);
    }

    private static void handleFailure(String testName, Throwable throwable) {
        FailureAnalyzer.FailureReport fr = ANALYZER.analyse(
            testName, throwable,
            DriverManager.hasDriver() ? DriverManager.getDriver() : null
        );

        String screenshotPath = ScreenshotUtils.captureOnFailure(testName);
        if (screenshotPath != null) REPORT.attachScreenshot(screenshotPath, "Failure Screenshot");

        REPORT.attachText("Failure Analysis",
            "Category  : " + fr.getCategory() + "\n" +
            "URL       : " + fr.getCurrentUrl() + "\n" +
            "Suggestion: " + fr.getSuggestion()
        );
        REPORT.logFail("FAIL: " + testName + " | " + fr.getCategory(), throwable);
        LoggerManager.fail(testName);

        // Write to failedData.json for replay feature (Part 19)
        FailedDataStore.record(testName, throwable);
    }

    private static void handleSkip(String testName, Throwable throwable) {
        String reason = throwable != null ? throwable.getMessage() : "No reason";
        REPORT.logSkip("SKIP: " + testName + " | " + reason);
        LoggerManager.warn("SKIP: " + testName);
    }

    private static void stopRecording(String testName, int status) {
        if (!CONFIG.isScreenRecordingEnabled()) return;
        String path = ScreenRecordingUtils.stopRecording();
        if (path != null && status == ITestResult.FAILURE)
            REPORT.attachText("Screen Recording", "Saved at: " + path);
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    public static String getLifecycle() {
        return CONFIG.getDriverLifecycle();
    }

    public static boolean isMethodLifecycle() { return "method".equals(getLifecycle()); }
    public static boolean isClassLifecycle()  { return "class".equals(getLifecycle());  }
    public static boolean isSuiteLifecycle()  { return "suite".equals(getLifecycle());  }

    private static String statusLabel(int s) {
        switch (s) {
            case ITestResult.SUCCESS: return "PASS";
            case ITestResult.FAILURE: return "FAIL";
            case ITestResult.SKIP:    return "SKIP";
            default:                   return "UNKNOWN";
        }
    }
}
