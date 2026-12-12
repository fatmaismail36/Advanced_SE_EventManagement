/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.booking;

import eventmangementsystem.event.EventBookingCanceller;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.event.NotificationService;
import eventmangementsystem.model.Booking;
import eventmangementsystem.model.BookingItem;
import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Objects;

public class CancellationManager implements EventBookingCanceller {

    private ArrayList<KeyValuePair<String,
            ArrayList<KeyValuePair<String, String>>>>
            cancellationPolicies = new ArrayList<>();

    private ArrayList<KeyValuePair<String,
            ArrayList<KeyValuePair<String, String>>>>
            cancellationRequests = new ArrayList<>();

    private BookingManager bookingManager;

    private TicketInventoryManager ticketInventoryManager;

    private SeatReservationManager seatReservationManager;

    private TicketIssuer ticketIssuer;

    private WaitingListManager waitingListManager;

    private ArrayList<String> releasedBookingIds =
            new ArrayList<>();

    // Constructor
    public CancellationManager(
            BookingManager bookingManager,
            TicketInventoryManager ticketInventoryManager,
            SeatReservationManager seatReservationManager,
            TicketIssuer ticketIssuer,
            WaitingListManager waitingListManager) {

        this.bookingManager =
                Objects.requireNonNull(bookingManager);

        this.ticketInventoryManager =
                Objects.requireNonNull(ticketInventoryManager);

        this.seatReservationManager =
                Objects.requireNonNull(seatReservationManager);

        this.ticketIssuer =
                Objects.requireNonNull(ticketIssuer);

        this.waitingListManager =
                Objects.requireNonNull(waitingListManager);
    }

    // ----- MongoDB storage (null = in-memory only) -----
    // "cancellations": one document per cancelled booking
    private SyncedRepository<CancellationRecord> cancellationStore;

    // JSON last written to MongoDB, so only changed records are saved
    private final ArrayList<KeyValuePair<String, String>> savedState =
            new ArrayList<>();

    /** Private storage format of "cancellations". */
    private static class CancellationRecord {
        String bookingId;
        ArrayList<KeyValuePair<String, String>> details; // reason, status, ...
        boolean resourcesReleased;                         // releasedBookingIds
    }

    // persistent = true: load from MongoDB now and save every change.
    // DatabaseManager.init(...) must have been called first.
    public CancellationManager(
            BookingManager bookingManager,
            TicketInventoryManager ticketInventoryManager,
            SeatReservationManager seatReservationManager,
            TicketIssuer ticketIssuer,
            WaitingListManager waitingListManager,
            boolean persistent) {

        this(bookingManager, ticketInventoryManager,
                seatReservationManager, ticketIssuer,
                waitingListManager);

        if (!persistent) {
            return;
        }

        cancellationStore = new SyncedRepository<>(
                "cancellations", CancellationRecord.class,
                r -> r.bookingId);

        for (CancellationRecord r : cancellationStore.findAll()) {

            cancellationRequests.add(new KeyValuePair<>(r.bookingId,
                    r.details == null ? new ArrayList<>() : r.details));

            if (r.resourcesReleased) {
                releasedBookingIds.add(r.bookingId);
            }
        }

        persistChanges();   // records what was loaded; writes nothing
    }

    // Private helper: save changed cancellation records, and the
    // bookings this class changed. Retried on the next change.
    private void persistChanges() {

        bookingManager.persistChanges();

        if (cancellationStore == null) {
            return;   // in-memory mode
        }

        HashSet<String> ids = new HashSet<>(releasedBookingIds);

        for (KeyValuePair<String,
                ArrayList<KeyValuePair<String, String>>> entry
                : cancellationRequests) {
            ids.add(entry.getKey());
        }

        for (String bookingId : ids) {

            CancellationRecord r = new CancellationRecord();
            r.bookingId = bookingId;
            r.resourcesReleased = releasedBookingIds.contains(bookingId);
            r.details = new ArrayList<>();

            for (KeyValuePair<String,
                    ArrayList<KeyValuePair<String, String>>> entry
                    : cancellationRequests) {
                if (bookingId.equals(entry.getKey())) {
                    r.details = entry.getValue();
                }
            }

            String json = cancellationStore.toJson(r);

            if (!json.equals(KeyValuePair.valueOf(savedState, bookingId))) {
                try {
                    cancellationStore.save(r);
                    KeyValuePair.put(savedState, bookingId, json);
                } catch (RuntimeException e) {
                    System.err.println("Could not save cancellation "
                            + bookingId + ": " + e.getMessage());
                    // never report an operation as done when MongoDB did not store it
                    throw new IllegalStateException("The change could not be saved to the database. Please try again.", e);
                }
            }
        }
    }

