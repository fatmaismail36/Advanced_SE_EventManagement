package eventmangementsystem.payment;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import eventmangementsystem.auth.AuthorizationService;
import eventmangementsystem.model.Booking;
import eventmangementsystem.booking.BookingManager;
import eventmangementsystem.booking.SeatReservationManager;
import eventmangementsystem.model.Ticket;
import eventmangementsystem.booking.TicketInventoryManager;
import eventmangementsystem.booking.TicketIssuer;
import eventmangementsystem.booking.WaitingListManager;
import eventmangementsystem.db.DatabaseManager;
import eventmangementsystem.event.NotificationService;
import eventmangementsystem.util.KeyValuePair;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import org.bson.Document;

/**
 * CheckoutService (class diagram, package 4) - coordinates one checkout per booking: pricing
 * (delegated), the payment request (delegated to PaymentProcessor), and the idempotent finalisation
 * after an authoritative payment SUCCESS (booking confirmation, inventory, seats, tickets, promotion
 * redemption, notifications). It implements CheckoutPaymentHandler, the single dependency-inversion
 * callback used by PaymentProcessor.
 *
 * It contains NO subtotal or discount algorithm (Booking.calculateTotal and the DiscountStrategy
 * classes do that) and NO payment logic (PaymentProcessor does that).
 *
 * Persistence: shared (Atlas) database through the existing DatabaseManager, never queued offline.
 *   checkout_sessions    _id = checkoutId ("CHK-" + bookingId): one session per booking
 *   finalised_checkouts  _id = bookingId: unique finalisation key (bookingId -> paymentId) with the
 *                        list of completed steps, so an interrupted finalisation resumes without
 *                        repeating a step that already succeeded.
 * The two ArrayList attributes are the in-memory views required by the diagram.
 */
public class CheckoutService implements CheckoutPaymentHandler {

    // ----- checkout session statuses -----
    public static final String STATUS_NONE = "NONE";
    public static final String STATUS_STARTED = "STARTED";
    public static final String STATUS_PAYMENT_PENDING = "PAYMENT_PENDING";
    public static final String STATUS_PAYMENT_FAILED = "PAYMENT_FAILED";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_CANCELLED = "CANCELLED";
    public static final String STATUS_EXPIRED = "EXPIRED";

    // ----- BookingManager.updateBookingStatus actions (contract with Andro) -----
    public static final String BOOKING_ACTION_START_CHECKOUT = "START_CHECKOUT";
    public static final String BOOKING_ACTION_CANCEL_CHECKOUT = "CANCEL_CHECKOUT";

    // ----- finalisation steps, each done at most once per booking -----
    static final String STEP_BOOKING_CONFIRMED = "BOOKING_CONFIRMED";
    static final String STEP_INVENTORY_CONFIRMED = "INVENTORY_CONFIRMED";
    static final String STEP_SEATS_CONFIRMED = "SEATS_CONFIRMED";
    static final String STEP_TICKETS_ISSUED = "TICKETS_ISSUED";
    static final String STEP_PROMOTION_REDEEMED = "PROMOTION_REDEEMED";
    static final String STEP_NOTIFIED = "NOTIFIED";
    static final String STEP_OFFER_FULFILLED = "OFFER_FULFILLED";

    static final String FINAL_IN_PROGRESS = "IN_PROGRESS";
    static final String FINAL_COMPLETED = "COMPLETED";

    static final String SESSIONS = "checkout_sessions";
    static final String FINALISED = "finalised_checkouts";

    private static final long FINALISATION_LEASE_MILLIS = 60_000L;
    /** A PAYMENT_PENDING checkout with no payment stored after this time can be cancelled (attempt never started). */
    private static final long PAYMENT_START_GRACE_MILLIS = 60_000L;
    private static final String ACTION_PAYMENT_SUBMIT = "MAKE_PAYMENT";   // same permission PaymentRemoteAdapter checks

