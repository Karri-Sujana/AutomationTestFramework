package com.project.utils;

import java.util.*;

/**
 * SuiteDataResolver — Parts 5-7: resolves which dataset to use for a given test.
 *
 * Priority order (highest wins):
 *   P1: ClassName + MethodName both match a SuiteDataMap row
 *   P2: ClassName match, MethodName empty in map
 *   P3: MethodName match, ClassName empty in map
 *   P4: Both empty in map row → default dataset
 *
 * Columns in SuiteDataMap.xlsx:
 *   ClassName | MethodName | Workbook | SheetName
 *
 * Returns List<Map<String,String>> — each map is one row from the data workbook.
 * Multiple rows for the same method = multiple execution datasets (Part 6).
 */
public final class SuiteDataResolver {

    private static final String COL_CLASS    = "ClassName";
    private static final String COL_METHOD   = "MethodName";
    private static final String COL_WORKBOOK = "Workbook";
    private static final String COL_SHEET    = "SheetName";

    private SuiteDataResolver() {}

    /**
     * Resolve dataset for the given className + methodName.
     * Returns ALL matching rows combined (supports Part 6 multi-execution).
     */
    public static List<Map<String, String>> resolve(String className, String methodName) {
        List<Map<String, String>> suiteMap = SuiteDataCache.get();
        List<Map<String, String>> matched  = new ArrayList<>();

        // Collect all matching rule rows
        List<Map<String, String>> p1 = new ArrayList<>();  // class + method
        List<Map<String, String>> p2 = new ArrayList<>();  // class only
        List<Map<String, String>> p3 = new ArrayList<>();  // method only
        List<Map<String, String>> p4 = new ArrayList<>();  // default

        for (Map<String, String> rule : suiteMap) {
            String rClass  = rule.getOrDefault(COL_CLASS,  "").trim();
            String rMethod = rule.getOrDefault(COL_METHOD, "").trim();

            boolean classMatch  = rClass.isEmpty()  || rClass.equalsIgnoreCase(className);
            boolean methodMatch = rMethod.isEmpty() || rMethod.equalsIgnoreCase(methodName);

            if (!rClass.isEmpty() && !rMethod.isEmpty()
                && classMatch && methodMatch)              p1.add(rule);
            else if (!rClass.isEmpty() && rMethod.isEmpty()
                && classMatch)                             p2.add(rule);
            else if (rClass.isEmpty() && !rMethod.isEmpty()
                && methodMatch)                            p3.add(rule);
            else if (rClass.isEmpty() && rMethod.isEmpty()) p4.add(rule);
        }

        // Highest priority wins
        List<Map<String, String>> rules = !p1.isEmpty() ? p1
            : !p2.isEmpty() ? p2
            : !p3.isEmpty() ? p3
            : p4;

        if (rules.isEmpty()) {
            LoggerManager.warn("[SuiteDataResolver] No rule for " + className + "#" + methodName);
            return Collections.emptyList();
        }

        // Load all matching workbook/sheet combos
        for (Map<String, String> rule : rules) {
            String workbook = rule.getOrDefault(COL_WORKBOOK, "").trim();
            String sheet    = rule.getOrDefault(COL_SHEET,    "").trim();

            if (workbook.isEmpty() || sheet.isEmpty()) {
                LoggerManager.warn("[SuiteDataResolver] Missing workbook/sheet for rule: " + rule);
                continue;
            }

            try {
                String path = "testdata/" + workbook;
                List<Map<String, String>> rows = ExcelReader.readSheet(path, sheet);
                LoggerManager.info(String.format(
                    "[DATA ENGINE] Test: %s.%s | Workbook: %s | Sheet: %s | Rows: %d",
                    className, methodName, workbook, sheet, rows.size()));
                matched.addAll(rows);
            } catch (Exception e) {
                LoggerManager.error("[SuiteDataResolver] Failed to load " + workbook
                    + "/" + sheet + ": " + e.getMessage(), e);
            }
        }

        return matched;
    }

    /**
     * Convert resolved rows to Object[][] for TestNG @DataProvider.
     * Each row becomes Object[]{Map<String,String>}.
     */
    public static Object[][] toDataProviderArray(List<Map<String, String>> rows) {
        if (rows == null || rows.isEmpty()) {
            // Return one empty map so the test still executes (no-data scenario)
            return new Object[][]{{ Collections.emptyMap() }};
        }
        Object[][] result = new Object[rows.size()][1];
        for (int i = 0; i < rows.size(); i++) result[i][0] = rows.get(i);
        return result;
    }
}
