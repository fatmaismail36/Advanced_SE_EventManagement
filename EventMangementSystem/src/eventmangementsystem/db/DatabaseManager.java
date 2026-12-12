package eventmangementsystem.db;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import java.util.concurrent.TimeUnit;
import org.bson.Document;

/**
 * Opens BOTH connections once and shares them with the whole application:
 *   local  = MongoDB server on your own computer (localhost:27017)
 *   shared = MongoDB Atlas cluster used by the whole team
 */
public final class DatabaseManager {

    private static DatabaseManager instance;

    private final MongoClient localClient;
    private final MongoClient sharedClient;
    private final MongoDatabase localDb;
    private final MongoDatabase sharedDb;

    // true on the server (EventManagementServer): every SyncedRepository reads and
    // writes ONLY the shared database, so a stale local copy is never the authority
    // for bookings, inventory, payments or tickets. false = offline-device mode.
    private volatile boolean authoritativeMode;

    private DatabaseManager(DatabaseConfig config) {
        localClient = MongoClients.create(settings(config.getLocalUri()));
        sharedClient = MongoClients.create(settings(config.getSharedUri()));
        localDb = localClient.getDatabase(config.getDatabaseName());
        sharedDb = sharedClient.getDatabase(config.getDatabaseName());
    }

    /** Short timeouts so the app does not freeze for 30 s when you are offline. */
    private static MongoClientSettings settings(String uri) {
        return MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(b -> b.serverSelectionTimeout(5, TimeUnit.SECONDS))
                .applyToSocketSettings(b -> b.connectTimeout(5, TimeUnit.SECONDS))
                .build();
    }

    public static synchronized DatabaseManager init(DatabaseConfig config) {
        if (instance == null) {
            instance = new DatabaseManager(config);
        }
        return instance;
    }

    public static DatabaseManager get() {
        if (instance == null) {
            throw new IllegalStateException("Call DatabaseManager.init(...) first (in main).");
        }
        return instance;
    }

    /** Server mode: shared database is the only source of truth (see SyncedRepository). */
    public void enableAuthoritativeMode() { authoritativeMode = true; }

    public boolean isAuthoritativeMode() { return authoritativeMode; }

    /** true once init() was called and shutdown() was not. */
    public static synchronized boolean isInitialized() { return instance != null; }

    /**
     * Closes both connections AND forgets this instance, so a later init() (server
     * restart, next test) opens fresh connections with its own configuration
     * instead of reusing closed clients.
     */
    public static synchronized void shutdown() {
        if (instance != null) {
            instance.close();
            instance = null;
        }
    }

    public MongoDatabase local() { return localDb; }
    public MongoDatabase shared() { return sharedDb; }

    /** true if Atlas answers right now (internet + correct user/password + IP allowed). */
    public boolean isSharedAvailable() {
        try {
            sharedDb.runCommand(new Document("ping", 1));
            return true;
        } catch (MongoException e) {
            return false;
        }
    }

    /** true if the local MongoDB server is running. */
    public boolean isLocalAvailable() {
        try {
            localDb.runCommand(new Document("ping", 1));
            return true;
        } catch (MongoException e) {
            return false;
        }
    }

    public void close() {
        localClient.close();
        sharedClient.close();
    }
}
