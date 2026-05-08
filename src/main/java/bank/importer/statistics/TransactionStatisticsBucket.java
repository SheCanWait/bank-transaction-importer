package bank.importer.statistics;

import java.math.BigDecimal;

public record TransactionStatisticsBucket(
        String groupKey,
        String currency,
        long transactionCount,
        BigDecimal totalAmount,
        BigDecimal minAmount,
        BigDecimal maxAmount
) {
}
