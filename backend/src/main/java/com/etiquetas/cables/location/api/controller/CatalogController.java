package com.etiquetas.cables.location.api.controller;

import com.etiquetas.cables.location.application.usecase.CatalogUseCase;
import com.etiquetas.cables.location.domain.model.CatalogoItem;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalogos")
public class CatalogController {

    private final CatalogUseCase catalogs;

    public CatalogController(CatalogUseCase catalogs) {
        this.catalogs = catalogs;
    }

    @GetMapping("/{clave}")
    public List<CatalogoItem> items(@PathVariable("clave") String clave) {
        return catalogs.items(clave);
    }
}
