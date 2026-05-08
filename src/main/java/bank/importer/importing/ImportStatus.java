package bank.importer.importing;

public enum ImportStatus {
    RECEIVED,
    PROCESSING,
    COMPLETED,
    COMPLETED_WITH_ERRORS,
    FAILED;

    public boolean isAggregationAvailable() {
        return this == COMPLETED || this == COMPLETED_WITH_ERRORS;
    }
}
