package com.project.utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.*;

/**
 * ExcelReader — reusable Apache POI utility (Part 9).
 *
 * Capabilities:
 *   loadWorkbook(filePath)
 *   getSheetNames(workbook)
 *   readSheet(workbook, sheetName) -> List<Map<String,String>>
 *   readRows(sheet) -> List<Map<String,String>>
 *
 * First row = headers. All values returned as String.
 */
public final class ExcelReader {

    private ExcelReader() {}

    // ------------------------------------------------------------------ //
    //  Workbook loading
    // ------------------------------------------------------------------ //

    public static Workbook loadWorkbook(String filePath) {
        try (InputStream is = resolveStream(filePath)) {
            return new XSSFWorkbook(is);
        } catch (Exception e) {
            throw new RuntimeException("[ExcelReader] Cannot load workbook: " + filePath, e);
        }
    }

    /**
     * Read all rows from a sheet in a given workbook file.
     * First row is treated as the header row.
     */
    public static List<Map<String, String>> readSheet(String filePath, String sheetName) {
        LoggerManager.info("[ExcelReader] Loading: " + filePath + " | Sheet: " + sheetName);
        try (InputStream is = resolveStream(filePath);
             Workbook wb = new XSSFWorkbook(is)) {

            Sheet sheet = wb.getSheet(sheetName);
            if (sheet == null) {
                throw new IllegalArgumentException(
                    "[ExcelReader] Sheet not found: '" + sheetName + "' in " + filePath);
            }
            return readRows(sheet);
        } catch (Exception e) {
            throw new RuntimeException("[ExcelReader] Error reading sheet: " + e.getMessage(), e);
        }
    }

    public static List<Map<String, String>> readRows(Sheet sheet) {
        List<Map<String, String>> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();

        Row header = sheet.getRow(0);
        if (header == null) return rows;

        List<String> headers = new ArrayList<>();
        for (Cell cell : header) {
            headers.add(formatter.formatCellValue(cell).trim());
        }

        for (int r = 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null || isBlankRow(row)) continue;
            Map<String, String> rowMap = new LinkedHashMap<>();
            for (int c = 0; c < headers.size(); c++) {
                Cell cell = row.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
                rowMap.put(headers.get(c), cell != null ? formatter.formatCellValue(cell).trim() : "");
            }
            rows.add(rowMap);
        }

        LoggerManager.info("[ExcelReader] Loaded " + rows.size() + " rows from sheet: " + sheet.getSheetName());
        return rows;
    }

    public static List<String> getSheetNames(String filePath) {
        try (InputStream is = resolveStream(filePath);
             Workbook wb = new XSSFWorkbook(is)) {
            List<String> names = new ArrayList<>();
            for (int i = 0; i < wb.getNumberOfSheets(); i++) names.add(wb.getSheetName(i));
            return names;
        } catch (Exception e) {
            throw new RuntimeException("[ExcelReader] Cannot list sheets: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ //
    //  Private helpers
    // ------------------------------------------------------------------ //

    private static InputStream resolveStream(String filePath) throws Exception {
        // Try classpath first, then filesystem
        InputStream is = ExcelReader.class.getClassLoader().getResourceAsStream(filePath);
        if (is != null) return is;
        return new FileInputStream(filePath);
    }

    private static boolean isBlankRow(Row row) {
        DataFormatter fmt = new DataFormatter();
        for (Cell c : row) {
            if (c != null && !fmt.formatCellValue(c).trim().isEmpty()) return false;
        }
        return true;
    }
}
