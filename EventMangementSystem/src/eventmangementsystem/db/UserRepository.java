/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.db;

/**
 *
 * @author DELL
 */



import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Updates;
import eventmangementsystem.model.Admin;
import eventmangementsystem.model.Attendee;
import eventmangementsystem.model.EntranceStaff;
import eventmangementsystem.model.EventOrganizer;
import eventmangementsystem.model.User;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import org.bson.Document;


public class UserRepository {
    private final MongoCollection<Document> users;
    private final MongoCollection<Document> tokens;

    public UserRepository() {
        this(DatabaseManager.get().shared(), "users", "password_reset_tokens");
    }

    public UserRepository(MongoDatabase database, String userCollection, String tokenCollection) {
        users = database.getCollection(userCollection);
        tokens = database.getCollection(tokenCollection);
        users.createIndex(Indexes.ascending("email"), new IndexOptions().unique(true));
        tokens.createIndex(Indexes.ascending("expiresAt"),
                new IndexOptions().expireAfter(0L, TimeUnit.SECONDS));
        tokens.createIndex(Indexes.ascending("userId"));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean insert(User user) {
        try {
            users.insertOne(toDocument(user));
            return true;
        } catch (MongoWriteException ex) {
            if (ex.getError().getCode() == 11000) return false;
            throw ex;
        }
    }

    public User findById(String userId) {
        if (userId == null) return null;
        return fromDocument(users.find(Filters.eq("_id", userId)).first());
    }

    public User findByEmail(String email) {
        if (email == null) return null;
        return fromDocument(users.find(Filters.eq("email", normalize(email))).first());
    }

    public boolean emailExists(String email) {
        return email != null && users.find(Filters.eq("email", normalize(email)))
                .projection(new Document("_id", 1)).first() != null;
    }

    public ArrayList<User> findAll() {
        ArrayList<User> result = new ArrayList<>();
        for (Document document : users.find()) result.add(fromDocument(document));
        return result;
    }

    public boolean updateProfile(User user, String previousEmail, String previousName) {
        try {
            return users.updateOne(Filters.and(Filters.eq("_id", user.getUserId()),
                    Filters.eq("email", normalize(previousEmail)),
                    Filters.eq("fullName", previousName)),
                    Updates.combine(Updates.set("fullName", user.getFullName()),
                            Updates.set("email", normalize(user.getEmail()))))
                    .getMatchedCount() == 1;
        } catch (MongoWriteException ex) {
            if (ex.getError().getCode() == 11000) return false;
            throw ex;
        }
    }

    public boolean updateStatus(User user, String previousStatus) {
        return users.updateOne(Filters.and(Filters.eq("_id", user.getUserId()),
                Filters.eq("accountStatus", previousStatus)),
                Updates.set("accountStatus", user.getAccountStatus())).getMatchedCount() == 1;
    }

    public boolean updatePassword(User user, String previousHash) {
        return users.updateOne(Filters.and(Filters.eq("_id", user.getUserId()),
                Filters.eq("accountStatus", "ACTIVE"),
                Filters.eq("passwordHash", previousHash)),
                Updates.set("passwordHash", user.getPasswordHash())).getMatchedCount() == 1;
    }

    public void saveResetToken(String tokenHash, String userId, Instant expiresAt) {
        tokens.insertOne(new Document("_id", tokenHash).append("userId", userId)
                .append("expiresAt", Date.from(expiresAt)));
    }

    public String findResetToken(String tokenHash) {
        Document token = tokens.find(Filters.and(Filters.eq("_id", tokenHash),
                Filters.gt("expiresAt", new Date()))).first();
        return token == null ? null : token.getString("userId");
    }

    public boolean consumeResetToken(String tokenHash, String userId) {
        return tokens.findOneAndDelete(Filters.and(Filters.eq("_id", tokenHash),
                Filters.eq("userId", userId), Filters.gt("expiresAt", new Date()))) != null;
    }

    public void invalidateResetTokens(String userId) {
        tokens.deleteMany(Filters.eq("userId", userId));
    }

    // Explicit mapping avoids reflective Gson access to java.time and loss of subtype.
    private Document toDocument(User user) {
        Document doc = new Document("_id", user.getUserId())
                .append("userId", user.getUserId())
                .append("fullName", user.getFullName())
                .append("email", normalize(user.getEmail()))
                .append("passwordHash", user.getPasswordHash())
                .append("accountStatus", user.getAccountStatus())
                .append("createdAt", user.getCreatedAt().toString());
        if (user instanceof Admin admin) {
            return doc.append("userType", "ADMIN").append("adminLevel", admin.getAdminLevel());
        }
        if (user instanceof Attendee attendee) {
            return doc.append("userType", "ATTENDEE")
                    .append("preferredLanguage", attendee.getPreferredLanguage())
                    .append("notificationPreference", attendee.getNotificationPreference());
        }
        if (user instanceof EntranceStaff staff) {
            return doc.append("userType", "ENTRANCE_STAFF")
                    .append("scanDeviceId", staff.getScanDeviceId());
        }
        if (user instanceof EventOrganizer organizer) {
            return doc.append("userType", "EVENT_ORGANIZER")
                    .append("organizationName", organizer.getOrganizationName())
                    .append("managedEventIds", organizer.getManagedEventIds());
        }
        throw new IllegalArgumentException("User subtype has not been mapped: " + user.getClass().getSimpleName());
    }

    private User fromDocument(Document doc) {
        if (doc == null) return null;
        String id = doc.getString("_id");
        String name = doc.getString("fullName");
        String email = doc.getString("email");
        String hash = doc.getString("passwordHash");
        String status = doc.getString("accountStatus");
        LocalDateTime createdAt = LocalDateTime.parse(doc.getString("createdAt"));
        String type = doc.getString("userType");
        if ("ADMIN".equals(type)) {
            return new Admin(id, name, email, hash, status, createdAt, doc.getString("adminLevel"));
        }
        if ("ATTENDEE".equals(type)) {
            return new Attendee(id, name, email, hash, status, createdAt,
                    doc.getString("preferredLanguage"), doc.getString("notificationPreference"));
        }
        if ("ENTRANCE_STAFF".equals(type)) {
            return new EntranceStaff(id, name, email, hash, status, createdAt, doc.getString("scanDeviceId"));
        }
        if ("EVENT_ORGANIZER".equals(type)) {
            return new EventOrganizer(id, name, email, hash, status, createdAt,
                    doc.getString("organizationName"), doc.getList("managedEventIds", String.class));
        }
        throw new IllegalStateException("Unsupported stored userType: " + type);
    }
}

