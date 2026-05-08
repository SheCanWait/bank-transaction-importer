package bank.importer.importing;

record RawTransactionRow(String iban, String date, String currency, String category, String amount) {
}
