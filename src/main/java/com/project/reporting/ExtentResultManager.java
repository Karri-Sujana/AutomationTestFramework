package com.project.reporting;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import com.project.config.ConfigManager;
import com.project.core.ITestResultManager;
import com.project.utils.LoggerManager;
import com.project.utils.ScreenshotUtils;

import java.io.File;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ExtentReports v5 implementation of ITestResultManager.
 *
 * FIXES (Part 1):
 *  - Screenshots embedded via MediaEntityBuilder.createScreenCaptureFromBase64String()
 *    so they are VISIBLE inside the HTML report (self-contained, no broken img links)
 *  - Report stored at reports/extent/ExtentReport_<timestamp>.html
 *  - reportFilePath is stored statically for auto-open after suite (Part 2)
 */
public class ExtentResultManager implements ITestResultManager {

    private static ExtentReports                      extent;
    private static final ThreadLocal<ExtentTest>      TEST_TL    = new ThreadLocal<>();
    private static final ThreadLocal<String>          CLASS_TL   = new ThreadLocal<>();
    private static final ThreadLocal<String>          METHOD_TL  = new ThreadLocal<>();
    private static volatile String                    reportFilePath;

    private final ConfigManager config = ConfigManager.getInstance();

    // ------------------------------------------------------------------ //
    //  Lifecycle
    // ------------------------------------------------------------------ //

    @Override
    public synchronized void initReport(String suiteName) {
        if (extent != null) return;

        String outputDir = config.getReportOutputPath();
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        String fileName  = "ExtentReport_" + timestamp + ".html";
        reportFilePath   = Paths.get(outputDir, fileName).toAbsolutePath().toString();

        new File(outputDir).mkdirs();

        ExtentSparkReporter spark = new ExtentSparkReporter(reportFilePath);
        spark.config().setReportName(suiteName);
        spark.config().setDocumentTitle(suiteName + " — Automation Report");
        spark.config().setTheme(Theme.STANDARD);
        spark.config().setEncoding("UTF-8");
        spark.config().setTimeStampFormat("MMM dd, yyyy HH:mm:ss");
        spark.config().enableOfflineMode(true);   // self-contained: no CDN dependency

        extent = new ExtentReports();
        extent.attachReporter(spark);
        extent.setSystemInfo("Environment", config.getEnvironment());
        extent.setSystemInfo("Browser",     config.getBrowser().name());
        extent.setSystemInfo("Base URL",    config.getBaseUrl());
        extent.setSystemInfo("Report Time", timestamp);

        LoggerManager.info("[Report] Initialised: " + reportFilePath);
    }

    @Override
    public void startTest(String testName, String testClass) {
        if (extent == null) initReport("NXG Test Suite");
        ExtentTest test = extent.createTest(testName);
        test.assignCategory(simpleClass(testClass));
        TEST_TL.set(test);
        CLASS_TL.set(simpleClass(testClass));
        METHOD_TL.set(testName);
    }

    @Override
    public void logPass(String message) {
        ExtentTest t = TEST_TL.get();
        if (t == null) return;
        // Attach pass screenshot if configured
        String base64 = ScreenshotUtils.captureBase64();
        if (base64 != null) {
            try {
                t.pass(message, MediaEntityBuilder.createScreenCaptureFromBase64String(base64).build());
            } catch (Exception e) {
                t.pass(message);
            }
        } else {
            t.pass(message);
        }
    }

    @Override
    public void logFail(String message, Throwable throwable) {
        ExtentTest t = TEST_TL.get();
        if (t == null) return;
        // Always attach screenshot on failure — captured via base64 for inline display
        String base64 = ScreenshotUtils.captureBase64();
        try {
            if (base64 != null) {
                t.fail(message, MediaEntityBuilder.createScreenCaptureFromBase64String(base64).build());
            } else if (throwable != null) {
                t.fail(throwable);
            } else {
                t.fail(message);
            }
        } catch (Exception ex) {
            t.fail(throwable != null ? throwable : new RuntimeException(message));
        }
        if (throwable != null) {
            t.fail("<pre>" + getStackTrace(throwable) + "</pre>");
        }
    }

    @Override
    public void logSkip(String message) {
        ExtentTest t = TEST_TL.get();
        if (t != null) t.skip(message);
    }

    @Override
    public void logStep(String stepDescription) {
        ExtentTest t = TEST_TL.get();
        if (t == null) return;
        // Optionally capture step screenshot (respects config)
        String base64 = captureStepScreenshot(stepDescription);
        try {
            if (base64 != null) {
                t.info(stepDescription,
                    MediaEntityBuilder.createScreenCaptureFromBase64String(base64).build());
            } else {
                t.info(stepDescription);
            }
        } catch (Exception e) {
            t.info(stepDescription);
        }
    }

    @Override
    public void attachScreenshot(String screenshotPath, String title) {
        ExtentTest t = TEST_TL.get();
        if (t == null) return;
        // Prefer base64 embedding over file path — ensures screenshot is visible in HTML
        String base64 = ScreenshotUtils.captureBase64();
        try {
            if (base64 != null) {
                t.info(title, MediaEntityBuilder.createScreenCaptureFromBase64String(base64).build());
            } else if (screenshotPath != null) {
                t.addScreenCaptureFromPath(screenshotPath, title);
            }
        } catch (Exception e) {
            LoggerManager.warn("[Report] Screenshot attach failed: " + e.getMessage());
        }
    }

    @Override
    public void attachText(String title, String content) {
        ExtentTest t = TEST_TL.get();
        if (t != null)
            t.info("<details><summary>" + title + "</summary><pre>" + content + "</pre></details>");
    }

    @Override
    public void endTest() {
        TEST_TL.remove();
        CLASS_TL.remove();
        METHOD_TL.remove();
    }

    @Override
    public synchronized void flushReport() {
        if (extent != null) {
            extent.flush();
            LoggerManager.info("[Report] Flushed: " + reportFilePath);
        }
    }

    @Override
    public void addCategory(String category) {
        ExtentTest t = TEST_TL.get();
        if (t != null) t.assignCategory(category);
    }

    @Override
    public void setAuthor(String author) {
        ExtentTest t = TEST_TL.get();
        if (t != null) t.assignAuthor(author);
    }

    // ------------------------------------------------------------------ //
    //  Static accessor — used by auto-open feature
    // ------------------------------------------------------------------ //

    public static String getReportFilePath() { return reportFilePath; }

    // ------------------------------------------------------------------ //
    //  Private helpers
    // ------------------------------------------------------------------ //

    private String captureStepScreenshot(String stepDescription) {
        String policy = config.get("screenshot.for", "FAIL");
        if ("STEP".equalsIgnoreCase(policy) || "BOTH".equalsIgnoreCase(policy)) {
            return ScreenshotUtils.captureBase64();
        }
        return null;
    }

    private String simpleClass(String fqn) {
        if (fqn == null) return "Unknown";
        int dot = fqn.lastIndexOf('.');
        return dot >= 0 ? fqn.substring(dot + 1) : fqn;
    }

    private String getStackTrace(Throwable t) {
        StringBuilder sb = new StringBuilder();
        sb.append(t.toString()).append("\n");
        for (StackTraceElement e : t.getStackTrace()) {
            sb.append("  at ").append(e).append("\n");
        }
        return sb.toString();
    }
}
