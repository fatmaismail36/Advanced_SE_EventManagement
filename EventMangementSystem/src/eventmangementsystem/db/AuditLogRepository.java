/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.db;

/**
 *
 * @author DELL
 */


import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import eventmangementsystem.util.KeyValuePair;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import org.bson.Document;

/** Atlas-only storage for central audit records. */
public class AuditLogRepository {
    private final MongoCollection<Document> collection;

    public AuditLogRepository() {
        this(DatabaseManager.get().shared(), "audit_logs");
    }

    public AuditLogRepository(MongoDatabase database, String collectionName) {
        collection = database.getCollection(collectionName);
        collection.createIndex(Indexes.ascending("recordedAt"));
        // Refactoring: look-ups by one field (entryId, userId, category, ticketId, scanId ...)
        // are answered by MongoDB with this multikey index instead of loading every entry.
        collection.createIndex(Indexes.ascending("fields.key", "fields.value"));
    }

    public void insert(ArrayList<KeyValuePair<String, String>> entry) {
        String id = null;
        String timestamp = null;
        ArrayList<Document> fields = new ArrayList<>();
        for (KeyValuePair<String, String> pair : entry) {
            fields.add(new Document("key", pair.getKey())
                    .append("value", pair.getValue()));
            if ("entryId".equals(pair.getKey())) id = pair.getValue();
            if ("timestamp".equals(pair.getKey())) timestamp = pair.getValue();
        }
        if (id == null || timestamp == null) {
            throw new IllegalArgumentException("Audit entry needs ID and timestamp.");
        }
        collection.insertOne(new Document("_id", id)
                .append("recordedAt", Date.from(Instant.parse(timestamp)))
                .append("fields", fields));
    }

    public ArrayList<ArrayList<KeyValuePair<String, String>>> findAll() {
        return read(collection.find());
    }

    /**
     * Entries that contain the field key = value, oldest first. Filtered by
     * MongoDB (elemMatch on the indexed fields array) instead of reading the
     * whole collection.
     */
    public ArrayList<ArrayList<KeyValuePair<String, String>>> findByField(String key, String value) {
        if (key == null || value == null) {
            return new ArrayList<>();
        }
        return read(collection.find(Filters.elemMatch("fields",
                Filters.and(Filters.eq("key", key), Filters.eq("value", value)))));
    }

    private static ArrayList<ArrayList<KeyValuePair<String, String>>> read(FindIterable<Document> found) {
        ArrayList<ArrayList<KeyValuePair<String, String>>> entries = new ArrayList<>();
        for (Document document : found.sort(Sorts.ascending("recordedAt", "_id"))) {
            ArrayList<KeyValuePair<String, String>> entry = new ArrayList<>();
            for (Document field : document.getList("fields", Document.class)) {
                entry.add(new KeyValuePair<>(field.getString("key"), field.getString("value")));
            }
            entries.add(entry);
        }
        return entries;
    }

    public int purgeBefore(Instant cutoff) {
        return Math.toIntExact(collection.deleteMany(
                Filters.lt("recordedAt", Date.from(cutoff))).getDeletedCount());
    }
}

