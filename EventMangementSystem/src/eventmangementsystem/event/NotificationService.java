package eventmangementsystem.event;

import com.mongodb.MongoException;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.util.KeyValuePair;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * NotificationService  (UML package 2; Observer pattern: a concrete OBSERVER)
 *
 * Sends notifications and keeps their history.
 *
 * "Sending" = saving the notification in the recipient's inbox, the MongoDB
 * "notifications" collection (deliveryChannel "IN_APP"). The project has
 * no e-mail/SMS gateway; a real one can be added later in deliver().
 *
 * Every notification gets an id made from (type, reference, recipient,
 * message). Sending the same notification twice therefore gives the
 * same id, and the second send is skipped: no duplicates.
 *
 * If saving fails, the notification goes into failedNotifications (in
 * memory, because the database was not reachable) and can be retried up
 * to retryLimit times with retryFailedNotification().
 *
 * BookingHistoryService (Andro, UML attribute) is connected with
 * connectBookingHistory(...). It answers:
 *   - who booked an event       -> sendEventUpdate / update()
 *   - who was affected by an event cancellation -> update() for CANCELLED
 *     (bookings are already cancelled when the observers are told)
 *   - who owns a booking        -> sendBookingConfirmation, sendCancellationConfirmation
 *   - who an invitation is for  -> sendGroupInvitation (the invitee's e-mail)
 * Not connected (stand-alone tests): those methods return false.
 * sendQRTicket, notifyWaitingListOffer and sendPasswordResetLink always
 * work because the recipient is given as a parameter.
 *
 * Extra methods (not in the UML, needed for "retrieve notifications /
 * update read status / keep history"): getNotificationsForRecipient,
 * markAsRead, getUnreadCount, describeChange.
 */
public class NotificationService implements EventObserver {

    // ----- Notification types -----
    public static final String TYPE_EVENT_UPDATE = "EVENT_UPDATE";
    public static final String TYPE_EVENT_CANCELLED = "EVENT_CANCELLED";
    public static final String TYPE_BOOKING_CONFIRMATION = "BOOKING_CONFIRMATION";
    public static final String TYPE_CANCELLATION_CONFIRMATION = "CANCELLATION_CONFIRMATION";
    public static final String TYPE_QR_TICKET = "QR_TICKET";
    public static final String TYPE_WAITING_LIST_OFFER = "WAITING_LIST_OFFER";
    public static final String TYPE_GROUP_INVITATION = "GROUP_INVITATION";
    public static final String TYPE_PASSWORD_RESET = "PASSWORD_RESET";

    public static final String STATUS_SENT = "SENT";
    public static final String STATUS_FAILED = "FAILED";

    // ----- Attributes from the UML -----
    private final String deliveryChannel;
    private final int retryLimit;
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> failedNotifications =
            new ArrayList<>();
    private volatile EventAttendeeDirectory bookingHistoryService;   // null = not connected

    private final SyncedRepository<NotificationRecord> notifications;
    private final ZoneId zone = ZoneId.of("Africa/Cairo");

    /**
     * How one notification is stored in MongoDB. A private storage format
     * of this class only (not a new domain class): other classes see
     * notifications as key/value lists.
     */
    private static class NotificationRecord {
        String notificationId;
        String recipientId;
        String type;
        String referenceId;
        String message;
        String channel;
        String status;
        boolean read;
        int attempts;
        String createdAt;
    }

    /** Normal use: the "notifications" collection, in-app, 3 retries. */
    public NotificationService() {
        this(new SyncedRepository<>("notifications", NotificationRecord.class, r -> r.notificationId),
                "IN_APP", 3);
    }

    /** Lets tests and the server choose the channel name and retry limit. */
    public NotificationService(String deliveryChannel, int retryLimit) {
        this(new SyncedRepository<>("notifications", NotificationRecord.class, r -> r.notificationId),
                deliveryChannel, retryLimit);
    }

    private NotificationService(SyncedRepository<NotificationRecord> repo, String channel, int retryLimit) {
        if (channel == null || channel.isBlank()) {
            throw new IllegalArgumentException("deliveryChannel is required.");
        }
        if (retryLimit < 0) {
            throw new IllegalArgumentException("retryLimit cannot be negative.");
        }
        this.notifications = repo;
        this.deliveryChannel = channel.trim();
        this.retryLimit = retryLimit;
    }

    /** Connects Andro's booking history, so recipients can be found. */
    public void connectBookingHistory(EventAttendeeDirectory bookingHistoryService) {
        this.bookingHistoryService = bookingHistoryService;
    }

    // ===================== Observer =====================

    /**
     * Called by EventManager after a saved change. Only changes attendees
     * care about are sent (see describeChange). Never throws.
     */
    @Override
    public void update(ArrayList<KeyValuePair<String, String>> eventData) {
        try {
            String message = describeChange(eventData);
            if (message != null) {
                String type = EventSubject.CHANGE_CANCELLED.equals(
                        EventObserver.valueOf(eventData, EventSubject.KEY_CHANGE_TYPE))
                        ? TYPE_EVENT_CANCELLED : TYPE_EVENT_UPDATE;
                sendToEventAttendees(EventObserver.valueOf(eventData, EventSubject.KEY_EVENT_ID),
                        type, message);
            }
        } catch (RuntimeException e) {
            System.err.println("NotificationService could not handle a change: " + e.getMessage());
        }
    }

    /**
     * The text attendees should get for a change, or null if the change
     * does not concern them:
     *   CANCELLED   -> yes (with the reason)
     *   RESCHEDULED -> yes (new start/end)
     *   UPDATED     -> only if the location or name changed
     *   PUBLISHED, STATUS_CHANGED (e.g. archived), capacity-only -> no
     */
    public String describeChange(ArrayList<KeyValuePair<String, String>> eventData) {
        String eventId = EventObserver.valueOf(eventData, EventSubject.KEY_EVENT_ID);
        String type = EventObserver.valueOf(eventData, EventSubject.KEY_CHANGE_TYPE);
        if (eventId == null || type == null) {
            return null;
        }
        String up = EventSubject.PREFIX_UPDATED;
        switch (type) {
            case EventSubject.CHANGE_CANCELLED: {
                String reason = EventObserver.valueOf(eventData, EventSubject.KEY_MESSAGE);
                return "Event " + eventId + " has been cancelled."
                        + (reason == null ? "" : " Reason: " + reason);
            }
            case EventSubject.CHANGE_RESCHEDULED: {
                String start = EventObserver.valueOf(eventData, up + "startDate");
                String end = EventObserver.valueOf(eventData, up + "endDate");
                return "Event " + eventId + " has been rescheduled."
                        + (start == null ? "" : " New start: " + start + ".")
                        + (end == null ? "" : " New end: " + end + ".");
            }
            case EventSubject.CHANGE_UPDATED: {
                String location = EventObserver.valueOf(eventData, up + "location");
                String name = EventObserver.valueOf(eventData, up + "eventName");
                if (location == null && name == null) {
                    return null;
                }
                return "Event " + eventId + " has been updated."
                        + (name == null ? "" : " New name: " + name + ".")
                        + (location == null ? "" : " New location: " + location + ".");
            }
            default:
                return null;
        }
    }

    // ===================== UML methods =====================

    /** Sends a message to everyone who booked the event. */
    public Boolean sendEventUpdate(String eventId, String message) {
        return sendToEventAttendees(eventId, TYPE_EVENT_UPDATE, message);
    }

    private boolean sendToEventAttendees(String eventId, String type, String message) {
        if (isBlank(eventId) || isBlank(message)) {
            return false;
        }
        List<String> attendees = TYPE_EVENT_CANCELLED.equals(type)
                ? getAffectedAttendeeIds(eventId) : getEventAttendeeIds(eventId);
        if (attendees.isEmpty()) {
            return false;
        }
        boolean all = true;
        for (String attendeeId : attendees) {
            all &= send(attendeeId, type, eventId, message);
        }
        return all;
    }

    public Boolean sendBookingConfirmation(String bookingId) {
        String attendeeId = getBookingAttendeeId(bookingId);
        return attendeeId != null && send(attendeeId, TYPE_BOOKING_CONFIRMATION, bookingId,
                "Your booking " + bookingId + " is confirmed.");
    }

    public Boolean sendCancellationConfirmation(String bookingId) {
        String attendeeId = getBookingAttendeeId(bookingId);
        return attendeeId != null && send(attendeeId, TYPE_CANCELLATION_CONFIRMATION, bookingId,
                "Your booking " + bookingId + " has been cancelled.");
    }

    /** Tells the attendee their ticket (with its QR code) is ready. */
    public Boolean sendQRTicket(String ticketId, String attendeeId) {
        if (isBlank(ticketId)) {
            return false;
        }
        return send(attendeeId, TYPE_QR_TICKET, ticketId,
                "Your ticket " + ticketId.trim() + " is ready. Show its QR code at the entrance.");
    }

    /** Tells a waiting-list attendee that a place is offered until expiresAt. */
    public Boolean notifyWaitingListOffer(String attendeeId, String offerId, LocalDateTime expiresAt) {
        if (isBlank(offerId) || expiresAt == null || !expiresAt.isAfter(now())) {
            return false;
        }
        return send(attendeeId, TYPE_WAITING_LIST_OFFER, offerId,
                "A place is available for you (offer " + offerId.trim() + "). Accept it before "
                        + expiresAt.truncatedTo(ChronoUnit.MINUTES) + ".");
    }

    public Boolean sendGroupInvitation(String invitationId) {
        String inviteeId = getInvitationRecipientId(invitationId);
        return inviteeId != null && send(inviteeId, TYPE_GROUP_INVITATION, invitationId,
                "You have been invited to join a group booking (invitation " + invitationId + ").");
    }

    /**
     * Sends a password-reset link to an e-mail address. The token is created
     * and checked by Nany's UserAccountManager; this class only delivers it.
     * SECURITY NOTE: with the IN_APP channel the link is stored in MongoDB,
     * so anyone with database access could read it until it expires. A real
     * e-mail channel should replace this before the system is used for real.
     */
    public Boolean sendPasswordResetLink(String email, String resetToken) {
        if (isBlank(email) || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || isBlank(resetToken)) {
            return false;
        }
        return send(email.trim().toLowerCase(), TYPE_PASSWORD_RESET, "password-reset",
                "Use this code to reset your password: " + resetToken.trim());
    }

    /**
     * Tries a failed notification again. False if it is unknown, not
     * failed, or already tried retryLimit times.
     */
    public Boolean retryFailedNotification(String notificationId) {
        NotificationRecord r = findFailed(notificationId);
        if (r == null || r.attempts >= retryLimit + 1) {   // first try + retryLimit retries
            return false;
        }
        r.attempts++;
        r.status = STATUS_SENT;
        if (deliver(r)) {
            removeFailed(r.notificationId);
            return true;
        }
        r.status = STATUS_FAILED;
        rememberFailed(r);
        return false;
    }

    /**
     * Records that a notification could not be delivered: status FAILED,
     * kept in failedNotifications, and saved if the database is reachable.
     */
    public Boolean logDeliveryFailure(String notificationId) {
        if (isBlank(notificationId)) {
            return false;
        }
        NotificationRecord r = findFailed(notificationId);
        if (r == null) {
            r = load(notificationId);
        }
        if (r == null) {
            return false;
        }
        r.status = STATUS_FAILED;
        rememberFailed(r);
        save(r);                                   // best effort: may fail again
        return true;
    }

    // ===================== Extra: inbox =====================

    /** All notifications of one recipient, newest first (full history). */
    public List<ArrayList<KeyValuePair<String, String>>> getNotificationsForRecipient(String recipientId) {
        List<NotificationRecord> mine = new ArrayList<>();
        if (isBlank(recipientId)) {
            return new ArrayList<>();
        }
        for (NotificationRecord r : notifications.findAll()) {
            if (recipientId.trim().equals(r.recipientId)) {
                mine.add(r);
            }
        }
        mine.sort(Comparator.comparing((NotificationRecord r) -> r.createdAt,
                Comparator.nullsFirst(Comparator.naturalOrder())).reversed());
        List<ArrayList<KeyValuePair<String, String>>> result = new ArrayList<>();
        for (NotificationRecord r : mine) {
            result.add(toPairs(r));
        }
        return result;
    }

    public Boolean markAsRead(String notificationId) {
        NotificationRecord r = load(notificationId);
        if (r == null) {
            return false;
        }
        if (r.read) {
            return true;
        }
        r.read = true;
        return save(r);
    }

    public int getUnreadCount(String recipientId) {
        int count = 0;
        for (ArrayList<KeyValuePair<String, String>> n : getNotificationsForRecipient(recipientId)) {
            if ("false".equals(EventObserver.valueOf(n, "read"))) count++;
        }
        return count;
    }

    // ===================== Getters =====================

    public String getDeliveryChannel() { return deliveryChannel; }
    public int getRetryLimit() { return retryLimit; }

    /** A copy of the failed list: notificationId -> its details. */
    public ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> getFailedNotifications() {
        return new ArrayList<>(failedNotifications);
    }

    // ===================== Teammate integration points =====================

    private List<String> getEventAttendeeIds(String eventId) {
        EventAttendeeDirectory history = bookingHistoryService;
        if (history == null) {
            System.out.println("Booking history not connected: cannot find attendees of "
                    + eventId + ". Nothing sent.");
            return new ArrayList<>();
        }
        return history.getEventAttendeeIds(eventId.trim());
    }

    private List<String> getAffectedAttendeeIds(String eventId) {
        EventAttendeeDirectory history = bookingHistoryService;
        if (history == null) {
            return getEventAttendeeIds(eventId);       // prints the message
        }
        return history.getAffectedAttendeeIds(eventId.trim());
    }

    private String getBookingAttendeeId(String bookingId) {
        EventAttendeeDirectory history = bookingHistoryService;
        return history == null || isBlank(bookingId) ? null : history.getBookingAttendeeId(bookingId.trim());
    }

    /** The invitee's e-mail (lower case), used as the inbox id - like password reset. */
    private String getInvitationRecipientId(String invitationId) {
        EventAttendeeDirectory history = bookingHistoryService;
        String email = history == null || isBlank(invitationId)
                ? null : history.getInvitationRecipient(invitationId.trim());
        return email == null ? null : email.trim().toLowerCase();
    }

    // ===================== Private helpers =====================

    /** Creates and delivers one notification. Skips exact duplicates. */
    private boolean send(String recipientId, String type, String referenceId, String message) {
        if (isBlank(recipientId)) {
            return false;
        }
        String id = makeId(type, referenceId, recipientId.trim(), message);
        try {
            if (notifications.findById(id) != null) {
                return true;                            // already sent: no duplicate
            }
        } catch (MongoException e) {
            // cannot check; deliver() below will record the failure
        }
        NotificationRecord r = new NotificationRecord();
        r.notificationId = id;
        r.recipientId = recipientId.trim();
        r.type = type;
        r.referenceId = referenceId == null ? null : referenceId.trim();
        r.message = message;
        r.channel = deliveryChannel;
        r.status = STATUS_SENT;
        r.read = false;
        r.attempts = 1;
        r.createdAt = now().toString();
        if (deliver(r)) {
            return true;
        }
        r.status = STATUS_FAILED;
        rememberFailed(r);
        return false;
    }

    /** IN_APP delivery = saving in the recipient's inbox. */
    private boolean deliver(NotificationRecord r) {
        return save(r);
    }

    private boolean save(NotificationRecord r) {
        try {
            notifications.save(r);
            return true;
        } catch (MongoException e) {
            System.err.println("Could not save notification " + r.notificationId + ": " + e.getMessage());
            return false;
        }
    }

    private NotificationRecord load(String notificationId) {
        if (isBlank(notificationId)) {
            return null;
        }
        try {
            return notifications.findById(notificationId.trim());
        } catch (MongoException e) {
            return null;
        }
    }

    private NotificationRecord findFailed(String notificationId) {
        if (isBlank(notificationId)) {
            return null;
        }
        for (KeyValuePair<String, ArrayList<KeyValuePair<String, String>>> f : failedNotifications) {
            if (f.getKey().equals(notificationId.trim())) {
                return fromPairs(f.getValue());
            }
        }
        NotificationRecord stored = load(notificationId);
        return stored != null && STATUS_FAILED.equals(stored.status) ? stored : null;
    }

    private void rememberFailed(NotificationRecord r) {
        removeFailed(r.notificationId);
        failedNotifications.add(new KeyValuePair<>(r.notificationId, toPairs(r)));
    }

    private void removeFailed(String notificationId) {
        failedNotifications.removeIf(f -> f.getKey().equals(notificationId));
    }

    private static ArrayList<KeyValuePair<String, String>> toPairs(NotificationRecord r) {
        ArrayList<KeyValuePair<String, String>> p = new ArrayList<>();
        p.add(new KeyValuePair<>("notificationId", r.notificationId));
        p.add(new KeyValuePair<>("recipientId", r.recipientId));
        p.add(new KeyValuePair<>("type", r.type));
        p.add(new KeyValuePair<>("referenceId", r.referenceId));
        p.add(new KeyValuePair<>("message", r.message));
        p.add(new KeyValuePair<>("channel", r.channel));
        p.add(new KeyValuePair<>("status", r.status));
        p.add(new KeyValuePair<>("read", String.valueOf(r.read)));
        p.add(new KeyValuePair<>("attempts", String.valueOf(r.attempts)));
        p.add(new KeyValuePair<>("createdAt", r.createdAt));
        return p;
    }

    private static NotificationRecord fromPairs(ArrayList<KeyValuePair<String, String>> p) {
        NotificationRecord r = new NotificationRecord();
        r.notificationId = EventObserver.valueOf(p, "notificationId");
        r.recipientId = EventObserver.valueOf(p, "recipientId");
        r.type = EventObserver.valueOf(p, "type");
        r.referenceId = EventObserver.valueOf(p, "referenceId");
        r.message = EventObserver.valueOf(p, "message");
        r.channel = EventObserver.valueOf(p, "channel");
        r.status = EventObserver.valueOf(p, "status");
        r.read = Boolean.parseBoolean(EventObserver.valueOf(p, "read"));
        r.attempts = Integer.parseInt(EventObserver.valueOf(p, "attempts"));
        r.createdAt = EventObserver.valueOf(p, "createdAt");
        return r;
    }

    /** Same inputs -> same id, so a repeated send cannot create a duplicate. */
    private static String makeId(String type, String referenceId, String recipientId, String message) {
        String key = type + "|" + referenceId + "|" + recipientId + "|" + message;
        return "NTF-" + UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(zone);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
