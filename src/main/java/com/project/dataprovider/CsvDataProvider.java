package com.project.dataprovider;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import com.project.config.ConfigManager;
import com.project.utils.LoggerManager;

import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.*;

/**
 * Reads test data from CSV files using OpenCSV.
 *
 * <p>Convention: first row is the header row.
 * All subsequent rows are data rows.</p>
 *
 * <p>Usage:</p>
 * <pre>
 *   CsvDataProvider provider = new CsvDataProvider("users.csv");
 *   List&lt;Map&lt;String, String&gt;&gt; rows = provider.getData();
 *
 *   // For TestNG @DataProvider:
 *   Object[][] data = provider.getDataProviderArray();
 * </pre>
 */
public class CsvDataProvider {

    private final String filePath;

    public CsvDataProvider(String fileName) {
        ConfigManager config = ConfigManager.getInstance();
        this.filePath = Paths.get(config.getTestDataPath(), fileName).toString();
    }

    public CsvDataProvider(String basePath, String fileName) {
        this.filePath = Paths.get(basePath, fileName).toString();
    }

    // ------------------------------------------------------------------ //
    //  Core read methods
    // ------------------------------------------------------------------ //

    /**
     * Read all data rows from the CSV file.
     *
     * @return list of row maps (header → cell value)
     */
    public List<Map<String, String>> getData() {
        List<Map<String, String>> data = new ArrayList<>();

        try (CSVReader reader = new CSVReader(new FileReader(filePath))) {
            List<String[]> allRows = reader.readAll();

            if (allRows == null || allRows.isEmpty()) {
                LoggerManager.warn("CSV: empty file: " + filePath);
                return data;
            }

            String[] headers = allRows.get(0);
            // Trim BOM and whitespace from headers
            for (int i = 0; i < headers.length; i++) {
                headers[i] = headers[i].trim().replaceAll("^\uFEFF", "");
            }

            for (int r = 1; r < allRows.size(); r++) {
                String[] row = allRows.get(r);
                if (isRowEmpty(row)) continue;

                Map<String, String> rowData = new LinkedHashMap<>();
                for (int c = 0; c < headers.length; c++) {
                    String value = c < row.length ? row[c].trim() : "";
                    rowData.put(headers[c], value);
                }
                data.add(rowData);
            }

            LoggerManager.info("CSV: loaded " + data.size() + " rows from: " + filePath);

        } catch (IOException | CsvException e) {
            throw new RuntimeException("Failed to read CSV file: " + filePath, e);
        }

        return data;
    }

    /**
     * Convert CSV data to a 2D Object array for TestNG {@code @DataProvider}.
     *
     * @return Object[][] where each row is {@code Object[]{Map<String,String>}}
     */
    public Object[][] getDataProviderArray() {
        List<Map<String, String>> rows = getData();
        Object[][] result = new Object[rows.size()][1];
        for (int i = 0; i < rows.size(); i++) {
            result[i][0] = rows.get(i);
        }
        return result;
    }

    /**
     * Read only rows where a specific column matches a given value.
     */
    public List<Map<String, String>> getFilteredRows(String columnName, String filterValue) {
        List<Map<String, String>> filtered = new ArrayList<>();
        for (Map<String, String> row : getData()) {
            if (filterValue.equalsIgnoreCase(row.get(columnName))) {
                filtered.add(row);
            }
        }
        return filtered;
    }

    /**
     * Read a specific column as a flat list.
     */
    public List<String> getColumn(String columnName) {
        List<String> values = new ArrayList<>();
        for (Map<String, String> row : getData()) {
            values.add(row.getOrDefault(columnName, ""));
        }
        return values;
    }

    // ------------------------------------------------------------------ //
    //  Private helpers
    // ------------------------------------------------------------------ //

    private boolean isRowEmpty(String[] row) {
        if (row == null) return true;
        for (String cell : row) {
            if (cell != null && !cell.trim().isEmpty()) return false;
        }
        return true;
    }
}
