package eventmangementsystem.rmi.client;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client-side stand-in for the server's staffShiftScheduler (same method names, so the
 * existing GUI calls ctx.staffShiftScheduler().method(...) are unchanged). Every call goes
 * to the server with the signed-in session; the server enforces the rules.
 */
public final class StaffShiftSchedulerClient {

    private final Supplier<RemoteEventOperationsService> remote;
    private final Supplier<String> session;

    public StaffShiftSchedulerClient(Supplier<RemoteEventOperationsService> remote, Supplier<String> session) {
        this.remote = remote;
        this.session = session;
    }

    public Boolean acceptShift(String staffId, String shiftId) {
        try {
            return remote.get().acceptShift(session.get(), staffId, shiftId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean assignEntranceGate(String staffId, String gateId, String shiftId) {
        try {
            return remote.get().assignEntranceGate(session.get(), staffId, gateId, shiftId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public String assignStaffShift(String staffId, String eventId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        try {
            return remote.get().assignStaffShift(session.get(), staffId, eventId, start, end);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Double calculateStaffWorkload(String staffId) {
        try {
            return remote.get().calculateStaffWorkload(session.get(), staffId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean checkStaffAvailability(String staffId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        try {
            return remote.get().checkStaffAvailability(session.get(), staffId, start, end);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.StaffShift> getEventStaffAssignments(String eventId) {
        try {
            return remote.get().getEventStaffAssignments(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public int getMaxHoursPerStaff() {
        try {
            return remote.get().getMaxHoursPerStaff(session.get());
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public List<eventmangementsystem.model.StaffShift> getStaffSchedule(String staffId) {
        try {
            return remote.get().getStaffSchedule(session.get(), staffId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean reassignStaffShift(String shiftId, String newStaffId) {
        try {
            return remote.get().reassignStaffShift(session.get(), shiftId, newStaffId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean validateShiftCoverage(String eventId) {
        try {
            return remote.get().validateShiftCoverage(session.get(), eventId);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

    public Boolean verifyStaffAssignment(String staffId, String eventId, String gateId, java.time.LocalDateTime at) {
        try {
            return remote.get().verifyStaffAssignment(session.get(), staffId, eventId, gateId, at);
        } catch (RemoteException e) {
            throw RemoteFailure.of(e);
        }
    }

}
