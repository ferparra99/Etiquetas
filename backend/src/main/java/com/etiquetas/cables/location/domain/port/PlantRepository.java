package com.etiquetas.cables.location.domain.port;

import com.etiquetas.cables.location.domain.model.Equipo;
import com.etiquetas.cables.location.domain.model.Puerto;
import com.etiquetas.cables.location.domain.model.Ubicacion;
import java.util.List;
import java.util.Optional;

/** Planta física del proyecto: ubicaciones, equipos y sus puertos. */
public interface PlantRepository {

    List<Ubicacion> findLocations(long projectId);

    Optional<Ubicacion> findLocationByCode(long projectId, String codigo);

    Ubicacion createLocation(long projectId, long tipoId, String codigo, String nombre, String alias);

    List<Equipo> searchEquipos(long projectId, String text, int limit);

    Optional<Equipo> findEquipo(long projectId, long equipoId);

    Equipo createEquipo(long projectId, long tipoId, Long ubicacionId, String codigo);

    List<Puerto> findPuertos(long projectId, long equipoId);
}
