package utils;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads test data from {@code .xlsx} workbooks using Apache POI.
 *
 * <p>Shared utility for data-driven tests. Two access styles are provided:
 * <ul>
 *   <li>{@link #getSheetData(String, String)} &mdash; returns rows as a
 *       {@code List<Map<column,value>>}, keyed by the header row. Readable and
 *       resilient to column reordering.</li>
 *   <li>{@link #getSheetDataAsArray(String, String)} &mdash; returns an
 *       {@code Object[][]} (header row excluded), the shape TestNG
 *       {@code @DataProvider} methods usually return.</li>
 * </ul>
 *
 * <p>All cells are read as strings via {@link DataFormatter} so that numbers,
 * dates and formulas come back exactly as displayed in Excel &mdash; no
 * accidental {@code 1.0} for {@code 1}.
 */
public class ExcelReader {

    private static final DataFormatter FORMATTER = new DataFormatter();

    private ExcelReader() {
        // Static utility; not instantiable.
    }

    /**
     * Reads a worksheet into a list of rows, each row a map of
     * {@code header -> cellValue}. The first row is treated as the header.
     *
     * @param filePath  path to the .xlsx file
     * @param sheetName name of the worksheet to read
     * @return one map per data row (empty list if the sheet has only a header)
     */
    public static List<Map<String, String>> getSheetData(String filePath, String sheetName) {
        List<Map<String, String>> rows = new ArrayList<>();

        try (InputStream is = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(is)) {

            Sheet sheet = requireSheet(workbook, sheetName, filePath);
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) {
                return rows;
            }

            List<String> headers = new ArrayList<>();
            for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                headers.add(FORMATTER.formatCellValue(headerRow.getCell(c)).trim());
            }

            for (int r = sheet.getFirstRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                Map<String, String> rowData = new LinkedHashMap<>();
                for (int c = 0; c < headers.size(); c++) {
                    Cell cell = row.getCell(c);
                    rowData.put(headers.get(c), FORMATTER.formatCellValue(cell).trim());
                }
                rows.add(rowData);
            }

        } catch (IOException e) {
            throw new RuntimeException("Failed to read Excel file: " + filePath, e);
        }

        return rows;
    }

    /**
     * Reads a worksheet into a 2D array of cell values, excluding the header row.
     * Convenient for returning directly from a TestNG {@code @DataProvider}.
     *
     * @param filePath  path to the .xlsx file
     * @param sheetName name of the worksheet to read
     * @return {@code Object[rowCount][colCount]} of string cell values
     */
    public static Object[][] getSheetDataAsArray(String filePath, String sheetName) {
        try (InputStream is = new FileInputStream(filePath);
             Workbook workbook = new XSSFWorkbook(is)) {

            Sheet sheet = requireSheet(workbook, sheetName, filePath);
            int firstRow = sheet.getFirstRowNum();
            int lastRow = sheet.getLastRowNum();
            int dataRowCount = Math.max(0, lastRow - firstRow);

            Row headerRow = sheet.getRow(firstRow);
            int colCount = (headerRow == null) ? 0 : headerRow.getLastCellNum();

            Object[][] data = new Object[dataRowCount][colCount];
            for (int r = 0; r < dataRowCount; r++) {
                Row row = sheet.getRow(firstRow + 1 + r);
                for (int c = 0; c < colCount; c++) {
                    Cell cell = (row == null) ? null : row.getCell(c);
                    data[r][c] = FORMATTER.formatCellValue(cell).trim();
                }
            }
            return data;

        } catch (IOException e) {
            throw new RuntimeException("Failed to read Excel file: " + filePath, e);
        }
    }

    private static Sheet requireSheet(Workbook workbook, String sheetName, String filePath) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw new IllegalArgumentException(
                    "Sheet '" + sheetName + "' not found in " + filePath);
        }
        return sheet;
    }
}
