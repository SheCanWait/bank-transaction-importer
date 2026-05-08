package bank.importer.statistics;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    private final TransactionStatisticsService statisticsService;

    public StatisticsController(TransactionStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public TransactionStatisticsResponse statistics(
            @RequestParam String groupBy,
            @RequestParam String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String currency
    ) {
        StatisticsGroupBy parsedGroupBy = StatisticsGroupBy.from(groupBy);
        YearMonth fromMonth = parseMonth(from, "from");
        YearMonth toMonth = to == null || to.isBlank() ? fromMonth : parseMonth(to, "to");
        List<TransactionStatisticsBucket> buckets = statisticsService.summarize(
                parsedGroupBy,
                fromMonth,
                toMonth,
                currency
        );

        return new TransactionStatisticsResponse(
                parsedGroupBy.mongoField(),
                fromMonth.toString(),
                toMonth.toString(),
                currency,
                buckets
        );
    }

    private YearMonth parseMonth(String value, String parameterName) {
        try {
            return YearMonth.parse(value);
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    parameterName + " must use yyyy-MM format."
            );
        }
    }
}
