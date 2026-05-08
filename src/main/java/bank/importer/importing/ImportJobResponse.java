package bank.importer.importing;

import java.time.Instant;

public record ImportJobResponse(
        String id,
        String month,
        String originalFilename,
        ImportStatus status,
        boolean aggregationAvailable,
        Instant receivedAt,
        Instant startedAt,
        Instant completedAt,
        long totalRows,
        long importedRows,
        long rejectedRows,
        String message
) {

    public static ImportJobResponse from(ImportJob job) {
        return new ImportJobResponse(
                job.getId(),
                job.getMonth(),
                job.getOriginalFilename(),
                job.getStatus(),
                job.getStatus() != null && job.getStatus().isAggregationAvailable(),
                job.getReceivedAt(),
                job.getStartedAt(),
                job.getCompletedAt(),
                job.getTotalRows(),
                job.getImportedRows(),
                job.getRejectedRows(),
                job.getMessage()
        );
    }
}
