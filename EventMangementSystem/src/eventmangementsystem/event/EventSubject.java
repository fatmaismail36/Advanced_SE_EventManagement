package eventmangementsystem.event;

import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;

/**
 * «interface» EventSubject  (Observer pattern: the SUBJECT)
 *
 * The thing being watched. EventManager implements it. Classes that want
 * to hear about event changes (EventCatalog, NotificationService)
 * implement EventObserver and are attached to the subject.
 *
 * The subject only knows the EventObserver interface, never the real
 * classes behind it, so new observers can be added without changing
 * EventManager.
 *
 * From the UML note: AFTER a change has been saved successfully
 * (publish, update, reschedule, cancel, status change), EventManager calls
 * notifyObservers(eventData), where eventData contains:
 *   eventId, changeType, status, previousValues, updatedValues.
 * The constants below are those keys, so the subject and every observer
 * use exactly the same names.
 */
public interface EventSubject {

    // ----- eventData keys (from the UML note) -----
    String KEY_EVENT_ID = "eventId";
    String KEY_CHANGE_TYPE = "changeType";
    String KEY_STATUS = "status";
    /** Each changed field is sent twice: "previous.capacity"="500" ... */
    String PREFIX_PREVIOUS = "previous.";
    /** ... and "updated.capacity"="800". */
    String PREFIX_UPDATED = "updated.";
    /** Optional free text, e.g. the cancellation reason. */
    String KEY_MESSAGE = "message";

    // ----- changeType values (creating a DRAFT is not announced) -----
    String CHANGE_PUBLISHED = "PUBLISHED";
    String CHANGE_UPDATED = "UPDATED";
    String CHANGE_RESCHEDULED = "RESCHEDULED";
    String CHANGE_STATUS = "STATUS_CHANGED";
    String CHANGE_CANCELLED = "CANCELLED";

    // ===================== UML methods =====================

    /** Starts sending changes to this observer (once; no duplicates). */
    void attach(EventObserver observer);

    /** Stops sending changes to this observer. */
    void detach(EventObserver observer);

    /** Sends one change to every attached observer. */
    void notifyObservers(ArrayList<KeyValuePair<String, String>> eventData);
}
