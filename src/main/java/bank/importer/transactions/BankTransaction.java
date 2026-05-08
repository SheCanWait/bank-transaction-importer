package bank.importer.transactions;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document("bank_transactions")
@CompoundIndexes({
        @CompoundIndex(name = "transaction_stats_category", def = "{'transactionDate': 1, 'category': 1, 'currency': 1}"),
        @CompoundIndex(name = "transaction_stats_iban", def = "{'transactionDate': 1, 'iban': 1, 'currency': 1}"),
        @CompoundIndex(name = "transaction_stats_month", def = "{'month': 1, 'currency': 1}")
})
public class BankTransaction {

    @Id
    private String id;

    @Indexed
    private String importId;

    private String iban;
    private LocalDate transactionDate;
    private String month;
    private String currency;
    private String category;

    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal amount;

    private Instant importedAt;

    public BankTransaction() {
    }

    public BankTransaction(
            String importId,
            String iban,
            LocalDate transactionDate,
            String month,
            String currency,
            String category,
            BigDecimal amount
    ) {
        this.importId = importId;
        this.iban = iban;
        this.transactionDate = transactionDate;
        this.month = month;
        this.currency = currency;
        this.category = category;
        this.amount = amount;
        this.importedAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getImportId() {
        return importId;
    }

    public void setImportId(String importId) {
        this.importId = importId;
    }

    public String getIban() {
        return iban;
    }

    public void setIban(String iban) {
        this.iban = iban;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Instant getImportedAt() {
        return importedAt;
    }

    public void setImportedAt(Instant importedAt) {
        this.importedAt = importedAt;
    }
}
