package bank.importer.importing;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/imports")
public class ImportController {

    private final CsvTransactionImportService importService;
    private final ImportJobRepository importJobRepository;
    private final ImportRowErrorRepository importRowErrorRepository;

    public ImportController(
            CsvTransactionImportService importService,
            ImportJobRepository importJobRepository,
            ImportRowErrorRepository importRowErrorRepository
    ) {
        this.importService = importService;
        this.importJobRepository = importJobRepository;
        this.importRowErrorRepository = importRowErrorRepository;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ImportJobResponse importTransactions(
            @RequestParam String month,
            @RequestPart("file") MultipartFile file
    ) {
        return ImportJobResponse.from(importService.importFile(file, parseMonth(month)));
    }

    @GetMapping
    public List<ImportJobResponse> recentImports() {
        return importJobRepository.findTop20ByOrderByReceivedAtDesc().stream()
                .map(ImportJobResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public ImportJobResponse importStatus(@PathVariable String id) {
        ImportJob job = importJobRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import job not found."));
        return ImportJobResponse.from(job);
    }

    @GetMapping("/{id}/errors")
    public ImportErrorsResponse importErrors(
            @PathVariable String id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        importJobRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import job not found."));
        int requestedPage = Math.max(page, 0);
        int requestedSize = Math.max(1, Math.min(size, 200));
        Page<ImportRowError> errors = importRowErrorRepository.findByImportIdOrderByRowNumber(
                id,
                PageRequest.of(requestedPage, requestedSize)
        );
        return ImportErrorsResponse.from(id, errors);
    }

    private YearMonth parseMonth(String month) {
        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must use yyyy-MM format.");
        }
    }
}
