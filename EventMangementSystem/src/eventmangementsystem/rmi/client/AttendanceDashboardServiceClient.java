package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's attendanceDashboardService (same method names, so the
 * existing GUI calls ctx.attendanceDashboardService().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class AttendanceDashboardServiceClient {

    private final Supplier<RemoteEventOperationsService> remote;
    private final Supplier<String> session;

    public AttendanceDashboardServiceClient(Supplier<RemoteEventOperationsService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getEntranceGateActivity(String eventId) {
        try {
            return remote.get().getEntranceGateActivity(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int getRefreshIntervalSeconds() {
        try {
            return remote.get().getRefreshIntervalSeconds(session.get());
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> refreshDashboard(String eventId) {
        try {
            return remote.get().refreshDashboard(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> viewRealTimeAttendanceDashboard(String eventId) {
        try {
            return remote.get().viewRealTimeAttendanceDashboard(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> getRecentCheckIns(String eventId) {
        try {
            return remote.get().getRecentCheckIns(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
