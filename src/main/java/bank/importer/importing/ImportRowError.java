package bank.importer.importing;

import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("import_row_errors")
@CompoundIndex(name = "import_row_error_lookup", def = "{'importId': 1, 'rowNumber': 1}")
public class ImportRowError {

    @Id
    private String id;

    private String importId;
    private long rowNumber;
    private String rawRecord;
    private List<String> reasons;
    private Instant createdAt;

    public ImportRowError() {
    }

    public ImportRowError(String importId, long rowNumber, String rawRecord, List<String> reasons) {
        this.importId = importId;
        this.rowNumber = rowNumber;
        this.rawRecord = rawRecord;
        this.reasons = reasons;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getImportId() {
        return importId;
    }

    public void setImportId(String importId) {
        this.importId = importId;
    }

    public long getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(long rowNumber) {
        this.rowNumber = rowNumber;
    }

    public String getRawRecord() {
        return rawRecord;
    }

    public void setRawRecord(String rawRecord) {
        this.rawRecord = rawRecord;
    }

    public List<String> getReasons() {
        return reasons;
    }

    public void setReasons(List<String> reasons) {
        this.reasons = reasons;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
