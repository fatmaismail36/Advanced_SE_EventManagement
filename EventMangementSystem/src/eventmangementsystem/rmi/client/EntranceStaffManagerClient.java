package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's entranceStaffManager (same method names, so the
 * existing GUI calls ctx.entranceStaffManager().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class EntranceStaffManagerClient {

    private final Supplier<RemoteEventOperationsService> remote;
    private final Supplier<String> session;

    public EntranceStaffManagerClient(Supplier<RemoteEventOperationsService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public int getEntranceStaffCount(String eventId) {
        try {
            return remote.get().getEntranceStaffCount(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<String> getStaffEvents(String staffId) {
        try {
            return remote.get().getStaffEvents(session.get(), staffId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String getStaffStatus(String staffId) {
        try {
            return remote.get().getStaffStatus(session.get(), staffId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<String> listEntranceStaffIds(String eventId) {
        try {
            return remote.get().listEntranceStaffIds(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean registerEntranceStaff(String eventId, String staffId) {
        try {
            return remote.get().registerEntranceStaff(session.get(), eventId, staffId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean removeEntranceStaff(String eventId, String staffId) {
        try {
            return remote.get().removeEntranceStaff(session.get(), eventId, staffId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean updateStaffStatus(String staffId, String status) {
        try {
            return remote.get().updateStaffStatus(session.get(), staffId, status);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean validateStaffEligibility(String eventId, String staffId) {
        try {
            return remote.get().validateStaffEligibility(session.get(), eventId, staffId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
