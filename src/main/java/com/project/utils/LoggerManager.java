package com.project.utils;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.apache.logging.log4j.core.config.Configurator;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Centralised, thread-safe logging facade wrapping Log4j2.
 *
 * <h3>Design goals</h3>
 * <ul>
 *   <li><b>Single import</b> — every framework class uses only this class,
 *       never a raw {@link Logger}. Switching the underlying library is
 *       a one-file change.</li>
 *   <li><b>Parallel-safe MDC</b> — Log4j2 {@link ThreadContext} (MDC) tags
 *       every log line with the owning test name and thread ID, making it
 *       possible to grep a single test's trace out of a 500-thread run.</li>
 *   <li><b>Structured test markers</b> — dedicated {@code step()},
 *       {@code pass()}, {@code fail()}, {@code skip()} methods emit
 *       consistent prefixes so CI log parsers can extract test results
 *       without a reporting library.</li>
 *   <li><b>Per-class loggers</b> — {@link #getLogger(Class)} returns a
 *       named logger so log4j2.xml can control verbosity per package.</li>
 *   <li><b>Runtime level override</b> — {@link #setLogLevel(String)} lets
 *       a CI flag switch the whole framework to DEBUG without restarting.</li>
 * </ul>
 *
 * <h3>Usage</h3>
 * <pre>
 *   // Standard usage — use the shared framework logger
 *   LoggerManager.info("Browser started");
 *   LoggerManager.step("Enter username");
 *   LoggerManager.pass("Login test passed");
 *
 *   // Per-class logger (preserves source location in log lines)
 *   private static final Logger log = LoggerManager.getLogger(MyPage.class);
 *   log.debug("element located");
 *
 *   // Parallel-safe test context
 *   LoggerManager.setTestContext("testValidLogin", "LoginTest");
 *   // ... test runs ...
 *   LoggerManager.clearTestContext();
 * </pre>
 *
 * <h3>MDC keys written per thread</h3>
 * <ul>
 *   <li>{@code testName}  — method name of the running test</li>
 *   <li>{@code className} — simple class name of the test</li>
 *   <li>{@code threadId}  — JVM thread ID (matches thread pool logs)</li>
 *   <li>{@code startTime} — ISO timestamp when the test started</li>
 * </ul>
 *
 * <p>Referenced in log4j2.xml pattern as {@code %X{testName}}, etc.</p>
 */
public final class LoggerManager {

    // ------------------------------------------------------------------ //
    //  Constants
    // ------------------------------------------------------------------ //

    /** Name of the shared framework-wide logger defined in log4j2.xml. */
    private static final String FRAMEWORK_LOGGER_NAME = "NXGFramework";

    /** Shared logger used by all static convenience methods. */
    private static final Logger LOGGER = LogManager.getLogger(FRAMEWORK_LOGGER_NAME);

    // MDC key names — must match the %X{...} tokens in log4j2.xml
    private static final String MDC_TEST_NAME  = "testName";
    private static final String MDC_CLASS_NAME = "className";
    private static final String MDC_THREAD_ID  = "threadId";
    private static final String MDC_START_TIME = "startTime";

    /** ISO formatter for MDC start-time values. */
    private static final DateTimeFormatter TIMESTAMP_FMT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    /**
     * Cache of per-class loggers — avoids redundant {@link LogManager#getLogger}
     * lookups in hot paths.
     */
    private static final Map<String, Logger> LOGGER_CACHE = new ConcurrentHashMap<>();

    // Step/result visual prefixes (use ASCII — safe on all CI terminals)
    private static final String PREFIX_STEP  = "  [STEP]  ";
    private static final String PREFIX_PASS  = "  [PASS]  ";
    private static final String PREFIX_FAIL  = "  [FAIL]  ";
    private static final String PREFIX_SKIP  = "  [SKIP]  ";
    private static final String PREFIX_START = "  [START] ";
    private static final String PREFIX_END   = "  [END]   ";
    private static final String PREFIX_API   = "  [API]   ";

    // ------------------------------------------------------------------ //
    //  Private constructor — static utility class
    // ------------------------------------------------------------------ //

    private LoggerManager() {
        throw new UnsupportedOperationException("LoggerManager is a static utility class");
    }

    // ================================================================== //
    //  Per-class logger factory
    // ================================================================== //

    /**
     * Return a named {@link Logger} for the given class.
     *
     * <p>Results are cached — calling this multiple times for the same class
     * is safe and cheap.</p>
     *
     * <pre>
     *   private static final Logger log = LoggerManager.getLogger(LoginPage.class);
     * </pre>
     */
    public static Logger getLogger(Class<?> clazz) {
        return LOGGER_CACHE.computeIfAbsent(
            clazz.getName(),
            LogManager::getLogger
        );
    }

    /**
     * Return a named {@link Logger} by string name.
     * Useful for dynamic loggers (e.g., per-test loggers).
     */
    public static Logger getLogger(String name) {
        return LOGGER_CACHE.computeIfAbsent(name, LogManager::getLogger);
    }

    // ================================================================== //
    //  MDC — Thread Context Management
    // ================================================================== //

    /**
     * Bind test identity to the current thread's MDC.
     *
     * <p>Must be called at the start of every {@code @BeforeMethod} so that
     * every log line produced during the test is tagged with the test name.
     * In a 500-thread parallel run this is what keeps log files readable.</p>
     *
     * @param testName  the {@code @Test} method name
     * @param className the simple name of the test class
     */
    public static void setTestContext(String testName, String className) {
        ThreadContext.put(MDC_TEST_NAME,  testName  != null ? testName  : "unknown");
        ThreadContext.put(MDC_CLASS_NAME, className != null ? className : "unknown");
        ThreadContext.put(MDC_THREAD_ID,  String.valueOf(Thread.currentThread().getId()));
        ThreadContext.put(MDC_START_TIME, LocalDateTime.now().format(TIMESTAMP_FMT));
    }

    /**
     * Convenience overload — sets test name only (class name defaults to thread name).
     *
     * @param testName the {@code @Test} method name
     */
    public static void setTestContext(String testName) {
        setTestContext(testName, Thread.currentThread().getName());
    }

    /**
     * Add a custom key-value pair to the current thread's MDC.
     * Useful for tagging logs with environment, browser, or data set info.
     *
     * @param key   MDC key (referenced in log4j2.xml as %X{key})
     * @param value MDC value
     */
    public static void putContext(String key, String value) {
        ThreadContext.put(key, value != null ? value : "");
    }

    /**
     * Remove a single custom key from the current thread's MDC.
     *
     * @param key the MDC key to remove
     */
    public static void removeContext(String key) {
        ThreadContext.remove(key);
    }

    /**
     * Clear all MDC entries for the current thread.
     * Must be called in {@code @AfterMethod} to prevent context leaks
     * when TestNG reuses threads from a pool.
     */
    public static void clearTestContext() {
        ThreadContext.clearAll();
    }

    /**
     * Return the current MDC value for the given key, or {@code ""} if absent.
     *
     * @param key MDC key
     * @return current value or empty string
     */
    public static String getContext(String key) {
        String val = ThreadContext.get(key);
        return val != null ? val : "";
    }

    // ================================================================== //
    //  Standard log levels
    // ================================================================== //

    /**
     * Log an informational message.
     * Use for high-level lifecycle events (driver start, navigation, suite init).
     */
    public static void info(String message) {
        LOGGER.info(message);
    }

    /**
     * Log a debug message.
     * Use for low-level details (element descriptions, wait conditions, JS calls).
     * Suppressed at INFO level in production — enable via {@link #setLogLevel}.
     */
    public static void debug(String message) {
        LOGGER.debug(message);
    }

    /**
     * Log a warning.
     * Use for recoverable issues (self-healing triggered, retry attempted,
     * optional element not found).
     */
    public static void warn(String message) {
        LOGGER.warn(message);
    }

    /**
     * Log an error message without an exception.
     * Use for non-fatal failures that still produce a test result.
     */
    public static void error(String message) {
        LOGGER.error(message);
    }

    /**
     * Log an error message with an associated exception.
     * The full stack trace is written to the file appender.
     *
     * @param message   human-readable description
     * @param throwable the caught exception
     */
    public static void error(String message, Throwable throwable) {
        LOGGER.error(message, throwable);
    }

    /**
     * Log a fatal error — framework cannot continue.
     * Typically used in {@link com.project.engine.FrameworkInitializer}
     * for unrecoverable startup failures.
     *
     * @param message   human-readable description
     * @param throwable the root cause
     */
    public static void fatal(String message, Throwable throwable) {
        LOGGER.fatal(message, throwable);
    }

    // ================================================================== //
    //  Structured test-lifecycle markers
    // ================================================================== //

    /**
     * Mark the start of a named test.
     * Emitted automatically by {@link com.project.engine.TestManager}.
     *
     * @param testName test method name
     */
    public static void testStart(String testName) {
        LOGGER.info(PREFIX_START + "TEST: " + testName
            + "  [thread=" + Thread.currentThread().getName() + "]");
    }

    /**
     * Mark the end of a named test along with its outcome.
     *
     * @param testName test method name
     * @param outcome  "PASS", "FAIL", or "SKIP"
     * @param durationMs elapsed time in milliseconds
     */
    public static void testEnd(String testName, String outcome, long durationMs) {
        LOGGER.info(PREFIX_END + "TEST: " + testName
            + "  outcome=" + outcome
            + "  duration=" + durationMs + "ms");
    }

    /**
     * Log a named test step.
     * Every call to this method appears in both the log file and
     * the active report backend (via {@link com.project.reporting.ReportManager}).
     *
     * @param stepDescription human-readable step description
     */
    public static void step(String stepDescription) {
        LOGGER.info(PREFIX_STEP + stepDescription);
    }

    /**
     * Log a test-pass result.
     * Called by {@link com.project.engine.TestManager} on {@code ITestResult.SUCCESS}.
     *
     * @param message pass message or test name
     */
    public static void pass(String message) {
        LOGGER.info(PREFIX_PASS + message);
    }

    /**
     * Log a test-failure result.
     * Called by {@link com.project.engine.TestManager} on {@code ITestResult.FAILURE}.
     *
     * @param message failure description
     */
    public static void fail(String message) {
        LOGGER.error(PREFIX_FAIL + message);
    }

    /**
     * Log a test-skip result.
     * Called by {@link com.project.engine.TestManager} on {@code ITestResult.SKIP}.
     *
     * @param message skip reason
     */
    public static void skip(String message) {
        LOGGER.warn(PREFIX_SKIP + message);
    }

    /**
     * Log an assertion pass inline with a test step.
     * Keeps assertion results visible in the log without a reporting library.
     *
     * @param assertionDescription what was asserted
     * @param expected             expected value (toString)
     * @param actual               actual value (toString)
     */
    public static void assertPass(String assertionDescription, Object expected, Object actual) {
        LOGGER.info(PREFIX_PASS + "ASSERT: " + assertionDescription
            + "  expected=[" + expected + "]  actual=[" + actual + "]");
    }

    /**
     * Log an assertion failure inline.
     *
     * @param assertionDescription what was asserted
     * @param expected             expected value (toString)
     * @param actual               actual value (toString)
     */
    public static void assertFail(String assertionDescription, Object expected, Object actual) {
        LOGGER.error(PREFIX_FAIL + "ASSERT: " + assertionDescription
            + "  expected=[" + expected + "]  actual=[" + actual + "]");
    }

    /**
     * Log an outbound API call at INFO level.
     *
     * @param method HTTP method (GET, POST, …)
     * @param url    full request URL
     */
    public static void apiCall(String method, String url) {
        LOGGER.info(PREFIX_API + method + " " + url);
    }

    /**
     * Log an API response status code.
     *
     * @param method     HTTP method
     * @param url        request URL
     * @param statusCode HTTP response status
     * @param durationMs round-trip time in milliseconds
     */
    public static void apiResponse(String method, String url, int statusCode, long durationMs) {
        LOGGER.info(PREFIX_API + method + " " + url
            + "  status=" + statusCode + "  duration=" + durationMs + "ms");
    }

    // ================================================================== //
    //  Banner / separator helpers
    // ================================================================== //

    /**
     * Emit a prominent section separator to the log.
     * Useful for marking suite start/end and phase boundaries.
     *
     * @param title text to display in the banner
     */
    public static void banner(String title) {
        String line  = "=".repeat(60);
        String padded = centerPad(title, 60);
        LOGGER.info(line);
        LOGGER.info(padded);
        LOGGER.info(line);
    }

    /**
     * Emit a lighter divider line — useful between test classes.
     *
     * @param label short label for the divider
     */
    public static void divider(String label) {
        LOGGER.info("--- " + label + " " + "-".repeat(Math.max(0, 55 - label.length())));
    }

    // ================================================================== //
    //  Runtime configuration
    // ================================================================== //

    /**
     * Change the log level of the framework logger at runtime.
     *
     * <p>Useful in CI when you want DEBUG output for a failing build
     * without editing log4j2.xml:</p>
     * <pre>
     *   mvn test -Dlog.level=DEBUG
     * </pre>
     *
     * <p>Then in a base-test {@code @BeforeSuite}:</p>
     * <pre>
     *   String level = System.getProperty("log.level", "INFO");
     *   LoggerManager.setLogLevel(level);
     * </pre>
     *
     * @param level case-insensitive level name: TRACE, DEBUG, INFO, WARN, ERROR, OFF
     */
    public static void setLogLevel(String level) {
        try {
            Level log4jLevel = Level.toLevel(level.toUpperCase(), Level.INFO);
            Configurator.setLevel(FRAMEWORK_LOGGER_NAME, log4jLevel);
            LOGGER.info("Log level changed to: " + log4jLevel);
        } catch (Exception e) {
            LOGGER.warn("Could not set log level to '" + level + "': " + e.getMessage());
        }
    }

    /**
     * Return {@code true} if DEBUG logging is currently active.
     * Use this to guard expensive string-building operations:
     *
     * <pre>
     *   if (LoggerManager.isDebugEnabled()) {
     *       LoggerManager.debug("Heavy detail: " + buildExpensiveString());
     *   }
     * </pre>
     */
    public static boolean isDebugEnabled() {
        return LOGGER.isDebugEnabled();
    }

    /**
     * Return {@code true} if TRACE logging is currently active.
     */
    public static boolean isTraceEnabled() {
        return LOGGER.isTraceEnabled();
    }

    // ================================================================== //
    //  Private helpers
    // ================================================================== //

    private static String centerPad(String text, int width) {
        if (text.length() >= width) return text;
        int totalPad = width - text.length();
        int leftPad  = totalPad / 2;
        int rightPad = totalPad - leftPad;
        return " ".repeat(leftPad) + text + " ".repeat(rightPad);
    }
}

