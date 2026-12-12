/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.booking;

import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.event.NotificationService;
import eventmangementsystem.model.Booking;
import eventmangementsystem.model.TicketType;
import eventmangementsystem.util.KeyValuePair;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class WaitingListManager {

    private ArrayList<KeyValuePair<String, List<String>>>
            waitingQueues = new ArrayList<>();

    private ArrayList<WaitingListOffer> activeOffers =
            new ArrayList<>();

    private int offerExpiryMinutes = 15;

    private List<String> closedEventIds =
            new ArrayList<>();

    private BookingManager bookingManager;

    private TicketInventoryManager ticketInventoryManager;

    // Constructor
    public WaitingListManager(
            BookingManager bookingManager,
            TicketInventoryManager ticketInventoryManager) {

        this.bookingManager =
                Objects.requireNonNull(bookingManager);

        this.ticketInventoryManager =
                Objects.requireNonNull(ticketInventoryManager);
    }

    // ----- MongoDB storage (null = in-memory only) -----
    // "waiting_lists"              : one queue per ticket type (FIFO order)
    // "waiting_list_offers"        : one document per offer, with its state
    // "waiting_list_closed_events" : events whose waiting lists are closed
    private SyncedRepository<QueueRecord> queueStore;
    private SyncedRepository<OfferRecord> offerStore;
    private SyncedRepository<ClosedRecord> closedStore;

    // JSON last written to MongoDB, one pair per record key. Shared with
    // BookingManager (it saves offers through saveOffer()), so every read
    // and write is synchronized on this list.
    private final ArrayList<KeyValuePair<String, String>> savedState =
            new ArrayList<>();

    /** Private storage format of "waiting_lists". */
    private static class QueueRecord {
        String ticketTypeId;
        List<String> attendeeIds;
    }

    /** Private storage format of "waiting_list_offers". */
    private static class OfferRecord {
        String offerId;
        String attendeeId;
        String ticketTypeId;
        LocalDateTime expiresAt;
        String bookingId;
        String status;            // OFFERED, AWAITING_PAYMENT, ...
    }

    /** Private storage format of "waiting_list_closed_events". */
    private static class ClosedRecord {
        String eventId;
    }

    // persistent = true: load from MongoDB now and save every change.
    // DatabaseManager.init(...) must have been called first.
    public WaitingListManager(
            BookingManager bookingManager,
            TicketInventoryManager ticketInventoryManager,
            boolean persistent) {

        this(bookingManager, ticketInventoryManager);

        if (!persistent) {
            return;
        }

        queueStore = new SyncedRepository<>(
                "waiting_lists", QueueRecord.class,
                r -> r.ticketTypeId);

        offerStore = new SyncedRepository<>(
                "waiting_list_offers", OfferRecord.class,
                r -> r.offerId);

        closedStore = new SyncedRepository<>(
                "waiting_list_closed_events", ClosedRecord.class,
                r -> r.eventId);

        for (QueueRecord r : queueStore.findAll()) {
            waitingQueues.add(new KeyValuePair<>(r.ticketTypeId,
                    r.attendeeIds == null
                            ? new ArrayList<>()
                            : new ArrayList<>(r.attendeeIds)));
        }

        for (OfferRecord r : offerStore.findAll()) {

            WaitingListOffer offer = WaitingListOffer.restore(
                    r.offerId, r.attendeeId, r.ticketTypeId,
                    r.expiresAt, r.bookingId, r.status);

            activeOffers.add(offer);

            if (r.bookingId != null) {
                bookingManager.linkOffer(r.bookingId, offer);
            }
        }

        for (ClosedRecord r : closedStore.findAll()) {
            closedEventIds.add(r.eventId);
        }

        // Offers changed inside BookingManager are saved here too
        bookingManager.setOfferSaver(this::saveOffer);

        persistChanges();   // records what was loaded; writes nothing
    }

    // Private helper: save queues, offers and closed events that
    // changed. A failed write is retried on the next change.
    private void persistChanges() {

        if (queueStore == null) {
            return;   // in-memory mode
        }

        for (KeyValuePair<String, List<String>> entry : waitingQueues) {

            QueueRecord r = new QueueRecord();
            r.ticketTypeId = entry.getKey();
            r.attendeeIds = entry.getValue();
            saveIfChanged(queueStore, "queue:" + r.ticketTypeId, r);
        }

        for (WaitingListOffer offer : activeOffers) {
            saveOffer(offer);
        }

        for (String eventId : closedEventIds) {

            ClosedRecord r = new ClosedRecord();
            r.eventId = eventId;
            saveIfChanged(closedStore, "closed:" + eventId, r);
        }
    }

    // Private helper: save one offer if its state, booking or deadline
    // changed (also called by BookingManager)
    private void saveOffer(WaitingListOffer offer) {

        if (offerStore == null || offer == null) {
            return;
        }

        OfferRecord r = new OfferRecord();

        synchronized (offer) {
            r.offerId = offer.getOfferId();
            r.attendeeId = offer.getAttendeeId();
            r.ticketTypeId = offer.getTicketTypeId();
            r.expiresAt = offer.getExpiresAt();
            r.bookingId = offer.getBookingId();
            r.status = offer.getStatus();
        }

        saveIfChanged(offerStore, "offer:" + r.offerId, r);
    }

    // Private helper: write a record only when its JSON changed
    private <T> void saveIfChanged(
            SyncedRepository<T> store, String key, T record) {

        String json = store.toJson(record);

        String saved;
        synchronized (savedState) {
            saved = KeyValuePair.valueOf(savedState, key);
        }

        if (json.equals(saved)) {
            return;
        }

        try {
            store.save(record);
            synchronized (savedState) {
                KeyValuePair.put(savedState, key, json);
            }
        } catch (RuntimeException e) {
            System.err.println("Could not save " + key
                    + ": " + e.getMessage());
            // never report an operation as done when MongoDB did not store it
            throw new IllegalStateException("The change could not be saved to the database. Please try again.", e);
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

    // Join the waiting list
    public synchronized boolean joinWaitingList(
            String attendeeId, String ticketTypeId) {
        try {

            if (attendeeId == null || attendeeId.isBlank()
                    || !isEventOpen(ticketTypeId)) {

                return false;
            }

            if (ticketInventoryManager.getAvailableQuantity(
                    ticketTypeId) > 0) {

                return false;
            }

            List<String> queue = findQueue(ticketTypeId);

            if (queue != null && queue.contains(attendeeId)) {
                return false;
            }

            for (WaitingListOffer offer : activeOffers) {

                if (attendeeId.equals(offer.getAttendeeId())
                        && ticketTypeId.equals(
                                offer.getTicketTypeId())
                        && isActive(offer)) {

                    return false;
                }
            }

            if (queue == null) {

                queue = new ArrayList<>();

                waitingQueues.add(new KeyValuePair<>(
                        ticketTypeId, queue));
            }

            queue.add(attendeeId);

            return true;
        } finally {
            persistChanges();
        }
    }

    // Leave the waiting list
    public synchronized boolean leaveWaitingList(
            String attendeeId, String ticketTypeId) {
        try {

            List<String> queue = findQueue(ticketTypeId);

            return queue != null && queue.remove(attendeeId);
        } finally {
            persistChanges();
        }
    }

    // Retrieve the current waiting queue
    public synchronized List<String> getQueue(
            String ticketTypeId) {

        List<String> queue = findQueue(ticketTypeId);

        return queue == null
                ? new ArrayList<>()
                : new ArrayList<>(queue);
    }

    /** How many people wait for this ticket type (no IDs: safe to show to attendees). */
    public synchronized int getQueueSize(String ticketTypeId) {
        List<String> queue = findQueue(ticketTypeId);
        return queue == null ? 0 : queue.size();
    }

    // Get an attendee's waiting list position
    public synchronized int getWaitingListPosition(
            String attendeeId, String ticketTypeId) {

        List<String> queue = findQueue(ticketTypeId);

        if (queue == null) {
            return -1;
        }

        int index = queue.indexOf(attendeeId);

        return index == -1 ? -1 : index + 1;
    }

    // Offer newly released tickets
    public synchronized String offerReleasedTickets(
            String ticketTypeId, int quantity) {
        try {

            return advanceQueue(ticketTypeId, quantity);
        } finally {
            persistChanges();
        }
    }

    // Ticket types whose waiting list an attendee is on
    // (for the Waiting List screen).
    public synchronized List<String> getWaitingListsForAttendee(
            String attendeeId) {

        List<String> result = new ArrayList<>();

        for (KeyValuePair<String, List<String>> entry
                : waitingQueues) {

            if (attendeeId != null
                    && entry.getValue().contains(attendeeId)) {

                result.add(entry.getKey());
            }
        }

        return result;
    }

    // Every offer made to an attendee, in any state (the offer's
    // State pattern history), newest first.
    public synchronized List<WaitingListOffer> getOffersForAttendee(
            String attendeeId) {

        List<WaitingListOffer> result = new ArrayList<>();

        for (WaitingListOffer offer : activeOffers) {

            if (attendeeId != null
                    && attendeeId.equals(offer.getAttendeeId())) {

                result.add(offer);
            }
        }

        // Every offer lasts the same time, so the latest expiry is the newest
        result.sort((first, second) ->
                second.getExpiresAt().compareTo(first.getExpiresAt()));

        return result;
    }

    // Retrieve an attendee's active offers
    public synchronized List<WaitingListOffer> getActiveOffers(
            String attendeeId) {

        List<WaitingListOffer> result = new ArrayList<>();

        for (WaitingListOffer offer : activeOffers) {

            if (attendeeId != null
                    && attendeeId.equals(offer.getAttendeeId())
                    && isActive(offer)
                    && !offer.isExpired()
                    && isEventOpen(offer.getTicketTypeId())) {

                result.add(offer);
            }
        }

        return result;
    }

    // Validate offer ownership and availability
    public synchronized boolean validateActiveOffer(
            String attendeeId, String offerId) {

        WaitingListOffer offer = findOffer(offerId);

        return offer != null
                && attendeeId != null
                && attendeeId.equals(offer.getAttendeeId())
                && isActive(offer)
                && !offer.isExpired()
                && isEventOpen(offer.getTicketTypeId());
    }

    // Accept an offer and create a pending booking
    public synchronized String acceptOffer(
            String attendeeId, String offerId) {
        try {

            if (!validateActiveOffer(attendeeId, offerId)) {
                return null;
            }

            WaitingListOffer offer = findOffer(offerId);

            // Return the existing booking on an identical retry
            if ("AWAITING_PAYMENT".equals(offer.getStatus())
                    && offer.getBookingId() != null) {

                Booking booking = bookingManager.getBookingDetails(
                        offer.getBookingId());

                if (booking != null
                        && ("PENDING".equals(booking.getStatus())
                        || "CONFIRMED".equals(booking.getStatus()))) {

                    return offer.getBookingId();
                }

                return null;
            }

            if (!offer.accept()) {
                return null;
            }

            String bookingId =
                    bookingManager.createPendingBookingFromOffer(
                            offer);

            if (bookingId == null) {

                if (offer.isExpired()) {
                    offer.expire();
                } else {
                    offer.decline();
                }

                ticketInventoryManager.releaseOfferHold(offerId);

                advanceQueue(offer.getTicketTypeId(), 1);

                return null;
            }

            return bookingId;
        } finally {
            persistChanges();
        }
    }

    // Decline an offer and release its inventory
    public synchronized boolean declineOffer(
            String attendeeId, String offerId) {
        try {

            if (!validateActiveOffer(attendeeId, offerId)) {
                return false;
            }

            WaitingListOffer offer = findOffer(offerId);

            if (!releaseAndTerminateOffer(offer, false)) {
                return false;
            }

            advanceQueue(offer.getTicketTypeId(), 1);

            return true;
        } finally {
            persistChanges();
        }
    }

    // Expire an offer and release its inventory
    public synchronized boolean expireOffer(
            String offerId) {
        try {

            WaitingListOffer offer = findOffer(offerId);

            if (offer == null || !offer.isExpired()
                    || !isActive(offer)) {

                return false;
            }

            if (!releaseAndTerminateOffer(offer, true)) {
                return false;
            }

            advanceQueue(offer.getTicketTypeId(), 1);

            return true;
        } finally {
            persistChanges();
        }
    }

    /**
     * Server timer (ApplicationServices, every 30 s): expires every offer whose
     * time ran out, so the ticket goes to the next person even when nobody has
     * the waiting-list screen open. Returns how many offers expired.
     */
    public synchronized int expireDueOffers() {
        int expired = 0;
        for (WaitingListOffer offer : new ArrayList<>(activeOffers)) {
            if (isActive(offer) && offer.isExpired() && expireOffer(offer.getOfferId())) {
                expired++;
            }
        }
        return expired;
    }

    // Confirm an offer after verified booking payment
    public synchronized boolean confirmOfferPurchase(
            String offerId, String bookingId) {
        try {

            WaitingListOffer offer = findOffer(offerId);

            if (offer == null || bookingId == null
                    || !bookingId.equals(offer.getBookingId())) {

                return false;
            }

            Booking booking =
                    bookingManager.getBookingDetails(bookingId);

            if (booking == null
                    || !"CONFIRMED".equals(booking.getStatus())) {

                return false;
            }

            if ("FULFILLED".equals(offer.getStatus())) {
                return true;
            }

            if (!"AWAITING_PAYMENT".equals(offer.getStatus())
                    || offer.isExpired()
                    || !isEventOpen(offer.getTicketTypeId())) {

                return false;
            }

            return offer.confirmPurchase();
        } finally {
            persistChanges();
        }
    }

    // Offer tickets to the next attendees in FIFO order
    public synchronized String advanceQueue(
            String ticketTypeId, int quantity) {
        try {

            if (quantity <= 0 || !isEventOpen(ticketTypeId)) {
                return null;
            }

            List<String> queue = findQueue(ticketTypeId);

            if (queue == null || queue.isEmpty()) {
                return null;
            }

            String firstOfferId = null;

            int offered = 0;

            while (offered < quantity && !queue.isEmpty()) {

                String attendeeId = queue.get(0);

                String offerId = UUID.randomUUID().toString();

                WaitingListOffer offer = new WaitingListOffer(
                        offerId,
                        attendeeId,
                        ticketTypeId,
                        LocalDateTime.now()
                                .plusMinutes(offerExpiryMinutes)
                );

                if (!ticketInventoryManager.holdInventoryForOffer(
                        offerId, ticketTypeId, 1)) {

                    break;
                }

                activeOffers.add(offer);

                queue.remove(0);

                notifyQuietly(n -> n.notifyWaitingListOffer(
                        offer.getAttendeeId(), offer.getOfferId(),
                        offer.getExpiresAt()));

                if (firstOfferId == null) {
                    firstOfferId = offerId;
                }

                offered++;
            }

            return firstOfferId;
        } finally {
            persistChanges();
        }
    }

    // Close all waiting lists for a specific event
    public synchronized int closeEventWaitingList(
            String eventId) {
        try {

            if (eventId == null || eventId.isBlank()) {
                return 0;
            }

            if (!closedEventIds.contains(eventId)) {
                closedEventIds.add(eventId);
            }

            int affected = 0;

            for (KeyValuePair<String, List<String>> entry
                    : waitingQueues) {

                TicketType type =
                        ticketInventoryManager.getTicketType(
                                entry.getKey());

                if (type != null
                        && eventId.equals(type.getEventId())) {

                    affected += entry.getValue().size();

                    entry.getValue().clear();
                }
            }

            for (WaitingListOffer offer : activeOffers) {

                TicketType type =
                        ticketInventoryManager.getTicketType(
                                offer.getTicketTypeId());

                if (type != null
                        && eventId.equals(type.getEventId())
                        && isActive(offer)) {

                    if (releaseAndTerminateOffer(
                            offer, offer.isExpired())) {

                        affected++;
                    }
                }
            }

            return affected;
        } finally {
            persistChanges();
        }
    }

    // Find a waiting queue
    private List<String> findQueue(String ticketTypeId) {

        for (KeyValuePair<String, List<String>> entry
                : waitingQueues) {

            if (entry.getKey().equals(ticketTypeId)) {
                return entry.getValue();
            }
        }

        return null;
    }

    // Find an offer by its ID
    private WaitingListOffer findOffer(String offerId) {

        for (WaitingListOffer offer : activeOffers) {

            if (offer.getOfferId().equals(offerId)) {
                return offer;
            }
        }

        return null;
    }

    // Check whether an offer is in an active state
    private boolean isActive(WaitingListOffer offer) {

        return "OFFERED".equals(offer.getStatus())
                || "AWAITING_PAYMENT".equals(
                        offer.getStatus());
    }

    // Check whether the ticket type's event is open
    private boolean isEventOpen(String ticketTypeId) {

        TicketType type =
                ticketInventoryManager.getTicketType(
                        ticketTypeId);

        // Also closed when Rawan's EventManager says the event is not
        // PUBLISHED (draft, cancelled, completed, archived)
        return type != null
                && !closedEventIds.contains(type.getEventId())
                && bookingManager.isEventBookable(type.getEventId());
    }

    // Terminate an offer and release associated resources
    private boolean releaseAndTerminateOffer(
            WaitingListOffer offer, boolean expired) {

        if (!isActive(offer)) {
            return false;
        }

        String bookingId = offer.getBookingId();

        // An accepted offer may already have a booking
        if (bookingId != null) {

            Booking booking =
                    bookingManager.getBookingDetails(bookingId);

            if (booking == null
                    || !"PENDING".equals(booking.getStatus())) {

                return false;
            }

            // BookingManager releases the transferred hold
            // and updates the associated offer state.
            return bookingManager.updateBookingStatus(
                    bookingId, "CANCEL");
        }

        // Offer has not yet been transferred to a booking
        boolean changed = expired
                ? offer.expire()
                : offer.decline();

        if (!changed) {
            return false;
        }

        ticketInventoryManager.releaseOfferHold(
                offer.getOfferId());

        return true;
    }
}

