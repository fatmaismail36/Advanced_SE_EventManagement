package eventmangementsystem.event;

import eventmangementsystem.model.Event;
import eventmangementsystem.model.TicketType;
import eventmangementsystem.util.KeyValuePair;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * EventCatalog  (UML package 2; Observer pattern: a concrete OBSERVER)
 *
 * The list of events attendees can browse and search. It shows only
 * PUBLISHED events that have not started yet.
 *
 * eventIndex is a fast in-memory copy built FROM the MongoDB "events"
 * collection (through EventManager). It is not stored in a collection of
 * its own, because that would duplicate the events data. It is rebuilt
 * with rebuildIndex() at start-up and kept fresh by update(): when
 * EventManager announces a change, the catalog reloads (or removes) only
 * that one event.
 *
 * Wiring (done by whoever starts the application):
 *     EventCatalog catalog = new EventCatalog(eventManager);
 *     eventManager.attach(catalog);
 *
 * Each index entry is: key = eventId, value = the event's details as
 * key/value pairs (eventId, organizerId, eventName, startDate, endDate,
 * location, capacity, category, status, durationMinutes).
 *
 * ticketInventoryManager (UML attribute, Andro) is connected with
 * connectTicketInventory(...). Every entry then also has
 * "availableTickets" (all ticket types together) and "lowestPrice".
 * They are worked out when the entry is READ, because they change with
 * every booking, not only when the event changes.
 */
public class EventCatalog implements EventObserver {

    // ----- Attributes from the UML -----
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>> eventIndex =
            new ArrayList<>();
    private final EventManager eventManager;
    private EventTicketInventory ticketInventoryManager;   // null = not connected

    /** Filter keys accepted by browseEvents. */
    public static final List<String> FILTER_KEYS =
            List.of("query", "location", "organizerId", "category", "fromDate", "toDate");   // immutable

    public EventCatalog(EventManager eventManager) {
        if (eventManager == null) {
            throw new IllegalArgumentException("eventManager is required.");
        }
        this.eventManager = eventManager;
        rebuildIndex();
    }

    /** Connects Andro's inventory, so entries show live availability. */
    public synchronized void connectTicketInventory(EventTicketInventory ticketInventoryManager) {
        this.ticketInventoryManager = ticketInventoryManager;
    }

    // ===================== Observer =====================

    /**
     * Called by EventManager after a saved change. Cancelled, archived or
     * otherwise non-published events leave the catalog; others are
     * reloaded from the database. Never throws (observer rule).
     */
    @Override
    public synchronized void update(ArrayList<KeyValuePair<String, String>> eventData) {
        String eventId = EventObserver.valueOf(eventData, EventSubject.KEY_EVENT_ID);
        if (eventId == null) {
            return;
        }
        try {
            if (EventSubject.CHANGE_CANCELLED.equals(
                    EventObserver.valueOf(eventData, EventSubject.KEY_CHANGE_TYPE))) {
                removeEventFromIndex(eventId);
            } else {
                refreshEventIndex(eventId);     // reload, or remove if no longer visible
            }
        } catch (RuntimeException e) {
            System.err.println("EventCatalog could not refresh " + eventId + ": " + e.getMessage());
        }
    }

    // ===================== UML methods =====================

    /**
     * Events matching ALL given filters, earliest first.
     *   query       : text in the name or location
     *   location    : text in the location
     *   organizerId : exact organizer
     *   category    : exact category (see filterEventsByCategory)
     *   fromDate / toDate : start date range, e.g. 2026-12-01T00:00
     * No filters = everything. An unknown key or a bad date = empty list.
     */
    public synchronized List<ArrayList<KeyValuePair<String, String>>> browseEvents(
            ArrayList<KeyValuePair<String, String>> filters) {

        List<ArrayList<KeyValuePair<String, String>>> result = new ArrayList<>();
        if (filters != null) {
            for (KeyValuePair<String, String> f : filters) {
                if (f == null || !FILTER_KEYS.contains(f.getKey()) || f.getValue() == null) {
                    return result;
                }
            }
        }
        try {
            for (KeyValuePair<String, ArrayList<KeyValuePair<String, String>>> entry : eventIndex) {
                if (matches(entry.getValue(), filters)) {
                    result.add(withAvailability(copy(entry.getValue())));
                }
            }
        } catch (DateTimeParseException e) {
            return new ArrayList<>();
        }
        return sortEventsByDate(result);
    }

