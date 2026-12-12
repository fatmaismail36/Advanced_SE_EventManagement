package eventmangementsystem.db;

import com.mongodb.MongoException;
import com.mongodb.client.MongoChangeStreamCursor;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import com.mongodb.client.model.changestream.FullDocument;
import com.mongodb.client.model.changestream.OperationType;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bson.BsonValue;
import org.bson.Document;

/**
 * Keeps a LOCAL copy of the ALLOWLISTED public collections (see OFFLINE_ALLOWLIST)
 * equal to the SHARED (Atlas) database. NOT started by the server or the normal
 * client: online operations always use the server's authoritative database.
 *
 * When it starts (and every time the internet comes back):
 *   1. pushPending(): sends changes you made while offline to Atlas
 *   2. pullAll():     copies everything from Atlas into your local database
 * Then it WATCHES Atlas (change stream): when a teammate saves or deletes
 * something, the same change is applied to your local database at once and
 * your screens are told to refresh.
 */
public class SyncService {

    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private volatile boolean running;
    private volatile String status = "Not started";
    private Thread worker;

    /** Your screens register here to be told "data changed, reload". */
    public void addChangeListener(Runnable r) { listeners.add(r); }

    public String getStatus() { return status; }

    public void start() {
        running = true;
        worker = new Thread(this::loop, "mongo-sync");
        worker.setDaemon(true);                      // does not keep the app alive
        worker.start();
    }

    public void stop() {
        running = false;
        if (worker != null) worker.interrupt();
    }

    private void loop() {
        DatabaseManager db = DatabaseManager.get();
        while (running) {
            if (!db.isSharedAvailable()) {
                status = "Offline - working on the local database only";
                sleep(10_000);                       // try again in 10 seconds
                continue;
            }
            try {
                pushPending();
                pullAll();
                status = "Online - local and shared are in sync";
                fireChanged();
                watch();                             // blocks until the connection drops
            } catch (MongoException e) {
                status = "Connection lost: " + e.getMessage();
                sleep(5_000);
            }
        }
    }

    /**
     * EXPLICIT ALLOWLIST of the only collections copied to a device: public event
     * catalogue and staffing data. Everything else (users, roles, permissions,
     * reset tokens, audit logs, bookings, tickets, payments, refunds, checkout,
     * promotions, check-in records) stays on the server. Offline check-in uses its
     * own signed validation cache (CheckInRemoteFacade), not this copy.
     */
    static final List<String> OFFLINE_ALLOWLIST = List.of(
            "events", "event_zones", "zone_access_grants", "venues", "equipment",
            "event_staff", "staff_shifts");

    static boolean isServerOnlyCollection(String name) {
        return name == null || !OFFLINE_ALLOWLIST.contains(name);
    }


    /** Sends changes saved while offline, oldest first. */
    private void pushPending() {
        MongoDatabase local = DatabaseManager.get().local();
        MongoDatabase shared = DatabaseManager.get().shared();
        MongoCollection<Document> pending = local.getCollection(SyncedRepository.PENDING);
        for (Document p : pending.find().sort(Sorts.ascending("queuedAt"))) {
            String name = p.getString("collection");
            if (isServerOnlyCollection(name)) {
                System.err.println("Protected pending operation requires server review: " + name);
                continue;
            }
            MongoCollection<Document> target = shared.getCollection(name);
            String id = p.getString("docId");
            if ("save".equals(p.getString("op"))) {
                target.replaceOne(Filters.eq("_id", id), p.get("doc", Document.class), UPSERT);
            } else {
                target.deleteOne(Filters.eq("_id", id));
            }
            pending.deleteOne(Filters.eq("_id", p.get("_id")));
        }
    }

    /** Makes every local collection an exact copy of the shared one. */
    private void pullAll() {
        MongoDatabase local = DatabaseManager.get().local();
        MongoDatabase shared = DatabaseManager.get().shared();
        for (String name : OFFLINE_ALLOWLIST) {   // never iterate every shared collection
            MongoCollection<Document> src = shared.getCollection(name);
            MongoCollection<Document> dst = local.getCollection(name);
            List<Object> ids = new ArrayList<>();
            for (Document d : src.find()) {
                dst.replaceOne(Filters.eq("_id", d.get("_id")), d, UPSERT);
                ids.add(d.get("_id"));
            }
            dst.deleteMany(Filters.nin("_id", ids));   // removed by a teammate -> remove locally
        }
    }

    /** Applies every change made on Atlas (by anyone) to the local database. */
    private void watch() {
        MongoDatabase local = DatabaseManager.get().local();
        MongoDatabase shared = DatabaseManager.get().shared();
        try (MongoChangeStreamCursor<ChangeStreamDocument<Document>> cursor =
                     shared.watch().fullDocument(FullDocument.UPDATE_LOOKUP).cursor()) {
            while (running) {
                ChangeStreamDocument<Document> change = cursor.tryNext();
                if (change == null) continue;            // nothing new yet
                if (change.getNamespace() == null) continue;
                String collection = change.getNamespace().getCollectionName();
                if (isServerOnlyCollection(collection)) continue;
                MongoCollection<Document> dst = local.getCollection(collection);
                OperationType type = change.getOperationType();
                BsonValue id = change.getDocumentKey() == null ? null : change.getDocumentKey().get("_id");

                if ((type == OperationType.INSERT || type == OperationType.UPDATE
                        || type == OperationType.REPLACE) && change.getFullDocument() != null) {
                    Document full = change.getFullDocument();
                    dst.replaceOne(Filters.eq("_id", full.get("_id")), full, UPSERT);
                    fireChanged();
                } else if (type == OperationType.DELETE && id != null) {
                    dst.deleteOne(Filters.eq("_id", id));
                    fireChanged();
                }
            }
        }
    }

    private void fireChanged() {
        for (Runnable r : listeners) {
            try { r.run(); } catch (RuntimeException e) { e.printStackTrace(); }
        }
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}