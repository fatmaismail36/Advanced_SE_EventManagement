package eventmangementsystem.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * «entity» StaffShift  (UML package 5: Staff and Event Operations)
 *
 * One work period of one entrance staff member at one event, optionally
 * at one gate. Example: Omar works event E1, gate G2, 17:00-21:00.
 *
 * Status:  PENDING  (offered, waiting for the staff member)
 *          ACCEPTED (the staff member said yes)
 * If the time or the person changes, the shift goes back to PENDING,
 * because the (new) person must accept the new arrangement.
 *
 * No database code here: StaffShiftScheduler saves shifts in the MongoDB
 * "staff_shifts" collection through SyncedRepository<StaffShift>.
 *
 * UML difference (same reason as Event): startTime / endTime are
 * DateTime in the UML. The methods take and return LocalDateTime, but
 * the fields keep ISO-8601 text such as "2026-12-20T17:00", because the
 * shared SyncedRepository uses plain Gson, which cannot save LocalDateTime.
 */
public class StaffShift implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    public static final String PENDING = "PENDING";
    public static final String ACCEPTED = "ACCEPTED";

    // ----- Attributes from the UML -----
    private String shiftId;
    private String staffId;
    private String eventId;
    private String gateId;      // [0..1]: null = no gate yet
    private String startTime;   // DateTime in UML, ISO-8601 text here
    private String endTime;     // DateTime in UML, ISO-8601 text here
    private String status;

    /** Empty constructor: Gson uses it when reading from MongoDB. */
    public StaffShift() {
    }

    public StaffShift(String shiftId, String staffId, String eventId, String gateId,
                      LocalDateTime startTime, LocalDateTime endTime, String status) {

        if (isBlank(shiftId) || isBlank(staffId) || isBlank(eventId)) {
            throw new IllegalArgumentException("Shift IDs cannot be empty.");
        }
        if (!isValidTimeRange(startTime, endTime)) {
            throw new IllegalArgumentException("Invalid shift time range.");
        }
        if (!PENDING.equals(status) && !ACCEPTED.equals(status)) {
            throw new IllegalArgumentException("Status must be PENDING or ACCEPTED.");
        }

        this.shiftId = shiftId.trim();
        this.staffId = staffId.trim();
        this.eventId = eventId.trim();
        this.gateId = isBlank(gateId) ? null : gateId.trim();
        this.startTime = startTime.toString();
        this.endTime = endTime.toString();
        this.status = status;
    }

    // ===================== UML methods =====================

    /** The staff member accepts. Only a PENDING shift can be accepted. */
    public Boolean accept() {
        if (!PENDING.equals(status)) {
            return false;
        }
        status = ACCEPTED;
        return true;
    }

    /**
     * Sets the gate. False if the id is empty, or a gate is already set
     * (a shift covers one gate; to change it, a new shift is planned).
     */
    public Boolean assignGate(String gateId) {
        if (isBlank(gateId) || this.gateId != null) {
            return false;
        }
        this.gateId = gateId.trim();
        return true;
    }

    /** Moves the shift to new times. Goes back to PENDING if times changed. */
    public Boolean reschedule(LocalDateTime start, LocalDateTime end) {
        if (!isValidTimeRange(start, end)) {
            return false;
        }
        boolean changed = !start.equals(getStartTime()) || !end.equals(getEndTime());
        this.startTime = start.toString();
        this.endTime = end.toString();
        if (changed) {
            status = PENDING;
        }
        return true;
    }

    /** Gives the shift to another person, who must accept it (PENDING). */
    public Boolean reassignStaff(String staffId) {
        if (isBlank(staffId) || staffId.trim().equals(this.staffId)) {
            return false;
        }
        this.staffId = staffId.trim();
        status = PENDING;
        return true;
    }

    /**
     * True if this shift and [start, end) share any time.
     * Touching shifts (one ends 17:00, next starts 17:00) do NOT overlap.
     */
    public Boolean overlaps(LocalDateTime start, LocalDateTime end) {
        if (!isValidTimeRange(start, end) || !hasValidTimes()) {
            return false;
        }
        return getStartTime().isBefore(end) && start.isBefore(getEndTime());
    }

    /** True if this shift is at the given gate at the given moment. */
    public Boolean covers(String gateId, LocalDateTime at) {
        if (isBlank(gateId) || at == null || this.gateId == null || !hasValidTimes()) {
            return false;
        }
        return this.gateId.equals(gateId.trim())
                && !at.isBefore(getStartTime())
                && !at.isAfter(getEndTime());
    }

    // ===================== Helpers =====================

    /** Shift length in hours (used by StaffShiftScheduler for workload). */
    public double getDurationHours() {
        if (!hasValidTimes()) {
            return 0;
        }
        return java.time.Duration.between(getStartTime(), getEndTime()).toMinutes() / 60.0;
    }

    public boolean isAccepted() {
        return ACCEPTED.equals(status);
    }

    private boolean hasValidTimes() {
        try {
            return isValidTimeRange(getStartTime(), getEndTime());
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private static boolean isValidTimeRange(LocalDateTime start, LocalDateTime end) {
        return start != null && end != null && start.isBefore(end);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // ===================== Getters =====================

    public String getShiftId() { return shiftId; }
    public String getStaffId() { return staffId; }
    public String getEventId() { return eventId; }
    public String getGateId() { return gateId; }
    public String getStatus() { return status; }

    /** Start as LocalDateTime (null if missing). */
    public LocalDateTime getStartTime() {
        return startTime == null ? null : LocalDateTime.parse(startTime);
    }

    /** End as LocalDateTime (null if missing). */
    public LocalDateTime getEndTime() {
        return endTime == null ? null : LocalDateTime.parse(endTime);
    }

    @Override
    public String toString() {
        return shiftId + " | staff " + staffId + " | event " + eventId
                + " | gate " + (gateId == null ? "none" : gateId)
                + " | " + startTime + " -> " + endTime + " | " + status;
    }
}
