package eventmangementsystem.event;

import eventmangementsystem.auth.AuthorizationService;
import com.mongodb.MongoException;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.model.Event;
import eventmangementsystem.util.KeyValuePair;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * EventManager  (UML package 2; Observer pattern: the concrete SUBJECT)
 *
 * Creates, changes, cancels and finds events. Every change is saved to
 * the MongoDB "events" collection FIRST; only after a successful save are
 * the observers (EventCatalog, NotificationService) told, as the UML note
 * says. Nothing is announced if nothing really changed (no duplicates).
 *
 * Error rules used in this class:
 *   - Boolean methods return false (event missing, rule broken, DB error).
 *   - Methods returning an object return null if the event is missing.
 *   - getEventCapacity / calculateEventDuration throw
 *     IllegalArgumentException for an unknown event (there is no sensible
 *     "empty" number to return).
 *   - Reads let a MongoException through so the screen can show the error
 *     instead of pretending there are no events.
 *
 * UML differences:
 *   - eventStore is a SyncedRepository<Event> (the MongoDB "events"
 *     collection) instead of an in-memory ArrayList<Event>.
 *   - ticketInventoryManager and cancellationManager are set with
 *     connectBookingServices(...) instead of the constructor, because
 *     Andro's managers need this EventManager too.
 *
 * Security (Nany): every change asks her AuthorizationService first
 * (see requirePermission at the bottom). Permission used: MANAGE_EVENTS.
 * Creating needs the permission; changing an existing event also needs
 * to be its organizer (or a SUPER_ADMIN). The organizer of a new event
 * is the signed-in user. Reading events stays open to everyone.
 */
public class EventManager implements EventSubject {

    // ----- Attributes from the UML -----
    private final SyncedRepository<Event> eventStore;
    private final String defaultTimezone;
    private final List<EventObserver> observers = new CopyOnWriteArrayList<>();
    private final EventResourceReleaser resourceAllocator;
    // Andro's booking side (connected with connectBookingServices;
    // null = not connected, e.g. in Rawan's stand-alone tests)
    private EventTicketInventory ticketInventoryManager;
    private EventBookingCanceller cancellationManager;

    /** Nany's permission name for creating and changing events. */
    public static final String MANAGE_EVENTS = "MANAGE_EVENTS";

    /** Keys allowed in createEvent / updateEvent details. */
    private static final List<String> DETAIL_KEYS =
            Arrays.asList("eventName", "startDate", "endDate", "location", "capacity", "category");

    /** Normal use: the team's "events" collection, Cairo time. */
    public EventManager(EventResourceReleaser resourceAllocator) {
        this(new SyncedRepository<>("events", Event.class, Event::getEventId),
                resourceAllocator, "Africa/Cairo");
    }

    public EventManager(SyncedRepository<Event> eventStore,
                        EventResourceReleaser resourceAllocator,
                        String defaultTimezone) {
        if (eventStore == null) {
            throw new IllegalArgumentException("eventStore is required.");
        }
        try {
            ZoneId.of(defaultTimezone);
        } catch (DateTimeException | NullPointerException e) {
            throw new IllegalArgumentException("Unknown timezone: " + defaultTimezone);
        }
        this.eventStore = eventStore;
        this.resourceAllocator = resourceAllocator;
        this.defaultTimezone = defaultTimezone;
    }

    /**
     * Connects Andro's booking side. Called once, after the booking
     * managers exist (they also need this EventManager, so it cannot be
     * a constructor parameter).
     */
    public void connectBookingServices(EventTicketInventory ticketInventoryManager,
                                       EventBookingCanceller cancellationManager) {
        this.ticketInventoryManager = ticketInventoryManager;
        this.cancellationManager = cancellationManager;
    }

    // ===================== Observer pattern =====================

