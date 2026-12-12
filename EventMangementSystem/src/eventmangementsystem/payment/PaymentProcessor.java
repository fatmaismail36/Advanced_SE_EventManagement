package eventmangementsystem.payment;

import eventmangementsystem.booking.RefundGateway;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.db.DatabaseManager;
import eventmangementsystem.util.KeyValuePair;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.bson.Document;

/**
 * PaymentProcessor (class diagram, package 4) - payment requests, attempts, statuses, gateway
 * interaction and callback verification, pending resolution, refunds and audit logging.
 *
 * Security rules enforced here (page 1 and page 8 notes, brief Part 9):
 *  - the amount is never taken from a client: it comes from checkoutHandler.getAuthoritativeAmount()
 *    and is frozen in the Payment;
 *  - every requestId is bound durably (insert-first, collection payment_requests) to userId,
 *    bookingId and operation; a repeat returns the stored paymentId, a mismatch is rejected;
 *  - at most one PENDING or SUCCESSFUL attempt per booking (insert-first, payment_active_attempts);
 *  - a retry is allowed only after FAILED; PENDING is resolved from the gateway, never re-charged;
 *  - gateway callbacks are HMAC-SHA256 verified; only an authoritative SUCCESS confirms a payment and
 *    onPaymentConfirmed() runs only for the thread that won the PENDING -> SUCCESSFUL transition;
 *  - refunds never exceed the refundable amount (atomic ledger, refund_ledgers);
 *  - payment writes go only to the shared Atlas database and are never queued offline: if Atlas is
 *    unreachable the MongoDB driver exception propagates and the operation fails closed.
 *
 * GATEWAY: no real gateway exists in the project, so a SIMULATED gateway is implemented in private
 * methods (approved decision U06). Its behaviour is set with JVM system properties:
 *   -Dems.gateway.mode=SUCCESS|FAILURE|PENDING   (default SUCCESS; PENDING turns into SUCCESS
 *                                                after 10 s, to demonstrate resolvePendingPayment)
 *   -Dems.gateway.refundMode=COMPLETED|FAILED    (default COMPLETED)
 *   -Dems.gateway.secret=...  or environment variable EMS_GATEWAY_SECRET
 *                             REQUIRED: HMAC key, at least 32 characters. Without it the constructor
 *                             throws IllegalStateException (fail closed). Only -Dems.gateway.testMode=true
 *                             allows a built-in TEST-ONLY key, for automated tests.
 */
public class PaymentProcessor implements RefundGateway {

    public static final String OP_SUBMIT = "SUBMIT";
    public static final String OP_RETRY = "RETRY";

    static final String GATEWAY_SUCCESS = "SUCCESS";
    static final String GATEWAY_FAILURE = "FAILURE";
    static final String GATEWAY_PENDING = "PENDING";

    static final String REQUESTS = "payment_requests";
    static final String ACTIVE_ATTEMPTS = "payment_active_attempts";
    static final String PAYMENTS = "payments";
    static final String GATEWAY_REFERENCES = "gateway_references";
    static final String REFUNDS = "refunds";
    static final String REFUND_LEDGERS = "refund_ledgers";

