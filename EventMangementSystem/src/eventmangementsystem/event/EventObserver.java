package eventmangementsystem.event;

import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;

/**
 * «interface» EventObserver  (Observer pattern: the OBSERVER)
 *
 * Any class that wants to hear about event changes implements this.
 * In the UML the two observers are:
 *   - EventCatalog        : refreshes its list of events
 *   - NotificationService : tells the affected attendees
 *
 * Rules for every observer:
 *   1. update() receives eventData with the keys defined in EventSubject
 *      (eventId, changeType, status, previous.*, updated.*).
 *   2. update() must not throw: if something fails, the observer records
 *      it itself (e.g. NotificationService logs a delivery failure), so
 *      one broken observer never stops the others.
 *   3. Observers are "best effort": important work such as refunds never
 *      depends on them (UML note).
 */
public interface EventObserver {

    // ===================== UML method =====================

    /** Called by the subject after an event change has been saved. */
    void update(ArrayList<KeyValuePair<String, String>> eventData);

    // ===================== Helper (not in the UML) =====================

    /**
     * Returns the value for a key in eventData, or null if it is missing.
     * Example: EventObserver.valueOf(eventData, EventSubject.KEY_EVENT_ID)
     * Shared here so EventCatalog and NotificationService do not each
     * write the same search loop.
     */
    static String valueOf(ArrayList<KeyValuePair<String, String>> eventData, String key) {
        return key == null ? null : KeyValuePair.valueOf(eventData, key);
    }
}
