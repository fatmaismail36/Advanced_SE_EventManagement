package eventmangementsystem.rmi.client;

import eventmangementsystem.event.EventObserver;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;

/**
 * Client half of the Remote Observer bridge. The real Subject (EventManager)
 * lives on the server; there an EventChangeFeed observer records each change.
 * This poller asks the server for new changes every two seconds (Swing timer,
 * so observers run on the EDT) and right after this client's own change
 * (pollNow), then calls update(...) on each attached client observer -
 * Rawan's EventObserver interface is used unchanged.
 */
final class EventChangePoller {

    static final String KEY_SEQUENCE = "feedSequence";
    private static final int INTERVAL_MS = 2000;

    private final List<EventObserver> observers = new ArrayList<>();
    private LongFunction<List<ArrayList<KeyValuePair<String, String>>>> source;
    private javax.swing.Timer timer;
    static final long UNKNOWN = -2;   // position not known yet (start from "now")
    private long lastSeq = UNKNOWN;

    synchronized void attach(EventObserver observer,
            LongFunction<List<ArrayList<KeyValuePair<String, String>>>> changes) {
        if (observer == null || observers.contains(observer)) {
            return;
        }
        observers.add(observer);
        source = changes;
        if (lastSeq == UNKNOWN) {
            poll();   // learn the current position, so only later changes are delivered
        }
        if (timer == null) {
            timer = new javax.swing.Timer(INTERVAL_MS, e -> poll());
            timer.setRepeats(true);
            timer.start();
        }
    }

    synchronized void detach(EventObserver observer) {
        observers.remove(observer);
        if (observers.isEmpty()) {
            detachAll();
        }
    }

    synchronized void detachAll() {
        observers.clear();
        if (timer != null) {
            timer.stop();
            timer = null;
        }
        lastSeq = UNKNOWN;
    }

    /** Delivers pending changes now (called after this client changed an event). */
    void pollNow() {
        boolean any;
        synchronized (this) {
            any = !observers.isEmpty();
        }
        if (any) {
            poll();
        }
    }

    private void poll() {
        LongFunction<List<ArrayList<KeyValuePair<String, String>>>> from;
        long after;
        synchronized (this) {
            from = source;
            after = lastSeq;
        }
        if (from == null) {
            return;
        }
        List<ArrayList<KeyValuePair<String, String>>> changes;
        try {
            changes = from.apply(after);
        } catch (RuntimeException e) {
            return;   // signed out or server unavailable: try again at the next tick
        }
        List<EventObserver> copy;
        synchronized (this) {
            copy = new ArrayList<>(observers);
            for (ArrayList<KeyValuePair<String, String>> change : changes) {
                String seq = EventObserver.valueOf(change, KEY_SEQUENCE);
                if (seq != null) {
                    lastSeq = Math.max(lastSeq, Long.parseLong(seq));
                }
            }
        }
        for (ArrayList<KeyValuePair<String, String>> change : changes) {
            if ("true".equals(EventObserver.valueOf(change, "marker"))) {
                continue;   // only tells the current position
            }
            for (EventObserver o : copy) {
                o.update(change);
            }
        }
    }
}
