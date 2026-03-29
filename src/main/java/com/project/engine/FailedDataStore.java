package com.project.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.utils.LoggerManager;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * FailedDataStore — Part 19: stores failing test identifiers for replay.
 *
 * After suite, writes reports/failedData/failedData.json.
 * Replay: mvn test -DreplayFailed=true reads this file and re-runs only failed tests.
 */
public final class FailedDataStore {

    private static final Queue<Map<String, String>> FAILURES = new ConcurrentLinkedQueue<>();
    private static final String OUTPUT_PATH = "reports/failedData/failedData.json";

    private FailedDataStore() {}

    public static void record(String testName, Throwable cause) {
        Map<String, String> entry = new LinkedHashMap<>();
        entry.put("testName", testName);
        entry.put("failureType", cause != null ? cause.getClass().getSimpleName() : "Unknown");
        entry.put("message",     cause != null ? cause.getMessage() : "");
        entry.put("timestamp",   java.time.LocalDateTime.now().toString());
        FAILURES.add(entry);
    }

    public static void flush() {
        if (FAILURES.isEmpty()) return;
        try {
            new File("reports/failedData").mkdirs();
            new ObjectMapper().writerWithDefaultPrettyPrinter()
                .writeValue(new File(OUTPUT_PATH), FAILURES);
            LoggerManager.info("[FailedDataStore] Written: " + OUTPUT_PATH);
        } catch (Exception e) {
            LoggerManager.warn("[FailedDataStore] Could not write: " + e.getMessage());
        }
    }

    public static boolean isEmpty() { return FAILURES.isEmpty(); }
}
