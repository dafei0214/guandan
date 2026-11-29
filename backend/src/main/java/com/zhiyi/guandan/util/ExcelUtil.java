package com.zhiyi.guandan.util;

import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 通用 Excel (.xlsx) 导出、导入模板下载与批量解析工具
 */
public class ExcelUtil {

    public static void writeExcel(HttpServletResponse response, String fileName, String sheetName,
                                  List<String> headers, List<List<Object>> rows) throws IOException {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet(sheetName);
            CellStyle headerStyle = wb.createCellStyle();
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            Row headRow = sheet.createRow(0);
            headRow.setHeightInPoints(24);
            for (int i = 0; i < headers.size(); i++) {
                Cell cell = headRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 20 * 256);
            }

            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                List<Object> vals = rows.get(r);
                for (int c = 0; c < vals.size(); c++) {
                    Cell cell = row.createCell(c);
                    Object v = vals.get(c);
                    cell.setCellValue(v == null ? "" : String.valueOf(v));
                }
            }

            String encoded = URLEncoder.encode(fileName + ".xlsx", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Content-Disposition", "attachment;filename*=UTF-8''" + encoded);
            wb.write(response.getOutputStream());
            response.flushBuffer();
        }
    }

    public static List<List<String>> readExcel(MultipartFile file) throws IOException {
        List<List<String>> result = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (InputStream is = file.getInputStream(); Workbook wb = WorkbookFactory.create(is)) {
            Sheet sheet = wb.getSheetAt(0);
            int maxRow = sheet.getLastRowNum();
            for (int r = 1; r <= maxRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                int lastCell = Math.max(row.getLastCellNum(), (short) 0);
                List<String> rowData = new ArrayList<>();
                boolean hasAny = false;
                for (int c = 0; c < lastCell; c++) {
                    Cell cell = row.getCell(c);
                    String val = cell == null ? "" : formatter.formatCellValue(cell).trim();
                    if (!val.isEmpty()) hasAny = true;
                    rowData.add(val);
                }
                if (hasAny) {
                    result.add(rowData);
                }
            }
        }
        return result;
    }
}
