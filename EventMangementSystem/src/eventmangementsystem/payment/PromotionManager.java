package eventmangementsystem.payment;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import eventmangementsystem.model.Booking;
import eventmangementsystem.booking.BookingManager;
import eventmangementsystem.db.DatabaseManager;
import eventmangementsystem.util.KeyValuePair;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bson.Document;
import org.bson.conversions.Bson;

/**
 * PromotionManager - the CONTEXT of the Strategy pattern (class diagram, package 4).
 *
 * It manages promotion rules, validates promotion codes, enforces quotas and
 * compatibility, records redemptions, and SELECTS + DELEGATES to a registered
 * DiscountStrategy. It contains no early-bird, group or voucher algorithm.
 *
 * Persistence: shared (Atlas) database through the existing DatabaseManager.
 * Collections: promotion_rules, promotion_codes, promotion_usage, promotion_redemptions.
 * The ArrayList attributes are the in-memory views required by the diagram;
 * MongoDB is the source of truth.
 */
public class PromotionManager {

    static final String RULES = "promotion_rules";
    static final String CODES = "promotion_codes";
    static final String USAGE = "promotion_usage";
    static final String REDEMPTIONS = "promotion_redemptions";

    private final ArrayList<PromotionRule> promotionRules = new ArrayList<>();
    private boolean discountStackingEnabled;
    private final ArrayList<KeyValuePair<String, Integer>> promotionUsageCounts = new ArrayList<>();
    private final ArrayList<KeyValuePair<String, DiscountStrategy>> discountStrategies = new ArrayList<>();
    private final BookingManager bookingManager;

    /** [P] Constructor injection of the diagram association. Register at least one strategy afterwards. */
    public PromotionManager(BookingManager bookingManager, boolean discountStackingEnabled) {
        if (bookingManager == null) {
            throw new IllegalArgumentException("bookingManager is required");
        }
        this.bookingManager = bookingManager;
        this.discountStackingEnabled = discountStackingEnabled;
    }

    // =====================================================================
    // Promotion rule lifecycle
    // =====================================================================

