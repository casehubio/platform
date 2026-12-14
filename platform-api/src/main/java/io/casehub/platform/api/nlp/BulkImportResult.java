package io.casehub.platform.api.nlp;

import java.util.List;

public record BulkImportResult(
    int total,
    int registered,
    int pending,
    int duplicates,
    int errors,
    List<String> errorDetails
) {
    public BulkImportResult {
        errorDetails = List.copyOf(errorDetails);
    }
}
