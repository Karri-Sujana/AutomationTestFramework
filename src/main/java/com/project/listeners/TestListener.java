package com.project.listeners;

import com.project.driver.DriverManager;
import com.project.reporting.ReportManager;
import com.project.utils.LoggerManager;
import com.project.utils.ScreenshotUtils;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

/**
 * TestListener — Part 14: ITestListener.
 *
 * Responsibilities:
 *   - Capture screenshot on failure (defensive — also done in TestManager)
 *   - Log test start/end with timing
 *   - Attach screenshot to report via ReportManager
 *   - Suite-level log banners
 */
public class TestListener implements ITestListener {

    private final ReportManager report = ReportManager.getInstance();

    @Override
    public void onStart(ITestContext context) {
        LoggerManager.banner("Suite Starting: " + context.getName());
    }

    @Override
    public void onFinish(ITestContext context) {
        LoggerManager.banner(String.format(
            "Suite Finished: %s | Pass=%d | Fail=%d | Skip=%d",
            context.getName(),
            context.getPassedTests().size(),
            context.getFailedTests().size(),
            context.getSkippedTests().size()
        ));
    }

    @Override
    public void onTestStart(ITestResult result) {
        LoggerManager.divider("START: " + result.getMethod().getMethodName());
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        LoggerManager.pass(result.getMethod().getMethodName()
            + " (" + (result.getEndMillis() - result.getStartMillis()) + "ms)");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        LoggerManager.fail(result.getMethod().getMethodName());

        // Defensive screenshot — in case TestManager didn't run
        if (DriverManager.hasDriver()) {
            try {
                String cls    = result.getTestClass().getRealClass().getSimpleName();
                String method = result.getMethod().getMethodName();
                String path   = ScreenshotUtils.captureOnFailure(cls, method);
                if (path != null) {
                    report.attachScreenshot(path, "Failure Screenshot [Listener]");
                    LoggerManager.info("[TestListener] Screenshot captured: " + path);
                }
            } catch (Exception e) {
                LoggerManager.warn("[TestListener] Screenshot failed: " + e.getMessage());
            }
        }

        if (result.getThrowable() != null) {
            LoggerManager.error("[TestListener] Cause: " + result.getThrowable().getMessage());
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        String reason = result.getThrowable() != null
            ? result.getThrowable().getMessage() : "No reason";
        LoggerManager.skip(result.getMethod().getMethodName() + " | " + reason);
        try {
            report.logSkip("Skipped: " + result.getMethod().getMethodName() + " — " + reason);
        } catch (Exception ignored) {}
    }

    @Override
    public void onTestFailedButWithinSuccessPercentage(ITestResult result) {
        LoggerManager.warn("Within success %: " + result.getName());
    }
}
