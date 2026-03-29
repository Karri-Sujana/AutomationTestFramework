package com.project.config;

import com.project.constants.AutomationTool;
import com.project.constants.Browser;
import com.project.constants.ScreenShotFor;
import com.project.constants.TestExecutionMode;
import com.project.constants.TestReportType;
import com.project.utils.LoggerManager;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Centralized, thread-safe configuration manager.
 *
 * <p>Load order (later entries win):
 * <ol>
 *   <li>config.properties on the classpath</li>
 *   <li>System properties (-Dbrowser=chrome)</li>
 *   <li>Environment variables (CI/CD overrides)</li>
 * </ol>
 *
 * <p>Usage: {@code ConfigManager.getInstance().getBrowser()}
 */
public final class ConfigManager {

    private static final String CONFIG_FILE = "config.properties";
    private static volatile ConfigManager instance;
    private final Properties properties = new Properties();

    private ConfigManager() {
        loadFromClasspath();
        overrideWithSystemProperties();
        LoggerManager.info("ConfigManager initialised. Base URL: " + getBaseUrl());
    }

    public static ConfigManager getInstance() {
        if (instance == null) {
            synchronized (ConfigManager.class) {
                if (instance == null) {
                    instance = new ConfigManager();
                }
            }
        }
        return instance;
    }

    // ------------------------------------------------------------------ //
    //  Private helpers
    // ------------------------------------------------------------------ //

    private void loadFromClasspath() {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (is == null) {
                LoggerManager.warn("config.properties not found on classpath — using defaults");
                return;
            }
            properties.load(is);
        } catch (IOException e) {
            LoggerManager.error("Failed to load config.properties: " + e.getMessage());
        }
    }

    private void overrideWithSystemProperties() {
        // Any -D flag on the JVM command-line wins over the properties file
        System.getProperties().forEach((k, v) -> properties.setProperty(k.toString(), v.toString()));
    }

    public String get(String key, String defaultValue) {
        // Environment variables take final precedence (ideal for CI/CD pipelines)
        String envKey = key.replace(".", "_").toUpperCase();
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) return envVal;
        return properties.getProperty(key, defaultValue);
    }

    private int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(key, String.valueOf(defaultValue)));
    }

    // ------------------------------------------------------------------ //
    //  Browser / Driver
    // ------------------------------------------------------------------ //

    public Browser getBrowser() {
        try {
            return Browser.valueOf(get("browser", "CHROME").toUpperCase());
        } catch (IllegalArgumentException e) {
            LoggerManager.warn("Unknown browser in config, defaulting to CHROME");
            return Browser.CHROME;
        }
    }

    public boolean isHeadless() {
        return getBoolean("headless", false);
    }

    public String getDriverPath() {
        return get("driver.path", "");
    }

    public boolean useWebDriverManager() {
        return getBoolean("use.webdriver.manager", true);
    }

    // ------------------------------------------------------------------ //
    //  Application
    // ------------------------------------------------------------------ //

    public String getBaseUrl() {
        return get("base.url", "http://localhost:8080");
    }

    public String getEnvironment() {
        return get("environment", "qa");
    }

    // ------------------------------------------------------------------ //
    //  Timeouts
    // ------------------------------------------------------------------ //

    public int getImplicitWaitSeconds() {
        return getInt("implicit.wait.seconds", 10);
    }

    public int getExplicitWaitSeconds() {
        return getInt("explicit.wait.seconds", 20);
    }

    public int getPageLoadTimeoutSeconds() {
        return getInt("page.load.timeout.seconds", 60);
    }

    public int getPollingIntervalMs() {
        return getInt("polling.interval.ms", 500);
    }

    // ------------------------------------------------------------------ //
    //  Execution
    // ------------------------------------------------------------------ //

    public TestExecutionMode getExecutionMode() {
        try {
            return TestExecutionMode.valueOf(get("execution.mode", "SEQUENTIAL").toUpperCase());
        } catch (IllegalArgumentException e) {
            return TestExecutionMode.SEQUENTIAL;
        }
    }

    public int getParallelThreadCount() {
        return getInt("parallel.thread.count", 5);
    }

    public int getRetryCount() {
        return getInt("retry.count", 2);
    }

    public AutomationTool getAutomationTool() {
        try {
            return AutomationTool.valueOf(get("automation.tool", "SELENIUM").toUpperCase());
        } catch (IllegalArgumentException e) {
            return AutomationTool.SELENIUM;
        }
    }

    // ------------------------------------------------------------------ //
    //  Reporting
    // ------------------------------------------------------------------ //

    public TestReportType getReportType() {
        try {
            return TestReportType.valueOf(get("report.type", "EXTENT").toUpperCase());
        } catch (IllegalArgumentException e) {
            return TestReportType.EXTENT;
        }
    }

    public String getReportOutputPath() {
        return get("report.output.path", "reports/extent");
    }

    public String getAllureResultsPath() {
        return get("allure.results.path", "reports/allure");
    }

    // ------------------------------------------------------------------ //
    //  Screenshots & Recording
    // ------------------------------------------------------------------ //

    public ScreenShotFor getScreenshotFor() {
        try {
            return ScreenShotFor.valueOf(get("screenshot.for", "FAIL").toUpperCase());
        } catch (IllegalArgumentException e) {
            return ScreenShotFor.FAIL;
        }
    }

    public String getScreenshotPath() {
        return get("screenshot.path", "screenshots");
    }

    public boolean isScreenRecordingEnabled() {
        return getBoolean("screen.recording.enabled", false);
    }

    public String getRecordingsPath() {
        return get("recordings.path", "recordings");
    }

    // ------------------------------------------------------------------ //
    //  AI / Self-healing
    // ------------------------------------------------------------------ //

    public boolean isSelfHealingEnabled() {
        return getBoolean("self.healing.enabled", true);
    }

    public int getSelfHealingMaxAttempts() {
        return getInt("self.healing.max.attempts", 3);
    }

    public double getSelfHealingThreshold() {
        try {
            return Double.parseDouble(get("self.healing.threshold", "0.75"));
        } catch (NumberFormatException e) {
            return 0.75;
        }
    }

    // ------------------------------------------------------------------ //
    //  API
    // ------------------------------------------------------------------ //

    public String getApiBaseUrl() {
        return get("api.base.url", "http://localhost:8080/api");
    }

    public int getApiTimeoutSeconds() {
        return getInt("api.timeout.seconds", 30);
    }

    // ------------------------------------------------------------------ //
    //  Data
    // ------------------------------------------------------------------ //

    public String getTestDataPath() {
        return get("test.data.path", "src/test/resources/testdata");
    }

    // ------------------------------------------------------------------ //
    //  Driver lifecycle (Part 3)
    // ------------------------------------------------------------------ //

    /** Returns: suite | class | method */
    public String getDriverLifecycle() {
        return get("driver.lifecycle", "method").toLowerCase().trim();
    }

}
