
package eventmangementsystem.db;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import java.util.ArrayList;
import java.util.Date;
import java.util.function.Function;
import org.bson.Document;

public class SyncedRepository<T> {

    public static final String PENDING = "_pending_ops";

    private final String collectionName;
    private final Class<T> type;
    private final Function<T, String> idOf;
    /**
     * Gson cannot read the private fields of LocalDateTime on Java 17+,
     * so dates are stored as ISO text, e.g. "2026-12-11T19:30:00".
     */
    private static final TypeAdapter<LocalDateTime> DATE_TIME = new TypeAdapter<>() {
        @Override
        public void write(JsonWriter out, LocalDateTime value) throws IOException {
            if (value == null) {
                out.nullValue();
            } else {
                out.value(value.toString());
            }
        }

        @Override
        public LocalDateTime read(JsonReader in) throws IOException {
            if (in.peek() == JsonToken.NULL) {
                in.nextNull();
                return null;
            }
            return LocalDateTime.parse(in.nextString());
        }
    };

    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class, DATE_TIME)
            .create();

    public SyncedRepository(
            String collectionName,
            Class<T> type,
            Function<T, String> idOf) {

        this.collectionName = collectionName;
        this.type = type;
        this.idOf = idOf;
    }

    // Server (authoritative) mode: shared only, see DatabaseManager.enableAuthoritativeMode().
    private static boolean authoritative() {
        return DatabaseManager.get().isAuthoritativeMode();
    }

    private MongoCollection<Document> local() {

        return DatabaseManager.get()
                .local()
                .getCollection(collectionName);
    }

    private MongoCollection<Document> shared() {

        return DatabaseManager.get()
                .shared()
                .getCollection(collectionName);
    }

    public boolean save(T item) {

        String id = idOf.apply(item);

        if (id == null || id.isBlank()) {

            throw new IllegalArgumentException(
                    "The object needs an id before it is saved.");
        }

        Document doc = Document.parse(gson.toJson(item));

        doc.put("_id", id);

        ReplaceOptions upsert =
                new ReplaceOptions().upsert(true);
        if (authoritative()) {
            // No local copy and no queued replay: a failure is thrown to the caller,
            // so a business operation is never reported as saved when it was not.
            shared().replaceOne(Filters.eq("_id", id), doc, upsert);
            return true;
        }

        boolean sharedOk;

        try {

            shared().replaceOne(
                    Filters.eq("_id", id), doc, upsert);

            sharedOk = true;

        } catch (MongoException e) {

            sharedOk = false;

            queuePending("save", id, doc);
        }

        local().replaceOne(
                Filters.eq("_id", id), doc, upsert);

        return sharedOk;
    }

    public boolean delete(String id) {
        if (authoritative()) {
            shared().deleteOne(Filters.eq("_id", id));
            return true;
        }

        boolean sharedOk;

        try {

            shared().deleteOne(Filters.eq("_id", id));

            sharedOk = true;

        } catch (MongoException e) {

            sharedOk = false;

            queuePending("delete", id, null);
        }

        local().deleteOne(Filters.eq("_id", id));

        return sharedOk;
    }

    /** The JSON text save() would store; lets callers skip unchanged records. */
    public String toJson(T item) {
        return gson.toJson(item);
    }

    public ArrayList<T> findAll() {

        ArrayList<T> result = new ArrayList<>();

        for (Document d : (authoritative() ? shared() : local()).find()) {

            result.add(toObject(d));
        }

        return result;
    }

    public T findById(String id) {

        Document d = (authoritative() ? shared() : local())
                .find(Filters.eq("_id", id))
                .first();

        return d == null ? null : toObject(d);
    }

    private T toObject(Document d) {

        Document copy = new Document(d);

        copy.remove("_id");

        return gson.fromJson(copy.toJson(), type);
    }

    private void queuePending(
            String op, String id, Document doc) {

        Document pending =
                new Document("collection", collectionName)
                        .append("op", op)
                        .append("docId", id)
                        .append("doc", doc)
                        .append("queuedAt", new Date());

        DatabaseManager.get()
                .local()
                .getCollection(PENDING)
                .insertOne(pending);
    }
}
