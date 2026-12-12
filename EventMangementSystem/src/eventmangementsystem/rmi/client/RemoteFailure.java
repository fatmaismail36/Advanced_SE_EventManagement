package eventmangementsystem.rmi.client;

import java.rmi.RemoteException;

/**
 * Turns a transport failure (server stopped, network error) into a clear
 * unchecked message for the GUI. Business errors thrown by the server
 * (SecurityException, IllegalArgumentException, IllegalStateException) are
 * not RemoteExceptions: RMI re-throws them unchanged on the client.
 */
public final class RemoteFailure {

    private RemoteFailure() {
    }

    public static IllegalStateException of(RemoteException e) {
        Throwable cause = e.getCause() != null ? e.getCause() : e;
        return new IllegalStateException("The Event Management server could not be reached ("
                + cause.getClass().getSimpleName() + "). Start the server and try again.", e);
    }
}
