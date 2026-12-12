package eventmangementsystem.model;

import eventmangementsystem.util.KeyValuePair;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * «entity» Event  (UML package 2: Event Management and Catalogue)
 *
 * Holds the information of ONE event. It has no database code:
 * EventManager saves it to the MongoDB "events" collection through
 * SyncedRepository<Event>. Gson turns these fields into the document
 * fields (eventId, organizerId, eventName, startDate, ...).
 *
 * UML difference (explained to the team): startDate / endDate are
 * DateTime in the UML. They are stored here as ISO-8601 text such as
 * "2026-12-20T18:00", because the shared SyncedRepository uses plain
 * Gson, and the documents already saved in "events" use this format.
 * getStartDateTime() / getEndDateTime() give them back as LocalDateTime.
 *
 * UML change approved by Rawan: attribute "category" (e.g. Music, Tech),
 * needed by EventCatalog.filterEventsByCategory(). Events saved before
 * this change have no category and report UNCATEGORIZED.
 */
public class Event implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    // ----- Allowed status values -----
    public static final String DRAFT = "DRAFT";
    public static final String PUBLISHED = "PUBLISHED";
    public static final String CANCELLED = "CANCELLED";
    public static final String COMPLETED = "COMPLETED";
    public static final String ARCHIVED = "ARCHIVED";

    private static final List<String> ALLOWED_STATUSES =
            Arrays.asList(DRAFT, PUBLISHED, CANCELLED, COMPLETED, ARCHIVED);

    /** Shown for events saved before "category" existed. */
    public static final String UNCATEGORIZED = "UNCATEGORIZED";

    // ----- Attributes from the UML -----
    private String eventId;
    private String organizerId;
    private String eventName;
    private String startDate;   // DateTime in UML, ISO-8601 text here
    private String endDate;     // DateTime in UML, ISO-8601 text here
    private String location;
    private int capacity;
    private String status;
    private String category;    // added (approved UML change)

    /** Empty constructor: Gson uses it when reading from MongoDB. */
    public Event() {
    }

    public Event(String eventId, String organizerId,
                 String eventName, String startDate,
                 String endDate, String location,
                 int capacity, String status, String category) {

        validateEvent(eventId, organizerId, eventName,
                startDate, endDate, location, capacity, status);
        if (isBlank(category)) {
            throw new IllegalArgumentException("Category cannot be empty.");
        }

        this.eventId = eventId.trim();
        this.organizerId = organizerId.trim();
        this.eventName = eventName.trim();
        this.startDate = startDate.trim();
        this.endDate = endDate.trim();
        this.location = location.trim();
        this.capacity = capacity;
        this.status = status;
        this.category = category.trim();
    }

    // ===================== UML methods =====================

    /**
     * Changes several details at once. Keys allowed:
     * eventName, startDate, endDate, location, capacity, category.
     * All-or-nothing: if ONE value is wrong, nothing changes.
     * "status" is not accepted here: use changeStatus(), so the status
     * rules are always applied in one place.
     */
    public Boolean updateDetails(ArrayList<KeyValuePair<String, String>> data) {

        if (data == null || data.isEmpty()) {
            return false;
        }

        // 1. Work on temporary copies first.
        String newName = eventName;
        String newStart = startDate;
        String newEnd = endDate;
        String newLocation = location;
        int newCapacity = capacity;
        String newCategory = category;

        try {
            for (KeyValuePair<String, String> item : data) {
                if (item == null || item.getKey() == null || item.getValue() == null) {
                    return false;
                }
                String value = item.getValue().trim();

                switch (item.getKey()) {
                    case "eventName": newName = value; break;
                    case "startDate": newStart = value; break;
                    case "endDate": newEnd = value; break;
                    case "location": newLocation = value; break;
                    case "capacity": newCapacity = Integer.parseInt(value); break;
                    case "category":
                        if (value.isEmpty()) return false;
                        newCategory = value;
                        break;
                    default: return false;           // unknown key (or "status")
                }
            }

            // 2. Check everything together.
            validateEvent(eventId, organizerId, newName, newStart,
                    newEnd, newLocation, newCapacity, status);

        } catch (IllegalArgumentException e) {   // also catches NumberFormatException
            return false;
        }

        // 3. Apply only after everything is valid.
        eventName = newName;
        startDate = newStart;
        endDate = newEnd;
        location = newLocation;
        capacity = newCapacity;
        category = newCategory;
        return true;
    }

    /**
     * Changes the status if the move is allowed:
     *   DRAFT     -> PUBLISHED or CANCELLED
     *   PUBLISHED -> CANCELLED or COMPLETED
     *   COMPLETED -> ARCHIVED
     *   CANCELLED -> ARCHIVED
     *   ARCHIVED  -> (nothing, final)
     * Setting the same status again returns true and changes nothing.
     */
    public Boolean changeStatus(String newStatus) {

        if (newStatus == null || !ALLOWED_STATUSES.contains(newStatus)) {
            return false;
        }
        if (newStatus.equals(status)) {
            return true;
        }
        if (!isTransitionAllowed(status, newStatus)) {
            return false;
        }
        status = newStatus;
        return true;
    }

    /** Event length in milliseconds. */
    public Long getDuration() {
        return Duration.between(getStartDateTime(), getEndDateTime()).toMillis();
    }

    // ===================== Helpers =====================

    /** Start date as LocalDateTime (helper for EventManager). */
    public LocalDateTime getStartDateTime() {
        return LocalDateTime.parse(startDate);
    }

    /** End date as LocalDateTime (helper for EventManager). */
    public LocalDateTime getEndDateTime() {
        return LocalDateTime.parse(endDate);
    }

    public boolean isCancelled() {
        return CANCELLED.equals(status);
    }

    public static boolean isValidStatus(String status) {
        return status != null && ALLOWED_STATUSES.contains(status);
    }

    private static boolean isTransitionAllowed(String from, String to) {
        if (from == null) {
            return true;                       // old document without status
        }
        switch (from) {
            case DRAFT:     return to.equals(PUBLISHED) || to.equals(CANCELLED);
            case PUBLISHED: return to.equals(CANCELLED) || to.equals(COMPLETED);
            case COMPLETED:
            case CANCELLED: return to.equals(ARCHIVED);
            default:        return false;      // ARCHIVED is final
        }
    }

    /** Throws IllegalArgumentException with a clear message if anything is wrong. */
    private static void validateEvent(String eventId, String organizerId,
                                      String eventName, String startDate,
                                      String endDate, String location,
                                      int capacity, String status) {

        if (isBlank(eventId) || isBlank(organizerId) || isBlank(eventName)
                || isBlank(location) || isBlank(startDate) || isBlank(endDate)) {
            throw new IllegalArgumentException("Required event information cannot be empty.");
        }
        if (!isValidStatus(status)) {
            throw new IllegalArgumentException("Invalid status: " + status);
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero.");
        }

        LocalDateTime start;
        LocalDateTime end;
        try {
            start = LocalDateTime.parse(startDate.trim());
            end = LocalDateTime.parse(endDate.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Dates must look like 2026-12-20T18:00.", e);
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End date must be after start date.");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // ===================== Getters =====================

    public String getEventId() { return eventId; }
    public String getOrganizerId() { return organizerId; }
    public String getEventName() { return eventName; }
    public String getStartDate() { return startDate; }
    public String getEndDate() { return endDate; }
    public String getLocation() { return location; }
    public int getCapacity() { return capacity; }
    public String getStatus() { return status; }

    /** The category, or UNCATEGORIZED for events saved before it existed. */
    public String getCategory() {
        return isBlank(category) ? UNCATEGORIZED : category;
    }

    // ===================== Setters (kept from the old version) =====================

    public void setEventName(String eventName) {
        if (isBlank(eventName)) {
            throw new IllegalArgumentException("Event name cannot be empty.");
        }
        this.eventName = eventName.trim();
    }

    public void setLocation(String location) {
        if (isBlank(location)) {
            throw new IllegalArgumentException("Location cannot be empty.");
        }
        this.location = location.trim();
    }

    public void setCapacity(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero.");
        }
        this.capacity = capacity;
    }

    /** Same rules as changeStatus(), but throws instead of returning false. */
    public void setStatus(String status) {
        if (!changeStatus(status)) {
            throw new IllegalArgumentException(
                    "Cannot change status from " + this.status + " to " + status);
        }
    }

    @Override
    public String toString() {
        return eventId + " | " + eventName + " | " + getCategory() + " | " + location
                + " | " + startDate + " -> " + endDate
                + " | capacity " + capacity + " | " + status;
    }
}
