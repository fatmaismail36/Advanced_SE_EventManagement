/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi;

/**
 *
 * @author zeina
 */

import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.auth.AuthorizationService;
import eventmangementsystem.checkin.IssuedCacheRegistry;
import eventmangementsystem.checkin.IssuedTicketDirectory;
import eventmangementsystem.model.Event;
import eventmangementsystem.model.EventZone;
import eventmangementsystem.model.StaffShift;
import eventmangementsystem.model.Ticket;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.staff.EntranceStaffManager;
import eventmangementsystem.staff.StaffShiftScheduler;
import eventmangementsystem.staff.ZoneAccessManager;
import eventmangementsystem.checkin.CheckInManager;
import eventmangementsystem.checkin.SuspiciousActivityDetector;
import eventmangementsystem.model.CheckInRecord;
import eventmangementsystem.checkin.TicketCheckInProcess;
import eventmangementsystem.checkin.OnlineCheckInProcess;
import eventmangementsystem.checkin.OfflineReconciliationProcess;
import eventmangementsystem.checkin.TicketValidator;
import eventmangementsystem.checkin.ZonePermissionValidator;

import eventmangementsystem.rmi.interfaces.RemoteCheckInService;

import eventmangementsystem.rmi.dto.ScanRequestDTO;
import eventmangementsystem.rmi.dto.ScanResultDTO;
import eventmangementsystem.rmi.dto.OfflineCheckInRecordDTO;
import eventmangementsystem.rmi.dto.OfflineCheckInBatchDTO;
import eventmangementsystem.rmi.dto.SynchronizationResultDTO;
import eventmangementsystem.rmi.dto.ValidationCacheDTO;
import eventmangementsystem.rmi.dto.CachedTicketDTO;
import eventmangementsystem.rmi.dto.CachedStaffAssignmentDTO;

import eventmangementsystem.util.KeyValuePair;

