package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's eventReportGenerator (same method names, so the
 * existing GUI calls ctx.eventReportGenerator().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class EventReportGeneratorClient {

    private final Supplier<RemoteEventOperationsService> remote;
    private final Supplier<String> session;

    public EventReportGeneratorClient(Supplier<RemoteEventOperationsService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> calculateOperationsSummary(String eventId) {
        try {
            return remote.get().calculateOperationsSummary(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean deleteReport(String reportId) {
        try {
            return remote.get().deleteReport(session.get(), reportId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String exportReport(String reportId, String format) {
        try {
            return remote.get().exportReport(session.get(), reportId, format);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String generateEventReport(String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> filters) {
        try {
            return remote.get().generateEventReport(session.get(), eventId, filters);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getEventPerformanceSummary(String eventId) {
        try {
            return remote.get().getEventPerformanceSummary(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getReport(String reportId) {
        try {
            return remote.get().getReport(session.get(), reportId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> listReports(String eventId) {
        try {
            return remote.get().listReports(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> calculateTicketSales(String eventId) {
        try {
            return remote.get().calculateTicketSales(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> calculateBookingStatistics(String eventId) {
        try {
            return remote.get().calculateBookingStatistics(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