    /**
     * Creates a rule. Keys: promotionCode, promotionType, discountValue, discountUnit, validFrom,
     * validUntil, earlyBirdDeadline (EARLY_BIRD), minGroupSize (GROUP), usageLimit (0 = unlimited),
     * active (optional, default true). Returns the new ruleId.
     * @throws IllegalArgumentException invalid definition, unregistered type or code already used
     */
    public String createPromotionRule(String eventId, ArrayList<KeyValuePair<String, String>> rule) {
        if (eventId == null || eventId.isBlank() || rule == null) {
            throw new IllegalArgumentException("eventId and rule details are required");
        }
        String type = upper(valueOf(rule, "promotionType"));
        if (selectDiscountStrategy(type) == null) {
            throw new IllegalArgumentException("No discount strategy is registered for type " + type);
        }
        PromotionRule newRule;
        try {
            newRule = new PromotionRule(
                    "PR-" + UUID.randomUUID(),
                    eventId,
                    valueOf(rule, "promotionCode"),
                    type,
                    Float.parseFloat(required(rule, "discountValue")),
                    valueOf(rule, "discountUnit"),
                    valueOf(rule, "validFrom"),
                    valueOf(rule, "validUntil"),
                    valueOf(rule, "earlyBirdDeadline"),
                    blank(valueOf(rule, "minGroupSize")) ? null : Integer.valueOf(valueOf(rule, "minGroupSize").trim()),
                    blank(valueOf(rule, "usageLimit")) ? 0 : Integer.parseInt(valueOf(rule, "usageLimit").trim()),
                    blank(valueOf(rule, "active")) || Boolean.parseBoolean(valueOf(rule, "active").trim()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("discountValue, minGroupSize and usageLimit must be numbers");
        }
        // Order: rule -> usage counter -> code. The code mapping is written LAST, so a code can never
        // point to a missing rule; a rule without its code is unreachable and is removed on failure.
        try {
            String name = valueOf(rule, "promotionName");
            rules().insertOne(toDocument(newRule)
                    .append("promotionName", blank(name) ? newRule.getPromotionCode() : name.trim())
                    .append("createdAt", now()));
        } catch (MongoWriteException e) {
            if (isDuplicateKey(e)) {   // unique index on promotionCode (setup script)
                throw new IllegalArgumentException("Promotion code " + newRule.getPromotionCode() + " already exists");
            }
            throw e;
        }
        try {
            usage().insertOne(new Document("_id", newRule.getRuleId())
                    .append("usedCount", 0)
                    .append("usageLimit", newRule.getUsageLimit()));
            codes().insertOne(new Document("_id", newRule.getPromotionCode())
                    .append("ruleId", newRule.getRuleId())
                    .append("eventId", newRule.getEventId()));
        } catch (RuntimeException e) {
            usage().deleteOne(Filters.eq("_id", newRule.getRuleId()));
            rules().deleteOne(Filters.eq("_id", newRule.getRuleId()));
            if (e instanceof MongoWriteException && isDuplicateKey((MongoWriteException) e)) {
                throw new IllegalArgumentException("Promotion code " + newRule.getPromotionCode() + " already exists");
            }
            throw e;
        }
        cacheRule(newRule);
        cacheUsage(newRule.getRuleId(), 0);
        return newRule.getRuleId();
    }

    /** Applies changes through PromotionRule.updateRule (all-or-nothing) and persists them. */
    public boolean updatePromotionRule(String ruleId, ArrayList<KeyValuePair<String, String>> changes) {
        PromotionRule rule = loadRule(ruleId);
        if (rule == null || !rule.updateRule(changes)) {
            return false;
        }
        // $set (not replace) keeps promotionName and createdAt, which PromotionRule does not hold
        Document fields = toDocument(rule);
        fields.remove("_id");
        rules().updateOne(Filters.eq("_id", rule.getRuleId()), new Document("$set", fields));
        usage().updateOne(Filters.eq("_id", rule.getRuleId()), Updates.set("usageLimit", rule.getUsageLimit()));
        cacheRule(rule);
        return true;
    }

    public boolean deactivatePromotionRule(String ruleId) {
        PromotionRule rule = loadRule(ruleId);
        if (rule == null) {
            return false;
        }
        rule.deactivate();
        rules().updateOne(Filters.eq("_id", rule.getRuleId()), Updates.set("active", false));
        cacheRule(rule);
        return true;
    }

    public List<PromotionRule> getEventPromotions(String eventId) {
        List<PromotionRule> result = new ArrayList<>();
        if (eventId == null) {
            return result;
        }
        for (Document d : rules().find(Filters.eq("eventId", eventId))) {
            PromotionRule rule = fromDocument(d);
            cacheRule(rule);
            result.add(rule);
        }
        return result;
    }

    // =====================================================================
    // Strategy registry (Strategy pattern)
    // =====================================================================

    /** Registers (or replaces) the strategy for a promotion type, e.g. "EARLY_BIRD". */
    public void registerDiscountStrategy(String type, DiscountStrategy strategy) {
        if (type == null || type.isBlank() || strategy == null) {
            throw new IllegalArgumentException("type and strategy are required");
        }
        String key = upper(type);
        synchronized (discountStrategies) {
            for (KeyValuePair<String, DiscountStrategy> entry : discountStrategies) {
                if (entry.getKey().equals(key)) {
                    entry.setValue(strategy);
                    return;
                }
            }
            discountStrategies.add(new KeyValuePair<>(key, strategy));
        }
    }

    private DiscountStrategy selectDiscountStrategy(String type) {
        if (type == null) {
            return null;
        }
        String key = upper(type);
        synchronized (discountStrategies) {
            for (KeyValuePair<String, DiscountStrategy> entry : discountStrategies) {
                if (entry.getKey().equals(key)) {
                    return entry.getValue();
                }
            }
        }
        return null;
    }

    // =====================================================================
    // Validation, discount calculation, quota, compatibility, redemption
    // =====================================================================

    /**
     * True only when: the code exists; the rule is active now and inside its validity window;
     * the rule belongs to the booking's event; the booking belongs to attendeeId; quota remains;
     * the code is compatible with the booking; and the selected strategy is applicable.
     */
    public boolean validatePromotion(String code, String attendeeId, String bookingId) {
        if (blank(code) || blank(attendeeId) || blank(bookingId)) {
            return false;
        }
        PromotionRule rule = findRuleByCode(code);
        if (rule == null || !rule.isActive(now())) {
            return false;
        }
        Booking booking = bookingManager.getBookingDetails(bookingId);
        if (booking == null || !rule.getEventId().equals(booking.getEventId()) || !booking.isOwnedBy(attendeeId)) {
            return false;
        }
        if (!checkPromotionQuota(rule.getRuleId()) || !checkPromotionCompatibility(bookingId, code)) {
            return false;
        }
        DiscountStrategy strategy = selectDiscountStrategy(rule.getPromotionType());
        return strategy != null && strategy.isApplicable(booking, rule);
    }

    /**
     * Strategy pattern: finds the Booking and PromotionRule, selects the strategy registered for the
     * promotion type, checks applicability and DELEGATES the calculation. Returns 0 when the code
     * does not apply.
     * @throws IllegalStateException when no strategy has been registered at all (1..* rule)
     */
    public float calculateDiscount(String bookingId, String code) {
        synchronized (discountStrategies) {
            if (discountStrategies.isEmpty()) {
                throw new IllegalStateException("No DiscountStrategy registered (at least one is required)");
            }
        }
        if (blank(bookingId) || blank(code)) {
            return 0f;
        }
        PromotionRule rule = findRuleByCode(code);
        Booking booking = bookingManager.getBookingDetails(bookingId);
        if (rule == null || booking == null) {
            return 0f;
        }
        DiscountStrategy strategy = selectDiscountStrategy(rule.getPromotionType());
        if (strategy == null || !strategy.isApplicable(booking, rule)) {
            return 0f;
        }
        float discount = strategy.calculateDiscount(booking, rule);
        return Math.max(0f, discount);
    }

    public boolean checkPromotionQuota(String ruleId) {
        PromotionRule rule = loadRule(ruleId);
        if (rule == null) {
            return false;
        }
        Document counter = usage().find(Filters.eq("_id", ruleId)).first();
        int used = counter == null ? 0 : counter.getInteger("usedCount", 0);
        cacheUsage(ruleId, used);
        return rule.hasQuotaRemaining(used);
    }

    /**
     * With stacking disabled (approved default), a booking may use only one promotion:
     * the code is incompatible if the booking already redeemed a DIFFERENT rule.
     */
    public boolean checkPromotionCompatibility(String bookingId, String code) {
        PromotionRule rule = findRuleByCode(code);
        if (rule == null || blank(bookingId)) {
            return false;
        }
        if (discountStackingEnabled) {
            return true;
        }
        Document other = redemptions().find(Filters.and(
                Filters.eq("bookingId", bookingId),
                Filters.ne("ruleId", rule.getRuleId()))).first();
        return other == null;
    }

    /**
     * Records one redemption per (rule, booking). Insert-first on _id "ruleId|bookingId", so a repeated
     * call returns true without counting twice. The usage counter is incremented atomically and never
     * above usageLimit; if the last slot was taken concurrently (accepted race, decision P12) the
     * redemption is kept with withinQuota=false and false is returned.
     */
    public boolean recordPromotionRedemption(String ruleId, String bookingId) {
        PromotionRule rule = loadRule(ruleId);
        if (rule == null || blank(bookingId)) {
            return false;
        }
        String key = ruleId + "|" + bookingId;
        try {
            redemptions().insertOne(new Document("_id", key)
                    .append("ruleId", ruleId)
                    .append("bookingId", bookingId)
                    .append("redeemedAt", now())
                    .append("withinQuota", true)
                    .append("counted", false));
        } catch (MongoWriteException e) {
            if (!isDuplicateKey(e)) {
                throw e;
            }
            Document existing = redemptions().find(Filters.eq("_id", key)).first();
            if (existing == null || Boolean.TRUE.equals(existing.getBoolean("counted"))) {
                // already redeemed and counted: idempotent, never counted twice
                return existing == null || existing.getBoolean("withinQuota", true);
            }
            // an earlier call stopped between the insert and the count: finish counting now
        }
        Bson filter = rule.getUsageLimit() == 0
                ? Filters.eq("_id", ruleId)
                : Filters.and(Filters.eq("_id", ruleId), Filters.lt("usedCount", rule.getUsageLimit()));
        Document updated = usage().findOneAndUpdate(filter, Updates.inc("usedCount", 1),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
        if (updated == null) {
            redemptions().updateOne(Filters.eq("_id", key),
                    Updates.combine(Updates.set("withinQuota", false), Updates.set("counted", true)));
            return false;
        }
        redemptions().updateOne(Filters.eq("_id", key), Updates.set("counted", true));
        cacheUsage(ruleId, updated.getInteger("usedCount", 0));
        return true;
    }

    /** [P] Package-private: ruleId behind a code (null if unknown). Used by CheckoutService to redeem. */
    String findRuleIdForCode(String code) {
        PromotionRule rule = findRuleByCode(code);
        return rule == null ? null : rule.getRuleId();
    }

    private PromotionRule findRuleByCode(String code) {
        if (blank(code)) {
            return null;
        }
        Document mapping = codes().find(Filters.eq("_id", PromotionRule.normaliseCode(code))).first();
        return mapping == null ? null : loadRule(mapping.getString("ruleId"));
    }

    // =====================================================================
    // Persistence helpers (private; shared database through DatabaseManager)
    // =====================================================================

    private PromotionRule loadRule(String ruleId) {
        if (blank(ruleId)) {
            return null;
        }
        Document d = rules().find(Filters.eq("_id", ruleId)).first();
        if (d == null) {
            return null;
        }
        PromotionRule rule = fromDocument(d);
        cacheRule(rule);
        return rule;
    }

    /** Readable name of the Strategy-pattern discount for a promotion type. */
    static String strategyLabel(String type) {
        if (PromotionRule.TYPE_EARLY_BIRD.equals(type)) {
            return "Early Bird";
        }
        if (PromotionRule.TYPE_GROUP.equals(type)) {
            return "Group Discount";
        }
        if (PromotionRule.TYPE_VOUCHER.equals(type)) {
            return "Voucher";
        }
        return type;
    }

    private Document toDocument(PromotionRule r) {
        DiscountStrategy strategy = selectDiscountStrategy(r.getPromotionType());
        return new Document("_id", r.getRuleId())
                .append("ruleId", r.getRuleId())
                .append("eventId", r.getEventId())
                .append("promotionCode", r.getPromotionCode())
                .append("promotionType", r.getPromotionType())
                .append("discountStrategy", strategyLabel(r.getPromotionType()))
                .append("strategyClass", strategy == null ? null : strategy.getClass().getSimpleName())
                .append("discountValue", (double) r.getDiscountValue())
                .append("discountUnit", r.getDiscountUnit())
                .append("validFrom", r.getValidFrom())
                .append("validUntil", r.getValidUntil())
                .append("earlyBirdDeadline", r.getEarlyBirdDeadline())
                .append("minGroupSize", r.getMinGroupSize())
                .append("usageLimit", r.getUsageLimit())
                .append("active", r.getActive());
    }

    private static PromotionRule fromDocument(Document d) {
        Number value = d.get("discountValue", Number.class);
        Number minGroup = d.get("minGroupSize", Number.class);
        Number limit = d.get("usageLimit", Number.class);
        return new PromotionRule(
                d.getString("_id"),
                d.getString("eventId"),
                d.getString("promotionCode"),
                d.getString("promotionType"),
                value == null ? 0f : value.floatValue(),
                d.getString("discountUnit"),
                d.getString("validFrom"),
                d.getString("validUntil"),
                d.getString("earlyBirdDeadline"),
                minGroup == null ? null : minGroup.intValue(),
                limit == null ? 0 : limit.intValue(),
                Boolean.TRUE.equals(d.getBoolean("active")));
    }

    private void cacheRule(PromotionRule rule) {
        synchronized (promotionRules) {
            promotionRules.removeIf(r -> r.getRuleId().equals(rule.getRuleId()));
            promotionRules.add(rule);
        }
    }

    private void cacheUsage(String ruleId, int used) {
        synchronized (promotionUsageCounts) {
            for (KeyValuePair<String, Integer> entry : promotionUsageCounts) {
                if (entry.getKey().equals(ruleId)) {
                    entry.setValue(used);
                    return;
                }
            }
            promotionUsageCounts.add(new KeyValuePair<>(ruleId, used));
        }
    }

    private static MongoCollection<Document> rules() { return DatabaseManager.get().shared().getCollection(RULES); }
    private static MongoCollection<Document> codes() { return DatabaseManager.get().shared().getCollection(CODES); }
    private static MongoCollection<Document> usage() { return DatabaseManager.get().shared().getCollection(USAGE); }
    private static MongoCollection<Document> redemptions() { return DatabaseManager.get().shared().getCollection(REDEMPTIONS); }

    private static boolean isDuplicateKey(MongoWriteException e) {
        return e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY;
    }

    private static String valueOf(ArrayList<KeyValuePair<String, String>> list, String key) {
        return KeyValuePair.valueOf(list, key);
    }

    private static String required(ArrayList<KeyValuePair<String, String>> list, String key) {
        String value = valueOf(list, key);
        if (blank(value)) {
            throw new IllegalArgumentException(key + " is required");
        }
        return value.trim();
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    private static String upper(String s) { return s == null ? null : s.trim().toUpperCase(); }

    private static String now() { return LocalDateTime.now().withNano(0).toString(); }
}
