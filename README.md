# Bank Transaction Importer

Spring Boot 4 REST API for importing monthly bank transaction CSV files into MongoDB and querying budget statistics by category, IBAN, or month.

## Banking domain exploration

I modelled the domain around the concepts that appear consistently in bank statements across Polish and international banks:

- Account identity is represented by IBAN. The importer normalizes spaces/case and validates the checksum, because IBAN mistakes are common in copied exports.
- A monthly statement belongs to one accounting period. Every row date must be inside the requested `yyyy-MM` import month.
- Amounts are signed decimals: incoming transfers are positive, spending/outgoing transfers are negative. This keeps aggregation simple and audit-friendly.
- Currency is an ISO 4217 code, so multi-currency accounts can be aggregated without silently mixing PLN, EUR, GBP, etc.
- Category is intentionally a free text field for now. A later iteration could add merchant rules, user-defined category mappings, or enrichment jobs without changing the import contract.

## Architecture

- `ImportController` accepts CSV uploads and exposes import status/error endpoints.
- `CsvTransactionImportService` streams the CSV, validates each row, and writes valid transactions in Mongo bulk batches of 1000 rows.
- `ImportJob` stores lifecycle state: `RECEIVED`, `PROCESSING`, `COMPLETED`, `COMPLETED_WITH_ERRORS`, or `FAILED`.
- `ImportRowError` stores row-level validation failures for client review.
- `TransactionStatisticsService` uses MongoDB aggregation for category, IBAN, and month statistics.
- MongoDB indexes are declared on import lookup and statistics query fields.

The code is deliberately split by business capability (`importing`, `transactions`, `statistics`) so new behavior can be added without bloating controllers.

## CSV format

Required headers:

```csv
iban,date,currency,category,amount
PL61109010140000071219812874,2026-04-03,PLN,Groceries,-184.35
```

Validation rules:

- `iban`: required, normalized, valid IBAN shape and checksum.
- `date`: required, ISO `yyyy-MM-dd`, must match the requested import month.
- `currency`: required, valid ISO 4217 code.
- `category`: required, max 100 characters.
- `amount`: required decimal, cannot be zero.

## Start with Docker Compose

```bash
docker compose up --build
```

This starts:

- MongoDB on `localhost:27017`
- API on `http://localhost:8080`

## Start locally

Start MongoDB only:

```bash
docker compose up -d mongodb
```

Run the app:

```bash
./gradlew bootRun
```

On Windows PowerShell:

```powershell
.\gradlew.bat bootRun
```

## API usage

Import a monthly CSV:

```bash
curl -F "month=2026-04" \
  -F "file=@samples/transactions-2026-04.csv" \
  http://localhost:8080/api/imports
```

Check an import:

```bash
curl http://localhost:8080/api/imports/{importId}
```

List row validation errors:

```bash
curl "http://localhost:8080/api/imports/{importId}/errors?page=0&size=50"
```

Get statistics:

```bash
curl "http://localhost:8080/api/statistics?groupBy=category&from=2026-04&to=2026-04"
curl "http://localhost:8080/api/statistics?groupBy=iban&from=2026-04&to=2026-04&currency=PLN"
curl "http://localhost:8080/api/statistics?groupBy=month&from=2026-01&to=2026-12"
```

## Evidence with sample data

Using `samples/transactions-2026-04.csv`, the import should complete with row errors:

```json
{
  "status": "COMPLETED_WITH_ERRORS",
  "aggregationAvailable": true,
  "totalRows": 11,
  "importedRows": 9,
  "rejectedRows": 2
}
```

Category statistics for April 2026 should include:

```json
{
  "groupBy": "category",
  "from": "2026-04",
  "to": "2026-04",
  "buckets": [
    {"groupKey": "Groceries", "currency": "PLN", "transactionCount": 2, "totalAmount": -276.45},
    {"groupKey": "Salary", "currency": "PLN", "transactionCount": 2, "totalAmount": 9000.00},
    {"groupKey": "Travel", "currency": "EUR", "transactionCount": 2, "totalAmount": -169.99}
  ]
}
```

## GitHub

The project includes `.github/workflows/ci.yml` with a Java 17 Gradle test workflow. Add a GitHub remote and push the repository to enable CI.