    // ----- diagram attributes -----
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> checkoutSessions = new ArrayList<>(); // in-memory view
    private final ArrayList<KeyValuePair<String, String>> finalisedCheckouts = new ArrayList<>(); // bookingId -> paymentId view
    private int paymentTimeoutSeconds;
    private final BookingManager bookingManager;
    private final PaymentProcessor paymentProcessor;
    private final PromotionManager promotionManager;
    private final TicketInventoryManager ticketInventoryManager;
    private final SeatReservationManager seatReservationManager;
    private final TicketIssuer ticketIssuer;
    private final NotificationService notificationService;
    private final WaitingListManager waitingListManager;   // see the waiting-list note on completeCheckout()
    private final AuthorizationService authorizationService;

    /**
     * [P] Constructor injection (decision P04). After construction call
     * paymentProcessor.setCheckoutHandler(this) in the composition root.
     * @param paymentTimeoutSeconds how long a checkout may wait for payment, e.g. 900 (15 minutes)
     */
    public CheckoutService(BookingManager bookingManager, PaymentProcessor paymentProcessor,
                           PromotionManager promotionManager, TicketInventoryManager ticketInventoryManager,
                           SeatReservationManager seatReservationManager, TicketIssuer ticketIssuer,
                           NotificationService notificationService, WaitingListManager waitingListManager,
                           AuthorizationService authorizationService, int paymentTimeoutSeconds) {
        if (bookingManager == null || paymentProcessor == null || promotionManager == null
                || ticketInventoryManager == null || seatReservationManager == null || ticketIssuer == null
                || notificationService == null || waitingListManager == null || authorizationService == null) {
            throw new IllegalArgumentException("All CheckoutService dependencies are required");
        }
        if (paymentTimeoutSeconds <= 0) {
            throw new IllegalArgumentException("paymentTimeoutSeconds must be greater than 0");
        }
        this.bookingManager = bookingManager;
        this.paymentProcessor = paymentProcessor;
        this.promotionManager = promotionManager;
        this.ticketInventoryManager = ticketInventoryManager;
        this.seatReservationManager = seatReservationManager;
        this.ticketIssuer = ticketIssuer;
        this.notificationService = notificationService;
        this.waitingListManager = waitingListManager;
        this.authorizationService = authorizationService;
        this.paymentTimeoutSeconds = paymentTimeoutSeconds;
    }

    // =====================================================================
    // Starting and pricing a checkout
    // =====================================================================

    /**
     * Starts (or returns) the checkout of a booking and returns its checkoutId. promoCode is optional
     * (null or blank = none). An open checkout for the booking is returned as it is; a CANCELLED or
     * EXPIRED one is restarted; a COMPLETED one is rejected.
     * @throws IllegalArgumentException booking unknown, or promotion code not valid for this booking
     * @throws IllegalStateException checkout already completed, or BookingManager refused the checkout
     */
    public String startCheckout(String bookingId, String promoCode) {
        if (blank(bookingId)) {
            throw new IllegalArgumentException("bookingId is required");
        }
        Booking booking = bookingManager.getBookingDetails(bookingId);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found");
        }
        String checkoutId = checkoutIdFor(bookingId);
        Document existing = sessions().find(Filters.eq("_id", checkoutId)).first();
        if (existing != null) {
            String status = existing.getString("status");
            if (STATUS_COMPLETED.equals(status)) {
                throw new IllegalStateException("The checkout of this booking is already completed");
            }
            String latest = paymentProcessor.getLatestPaymentStatus(bookingId);
            if (Payment.PENDING.equals(latest) || Payment.SUCCESSFUL.equals(latest)) {
                return checkoutId;   // a payment is in flight or done: never restart
            }
            if (!STATUS_CANCELLED.equals(status) && !STATUS_EXPIRED.equals(status) && !isExpired(existing)) {
                return checkoutId;   // open checkout: same id, nothing recalculated
            }
        }
        String code = blank(promoCode) ? null : PromotionRule.normaliseCode(promoCode);
        float subtotal = Payment.round2(booking.calculateTotal());
        float total = calculateBookingTotal(bookingId, code);   // validates the code, throws if invalid
        float discount = Payment.round2(Math.max(0f, subtotal - total));
        String ruleId = code == null ? null : promotionManager.findRuleIdForCode(code);
        LocalDateTime now = LocalDateTime.now().withNano(0);

