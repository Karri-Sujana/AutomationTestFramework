package com.project.engine;

import com.project.config.ConfigManager;
import com.project.constants.TestReportType;
import com.project.reporting.ExtentResultManager;
import com.project.reporting.ReportManager;
import com.project.utils.LoggerManager;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * FrameworkInitializer — bootstrap + auto-open report after suite.
 *
 * Auto-open strategy (report.type in config):
 *   EXTENT → Desktop.browse() opens ExtentReport_<ts>.html
 *   ALLURE  → Runtime exec: allure serve <allure-results-dir>
 *   BOTH    → Opens Extent HTML first, then launches allure serve
 *   NONE    → Prints report path to console only
 */
public final class FrameworkInitializer {

    private static final AtomicBoolean INITIALISED = new AtomicBoolean(false);
    private static final ConfigManager CONFIG       = ConfigManager.getInstance();

    private FrameworkInitializer() {}

    public static synchronized void initialise(String suiteName) {
        if (INITIALISED.get()) {
            LoggerManager.debug("FrameworkInitializer: already initialised");
            return;
        }
        LoggerManager.banner("NXG Test Automation Framework Starting");
        validateConfiguration();
        createOutputDirectories();
        setSystemProperties();
        initialiseReporting(suiteName);
        logEnvironmentInfo();
        INITIALISED.set(true);
        LoggerManager.info("FrameworkInitializer: bootstrap complete");
    }

    /**
     * Shutdown: flush all reports, then auto-open based on report.type.
     */
    public static void shutdown() {
        LoggerManager.info("FrameworkInitializer: shutting down...");
        try {
            ReportManager.getInstance().flushReport();
        } catch (Exception e) {
            LoggerManager.error("Error flushing reports: " + e.getMessage(), e);
        }
        openReportsAutomatically();
        LoggerManager.info("FrameworkInitializer: shutdown complete");
    }

    // ------------------------------------------------------------------ //
    //  Report auto-open — handles EXTENT, ALLURE, BOTH
    // ------------------------------------------------------------------ //

    private static void openReportsAutomatically() {
        // Skip in CI environments
        if (isCI()) {
            LoggerManager.info("[AutoOpen] CI environment — skipping auto-open");
            return;
        }

        TestReportType type = CONFIG.getReportType();
        LoggerManager.info("[AutoOpen] report.type=" + type);

        switch (type) {
            case EXTENT:
                openExtentReport();
                break;
            case ALLURE:
                openAllureReport();
                break;
            case BOTH:
                openExtentReport();   // open Extent HTML first
                openAllureReport();   // then launch allure serve (opens browser itself)
                break;
            case NONE:
            default:
                LoggerManager.info("[AutoOpen] report.type=NONE — skipping");
                break;
        }
    }

