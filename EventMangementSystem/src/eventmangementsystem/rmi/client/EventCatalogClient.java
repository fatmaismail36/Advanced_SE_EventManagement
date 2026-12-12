package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's eventCatalog (same method names, so the
 * existing GUI calls ctx.eventCatalog().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class EventCatalogClient {

    private final Supplier<RemoteEventOperationsService> remote;
    private final Supplier<String> session;

    public EventCatalogClient(Supplier<RemoteEventOperationsService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> browseEvents(ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> filters) {
        try {
            return remote.get().browseEvents(session.get(), filters);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> filterEventsByCategory(String category) {
        try {
            return remote.get().filterEventsByCategory(session.get(), category);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public void rebuildIndex() {
        try {
            remote.get().rebuildIndex(session.get());
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> searchEvents(String query) {
        try {
            return remote.get().searchEvents(session.get(), query);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int size() {
        try {
            return remote.get().size(session.get());
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> sortEventsByDate(List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> events) {
        try {
            return remote.get().sortEventsByDate(session.get(), events);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> viewEventDetails(String eventId) {
        try {
            return remote.get().viewEventDetails(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
