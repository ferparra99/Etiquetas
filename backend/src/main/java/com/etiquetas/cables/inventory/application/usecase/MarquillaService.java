package com.etiquetas.cables.inventory.application.usecase;

import com.etiquetas.cables.cable.domain.port.TextNormalizer;
import com.etiquetas.cables.inventory.application.dto.ExtremoRequest;
import com.etiquetas.cables.inventory.application.dto.MarquillaRequest;
import com.etiquetas.cables.inventory.domain.model.ExtremoDraft;
import com.etiquetas.cables.inventory.domain.model.Marquilla;
import com.etiquetas.cables.inventory.domain.model.MarquillaDraft;
import com.etiquetas.cables.inventory.domain.model.MarquillaResumen;
import com.etiquetas.cables.inventory.domain.port.MarquillaRepository;
import com.etiquetas.cables.label.application.LabelParserFactory;
import com.etiquetas.cables.label.domain.model.ParsedLabel;
import com.etiquetas.cables.label.domain.port.LabelParser;
import com.etiquetas.cables.location.domain.port.CatalogRepository;
import com.etiquetas.cables.location.domain.port.PlantRepository;
import com.etiquetas.cables.project.domain.port.ProjectContext;
import com.etiquetas.cables.shared.base.PageResult;
import com.etiquetas.cables.shared.constants.CatalogKeys;
import com.etiquetas.cables.shared.exception.ConflictException;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import com.etiquetas.cables.shared.exception.NotFoundException;
import com.etiquetas.cables.shared.logging.LogFeature;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class MarquillaService implements MarquillaUseCase {

    static final int MAX_PAGE_SIZE = 100;

    private final MarquillaRepository marquillas;
    private final PlantRepository plant;
    private final CatalogRepository catalogs;
    private final LabelParserFactory parsers;
    private final ProjectContext project;
    private final TextNormalizer normalizer;

    public MarquillaService(MarquillaRepository marquillas, PlantRepository plant, CatalogRepository catalogs,
            LabelParserFactory parsers, ProjectContext project, TextNormalizer normalizer) {
        this.marquillas = marquillas;
        this.plant = plant;
        this.catalogs = catalogs;
        this.parsers = parsers;
        this.project = project;
        this.normalizer = normalizer;
    }

    @Override
    @LogFeature("marquilla.search")
    public PageResult<MarquillaResumen> search(String text, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return marquillas.search(project.activeProjectId(), text == null ? "" : text.trim(), Math.max(page, 0), safeSize);
    }

    @Override
    @LogFeature("marquilla.get")
    public Marquilla get(long id) {
        return marquillas.findById(project.activeProjectId(), id)
                .orElseThrow(() -> new NotFoundException("La marquilla no existe"));
    }

    @Override
    @LogFeature("marquilla.create")
    public Marquilla create(MarquillaRequest request) {
        long projectId = project.activeProjectId();
        MarquillaDraft draft = toDraft(projectId, request, parserForActiveProject(), true).draft();
        if (marquillas.findIdByCodigo(projectId, draft.codigo()).isPresent()) {
            throw new ConflictException("Ya existe una marquilla con el código " + draft.codigo());
        }
        long id = marquillas.insert(projectId, draft);
        return get(id);
    }

    @Override
    @LogFeature("marquilla.update")
    public Marquilla update(long id, MarquillaRequest request) {
        long projectId = project.activeProjectId();
        get(id);
        MarquillaDraft draft = toDraft(projectId, request, parserForActiveProject(), true).draft();
        Optional<Long> sameCode = marquillas.findIdByCodigo(projectId, draft.codigo());
        if (sameCode.isPresent() && sameCode.get() != id) {
            throw new ConflictException("Ya existe otra marquilla con el código " + draft.codigo());
        }
        marquillas.update(projectId, id, draft, null);
        return get(id);
    }

    @Override
    public UpsertResult upsert(MarquillaRequest request, LabelParser parser) {
        long projectId = project.activeProjectId();
        Drafted drafted = toDraft(projectId, request, parser, false);
        Optional<Long> existing = marquillas.findIdByCodigo(projectId, drafted.draft().codigo());
        if (existing.isPresent()) {
            marquillas.update(projectId, existing.get(), drafted.draft(), null);
            return new UpsertResult(existing.get(), false, drafted.formatMatched());
        }
        long id = marquillas.insert(projectId, drafted.draft());
        return new UpsertResult(id, true, drafted.formatMatched());
    }

    @Override
    public LabelParser parserForActiveProject() {
        return parsers.forProject(project.activeProjectId());
    }

    private record Drafted(MarquillaDraft draft, boolean formatMatched) {
    }

    private Drafted toDraft(long projectId, MarquillaRequest request, LabelParser parser, boolean fullReplace) {
        MarquillaValidator.validate(request);
        String texto = normalizer.apply(request.textoCompleto());
        Optional<ParsedLabel> parsed = parser.parse(texto);
        String codigo = isBlank(request.codigo())
                ? normalizer.apply(parsed.map(p -> p.codeOr(texto)).orElse(texto))
                : normalizer.apply(request.codigo());
        Long tipoCableId = request.tipoCableId() != null
                ? request.tipoCableId()
                : parsed.map(p -> p.format().cableTypeId()).orElse(null);
        if (request.tipoCableId() != null
                && !catalogs.itemBelongsTo(projectId, request.tipoCableId(), CatalogKeys.TIPO_CABLE)) {
            throw new InvalidInputException("Elige un tipo de cable válido");
        }
        List<ExtremoDraft> extremos = request.extremos().stream().map(e -> toDraft(projectId, e)).toList();
        MarquillaDraft draft = new MarquillaDraft(
                codigo, texto, parsed.map(p -> p.format().id()).orElse(null), tipoCableId,
                blankToNull(request.medio()), request.longitudM(), request.isActive(), extremos, fullReplace);
        return new Drafted(draft, parsed.isPresent());
    }

    private ExtremoDraft toDraft(long projectId, ExtremoRequest e) {
        if (e.equipoId() != null && plant.findEquipo(projectId, e.equipoId()).isEmpty()) {
            throw new InvalidInputException("Extremo " + e.orden() + ": el equipo elegido no existe");
        }
        String direccion = isBlank(e.direccion()) ? null : e.direccion().trim().toUpperCase();
        return new ExtremoDraft(e.orden(), normalizedOrNull(e.textoOriginal()), blankToNull(e.detalle()), e.equipoId(),
                normalizedOrNull(e.puertoCodigo()), normalizedOrNull(e.puertoAlias()), direccion);
    }

    private String normalizedOrNull(String value) {
        return isBlank(value) ? null : normalizer.apply(value);
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
