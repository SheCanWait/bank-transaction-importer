package bank.importer.statistics;

import bank.importer.transactions.BankTransaction;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import org.bson.Document;
import org.bson.types.Decimal128;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

@Service
public class TransactionStatisticsService {

    private final MongoTemplate mongoTemplate;

    public TransactionStatisticsService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public List<TransactionStatisticsBucket> summarize(
            StatisticsGroupBy groupBy,
            YearMonth from,
            YearMonth to,
            String currency
    ) {
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("to month must be greater than or equal to from month.");
        }

        Criteria criteria = Criteria.where("transactionDate")
                .gte(from.atDay(1))
                .lt(to.plusMonths(1).atDay(1));

        String normalizedCurrency = normalizeCurrency(currency);
        if (normalizedCurrency != null) {
            criteria.and("currency").is(normalizedCurrency);
        }

        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(criteria),
                Aggregation.group(groupBy.mongoField(), "currency")
                        .count().as("transactionCount")
                        .sum("amount").as("totalAmount")
                        .min("amount").as("minAmount")
                        .max("amount").as("maxAmount"),
                Aggregation.project("transactionCount", "totalAmount", "minAmount", "maxAmount")
                        .and("_id." + groupBy.mongoField()).as("groupKey")
                        .and("_id.currency").as("currency"),
                Aggregation.sort(Sort.Direction.ASC, "groupKey", "currency")
        );

        return mongoTemplate.aggregate(aggregation, BankTransaction.class, Document.class)
                .getMappedResults()
                .stream()
                .map(this::toBucket)
                .toList();
    }

    private String normalizeCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            return null;
        }

        String normalized = currency.trim().toUpperCase(Locale.ROOT);
        Currency.getInstance(normalized);
        return normalized;
    }

    private TransactionStatisticsBucket toBucket(Document document) {
        return new TransactionStatisticsBucket(
                document.getString("groupKey"),
                document.getString("currency"),
                number(document.get("transactionCount")).longValue(),
                decimal(document.get("totalAmount")),
                decimal(document.get("minAmount")),
                decimal(document.get("maxAmount"))
        );
    }

    private Number number(Object value) {
        if (value instanceof Number number) {
            return number;
        }
        return 0L;
    }

    private BigDecimal decimal(Object value) {
        if (value instanceof Decimal128 decimal128) {
            return decimal128.bigDecimalValue();
        }
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return BigDecimal.ZERO;
    }
}
