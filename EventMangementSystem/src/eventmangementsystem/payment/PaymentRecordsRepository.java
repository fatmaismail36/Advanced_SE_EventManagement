package eventmangementsystem.payment;

import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import eventmangementsystem.db.DatabaseManager;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;
import org.bson.conversions.Bson;

/**
 * [P] READ-ONLY queries over the payment subsystem's own collections, for the administration screens.
 *
 * PromotionManager and PaymentProcessor answer per event, per booking or per id; the screens also need
 * lists. This class only reads: it never inserts, updates or deletes, applies no business rule, and uses
 * the shared connection of the existing DatabaseManager. The collection names and fields are the ones
 * PromotionManager, CheckoutService and PaymentProcessor write.
 */
public class PaymentRecordsRepository {

    private static final int MAX_ROWS = 500;

    /** Promotion rules of one event, or of every event when eventId is blank. */
    public List<PromotionRule> findPromotions(String eventId) {
        List<PromotionRule> result = new ArrayList<>();
        for (Document d : query("promotion_rules", "eventId", eventId).sort(Sorts.descending("createdAt")).limit(MAX_ROWS)) {
            try {
                Number minGroup = d.get("minGroupSize", Number.class);
                result.add(new PromotionRule(d.getString("_id"), d.getString("eventId"), d.getString("promotionCode"),
                        d.getString("promotionType"), number(d, "discountValue").floatValue(), d.getString("discountUnit"),
                        d.getString("validFrom"), d.getString("validUntil"), d.getString("earlyBirdDeadline"),
                        minGroup == null ? null : minGroup.intValue(), number(d, "usageLimit").intValue(),
                        Boolean.TRUE.equals(d.getBoolean("active"))));
            } catch (RuntimeException e) {
                skipped("promotion_rules", d, e);
            }
        }
        return result;
    }

    /** ruleId -> number of recorded redemptions (one pair per rule; _id is unique in MongoDB). */
    public ArrayList<KeyValuePair<String, Integer>> promotionUsage() {
        ArrayList<KeyValuePair<String, Integer>> result = new ArrayList<>();
        for (Document d : collection("promotion_usage").find()) {
            result.add(new KeyValuePair<>(d.getString("_id"), number(d, "usedCount").intValue()));
        }
        return result;
    }

    /** Payment attempts of one booking, or the latest of all bookings when bookingId is blank. */
    public List<Payment> findPayments(String bookingId) {
        List<Payment> result = new ArrayList<>();
        for (Document d : query("payments", "bookingId", bookingId).sort(Sorts.descending("createdAtMillis")).limit(MAX_ROWS)) {
            try {
                result.add(payment(d));
            } catch (RuntimeException e) {
                skipped("payments", d, e);
            }
        }
        return result;
    }

    /** One payment, or null when the id is unknown. */
    public Payment findPayment(String paymentId) {
        Document d = collection("payments").find(Filters.eq("_id", paymentId)).first();
        return d == null ? null : payment(d);
    }

    /** Refunds of one payment, or the latest of all payments when paymentId is blank. */
    public List<Refund> findRefunds(String paymentId) {
        List<Refund> result = new ArrayList<>();
        for (Document d : query("refunds", "paymentId", paymentId).sort(Sorts.descending("requestedAt")).limit(MAX_ROWS)) {
            try {
                result.add(new Refund(d.getString("_id"), d.getString("paymentId"), number(d, "amount").floatValue(),
                        d.getString("reason"), d.getString("refundStatus"), d.getString("requestedAt"), d.getString("completedAt")));
            } catch (RuntimeException e) {
                skipped("refunds", d, e);
            }
        }
        return result;
    }

    /** Status of one refund, or null when the id is unknown. */
    public String findRefundStatus(String refundId) {
        Document d = collection("refunds").find(Filters.eq("_id", refundId)).first();
        return d == null ? null : d.getString("refundStatus");
    }

    /** Number of payment attempts with this status, or of all attempts when status is null. */
    public long countPayments(String status) {
        return collection("payments").countDocuments(status == null ? new Document() : Filters.eq("paymentStatus", status));
    }

    public long countRefunds() {
        return collection("refunds").countDocuments();
    }

    /** Amount reserved for PENDING and COMPLETED refunds, as kept by PaymentProcessor. */
    public double refundedAmount(String paymentId) {
        Document ledger = collection("refund_ledgers").find(Filters.eq("_id", paymentId)).first();
        return ledger == null ? 0.0 : number(ledger, "reservedAmount").doubleValue();
    }

    /** bookingId -> attendeeId, from the checkout sessions written by CheckoutService (one pair per booking). */
    public ArrayList<KeyValuePair<String, String>> attendeesOfBookings() {
        ArrayList<KeyValuePair<String, String>> result = new ArrayList<>();
        for (Document d : collection("checkout_sessions").find()) {
            KeyValuePair.put(result, d.getString("bookingId"), d.getString("attendeeId"));   // last session wins, as before
        }
        return result;
    }

    private static Payment payment(Document d) {
        return new Payment(d.getString("_id"), d.getString("bookingId"), number(d, "amount").floatValue(),
                d.getString("paymentStatus"), d.getString("gatewayReference"), d.getString("paymentDate"), d.getString("consumedAt"));
    }

    private static FindIterable<Document> query(String name, String field, String value) {
        Bson filter = value == null || value.isBlank() ? new Document() : Filters.eq(field, value.trim());
        return collection(name).find(filter);
    }

    private static MongoCollection<Document> collection(String name) {
        return DatabaseManager.get().shared().getCollection(name);
    }

    private static Number number(Document d, String key) {
        Number value = d.get(key, Number.class);
        return value == null ? 0 : value;
    }

    private static void skipped(String collection, Document d, RuntimeException e) {
        System.err.println("[PaymentRecordsRepository] unreadable record skipped in " + collection + ": " + d.get("_id")
                + " (" + e.getMessage() + ")");
    }
}
