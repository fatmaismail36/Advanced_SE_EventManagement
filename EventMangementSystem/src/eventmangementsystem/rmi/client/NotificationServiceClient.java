package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's notificationService (same method names, so the
 * existing GUI calls ctx.notificationService().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class NotificationServiceClient {

    private final Supplier<RemoteEventOperationsService> remote;
    private final Supplier<String> session;

    public NotificationServiceClient(Supplier<RemoteEventOperationsService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public String getDeliveryChannel() {
        try {
            return remote.get().getDeliveryChannel(session.get());
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>>> getFailedNotifications() {
        try {
            return remote.get().getFailedNotifications(session.get());
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> getNotificationsForRecipient(String recipientId) {
        try {
            return remote.get().getNotificationsForRecipient(session.get(), recipientId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int getRetryLimit() {
        try {
            return remote.get().getRetryLimit(session.get());
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int getUnreadCount(String recipientId) {
        try {
            return remote.get().getUnreadCount(session.get(), recipientId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean markAsRead(String notificationId) {
        try {
            return remote.get().markAsRead(session.get(), notificationId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    /** Server-only operation: never callable from the client. */
    public Boolean notifyWaitingListOffer(String attendeeId, String offerId, java.time.LocalDateTime expiresAt) {
        throw new UnsupportedOperationException("notifyWaitingListOffer is performed by the server only"
                + " (for example after a verified payment); it cannot be called from the client.");
    }

    public Boolean retryFailedNotification(String notificationId) {
        try {
            return remote.get().retryFailedNotification(session.get(), notificationId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    /** Server-only operation: never callable from the client. */
    public Boolean sendPasswordResetLink(String email, String resetToken) {
        throw new UnsupportedOperationException("sendPasswordResetLink is performed by the server only"
                + " (for example after a verified payment); it cannot be called from the client.");
    }

    public Boolean sendQRTicket(String ticketId, String attendeeId) {
        try {
            return remote.get().sendQRTicket(session.get(), ticketId, attendeeId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
