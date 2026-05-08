package bank.importer.importing;

import java.util.List;

record RowValidationResult(ValidatedTransactionRow transaction, List<String> errors) {

    boolean isValid() {
        return errors.isEmpty();
    }
}
