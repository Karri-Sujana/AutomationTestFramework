package com.project.ai;

import com.project.utils.LoggerManager;
import com.project.utils.ScreenshotUtils;
import org.openqa.selenium.*;
import org.openqa.selenium.NoSuchElementException;

import java.util.*;

/**
 * Failure Analyzer: categorises test failures and provides actionable
 * diagnostic information to reduce MTTR (mean time to resolve).
 *
 * <p>For each failure, the analyser:</p>
 * <ol>
 *   <li>Classifies the root cause from the exception chain</li>
 *   <li>Captures a screenshot and page source snapshot</li>
 *   <li>Emits structured diagnostic output to the log</li>
 *   <li>Returns a {@link FailureReport} that reporters can attach</li>
 * </ol>
 */
public class FailureAnalyzer {

    /** Enumeration of known failure categories. */
    public enum FailureCategory {
        ELEMENT_NOT_FOUND,
        STALE_ELEMENT,
        ELEMENT_NOT_CLICKABLE,
        TIMEOUT,
        ASSERTION_FAILURE,
        PAGE_LOAD_FAILURE,
        JAVASCRIPT_ERROR,
        NETWORK_ERROR,
        BROWSER_CRASH,
        DATA_ISSUE,
        FRAMEWORK_ERROR,
        UNKNOWN
    }

    /** Structured diagnostic report produced for each failure. */
    public static class FailureReport {
        private final FailureCategory category;
        private final String message;
        private final String suggestion;
        private final String screenshotPath;
        private final String currentUrl;
        private final String pageTitle;
        private final Map<String, String> context;

        public FailureReport(FailureCategory category, String message,
                             String suggestion, String screenshotPath,
                             String currentUrl, String pageTitle,
                             Map<String, String> context) {
            this.category       = category;
            this.message        = message;
            this.suggestion     = suggestion;
            this.screenshotPath = screenshotPath;
            this.currentUrl     = currentUrl;
            this.pageTitle      = pageTitle;
            this.context        = context;
        }

        public FailureCategory getCategory()    { return category;       }
        public String getMessage()               { return message;        }
        public String getSuggestion()            { return suggestion;     }
        public String getScreenshotPath()        { return screenshotPath; }
        public String getCurrentUrl()            { return currentUrl;     }
        public String getPageTitle()             { return pageTitle;      }
        public Map<String, String> getContext()  { return context;        }

        @Override
        public String toString() {
            return String.format(
                "[FailureReport] category=%s | url=%s | suggestion=%s",
                category, currentUrl, suggestion
            );
        }
    }

    // ------------------------------------------------------------------ //
    //  Public API
    // ------------------------------------------------------------------ //

    /**
     * Analyse a test failure and produce a structured diagnostic report.
     *
     * @param testName  the test that failed
     * @param throwable the caught exception
     * @param driver    the active WebDriver (may be null if driver crashed)
     * @return a {@link FailureReport} with diagnostics
     */
    public FailureReport analyse(String testName, Throwable throwable, WebDriver driver) {
        LoggerManager.error("Analysing failure for test: " + testName);

        FailureCategory category  = categorise(throwable);
        String message            = buildMessage(throwable);
        String suggestion         = buildSuggestion(category, throwable);
        String screenshotPath     = captureScreenshot(testName, driver);
        String currentUrl         = safeGetUrl(driver);
        String pageTitle          = safeGetTitle(driver);
        Map<String, String> ctx   = buildContext(throwable, driver);

        FailureReport report = new FailureReport(
            category, message, suggestion, screenshotPath, currentUrl, pageTitle, ctx
        );

        logReport(report);
        return report;

    }

    // ------------------------------------------------------------------ //
    //  Failure categorisation
    // ------------------------------------------------------------------ //

    private FailureCategory categorise(Throwable t) {
        if (t == null) return FailureCategory.UNKNOWN;

        // Walk the entire cause chain
        Throwable cause = t;
        while (cause != null) {
            if (cause instanceof NoSuchElementException)           return FailureCategory.ELEMENT_NOT_FOUND;
            if (cause instanceof StaleElementReferenceException)   return FailureCategory.STALE_ELEMENT;
            if (cause instanceof ElementNotInteractableException)  return FailureCategory.ELEMENT_NOT_CLICKABLE;
            if (cause instanceof ElementClickInterceptedException) return FailureCategory.ELEMENT_NOT_CLICKABLE;
            if (cause instanceof TimeoutException)                  return FailureCategory.TIMEOUT;
            if (cause instanceof AssertionError)                    return FailureCategory.ASSERTION_FAILURE;
            if (cause instanceof JavascriptException)               return FailureCategory.JAVASCRIPT_ERROR;
            if (cause instanceof WebDriverException) {
                String msg = cause.getMessage();
                if (msg != null) {
                    if (msg.contains("net::ERR"))       return FailureCategory.NETWORK_ERROR;
                    if (msg.contains("chrome not reachable")
                     || msg.contains("session not created")) return FailureCategory.BROWSER_CRASH;
                    if (msg.contains("loading"))         return FailureCategory.PAGE_LOAD_FAILURE;
                }
            }
            cause = cause.getCause();
        }



        String msg = t.getClass().getSimpleName().toLowerCase();
        if (msg.contains("data") || msg.contains("null"))    return FailureCategory.DATA_ISSUE;
        if (msg.contains("framework") || msg.contains("init")) return FailureCategory.FRAMEWORK_ERROR;

        return FailureCategory.UNKNOWN;
    }

