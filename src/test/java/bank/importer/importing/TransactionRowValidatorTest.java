package bank.importer.importing;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;

class TransactionRowValidatorTest {

    private final TransactionRowValidator validator = new TransactionRowValidator();

    @Test
    void acceptsValidRowsAndNormalizesValues() {
        RawTransactionRow row = new RawTransactionRow(
                "pl61 1090 1014 0000 0712 1981 2874",
                "2026-04-15",
                "pln",
                "Groceries",
                "-123.45"
        );

        RowValidationResult result = validator.validate(row, YearMonth.of(2026, 4));

        assertThat(result.isValid()).isTrue();
        assertThat(result.transaction().iban()).isEqualTo("PL61109010140000071219812874");
        assertThat(result.transaction().currency()).isEqualTo("PLN");
        assertThat(result.transaction().amount()).isEqualByComparingTo(new BigDecimal("-123.45"));
    }

    @Test
    void rejectsInvalidRowsWithActionableReasons() {
        RawTransactionRow row = new RawTransactionRow(
                "INVALID",
                "2026-05-01",
                "NOT_A_CURRENCY",
                "",
                "0"
        );

        RowValidationResult result = validator.validate(row, YearMonth.of(2026, 4));

        assertThat(result.isValid()).isFalse();
        assertThat(result.errors()).contains(
                "IBAN must look like a valid international bank account number.",
                "Transaction date must belong to import month 2026-04.",
                "Currency must be a valid ISO 4217 code.",
                "Category is required.",
                "Amount must not be zero."
        );
    }
}
