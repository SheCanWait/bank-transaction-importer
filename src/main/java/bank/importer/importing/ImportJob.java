package bank.importer.importing;

import java.time.Instant;
import java.time.YearMonth;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("import_jobs")
public class ImportJob {

    @Id
    private String id;

    @Indexed
    private String month;

    private String originalFilename;
    private ImportStatus status;
    private Instant receivedAt;
    private Instant startedAt;
    private Instant completedAt;
    private long totalRows;
    private long importedRows;
    private long rejectedRows;
    private String message;

    public ImportJob() {
    }

    public static ImportJob received(String originalFilename, YearMonth month) {
        ImportJob job = new ImportJob();
        job.originalFilename = originalFilename;
        job.month = month.toString();
        job.status = ImportStatus.RECEIVED;
        job.receivedAt = Instant.now();
        return job;
    }

    public void markProcessing() {
        this.status = ImportStatus.PROCESSING;
        this.startedAt = Instant.now();
        this.message = "Import is being processed.";
    }

    public void markCompleted(long totalRows, long importedRows, long rejectedRows) {
        this.totalRows = totalRows;
        this.importedRows = importedRows;
        this.rejectedRows = rejectedRows;
        this.status = rejectedRows == 0 ? ImportStatus.COMPLETED : ImportStatus.COMPLETED_WITH_ERRORS;
        this.completedAt = Instant.now();
        this.message = this.status == ImportStatus.COMPLETED
                ? "Import completed successfully."
                : "Import completed with row validation errors.";
    }

    public void markFailed(String message) {
        this.status = ImportStatus.FAILED;
        this.completedAt = Instant.now();
        this.message = message;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public ImportStatus getStatus() {
        return status;
    }

    public void setStatus(ImportStatus status) {
        this.status = status;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public long getTotalRows() {
        return totalRows;
    }

    public void setTotalRows(long totalRows) {
        this.totalRows = totalRows;
    }

    public long getImportedRows() {
        return importedRows;
    }

    public void setImportedRows(long importedRows) {
        this.importedRows = importedRows;
    }

    public long getRejectedRows() {
        return rejectedRows;
    }

    public void setRejectedRows(long rejectedRows) {
        this.rejectedRows = rejectedRows;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
