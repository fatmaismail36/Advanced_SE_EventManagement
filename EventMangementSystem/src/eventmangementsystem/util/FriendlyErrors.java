package eventmangementsystem.util;

import com.mongodb.MongoException;
import com.mongodb.MongoSecurityException;
import java.rmi.RemoteException;

/**
 * Turns an exception into a short message that can be shown to a user,
 * without database host names or stack traces.
 *
 * Extracted from the Swing helper EventifyWorker so that non-GUI classes
 * (the server-side commerce backend and the RMI client adapter) can use the
 * same wording without depending on the gui package. EventifyWorker.friendly
 * delegates here, so every screen keeps exactly the same messages.
 */
public final class FriendlyErrors {

    private FriendlyErrors() {
    }

    public static String describe(Throwable error) {
        String message = error.getMessage() == null ? "" : error.getMessage();
        if (error instanceof MongoSecurityException) {
            return "The shared database refused the sign-in. Check shared.uri in db.properties.";
        }
        if (error instanceof MongoException) {   // no driver details: they contain host names
            return "The shared database is not reachable. Check the internet connection and refresh.";
        }
        if (error instanceof UnsupportedOperationException) {
            return message;
        }
        if (error instanceof IllegalArgumentException || error instanceof IllegalStateException) {
            return message.isBlank() ? "The request was refused." : message;
        }
        if (error instanceof RemoteException || error instanceof java.rmi.NotBoundException) {
            return "Cannot reach the payment server. Please try again.\n(" + error.getClass().getSimpleName() + ")";
        }
        return "Unexpected error: " + error.getClass().getSimpleName() + (message.isBlank() ? "" : "\n" + message);
    }
}
