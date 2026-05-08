package bank.importer.statistics;

import java.util.Arrays;
import java.util.Locale;

public enum StatisticsGroupBy {
    CATEGORY("category"),
    IBAN("iban"),
    MONTH("month");

    private final String mongoField;

    StatisticsGroupBy(String mongoField) {
        this.mongoField = mongoField;
    }

    public String mongoField() {
        return mongoField;
    }

    public static StatisticsGroupBy from(String value) {
        return Arrays.stream(values())
                .filter(groupBy -> groupBy.name().equalsIgnoreCase(value)
                        || groupBy.mongoField.equals(value.toLowerCase(Locale.ROOT)))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "groupBy must be one of: category, iban, month."
                ));
    }
}
