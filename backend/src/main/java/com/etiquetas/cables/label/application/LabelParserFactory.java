package com.etiquetas.cables.label.application;

import com.etiquetas.cables.label.domain.port.LabelFormatRepository;
import com.etiquetas.cables.label.domain.port.LabelParser;
import com.etiquetas.cables.label.domain.service.RegexLabelParser;
import org.springframework.stereotype.Service;

/** Factory: arma el parser con los formatos activos del proyecto, sin que el llamador conozca la técnica. */
@Service
public class LabelParserFactory {

    private final LabelFormatRepository formats;

    public LabelParserFactory(LabelFormatRepository formats) {
        this.formats = formats;
    }

    public LabelParser forProject(long projectId) {
        return new RegexLabelParser(formats.findActive(projectId));
    }
}
