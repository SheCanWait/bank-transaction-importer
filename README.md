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

Replace `{importId}` with the `id` returned by the import response. Do not send `{importId}` literally.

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

The examples below use `samples/transactions-2026-04.csv`. Shell prompts and local machine paths are omitted for readability.

Import the April 2026 CSV:

```bash
curl -F "month=2026-04" \
  -F "file=@samples/transactions-2026-04.csv" \
  http://localhost:8080/api/imports
```

Response:

```json
{
  "id": "69fe2f4bc200e5c7e159fe7a",
  "month": "2026-04",
  "originalFilename": "transactions-2026-04.csv",
  "status": "COMPLETED_WITH_ERRORS",
  "aggregationAvailable": true,
  "receivedAt": "2026-05-08T18:45:31.783569700Z",
  "startedAt": "2026-05-08T18:45:31.986945900Z",
  "completedAt": "2026-05-08T18:45:32.154506Z",
  "totalRows": 11,
  "importedRows": 9,
  "rejectedRows": 2,
  "message": "Import completed with row validation errors."
}
```

Check the import status using the returned `id`:

```bash
curl http://localhost:8080/api/imports/69fe2f4bc200e5c7e159fe7a
```

Response:

```json
{
  "id": "69fe2f4bc200e5c7e159fe7a",
  "month": "2026-04",
  "originalFilename": "transactions-2026-04.csv",
  "status": "COMPLETED_WITH_ERRORS",
  "aggregationAvailable": true,
  "receivedAt": "2026-05-08T18:45:31.783Z",
  "startedAt": "2026-05-08T18:45:31.986Z",
  "completedAt": "2026-05-08T18:45:32.154Z",
  "totalRows": 11,
  "importedRows": 9,
  "rejectedRows": 2,
  "message": "Import completed with row validation errors."
}
```

Review row validation errors:

```bash
curl "http://localhost:8080/api/imports/69fe2f4bc200e5c7e159fe7a/errors?page=0&size=50"
```

Response:

```json
{
  "importId": "69fe2f4bc200e5c7e159fe7a",
  "page": 0,
  "size": 50,
  "totalElements": 2,
  "totalPages": 1,
  "errors": [
    {
      "rowNumber": 11,
      "rawRecord": "INVALID,2026-04-14,PLN,Invalid,-5.00",
      "reasons": [
        "IBAN must look like a valid international bank account number."
      ]
    },
    {
      "rowNumber": 12,
      "rawRecord": "PL61109010140000071219812874,2026-05-01,PLN,OutOfMonth,-10.00",
      "reasons": [
        "Transaction date must belong to import month 2026-04."
      ]
    }
  ]
}
```

Get category statistics for April 2026:

```bash
curl "http://localhost:8080/api/statistics?groupBy=category&from=2026-04&to=2026-04"
```

Response:

```json
{
  "groupBy": "category",
  "from": "2026-04",
  "to": "2026-04",
  "currency": null,
  "buckets": [
    {
      "groupKey": "Groceries",
      "currency": "PLN",
      "transactionCount": 2,
      "totalAmount": -276.45,
      "minAmount": -184.35,
      "maxAmount": -92.10
    },
    {
      "groupKey": "Rent",
      "currency": "PLN",
      "transactionCount": 1,
      "totalAmount": -3200.00,
      "minAmount": -3200.00,
      "maxAmount": -3200.00
    },
    {
      "groupKey": "Salary",
      "currency": "PLN",
      "transactionCount": 2,
      "totalAmount": 9000.00,
      "minAmount": 500.00,
      "maxAmount": 8500.00
    },
    {
      "groupKey": "Subscriptions",
      "currency": "GBP",
      "transactionCount": 1,
      "totalAmount": -12.99,
      "minAmount": -12.99,
      "maxAmount": -12.99
    },
    {
      "groupKey": "Travel",
      "currency": "EUR",
      "transactionCount": 2,
      "totalAmount": -169.99,
      "minAmount": -120.00,
      "maxAmount": -49.99
    },
    {
      "groupKey": "Utilities",
      "currency": "PLN",
      "transactionCount": 1,
      "totalAmount": -340.00,
      "minAmount": -340.00,
      "maxAmount": -340.00
    }
  ]
}
```

Get IBAN statistics for PLN transactions:

```bash
curl "http://localhost:8080/api/statistics?groupBy=iban&from=2026-04&to=2026-04&currency=PLN"
```

Response:

```json
{
  "groupBy": "iban",
  "from": "2026-04",
  "to": "2026-04",
  "currency": "PLN",
  "buckets": [
    {
      "groupKey": "PL61109010140000071219812874",
      "currency": "PLN",
      "transactionCount": 6,
      "totalAmount": 5183.55,
      "minAmount": -3200.00,
      "maxAmount": 8500.00
    }
  ]
}
```

Get monthly statistics across the year:

```bash
curl "http://localhost:8080/api/statistics?groupBy=month&from=2026-01&to=2026-12"
```

Response:

```json
{
  "groupBy": "month",
  "from": "2026-01",
  "to": "2026-12",
  "currency": null,
  "buckets": [
    {
      "groupKey": "2026-04",
      "currency": "EUR",
      "transactionCount": 2,
      "totalAmount": -169.99,
      "minAmount": -120.00,
      "maxAmount": -49.99
    },
    {
      "groupKey": "2026-04",
      "currency": "GBP",
      "transactionCount": 1,
      "totalAmount": -12.99,
      "minAmount": -12.99,
      "maxAmount": -12.99
    },
    {
      "groupKey": "2026-04",
      "currency": "PLN",
      "transactionCount": 6,
      "totalAmount": 5183.55,
      "minAmount": -3200.00,
      "maxAmount": 8500.00
    }
  ]
}
```

## GitHub

The project includes `.github/workflows/ci.yml` with a Java 17 Gradle test workflow. Add a GitHub remote and push the repository to enable CI.
