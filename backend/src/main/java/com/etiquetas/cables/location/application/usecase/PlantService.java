package com.etiquetas.cables.location.application.usecase;

import static com.etiquetas.cables.shared.constants.CatalogKeys.TIPO_EQUIPO;
import static com.etiquetas.cables.shared.constants.CatalogKeys.TIPO_UBICACION;

import com.etiquetas.cables.cable.domain.port.TextNormalizer;
import com.etiquetas.cables.location.application.dto.CreateEquipoRequest;
import com.etiquetas.cables.location.application.dto.CreateUbicacionRequest;
import com.etiquetas.cables.location.domain.model.Equipo;
import com.etiquetas.cables.location.domain.model.Puerto;
import com.etiquetas.cables.location.domain.model.Ubicacion;
import com.etiquetas.cables.location.domain.port.CatalogRepository;
import com.etiquetas.cables.location.domain.port.PlantRepository;
import com.etiquetas.cables.project.domain.port.ProjectContext;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import com.etiquetas.cables.shared.exception.NotFoundException;
import com.etiquetas.cables.shared.logging.LogFeature;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PlantService implements PlantUseCase {

    static final int MAX_LOCATION_CODE = 40;
    static final int MAX_EQUIPO_CODE = 80;
    static final int SEARCH_LIMIT = 30;

    private final PlantRepository plant;
    private final CatalogRepository catalogs;
    private final ProjectContext project;
    private final TextNormalizer normalizer;

    public PlantService(PlantRepository plant, CatalogRepository catalogs, ProjectContext project, TextNormalizer normalizer) {
        this.plant = plant;
        this.catalogs = catalogs;
        this.project = project;
        this.normalizer = normalizer;
    }

    @Override
    @LogFeature("location.list")
    public List<Ubicacion> locations() {
        return plant.findLocations(project.activeProjectId());
    }

    @Override
    @LogFeature("location.create")
    public Ubicacion createLocation(CreateUbicacionRequest request) {
        long projectId = project.activeProjectId();
        String codigo = requiredCode(request.codigo(), "El código de la ubicación", MAX_LOCATION_CODE);
        long tipoId = requiredType(projectId, request.tipoId(), TIPO_UBICACION, "tipo de ubicación");
        return plant.createLocation(projectId, tipoId, codigo, blankToNull(request.nombre()), blankToNull(request.alias()));
    }

    @Override
    @LogFeature("equipo.search")
    public List<Equipo> searchEquipos(String text) {
        return plant.searchEquipos(project.activeProjectId(), text == null ? "" : text.trim(), SEARCH_LIMIT);
    }

    @Override
    @LogFeature("equipo.create")
    public Equipo createEquipo(CreateEquipoRequest request) {
        long projectId = project.activeProjectId();
        String codigo = requiredCode(request.codigo(), "El código del equipo", MAX_EQUIPO_CODE);
        long tipoId = requiredType(projectId, request.tipoId(), TIPO_EQUIPO, "tipo de equipo");
        Long ubicacionId = resolveLocation(projectId, request);
        return plant.createEquipo(projectId, tipoId, ubicacionId, codigo);
    }

    @Override
    @LogFeature("puerto.list")
    public List<Puerto> puertos(long equipoId) {
        long projectId = project.activeProjectId();
        plant.findEquipo(projectId, equipoId).orElseThrow(() -> new NotFoundException("El equipo no existe"));
        return plant.findPuertos(projectId, equipoId);
    }

    private Long resolveLocation(long projectId, CreateEquipoRequest request) {
        if (request.ubicacionId() != null) {
            return request.ubicacionId();
        }
        if (request.ubicacionCodigo() == null || request.ubicacionCodigo().isBlank()) {
            return null;
        }
        String codigo = requiredCode(request.ubicacionCodigo(), "El código de la ubicación", MAX_LOCATION_CODE);
        return plant.findLocationByCode(projectId, codigo).map(Ubicacion::id).orElseGet(() -> {
            long tipoId = requiredType(projectId, request.ubicacionTipoId(), TIPO_UBICACION,
                    "tipo de la ubicación nueva «" + codigo + "»");
            return plant.createLocation(projectId, tipoId, codigo, null, null).id();
        });
    }

    private long requiredType(long projectId, Long tipoId, String clave, String label) {
        if (tipoId == null || !catalogs.itemBelongsTo(projectId, tipoId, clave)) {
            throw new InvalidInputException("Elige un " + label + " válido");
        }
        return tipoId;
    }

    private String requiredCode(String raw, String label, int max) {
        String code = raw == null ? "" : normalizer.apply(raw);
        if (code.isBlank()) {
            throw new InvalidInputException(label + " es obligatorio");
        }
        if (code.length() > max) {
            throw new InvalidInputException(label + " no puede pasar de " + max + " caracteres");
        }
        return code;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
