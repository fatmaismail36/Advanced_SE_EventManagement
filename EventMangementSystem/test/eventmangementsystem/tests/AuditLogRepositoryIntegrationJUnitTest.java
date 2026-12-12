package eventmangementsystem.tests;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.db.AuditLogRepository;
import eventmangementsystem.db.DatabaseConfig;
import java.util.UUID;
import org.bson.Document;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;
import static eventmangementsystem.tests.TestData.*;

/**
 * Integration test for the indexed audit look-ups added by the refactoring
 * (AuditLogRepository.findByField used by AuditLogService in persistent mode).
 *
 * Safety: it runs ONLY against the LOCAL test database named in
 * db.test.properties (localhost / 127.0.0.1), in a new collection with a
 * random name that is dropped afterwards. It never touches the shared Atlas
 * database. If no local MongoDB is running the test is skipped, not failed.
 */
public class AuditLogRepositoryIntegrationJUnitTest {

    private MongoClient client;
    private MongoDatabase database;
    private String collection;

    @Before public void connect() {
        DatabaseConfig config;
        try {
            config = new DatabaseConfig("db.test.properties");
        } catch (RuntimeException e) {
            assumeTrue("db.test.properties not available: " + e.getMessage(), false);
            return;
        }
        String uri = config.getLocalUri();
        assumeTrue("only a local MongoDB is used", uri != null
                && uri.matches("(?i)mongodb://(localhost|127\\.0\\.0\\.1)(:\\d+)?(/.*)?"));
        try {
            client = MongoClients.create(uri + (uri.contains("?") ? "&" : "?") + "serverSelectionTimeoutMS=2000");
            database = client.getDatabase(config.getDatabaseName());
            database.runCommand(new Document("ping", 1));
        } catch (RuntimeException e) {
            if (client != null) client.close();
            client = null;
            assumeTrue("local MongoDB not running: " + e.getMessage(), false);
        }
        collection = "junit_audit_" + UUID.randomUUID().toString().replace("-", "");
    }

    @After public void dropTestCollection() {
        if (client != null) {
            database.getCollection(collection).drop();
            client.close();
        }
    }

    @Test public void persistentLookupsAreFilteredByTheDatabase() {
        AuditLogRepository repository = new AuditLogRepository(database, collection);
        AuditLogService audit = new AuditLogService("JUnit", 90, repository);
        audit.recordAuditEntry("LOGIN", pairs("userId", "U-1", "category", "AUTHENTICATION"));
        audit.recordAuditEntry("LOGIN", pairs("userId", "U-2", "category", "AUTHENTICATION"));
        audit.recordAuditEntry("EXPORT", pairs("userId", "U-1", "category", "SYSTEM"));

        assertEquals(2, repository.findByField("userId", "U-1").size());
        assertEquals(2, audit.filterByUser("U-1").size());
        assertEquals(2, audit.filterByCategory("AUTHENTICATION").size());
        assertTrue(audit.filterByUser("U-404").isEmpty());
        assertTrue(repository.findByField("userId", null).isEmpty());

        String entryId = value(audit.filterByUser("U-2").get(0), "entryId");
        assertEquals("U-2", value(audit.getAuditEntry(entryId), "userId"));

        boolean indexed = false;
        for (Document index : database.getCollection(collection).listIndexes()) {
            indexed |= index.get("key", Document.class).containsKey("fields.key");
        }
        assertTrue("the fields.key / fields.value index must exist", indexed);
    }
}
