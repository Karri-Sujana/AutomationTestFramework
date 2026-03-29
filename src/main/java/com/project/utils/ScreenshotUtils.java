package com.project.utils;

import com.project.config.ConfigManager;
import com.project.constants.ScreenShotFor;
import com.project.driver.DriverManager;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/**
 * ScreenshotUtils — captures browser screenshots and returns paths or base64.
 *
 * FIXES (Part 1):
 *  - Screenshots stored under reports/screenshots/ (consistent with report location)
 *  - Naming format: TestClass_Method_Step_Timestamp.png
 *  - Returns absolute path AND base64 string for Extent MediaEntityBuilder
 *  - captureBase64() added for inline embedding inside Extent HTML
 *  - Step-level capture configurable via screenshot.for=STEP in config
 */
public final class ScreenshotUtils {

    private static final ConfigManager       CONFIG    = ConfigManager.getInstance();
    private static final DateTimeFormatter   FMT       = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");
    /** All screenshots go under reports/screenshots so the report HTML can reference them relatively */
    private static final String              SCREENSHOT_DIR = "reports/screenshots";

    private ScreenshotUtils() {}

    // ------------------------------------------------------------------ //
    //  Public capture API
    // ------------------------------------------------------------------ //

    /** Capture unconditionally — returns absolute file path or null. */
    public static String capture(String testClass, String method, String step) {
        String label = buildLabel(testClass, method, step);
        return captureToFile(label);
    }

    /** Capture on test failure (always triggered regardless of config policy). */
    public static String captureOnFailure(String testClass, String method) {
        return captureToFile("FAIL_" + buildLabel(testClass, method, "failure"));
    }

    /** Capture on pass — only if policy = PASS or BOTH. */
    public static String captureOnPass(String testClass, String method) {
        ScreenShotFor policy = CONFIG.getScreenshotFor();
        if (policy == ScreenShotFor.PASS || policy == ScreenShotFor.BOTH) {
            return captureToFile("PASS_" + buildLabel(testClass, method, "pass"));
        }
        return null;
    }

    /** Capture a step-level screenshot — only if screenshot.for=STEP or BOTH. */
    public static String captureStep(String testClass, String method, String stepName) {
        String policy = CONFIG.get("screenshot.for", "FAIL");
        if ("STEP".equalsIgnoreCase(policy) || "BOTH".equalsIgnoreCase(policy)) {
            return captureToFile("STEP_" + buildLabel(testClass, method, stepName));
        }
        return null;
    }

    /**
     * Capture and return Base64-encoded PNG for inline embedding in ExtentReports.
     * ExtentReports MediaEntityBuilder requires base64 for self-contained HTML reports.
     */
    public static String captureBase64() {
        try {
            if (!DriverManager.hasDriver()) return null;
            byte[] bytes = ((TakesScreenshot) DriverManager.getDriver())
                .getScreenshotAs(OutputType.BYTES);
            return Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            LoggerManager.warn("captureBase64 failed: " + e.getMessage());
            return null;
        }
    }

    // ------------------------------------------------------------------ //
    //  Legacy overload (single param — used by TestManager)
    // ------------------------------------------------------------------ //

    public static String captureOnFailure(String testName) {
        return captureToFile("FAIL_" + sanitise(testName) + "_" + ts());
    }

    public static String captureOnPass(String testName) {
        ScreenShotFor policy = CONFIG.getScreenshotFor();
        if (policy == ScreenShotFor.PASS || policy == ScreenShotFor.BOTH) {
            return captureToFile("PASS_" + sanitise(testName) + "_" + ts());
        }
        return null;
    }

    // ------------------------------------------------------------------ //
    //  Private implementation
    // ------------------------------------------------------------------ //

    private static String captureToFile(String label) {
        try {
            if (!DriverManager.hasDriver()) {
                LoggerManager.warn("ScreenshotUtils: no driver bound to this thread");
                return null;
            }
            new File(SCREENSHOT_DIR).mkdirs();
            String fileName = sanitise(label) + ".png";
            String fullPath = Paths.get(SCREENSHOT_DIR, fileName).toAbsolutePath().toString();

            byte[] bytes = ((TakesScreenshot) DriverManager.getDriver())
                .getScreenshotAs(OutputType.BYTES);
            Files.write(Paths.get(fullPath), bytes);

            LoggerManager.info("[Screenshot] Saved: " + fullPath);
            return fullPath;

        } catch (IOException e) {
            LoggerManager.error("[Screenshot] IO error: " + e.getMessage(), e);
            return null;
        } catch (Exception e) {
            LoggerManager.warn("[Screenshot] Failed: " + e.getMessage());
            return null;
        }
    }

    private static String buildLabel(String testClass, String method, String step) {
        String cls = (testClass != null) ? sanitise(testClass) : "Unknown";
        String mtd = (method  != null)   ? sanitise(method)    : "method";
        String stp = (step    != null)   ? sanitise(step)      : "step";
        return cls + "_" + mtd + "_" + stp + "_" + ts();
    }

    private static String ts() {
        return LocalDateTime.now().format(FMT);
    }

    private static String sanitise(String s) {
        if (s == null) return "unknown";
        return s.replaceAll("[^a-zA-Z0-9_\\-]", "_").replaceAll("_+", "_");
    }
}
