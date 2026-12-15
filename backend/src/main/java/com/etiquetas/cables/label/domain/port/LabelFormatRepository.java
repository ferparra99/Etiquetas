package com.etiquetas.cables.label.domain.port;

import com.etiquetas.cables.label.domain.model.LabelFormat;
import java.util.List;

public interface LabelFormatRepository {

    List<LabelFormat> findActive(long projectId);
}
