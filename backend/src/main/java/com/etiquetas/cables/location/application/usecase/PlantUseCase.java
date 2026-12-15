package com.etiquetas.cables.location.application.usecase;

import com.etiquetas.cables.location.application.dto.CreateEquipoRequest;
import com.etiquetas.cables.location.application.dto.CreateUbicacionRequest;
import com.etiquetas.cables.location.domain.model.Equipo;
import com.etiquetas.cables.location.domain.model.Puerto;
import com.etiquetas.cables.location.domain.model.Ubicacion;
import java.util.List;

public interface PlantUseCase {

    List<Ubicacion> locations();

    Ubicacion createLocation(CreateUbicacionRequest request);

    List<Equipo> searchEquipos(String text);

    Equipo createEquipo(CreateEquipoRequest request);

    List<Puerto> puertos(long equipoId);
}
