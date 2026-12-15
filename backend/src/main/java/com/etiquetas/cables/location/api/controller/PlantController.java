package com.etiquetas.cables.location.api.controller;

import com.etiquetas.cables.location.application.dto.CreateEquipoRequest;
import com.etiquetas.cables.location.application.dto.CreateUbicacionRequest;
import com.etiquetas.cables.location.application.usecase.PlantUseCase;
import com.etiquetas.cables.location.domain.model.Equipo;
import com.etiquetas.cables.location.domain.model.Puerto;
import com.etiquetas.cables.location.domain.model.Ubicacion;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Planta física: ubicaciones, equipos y puertos del proyecto activo. */
@RestController
public class PlantController {

    private final PlantUseCase plant;

    public PlantController(PlantUseCase plant) {
        this.plant = plant;
    }

    @GetMapping("/api/ubicaciones")
    public List<Ubicacion> locations() {
        return plant.locations();
    }

    @PostMapping("/api/ubicaciones")
    @ResponseStatus(HttpStatus.CREATED)
    public Ubicacion createLocation(@RequestBody CreateUbicacionRequest request) {
        return plant.createLocation(request);
    }

    @GetMapping("/api/equipos")
    public List<Equipo> searchEquipos(@RequestParam(name = "q", defaultValue = "") String text) {
        return plant.searchEquipos(text);
    }

    @PostMapping("/api/equipos")
    @ResponseStatus(HttpStatus.CREATED)
    public Equipo createEquipo(@RequestBody CreateEquipoRequest request) {
        return plant.createEquipo(request);
    }

    @GetMapping("/api/equipos/{id}/puertos")
    public List<Puerto> puertos(@PathVariable("id") long equipoId) {
        return plant.puertos(equipoId);
    }
}
