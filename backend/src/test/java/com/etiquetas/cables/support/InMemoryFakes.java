package com.etiquetas.cables.support;

import com.etiquetas.cables.cable.domain.port.TextNormalizer;
import com.etiquetas.cables.cable.domain.service.CollapseSpacesNormalizer;
import com.etiquetas.cables.cable.domain.service.TextNormalizationChain;
import com.etiquetas.cables.cable.domain.service.UppercaseNormalizer;
import com.etiquetas.cables.inventory.domain.model.ImportIssue;
import com.etiquetas.cables.inventory.domain.model.ImportSummary;
import com.etiquetas.cables.inventory.domain.model.Marquilla;
import com.etiquetas.cables.inventory.domain.model.MarquillaDraft;
import com.etiquetas.cables.inventory.domain.model.MarquillaResumen;
import com.etiquetas.cables.inventory.domain.port.ImportRepository;
import com.etiquetas.cables.inventory.domain.port.MarquillaRepository;
import com.etiquetas.cables.label.domain.model.LabelFormat;
import com.etiquetas.cables.label.domain.port.LabelFormatRepository;
import com.etiquetas.cables.location.domain.model.CatalogoItem;
import com.etiquetas.cables.location.domain.model.Equipo;
import com.etiquetas.cables.location.domain.model.Puerto;
import com.etiquetas.cables.location.domain.model.Ubicacion;
import com.etiquetas.cables.location.domain.port.CatalogRepository;
import com.etiquetas.cables.location.domain.port.PlantRepository;
import com.etiquetas.cables.shared.base.PageResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Dobles en memoria de los puertos: las pruebas de los casos de uso no necesitan base de datos ni Mockito. */
public final class InMemoryFakes {

    public static final long PROJECT_ID = 1L;
    public static final long CABLE_TYPE_D = 10L;

    private InMemoryFakes() {
    }

    public static TextNormalizer normalizer() {
        return new TextNormalizationChain(List.of(new UppercaseNormalizer(), new CollapseSpacesNormalizer()));
    }

    public static final class Formats implements LabelFormatRepository {
        public final List<LabelFormat> formats = new ArrayList<>();

        @Override
        public List<LabelFormat> findActive(long projectId) {
            return List.copyOf(formats);
        }
    }

    public static final class Catalogs implements CatalogRepository {
        @Override
        public List<CatalogoItem> findItems(long projectId, String clave) {
            return List.of(new CatalogoItem(CABLE_TYPE_D, "D", "Datos"), new CatalogoItem(11L, "V", "Video"));
        }

        @Override
        public boolean itemBelongsTo(long projectId, long itemId, String clave) {
            return itemId == CABLE_TYPE_D || itemId == 11L;
        }
    }

    /** Planta con un único equipo (id 5). */
    public static final class Plant implements PlantRepository {
        @Override
        public List<Ubicacion> findLocations(long projectId) {
            return List.of();
        }

        @Override
        public Optional<Ubicacion> findLocationByCode(long projectId, String codigo) {
            return Optional.empty();
        }

        @Override
        public Ubicacion createLocation(long projectId, long tipoId, String codigo, String nombre, String alias) {
            return new Ubicacion(1L, codigo, nombre, alias, tipoId, "Rack");
        }

        @Override
        public List<Equipo> searchEquipos(long projectId, String text, int limit) {
            return List.of();
        }

        @Override
        public Optional<Equipo> findEquipo(long projectId, long equipoId) {
            return equipoId == 5L
                    ? Optional.of(new Equipo(5L, "PP A", 1L, "Patch panel", null, null))
                    : Optional.empty();
        }

        @Override
        public Equipo createEquipo(long projectId, long tipoId, Long ubicacionId, String codigo) {
            return new Equipo(6L, codigo, tipoId, "Patch panel", ubicacionId, null);
        }

        @Override
        public List<Puerto> findPuertos(long projectId, long equipoId) {
            return List.of();
        }
    }

    public static final class Marquillas implements MarquillaRepository {
        public final Map<Long, MarquillaDraft> stored = new LinkedHashMap<>();
        private long nextId = 1;

        @Override
        public PageResult<MarquillaResumen> search(long projectId, String text, int page, int size) {
            return new PageResult<>(List.of(), 0, page, size);
        }

        @Override
        public Optional<Marquilla> findById(long projectId, long id) {
            MarquillaDraft d = stored.get(id);
            return d == null ? Optional.empty() : Optional.of(new Marquilla(id, d.codigo(), d.textoCompleto(),
                    d.formatoId(), null, d.tipoCableId(), null, d.medio(), d.longitudM(), d.activo(), List.of()));
        }

        @Override
        public Optional<Long> findIdByCodigo(long projectId, String codigo) {
            return stored.entrySet().stream().filter(e -> e.getValue().codigo().equalsIgnoreCase(codigo))
                    .map(Map.Entry::getKey).findFirst();
        }

        @Override
        public long insert(long projectId, MarquillaDraft draft) {
            long id = nextId++;
            stored.put(id, draft);
            return id;
        }

        @Override
        public void update(long projectId, long id, MarquillaDraft draft, Long userId) {
            stored.put(id, draft);
        }
    }

    public static final class Imports implements ImportRepository {
        public final List<ImportIssue> issues = new ArrayList<>();
        public String lastState;
        private int total;
        private int ok;
        private int errors;

        @Override
        public long start(long projectId, String fileName) {
            return 1L;
        }

        @Override
        public void addIssues(long importId, List<ImportIssue> newIssues) {
            issues.addAll(newIssues);
        }

        @Override
        public void finish(long importId, String estado, int total, int ok, int errors) {
            this.lastState = estado;
            this.total = total;
            this.ok = ok;
            this.errors = errors;
        }

        @Override
        public Optional<ImportSummary> find(long projectId, long importId) {
            return Optional.of(new ImportSummary(importId, "prueba.xlsx", lastState, total, ok, errors,
                    Instant.EPOCH, Instant.EPOCH));
        }

        @Override
        public List<ImportSummary> latest(long projectId, int limit) {
            return List.of();
        }

        @Override
        public List<ImportIssue> issues(long importId, int limit) {
            return List.copyOf(issues);
        }
    }
}
