package bank.importer.importing;

import java.util.List;
import org.springframework.data.domain.Page;

public record ImportErrorsResponse(
        String importId,
        int page,
        int size,
        long totalElements,
        int totalPages,
        List<ImportErrorResponse> errors
) {

    public static ImportErrorsResponse from(String importId, Page<ImportRowError> errorsPage) {
        return new ImportErrorsResponse(
                importId,
                errorsPage.getNumber(),
                errorsPage.getSize(),
                errorsPage.getTotalElements(),
                errorsPage.getTotalPages(),
                errorsPage.map(ImportErrorResponse::from).toList()
        );
    }
}
