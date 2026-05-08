package bank.importer.transactions;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface BankTransactionRepository extends MongoRepository<BankTransaction, String> {
}
