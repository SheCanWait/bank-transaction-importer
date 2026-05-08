package bank.importer.importing;

import java.math.BigDecimal;
import java.time.LocalDate;

record ValidatedTransactionRow(String iban, LocalDate date, String currency, String category, BigDecimal amount) {
}
