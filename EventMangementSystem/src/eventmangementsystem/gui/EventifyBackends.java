package eventmangementsystem.gui;

import eventmangementsystem.rmi.client.RemoteEventifyBackend;

import eventmangementsystem.payment.EventifyBackend;

/**
 * Holds the backend the GUI uses. There is no sample-data backend: a screen shows real records, or a clear
 * "unavailable" message.
 *
 * Integrated: the client always uses RemoteEventifyBackend (RMI, signed-in session). On the server,
 * CommerceRemoteEndpoint wraps a LiveEventifyBackend built by the composition root (ApplicationServices)
 * with the real PromotionManager, CheckoutService, PaymentProcessor and PaymentRemoteAdapter.
 */
public final class EventifyBackends {

    private static EventifyBackend current;

    private EventifyBackends() {
    }

    /** Opens no connection itself; the backend connects on its first read, in a background thread. */
    public static synchronized EventifyBackend get() {
        if (current == null) {
            current = liveOrReadOnly();
        }
        return current;
    }

    public static synchronized void install(EventifyBackend backend) {
        if (backend == null) {
            throw new IllegalArgumentException("backend is required");
        }
        current = backend;
    }

    /**
     * The client backend: every operation goes to the RMI server with the session
     * of Nany's SessionContext (signed out = every call is refused by the server).
     * The client never opens the database itself; the server builds the
     * LiveEventifyBackend with the real services (CommerceRemoteEndpoint).
     */
    private static EventifyBackend liveOrReadOnly() {
        SessionContext sc = SessionContext.get();
        return new RemoteEventifyBackend(() -> remote(sc::commerce), () -> remote(sc::payment),
                sc::getSessionId);
    }

    private interface Lookup<T> {
        T get() throws java.rmi.RemoteException;
    }

    private static <T> T remote(Lookup<T> lookup) {
        try {
            return lookup.get();
        } catch (java.rmi.RemoteException e) {
            throw eventmangementsystem.rmi.client.RemoteFailure.of(e);
        }
    }
}
