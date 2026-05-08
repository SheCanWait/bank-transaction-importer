package bank.importer.importing;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ImportJobRepository extends MongoRepository<ImportJob, String> {

    List<ImportJob> findTop20ByOrderByReceivedAtDesc();
}
