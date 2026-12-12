package eventmangementsystem.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * EventOrganizer  (UML package 1, a fixed account type that extends User)
 *
 * A user who creates and manages events. It keeps the ids of the events
 * it manages. The real link "this event belongs to this organizer" is
 * Event.organizerId in the "events" collection; managedEventIds is the
 * organizer-side copy of that link, kept up to date by EventManager.
 *
 * No database code here. Organizers are users, so they are stored by
 * Nany's UserAccountManager (users collection).
 *
 * Extra methods (not in the UML, added so EventManager can keep the
 * association correct): getOrganizationName, addManagedEvent,
 * removeManagedEvent, managesEvent.
 */
public class EventOrganizer extends User {

    // ----- Attributes from the UML -----
    private String organizationName;
    private List<String> managedEventIds;

    public EventOrganizer(
            String userId,
            String fullName,
            String email,
            String passwordHash,
            String accountStatus,
            LocalDateTime createdAt,
            String organizationName,
            List<String> managedEventIds) {

        super(userId, fullName, email, passwordHash, accountStatus, createdAt);

        if (organizationName == null || organizationName.isBlank()) {
            throw new IllegalArgumentException("Organization name cannot be empty.");
        }
        this.organizationName = organizationName.trim();

        // Copy the list, dropping empty ids and duplicates.
        this.managedEventIds = new ArrayList<>();
        if (managedEventIds != null) {
            for (String id : managedEventIds) {
                addManagedEvent(id);
            }
        }
    }

    // ===================== UML method =====================

    /** Returns a COPY, so other classes cannot change the list directly. */
    public List<String> getManagedEventIds() {
        return new ArrayList<>(ids());
    }

    // ===================== Extra methods =====================

    public String getOrganizationName() {
        return organizationName;
    }

    /** Links an event to this organizer. False if empty or already linked. */
    public Boolean addManagedEvent(String eventId) {
        if (eventId == null || eventId.isBlank()) {
            return false;
        }
        String id = eventId.trim();
        if (ids().contains(id)) {
            return false;
        }
        ids().add(id);
        return true;
    }

    /** Unlinks an event. False if it was not linked. */
    public Boolean removeManagedEvent(String eventId) {
        return eventId != null && ids().remove(eventId.trim());
    }

    public Boolean managesEvent(String eventId) {
        return eventId != null && ids().contains(eventId.trim());
    }

    /**
     * Gson does not call the constructor when it reads from MongoDB, so
     * the list may be null for an old document. This avoids a crash.
     */
    private List<String> ids() {
        if (managedEventIds == null) {
            managedEventIds = new ArrayList<>();
        }
        return managedEventIds;
    }

    @Override
    public String toString() {
        return getUserId() + " | " + getFullName() + " | " + organizationName
                + " | events " + ids();
    }
}