    // UML attribute notificationService (Rawan). Null = not connected
    // (stand-alone tests). Set once, after NotificationService exists.
    private volatile NotificationService notificationService;

    public void setNotificationService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Sends a notification AFTER a successful change. A failed message
    // never undoes the booking change; NotificationService keeps failed
    // ones for retry.
    private void notifyQuietly(java.util.function.Function<NotificationService, Boolean> send) {
        NotificationService service = notificationService;
        if (service == null) {
            return;
        }
        try {
            send.apply(service);
        } catch (RuntimeException e) {
            System.err.println("Notification failed: " + e.getMessage());
        }
    }

    // Cancel a booking requested by its owner
    public synchronized boolean cancelBooking(
            String attendeeId, String bookingId) {
        try {

            if (!bookingManager.verifyBookingAccess(
                    attendeeId, bookingId, "CANCEL")) {

                return false;
            }

            if (!evaluateCancellationPolicy(bookingId)) {
                return false;
            }

            return performCancellation(
                    bookingId, "Cancelled by attendee");
        } finally {
            persistChanges();
        }
    }

    // Cancel all eligible bookings for an event
    @Override
    public synchronized int cancelEventBookings(
            String eventId, String reason) {
        try {

            if (eventId == null || eventId.isBlank()) {
                return 0;
            }

            int cancelled = 0;

            // Close waiting lists before releasing tickets
            waitingListManager.closeEventWaitingList(eventId);

            for (Booking booking :
                    bookingManager.getEventBookings(eventId)) {

                if ("PENDING".equals(booking.getStatus())
                        || "CONFIRMED".equals(
                                booking.getStatus())) {

                    if (performCancellation(
                            booking.getBookingId(),
                            reason)) {

                        cancelled++;
                    }
                }
            }

            return cancelled;
        } finally {
            persistChanges();
        }
    }

    // Evaluate basic cancellation eligibility
    public synchronized boolean evaluateCancellationPolicy(
            String bookingId) {

        Booking booking =
                bookingManager.getBookingDetails(bookingId);

        if (booking == null) {
            return false;
        }

        // Temporary policy for local testing.
        // Event-specific rules will be integrated later.
        return "PENDING".equals(booking.getStatus())
                || "CONFIRMED".equals(booking.getStatus());
    }

    // Release inventory and seats after cancellation
    public synchronized boolean
            releaseCancelledBookingInventoryAndSeats(
                    String bookingId) {
        try {

            Booking booking =
                    bookingManager.getBookingDetails(bookingId);

            if (booking == null
                    || !"CANCELLED".equals(
                            booking.getStatus())) {

                return false;
            }

            if (releasedBookingIds.contains(bookingId)) {
                return false;
            }

            boolean inventoryReleased =
                    ticketInventoryManager
                            .releaseTicketInventory(bookingId);

            boolean seatsReleased =
                    seatReservationManager
                            .releaseSeatReservation(bookingId);

            releasedBookingIds.add(bookingId);

            // Offer released tickets to waiting customers
            if (inventoryReleased) {

                for (BookingItem item : booking.getItems()) {

                    waitingListManager.offerReleasedTickets(
                            item.getTicketTypeId(),
                            item.getQuantity());
                }
            }

            return inventoryReleased || seatsReleased;
        } finally {
            persistChanges();
        }
    }