    /**
     * Open ExtentReports HTML file via Desktop.browse().
     */
    private static void openExtentReport() {
        try {
            String path = ExtentResultManager.getReportFilePath();
            if (path == null) {
                LoggerManager.warn("[AutoOpen] Extent report path is null — was report initialised?");
                return;
            }
            File reportFile = new File(path);
            if (!reportFile.exists()) {
                LoggerManager.warn("[AutoOpen] Extent report file not found: " + path);
                return;
            }
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                LoggerManager.info("[AutoOpen] Opening Extent report: " + path);
                Desktop.getDesktop().browse(reportFile.toURI());
            } else {
                printReportPath("Extent HTML", path);
            }
        } catch (Exception e) {
            LoggerManager.warn("[AutoOpen] Could not open Extent report: " + e.getMessage());
        }
    }

    /**
     * Launch Allure report via `allure serve <results-dir>`.
     *
     * `allure serve` starts a local HTTP server and automatically opens the
     * browser — no Desktop.browse() needed. Runs in a separate process so
     * the JVM does not block.
     *
     * Requires: Allure CLI installed and on PATH.
     * Install:  npm install -g allure-commandline  OR  brew install allure
     */
    private static void openAllureReport() {
        String resultsDir = CONFIG.getAllureResultsPath();
        File resultsFolder = new File(resultsDir);

        if (!resultsFolder.exists() || resultsFolder.list() == null
                || resultsFolder.list().length == 0) {
            LoggerManager.warn("[AutoOpen] Allure results dir is empty or missing: " + resultsDir
                + " — skipping allure serve");
            return;
        }

        // Resolve absolute path so allure serve finds the folder from any working dir
        String absoluteResults = resultsFolder.getAbsolutePath();

        try {
            LoggerManager.info("[AutoOpen] Launching: allure serve " + absoluteResults);

            // Use allure.bat on Windows, allure on Mac/Linux
            String allureCmd = System.getProperty("os.name", "")
                .toLowerCase().contains("win") ? "allure.cmd" : "allure";

            ProcessBuilder pb = new ProcessBuilder(allureCmd, "serve", absoluteResults);
            pb.inheritIO();                        // pipe allure output to console
            pb.redirectErrorStream(true);
            Process proc = pb.start();

            // Give allure serve 3 seconds to start before continuing
            Thread.sleep(3000);

            // Register shutdown hook to kill the allure server when JVM exits
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                if (proc.isAlive()) {
                    proc.destroyForcibly();
                    LoggerManager.info("[AutoOpen] Allure serve process terminated");
                }
            }));

            LoggerManager.info("[AutoOpen] Allure serve running — browser should open automatically");

        } catch (IOException e) {
            // allure CLI not installed — print manual instructions
            LoggerManager.warn("[AutoOpen] 'allure' command not found on PATH: " + e.getMessage());
            LoggerManager.warn("[AutoOpen] Install: npm install -g allure-commandline");
            printReportPath("Allure results", absoluteResults);
            printAllureManualInstructions(absoluteResults);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LoggerManager.warn("[AutoOpen] allure serve failed: " + e.getMessage());
            printAllureManualInstructions(resultsFolder.getAbsolutePath());
        }
    }

    private static void printReportPath(String label, String path) {
        System.out.println("\n╔══════════════════════════════════════════════════════╗");
        System.out.println("  " + label + " REPORT READY:");
        System.out.println("  " + path);
        System.out.println("╚══════════════════════════════════════════════════════╝\n");
    }

    private static void printAllureManualInstructions(String resultsPath) {
        System.out.println("\n╔══════════════════════════════════════════════════════╗");
        System.out.println("  ALLURE REPORT — run manually:");
        System.out.println("  allure serve " + resultsPath);
        System.out.println("  OR");
        System.out.println("  allure generate " + resultsPath + " -o reports/allure-html --clean");
        System.out.println("╚══════════════════════════════════════════════════════╝\n");
    }

    // ------------------------------------------------------------------ //
    //  Private setup helpers
    // ------------------------------------------------------------------ //

    private static void validateConfiguration() {
        String baseUrl = CONFIG.getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank())
            throw new IllegalStateException("base.url not configured in config.properties");
        LoggerManager.info("Config validated. Base URL: " + baseUrl);
    }

    private static void createOutputDirectories() {
        String[] dirs = {
            "reports/screenshots",
            "reports/extent",
            "reports/allure-results",
            "reports/allure-html",
            "reports/failedData",
            CONFIG.getRecordingsPath(),
            "logs"
        };
        for (String dir : dirs) {
            File d = new File(dir);
            if (!d.exists()) d.mkdirs();
        }
    }

    private static void setSystemProperties() {
        System.setProperty("allure.results.directory", CONFIG.getAllureResultsPath());
        System.setProperty("file.encoding", "UTF-8");
    }

    private static void initialiseReporting(String suiteName) {
        ReportManager.getInstance().initReport(suiteName);
    }

    private static void logEnvironmentInfo() {
        LoggerManager.info("Environment : " + CONFIG.getEnvironment());
        LoggerManager.info("Browser     : " + CONFIG.getBrowser());
        LoggerManager.info("Base URL    : " + CONFIG.getBaseUrl());
        LoggerManager.info("Lifecycle   : " + CONFIG.getDriverLifecycle());
        LoggerManager.info("Report Type : " + CONFIG.getReportType());
        LoggerManager.info("Java        : " + System.getProperty("java.version"));
        LoggerManager.info("OS          : " + System.getProperty("os.name"));
    }

    private static boolean isCI() {
        return System.getenv("CI") != null
            || System.getenv("JENKINS_HOME") != null
            || System.getenv("GITHUB_ACTIONS") != null
            || System.getenv("GITLAB_CI") != null
            || "true".equalsIgnoreCase(System.getProperty("ci"));
    }

    public static boolean isInitialised() { return INITIALISED.get(); }
}
