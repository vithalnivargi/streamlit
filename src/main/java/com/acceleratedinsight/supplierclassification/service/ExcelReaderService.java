package com.acceleratedinsight.supplierclassification.service;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class ExcelReaderService {

    /**
     * Extracts supplier names from the uploaded Excel file.
     * Expects a column header named 'Supplier Name' (case-insensitive).
     */
    public List<String> extractSupplierNames(InputStream inputStream) throws Exception {
        List<String> suppliers = new ArrayList<>();
        try (Workbook workbook = new XSSFWorkbook(inputStream);
             ) {

            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rows = sheet.iterator();

            int supplierCol = -1;
            if (!rows.hasNext()) return suppliers;

            Row header = rows.next();
            for (Cell cell : header) {
                String v = cell.getStringCellValue();
                if (v != null && v.trim().equalsIgnoreCase("Supplier Name")) {
                    supplierCol = cell.getColumnIndex();
                    break;
                }
            }

            if (supplierCol == -1) {
                supplierCol = 0;
            }

            while (rows.hasNext()) {
                Row r = rows.next();
                Cell c = r.getCell(supplierCol);
                if (c == null) continue;
                c.setCellType(CellType.STRING);
                String name = c.getStringCellValue();
                if (name != null && !name.trim().isEmpty()) {
                    suppliers.add(name.trim());
                }
            }
        }
        return suppliers;
    }
}
