package com.etiquetas.cables.inventory.domain.port;

import com.etiquetas.cables.inventory.domain.model.ImportIssue;
import com.etiquetas.cables.inventory.domain.model.ImportSummary;
import java.util.List;
import java.util.Optional;

public interface ImportRepository {

    long start(long projectId, String fileName);

    void addIssues(long importId, List<ImportIssue> issues);

    void finish(long importId, String estado, int total, int ok, int errors);

    Optional<ImportSummary> find(long projectId, long importId);

    List<ImportSummary> latest(long projectId, int limit);

    List<ImportIssue> issues(long importId, int limit);
}
