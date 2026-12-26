package com.aiworldengine.shared.web;

import com.aiworldengine.shared.error.BusinessException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Plain tables as .xlsx files: every cell is text, the first row names the columns. */
public final class ExcelFile {
    private static final MediaType TYPE =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private ExcelFile() {
    }

    /**
     * @param maxRows rows with the heading; one more is an error, so that nothing gets left out silently
     * @return the first sheet, trimmed, with every row of the same length
     */
    public static List<List<String>> read(InputStream file, int columns, int maxRows) {
        try (XSSFWorkbook book = new XSSFWorkbook(file)) {
            Sheet sheet = book.getSheetAt(0);
            DataFormatter format = new DataFormatter();
            List<List<String>> rows = new ArrayList<>();
            for (int i = 0; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                List<String> cells = new ArrayList<>();
                for (int c = 0; c < columns; c++) {
                    cells.add(row == null ? "" : format.formatCellValue(row.getCell(c)).strip());
                }
                // Formatted but empty rows at the end are common in files made by hand.
                if (rows.size() >= maxRows && cells.stream().anyMatch(cell -> !cell.isEmpty())) {
                    throw new BusinessException("VALIDATION_ERROR", "一次最多导入 " + (maxRows - 1) + " 行，请分成几个文件");
                }
                if (rows.size() < maxRows) {
                    rows.add(cells);
                }
            }
            return rows;
        } catch (BusinessException ex) {
            throw ex;
        } catch (IOException | RuntimeException unreadable) {
            throw new BusinessException("VALIDATION_ERROR", "打不开这个文件，请用 .xlsx 格式的 Excel 文件");
        }
    }

    /** @param widths of the columns, in letters */
    public static byte[] write(String name, List<String> columns, int[] widths, List<List<String>> rows) {
        try (XSSFWorkbook book = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = book.createSheet(name);
            CellStyle heading = book.createCellStyle();
            Font bold = book.createFont();
            bold.setBold(true);
            heading.setFont(bold);
            heading.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            heading.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle text = book.createCellStyle();
            text.setWrapText(true);
            text.setVerticalAlignment(VerticalAlignment.TOP);
            fill(sheet.createRow(0), columns, heading);
            for (int i = 0; i < rows.size(); i++) {
                fill(sheet.createRow(i + 1), rows.get(i), text);
            }
            for (int c = 0; c < widths.length; c++) {
                sheet.setColumnWidth(c, widths[c] * 256);
            }
            sheet.createFreezePane(0, 1);
            book.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /** Text cells are never calculated, so a name such as "=1+1" stays what it is. */
    private static void fill(Row row, List<String> values, CellStyle style) {
        for (int c = 0; c < values.size(); c++) {
            Cell cell = row.createCell(c);
            cell.setCellValue(values.get(c));
            cell.setCellStyle(style);
        }
    }

    public static ResponseEntity<byte[]> download(String fileName, byte[] file) {
        return ResponseEntity.ok().contentType(TYPE).header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(fileName, StandardCharsets.UTF_8).build().toString()).body(file);
    }
}