    /** Events whose name or location contains the text (any case). Blank = all. */
    public List<ArrayList<KeyValuePair<String, String>>> searchEvents(String query) {
        ArrayList<KeyValuePair<String, String>> filters = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            filters.add(new KeyValuePair<>("query", query));
        }
        return browseEvents(filters);
    }

    /** Details of one visible event, or null if it is not in the catalog. */
    public synchronized ArrayList<KeyValuePair<String, String>> viewEventDetails(String eventId) {
        int i = indexOf(eventId);
        return i < 0 ? null : withAvailability(copy(eventIndex.get(i).getValue()));
    }

    /**
     * Events of one category (any case), earliest first. Old events saved
     * before "category" existed are listed under "UNCATEGORIZED".
     */
    public List<ArrayList<KeyValuePair<String, String>>> filterEventsByCategory(String category) {
        if (category == null || category.isBlank()) {
            return new ArrayList<>();
        }
        ArrayList<KeyValuePair<String, String>> filters = new ArrayList<>();
        filters.add(new KeyValuePair<>("category", category));
        return browseEvents(filters);
    }

    /** A sorted COPY, earliest startDate first; entries without a date go last. */
    public List<ArrayList<KeyValuePair<String, String>>> sortEventsByDate(
            List<ArrayList<KeyValuePair<String, String>>> events) {
        List<ArrayList<KeyValuePair<String, String>>> sorted = new ArrayList<>();
        if (events == null) {
            return sorted;
        }
        for (ArrayList<KeyValuePair<String, String>> e : events) {
            if (e != null) sorted.add(e);
        }
        sorted.sort(Comparator.comparing(
                (ArrayList<KeyValuePair<String, String>> e) -> EventObserver.valueOf(e, "startDate"),
                Comparator.nullsLast(Comparator.naturalOrder())));
        return sorted;
    }

    /**
     * Reloads one event from the database. It is put in (or replaced in)
     * the catalog if it is PUBLISHED and not started; otherwise removed.
     */
    public synchronized void refreshEventIndex(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return;
        }
        Event event = eventManager.getEventDetails(eventId);
        if (event == null || !isVisible(event)) {
            removeEventFromIndex(eventId);
            return;
        }
        ArrayList<KeyValuePair<String, String>> details = eventManager.getEventSummary(eventId);
        // Live availability is added when the entry is read (withAvailability)

        int i = indexOf(eventId);
        KeyValuePair<String, ArrayList<KeyValuePair<String, String>>> entry =
                new KeyValuePair<>(event.getEventId(), details);
        if (i < 0) {
            eventIndex.add(entry);
        } else {
            eventIndex.set(i, entry);
        }
    }

    /** Takes an event out of the catalog. False if it was not there. */
    public synchronized Boolean removeEventFromIndex(String eventId) {
        int i = indexOf(eventId);
        if (i < 0) {
            return false;
        }
        eventIndex.remove(i);
        return true;
    }

    // ===================== Extra (not in the UML) =====================

    /** Empties the index and loads every visible event from the database. */
    public synchronized void rebuildIndex() {
        eventIndex.clear();
        for (Event e : eventManager.getUpcomingEvents(null)) {
            if (isVisible(e)) {
                refreshEventIndex(e.getEventId());
            }
        }
    }

    public synchronized int size() {
        return eventIndex.size();
    }

    // ===================== Private helpers =====================

    private boolean isVisible(Event e) {
        try {
            LocalDateTime now = LocalDateTime.now(
                    java.time.ZoneId.of(eventManager.getDefaultTimezone()));
            return Event.PUBLISHED.equals(e.getStatus()) && e.getStartDateTime().isAfter(now);
        } catch (RuntimeException ex) {
            return false;                      // broken date in an old document
        }
    }

    private static boolean matches(ArrayList<KeyValuePair<String, String>> ev,
                                   ArrayList<KeyValuePair<String, String>> filters) {
        if (filters == null) {
            return true;
        }
        for (KeyValuePair<String, String> f : filters) {
            String want = f.getValue().trim();
            String start = EventObserver.valueOf(ev, "startDate");
            boolean ok;
            switch (f.getKey()) {
                case "query":
                    ok = contains(EventObserver.valueOf(ev, "eventName"), want)
                            || contains(EventObserver.valueOf(ev, "location"), want);
                    break;
                case "location":
                    ok = contains(EventObserver.valueOf(ev, "location"), want);
                    break;
                case "organizerId":
                    ok = want.equals(EventObserver.valueOf(ev, "organizerId"));
                    break;
                case "category":
                    ok = want.equalsIgnoreCase(String.valueOf(EventObserver.valueOf(ev, "category")));
                    break;
                case "fromDate":
                    ok = start != null && !LocalDateTime.parse(start).isBefore(LocalDateTime.parse(want));
                    break;
                case "toDate":
                    ok = start != null && !LocalDateTime.parse(start).isAfter(LocalDateTime.parse(want));
                    break;
                default:
                    ok = false;
            }
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    private static boolean contains(String text, String part) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(part.toLowerCase(Locale.ROOT));
    }

    private int indexOf(String eventId) {
        if (eventId == null) {
            return -1;
        }
        for (int i = 0; i < eventIndex.size(); i++) {
            if (eventIndex.get(i).getKey().equals(eventId.trim())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Adds "availableTickets" (sum over the event's ticket types) and
     * "lowestPrice" from Andro's inventory. Without inventory, or for an
     * event with no ticket types, nothing is added.
     */
    private ArrayList<KeyValuePair<String, String>> withAvailability(
            ArrayList<KeyValuePair<String, String>> details) {
        if (ticketInventoryManager == null) {
            return details;
        }
        try {
            List<TicketType> types = ticketInventoryManager.getTicketTypes(
                    EventObserver.valueOf(details, "eventId"));
            if (types.isEmpty()) {
                return details;
            }
            int available = 0;
            float lowest = Float.MAX_VALUE;
            for (TicketType t : types) {
                available += ticketInventoryManager.getAvailableQuantity(t.getTicketTypeId());
                lowest = Math.min(lowest, t.getPrice());
            }
            details.add(new KeyValuePair<>("availableTickets", String.valueOf(available)));
            details.add(new KeyValuePair<>("lowestPrice", String.valueOf(lowest)));
        } catch (RuntimeException e) {
            System.err.println("EventCatalog could not read availability: " + e.getMessage());
        }
        return details;
    }

    /** Callers get a copy, so they cannot change the catalog by accident. */
    private static ArrayList<KeyValuePair<String, String>> copy(ArrayList<KeyValuePair<String, String>> src) {
        ArrayList<KeyValuePair<String, String>> c = new ArrayList<>();
        for (KeyValuePair<String, String> kv : src) {
            c.add(new KeyValuePair<>(kv.getKey(), kv.getValue()));
        }
        return c;
    }
}
