package com.project.utils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * SuiteDataCache — Part 17: SuiteDataMap is read ONCE at suite start and cached.
 *
 * Thread-safe: uses AtomicBoolean guard. Multiple threads can call getInstance()
 * safely without re-reading the file.
 */
public final class SuiteDataCache {

    private static final String SUITE_DATA_MAP_PATH = "testdata/SuiteDataMap.xlsx";
    private static final String SHEET_NAME          = "SuiteDataMap";

    private static volatile List<Map<String, String>> cache;
    private static final AtomicBoolean               LOADED = new AtomicBoolean(false);

    private SuiteDataCache() {}

    /**
     * Returns the cached SuiteDataMap rows. Loads from Excel on first call.
     */
    public static List<Map<String, String>> get() {
        if (!LOADED.get()) {
            synchronized (SuiteDataCache.class) {
                if (!LOADED.get()) {
                    load();
                    LOADED.set(true);
                }
            }
        }
        return cache;
    }

    private static void load() {
        try {
            cache = ExcelReader.readSheet(SUITE_DATA_MAP_PATH, SHEET_NAME);
            LoggerManager.info("[SuiteDataCache] Loaded " + cache.size()
                + " rows from SuiteDataMap.xlsx");
        } catch (Exception e) {
            LoggerManager.warn("[SuiteDataCache] Could not load SuiteDataMap.xlsx: "
                + e.getMessage() + " — data-driven tests will use empty dataset");
            cache = Collections.emptyList();
        }
    }

    /** Force reload — useful in tests. */
    public static void reload() {
        LOADED.set(false);
        cache = null;
        get();
    }
}
