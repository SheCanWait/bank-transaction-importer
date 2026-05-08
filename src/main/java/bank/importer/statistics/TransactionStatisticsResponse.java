package bank.importer.statistics;

import java.util.List;

public record TransactionStatisticsResponse(
        String groupBy,
        String from,
        String to,
        String currency,
        List<TransactionStatisticsBucket> buckets
) {
}
