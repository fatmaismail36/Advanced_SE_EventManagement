/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.checkin;

/**
 *
 * @author zeina
 */

import eventmangementsystem.event.EventManager;
import eventmangementsystem.model.CheckInRecord;
import eventmangementsystem.model.EventZone;
import eventmangementsystem.staff.StaffShiftScheduler;
import eventmangementsystem.staff.ZoneAccessManager;
import eventmangementsystem.util.KeyValuePair;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;

import java.util.ArrayList;
import java.util.Objects;

public class OfflineReconciliationProcess
        extends TicketCheckInProcess {

    private final CheckInManager checkInManager;

    public OfflineReconciliationProcess(
            TicketValidator ticketValidator,
            ZonePermissionValidator zonePermissionValidator,
            CheckInManager checkInManager) {

        super(
                ticketValidator,
                zonePermissionValidator);

        this.checkInManager = Objects.requireNonNull(
                checkInManager,
                "CheckInManager is required");
    }

    // Server-side services, connected once by the server
    // (null = not connected: every record stays unresolved)
    private volatile StaffShiftScheduler staffShiftScheduler;
    private volatile EventManager eventManager;
    private volatile ZoneAccessManager zoneAccessManager;
    private volatile IssuedTicketDirectory issuedTickets;
    private volatile IssuedCacheRegistry issuedCaches;

    // Not a remote operation: only the server calls it.
    public final void connectReconciliationServices(
            StaffShiftScheduler staffShiftScheduler,
            EventManager eventManager,
            ZoneAccessManager zoneAccessManager,
            IssuedTicketDirectory issuedTickets,
            IssuedCacheRegistry issuedCaches) {

        this.staffShiftScheduler = Objects.requireNonNull(staffShiftScheduler);
        this.eventManager = Objects.requireNonNull(eventManager);
        this.zoneAccessManager = Objects.requireNonNull(zoneAccessManager);
        this.issuedTickets = Objects.requireNonNull(issuedTickets);
        this.issuedCaches = Objects.requireNonNull(issuedCaches);
    }

    // Reconciliation-specific rejection status
    @Override
    protected String getRejectionStatus(
            ArrayList<KeyValuePair<String, String>> details) {

        return "REJECTED_ON_SYNC";
    }

    // Preliminary scan timestamp integrity verification
    private boolean verifyScanTimeIntegrity(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        String scanTimeValue =
                getValue(scanDetails, "scanTime");

        String receivedAtValue =
                getValue(scanDetails, "receivedAt");

        String cacheGeneratedAtValue =
                getValue(scanDetails, "cacheGeneratedAt");

        String deviceSequenceValue =
                getValue(scanDetails, "deviceSequence");

        if (!isValidValue(scanTimeValue)
                || !isValidValue(receivedAtValue)
                || !isValidValue(cacheGeneratedAtValue)
                || !isValidValue(deviceSequenceValue)) {

            return false;
        }

        try {

            Instant scanTime =
                    Instant.parse(scanTimeValue);

            Instant receivedAt =
                    Instant.parse(receivedAtValue);

            Instant cacheGeneratedAt =
                    Instant.parse(cacheGeneratedAtValue);

            int deviceSequence =
                    Integer.parseInt(deviceSequenceValue);

            // Sequence must be positive
            if (deviceSequence <= 0) {

                return false;
            }

            // Server receive time cannot be in the future
            if (receivedAt.isAfter(Instant.now())) {

                return false;
            }

            // Scan cannot occur after server reception
            if (scanTime.isAfter(receivedAt)) {

                return false;
            }

            // Scan cannot occur before cache generation
            if (scanTime.isBefore(cacheGeneratedAt)) {

                return false;
            }

            /*
             * Remaining integrity checks after merging:
             *
             * 1. Verify that the cache was actually
             *    issued by the trusted server.
             *
             * 2. Retrieve its authoritative expiration.
             *
             * 3. Verify scan time against the cache window.
             *
             * 4. Verify scan time against the staff shift.
             *
             * 5. Verify device sequence consistency
             *    against previous synchronized scans.
             */

            return true;

        } catch (DateTimeParseException
                | NumberFormatException e) {

            return false;
        }
    }

    // Step 2: Verify historical staff access
    @Override
    protected boolean verifyStaffAccess(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        String recordId =
                getValue(scanDetails, "recordId");

        String sessionId =
                getValue(scanDetails, "sessionId");

        String deviceId =
                getValue(scanDetails, "deviceId");

        String staffId =
                getValue(scanDetails, "staffId");

        String eventId =
                getValue(scanDetails, "eventId");

        String gateId =
                getValue(scanDetails, "gateId");

        if (!isValidValue(recordId)
                || !isValidValue(sessionId)
                || !isValidValue(deviceId)
                || !isValidValue(staffId)
                || !isValidValue(eventId)
                || !isValidValue(gateId)) {

            return false;
        }

        String offlineOutcome =
                getValue(scanDetails, "offlineOutcome");

        // A rejected offline scan must never become
        // an accepted attendance record.
        if (!"PROVISIONAL".equals(offlineOutcome)) {

            return false;
        }

        // Preliminary timestamp consistency checks
        if (!verifyScanTimeIntegrity(scanDetails)) {

            // The template returns CONFLICT; the authenticated facade
            // persists the decision before acknowledging the client.
            throw new ScanIntegrityException();
        }

        StaffShiftScheduler scheduler = staffShiftScheduler;
        EventManager events = eventManager;
        IssuedCacheRegistry registry = issuedCaches;

        if (scheduler == null || events == null || registry == null) {

            throw new IllegalStateException(
                    "Historical staff validation is not integrated");
        }

        // 1 + 2. The session and the staff identity were already
        // checked by CheckInRemoteFacade.requireAuthorizedSession
        // (valid session, same staffId, SYNC_OFFLINE_SCANS, event team).

        // 3. Devices are not registered per staff member in this
        // system; the scan is bound to its device through the
        // record fingerprint, and to the staff member through the
        // issued cache below.

        Instant scanTime = Instant.parse(
                getValue(scanDetails, "scanTime"));

        Instant cacheGeneratedAt = Instant.parse(
                getValue(scanDetails, "cacheGeneratedAt"));

        // 4. The cache must have been issued by this server to this
        // staff member for this event, and still valid at scan time
        Instant cacheExpiresAt = registry.getExpiry(
                eventId, staffId, cacheGeneratedAt);

        if (cacheExpiresAt == null
                || !scanTime.isBefore(cacheExpiresAt)) {

            return false;
        }

        // 5. An ACCEPTED shift at this gate at the ORIGINAL scan time
        LocalDateTime localScanTime = LocalDateTime.ofInstant(
                scanTime, ZoneId.of(events.getDefaultTimezone()));

        return Boolean.TRUE.equals(
                scheduler.verifyStaffAssignment(
                        staffId, eventId, gateId, localScanTime));
    }

    // Step 3: Validate the ticket at its original scan time
    @Override
    protected ArrayList<KeyValuePair<String, String>>
            validateTicket(
                    ArrayList<KeyValuePair<String, String>>
                            scanDetails) {

        ArrayList<KeyValuePair<String, String>> result =
                new ArrayList<>();

        String qrPayload =
                getValue(scanDetails, "qrPayload");

        if (!ticketValidator.verifyQRPayloadFormat(
                qrPayload)) {

            rejectScan(
                    result,
                    "INVALID_QR_PAYLOAD");

            return result;
        }

        String ticketId =
                ticketValidator.extractTicketId(qrPayload);

        if (!isValidValue(ticketId)) {

            rejectScan(
                    result,
                    "INVALID_QR_STRUCTURE");

            return result;
        }

        IssuedTicketDirectory directory = issuedTickets;
        EventManager events = eventManager;

        if (directory == null || events == null) {

            throw new IllegalStateException(
                    "Historical ticket validation is not integrated");
        }

        String eventId = getValue(scanDetails, "eventId");

        // Same rules as online check-in, using the CURRENT booking
        // and ticket state: a ticket cancelled or revoked since the
        // offline scan is rejected (no status history is stored).
        // The event may have finished before synchronization.
        IssuedTicketDirectory.IssuedTicket issued =
                directory.findTicket(ticketId);

        String reason = IssuedTicketDirectory.rejectionReason(
                issued, qrPayload, eventId,
                events.getEventDetails(eventId), true);

        if (reason != null) {

            rejectScan(result, reason);

            return result;
        }

        // An earlier admission is NOT rejected here: recordCheckIn
        // decides between a legitimate retry and a conflict.
        putValue(result, "ticketId", ticketId);
        putValue(result, "ticketTypeId",
                issued.getTicket().getTicketTypeId());
        putValue(result, "valid", "true");

        return result;
    }

    // Step 4: Validate authoritative zone access
    @Override
    protected boolean validateZoneAccess(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        String ticketTypeId =
                getValue(scanDetails, "ticketTypeId");

        String eventId =
                getValue(scanDetails, "eventId");

        String zoneId =
                getValue(scanDetails, "zoneId");

        if (!isValidValue(ticketTypeId)
                || !isValidValue(eventId)) {

            return false;
        }

        if (zoneId != null && zoneId.isBlank()) {

            return false;
        }

        ZoneAccessManager zones = zoneAccessManager;

        if (zones == null) {

            throw new IllegalStateException(
                    "Authoritative zone validation is not integrated");
        }

        // Same rule as online check-in
        if (zoneId == null) {

            return zones.getEventZoneGrants(eventId).isEmpty();
        }

        EventZone zone = zones.getZoneDetails(zoneId);

        if (zone == null || !eventId.equals(zone.getEventId())) {

            return false;
        }

        return zones.isZoneAllowed(ticketTypeId, zoneId);
    }

    // Build a conflict result
    private ArrayList<KeyValuePair<String, String>>
            createConflictResult(
                    String recordId,
                    String ticketId,
                    String reason) {

        ArrayList<KeyValuePair<String, String>> result =
                new ArrayList<>();

        putValue(result, "valid", "false");

        putValue(
                result,
                "checkInStatus",
                "CONFLICT");

        putValue(
                result,
                "recordId",
                recordId);

        putValue(
                result,
                "ticketId",
                ticketId);

        putValue(
                result,
                "rejectionReason",
                reason);

        return result;
    }

    // Step 5: Finalise an offline provisional check-in
    @Override
    protected ArrayList<KeyValuePair<String, String>>
            recordCheckIn(
                    ArrayList<KeyValuePair<String, String>>
                            scanDetails) {

        String recordId =
                getValue(scanDetails, "recordId");

        String ticketId =
                getValue(scanDetails, "ticketId");

        String eventId =
                getValue(scanDetails, "eventId");

        String gateId =
                getValue(scanDetails, "gateId");

        String zoneId =
                getValue(scanDetails, "zoneId");

        String staffId =
                getValue(scanDetails, "staffId");

        String scanTimeValue =
                getValue(scanDetails, "scanTime");

        ArrayList<KeyValuePair<String, String>> result =
                new ArrayList<>();

        copyField(scanDetails, result, "recordId");

        copyField(scanDetails, result, "ticketId");

        // Required record information
        if (!isValidValue(recordId)
                || !isValidValue(ticketId)
                || !isValidValue(eventId)
                || !isValidValue(gateId)
                || !isValidValue(staffId)
                || !isValidValue(scanTimeValue)) {

            rejectScan(
                    result,
                    "INCOMPLETE_RECONCILIATION_INFORMATION");

            return result;
        }

        // Only provisional records may be reconciled
        if (!"PROVISIONAL".equals(
                getValue(scanDetails, "offlineOutcome"))) {

            rejectScan(
                    result,
                    "NOT_A_PROVISIONAL_RECORD");

            return result;
        }

        if (!verifyScanTimeIntegrity(scanDetails)) {

            return createConflictResult(
                    recordId,
                    ticketId,
                    "INVALID_SCAN_TIME_INTEGRITY");
        }

        Instant originalScanTime =
                Instant.parse(scanTimeValue);

        LocalDateTime originalCheckInTime =
                LocalDateTime.ofInstant(
                        originalScanTime,
                        ZoneOffset.UTC);

        /*
         * Preserve the original record ID and scan time.
         * Do not create a new online attendance identity.
         */
        CheckInRecord provisionalRecord =
                new CheckInRecord(
                        recordId,
                        ticketId,
                        eventId,
                        gateId,
                        zoneId,
                        staffId,
                        originalCheckInTime,
                        "OFFLINE");

        // The submitted identity is a claim; do not record a different ticket.
        String submittedTicketId = getValue(scanDetails, "submittedTicketId");
        if (submittedTicketId != null && !ticketId.equals(submittedTicketId)) {
            markFailed(result, "TICKET_ID_MISMATCH");
            return result;
        }
        String fingerprint = getValue(scanDetails, "scanFingerprint");

        // The manager owns the first final decision and its timestamp.
        synchronized (checkInManager) {
            checkInManager.finaliseProvisionalCheckIn(provisionalRecord, fingerprint);
            CheckInManager.ReconciliationDecision decision =
                    checkInManager.getStoredReconciliationDecision(provisionalRecord, fingerprint);
            if (decision == null) {
                markFailed(result, "RECONCILIATION_OUTCOME_UNKNOWN");
                return result;
            }
            putValue(result, "valid", Boolean.toString("CONFIRMED".equals(decision.status())));
            putValue(result, "checkInStatus", decision.status());
            putValue(result, "recordId", decision.recordId());
            putValue(result, "ticketId", decision.ticketId());
            putValue(result, "checkInTime", decision.checkInTime().toInstant(ZoneOffset.UTC).toString());
            putValue(result, "reconciledAt", decision.reconciledAt().toInstant(ZoneOffset.UTC).toString());
            if (decision.reason() != null) {
                putValue(result, "rejectionReason", decision.reason());
            }
            return result;
        }
    }

    // Step 6: Central audit logging
    @Override
    protected void logScanAttempt(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        ArrayList<KeyValuePair<String, String>> auditEntry =
                new ArrayList<>();

        copyField(scanDetails, auditEntry, "requestId");

        copyField(scanDetails, auditEntry, "recordId");

        copyField(scanDetails, auditEntry, "ticketId");

        copyField(scanDetails, auditEntry, "eventId");

        copyField(scanDetails, auditEntry, "gateId");

        copyField(scanDetails, auditEntry, "zoneId");

        copyField(scanDetails, auditEntry, "staffId");

        copyField(scanDetails, auditEntry, "deviceId");

        copyField(scanDetails, auditEntry, "deviceSequence");

        copyField(scanDetails, auditEntry, "scanTime");

        copyField(scanDetails, auditEntry, "receivedAt");

        copyField(scanDetails, auditEntry, "reconciledAt");

        copyField(scanDetails, auditEntry, "checkInStatus");

        copyField(scanDetails, auditEntry, "rejectionReason");

        putValue(
                auditEntry,
                "checkInMode",
                "OFFLINE_RECONCILIATION");

        putValue(
                auditEntry,
                "loggedAt",
                Instant.now().toString());

        // Store through the central AuditLogService.
        // scanTime is the original device scan time, so the
        // time-based detection rules use it, not the sync time.
        storeScanOutcome(scanDetails, auditEntry);
    }

    /*
     * evaluateSuspiciousActivity() is inherited
     * from TicketCheckInProcess.
     *
     * It runs the server-side Chain of Responsibility
     * (SuspiciousActivityDetector) on the stored scan.
     */
}
