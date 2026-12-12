package eventmangementsystem.rmi;

import eventmangementsystem.event.EventObserver;
import eventmangementsystem.event.EventSubject;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Server half of the Remote Observer bridge (integration infrastructure).
 *
 * A concrete EventObserver attached to the ONE server EventManager (next to
 * EventCatalog and NotificationService). It keeps the last changes with a
 * sequence number so remote clients can poll for "everything after N".
 * Bounded (ArrayList, oldest removed) so memory cannot grow without limit.
 */
public final class EventChangeFeed implements EventObserver {

    static final String KEY_SEQUENCE = "feedSequence";
    private static final int MAX_ENTRIES = 500;

    private final ArrayList<ArrayList<KeyValuePair<String, String>>> entries = new ArrayList<>();
    private long nextSeq = 0;

    @Override
    public synchronized void update(ArrayList<KeyValuePair<String, String>> eventData) {
        if (eventData == null) {
            return;
        }
        ArrayList<KeyValuePair<String, String>> copy = new ArrayList<>();
        for (KeyValuePair<String, String> p : eventData) {
            copy.add(new KeyValuePair<>(p.getKey(), p.getValue()));
        }
        copy.add(new KeyValuePair<>(KEY_SEQUENCE, String.valueOf(nextSeq++)));
        entries.add(copy);
        if (entries.size() > MAX_ENTRIES) {
            entries.remove(0);
        }
    }

    /**
     * Changes with a sequence number above afterSeq that the caller may see.
     * afterSeq below -1 (client does not know its position yet) returns only
     * a position marker, so a new client starts "now" (no history replay).
     */
    public synchronized List<ArrayList<KeyValuePair<String, String>>> changesAfter(
            long afterSeq, Predicate<String> mayAccessEvent) {
        List<ArrayList<KeyValuePair<String, String>>> out = new ArrayList<>();
        if (afterSeq < -1) {
            ArrayList<KeyValuePair<String, String>> marker = new ArrayList<>();
            marker.add(new KeyValuePair<>(KEY_SEQUENCE, String.valueOf(nextSeq - 1)));
            marker.add(new KeyValuePair<>("marker", "true"));
            out.add(marker);
            return out;
        }
        for (ArrayList<KeyValuePair<String, String>> e : entries) {
            long seq = Long.parseLong(EventObserver.valueOf(e, KEY_SEQUENCE));
            String eventId = EventObserver.valueOf(e, EventSubject.KEY_EVENT_ID);
            if (seq > afterSeq && eventId != null && mayAccessEvent.test(eventId)) {
                out.add(new ArrayList<>(e));
            }
        }
        return out;
    }
}
