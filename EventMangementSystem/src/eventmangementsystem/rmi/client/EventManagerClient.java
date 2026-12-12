package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's eventManager (same method names, so the
 * existing GUI calls ctx.eventManager().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class EventManagerClient {

    private final Supplier<RemoteEventOperationsService> remote;
    private final Supplier<String> session;

    public EventManagerClient(Supplier<RemoteEventOperationsService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    private final EventChangePoller poller = new EventChangePoller();

    /** Observer pattern across RMI: the observer is notified from server changes (polled). */
    public void attach(eventmangementsystem.event.EventObserver observer) {
        poller.attach(observer, this::pollChanges);
    }

    public void detach(eventmangementsystem.event.EventObserver observer) {
        poller.detach(observer);
    }

    /** Stops every client observer (sign-out). */
    public void detachAll() {
        poller.detachAll();
    }

    List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> pollChanges(long afterSeq) {
        try {
            return remote.get().pollEventChanges(session.get(), afterSeq);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean cancelEvent(String eventId, String reason) {
        try {
            Boolean result = remote.get().cancelEvent(session.get(), eventId, reason);
            poller.pollNow();
            return result;
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String createEvent(String organizerId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> details) {
        try {
            String result = remote.get().createEvent(session.get(), organizerId, details);
            poller.pollNow();
            return result;
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String duplicateEvent(String eventId, java.time.LocalDateTime newDate) {
        try {
            String result = remote.get().duplicateEvent(session.get(), eventId, newDate);
            poller.pollNow();
            return result;
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int getEventCapacity(String eventId) {
        try {
            return remote.get().getEventCapacity(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public eventmangementsystem.model.Event getEventDetails(String eventId) {
        try {
            return remote.get().getEventDetails(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.Event> listOrganizerEvents(String organizerId) {
        try {
            return remote.get().listOrganizerEvents(session.get(), organizerId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean publishEvent(String eventId) {
        try {
            Boolean result = remote.get().publishEvent(session.get(), eventId);
            poller.pollNow();
            return result;
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean updateEvent(String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> changes) {
        try {
            Boolean result = remote.get().updateEvent(session.get(), eventId, changes);
            poller.pollNow();
            return result;
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
