
package eventmangementsystem.model;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 *
 * @author zeina
 */
public class CheckInRecord {

    private String recordId;
    private String ticketId;
    private String eventId;
    private String gateId;
    private String zoneId;
    private String staffId;

    private LocalDateTime checkInTime;
    private LocalDateTime reconciledAt;

    private String checkInMode;
    private String recordStatus;

    public CheckInRecord(
            String recordId,
            String ticketId,
            String eventId,
            String gateId,
            String zoneId,
            String staffId,
            LocalDateTime checkInTime,
            String checkInMode) {

        if (!"ONLINE".equals(checkInMode)
                && !"OFFLINE".equals(checkInMode)) {
            throw new IllegalArgumentException(
                    "Invalid check-in mode");
        }

        this.recordId = recordId;
        this.ticketId = ticketId;
        this.eventId = eventId;
        this.gateId = gateId;
        this.zoneId = zoneId;
        this.staffId = staffId;
        this.checkInTime = checkInTime;
        this.checkInMode = checkInMode;
        this.reconciledAt = null;

        if ("ONLINE".equals(checkInMode)) {
            this.recordStatus = "CONFIRMED";
        } else {
            this.recordStatus = "PROVISIONAL";
        }
    }

    // Restore a confirmed record without generating a new timestamp.
    public static CheckInRecord restoreConfirmed(
            String recordId,
            String ticketId,
            String eventId,
            String gateId,
            String zoneId,
            String staffId,
            LocalDateTime checkInTime,
            String checkInMode,
            LocalDateTime reconciledAt) {

        if (checkInTime == null
                || ("OFFLINE".equals(checkInMode)
                    && reconciledAt == null)
                || ("ONLINE".equals(checkInMode)
                    && reconciledAt != null)) {

            throw new IllegalArgumentException(
                    "Invalid confirmed record timestamps");
        }

        CheckInRecord record = new CheckInRecord(
                recordId, ticketId, eventId,
                gateId, zoneId, staffId,
                checkInTime, checkInMode);

        record.recordStatus = "CONFIRMED";
        record.reconciledAt = reconciledAt;

        return record;
    }

    public boolean isProvisional() {
        return "PROVISIONAL".equals(recordStatus);
    }

    public boolean confirm() {
        if (!isProvisional()) {
            return false;
        }

        recordStatus = "CONFIRMED";
        reconciledAt = LocalDateTime.now(ZoneOffset.UTC);

        return true;
    }

    public void markConflict(String reason) {
        if (!isProvisional()) {
            throw new IllegalStateException(
                    "Only provisional records can be rejected");
        }

        recordStatus = "CONFLICT";
        reconciledAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public String getRecordId() {
        return recordId;
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getEventId() {
        return eventId;
    }

    public String getGateId() {
        return gateId;
    }

    public String getZoneId() {
        return zoneId;
    }

    public String getStaffId() {
        return staffId;
    }

    public LocalDateTime getCheckInTime() {
        return checkInTime;
    }

    public LocalDateTime getReconciledAt() {
        return reconciledAt;
    }

    public String getCheckInMode() {
        return checkInMode;
    }

    public String getRecordStatus() {
        return recordStatus;
    }
}