    private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9:_\\-]{8,100}");

    // ----- diagram attributes -----
    private String paymentGatewayName;
    private String gatewayEndpoint;
    private final ArrayList<Payment> payments = new ArrayList<>();          // in-memory view
    private final ArrayList<Refund> refunds = new ArrayList<>();            // in-memory view
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> processedRequests = new ArrayList<>(); // in-memory view
    private final ArrayList<KeyValuePair<String, String>> gatewayReferences = new ArrayList<>(); // reference -> paymentId view
    private final AuditLogService auditLogService;
    private CheckoutPaymentHandler checkoutHandler;
    // [P] the SIMULATED gateway (its HMAC key and private ledger), extracted into its own class
    private final SimulatedPaymentGateway gateway;

    /** [P] Constructor; call setCheckoutHandler(checkoutService) once after CheckoutService is built. */
    public PaymentProcessor(String paymentGatewayName, String gatewayEndpoint, AuditLogService auditLogService) {
        this.paymentGatewayName = paymentGatewayName == null ? "SimulatedGateway" : paymentGatewayName;
        this.gatewayEndpoint = gatewayEndpoint == null ? "simulated://local" : gatewayEndpoint;
        this.auditLogService = auditLogService;
        this.gateway = new SimulatedPaymentGateway();
    }

    /** [P] Breaks the CheckoutService <-> PaymentProcessor construction cycle (decision P04). Set once. */
    public synchronized void setCheckoutHandler(CheckoutPaymentHandler handler) {
        if (handler == null) {
            throw new IllegalArgumentException("handler is required");
        }
        if (checkoutHandler != null && checkoutHandler != handler) {
            throw new IllegalStateException("checkoutHandler is already set");
        }
        checkoutHandler = handler;
    }

    // =====================================================================
    // Payment attempts
    // =====================================================================

    /**
     * Sends the frozen authoritative amount of the booking's active attempt to the gateway and
     * returns the gateway reference. Only the attempt that has not been charged yet can be charged,
     * so this public method cannot be used to charge twice or to charge another amount.
     * @throws IllegalStateException when there is no uncharged PENDING attempt with this amount
     */
    public String processTicketPayment(String bookingId, float amount) {
        Document attempt = activeAttempts().find(Filters.eq("_id", bookingId)).first();
        if (attempt == null) {
            throw new IllegalStateException("No active payment attempt for this booking");
        }
        Payment payment = loadPayment(attempt.getString("paymentId"));
        if (payment == null || !Payment.PENDING.equals(payment.getPaymentStatus())
                || !payment.matches(bookingId, amount)) {
            throw new IllegalStateException("Amount or payment attempt does not match the authoritative attempt");
        }
        String reference = "GW-" + UUID.randomUUID();
        // claim the right to charge: only one caller can set the reference on this attempt
        Document claimed = paymentsCollection().findOneAndUpdate(
                Filters.and(Filters.eq("_id", payment.getPaymentId()),
                        Filters.eq("paymentStatus", Payment.PENDING),
                        Filters.eq("gatewayReference", null)),
                Updates.set("gatewayReference", reference),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
        if (claimed == null) {
            throw new IllegalStateException("This payment attempt has already been sent to the gateway");
        }
        gatewayReferencesCollection().insertOne(new Document("_id", reference).append("paymentId", payment.getPaymentId()));
        cacheReference(reference, payment.getPaymentId());
        gateway.charge(reference, bookingId, payment.getAmount());
        audit("PAYMENT_SENT_TO_GATEWAY", "paymentId", payment.getPaymentId(), "bookingId", bookingId,
                "reference", reference, "amount", money(payment.getAmount()), "gateway", paymentGatewayName);
        return reference;
    }

    /**
     * First attempt (or a new attempt after a FAILED one). Returns the paymentId. Repeating the same
     * requestId returns the same paymentId; if an attempt is already PENDING or SUCCESSFUL for the
     * booking, its paymentId is returned and nothing is charged.
     * @throws IllegalArgumentException invalid ids, or requestId reused with different data
     * @throws IllegalStateException no active checkout for the booking, or configuration missing
     */
    public String submitPayment(String userId, String bookingId, String requestId) {
        return startAttempt(OP_SUBMIT, userId, bookingId, requestId);
    }

    /**
     * Retry after a FAILED attempt (with a NEW requestId). While an attempt is PENDING or SUCCESSFUL
     * its paymentId is returned instead and nothing is charged.
     * @throws IllegalStateException when the booking has no failed payment to retry
     */
    public String retryPayment(String userId, String bookingId, String requestId) {
        return startAttempt(OP_RETRY, userId, bookingId, requestId);
    }

    private String startAttempt(String operation, String userId, String bookingId, String requestId) {
        if (blank(userId) || blank(bookingId) || requestId == null || !REQUEST_ID.matcher(requestId).matches()) {
            throw new IllegalArgumentException("userId, bookingId and a valid requestId (8-100 chars: letters, digits, - _ :) are required");
        }
        if (checkoutHandler == null) {
            throw new IllegalStateException("PaymentProcessor is not wired: call setCheckoutHandler first");
        }
        // fast path: a repeated request returns its stored payment without recomputing anything
        Document previous = requests().find(Filters.eq("_id", requestId)).first();
        if (previous != null) {
            String storedPaymentId = checkSameRequest(previous, userId, bookingId, operation);
            if (paymentsCollection().find(Filters.eq("_id", storedPaymentId)).first() != null) {
                return storedPaymentId;
            }
        }
        // an attempt that is already PENDING or SUCCESSFUL is never charged again
        Document active = activeAttempts().find(Filters.eq("_id", bookingId)).first();
        if (active != null && paymentsCollection().find(Filters.eq("_id", active.getString("paymentId"))).first() != null) {
            String existingId = active.getString("paymentId");
            if (previous == null) {
                registerPaymentRequest(requestId, userId, bookingId, operation);
                requests().updateOne(Filters.eq("_id", requestId), Updates.set("paymentId", existingId));
            }
            return existingId;
        }
        if (OP_RETRY.equals(operation) && paymentsCollection().find(Filters.and(
                Filters.eq("bookingId", bookingId), Filters.eq("paymentStatus", Payment.FAILED))).first() == null) {
            throw new IllegalStateException("There is no failed payment to retry for this booking");
        }
        // the amount comes ONLY from the server-side checkout (never from the client)
        float amount = Payment.round2(checkoutHandler.getAuthoritativeAmount(bookingId));
        if (amount < 0f || Float.isNaN(amount)) {
            throw new IllegalStateException("Invalid authoritative amount");
        }
        String paymentId = registerPaymentRequest(requestId, userId, bookingId, operation);
        // at most one PENDING/SUCCESSFUL attempt per booking: insert-first on _id = bookingId
        try {
            activeAttempts().insertOne(new Document("_id", bookingId)
                    .append("paymentId", paymentId)
                    .append("status", Payment.PENDING)
                    .append("createdAt", now()));
        } catch (MongoWriteException e) {
            if (!isDuplicateKey(e)) {
                throw e;
            }
            Document winner = activeAttempts().find(Filters.eq("_id", bookingId)).first();
            String winnerId = winner == null ? null : winner.getString("paymentId");
            if (winnerId == null) {
                throw new IllegalStateException("Concurrent payment attempt, please query the payment status");
            }
            if (!winnerId.equals(paymentId)) {
                requests().updateOne(Filters.eq("_id", requestId), Updates.set("paymentId", winnerId));
                return winnerId;
            }
            // same paymentId: this is a resend of our own interrupted request - continue
        }
        Payment payment = new Payment(paymentId, bookingId, amount, now());
        try {
            paymentsCollection().insertOne(toDocument(payment)
                    .append("userId", userId)
                    .append("requestId", requestId)
                    .append("operation", operation)
                    .append("createdAtMillis", System.currentTimeMillis()));
        } catch (MongoWriteException e) {
            if (isDuplicateKey(e)) {
                return paymentId;   // a concurrent identical request created it and is charging
            }
            throw e;
        }
        cachePayment(payment);
        audit("PAYMENT_ATTEMPT_CREATED", "paymentId", paymentId, "bookingId", bookingId, "userId", userId,
                "requestId", requestId, "operation", operation, "amount", money(amount));

        String reference = processTicketPayment(bookingId, amount);
        deliverSimulatedCallback(reference);
        return paymentId;
    }

    /**
     * Verifies a gateway callback (signature, reference, booking, amount, status) and records the
     * result. The payload keys are reference, bookingId, amount, status and signature.
     */
    public boolean verifyAndRecordGatewayCallback(String reference, ArrayList<KeyValuePair<String, String>> payload) {
        if (blank(reference) || payload == null) {
            return false;
        }
        String signature = valueOf(payload, "signature");
        if (!gateway.verifySignature(payload, signature)) {
            audit("GATEWAY_CALLBACK_REJECTED", "reference", reference, "reason", "bad signature");
            return false;
        }
        if (!reference.equals(valueOf(payload, "reference"))) {
            audit("GATEWAY_CALLBACK_REJECTED", "reference", reference, "reason", "reference mismatch");
            return false;
        }
        Payment payment = findPaymentByGatewayReference(reference);
        if (payment == null || !payment.getBookingId().equals(valueOf(payload, "bookingId"))) {
            audit("GATEWAY_CALLBACK_REJECTED", "reference", reference, "reason", "unknown reference or booking");
            return false;
        }
        float amount;
        try {
            amount = Float.parseFloat(valueOf(payload, "amount"));
        } catch (RuntimeException e) {
            return false;
        }
        if (!payment.matches(payment.getBookingId(), amount)) {
            audit("GATEWAY_CALLBACK_REJECTED", "reference", reference, "reason", "amount mismatch");
            return false;
        }
        String status = valueOf(payload, "status");
        if (GATEWAY_PENDING.equals(status)) {
            return true;   // nothing final yet
        }
        if (GATEWAY_SUCCESS.equals(status)) {
            return recordPaymentResult(payment.getPaymentId(), Payment.SUCCESSFUL);
        }
        if (GATEWAY_FAILURE.equals(status)) {
            return recordPaymentResult(payment.getPaymentId(), Payment.FAILED);
        }
        return false;
    }

    /**
     * Records a final result (SUCCESSFUL or FAILED) for a PENDING payment after confirming it with the
     * gateway's authoritative status. Exactly one caller wins the PENDING -> final transition; only that
     * caller triggers checkoutHandler.onPaymentConfirmed(). Repeating the same result returns true
     * (and resumes an unfinished checkout finalisation).
     */
    public boolean recordPaymentResult(String paymentId, String status) {
        if (!Payment.SUCCESSFUL.equals(status) && !Payment.FAILED.equals(status)) {
            return false;
        }
        Payment payment = loadPayment(paymentId);
        if (payment == null) {
            return false;
        }
        if (!Payment.PENDING.equals(payment.getPaymentStatus())) {
            if (!payment.getPaymentStatus().equals(status)) {
                return false;
            }
            if (payment.isSuccessful() && !payment.isConsumed()) {
                confirmWithCheckout(payment);   // resume an interrupted finalisation
            }
            return true;
        }
        // the gateway is the authority: never accept a result it does not report
        if (payment.getGatewayReference() == null) {
            if (!Payment.FAILED.equals(status)) {
                return false;   // never charged, so it cannot have succeeded
            }
        } else {
            String gatewayStatus = gateway.query(payment.getGatewayReference());
            String expected = Payment.SUCCESSFUL.equals(status) ? GATEWAY_SUCCESS : GATEWAY_FAILURE;
            if (!expected.equals(gatewayStatus)) {
                audit("PAYMENT_RESULT_REJECTED", "paymentId", paymentId, "requested", status, "gateway", gatewayStatus);
                return false;
            }
        }
        Document updated = paymentsCollection().findOneAndUpdate(
                Filters.and(Filters.eq("_id", paymentId), Filters.eq("paymentStatus", Payment.PENDING)),
                Updates.combine(Updates.set("paymentStatus", status), Updates.set("resultAt", now())),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
        if (updated == null) {
            Payment now = loadPayment(paymentId);   // another thread recorded it first
            return now != null && status.equals(now.getPaymentStatus());
        }
        payment.updateStatus(status);
        cachePayment(payment);
        audit("PAYMENT_" + status, "paymentId", paymentId, "bookingId", payment.getBookingId(),
                "amount", money(payment.getAmount()));
        if (Payment.FAILED.equals(status)) {
            // frees the booking for a retry
            activeAttempts().deleteOne(Filters.and(Filters.eq("_id", payment.getBookingId()), Filters.eq("paymentId", paymentId)));
        } else {
            activeAttempts().updateOne(Filters.and(Filters.eq("_id", payment.getBookingId()), Filters.eq("paymentId", paymentId)),
                    Updates.set("status", Payment.SUCCESSFUL));
            confirmWithCheckout(payment);
        }
        return true;
    }

    public Payment findPaymentByGatewayReference(String reference) {
        if (blank(reference)) {
            return null;
        }
        Document mapping = gatewayReferencesCollection().find(Filters.eq("_id", reference)).first();
        return mapping == null ? null : loadPayment(mapping.getString("paymentId"));
    }

    /** Status of one payment (PENDING, SUCCESSFUL, FAILED) or null if unknown. */
    public String getPaymentStatus(String paymentId) {
        Payment payment = loadPayment(paymentId);
        return payment == null ? null : payment.getPaymentStatus();
    }

    /** Status of the booking's most recent payment attempt, or null if it has none. */
    public String getLatestPaymentStatus(String bookingId) {
        if (blank(bookingId)) {
            return null;
        }
        Document latest = paymentsCollection().find(Filters.eq("bookingId", bookingId))
                .sort(Sorts.descending("createdAtMillis")).first();
        return latest == null ? null : latest.getString("paymentStatus");
    }

    /**
     * Resolves a PENDING payment from the gateway's authoritative status - never by charging again.
     * A payment that was never sent to the gateway is marked FAILED. A SUCCESSFUL payment whose checkout
     * was not finalised is finalised now. Returns the resulting status, or null if the payment is unknown.
     */
    public String resolvePendingPayment(String paymentId) {
        Payment payment = loadPayment(paymentId);
        if (payment == null) {
            // orphan attempt left by a crash before the payment was stored
            if (!blank(paymentId)) {
                activeAttempts().deleteOne(Filters.eq("paymentId", paymentId));
            }
            return null;
        }
        if (payment.isSuccessful() && !payment.isConsumed()) {
            confirmWithCheckout(payment);
            return payment.getPaymentStatus();
        }
        if (!Payment.PENDING.equals(payment.getPaymentStatus())) {
            return payment.getPaymentStatus();
        }
        if (payment.getGatewayReference() == null) {
            recordPaymentResult(paymentId, Payment.FAILED);
        } else {
            String gatewayStatus = gateway.query(payment.getGatewayReference());
            if (GATEWAY_SUCCESS.equals(gatewayStatus)) {
                recordPaymentResult(paymentId, Payment.SUCCESSFUL);
            } else if (GATEWAY_FAILURE.equals(gatewayStatus)) {
                recordPaymentResult(paymentId, Payment.FAILED);
            }
            // PENDING or UNKNOWN: stays PENDING, nothing is charged
        }
        return getPaymentStatus(paymentId);
    }

    /** RefundGateway: the latest SUCCESSFUL payment of the booking (same choice CancellationManager made before), or null. */
    @Override
    public String findSuccessfulPaymentId(String bookingId) {
        String paid = null;
        for (Payment p : getBookingPayments(bookingId)) {
            if (Payment.SUCCESSFUL.equals(p.getPaymentStatus())) {
                paid = p.getPaymentId();
            }
        }
        return paid;
    }

    public List<Payment> getBookingPayments(String bookingId) {
        List<Payment> result = new ArrayList<>();
        if (blank(bookingId)) {
            return result;
        }
        for (Document d : paymentsCollection().find(Filters.eq("bookingId", bookingId)).sort(Sorts.ascending("createdAtMillis"))) {
            Payment payment = fromDocument(d);
            cachePayment(payment);
            result.add(payment);
        }
        return result;
    }

    // =====================================================================
    // Refunds (initiated only by the internal cancellation workflow - never over RMI)
    // =====================================================================

    /**
     * Refunds part or all of a SUCCESSFUL payment. The amount is reserved atomically in refund_ledgers,
     * so concurrent requests can never refund more than the payment. Returns the refundId.
     * @throws IllegalArgumentException amount not positive or above the refundable amount
     * @throws IllegalStateException payment unknown or not successful
     */
    @Override
    public String requestRefund(String paymentId, float amount, String reason) {
        float refundAmount = Payment.round2(amount);
        if (refundAmount <= 0f || Float.isNaN(refundAmount)) {
            throw new IllegalArgumentException("Refund amount must be greater than 0");
        }
        Payment payment = loadPayment(paymentId);
        if (payment == null || !payment.isSuccessful()) {
            throw new IllegalStateException("Only a successful payment can be refunded");
        }
        ensureLedger(payment);
        double limit = payment.getAmount() - refundAmount + 0.001;   // tolerance for float rounding
        Document reserved = ledgers().findOneAndUpdate(
                Filters.and(Filters.eq("_id", paymentId), Filters.lte("reservedAmount", limit)),
                Updates.inc("reservedAmount", (double) refundAmount),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
        if (reserved == null) {
            throw new IllegalArgumentException("Refund exceeds the refundable amount of " + money(getRefundableAmount(paymentId)));
        }
        Refund refund = new Refund("REF-" + UUID.randomUUID(), paymentId, refundAmount,
                reason == null ? "" : reason, now());
        refundsCollection().insertOne(toDocument(refund).append("bookingId", payment.getBookingId()));
        String result = gateway.refund(payment.getGatewayReference(), refundAmount);
        refund.updateStatus(result);
        refundsCollection().updateOne(
                Filters.and(Filters.eq("_id", refund.getRefundId()), Filters.eq("refundStatus", Refund.PENDING)),
                Updates.combine(Updates.set("refundStatus", refund.getRefundStatus()),
                        Updates.set("completedAt", refund.getCompletedAt())));
        if (Refund.FAILED.equals(refund.getRefundStatus())) {
            ledgers().updateOne(Filters.eq("_id", paymentId), Updates.inc("reservedAmount", (double) -refundAmount));
        }
        cacheRefund(refund);
        audit("REFUND_" + refund.getRefundStatus(), "refundId", refund.getRefundId(), "paymentId", paymentId,
                "bookingId", payment.getBookingId(), "amount", money(refundAmount), "reason", refund.getReason());
        return refund.getRefundId();
    }

    /** PENDING, COMPLETED, FAILED, or null if the refund is unknown. */
    @Override
    public String getRefundStatus(String refundId) {
        Refund refund = loadRefund(refundId);
        return refund == null ? null : refund.getRefundStatus();
    }

    /** The booking a refund belongs to (refund -> payment -> booking), or null. */
    public String getRefundBookingId(String refundId) {
        Refund refund = loadRefund(refundId);
        if (refund == null) {
            return null;
        }
        Payment payment = loadPayment(refund.getPaymentId());
        return payment == null ? null : payment.getBookingId();
    }

    /** Payment amount minus every PENDING or COMPLETED refund; 0 for a payment that did not succeed. */
    @Override
    public float getRefundableAmount(String paymentId) {
        Payment payment = loadPayment(paymentId);
        if (payment == null || !payment.isSuccessful()) {
            return 0f;
        }
        Document ledger = ledgers().find(Filters.eq("_id", paymentId)).first();
        double reserved = ledger == null ? 0.0 : ledger.get("reservedAmount", Number.class).doubleValue();
        return Math.max(0f, Payment.round2((float) (payment.getAmount() - reserved)));
    }

    // =====================================================================
    // Diagram private operations
    // =====================================================================

    /**
     * Binds requestId to userId, bookingId and operation (insert-first, survives restarts).
     * Returns the paymentId reserved for this request: a new one for a new request, the stored one for
     * an identical repeat.
     * @throws IllegalArgumentException when the requestId was used with different values
     */
    private String registerPaymentRequest(String requestId, String userId, String bookingId, String operation) {
        String paymentId = "PAY-" + UUID.randomUUID();
        try {
            requests().insertOne(new Document("_id", requestId)
                    .append("userId", userId)
                    .append("bookingId", bookingId)
                    .append("operation", operation)
                    .append("paymentId", paymentId)
                    .append("createdAt", now()));
        } catch (MongoWriteException e) {
            if (!isDuplicateKey(e)) {
                throw e;
            }
            Document stored = requests().find(Filters.eq("_id", requestId)).first();
            if (stored == null) {
                throw new IllegalStateException("Payment request could not be registered, please retry");
            }
            paymentId = checkSameRequest(stored, userId, bookingId, operation);
        }
        cacheRequest(requestId, userId, bookingId, operation, paymentId);
        return paymentId;
    }

    // =====================================================================
    // [P] private helpers
    // =====================================================================

    private String checkSameRequest(Document stored, String userId, String bookingId, String operation) {
        if (!userId.equals(stored.getString("userId")) || !bookingId.equals(stored.getString("bookingId"))
                || !operation.equals(stored.getString("operation"))) {
            audit("PAYMENT_REQUEST_REJECTED", "requestId", stored.getString("_id"), "reason", "requestId reused with different data");
            throw new IllegalArgumentException("This requestId was already used for a different request");
        }
        return stored.getString("paymentId");
    }

    /** Calls the checkout callback once per successful payment and marks the payment consumed. */
    private void confirmWithCheckout(Payment payment) {
        try {
            boolean finalised = checkoutHandler.onPaymentConfirmed(payment.getBookingId(), payment.getGatewayReference());
            if (finalised) {
                String consumedAt = now();
                Document done = paymentsCollection().findOneAndUpdate(
                        Filters.and(Filters.eq("_id", payment.getPaymentId()), Filters.eq("consumedAt", null)),
                        Updates.set("consumedAt", consumedAt));
                if (done != null) {
                    payment.markConsumed();
                    cachePayment(payment);
                    audit("PAYMENT_CONSUMED", "paymentId", payment.getPaymentId(), "bookingId", payment.getBookingId());
                }
            }
        } catch (RuntimeException e) {
            // finalisation is resumable: a repeated callback or resolvePendingPayment() retries it
            audit("CHECKOUT_FINALISATION_DEFERRED", "paymentId", payment.getPaymentId(), "reason", String.valueOf(e.getMessage()));
        }
    }

    private void ensureLedger(Payment payment) {
        try {
            ledgers().insertOne(new Document("_id", payment.getPaymentId())
                    .append("paymentAmount", (double) payment.getAmount())
                    .append("reservedAmount", 0.0));
        } catch (MongoWriteException e) {
            if (!isDuplicateKey(e)) {
                throw e;
            }
        }
    }

    // ----- simulated gateway (approved decision U06) -----

    /** The simulated gateway answers immediately with a signed callback (unless it is PENDING). */
    private void deliverSimulatedCallback(String reference) {
        ArrayList<KeyValuePair<String, String>> payload = gateway.signedCallback(reference);
        if (payload != null) {
            verifyAndRecordGatewayCallback(reference, payload);
        }
    }

    // ----- persistence -----

    private Payment loadPayment(String paymentId) {
        if (blank(paymentId)) {
            return null;
        }
        Document d = paymentsCollection().find(Filters.eq("_id", paymentId)).first();
        if (d == null) {
            return null;
        }
        Payment payment = fromDocument(d);
        cachePayment(payment);
        return payment;
    }

    private Refund loadRefund(String refundId) {
        if (blank(refundId)) {
            return null;
        }
        Document d = refundsCollection().find(Filters.eq("_id", refundId)).first();
        if (d == null) {
            return null;
        }
        Refund refund = new Refund(d.getString("_id"), d.getString("paymentId"),
                d.get("amount", Number.class).floatValue(), d.getString("reason"), d.getString("refundStatus"),
                d.getString("requestedAt"), d.getString("completedAt"));
        cacheRefund(refund);
        return refund;
    }

    private static Document toDocument(Payment p) {
        return new Document("_id", p.getPaymentId())
                .append("paymentId", p.getPaymentId())
                .append("bookingId", p.getBookingId())
                .append("amount", (double) p.getAmount())
                .append("paymentStatus", p.getPaymentStatus())
                .append("gatewayReference", p.getGatewayReference())
                .append("paymentDate", p.getPaymentDate())
                .append("consumedAt", p.getConsumedAt());
    }

    private static Payment fromDocument(Document d) {
        return new Payment(d.getString("_id"), d.getString("bookingId"), d.get("amount", Number.class).floatValue(),
                d.getString("paymentStatus"), d.getString("gatewayReference"), d.getString("paymentDate"),
                d.getString("consumedAt"));
    }

    private static Document toDocument(Refund r) {
        return new Document("_id", r.getRefundId())
                .append("refundId", r.getRefundId())
                .append("paymentId", r.getPaymentId())
                .append("amount", (double) r.getAmount())
                .append("reason", r.getReason())
                .append("refundStatus", r.getRefundStatus())
                .append("requestedAt", r.getRequestedAt())
                .append("completedAt", r.getCompletedAt());
    }

    private void cachePayment(Payment payment) {
        synchronized (payments) {
            payments.removeIf(p -> p.getPaymentId().equals(payment.getPaymentId()));
            payments.add(payment);
        }
    }

    private void cacheRefund(Refund refund) {
        synchronized (refunds) {
            refunds.removeIf(r -> r.getRefundId().equals(refund.getRefundId()));
            refunds.add(refund);
        }
    }

    private void cacheReference(String reference, String paymentId) {
        synchronized (gatewayReferences) {
            gatewayReferences.add(new KeyValuePair<>(reference, paymentId));
        }
    }

    private void cacheRequest(String requestId, String userId, String bookingId, String operation, String paymentId) {
        ArrayList<KeyValuePair<String, String>> values = new ArrayList<>();
        values.add(new KeyValuePair<>("userId", userId));
        values.add(new KeyValuePair<>("bookingId", bookingId));
        values.add(new KeyValuePair<>("operation", operation));
        values.add(new KeyValuePair<>("paymentId", paymentId));
        synchronized (processedRequests) {
            processedRequests.removeIf(entry -> entry.getKey().equals(requestId));
            processedRequests.add(new KeyValuePair<>(requestId, values));
        }
    }

    private void audit(String eventType, String... keyValues) {
        if (auditLogService == null) {
            return;
        }
        ArrayList<KeyValuePair<String, String>> data = new ArrayList<>();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            data.add(new KeyValuePair<>(keyValues[i], keyValues[i + 1]));
        }
        data.add(new KeyValuePair<>("at", now()));
        try {
            auditLogService.recordAuditEntry(eventType, data);
        } catch (RuntimeException e) {
            // auditing must never break a payment; report locally instead
            System.err.println("[audit unavailable] " + eventType + " " + data);
        }
    }

    private static MongoCollection<Document> requests() { return DatabaseManager.get().shared().getCollection(REQUESTS); }
    private static MongoCollection<Document> activeAttempts() { return DatabaseManager.get().shared().getCollection(ACTIVE_ATTEMPTS); }
    private static MongoCollection<Document> paymentsCollection() { return DatabaseManager.get().shared().getCollection(PAYMENTS); }
    private static MongoCollection<Document> gatewayReferencesCollection() { return DatabaseManager.get().shared().getCollection(GATEWAY_REFERENCES); }
    private static MongoCollection<Document> refundsCollection() { return DatabaseManager.get().shared().getCollection(REFUNDS); }
    private static MongoCollection<Document> ledgers() { return DatabaseManager.get().shared().getCollection(REFUND_LEDGERS); }

    private static boolean isDuplicateKey(MongoWriteException e) {
        return e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY;
    }

    private static String valueOf(ArrayList<KeyValuePair<String, String>> list, String key) {
        return KeyValuePair.valueOf(list, key);
    }

    private static String money(float amount) { return String.format(Locale.ROOT, "%.2f", amount); }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    private static String now() { return LocalDateTime.now().withNano(0).toString(); }
}
