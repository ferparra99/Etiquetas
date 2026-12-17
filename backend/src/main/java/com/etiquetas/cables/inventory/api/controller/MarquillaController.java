package com.etiquetas.cables.inventory.api.controller;

import com.etiquetas.cables.inventory.application.dto.MarquillaRequest;
import com.etiquetas.cables.inventory.application.usecase.MarquillaUseCase;
import com.etiquetas.cables.inventory.domain.model.Marquilla;
import com.etiquetas.cables.inventory.domain.model.MarquillaResumen;
import com.etiquetas.cables.shared.base.PageResult;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Alta, edición y consulta de marquillas del proyecto activo (formulario de la app). */
@RestController
@RequestMapping("/api/marquillas")
public class MarquillaController {

    private final MarquillaUseCase marquillas;

    public MarquillaController(MarquillaUseCase marquillas) {
        this.marquillas = marquillas;
    }

    @GetMapping
    public PageResult<MarquillaResumen> search(
            @RequestParam(name = "q", defaultValue = "") String text,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {
        return marquillas.search(text, page, size);
    }

    @GetMapping("/{id}")
    public Marquilla get(@PathVariable("id") long id) {
        return marquillas.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Marquilla create(@RequestBody MarquillaRequest request) {
        return marquillas.create(request);
    }

    @PutMapping("/{id}")
    public Marquilla update(@PathVariable("id") long id, @RequestBody MarquillaRequest request) {
        return marquillas.update(id, request);
    }
}
