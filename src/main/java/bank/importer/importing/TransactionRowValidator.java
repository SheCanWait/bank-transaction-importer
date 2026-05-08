package bank.importer.importing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class TransactionRowValidator {

    private static final int MAX_CATEGORY_LENGTH = 100;

    RowValidationResult validate(RawTransactionRow row, YearMonth expectedMonth) {
        List<String> errors = new ArrayList<>();

        String iban = normalizeIban(row.iban(), errors);
        LocalDate date = parseDate(row.date(), expectedMonth, errors);
        String currency = normalizeCurrency(row.currency(), errors);
        String category = normalizeCategory(row.category(), errors);
        BigDecimal amount = parseAmount(row.amount(), errors);

        if (!errors.isEmpty()) {
            return new RowValidationResult(null, errors);
        }

        return new RowValidationResult(
                new ValidatedTransactionRow(iban, date, currency, category, amount),
                List.of()
        );
    }

    private String normalizeIban(String value, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add("IBAN is required.");
            return null;
        }

        String normalized = value.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z]{2}\\d{2}[A-Z0-9]{11,30}")) {
            errors.add("IBAN must look like a valid international bank account number.");
            return normalized;
        }

        if (!hasValidIbanChecksum(normalized)) {
            errors.add("IBAN checksum is invalid.");
        }
        return normalized;
    }

    private LocalDate parseDate(String value, YearMonth expectedMonth, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add("Transaction date is required.");
            return null;
        }

        try {
            LocalDate date = LocalDate.parse(value.trim());
            if (!YearMonth.from(date).equals(expectedMonth)) {
                errors.add("Transaction date must belong to import month " + expectedMonth + ".");
            }
            return date;
        } catch (DateTimeParseException ex) {
            errors.add("Transaction date must use ISO format yyyy-MM-dd.");
            return null;
        }
    }

    private String normalizeCurrency(String value, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add("Currency is required.");
            return null;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        try {
            Currency.getInstance(normalized);
            return normalized;
        } catch (IllegalArgumentException ex) {
            errors.add("Currency must be a valid ISO 4217 code.");
            return normalized;
        }
    }

    private String normalizeCategory(String value, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add("Category is required.");
            return null;
        }

        String normalized = value.trim();
        if (normalized.length() > MAX_CATEGORY_LENGTH) {
            errors.add("Category must not exceed " + MAX_CATEGORY_LENGTH + " characters.");
        }
        return normalized;
    }

    private BigDecimal parseAmount(String value, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add("Amount is required.");
            return null;
        }

        try {
            BigDecimal amount = new BigDecimal(value.trim());
            if (amount.signum() == 0) {
                errors.add("Amount must not be zero.");
            }
            return amount;
        } catch (NumberFormatException ex) {
            errors.add("Amount must be a valid decimal number, for example -42.50.");
            return null;
        }
    }

    private boolean hasValidIbanChecksum(String iban) {
        String rearranged = iban.substring(4) + iban.substring(0, 4);
        int remainder = 0;

        for (int i = 0; i < rearranged.length(); i++) {
            char ch = rearranged.charAt(i);
            if (Character.isDigit(ch)) {
                remainder = (remainder * 10 + Character.digit(ch, 10)) % 97;
            } else if (Character.isLetter(ch)) {
                int value = Character.toUpperCase(ch) - 'A' + 10;
                remainder = (remainder * 10 + value / 10) % 97;
                remainder = (remainder * 10 + value % 10) % 97;
            } else {
                return false;
            }
        }

        return remainder == 1;
    }
}