import java.rmi.RemoteException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.time.Duration;
import java.time.format.DateTimeParseException;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CheckInRemoteFacade
        implements RemoteCheckInService {

    private final CheckInManager checkInManager;

    private final OnlineCheckInProcess serverCheckInProcess;

    private final TicketCheckInProcess reconciliationProcess;

    private final TicketValidator ticketValidator;

    private final ZonePermissionValidator
            zonePermissionValidator;

    private final int cacheValidityMinutes;

    // Nany's sessions and permissions, and the event team list
    // (null until the server connects them: every remote call is
    // then refused)
    private volatile AuthorizationService authorizationService;
    private volatile EntranceStaffManager entranceStaffManager;

    // Data sources for the validation cache and staff screens
    private volatile StaffShiftScheduler staffShiftScheduler;
    private volatile EventManager eventManager;
    private volatile ZoneAccessManager zoneAccessManager;
    private volatile IssuedTicketDirectory issuedTickets;
    private volatile IssuedCacheRegistry issuedCaches;
    private volatile AuditLogService auditLogService;

    // Marker sent in place of an RSA key: QR codes are HMAC-signed
    // on the server, so devices verify the cached payload hash
    private static final String PAYLOAD_HASH_VERIFICATION =
            "SERVER_HMAC_SIGNED_PAYLOAD_SHA256";

    // Most recent scans returned to a staff screen
    private static final int MAX_RECENT_SCANS = 200;

    public CheckInRemoteFacade(
            CheckInManager checkInManager,
            TicketValidator ticketValidator,
            ZonePermissionValidator zonePermissionValidator) {

        this(
                checkInManager,
                ticketValidator,
                zonePermissionValidator,
                60);
    }

    public CheckInRemoteFacade(
            CheckInManager checkInManager,
            TicketValidator ticketValidator,
            ZonePermissionValidator zonePermissionValidator,
            int cacheValidityMinutes) {

        if (cacheValidityMinutes <= 0) {

            throw new IllegalArgumentException(
                    "Cache validity must be positive");
        }

        this.checkInManager = Objects.requireNonNull(
                checkInManager,
                "CheckInManager is required");

        this.ticketValidator = Objects.requireNonNull(
                ticketValidator,
                "TicketValidator is required");

        this.zonePermissionValidator =
                Objects.requireNonNull(
                        zonePermissionValidator,
                        "ZonePermissionValidator is required");

        this.cacheValidityMinutes =
                cacheValidityMinutes;

        // Both processes share the same attendance manager
        this.serverCheckInProcess =
                new OnlineCheckInProcess(
                        ticketValidator,
                        zonePermissionValidator,
                        checkInManager);

        this.reconciliationProcess =
                new OfflineReconciliationProcess(
                        ticketValidator,
                        zonePermissionValidator,
                        checkInManager);
    }

    // Connect both server-side processes to the shared audit
    // log and Chain of Responsibility detector. Not a remote
    // operation: only EventManagementServer calls it.
    public void connectAuditServices(
            AuditLogService auditLogService,
            SuspiciousActivityDetector suspiciousActivityDetector) {

        serverCheckInProcess.connectAuditServices(
                auditLogService,
                suspiciousActivityDetector);

        reconciliationProcess.connectAuditServices(
                auditLogService,
                suspiciousActivityDetector);

        this.auditLogService = auditLogService;
    }

    // Connect authorization and the services online check-in needs.
    // Not a remote operation: only EventManagementServer calls it.
    public void connectOnlineServices(
            AuthorizationService authorizationService,
            EntranceStaffManager entranceStaffManager,
            StaffShiftScheduler staffShiftScheduler,
            EventManager eventManager,
            ZoneAccessManager zoneAccessManager,
            IssuedTicketDirectory issuedTickets,
            IssuedCacheRegistry issuedCaches) {

        serverCheckInProcess.connectOnlineServices(
                authorizationService,
                staffShiftScheduler,
                eventManager,
                zoneAccessManager,
                issuedTickets);

        ((OfflineReconciliationProcess) reconciliationProcess)
                .connectReconciliationServices(
                        staffShiftScheduler,
                        eventManager,
                        zoneAccessManager,
                        issuedTickets,
                        issuedCaches);

        this.staffShiftScheduler = staffShiftScheduler;
        this.eventManager = eventManager;
        this.zoneAccessManager = zoneAccessManager;
        this.issuedTickets = issuedTickets;
        this.issuedCaches = Objects.requireNonNull(issuedCaches);

        this.entranceStaffManager =
                Objects.requireNonNull(entranceStaffManager);

        // Set last: remote calls are accepted only from here on
        this.authorizationService =
                Objects.requireNonNull(authorizationService);
    }

    // Validate a required string value
    private boolean isValidValue(String value) {

        return value != null && !value.isBlank();
    }

    // Retrieve a value from key-value pairs
    private String getValue(
            ArrayList<KeyValuePair<String, String>> details,
            String key) {

        if (details == null || key == null) {

            return null;
        }

        for (KeyValuePair<String, String> entry
                : details) {

            if (entry != null
                    && key.equals(entry.getKey())) {

                return entry.getValue();
            }
        }

        return null;
    }

    // Add or replace a key-value field
    private void putValue(
            ArrayList<KeyValuePair<String, String>> details,
            String key,
            String value) {

        for (int i = 0; i < details.size(); i++) {

            KeyValuePair<String, String> entry =
                    details.get(i);

            if (entry != null
                    && key.equals(entry.getKey())) {

                details.set(
                        i,
                        new KeyValuePair<>(key, value));

                return;
            }
        }

        details.add(
                new KeyValuePair<>(key, value));
    }

    // Convert an Instant into a transferable string
    private String formatInstant(Instant value) {

        return value != null
                ? value.toString()
                : null;
    }

    // Convert a timestamp string back into an Instant
    private Instant parseInstant(String value) {

        if (!isValidValue(value)) {

            return null;
        }

        return Instant.parse(value);
    }

    // Create a failed operation result
    private ScanResultDTO createFailedResult(
            String requestId,
            String recordId,
            String ticketId,
            String reason) {

        ScanResultDTO result = new ScanResultDTO();

        result.setRequestId(requestId);

        result.setRecordId(recordId);

        result.setTicketId(ticketId);

        result.setValid(false);

        result.setCheckInStatus("FAILED");

        result.setRejectionReason(reason);

        return result;
    }

    // Preliminary validation of online request structure
    private boolean isValidRequest(
            ScanRequestDTO request) {

        if (request == null) {

            return false;
        }

        if (!isValidValue(request.getRequestId())
                || !isValidValue(request.getSessionId())
                || !isValidValue(request.getQrPayload())
                || !isValidValue(request.getEventId())
                || !isValidValue(request.getGateId())
                || !isValidValue(request.getStaffId())
                || request.getScanTime() == null) {

            return false;
        }

        String zoneId = request.getZoneId();

        return zoneId == null || !zoneId.isBlank();
    }

    // Preliminary validation of synchronization batch
    private boolean isValidBatch(
            OfflineCheckInBatchDTO batch) {

        if (batch == null) {

            return false;
        }

        if (!isValidValue(batch.getBatchId())
                || !isValidValue(batch.getSessionId())
                || !isValidValue(batch.getEventId())
                || !isValidValue(batch.getDeviceId())
                || !isValidValue(batch.getStaffId())
                || batch.getCacheGeneratedAt() == null
                || batch.getSentAt() == null) {

            return false;
        }

        if (batch.getRecords() == null
                || batch.getRecords().isEmpty()) {

            return false;
        }

        ArrayList<String> recordIds =
                new ArrayList<>();

        for (OfflineCheckInRecordDTO record
                : batch.getRecords()) {

            if (record == null
                    || !isValidValue(record.getRecordId())) {

                return false;
            }

            // Every record in the batch must be unique
            if (recordIds.contains(record.getRecordId())) {

                return false;
            }

            recordIds.add(record.getRecordId());

            // All records must belong to the batch staff member
            if (!batch.getStaffId().equals(
                    record.getStaffId())) {

                return false;
            }
        }

        return true;
    }

    // Authenticate and authorize the remote operation
    private void requireAuthorizedSession(
            String sessionId,
            String eventId,
            String staffId,
            String deviceId,
            String permission)
            throws RemoteException {

        AuthorizationService auth = authorizationService;
        EntranceStaffManager team = entranceStaffManager;

        // Never expose remote operations before
        // authentication and authorization are connected.
        if (auth == null || team == null) {

            throw new RemoteException(
                    "Remote authorization is not integrated");
        }

        // 1 + 2. A valid session, resolved to its user
        if (!isValidValue(sessionId)
                || !Boolean.TRUE.equals(
                        auth.validateSession(sessionId))) {

            throw new RemoteException(
                    "Session is not valid. Please sign in again.");
        }

        String userId = auth.getSessionUser(sessionId);

        // 4. The supplied staff identity must be the signed-in user
        if (!isValidValue(userId)
                || (staffId != null && !userId.equals(staffId))) {

            throw new RemoteException("Access denied.");
        }

        // 3. Entrance staff permission (denials are audited)
        if (!Boolean.TRUE.equals(
                auth.authorize(userId, permission))) {

            throw new RemoteException("Access denied.");
        }

        // 5. Must be on this event's entrance team
        if (!isValidValue(eventId)
                || !team.isStaffRegistered(eventId, userId)) {

            throw new RemoteException(
                    "Access denied: not assigned to this event.");
        }

        // 6. Device authorization is checked by the offline
        // reconciliation process, which is not integrated yet.

    }

    // Remote operation 1: process an online check-in
    @Override
    public ScanResultDTO processCheckIn(
            ScanRequestDTO request)
            throws RemoteException {

        if (!isValidRequest(request)) {

            String requestId = request != null
                    ? request.getRequestId()
                    : null;

            return createFailedResult(
                    requestId,
                    null,
                    null,
                    "INVALID_SCAN_REQUEST");
        }

        // Must succeed before processing an admission
        requireAuthorizedSession(
                request.getSessionId(),
                request.getEventId(),
                request.getStaffId(),
                null,
                "SCAN_TICKETS");

        try {

            ArrayList<KeyValuePair<String, String>>
                    scanDetails =
                    toScanDetails(request);

            // Execute the inherited Template Method
            ArrayList<KeyValuePair<String, String>>
                    outcome =
                    serverCheckInProcess.executeCheckIn(
                            scanDetails);

            // Convert internal outcome into remote DTO
            return toScanResult(
                    request.getRequestId(),
                    outcome);

        } catch (RuntimeException e) {

            return createFailedResult(
                    request.getRequestId(),
                    null,
                    null,
                    "CHECK_IN_OUTCOME_UNKNOWN");
        }
    }

    // Convert an online request into internal scan data
    private ArrayList<KeyValuePair<String, String>>
            toScanDetails(ScanRequestDTO request) {

        ArrayList<KeyValuePair<String, String>> details =
                new ArrayList<>();

        putValue(details,
                "requestId",
                request.getRequestId());

        putValue(details,
                "sessionId",
                request.getSessionId());

        putValue(details,
                "qrPayload",
                request.getQrPayload());

        putValue(details,
                "eventId",
                request.getEventId());

        putValue(details,
                "gateId",
                request.getGateId());

        putValue(details,
                "zoneId",
                request.getZoneId());

        putValue(details,
                "staffId",
                request.getStaffId());

        putValue(details,
                "scanTime",
                formatInstant(request.getScanTime()));

        // Trusted server timestamp for online validation
        putValue(details,
                "serverTime",
                Instant.now().toString());

        putValue(details,
                "checkInMode",
                "ONLINE");

        return details;
    }

    // Remote operation 2: synchronize offline records
    @Override
    public SynchronizationResultDTO
            synchronizeOfflineRecords(
                    OfflineCheckInBatchDTO batch)
            throws RemoteException {

        // Capture reception time on the server
        Instant receivedAt = Instant.now();

        if (!isValidBatch(batch)) {

            throw new RemoteException(
                    "Invalid offline synchronization batch");
        }

        // Authorize the staff, event and device
        requireAuthorizedSession(
                batch.getSessionId(),
                batch.getEventId(),
                batch.getStaffId(),
                batch.getDeviceId(),
                "SYNC_OFFLINE_SCANS");

        ArrayList<
                ArrayList<KeyValuePair<String, String>>>
                outcomes = new ArrayList<>();

        // Process each original offline scan
        for (OfflineCheckInRecordDTO record
                : batch.getRecords()) {

            ArrayList<KeyValuePair<String, String>>
                    outcome;

            try {

                outcome = reconcileAuthenticatedRecord(record, batch, receivedAt);

            } catch (RuntimeException e) {

                // Failure of one scan must not lose
                // the other records in the batch.
                outcome = new ArrayList<>();

                putValue(outcome, "valid", "false");

                putValue(outcome,
                        "checkInStatus",
                        "FAILED");

                putValue(outcome,
                        "rejectionReason",
                        "RECONCILIATION_OUTCOME_UNKNOWN");
            }

            // Preserve the original submitted record identity
            putValue(outcome,
                    "recordId",
                    record.getRecordId());

            outcomes.add(outcome);
        }

        return toSyncResult(
                batch,
                receivedAt,
                outcomes);
    }

    // A canonical fingerprint binds the original scan to its device and cache.
    // Session ID, batch ID, sentAt and receivedAt may change on a retry.
    private String fingerprint(String... fields) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String field : fields) {
                if (field == null) {
                    digest.update(ByteBuffer.allocate(4).putInt(-1).array());
                } else {
                    byte[] bytes = field.getBytes(StandardCharsets.UTF_8);
                    digest.update(ByteBuffer.allocate(4).putInt(bytes.length).array());
                    digest.update(bytes);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private ArrayList<KeyValuePair<String, String>> decisionToOutcome(
            CheckInManager.ReconciliationDecision decision) {
        ArrayList<KeyValuePair<String, String>> outcome = new ArrayList<>();
        putValue(outcome, "valid", Boolean.toString("CONFIRMED".equals(decision.status())));
        putValue(outcome, "checkInStatus", decision.status());
        putValue(outcome, "recordId", decision.recordId());
        // For a rejection this ID is a correlation field, not proof of authenticity.
        putValue(outcome, "ticketId", decision.ticketId());
        putValue(outcome, "checkInTime", decision.checkInTime().toInstant(ZoneOffset.UTC).toString());
        putValue(outcome, "reconciledAt", decision.reconciledAt().toInstant(ZoneOffset.UTC).toString());
        putValue(outcome, "rejectionReason", decision.reason());
        return outcome;
    }

    private ArrayList<KeyValuePair<String, String>> unresolved(String recordId, String reason) {
        ArrayList<KeyValuePair<String, String>> outcome = new ArrayList<>();
        putValue(outcome, "recordId", recordId);
        putValue(outcome, "valid", "false");
        putValue(outcome, "checkInStatus", "FAILED");
        putValue(outcome, "rejectionReason", reason);
        return outcome;
    }

    // Called only after requireAuthorizedSession succeeds for this staff/device/event.
    // Authentication is still deliberately blocked until teammates' services are wired.
    private ArrayList<KeyValuePair<String, String>> reconcileAuthenticatedRecord(
            OfflineCheckInRecordDTO record, OfflineCheckInBatchDTO batch, Instant receivedAt) {
        String recordId = record.getRecordId();
        // This queue currently contains provisional admissions, not rejected scan audits.
        // Do not acknowledge incomplete identities or offline-only audit records here.
        if (!"PROVISIONAL".equals(record.getOfflineOutcome())
                || !isValidValue(record.getTicketId()) || !isValidValue(record.getGateId())
                || !isValidValue(record.getQrPayload()) || record.getScanTime() == null
                || record.getDeviceSequence() <= 0
                || (record.getZoneId() != null && record.getZoneId().isBlank())) {
            return unresolved(recordId, "INCOMPLETE_OR_UNSUPPORTED_SCAN_IDENTITY");
        }
        CheckInRecord identity = new CheckInRecord(recordId, record.getTicketId(),
                batch.getEventId(), record.getGateId(), record.getZoneId(), record.getStaffId(),
                LocalDateTime.ofInstant(record.getScanTime(), ZoneOffset.UTC), "OFFLINE");
        String scanFingerprint = fingerprint("offline-v1", recordId, batch.getEventId(),
                batch.getDeviceId(), record.getStaffId(), record.getTicketId(), record.getGateId(),
                record.getZoneId(), record.getQrPayload(), formatInstant(record.getScanTime()),
                formatInstant(batch.getCacheGeneratedAt()), Integer.toString(record.getDeviceSequence()),
                record.getOfflineOutcome(), record.getRejectionReason());
        // Authenticated, identical retries return the first durable decision.
        // A changed fingerprint or domain identity raises an exception and stays retryable.
        CheckInManager.ReconciliationDecision prior =
                checkInManager.getStoredReconciliationDecision(identity, scanFingerprint);
        if (prior != null) return decisionToOutcome(prior);

        ArrayList<KeyValuePair<String, String>> details = toScanDetails(record, batch, receivedAt);
        putValue(details, "scanFingerprint", scanFingerprint);
        ArrayList<KeyValuePair<String, String>> outcome = reconciliationProcess.executeCheckIn(details);
        if (outcome == null) return unresolved(recordId, "MISSING_RECONCILIATION_RESULT");
        if (!recordId.equals(getValue(outcome, "recordId"))) {
            return unresolved(recordId, "RECORD_ID_MISMATCH");
        }
        String returnedTicketId = getValue(outcome, "ticketId");
        if (returnedTicketId != null && !identity.getTicketId().equals(returnedTicketId)) {
            return unresolved(recordId, "TICKET_ID_MISMATCH");
        }
        String status = getValue(outcome, "checkInStatus");
        String valid = getValue(outcome, "valid");
        if ("CONFIRMED".equals(status) && "true".equalsIgnoreCase(valid)) {
            // Confirmation must already have been inserted atomically by the manager.
            prior = checkInManager.getStoredReconciliationDecision(identity, scanFingerprint);
            return prior == null ? unresolved(recordId, "CONFIRMED_DECISION_UNAVAILABLE")
                    : decisionToOutcome(prior);
        }
        if (("CONFLICT".equals(status) || "REJECTED_ON_SYNC".equals(status))
                && "false".equalsIgnoreCase(valid)) {
            String reason = getValue(outcome, "rejectionReason");
            if (!isValidValue(reason)) return unresolved(recordId, "TERMINAL_REASON_UNAVAILABLE");
            // Persist before acknowledging. Concurrent requests return the first decision.
            return decisionToOutcome(checkInManager.recordTerminalReconciliationOutcome(
                    identity, status, reason, scanFingerprint));
        }
        return unresolved(recordId, "RECONCILIATION_NOT_FINAL");
    }

    // Convert an offline record and batch into scan data
    private ArrayList<KeyValuePair<String, String>>
            toScanDetails(
                    OfflineCheckInRecordDTO record,
                    OfflineCheckInBatchDTO batch,
                    Instant receivedAt) {

        ArrayList<KeyValuePair<String, String>> details =
                new ArrayList<>();

        putValue(details,
                "requestId",
                record.getRecordId());

        putValue(details,
                "recordId",
                record.getRecordId());

        putValue(details,
                "batchId",
                batch.getBatchId());

        putValue(details,
                "sessionId",
                batch.getSessionId());

        putValue(details,
                "eventId",
                batch.getEventId());

        putValue(details,
                "deviceId",
                batch.getDeviceId());

        putValue(details,
                "staffId",
                record.getStaffId());

        putValue(details,
                "gateId",
                record.getGateId());

        putValue(details,
                "zoneId",
                record.getZoneId());

        putValue(details,
                "qrPayload",
                record.getQrPayload());

        // Client claim, not authoritative ticket identity
        putValue(details,
                "submittedTicketId",
                record.getTicketId());

        putValue(details,
                "scanTime",
                formatInstant(record.getScanTime()));

        putValue(details,
                "cacheGeneratedAt",
                formatInstant(
                        batch.getCacheGeneratedAt()));

        putValue(details,
                "sentAt",
                formatInstant(batch.getSentAt()));

        // Server-generated receive timestamp
        putValue(details,
                "receivedAt",
                formatInstant(receivedAt));

        putValue(details,
                "deviceSequence",
                Integer.toString(
                        record.getDeviceSequence()));

        putValue(details,
                "offlineOutcome",
                record.getOfflineOutcome());

        putValue(details,
                "offlineRejectionReason",
                record.getRejectionReason());

        putValue(details,
                "checkInMode",
                "OFFLINE_RECONCILIATION");

        return details;
    }

    // Convert an internal result into ScanResultDTO
    private ScanResultDTO toScanResult(
            String requestId,
            ArrayList<KeyValuePair<String, String>> outcome) {

        if (outcome == null) {

            return createFailedResult(
                    requestId,
                    null,
                    null,
                    "MISSING_CHECK_IN_RESULT");
        }

        String recordId =
                getValue(outcome, "recordId");

        String ticketId =
                getValue(outcome, "ticketId");

        String status =
                getValue(outcome, "checkInStatus");

        String validValue =
                getValue(outcome, "valid");

        boolean valid =
                "true".equalsIgnoreCase(validValue);

        boolean successStatus =
                "CONFIRMED".equals(status)
                || "PROVISIONAL".equals(status);

        boolean failureStatus =
                "REJECTED".equals(status)
                || "REJECTED_ON_SYNC".equals(status)
                || "CONFLICT".equals(status)
                || "FAILED".equals(status);

        if (!(successStatus && valid)
                && !(failureStatus
                    && "false".equalsIgnoreCase(validValue))) {

            return createFailedResult(
                    requestId,
                    recordId,
                    ticketId,
                    "INVALID_CHECK_IN_RESULT");
        }

        try {

            Instant checkInTime =
                    parseInstant(
                            getValue(outcome, "checkInTime"));

            Instant reconciledAt =
                    parseInstant(
                            getValue(outcome, "reconciledAt"));

            // Successful admissions require complete data
            if (successStatus
                    && (!isValidValue(recordId)
                        || !isValidValue(ticketId)
                        || checkInTime == null)) {

                return createFailedResult(
                        requestId,
                        recordId,
                        ticketId,
                        "INCOMPLETE_ADMISSION_RESULT");
            }

            ScanResultDTO result =
                    new ScanResultDTO();

            result.setRequestId(requestId);

            result.setRecordId(recordId);

            result.setTicketId(ticketId);

            result.setValid(valid);

            result.setCheckInStatus(status);

            result.setRejectionReason(
                    getValue(outcome, "rejectionReason"));

            result.setCheckInTime(checkInTime);

            result.setReconciledAt(reconciledAt);

            return result;

        } catch (DateTimeParseException e) {

            return createFailedResult(
                    requestId,
                    recordId,
                    ticketId,
                    "INVALID_RESULT_TIMESTAMP");
        }
    }

    // Convert individual outcomes into a batch response
    private SynchronizationResultDTO toSyncResult(
            OfflineCheckInBatchDTO batch,
            Instant receivedAt,
            ArrayList<
                    ArrayList<KeyValuePair<String, String>>>
                    outcomes) {

        SynchronizationResultDTO result =
                new SynchronizationResultDTO();

        result.setBatchId(batch.getBatchId());

        result.setReceivedAt(receivedAt);

        ArrayList<ScanResultDTO> recordResults =
                new ArrayList<>();

        int successfulCount = 0;

        int rejectedCount = 0;

        int conflictCount = 0;

        for (int i = 0;
                i < batch.getRecords().size();
                i++) {

            OfflineCheckInRecordDTO originalRecord =
                    batch.getRecords().get(i);

            String recordId =
                    originalRecord.getRecordId();

            ArrayList<KeyValuePair<String, String>>
                    outcome =
                    i < outcomes.size()
                            ? outcomes.get(i)
                            : null;

            ScanResultDTO scanResult =
                    toScanResult(
                            recordId,
                            outcome);

            scanResult.setRecordId(recordId);

            String status =
                    scanResult.getCheckInStatus();

            // Never treat a provisional result as
            // successful server reconciliation.
            if ("PROVISIONAL".equals(status)) {

                scanResult = createFailedResult(
                        recordId,
                        recordId,
                        originalRecord.getTicketId(),
                        "UNRESOLVED_PROVISIONAL_RECORD");
            }

            // Verify ticket identity before acknowledging
            // a terminal synchronization outcome.
            String validatedTicketId =
                    scanResult.getTicketId();

            if (validatedTicketId != null
                    && !Objects.equals(
                            validatedTicketId,
                            originalRecord.getTicketId())) {

                scanResult = createFailedResult(
                        recordId,
                        recordId,
                        originalRecord.getTicketId(),
                        "TICKET_ID_MISMATCH");
            }

            status = scanResult.getCheckInStatus();

            /*
             * Echoing the submitted identity for a failed
             * result does not establish ticket authenticity.
             */
            if ("FAILED".equals(status)) {

                scanResult.setTicketId(
                        originalRecord.getTicketId());
            }

            // Missing terminal identity must remain retryable
            if (!"FAILED".equals(status)
                    && scanResult.getTicketId() == null) {

                scanResult = createFailedResult(
                        recordId,
                        recordId,
                        originalRecord.getTicketId(),
                        "TERMINAL_TICKET_ID_UNAVAILABLE");
            }

            status = scanResult.getCheckInStatus();

            if ("CONFIRMED".equals(status)
                    && scanResult.isValid()) {

                successfulCount++;

            } else if ("CONFLICT".equals(status)) {

                conflictCount++;

            } else if ("REJECTED".equals(status)
                    || "REJECTED_ON_SYNC".equals(status)) {

                scanResult.setCheckInStatus(
                        "REJECTED_ON_SYNC");

                rejectedCount++;
            }

            // FAILED results remain in the response
            // but are not counted as terminal rejections.
            recordResults.add(scanResult);
        }

        result.setSuccessfulCount(successfulCount);

        result.setRejectedCount(rejectedCount);

        result.setConflictCount(conflictCount);

        result.setRecordResults(recordResults);

        result.setCompletedAt(Instant.now());

        return result;
    }

    // Remote operation 3: download validation cache
    @Override
    public ValidationCacheDTO downloadValidationCache(
            String sessionId,
            String eventId)
            throws RemoteException {

        if (!isValidValue(sessionId)
                || !isValidValue(eventId)) {

            throw new RemoteException(
                    "Invalid validation cache request");
        }

        requireAuthorizedSession(
                sessionId,
                eventId,
                null,
                null,
                "SCAN_TICKETS");

        // 1. Staff ID from the authenticated session
        String staffId =
                authorizationService.getSessionUser(sessionId);

        Event event = eventManager.getEventDetails(eventId);

        if (event == null
                || !Event.PUBLISHED.equals(event.getStatus())) {

            throw new RemoteException(
                    "This event is not open for entry.");
        }

        ZoneId eventZone =
                ZoneId.of(eventManager.getDefaultTimezone());

        Instant validUntil = event.getEndDateTime()
                .atZone(eventZone).toInstant();

        // 2. Authoritative ticket records of this event
        ArrayList<CachedTicketDTO> tickets = new ArrayList<>();

        for (IssuedTicketDirectory.IssuedTicket issued
                : issuedTickets.findTicketsForEvent(eventId)) {

            Ticket ticket = issued.getTicket();

            if (!isValidValue(ticket.getTicketId())
                    || !isValidValue(ticket.getQrPayload())) {

                continue;
            }

            CachedTicketDTO cached = new CachedTicketDTO();

            cached.setTicketId(ticket.getTicketId());
            cached.setTicketTypeId(ticket.getTicketTypeId());

            // Only the hash leaves the server, never the payload
            cached.setQrPayloadHash(sha256(ticket.getQrPayload()));

            cached.setTicketStatus(ticket.isValid()
                    ? "ACTIVE"
                    : ticket.getTicketStatus());

            cached.setBookingConfirmedAndPaid(
                    "CONFIRMED".equals(
                            issued.getBooking().getStatus()));

            // Valid from issue until the event ends
            LocalDateTime issuedAt = ticket.getIssuedAt() != null
                    ? ticket.getIssuedAt()
                    : issued.getBooking().getBookingDate();

            cached.setValidFrom(issuedAt == null
                    ? Instant.EPOCH
                    : issuedAt.atZone(ZoneId.systemDefault()).toInstant());

            cached.setValidUntil(validUntil);

            cached.setCheckedIn(
                    checkInManager.hasTicketCheckedIn(
                            ticket.getTicketId(), eventId));

            tickets.add(cached);
        }

        // 3. Event-specific zone grants
        ArrayList<KeyValuePair<String, String>> zoneGrants =
                zoneAccessManager.getEventZoneGrants(eventId);

        // 4. This staff member's ACCEPTED shifts with a gate
        ArrayList<CachedStaffAssignmentDTO> assignments =
                new ArrayList<>();

        for (StaffShift shift
                : staffShiftScheduler.getStaffEventShifts(staffId, eventId)) {

            if (!shift.isAccepted()
                    || !isValidValue(shift.getGateId())) {

                continue;
            }

            CachedStaffAssignmentDTO assignment =
                    new CachedStaffAssignmentDTO();

            assignment.setShiftId(shift.getShiftId());
            assignment.setGateId(shift.getGateId());
            assignment.setShiftStart(shift.getStartTime()
                    .atZone(eventZone).toInstant());
            assignment.setShiftEnd(shift.getEndTime()
                    .atZone(eventZone).toInstant());

            assignments.add(assignment);
        }

        // 5 + 6. Package it and remember that it was issued
        ValidationCacheDTO cache = toValidationCache(
                eventId,
                staffId,
                PAYLOAD_HASH_VERIFICATION,
                tickets,
                zoneGrants,
                assignments);

        issuedCaches.recordIssued(
                eventId,
                staffId,
                cache.getGeneratedAt(),
                cache.getExpiresAt());

        return cache;
    }

    // Package trusted validation data into one DTO
    private ValidationCacheDTO toValidationCache(
            String eventId,
            String staffId,
            String publicVerificationKey,
            ArrayList<CachedTicketDTO> tickets,
            ArrayList<KeyValuePair<String, String>> zoneGrants,
            ArrayList<CachedStaffAssignmentDTO> assignments) {

        if (!isValidValue(eventId)
                || !isValidValue(staffId)
                || !isValidValue(publicVerificationKey)
                || tickets == null
                || zoneGrants == null
                || assignments == null) {

            throw new IllegalArgumentException(
                    "Incomplete validation cache information");
        }

        // Millisecond precision survives storage on the device
        Instant generatedAt =
                Instant.now().truncatedTo(ChronoUnit.MILLIS);

        Instant expiresAt =
                generatedAt.plus(
                        Duration.ofMinutes(
                                cacheValidityMinutes));

        ValidationCacheDTO cache =
                new ValidationCacheDTO();

        cache.setEventId(eventId);

        cache.setStaffId(staffId);

        cache.setGeneratedAt(generatedAt);

        cache.setExpiresAt(expiresAt);

        cache.setQrVerificationKey(
                publicVerificationKey);

        cache.setTicketRecords(
                new ArrayList<>(tickets));

        cache.setZonePermissions(
                new ArrayList<>(zoneGrants));

        cache.setStaffAssignments(
                new ArrayList<>(assignments));

        return cache;
    }

    // SHA-256 of a QR payload, as TicketValidator expects it
    private static String sha256(String value) {

        try {

            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(value.getBytes(StandardCharsets.UTF_8)));

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    // A valid session holding SCAN_TICKETS; returns its user
    private String requireStaffSession(String sessionId)
            throws RemoteException {

        AuthorizationService auth = authorizationService;

        if (auth == null) {

            throw new RemoteException(
                    "Remote authorization is not integrated");
        }

        if (!isValidValue(sessionId)
                || !Boolean.TRUE.equals(auth.validateSession(sessionId))) {

            throw new RemoteException(
                    "Session is not valid. Please sign in again.");
        }

        String userId = auth.getSessionUser(sessionId);

        if (!isValidValue(userId)
                || !Boolean.TRUE.equals(
                        auth.authorize(userId, "SCAN_TICKETS"))) {

            throw new RemoteException("Access denied.");
        }

        return userId;
    }

    // Remote operation 4: events, gates, shifts and zones of the
    // signed-in staff member (one row per shift; an event without
    // a shift yet gives one row with empty shift fields)
    @Override
    public ArrayList<ArrayList<KeyValuePair<String, String>>>
            getStaffAssignments(String sessionId)
            throws RemoteException {

        String staffId = requireStaffSession(sessionId);

        ArrayList<ArrayList<KeyValuePair<String, String>>> rows =
                new ArrayList<>();

        for (String eventId
                : entranceStaffManager.getStaffEvents(staffId)) {

            Event event = eventManager.getEventDetails(eventId);

            if (event == null) {

                continue;
            }

            StringBuilder zones = new StringBuilder();

            for (EventZone zone
                    : zoneAccessManager.getEventZones(eventId)) {

                if (zones.length() > 0) {
                    zones.append(", ");
                }

                zones.append(zone.getZoneName())
                        .append(" (").append(zone.getZoneId()).append(')');
            }

            List<StaffShift> shifts =
                    staffShiftScheduler.getStaffEventShifts(staffId, eventId);

            if (shifts.isEmpty()) {

                rows.add(assignmentRow(event, null, zones.toString()));
            }

            for (StaffShift shift : shifts) {

                rows.add(assignmentRow(event, shift, zones.toString()));
            }
        }

        return rows;
    }

    private ArrayList<KeyValuePair<String, String>> assignmentRow(
            Event event, StaffShift shift, String zones) {

        ArrayList<KeyValuePair<String, String>> row = new ArrayList<>();

        putValue(row, "eventId", event.getEventId());
        putValue(row, "eventName", event.getEventName());
        putValue(row, "eventStatus", event.getStatus());
        putValue(row, "location", event.getLocation());
        putValue(row, "eventStart", String.valueOf(event.getStartDateTime()));
        putValue(row, "eventEnd", String.valueOf(event.getEndDateTime()));
        putValue(row, "zones", zones.isEmpty() ? "General admission" : zones);

        if (shift != null) {

            putValue(row, "shiftId", shift.getShiftId());
            putValue(row, "gateId", shift.getGateId() == null ? "" : shift.getGateId());
            putValue(row, "shiftStart", String.valueOf(shift.getStartTime()));
            putValue(row, "shiftEnd", String.valueOf(shift.getEndTime()));
            putValue(row, "shiftStatus", shift.getStatus());
        }

        return row;
    }

    // Scan outcomes of one event recorded in the audit log
    private List<ArrayList<KeyValuePair<String, String>>> scanOutcomes(
            String eventId) throws RemoteException {

        AuditLogService audit = auditLogService;

        if (audit == null) {

            throw new RemoteException("Audit log is not connected.");
        }

        ArrayList<KeyValuePair<String, String>> filters = new ArrayList<>();

        filters.add(new KeyValuePair<>("eventType", "SCAN_OUTCOME"));
        filters.add(new KeyValuePair<>("eventId", eventId));

        List<ArrayList<KeyValuePair<String, String>>> scans =
                audit.viewAuditLog(filters);

        // Newest first
        scans.sort((x, y) -> String.valueOf(getValue(y, "timestamp"))
                .compareTo(String.valueOf(getValue(x, "timestamp"))));

        return scans;
    }

    // Remote operation 5: check-in statistics of one event
    @Override
    public ArrayList<KeyValuePair<String, String>>
            getCheckInStatistics(String sessionId, String eventId)
            throws RemoteException {

        requireAuthorizedSession(
                sessionId, eventId, null, null, "SCAN_TICKETS");

        String staffId =
                authorizationService.getSessionUser(sessionId);

        Event event = eventManager.getEventDetails(eventId);

        int online = 0;
        int offline = 0;

        for (CheckInRecord record
                : checkInManager.getEventAttendanceRecords(eventId)) {

            if ("OFFLINE".equals(record.getCheckInMode())) {
                offline++;
            } else {
                online++;
            }
        }

        int accepted = 0;
        int rejected = 0;
        int mine = 0;

        for (ArrayList<KeyValuePair<String, String>> scan
                : scanOutcomes(eventId)) {

            String status = getValue(scan, "status");

            if ("ACCEPTED".equals(status)) {
                accepted++;
            } else if ("REJECTED".equals(status)) {
                rejected++;
            }

            if (staffId.equals(getValue(scan, "staffId"))) {
                mine++;
            }
        }

        ArrayList<KeyValuePair<String, String>> stats = new ArrayList<>();

        putValue(stats, "eventId", eventId);
        putValue(stats, "eventName", event == null ? "" : event.getEventName());
        putValue(stats, "capacity", event == null ? "0" : String.valueOf(event.getCapacity()));
        putValue(stats, "issuedTickets",
                String.valueOf(issuedTickets.findTicketsForEvent(eventId).size()));
        putValue(stats, "checkedIn",
                String.valueOf(checkInManager.countCheckedIn(eventId)));
        putValue(stats, "onlineCheckIns", String.valueOf(online));
        putValue(stats, "offlineCheckIns", String.valueOf(offline));
        putValue(stats, "acceptedScans", String.valueOf(accepted));
        putValue(stats, "rejectedScans", String.valueOf(rejected));
        putValue(stats, "myScans", String.valueOf(mine));

        return stats;
    }

    // Remote operation 6: recent scan outcomes of one event
    // (safe fields only; never the QR payload)
    @Override
    public ArrayList<ArrayList<KeyValuePair<String, String>>>
            getRecentScanResults(String sessionId, String eventId)
            throws RemoteException {

        requireAuthorizedSession(
                sessionId, eventId, null, null, "SCAN_TICKETS");

        ArrayList<ArrayList<KeyValuePair<String, String>>> rows =
                new ArrayList<>();

        String[] keys = {"scanId", "timestamp", "scanTime", "ticketId",
            "gateId", "zoneId", "staffId", "status", "checkInStatus",
            "rejectionReason", "checkInMode"};

        for (ArrayList<KeyValuePair<String, String>> scan
                : scanOutcomes(eventId)) {

            if (rows.size() >= MAX_RECENT_SCANS) {
                break;
            }

            ArrayList<KeyValuePair<String, String>> row = new ArrayList<>();

            for (String key : keys) {

                String value = getValue(scan, key);

                if (value != null) {
                    putValue(row, key, value);
                }
            }

            rows.add(row);
        }

        return rows;
    }
}

