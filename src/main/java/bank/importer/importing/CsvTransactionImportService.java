package bank.importer.importing;

import bank.importer.transactions.BankTransaction;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CsvTransactionImportService {

    private static final int BATCH_SIZE = 1_000;
    private static final Set<String> REQUIRED_HEADERS = Set.of("iban", "date", "currency", "category", "amount");

    private final ImportJobRepository importJobRepository;
    private final ImportRowErrorRepository importRowErrorRepository;
    private final TransactionRowValidator validator;
    private final MongoTemplate mongoTemplate;

    public CsvTransactionImportService(
            ImportJobRepository importJobRepository,
            ImportRowErrorRepository importRowErrorRepository,
            TransactionRowValidator validator,
            MongoTemplate mongoTemplate
    ) {
        this.importJobRepository = importJobRepository;
        this.importRowErrorRepository = importRowErrorRepository;
        this.validator = validator;
        this.mongoTemplate = mongoTemplate;
    }

    public ImportJob importFile(MultipartFile file, YearMonth month) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("CSV file is required and must not be empty.");
        }

        ImportJob job = ImportJob.received(file.getOriginalFilename(), month);
        job = importJobRepository.save(job);
        job.markProcessing();
        job = importJobRepository.save(job);

        try {
            ImportCounts counts = processCsv(file, month, job.getId());
            job.markCompleted(counts.totalRows(), counts.importedRows(), counts.rejectedRows());
        } catch (RuntimeException | IOException ex) {
            job.markFailed("Import failed: " + ex.getMessage());
        }

        return importJobRepository.save(job);
    }

    private ImportCounts processCsv(MultipartFile file, YearMonth month, String importId) throws IOException {
        List<BankTransaction> transactionBatch = new ArrayList<>(BATCH_SIZE);
        List<ImportRowError> errorBatch = new ArrayList<>(BATCH_SIZE);
        long totalRows = 0;
        long importedRows = 0;
        long rejectedRows = 0;

        CSVFormat csvFormat = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .get();

        try (Reader reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser parser = csvFormat.parse(reader)) {
            Map<String, String> headers = normalizedHeaders(parser);
            validateRequiredHeaders(headers);

            for (CSVRecord record : parser) {
                totalRows++;
                RawTransactionRow row = new RawTransactionRow(
                        value(record, headers, "iban"),
                        value(record, headers, "date"),
                        value(record, headers, "currency"),
                        value(record, headers, "category"),
                        value(record, headers, "amount")
                );

                RowValidationResult result = validator.validate(row, month);
                if (result.isValid()) {
                    ValidatedTransactionRow transaction = result.transaction();
                    transactionBatch.add(new BankTransaction(
                            importId,
                            transaction.iban(),
                            transaction.date(),
                            YearMonth.from(transaction.date()).toString(),
                            transaction.currency(),
                            transaction.category(),
                            transaction.amount()
                    ));
                    importedRows++;
                } else {
                    errorBatch.add(new ImportRowError(
                            importId,
                            record.getRecordNumber() + 1,
                            rawRecord(record),
                            result.errors()
                    ));
                    rejectedRows++;
                }

                if (transactionBatch.size() >= BATCH_SIZE) {
                    flushTransactions(transactionBatch);
                }
                if (errorBatch.size() >= BATCH_SIZE) {
                    flushErrors(errorBatch);
                }
            }
        }

        flushTransactions(transactionBatch);
        flushErrors(errorBatch);

        return new ImportCounts(totalRows, importedRows, rejectedRows);
    }

    private Map<String, String> normalizedHeaders(CSVParser parser) {
        Map<String, String> normalized = new HashMap<>();
        parser.getHeaderMap().keySet().forEach(header ->
                normalized.put(header.trim().toLowerCase(Locale.ROOT), header)
        );
        return normalized;
    }

    private void validateRequiredHeaders(Map<String, String> headers) {
        List<String> missingHeaders = REQUIRED_HEADERS.stream()
                .filter(required -> !headers.containsKey(required))
                .sorted(Comparator.naturalOrder())
                .toList();

        if (!missingHeaders.isEmpty()) {
            throw new IllegalArgumentException("Missing required CSV headers: " + String.join(", ", missingHeaders));
        }
    }

    private String value(CSVRecord record, Map<String, String> headers, String normalizedHeader) {
        String header = headers.get(normalizedHeader);
        if (header == null || !record.isMapped(header)) {
            return "";
        }

        try {
            return record.get(header);
        } catch (IllegalArgumentException ex) {
            return "";
        }
    }

    private String rawRecord(CSVRecord record) {
        StringJoiner joiner = new StringJoiner(",");
        for (String value : record) {
            joiner.add(value);
        }
        return joiner.toString();
    }

    private void flushTransactions(List<BankTransaction> transactions) {
        if (transactions.isEmpty()) {
            return;
        }

        mongoTemplate.bulkOps(BulkOperations.BulkMode.UNORDERED, BankTransaction.class)
                .insert(transactions)
                .execute();
        transactions.clear();
    }

    private void flushErrors(List<ImportRowError> errors) {
        if (errors.isEmpty()) {
            return;
        }

        importRowErrorRepository.saveAll(errors);
        errors.clear();
    }

    private record ImportCounts(long totalRows, long importedRows, long rejectedRows) {
    }
}