    private String buildSuggestion(FailureCategory category, Throwable t) {
        switch (category) {
            case ELEMENT_NOT_FOUND:
                return "Check if locator is still valid. Consider enabling SelfHealingManager. " +
                       "Verify the element is in the correct frame or shadow DOM.";
            case STALE_ELEMENT:
                return "The DOM was modified after the element was found. " +
                       "Use SelfHealingManager.healStaleElement() or re-locate before use.";
            case ELEMENT_NOT_CLICKABLE:
                return "Element may be covered by an overlay or not yet interactive. " +
                       "Try scrollIntoView() first, or use jsClick() as fallback.";
            case TIMEOUT:
                return "Increase explicit wait in config (explicit.wait.seconds) " +
                       "or check for application performance issues.";
            case ASSERTION_FAILURE:
                return "Verify the expected value in test data. Check for environment-specific differences.";
            case JAVASCRIPT_ERROR:
                return "Check browser console for JS errors. The page may have a script failure.";
            case NETWORK_ERROR:
                return "Check application server status and network connectivity.";
            case BROWSER_CRASH:
                return "Restart the browser session. Check for memory/resource limits.";
            case PAGE_LOAD_FAILURE:
                return "Increase page.load.timeout.seconds in config. Check server response time.";
            case DATA_ISSUE:
                return "Verify test data files exist and have correct format.";
            default:
                return "Review stack trace and logs for root cause.";
        }
    }

    // ------------------------------------------------------------------ //
    //  Helper methods
    // ------------------------------------------------------------------ //

    private String buildMessage(Throwable t) {
        if (t == null) return "Unknown failure";
        StringBuilder sb = new StringBuilder();
        sb.append(t.getClass().getSimpleName()).append(": ").append(t.getMessage());
        if (t.getCause() != null) {
            sb.append(" | Caused by: ")
              .append(t.getCause().getClass().getSimpleName())
              .append(": ").append(t.getCause().getMessage());
        }
        return sb.toString();
    }

    private String captureScreenshot(String testName, WebDriver driver) {
        if (driver == null) return null;
        try {
            return ScreenshotUtils.captureOnFailure(testName);
        } catch (Exception e) {
            LoggerManager.warn("Could not capture failure screenshot: " + e.getMessage());
            return null;
        }
    }

    private String safeGetUrl(WebDriver driver) {
        try { return driver != null ? driver.getCurrentUrl() : "unavailable"; }
        catch (Exception e) { return "unavailable"; }
    }

    private String safeGetTitle(WebDriver driver) {
        try { return driver != null ? driver.getTitle() : "unavailable"; }
        catch (Exception e) { return "unavailable"; }
    }

    private Map<String, String> buildContext(Throwable t, WebDriver driver) {
        Map<String, String> ctx = new LinkedHashMap<>();
        ctx.put("thread",    Thread.currentThread().getName());
        ctx.put("timestamp", String.valueOf(System.currentTimeMillis()));
        if (t != null && t.getStackTrace().length > 0) {
            StackTraceElement top = t.getStackTrace()[0];
            ctx.put("failAt", top.getClassName() + "." + top.getMethodName() + ":" + top.getLineNumber());
        }
        return ctx;
    }

    private void logReport(FailureReport report) {
        LoggerManager.error("┌─ FAILURE ANALYSIS ─────────────────────────────────");
        LoggerManager.error("│ Category  : " + report.getCategory());
        LoggerManager.error("│ Message   : " + report.getMessage());
        LoggerManager.error("│ URL       : " + report.getCurrentUrl());
        LoggerManager.error("│ Suggestion: " + report.getSuggestion());
        if (report.getScreenshotPath() != null) {
            LoggerManager.error("│ Screenshot: " + report.getScreenshotPath());
        }
        LoggerManager.error("└────────────────────────────────────────────────────");
    }
}
