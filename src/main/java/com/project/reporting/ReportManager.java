package com.project.reporting;

import com.project.config.ConfigManager;
import com.project.constants.TestReportType;
import com.project.core.ITestResultManager;
import com.project.utils.LoggerManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Central reporting facade — selects and manages active report implementations
 * at runtime based on {@code report.type} in config.properties.
 *
 * <p>Supports single ({@code ALLURE}, {@code EXTENT}) and dual ({@code BOTH})
 * reporting modes. All method calls are forwarded to every active reporter,
 * so callers never need to know which backend is in use.</p>
 *
 * <p>Thread-safety: all mutation is synchronised; read-only method calls
 * delegate to thread-safe implementations inside each manager.</p>
 */
public final class ReportManager {

    private static volatile ReportManager instance;
    private final List<ITestResultManager> activeReporters;
    private final ConfigManager config;

    private ReportManager() {
        this.config          = ConfigManager.getInstance();
        this.activeReporters = buildReporters(config.getReportType());
    }

    public static ReportManager getInstance() {
        if (instance == null) {
            synchronized (ReportManager.class) {
                if (instance == null) {
                    instance = new ReportManager();
                }
            }
        }
        return instance;
    }

    // ------------------------------------------------------------------ //
    //  Reporter initialisation
    // ------------------------------------------------------------------ //

    private List<ITestResultManager> buildReporters(TestReportType type) {
        List<ITestResultManager> reporters = new ArrayList<>();
        switch (type) {
            case ALLURE:
                reporters.add(new AllureResultManager());
                break;
            case EXTENT:
                reporters.add(new ExtentResultManager());
                break;
            case BOTH:
                reporters.add(new AllureResultManager());
                reporters.add(new ExtentResultManager());
                break;
            case NONE:
                LoggerManager.warn("Reporting is disabled (report.type=NONE)");
                break;
            default:
                reporters.add(new ExtentResultManager());
        }
        LoggerManager.info("ReportManager: active reporters = " + type);
        return Collections.unmodifiableList(reporters);
    }

    // ------------------------------------------------------------------ //
    //  Forwarding methods
    // ------------------------------------------------------------------ //

    public void initReport(String suiteName) {
        activeReporters.forEach(r -> r.initReport(suiteName));
    }

    public void startTest(String testName, String testClass) {
        activeReporters.forEach(r -> r.startTest(testName, testClass));
    }

    public void logPass(String message) {
        activeReporters.forEach(r -> r.logPass(message));
    }

    public void logFail(String message, Throwable throwable) {
        activeReporters.forEach(r -> r.logFail(message, throwable));
    }

    public void logSkip(String message) {
        activeReporters.forEach(r -> r.logSkip(message));
    }

    public void logStep(String stepDescription) {
        activeReporters.forEach(r -> r.logStep(stepDescription));
    }

    public void attachScreenshot(String screenshotPath, String title) {
        activeReporters.forEach(r -> r.attachScreenshot(screenshotPath, title));
    }

    public void attachText(String title, String content) {
        activeReporters.forEach(r -> r.attachText(title, content));
    }

    public void endTest() {
        activeReporters.forEach(ITestResultManager::endTest);
    }

    public void flushReport() {
        activeReporters.forEach(ITestResultManager::flushReport);
    }

    public void addCategory(String category) {
        activeReporters.forEach(r -> r.addCategory(category));
    }

    public void setAuthor(String author) {
        activeReporters.forEach(r -> r.setAuthor(author));
    }

    /**
     * Convenience: log pass and end the test in one call.
     */
    public void markPassed(String message) {
        logPass(message);
        endTest();
    }

    /**
     * Convenience: log fail and end the test in one call.
     */
    public void markFailed(String message, Throwable throwable) {
        logFail(message, throwable);
        endTest();
    }
}
