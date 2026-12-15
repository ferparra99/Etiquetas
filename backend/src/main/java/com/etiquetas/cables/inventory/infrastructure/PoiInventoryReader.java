package com.etiquetas.cables.inventory.infrastructure;

import com.etiquetas.cables.inventory.domain.model.ImportColumn;
import com.etiquetas.cables.inventory.domain.model.ImportRow;
import com.etiquetas.cables.inventory.domain.port.InventoryReader;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

/** Lee la primera hoja de un .xlsx: la primera fila no vacía es el encabezado y el resto son filas de datos. */
@Component
public class PoiInventoryReader implements InventoryReader {

    static final int MAX_ROWS = 20_000;

    @Override
    public List<ImportRow> read(InputStream input) {
        try (Workbook workbook = WorkbookFactory.create(input)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            int headerIndex = findHeaderRow(sheet);
            Map<Integer, ImportColumn> columns = headerColumns(sheet.getRow(headerIndex), formatter, evaluator);
            if (!columns.containsValue(ImportColumn.MARQUILLA)) {
                throw new InvalidInputException("No encuentro la columna «Marquilla» en el encabezado de la primera hoja. "
                        + "Descarga la plantilla para ver las columnas esperadas");
            }
            return dataRows(sheet, headerIndex, columns, formatter, evaluator);
        } catch (InvalidInputException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InvalidInputException("No se pudo leer el archivo: debe ser un Excel .xlsx válido");
        }
    }

    private static int findHeaderRow(Sheet sheet) {
        for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row != null && row.getPhysicalNumberOfCells() > 0) {
                return i;
            }
        }
        throw new InvalidInputException("La primera hoja del archivo está vacía");
    }

    private static Map<Integer, ImportColumn> headerColumns(Row header, DataFormatter formatter, FormulaEvaluator evaluator) {
        Map<Integer, ImportColumn> columns = new HashMap<>();
        for (Cell cell : header) {
            ImportColumn.fromHeader(formatter.formatCellValue(cell, evaluator))
                    .ifPresent(column -> columns.putIfAbsent(cell.getColumnIndex(), column));
        }
        return columns;
    }

    private static List<ImportRow> dataRows(Sheet sheet, int headerIndex, Map<Integer, ImportColumn> columns,
            DataFormatter formatter, FormulaEvaluator evaluator) {
        List<ImportRow> rows = new ArrayList<>();
        for (int i = headerIndex + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }
            Map<ImportColumn, String> values = new EnumMap<>(ImportColumn.class);
            columns.forEach((index, column) -> {
                String text = formatter.formatCellValue(row.getCell(index), evaluator).trim();
                if (!text.isEmpty()) {
                    values.putIfAbsent(column, text);
                }
            });
            if (values.isEmpty()) {
                continue;
            }
            if (rows.size() >= MAX_ROWS) {
                throw new InvalidInputException("El archivo tiene más de " + MAX_ROWS + " filas de datos");
            }
            rows.add(new ImportRow(i + 1, values));
        }
        return rows;
    }
}
