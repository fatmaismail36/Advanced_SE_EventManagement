package eventmangementsystem.checkin;

import eventmangementsystem.db.DatabaseConfig;
import com.mongodb.ConnectionString;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import java.util.Objects;
import org.bson.Document;

/**
 * The offline check-in store of one entrance device: a dedicated LOCAL MongoDB
 * connection that holds the OfflineSyncManager used while the network is down.
 *
 * Moved out of rmi.CheckInRuntime (where it was the nested class OfflineDevice):
 * it is client-side check-in infrastructure, and keeping it in the server package
 * made the GUI depend on server code (gui -> rmi -> gui package cycle). Behaviour
 * is unchanged: localhost-only, single endpoint, separate _offline_checkin database.
 */
// Owns a dedicated LOCAL connection, because DatabaseManager.local() exposes
// only the existing application database, not a sibling database/client.
// The caller must keep this object open while using the offline manager.
public final class OfflineCheckInDevice implements AutoCloseable {
    private final MongoClient client;
    private final OfflineSyncManager manager;

    public OfflineCheckInDevice(DatabaseConfig config, String deviceId) {
        Objects.requireNonNull(config, "Database configuration required");
        ConnectionString connection = new ConnectionString(config.getLocalUri());
        if (config.getLocalUri().startsWith("mongodb+srv:")
                || connection.getHosts().size() != 1) {
            throw new IllegalArgumentException("A single local MongoDB endpoint is required");
        }
        String host = connection.getHosts().get(0);
        if (!host.matches("(?i)(localhost|127\\.0\\.0\\.1)(:[0-9]+)?")) {
            throw new IllegalArgumentException("Offline database must use localhost or 127.0.0.1");
        }
        // Do not follow discovered replica-set members to other hosts.
        com.mongodb.MongoClientSettings settings = com.mongodb.MongoClientSettings.builder()
                .applyConnectionString(connection)
                .applyToClusterSettings(b -> b.mode(com.mongodb.connection.ClusterConnectionMode.SINGLE)
                        .serverSelectionTimeout(5, java.util.concurrent.TimeUnit.SECONDS))
                .build();
        MongoClient opened = MongoClients.create(settings);
        try {
            String name = config.getDatabaseName() + "_offline_checkin";
            var database = opened.getDatabase(name);
            database.runCommand(new Document("ping", 1));
            manager = new OfflineSyncManager(database, deviceId, 3, 60);
            client = opened;
        } catch (RuntimeException e) {
            opened.close();
            throw e;
        }
    }

    public OfflineSyncManager getManager() { return manager; }
    @Override public void close() { client.close(); }
}
