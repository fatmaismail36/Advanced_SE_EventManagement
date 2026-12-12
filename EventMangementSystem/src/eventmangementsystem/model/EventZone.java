package eventmangementsystem.model;

import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;

/**
 * «entity» EventZone  (UML package 5: Staff and Event Operations)
 *
 * One area inside an event, e.g. "VIP Lounge" or "Main Hall", with its
 * own capacity. A zone always belongs to exactly one event (eventId).
 *
 * No database code here: ZoneAccessManager saves zones in the MongoDB
 * "event_zones" collection through SyncedRepository<EventZone>.
 * Rules that need other data (e.g. "zone capacity must not exceed the
 * event capacity") are checked in ZoneAccessManager, which can see the
 * event through EventManager.
 */
public class EventZone implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    // ----- Attributes from the UML -----
    private String zoneId;
    private String eventId;
    private String zoneName;
    private int capacity;

    /** Empty constructor: Gson uses it when reading from MongoDB. */
    public EventZone() {
    }

    public EventZone(String zoneId, String eventId, String zoneName, int capacity) {

        if (isBlank(zoneId) || isBlank(eventId) || isBlank(zoneName)) {
            throw new IllegalArgumentException("Zone information cannot be empty.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero.");
        }

        this.zoneId = zoneId.trim();
        this.eventId = eventId.trim();
        this.zoneName = zoneName.trim();
        this.capacity = capacity;
    }

    // ===================== UML methods =====================

    /**
     * Changes zone details. Keys allowed: zoneName, capacity.
     * All-or-nothing: if one value is wrong, nothing changes.
     * zoneId and eventId can never change (a zone cannot move to
     * another event; remove it and create a new one instead).
     */
    public Boolean updateDetails(ArrayList<KeyValuePair<String, String>> changes) {

        if (changes == null || changes.isEmpty()) {
            return false;
        }

        String newName = zoneName;
        int newCapacity = capacity;

        try {
            for (KeyValuePair<String, String> item : changes) {
                if (item == null || item.getKey() == null || item.getValue() == null) {
                    return false;
                }
                String value = item.getValue().trim();

                switch (item.getKey()) {
                    case "zoneName":
                        if (value.isEmpty()) return false;
                        newName = value;
                        break;
                    case "capacity":
                        newCapacity = Integer.parseInt(value);
                        if (newCapacity <= 0) return false;
                        break;
                    default:
                        return false;           // unknown key, or zoneId / eventId
                }
            }
        } catch (NumberFormatException e) {     // capacity was not a number
            return false;
        }

        zoneName = newName;
        capacity = newCapacity;
        return true;
    }

    /** True if this zone is part of the given event. */
    public Boolean belongsToEvent(String eventId) {
        return eventId != null && this.eventId != null
                && this.eventId.equals(eventId.trim());
    }

    // ===================== Helpers =====================

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // ===================== Getters =====================

    public String getZoneId() { return zoneId; }
    public String getEventId() { return eventId; }
    public String getZoneName() { return zoneName; }
    public int getCapacity() { return capacity; }

    @Override
    public String toString() {
        return zoneId + " | " + zoneName + " | event " + eventId
                + " | capacity " + capacity;
    }
}
