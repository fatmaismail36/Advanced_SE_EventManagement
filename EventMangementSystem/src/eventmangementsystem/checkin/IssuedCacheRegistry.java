package eventmangementsystem.checkin;

import eventmangementsystem.db.SyncedRepository;

import java.time.Instant;
import java.time.format.DateTimeParseException;

/**
 * Server-side record of every validation cache the server has issued
 * ("issued_validation_caches"). Offline reconciliation uses it to check
 * that a synchronized scan was made with a cache this server really gave
 * to that staff member for that event, and before that cache expired.
 */
public class IssuedCacheRegistry {

    private static final class IssuedCache {
        String cacheKey;
        String eventId;
        String staffId;
        String generatedAt;
        String expiresAt;
    }

    private final SyncedRepository<IssuedCache> caches;

    /** DatabaseManager.init(...) must have been called first. */
    public IssuedCacheRegistry() {
        this.caches = new SyncedRepository<>("issued_validation_caches", IssuedCache.class, c -> c.cacheKey);
    }

    private static String key(String eventId, String staffId, Instant generatedAt) {
        return eventId + "|" + staffId + "|" + generatedAt;
    }

    /** Records an issued cache. */
    public void recordIssued(String eventId, String staffId, Instant generatedAt, Instant expiresAt) {
        IssuedCache c = new IssuedCache();
        c.cacheKey = key(eventId, staffId, generatedAt);
        c.eventId = eventId;
        c.staffId = staffId;
        c.generatedAt = generatedAt.toString();
        c.expiresAt = expiresAt.toString();
        caches.save(c);
    }

    /** Expiry of an issued cache, or null if the server never issued it. */
    public Instant getExpiry(String eventId, String staffId, Instant generatedAt) {
        if (eventId == null || staffId == null || generatedAt == null) {
            return null;
        }
        IssuedCache c = caches.findById(key(eventId, staffId, generatedAt));
        if (c == null || !eventId.equals(c.eventId) || !staffId.equals(c.staffId)) {
            return null;
        }
        try {
            return Instant.parse(c.expiresAt);
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }
}