    @Override
    public void attach(EventObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public void detach(EventObserver observer) {
        observers.remove(observer);
    }

    /** Tells every observer. One failing observer does not stop the others. */
    @Override
    public void notifyObservers(ArrayList<KeyValuePair<String, String>> eventData) {
        if (eventData == null) {
            return;
        }
        for (EventObserver observer : observers) {
            try {
                observer.update(new ArrayList<>(eventData));   // each gets its own copy
            } catch (RuntimeException e) {
                System.err.println("Observer " + observer.getClass().getSimpleName()
                        + " failed: " + e.getMessage());
            }
        }
    }

    // ===================== Create / change =====================

    /**
     * Creates a DRAFT event. details must contain eventName, startDate,
     * endDate, location, capacity, category. Returns the new eventId, or null.
     * Not announced: a draft is not visible to attendees yet.
     */
    public String createEvent(String organizerId, ArrayList<KeyValuePair<String, String>> details) {
        requirePermission(MANAGE_EVENTS, null);
        String user = signedInUser();
        if (user != null) {
            // The organizer is the signed-in user (empty = fill it in)
            if (isBlank(organizerId)) {
                organizerId = user;
            } else if (!organizerId.trim().equals(user)) {
                throw new SecurityException("Permission denied: you can only create events as yourself ("
                        + user + ").");
            }
        }
        if (isBlank(organizerId) || !validateEventDetails(details)) {
            return null;
        }
        try {
            Event event = new Event(newEventId(), organizerId.trim(),
                    get(details, "eventName"), get(details, "startDate"),
                    get(details, "endDate"), get(details, "location"),
                    Integer.parseInt(get(details, "capacity")), Event.DRAFT,
                    get(details, "category"));
            // WAITING FOR NANY: add the id to the organizer's managedEventIds
            // and save the organizer (users collection) once user saving works.
            return store(event) ? event.getEventId() : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Changes details (eventName, startDate, endDate, location, capacity, category).
     * Not allowed for CANCELLED, COMPLETED or ARCHIVED events.
     * Announces RESCHEDULED if a date changed, otherwise UPDATED.
     */
    public Boolean updateEvent(String eventId, ArrayList<KeyValuePair<String, String>> changes) {
        requirePermission(MANAGE_EVENTS, eventId);
        Event event = getEventDetails(eventId);
        if (event == null || !isEditable(event) || changes == null || changes.isEmpty()) {
            return false;
        }

        ArrayList<KeyValuePair<String, String>> before = snapshot(event);
        if (!event.updateDetails(changes)) {
            return false;
        }
        if (dateChanged(before, event)
                && !validateEventSchedule(event.getStartDateTime(), event.getEndDateTime())) {
            return false;                                  // moved into the past
        }
        // The ticket types already configured must still fit in the new
        // capacity (ticket capacities are never below tickets sold, so
        // existing bookings stay valid)
        if (ticketInventoryManager != null
                && !ticketInventoryManager.validateTotalCapacity(event.getEventId(), event.getCapacity())) {
            return false;
        }

        ArrayList<KeyValuePair<String, String>> after = snapshot(event);
        ArrayList<KeyValuePair<String, String>> data = changeData(event,
                dateChanged(before, event) ? CHANGE_RESCHEDULED : CHANGE_UPDATED, before, after);
        if (data.size() == 3) {
            return true;                                   // nothing really changed
        }
        if (!store(event)) {
            return false;
        }
        notifyObservers(data);
        return true;
    }

    /** DRAFT -> PUBLISHED, only for an event that has not started yet. */
    public Boolean publishEvent(String eventId) {
        requirePermission(MANAGE_EVENTS, eventId);
        Event event = getEventDetails(eventId);
        if (event == null || !Event.DRAFT.equals(event.getStatus())
                || !event.getStartDateTime().isAfter(now())) {
            return false;
        }
        // Attendees can only book after ticket types exist, and they must
        // fit in the event capacity
        if (ticketInventoryManager != null
                && (ticketInventoryManager.getTicketTypes(event.getEventId()).isEmpty()
                || !ticketInventoryManager.validateTotalCapacity(event.getEventId(), event.getCapacity()))) {
            return false;
        }
        return changeAndAnnounce(event, Event.PUBLISHED, CHANGE_PUBLISHED, null);
    }

    /**
     * Any allowed status change (rules are in Event.changeStatus).
     * CANCELLED is sent to cancelEvent(), because a cancellation must
     * also cancel bookings and free resources.
     */
    public Boolean changeEventStatus(String eventId, String newStatus) {
        requirePermission(MANAGE_EVENTS, eventId);
        if (Event.CANCELLED.equals(newStatus)) {
            return cancelEvent(eventId, "Cancelled by organizer");
        }
        Event event = getEventDetails(eventId);
        if (event == null || !Event.isValidStatus(newStatus)) {
            return false;
        }
        if (newStatus.equals(event.getStatus())) {
            return true;                                   // no change, no message
        }
        String type = Event.PUBLISHED.equals(newStatus) ? CHANGE_PUBLISHED : CHANGE_STATUS;
        return changeAndAnnounce(event, newStatus, type, null);
    }

    /**
     * Cancels an event. Order matters:
     *   1. save the CANCELLED status;
     *   2. cancel the bookings and refunds DIRECTLY (never through the
     *      best-effort observers - UML note);
     *   3. free venue / equipment;
     *   4. announce CANCELLED (with the reason) to the observers.
     */
    public Boolean cancelEvent(String eventId, String reason) {
        requirePermission(MANAGE_EVENTS, eventId);
        if (isBlank(reason)) {
            return false;
        }
        Event event = getEventDetails(eventId);
        if (event == null || event.isCancelled()) {
            return false;
        }

        // 1.
        String previous = event.getStatus();
        if (!event.changeStatus(Event.CANCELLED) || !store(event)) {
            return false;
        }

        // 2. Andro's CancellationManager closes the waiting lists, cancels
        //    every pending/confirmed booking, revokes tickets, releases
        //    inventory and seats, and records the refunds to request.
        if (cancellationManager != null) {
            int cancelled = cancellationManager.cancelEventBookings(event.getEventId(), reason.trim());
            System.out.println("Cancelled " + cancelled + " booking(s) of " + event.getEventId() + ".");
        } else {
            System.out.println("Booking side not connected: bookings of " + eventId
                    + " were not cancelled.");
        }

        // 3. (the event is already cancelled, so a refused release must
        //    not stop the announcement below)
        if (resourceAllocator != null) {
            try {
                resourceAllocator.releaseEventResources(eventId);
            } catch (SecurityException e) {
                System.err.println("Resources of " + eventId + " not released: " + e.getMessage());
            }
        }

        // 4.
        ArrayList<KeyValuePair<String, String>> data = baseData(event, CHANGE_CANCELLED);
        data.add(new KeyValuePair<>(PREFIX_PREVIOUS + "status", previous));
        data.add(new KeyValuePair<>(PREFIX_UPDATED + "status", Event.CANCELLED));
        data.add(new KeyValuePair<>(KEY_MESSAGE, reason.trim()));
        notifyObservers(data);
        return true;
    }

    /**
     * Copies an event to a new start date, keeping the same length.
     * The copy is a new DRAFT. Returns the new eventId, or null.
     */
    public String duplicateEvent(String eventId, LocalDateTime newDate) {
        requirePermission(MANAGE_EVENTS, eventId);
        Event original = getEventDetails(eventId);
        if (original == null || newDate == null) {
            return null;
        }
        LocalDateTime newEnd = newDate.plus(Duration.ofMillis(original.getDuration()));
        if (!validateEventSchedule(newDate, newEnd)) {
            return null;
        }
        Event copy = new Event(newEventId(), original.getOrganizerId(),
                original.getEventName(), newDate.toString(), newEnd.toString(),
                original.getLocation(), original.getCapacity(), Event.DRAFT,
                original.getCategory());
        return store(copy) ? copy.getEventId() : null;
    }

    // ===================== Read =====================

    /** The event, or null if the id is empty or unknown. */
    public Event getEventDetails(String eventId) {
        if (isBlank(eventId)) {
            return null;
        }
        return eventStore.findById(eventId.trim());
    }

    /** The event as key/value pairs (for screens and the catalog), or null. */
    public ArrayList<KeyValuePair<String, String>> getEventSummary(String eventId) {
        Event e = getEventDetails(eventId);
        if (e == null) {
            return null;
        }
        ArrayList<KeyValuePair<String, String>> s = snapshot(e);
        s.add(0, new KeyValuePair<>("eventId", e.getEventId()));
        s.add(1, new KeyValuePair<>("organizerId", e.getOrganizerId()));
        s.add(new KeyValuePair<>("status", e.getStatus()));
        s.add(new KeyValuePair<>("durationMinutes",
                String.valueOf(Duration.ofMillis(e.getDuration()).toMinutes())));
        return s;
    }

    /** All events of one organizer (any status), earliest first. */
    public List<Event> listOrganizerEvents(String organizerId) {
        List<Event> result = new ArrayList<>();
        if (isBlank(organizerId)) {
            return result;
        }
        for (Event e : eventStore.findAll()) {
            if (organizerId.trim().equals(e.getOrganizerId())) {
                result.add(e);
            }
        }
        result.sort(Comparator.comparing(Event::getStartDate));
        return result;
    }

    /**
     * Events that have not started yet and are DRAFT or PUBLISHED,
     * earliest first. organizerId null = every organizer.
     */
    public List<Event> getUpcomingEvents(String organizerId) {
        List<Event> result = new ArrayList<>();
        LocalDateTime now = now();
        for (Event e : eventStore.findAll()) {
            boolean organizerOk = organizerId == null || organizerId.trim().equals(e.getOrganizerId());
            boolean statusOk = Event.DRAFT.equals(e.getStatus()) || Event.PUBLISHED.equals(e.getStatus());
            if (organizerOk && statusOk && startsAfter(e, now)) {
                result.add(e);
            }
        }
        result.sort(Comparator.comparing(Event::getStartDate));
        return result;
    }

    /** Used by AuthorizationService (Nany) to check event ownership. Null if unknown. */
    public String getEventOrganizerId(String eventId) {
        Event e = getEventDetails(eventId);
        return e == null ? null : e.getOrganizerId();
    }

    public int getEventCapacity(String eventId) {
        return require(eventId).getCapacity();
    }

    /** Length in milliseconds. */
    public Long calculateEventDuration(String eventId) {
        return require(eventId).getDuration();
    }

    // ===================== Validation =====================

    /** Start and end given, end after start, start not in the past. */
    public Boolean validateEventSchedule(LocalDateTime start, LocalDateTime end) {
        return start != null && end != null && end.isAfter(start) && !start.isBefore(now());
    }

    /**
     * Checks a full set of details for createEvent: all 5 keys present,
     * no unknown keys, capacity a positive number, valid future schedule.
     */
    public Boolean validateEventDetails(ArrayList<KeyValuePair<String, String>> details) {
        if (details == null) {
            return false;
        }
        for (KeyValuePair<String, String> kv : details) {
            if (kv == null || !DETAIL_KEYS.contains(kv.getKey()) || isBlank(kv.getValue())) {
                return false;
            }
        }
        for (String key : DETAIL_KEYS) {
            if (get(details, key) == null) {
                return false;
            }
        }
        try {
            if (Integer.parseInt(get(details, "capacity")) <= 0) {
                return false;
            }
            return validateEventSchedule(LocalDateTime.parse(get(details, "startDate")),
                    LocalDateTime.parse(get(details, "endDate")));
        } catch (NumberFormatException | DateTimeParseException e) {
            return false;
        }
    }

    // ===================== Housekeeping =====================

    /**
     * Archives events that are over:
     *   PUBLISHED and ended -> COMPLETED -> ARCHIVED
     *   COMPLETED           -> ARCHIVED
     *   CANCELLED and ended -> ARCHIVED
     * DRAFT events are left alone. Returns how many were archived.
     * Each one is announced as STATUS_CHANGED (the catalog removes it;
     * NotificationService does not message attendees about archiving).
     */
    public int archiveCompletedEvents() {
        requirePermission(MANAGE_EVENTS, null);
        int count = 0;
        LocalDateTime now = now();
        for (Event e : eventStore.findAll()) {
            String status = e.getStatus();
            boolean ended = endsBefore(e, now);
            boolean archive = Event.COMPLETED.equals(status)
                    || (ended && (Event.PUBLISHED.equals(status) || Event.CANCELLED.equals(status)));
            if (!archive) {
                continue;
            }
            if (Event.PUBLISHED.equals(status)) {
                e.changeStatus(Event.COMPLETED);
            }
            if (e.changeStatus(Event.ARCHIVED) && store(e)) {
                ArrayList<KeyValuePair<String, String>> data = baseData(e, CHANGE_STATUS);
                data.add(new KeyValuePair<>(PREFIX_PREVIOUS + "status", status));
                data.add(new KeyValuePair<>(PREFIX_UPDATED + "status", Event.ARCHIVED));
                notifyObservers(data);
                count++;
            }
        }
        return count;
    }

    // ===================== Private helpers =====================

    private Boolean changeAndAnnounce(Event event, String newStatus, String changeType, String message) {
        String previous = event.getStatus();
        if (!event.changeStatus(newStatus) || !store(event)) {
            return false;
        }
        ArrayList<KeyValuePair<String, String>> data = baseData(event, changeType);
        data.add(new KeyValuePair<>(PREFIX_PREVIOUS + "status", previous));
        data.add(new KeyValuePair<>(PREFIX_UPDATED + "status", newStatus));
        if (message != null) {
            data.add(new KeyValuePair<>(KEY_MESSAGE, message));
        }
        notifyObservers(data);
        return true;
    }

    /** Saves to MongoDB. False (with a message) instead of crashing. */
    private boolean store(Event event) {
        try {
            eventStore.save(event);
            return true;
        } catch (MongoException e) {
            System.err.println("Could not save event " + event.getEventId() + ": " + e.getMessage());
            return false;
        }
    }

    private Event require(String eventId) {
        Event e = getEventDetails(eventId);
        if (e == null) {
            throw new IllegalArgumentException("Event not found: " + eventId);
        }
        return e;
    }

    private static boolean isEditable(Event e) {
        return Event.DRAFT.equals(e.getStatus()) || Event.PUBLISHED.equals(e.getStatus());
    }

    private ArrayList<KeyValuePair<String, String>> baseData(Event e, String changeType) {
        ArrayList<KeyValuePair<String, String>> data = new ArrayList<>();
        data.add(new KeyValuePair<>(KEY_EVENT_ID, e.getEventId()));
        data.add(new KeyValuePair<>(KEY_CHANGE_TYPE, changeType));
        data.add(new KeyValuePair<>(KEY_STATUS, e.getStatus()));
        return data;
    }

    /** eventId/changeType/status + previous.X/updated.X for each changed field. */
    private ArrayList<KeyValuePair<String, String>> changeData(Event e, String changeType,
            ArrayList<KeyValuePair<String, String>> before, ArrayList<KeyValuePair<String, String>> after) {
        ArrayList<KeyValuePair<String, String>> data = baseData(e, changeType);
        for (int i = 0; i < before.size(); i++) {
            String oldValue = before.get(i).getValue();
            String newValue = after.get(i).getValue();
            if (!oldValue.equals(newValue)) {
                data.add(new KeyValuePair<>(PREFIX_PREVIOUS + before.get(i).getKey(), oldValue));
                data.add(new KeyValuePair<>(PREFIX_UPDATED + after.get(i).getKey(), newValue));
            }
        }
        return data;
    }

    /** The 6 editable fields, always in the same order (dates at 1 and 2). */
    private static ArrayList<KeyValuePair<String, String>> snapshot(Event e) {
        ArrayList<KeyValuePair<String, String>> s = new ArrayList<>();
        s.add(new KeyValuePair<>("eventName", e.getEventName()));
        s.add(new KeyValuePair<>("startDate", e.getStartDate()));
        s.add(new KeyValuePair<>("endDate", e.getEndDate()));
        s.add(new KeyValuePair<>("location", e.getLocation()));
        s.add(new KeyValuePair<>("capacity", String.valueOf(e.getCapacity())));
        s.add(new KeyValuePair<>("category", e.getCategory()));
        return s;
    }

    private static boolean dateChanged(ArrayList<KeyValuePair<String, String>> before, Event e) {
        return !before.get(1).getValue().equals(e.getStartDate())
                || !before.get(2).getValue().equals(e.getEndDate());
    }

    private static boolean startsAfter(Event e, LocalDateTime time) {
        try {
            return e.getStartDateTime().isAfter(time);
        } catch (RuntimeException ex) {
            return false;                       // broken date in an old document
        }
    }

    private static boolean endsBefore(Event e, LocalDateTime time) {
        try {
            return e.getEndDateTime().isBefore(time);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of(defaultTimezone));
    }

    private static String newEventId() {
        return "EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private static String get(ArrayList<KeyValuePair<String, String>> list, String key) {
        String v = EventObserver.valueOf(list, key);
        return v == null ? null : v.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public String getDefaultTimezone() {
        return defaultTimezone;
    }

    // ===================== Security (Nany's AuthorizationService) =====================

    /** Nany's AuthorizationService. null = not connected (stand-alone tests): no checks. */
    private AuthorizationService authorizationService;
    /** Gives the signed-in session ID (null = nobody signed in). */
    private Supplier<String> currentSession = () -> null;

    /** Connects Nany's AuthorizationService and the signed-in session (done once by the app). */
    public void connectSecurity(AuthorizationService authorizationService, Supplier<String> currentSession) {
        this.authorizationService = authorizationService;
        this.currentSession = currentSession == null ? () -> null : currentSession;
    }

    /** The signed-in user's ID, or null. */
    private String signedInUser() {
        return authorizationService == null ? null
                : authorizationService.getSessionUser(currentSession.get());
    }

    /**
     * Stops the operation (SecurityException) unless the signed-in user has
     * the permission - and, when eventId is given, may work on that event
     * (Nany's authorizeEventAccess: its organizer or a SUPER_ADMIN).
     * Does nothing while security is not connected.
     */
    private void requirePermission(String permission, String eventId) {
        if (authorizationService == null) {
            return;
        }
        String userId = signedInUser();
        if (userId == null) {
            throw new SecurityException("Please sign in first.");
        }
        boolean forEvent = eventId != null && !eventId.isBlank();
        boolean allowed = forEvent
                ? authorizationService.authorizeEventAccess(userId, eventId.trim(), permission)
                : authorizationService.authorize(userId, permission);
        if (!allowed) {
            throw new SecurityException("Permission denied: this needs " + permission
                    + (forEvent ? " for event " + eventId.trim() + " (only its organizer or a super admin)" : "")
                    + ".");
        }
    }
}