    // Prepare refund processing
    public synchronized String initiateEligibleRefund(
            String bookingId) {
        try {

            Booking booking =
                    bookingManager.getBookingDetails(bookingId);

            if (booking == null
                    || !"CANCELLED".equals(
                            booking.getStatus())) {

                return "NOT_ELIGIBLE";
            }

            String previousStatus =
                    getRequestValue(
                            bookingId, "previousStatus");

            if ("PENDING".equals(previousStatus)) {
                return "NOT_REQUIRED";
            }

            if (!"CONFIRMED".equals(previousStatus)) {
                return "NOT_ELIGIBLE";
            }

            return requestRefundFromPaymentProcessor(bookingId);
        } finally {
            persistChanges();
        }
    }

    // ===== Refund through Fatma's PaymentProcessor (as a RefundGateway) =====

    // Null = not connected (stand-alone tests): refunds stay PENDING_REFUND,
    // which is shown truthfully and never reported as completed.
    private volatile RefundGateway paymentProcessor;

    /** Connects Fatma's PaymentProcessor, seen only as a RefundGateway (server composition root). */
    public void connectPaymentProcessor(RefundGateway paymentProcessor) {
        this.paymentProcessor = paymentProcessor;
    }

    // Refunds the remaining refundable amount of the booking's SUCCESSFUL
    // payment exactly once: a stored refundId that is not FAILED is never
    // requested again, and PaymentProcessor reserves the amount atomically
    // in refund_ledgers, so a repeat can never refund twice.
    private String requestRefundFromPaymentProcessor(String bookingId) {
        RefundGateway processor = paymentProcessor;
        if (processor == null) {
            saveRequestValue(bookingId, "refundStatus", "PENDING_REFUND");
            return "PENDING_REFUND";
        }
        String existing = getRequestValue(bookingId, "refundId");
        if (existing != null) {
            String status = processor.getRefundStatus(existing);
            if (status != null && !RefundGateway.REFUND_FAILED.equals(status)) {
                saveRequestValue(bookingId, "refundStatus", "REFUND_" + status);
                return "REFUND_" + status;
            }
        }
        String paidPaymentId = processor.findSuccessfulPaymentId(bookingId);
        if (paidPaymentId == null) {
            // confirmed without a payment record: nothing can be refunded
            saveRequestValue(bookingId, "refundStatus", "NO_PAYMENT_RECORD");
            return "NO_PAYMENT_RECORD";
        }
        float refundable = processor.getRefundableAmount(paidPaymentId);
        if (refundable <= 0f) {
            saveRequestValue(bookingId, "refundStatus", "REFUND_COMPLETED");
            return "REFUND_COMPLETED";
        }
        String reason = getRequestValue(bookingId, "reason");
        String refundId;
        try {
            refundId = processor.requestRefund(paidPaymentId, refundable,
                    reason == null ? "Booking cancelled" : reason);
        } catch (RuntimeException e) {
            // the cancellation stands; the refund is shown as not done and can be retried
            System.err.println("Refund for " + bookingId + " not requested: " + e.getMessage());
            saveRequestValue(bookingId, "refundStatus", "REFUND_FAILED");
            return "REFUND_FAILED";
        }
        String status = "REFUND_" + processor.getRefundStatus(refundId);
        saveRequestValue(bookingId, "refundId", refundId);
        saveRequestValue(bookingId, "refundStatus", status);
        return status;
    }

    /** Requests the refund again after a FAILED refund (never twice for a successful one). */
    public synchronized String retryRefund(String bookingId) {
        try {
            String current = getRefundStatus(bookingId);
            if (!"REFUND_FAILED".equals(current) && !"PENDING_REFUND".equals(current)) {
                return current;
            }
            return initiateEligibleRefund(bookingId);
        } finally {
            persistChanges();
        }
    }

    /** The PaymentProcessor refundId of a cancelled booking, or null. */
    public synchronized String getRefundId(String bookingId) {
        return bookingId == null ? null : getRequestValue(bookingId, "refundId");
    }

    // Retrieve cancellation status
    public synchronized String getCancellationStatus(
            String bookingId) {

        Booking booking =
                bookingManager.getBookingDetails(bookingId);

        if (booking == null) {
            return "NOT_FOUND";
        }

        String status =
                getRequestValue(bookingId, "status");

        return status == null
                ? "NOT_REQUESTED" : status;
    }

