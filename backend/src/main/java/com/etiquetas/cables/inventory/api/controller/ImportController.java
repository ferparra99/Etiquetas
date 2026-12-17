package com.etiquetas.cables.inventory.api.controller;

import com.etiquetas.cables.inventory.application.usecase.ImportInventoryUseCase;
import com.etiquetas.cables.inventory.domain.model.ImportReport;
import com.etiquetas.cables.inventory.domain.model.ImportSummary;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Carga masiva de marquillas desde Excel (.xlsx) y consulta de cargas anteriores. */
@RestController
@RequestMapping("/api/importaciones")
public class ImportController {

    private static final int MAX_FILE_NAME = 200;

    private final ImportInventoryUseCase imports;

    public ImportController(ImportInventoryUseCase imports) {
        this.imports = imports;
    }

    @PostMapping
    public ImportReport importFile(@RequestParam("archivo") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new InvalidInputException("El archivo está vacío");
        }
        try (InputStream input = file.getInputStream()) {
            return imports.importFile(safeName(file.getOriginalFilename()), input);
        }
    }

    @GetMapping
    public List<ImportSummary> latest() {
        return imports.latest();
    }

    @GetMapping("/{id}")
    public ImportReport report(@PathVariable("id") long id) {
        return imports.report(id);
    }

    private static String safeName(String original) {
        String name = original == null ? "archivo.xlsx" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).trim();
        if (name.isEmpty()) {
            name = "archivo.xlsx";
        }
        return name.length() > MAX_FILE_NAME ? name.substring(0, MAX_FILE_NAME) : name;
    }
}
