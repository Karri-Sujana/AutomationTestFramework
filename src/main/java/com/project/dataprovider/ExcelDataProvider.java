package com.project.dataprovider;

import com.project.config.ConfigManager;
import com.project.utils.LoggerManager;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.*;

/**
 * Reads test data from Excel (.xlsx) files using Apache POI.
 *
 * <p>Convention: the first row of each sheet is a header row.
 * All subsequent rows are data rows. Each row becomes a
 * {@code Map<String, String>} where keys are column headers.</p>
 *
 * <p>Usage:</p>
 * <pre>
 *   ExcelDataProvider provider = new ExcelDataProvider("LoginData.xlsx");
 *   List&lt;Map&lt;String, String&gt;&gt; rows = provider.getSheetData("LoginTests");
 *
 *   // For TestNG @DataProvider:
 *   Object[][] data = provider.getDataProviderArray("LoginTests");
 * </pre>
 */
public class ExcelDataProvider {

    private final String filePath;
    private final ConfigManager config;

    public ExcelDataProvider(String fileName) {
        this.config   = ConfigManager.getInstance();
        this.filePath = Paths.get(config.getTestDataPath(), fileName).toString();
    }

    public ExcelDataProvider(String basePath, String fileName) {
        this.config   = ConfigManager.getInstance();
        this.filePath = Paths.get(basePath, fileName).toString();
    }

    // ------------------------------------------------------------------ //
    //  Core read methods
    // ------------------------------------------------------------------ //

    /**
     * Read all data rows from the named sheet.
     *
     * @param sheetName the Excel sheet tab name
     * @return list of row maps (header → cell value)
     */
    public List<Map<String, String>> getSheetData(String sheetName) {
        List<Map<String, String>> data = new ArrayList<>();

        try (FileInputStream fis      = new FileInputStream(filePath);
             Workbook workbook        = new XSSFWorkbook(fis)) {

            Sheet sheet = workbook.getSheet(sheetName);
            if (sheet == null) {
                throw new IllegalArgumentException("Sheet '" + sheetName + "' not found in: " + filePath);
            }

            Row headerRow = sheet.getRow(0);
            if (headerRow == null) {
                LoggerManager.warn("Excel: sheet '" + sheetName + "' has no header row");
                return data;
            }

            List<String> headers = extractHeaders(headerRow);
            int lastRow = sheet.getLastRowNum();

            for (int r = 1; r <= lastRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null || isRowEmpty(row)) continue;

                Map<String, String> rowData = new LinkedHashMap<>();
                for (int c = 0; c < headers.size(); c++) {
                    Cell cell = row.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                    rowData.put(headers.get(c), getCellValue(cell));
                }
                data.add(rowData);
            }

            LoggerManager.info("Excel: loaded " + data.size() + " rows from sheet '" + sheetName + "'");

        } catch (IOException e) {
            throw new RuntimeException("Failed to read Excel file: " + filePath, e);
        }
        return data;
    }

    /**
     * Convert sheet data to a 2D Object array for TestNG {@code @DataProvider}.
     *
     * @param sheetName the sheet to read
     * @return Object[][] where each row is {@code Object[]{Map<String,String>}}
     */
    public Object[][] getDataProviderArray(String sheetName) {
        List<Map<String, String>> rows = getSheetData(sheetName);
        Object[][] result = new Object[rows.size()][1];
        for (int i = 0; i < rows.size(); i++) {
            result[i][0] = rows.get(i);
        }
        return result;
    }

    /**
     * Read a single cell value by sheet name, row index (0-based), and column header.
     */
    public String getCellValue(String sheetName, int rowIndex, String columnHeader) {
        List<Map<String, String>> rows = getSheetData(sheetName);
        if (rowIndex >= rows.size()) {
            throw new IndexOutOfBoundsException("Row index " + rowIndex + " out of bounds for sheet: " + sheetName);
        }
        return rows.get(rowIndex).getOrDefault(columnHeader, "");
    }

    /**
     * Read only rows where a specific column matches a given value.
     */
    public List<Map<String, String>> getFilteredRows(String sheetName, String filterColumn, String filterValue) {
        List<Map<String, String>> filtered = new ArrayList<>();
        for (Map<String, String> row : getSheetData(sheetName)) {
            if (filterValue.equalsIgnoreCase(row.get(filterColumn))) {
                filtered.add(row);
            }
        }
        return filtered;
    }

    // ------------------------------------------------------------------ //
    //  Private helpers
    // ------------------------------------------------------------------ //

    private List<String> extractHeaders(Row headerRow) {
        List<String> headers = new ArrayList<>();
        for (Cell cell : headerRow) {
            headers.add(getCellValue(cell).trim());
        }
        return headers;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        DataFormatter formatter = new DataFormatter();
        return formatter.formatCellValue(cell).trim();
    }

    private boolean isRowEmpty(Row row) {
        for (Cell cell : row) {
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                String val = new DataFormatter().formatCellValue(cell).trim();
                if (!val.isEmpty()) return false;
            }
        }
        return true;
    }
}