    // Refund state of a cancelled booking: REFUND_COMPLETED / REFUND_PENDING /
    // REFUND_FAILED (from PaymentProcessor), PENDING_REFUND (payment side not
    // connected), NO_PAYMENT_RECORD, NOT_REQUIRED (never paid) or NONE.
    public synchronized String getRefundStatus(String bookingId) {
        if (bookingId == null) {
            return "NONE";
        }
        String refund = getRequestValue(bookingId, "refundStatus");
        String refundId = getRequestValue(bookingId, "refundId");
        RefundGateway processor = paymentProcessor;
        if ("REFUND_PENDING".equals(refund) && refundId != null && processor != null) {
            String now = processor.getRefundStatus(refundId);   // authoritative refund state
            if (now != null) {
                refund = "REFUND_" + now;
                saveRequestValue(bookingId, "refundStatus", refund);
            }
        }
        if (refund != null) {
            return refund;
        }
        return "PENDING".equals(getRequestValue(bookingId, "previousStatus"))
                ? "NOT_REQUIRED" : "NONE";
    }

    // Why a booking was cancelled, or null if it was not.
    public synchronized String getCancellationReason(String bookingId) {
        return bookingId == null ? null : getRequestValue(bookingId, "reason");
    }

    // Coordinate the cancellation process
    private boolean performCancellation(
            String bookingId, String reason) {

        Booking booking =
                bookingManager.getBookingDetails(bookingId);

        if (booking == null) {
            return false;
        }

        String previousStatus = booking.getStatus();

        if ("CANCELLED".equals(previousStatus)) {
            return false;
        }

        if ("PENDING".equals(previousStatus)) {

            // BookingManager handles pending booking
            // resources and associated waiting list offers.
            if (!bookingManager.updateBookingStatus(
                    bookingId, "CANCEL")) {

                return false;
            }

            releasedBookingIds.add(bookingId);

            for (BookingItem item : booking.getItems()) {

                waitingListManager.offerReleasedTickets(
                        item.getTicketTypeId(),
                        item.getQuantity());
            }

        } else if ("CONFIRMED".equals(previousStatus)) {

            if (!booking.cancel()) {
                return false;
            }

            // Revoke all previously issued tickets
            ticketIssuer.revokeTickets(bookingId);

            releaseCancelledBookingInventoryAndSeats(
                    bookingId);

        } else {
            return false;
        }

        saveRequestValue(
                bookingId, "previousStatus",
                previousStatus);

        saveRequestValue(
                bookingId, "reason", reason);

        saveRequestValue(
                bookingId, "status", "CANCELLED");

        initiateEligibleRefund(bookingId);

        notifyQuietly(n -> n.sendCancellationConfirmation(bookingId));

        return true;
    }

    // Store cancellation request information
    private void saveRequestValue(
            String bookingId,
            String key,
            String value) {

        ArrayList<KeyValuePair<String, String>> details =
                null;

        for (KeyValuePair<String,
                ArrayList<KeyValuePair<String, String>>> entry
                : cancellationRequests) {

            if (bookingId.equals(entry.getKey())) {

                details = entry.getValue();
                break;
            }
        }

        if (details == null) {

            details = new ArrayList<>();

            cancellationRequests.add(
                    new KeyValuePair<>(
                            bookingId, details));
        }

        details.removeIf(entry ->
                key.equals(entry.getKey()));

        details.add(new KeyValuePair<>(key, value));
    }

    // Read cancellation request information
    private String getRequestValue(
            String bookingId, String key) {

        for (KeyValuePair<String,
                ArrayList<KeyValuePair<String, String>>> entry
                : cancellationRequests) {

            if (bookingId.equals(entry.getKey())) {

                for (KeyValuePair<String, String> detail
                        : entry.getValue()) {

                    if (key.equals(detail.getKey())) {
                        return detail.getValue();
                    }
                }
            }
        }

        return null;
    }
}

