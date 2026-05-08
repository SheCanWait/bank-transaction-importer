package bank.importer.importing;

import java.util.List;

public record ImportErrorResponse(long rowNumber, String rawRecord, List<String> reasons) {

    public static ImportErrorResponse from(ImportRowError error) {
        return new ImportErrorResponse(error.getRowNumber(), error.getRawRecord(), error.getReasons());
    }
}