        Document session = new Document("_id", checkoutId)
                .append("bookingId", bookingId)
                .append("attendeeId", booking.getAttendeeId())
                .append("eventId", booking.getEventId())
                .append("promoCode", code)
                .append("ruleId", ruleId)
                .append("subtotal", (double) subtotal)
                .append("discount", (double) discount)
                .append("amount", (double) total)
                .append("status", STATUS_STARTED)
                .append("createdAt", now.toString())
                .append("expiresAt", now.plusSeconds(paymentTimeoutSeconds).toString());
        if (existing == null) {
            try {
                sessions().insertOne(session);
            } catch (MongoWriteException e) {
                if (isDuplicateKey(e)) {
                    return checkoutId;   // a concurrent call created it first
                }
                throw e;
            }
        } else {
            // restart a cancelled/expired checkout; the filter makes the restart happen only once
            Document replaced = sessions().findOneAndReplace(Filters.and(Filters.eq("_id", checkoutId),
                    Filters.eq("status", existing.getString("status")),
                    Filters.eq("createdAt", existing.getString("createdAt"))), session);
            if (replaced == null) {
                return checkoutId;   // someone else restarted it concurrently
            }
        }
        boolean accepted;
        try {
            accepted = bookingManager.updateBookingStatus(bookingId, BOOKING_ACTION_START_CHECKOUT);
        } catch (RuntimeException e) {
            sessions().updateOne(Filters.eq("_id", checkoutId), Updates.set("status", STATUS_CANCELLED));
            throw e;
        }
        if (!accepted) {
            sessions().updateOne(Filters.eq("_id", checkoutId), Updates.set("status", STATUS_CANCELLED));
            throw new IllegalStateException("The booking cannot be checked out in its current state");
        }
        cacheSession(session);
        return checkoutId;
    }

    /**
     * Coordinates pricing only: Booking.calculateTotal() gives the subtotal, PromotionManager validates
     * the code and delegates the discount to the registered DiscountStrategy, Booking.applyDiscount()
     * applies it. Returns subtotal - discount (never negative), rounded to 2 decimals.
     * @throws IllegalArgumentException booking unknown, or promoCode given but not valid for the booking
     */
    public float calculateBookingTotal(String bookingId, String promoCode) {
        if (blank(bookingId)) {
            throw new IllegalArgumentException("bookingId is required");
        }
        Booking booking = bookingManager.getBookingDetails(bookingId);
        if (booking == null) {
            throw new IllegalArgumentException("Booking not found");
        }
        float subtotal = Payment.round2(booking.calculateTotal());
        float discount = 0f;
        if (!blank(promoCode)) {
            if (!promotionManager.validatePromotion(promoCode, booking.getAttendeeId(), bookingId)) {
                throw new IllegalArgumentException("Promotion code is not valid for this booking");
            }
            discount = Payment.round2(Math.min(subtotal, Math.max(0f, promotionManager.calculateDiscount(bookingId, promoCode))));
        }
        booking.applyDiscount(discount);
        return Payment.round2(Math.max(0f, subtotal - discount));
    }

    /**
     * CheckoutPaymentHandler: the ONLY source of the amount charged. Requires an open, unexpired
     * checkout (STARTED or PAYMENT_FAILED; PAYMENT_PENDING only to recover an attempt that never
     * reached the gateway). Recomputes the total server-side, stores it in the session and moves it
     * to PAYMENT_PENDING atomically, so a concurrent cancelCheckout() cannot succeed afterwards.
     * @throws IllegalStateException no open checkout, checkout expired, or promotion no longer valid
     */
    @Override
    public float getAuthoritativeAmount(String bookingId) {
        Document session = loadSessionByBooking(bookingId);
        if (session == null) {
            throw new IllegalStateException("No checkout has been started for this booking");
        }
        String status = session.getString("status");
        if (!STATUS_STARTED.equals(status) && !STATUS_PAYMENT_FAILED.equals(status) && !STATUS_PAYMENT_PENDING.equals(status)) {
            throw new IllegalStateException("The checkout is not open for payment (" + status + ")");
        }
        if (isExpired(session)) {
            expireSession(session);
            throw new IllegalStateException("The checkout has expired; please start it again");
        }
        if (STATUS_PAYMENT_PENDING.equals(status)
                && Payment.FAILED.equals(paymentProcessor.getLatestPaymentStatus(bookingId))) {
            handleFailedPayment(bookingId);   // remote retry path: record the earlier failure once
        }
        float total;
        try {
            total = calculateBookingTotal(bookingId, session.getString("promoCode"));
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("The promotion code is no longer valid; cancel and start the checkout again");
        }
        float discount = Payment.round2((float) Math.max(0d, doubleOf(session, "subtotal") - total));
        Document updated = sessions().findOneAndUpdate(
                Filters.and(Filters.eq("_id", session.getString("_id")),
                        Filters.in("status", STATUS_STARTED, STATUS_PAYMENT_FAILED, STATUS_PAYMENT_PENDING)),
                Updates.combine(Updates.set("amount", (double) total),
                        Updates.set("discount", (double) discount),
                        Updates.set("status", STATUS_PAYMENT_PENDING),
                        Updates.set("pendingSinceMillis", System.currentTimeMillis())),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
        if (updated == null) {
            throw new IllegalStateException("The checkout changed while preparing the payment");
        }
        cacheSession(updated);
        return total;
    }

    // =====================================================================
    // Payment
    // =====================================================================

    /**
     * Local (in-process GUI) payment entry point. Authorises the checkout owner, then asks
     * PaymentProcessor for a first attempt or, after a FAILED attempt, a retry. A PENDING or
     * SUCCESSFUL attempt is returned as it is and never charged again. Returns the paymentId.
     * @throws IllegalArgumentException unknown checkout
     * @throws IllegalStateException not permitted, or checkout not open for payment
     */
    public String processCheckoutPayment(String checkoutId) {
        Document session = loadSession(checkoutId);
        if (session == null) {
            throw new IllegalArgumentException("Checkout not found");
        }
        String bookingId = session.getString("bookingId");
        String userId = session.getString("attendeeId");
        if (!authorizationService.authorize(userId, ACTION_PAYMENT_SUBMIT)) {
            throw new IllegalStateException("Not permitted");
        }
        List<Payment> attempts = paymentProcessor.getBookingPayments(bookingId);
        Payment latest = attempts.isEmpty() ? null : attempts.get(attempts.size() - 1);
        if (latest != null && !Payment.FAILED.equals(latest.getPaymentStatus())) {
            return latest.getPaymentId();   // PENDING or SUCCESSFUL: no new charge
        }
        String requestId = safeRequestId(checkoutId + ":" + (attempts.size() + 1));
        String paymentId = latest == null
                ? paymentProcessor.submitPayment(userId, bookingId, requestId)
                : paymentProcessor.retryPayment(userId, bookingId, requestId);
        if (Payment.FAILED.equals(paymentProcessor.getPaymentStatus(paymentId))) {
            handleFailedPayment(bookingId);
        }
        return paymentId;
    }

    /** CheckoutPaymentHandler: called by PaymentProcessor only after an authoritative SUCCESS. */
    @Override
    public boolean onPaymentConfirmed(String bookingId, String paymentReference) {
        return completeCheckout(bookingId, paymentReference);
    }

    // =====================================================================
    // Finalisation
    // =====================================================================

    /**
     * Finalises the checkout exactly once for the payment found by gateway reference. The payment must
     * belong to the booking, have the session's amount, be SUCCESSFUL (already verified against the
     * gateway by PaymentProcessor) and not be consumed. The unique key finalised_checkouts._id =
     * bookingId binds the booking to one paymentId; each step is recorded when it succeeds, so a repeated
     * callback or an interrupted run resumes without double confirmation, double tickets or double
     * redemption. Returns true when finalisation is complete (also on a repeat for the same payment).
     *
     * Waiting-list offer: when the booking was created by accepting an offer, the offer is moved to
     * FULFILLED with WaitingListManager.confirmOfferPurchase(offerId, bookingId) as one more
     * exactly-once step (offerId from BookingManager.getWaitingListOfferId; closes open item I06).
     */
    public boolean completeCheckout(String bookingId, String paymentReference) {
        if (blank(bookingId) || blank(paymentReference)) {
            return false;
        }
        Payment payment = paymentProcessor.findPaymentByGatewayReference(paymentReference);
        if (payment == null) {
            return false;
        }
        Document done = finalised().find(Filters.eq("_id", bookingId)).first();
        if (done != null && FINAL_COMPLETED.equals(done.getString("state"))) {
            return payment.getPaymentId().equals(done.getString("paymentId"));
        }
        Document session = loadSessionByBooking(bookingId);
        if (session == null || !verifyPaymentForBooking(bookingId, payment)) {
            return false;
        }
        Document claim = claimFinalisation(bookingId, payment.getPaymentId());
        if (claim == null) {
            Document current = finalised().find(Filters.eq("_id", bookingId)).first();
            return current != null && FINAL_COMPLETED.equals(current.getString("state"))
                    && payment.getPaymentId().equals(current.getString("paymentId"));
        }
        List<String> completed = new ArrayList<>(claim.getList("completedSteps", String.class, new ArrayList<>()));
        try {
            runStep(bookingId, completed, STEP_BOOKING_CONFIRMED,
                    () -> bookingManager.confirmBooking(bookingId, Payment.SUCCESSFUL));
            runStep(bookingId, completed, STEP_INVENTORY_CONFIRMED,
                    () -> ticketInventoryManager.confirmTicketAllocation(bookingId));
            runStep(bookingId, completed, STEP_SEATS_CONFIRMED,   // only bookings with chosen seats
                    () -> !bookingManager.hasSeatSelection(bookingId)
                            || seatReservationManager.confirmSeatReservation(bookingId));
            runStep(bookingId, completed, STEP_TICKETS_ISSUED, () -> {
                List<Ticket> already = ticketIssuer.getIssuedTickets(bookingId);
                if (already != null && !already.isEmpty()) {
                    return true;   // issued by an interrupted earlier run: never issue twice
                }
                List<Ticket> issued = ticketIssuer.issueTicketsForBooking(bookingId);
                return issued != null && !issued.isEmpty();
            });
            String offerId = bookingManager.getWaitingListOfferId(bookingId);
            if (offerId != null) {
                // State pattern: AWAITING_PAYMENT -> FULFILLED only after a verified payment
                runStep(bookingId, completed, STEP_OFFER_FULFILLED,
                        () -> waitingListManager.confirmOfferPurchase(offerId, bookingId));
            }
            String ruleId = session.getString("ruleId");
            if (ruleId != null) {
                runStep(bookingId, completed, STEP_PROMOTION_REDEEMED, () -> {
                    boolean withinQuota = promotionManager.recordPromotionRedemption(ruleId, bookingId);
                    if (!withinQuota) {
                        // accepted last-slot race (P12): the payment was already taken with the discount
                        sessions().updateOne(Filters.eq("_id", session.getString("_id")),
                                Updates.set("promotionWithinQuota", false));
                    }
                    return true;
                });
            }
            notifyBestEffort(bookingId, session.getString("attendeeId"), completed);

            finalised().updateOne(Filters.eq("_id", bookingId), Updates.combine(
                    Updates.set("state", FINAL_COMPLETED),
                    Updates.set("completedAt", now()),
                    Updates.set("lockedUntilMillis", 0L)));
            Document updatedSession = sessions().findOneAndUpdate(Filters.eq("_id", session.getString("_id")),
                    Updates.combine(Updates.set("status", STATUS_COMPLETED),
                            Updates.set("paymentId", payment.getPaymentId()),
                            Updates.set("completedAt", now())),
                    new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
            cacheFinalised(bookingId, payment.getPaymentId());
            if (updatedSession != null) {
                cacheSession(updatedSession);
            }
            return true;
        } catch (RuntimeException e) {
            // keep IN_PROGRESS and the completed steps; release the lease so a retry can resume now
            finalised().updateOne(Filters.and(Filters.eq("_id", bookingId), Filters.eq("state", FINAL_IN_PROGRESS)),
                    Updates.combine(Updates.set("lockedUntilMillis", 0L),
                            Updates.set("lastError", String.valueOf(e.getMessage()))));
            System.err.println("[CheckoutService] finalisation of " + bookingId + " deferred: " + e.getMessage());
            return false;
        }
    }

    /** True only when the finalisation of this booking has COMPLETED (not merely started). */
    public boolean isCheckoutFinalized(String bookingId) {
        if (blank(bookingId)) {
            return false;
        }
        Document done = finalised().find(Filters.eq("_id", bookingId)).first();
        return done != null && FINAL_COMPLETED.equals(done.getString("state"));
    }

    private boolean verifyPaymentForBooking(String bookingId, Payment payment) {
        if (payment == null || !bookingId.equals(payment.getBookingId())) {
            return false;
        }
        if (!payment.isSuccessful() || payment.getGatewayReference() == null || payment.isConsumed()) {
            return false;
        }
        Document session = loadSessionByBooking(bookingId);
        if (session == null || session.get("amount") == null) {
            return false;
        }
        return payment.matches(bookingId, (float) doubleOf(session, "amount"));
    }

    // =====================================================================
    // Failure, cancellation, status
    // =====================================================================

    /**
     * Marks the checkout PAYMENT_FAILED (so a retry is possible) when the booking's latest payment
     * FAILED, and tells BookingManager once. Returns true when the checkout is in PAYMENT_FAILED.
     */
    public boolean handleFailedPayment(String bookingId) {
        if (blank(bookingId) || !Payment.FAILED.equals(paymentProcessor.getLatestPaymentStatus(bookingId))) {
            return false;
        }
        Document session = loadSessionByBooking(bookingId);
        if (session == null) {
            return false;
        }
        Document updated = sessions().findOneAndUpdate(
                Filters.and(Filters.eq("_id", session.getString("_id")),
                        Filters.in("status", STATUS_STARTED, STATUS_PAYMENT_PENDING)),
                Updates.set("status", STATUS_PAYMENT_FAILED),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
        if (updated != null) {
            cacheSession(updated);
            bookingManager.recordBookingFailure(bookingId, "PAYMENT_FAILED");
            return true;
        }
        Document current = loadSession(session.getString("_id"));
        return current != null && STATUS_PAYMENT_FAILED.equals(current.getString("status"));
    }

    /**
     * Cancels a checkout that has no PENDING or SUCCESSFUL payment and releases its inventory and seat
     * holds through Andro's managers. Calling it again on a cancelled checkout repeats the (idempotent)
     * releases and returns true. Returns false for unknown, paid, pending or completed checkouts.
     */
    public boolean cancelCheckout(String checkoutId) {
        Document session = loadSession(checkoutId);
        if (session == null) {
            return false;
        }
        String bookingId = session.getString("bookingId");
        String latest = paymentProcessor.getLatestPaymentStatus(bookingId);
        if (Payment.PENDING.equals(latest) || Payment.SUCCESSFUL.equals(latest)) {
            return false;
        }
        if (!STATUS_CANCELLED.equals(session.getString("status"))) {
            // PAYMENT_PENDING with no stored payment (an attempt that never started) is cancellable
            // only after a grace period, so a payment that is being created right now is not cut off.
            long staleBefore = System.currentTimeMillis() - PAYMENT_START_GRACE_MILLIS;
            Document updated = sessions().findOneAndUpdate(
                    Filters.and(Filters.eq("_id", checkoutId), Filters.or(
                            Filters.in("status", STATUS_STARTED, STATUS_PAYMENT_FAILED, STATUS_EXPIRED),
                            Filters.and(Filters.eq("status", STATUS_PAYMENT_PENDING),
                                    Filters.or(Filters.exists("pendingSinceMillis", false),
                                            Filters.lt("pendingSinceMillis", staleBefore))))),
                    Updates.combine(Updates.set("status", STATUS_CANCELLED), Updates.set("cancelledAt", now())),
                    new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
            if (updated == null) {
                return false;   // a payment started or the checkout completed meanwhile
            }
            cacheSession(updated);
        }
        ticketInventoryManager.releaseTicketInventory(bookingId);
        seatReservationManager.releaseSeatReservation(bookingId);
        bookingManager.updateBookingStatus(bookingId, BOOKING_ACTION_CANCEL_CHECKOUT);
        return true;
    }

    /**
     * Current checkout status of a booking: NONE, STARTED, PAYMENT_PENDING, PAYMENT_FAILED, COMPLETED,
     * CANCELLED or EXPIRED. It follows the latest payment: a FAILED payment moves the checkout to
     * PAYMENT_FAILED, and an open, unpaid checkout past its expiry becomes EXPIRED.
     */
    public String getCheckoutStatus(String bookingId) {
        Document session = loadSessionByBooking(bookingId);
        if (session == null) {
            return STATUS_NONE;
        }
        String status = session.getString("status");
        if (STATUS_COMPLETED.equals(status) || STATUS_CANCELLED.equals(status) || STATUS_EXPIRED.equals(status)) {
            return status;
        }
        String latest = paymentProcessor.getLatestPaymentStatus(bookingId);
        if (Payment.SUCCESSFUL.equals(latest)) {
            return isCheckoutFinalized(bookingId) ? STATUS_COMPLETED : STATUS_PAYMENT_PENDING;
        }
        if (Payment.PENDING.equals(latest)) {
            return STATUS_PAYMENT_PENDING;
        }
        if (isExpired(session) && expireSession(session)) {
            return STATUS_EXPIRED;
        }
        if (Payment.FAILED.equals(latest)) {
            handleFailedPayment(bookingId);
            return STATUS_PAYMENT_FAILED;
        }
        Document current = loadSession(session.getString("_id"));
        return current == null ? STATUS_NONE : current.getString("status");
    }

    /**
     * Read-only order summary for the GUI. Keys: checkoutId, bookingId, eventId, subtotal, promoCode,
     * discount, total, status, expiresAt. Returns an empty list for an unknown checkout.
     */
    public ArrayList<KeyValuePair<String, String>> getOrderSummary(String checkoutId) {
        ArrayList<KeyValuePair<String, String>> summary = new ArrayList<>();
        Document session = loadSession(checkoutId);
        if (session == null) {
            return summary;
        }
        String bookingId = session.getString("bookingId");
        summary.add(new KeyValuePair<>("checkoutId", checkoutId));
        summary.add(new KeyValuePair<>("bookingId", bookingId));
        summary.add(new KeyValuePair<>("eventId", session.getString("eventId")));
        summary.add(new KeyValuePair<>("subtotal", money(doubleOf(session, "subtotal"))));
        summary.add(new KeyValuePair<>("promoCode", session.getString("promoCode") == null ? "" : session.getString("promoCode")));
        summary.add(new KeyValuePair<>("discount", money(doubleOf(session, "discount"))));
        summary.add(new KeyValuePair<>("total", money(doubleOf(session, "amount"))));
        summary.add(new KeyValuePair<>("status", getCheckoutStatus(bookingId)));
        summary.add(new KeyValuePair<>("expiresAt", session.getString("expiresAt")));
        return summary;
    }

    // =====================================================================
    // Private helpers
    // =====================================================================

    /** Insert-first claim, or takes over an expired lease of the SAME payment. Null if not claimable. */
    private Document claimFinalisation(String bookingId, String paymentId) {
        long nowMillis = System.currentTimeMillis();
        Document claim = new Document("_id", bookingId)
                .append("paymentId", paymentId)
                .append("state", FINAL_IN_PROGRESS)
                .append("completedSteps", new ArrayList<String>())
                .append("startedAt", now())
                .append("lockedUntilMillis", nowMillis + FINALISATION_LEASE_MILLIS);
        try {
            finalised().insertOne(claim);
            return claim;
        } catch (MongoWriteException e) {
            if (!isDuplicateKey(e)) {
                throw e;
            }
        }
        return finalised().findOneAndUpdate(
                Filters.and(Filters.eq("_id", bookingId),
                        Filters.eq("paymentId", paymentId),
                        Filters.eq("state", FINAL_IN_PROGRESS),
                        Filters.lt("lockedUntilMillis", nowMillis)),
                Updates.set("lockedUntilMillis", nowMillis + FINALISATION_LEASE_MILLIS),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
    }

    private void runStep(String bookingId, List<String> completed, String step, BooleanSupplier action) {
        if (completed.contains(step)) {
            return;
        }
        if (!action.getAsBoolean()) {
            throw new IllegalStateException("Finalisation step " + step + " was refused");
        }
        finalised().updateOne(Filters.eq("_id", bookingId), Updates.addToSet("completedSteps", step));
        completed.add(step);
    }

    /** Notifications never block finalisation; a failure is logged and the step is simply not recorded. */
    private void notifyBestEffort(String bookingId, String attendeeId, List<String> completed) {
        if (completed.contains(STEP_NOTIFIED)) {
            return;
        }
        try {
            notificationService.sendBookingConfirmation(bookingId);
            List<Ticket> tickets = ticketIssuer.getIssuedTickets(bookingId);
            if (tickets != null) {
                for (Ticket ticket : tickets) {
                    notificationService.sendQRTicket(ticket.getTicketId(), attendeeId);
                }
            }
            finalised().updateOne(Filters.eq("_id", bookingId), Updates.addToSet("completedSteps", STEP_NOTIFIED));
            completed.add(STEP_NOTIFIED);
        } catch (RuntimeException e) {
            System.err.println("[CheckoutService] notification for " + bookingId + " failed: " + e.getMessage());
        }
    }

    /** Moves an open, unpaid checkout to EXPIRED. True if this call expired it. */
    private boolean expireSession(Document session) {
        String latest = paymentProcessor.getLatestPaymentStatus(session.getString("bookingId"));
        if (Payment.PENDING.equals(latest) || Payment.SUCCESSFUL.equals(latest)) {
            return false;   // a payment is in flight or done: never expire it
        }
        Document updated = sessions().findOneAndUpdate(
                Filters.and(Filters.eq("_id", session.getString("_id")),
                        Filters.in("status", STATUS_STARTED, STATUS_PAYMENT_FAILED, STATUS_PAYMENT_PENDING)),
                Updates.set("status", STATUS_EXPIRED),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
        if (updated == null) {
            return false;
        }
        cacheSession(updated);
        return true;
    }

    private boolean isExpired(Document session) {
        String expiresAt = session.getString("expiresAt");
        if (expiresAt == null) {
            return false;
        }
        try {
            return LocalDateTime.now().isAfter(LocalDateTime.parse(expiresAt));
        } catch (DateTimeParseException e) {
            return true;   // unreadable expiry: fail closed
        }
    }

    private Document loadSession(String checkoutId) {
        return blank(checkoutId) ? null : sessions().find(Filters.eq("_id", checkoutId)).first();
    }

    private Document loadSessionByBooking(String bookingId) {
        return blank(bookingId) ? null : loadSession(checkoutIdFor(bookingId));
    }

    private void cacheSession(Document session) {
        ArrayList<KeyValuePair<String, String>> fields = new ArrayList<>();
        for (String key : new String[] {"bookingId", "attendeeId", "eventId", "promoCode", "ruleId", "status", "expiresAt"}) {
            fields.add(new KeyValuePair<>(key, session.getString(key)));
        }
        fields.add(new KeyValuePair<>("amount", money(doubleOf(session, "amount"))));
        String checkoutId = session.getString("_id");
        synchronized (checkoutSessions) {
            checkoutSessions.removeIf(kv -> kv.getKey().equals(checkoutId));
            checkoutSessions.add(new KeyValuePair<>(checkoutId, fields));
        }
    }

    private void cacheFinalised(String bookingId, String paymentId) {
        synchronized (finalisedCheckouts) {
            finalisedCheckouts.removeIf(kv -> kv.getKey().equals(bookingId));
            finalisedCheckouts.add(new KeyValuePair<>(bookingId, paymentId));
        }
    }

    private static String checkoutIdFor(String bookingId) { return "CHK-" + bookingId; }

    /** requestIds accept only letters, digits, ':', '_' and '-' (PaymentProcessor rule). */
    private static String safeRequestId(String raw) {
        String cleaned = raw.replaceAll("[^A-Za-z0-9:_\\-]", "_");
        return cleaned.length() > 100 ? cleaned.substring(cleaned.length() - 100) : cleaned;
    }

    private static double doubleOf(Document d, String key) {
        Object value = d.get(key);
        return value instanceof Number ? ((Number) value).doubleValue() : 0d;
    }

    private static MongoCollection<Document> sessions() { return DatabaseManager.get().shared().getCollection(SESSIONS); }
    private static MongoCollection<Document> finalised() { return DatabaseManager.get().shared().getCollection(FINALISED); }

    private static boolean isDuplicateKey(MongoWriteException e) {
        return e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY;
    }

    private static String money(double amount) { return String.format(Locale.ROOT, "%.2f", amount); }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    private static String now() { return LocalDateTime.now().withNano(0).toString(); }
}
