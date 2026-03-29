package com.project.utils;

import com.project.config.ConfigManager;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * RetryAnalyzer — Part 13: configurable retry for flaky tests.
 *
 * Max retry count from config.properties: retry.count=2
 * Wired globally via RetryListener (IAnnotationTransformer).
 * Per-instance AtomicInteger ensures thread-safety in parallel runs.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final int MAX_RETRY =
        ConfigManager.getInstance().getRetryCount();

    private final AtomicInteger count = new AtomicInteger(0);

    @Override
    public boolean retry(ITestResult result) {
        int attempt = count.incrementAndGet();
        if (attempt <= MAX_RETRY) {
            LoggerManager.warn(String.format(
                "[RETRY] [%s] attempt %d / %d",
                result.getName(), attempt, MAX_RETRY));
            return true;
        }
        LoggerManager.error(String.format(
            "[RETRY] [%s] exhausted after %d attempt(s)",
            result.getName(), MAX_RETRY));
        return false;
    }

    public int getCurrentCount() { return count.get(); }
}
