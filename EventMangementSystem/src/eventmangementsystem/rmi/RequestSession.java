package eventmangementsystem.rmi;

import java.util.function.Supplier;

/**
 * The session of the remote request that is running on THIS thread.
 *
 * RMI runs every client call on a server thread. A remote endpoint sets the
 * caller's validated sessionId here for the length of the call only, and
 * clears it in a finally block. The managers that check permissions
 * themselves (Rawan's EventManager, StaffShiftScheduler, ...) receive
 * {@link #SUPPLIER} through their existing connectSecurity(...) method, so
 * each concurrent request is authorized with its own session - there is no
 * global "current user" on the server.
 *
 * Integration infrastructure (not a domain class).
 */
public final class RequestSession {

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    /** Gives the session of the current request (null outside a request). */
    public static final Supplier<String> SUPPLIER = CURRENT::get;

    private RequestSession() {
    }

    public static String current() {
        return CURRENT.get();
    }

    /** Runs work with this session, then always clears it (threads are reused). */
    public static <T> T runAs(String sessionId, Supplier<T> work) {
        String previous = CURRENT.get();
        CURRENT.set(sessionId);
        try {
            return work.get();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }
}
