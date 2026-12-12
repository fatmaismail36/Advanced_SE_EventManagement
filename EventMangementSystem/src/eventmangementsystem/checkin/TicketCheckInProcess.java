/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.checkin;

/**
 *
 * @author DELL
 */
import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.util.KeyValuePair;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Objects;

public abstract class TicketCheckInProcess {

    // Signals a known integrity conflict before attendance recording.
    protected static final class ScanIntegrityException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }


    protected final TicketValidator ticketValidator;

    protected final ZonePermissionValidator
            zonePermissionValidator;

    // Shared server-side services (Nany's integration).
    // Null until connectAuditServices() is called, so the
    // original "not integrated" behaviour is kept for tests
    // and for processes that never reach the server.
    private volatile AuditLogService auditLogService;

    private volatile SuspiciousActivityDetector
            suspiciousActivityDetector;

    /*
     * Remaining dependencies after merging:
     *
     * protected AuthorizationService authorizationService;
     *
     * protected StaffShiftScheduler staffShiftScheduler;
     *
     * protected AuditLogService auditLogService;
     *
     * protected SuspiciousActivityDetector
     *         suspiciousActivityDetector;
     */

    protected TicketCheckInProcess(
            TicketValidator ticketValidator,
            ZonePermissionValidator zonePermissionValidator) {

        this.ticketValidator = Objects.requireNonNull(
                ticketValidator,
                "TicketValidator is required");

        this.zonePermissionValidator =
                Objects.requireNonNull(
                        zonePermissionValidator,
                        "ZonePermissionValidator is required");
    }

    // Template Method: defines the fixed check-in algorithm
    public final ArrayList<KeyValuePair<String, String>>
            executeCheckIn(
                    ArrayList<KeyValuePair<String, String>>
                            scanDetails) {

        ArrayList<KeyValuePair<String, String>> workingDetails =
                copyDetails(scanDetails);

        ArrayList<KeyValuePair<String, String>> result =
                new ArrayList<>();

        String stage = "INPUT_VALIDATION";

        boolean recordingStarted = false;

        // Preserve request and scan identifiers
        copyField(workingDetails, result, "requestId");

        copyField(workingDetails, result, "recordId");

        copyField(workingDetails, result, "scanTime");

        // Prevent input from supplying trusted result fields
        removeField(workingDetails, "valid");

        removeField(workingDetails, "checkInStatus");

        removeField(workingDetails, "rejectionReason");

        removeField(workingDetails, "reconciledAt");

        removeField(workingDetails, "ticketTypeId");

        removeField(workingDetails, "ticketId");

        try {

            // Step 1: Validate scan input
            if (!validateScanInput(scanDetails)) {

                rejectScan(
                        result,
                        "INVALID_SCAN_INPUT");

                return result;
            }

            // Step 2: Verify staff access
            stage = "STAFF_VERIFICATION";

            if (!verifyStaffAccess(workingDetails)) {

                rejectScan(
                        result,
                        "STAFF_ACCESS_DENIED");

                return result;
            }

            // Step 3: Validate the ticket
            stage = "TICKET_VALIDATION";

            ArrayList<KeyValuePair<String, String>>
                    ticketResult =
                    validateTicket(workingDetails);

            if (ticketResult == null) {

                rejectScan(
                        result,
                        "TICKET_VALIDATION_FAILED");

                return result;
            }

            copyField(ticketResult, result, "ticketId");

            if (!"true".equalsIgnoreCase(
                    getValue(ticketResult, "valid"))) {

                String reason = getValue(
                        ticketResult,
                        "rejectionReason");

                rejectScan(
                        result,
                        isValidValue(reason)
                                ? reason
                                : "INVALID_TICKET");

                return result;
            }

            // Use only validated ticket information
            String ticketId =
                    getValue(ticketResult, "ticketId");

            String ticketTypeId =
                    getValue(ticketResult, "ticketTypeId");

            if (!isValidValue(ticketId)
                    || !isValidValue(ticketTypeId)) {

                rejectScan(
                        result,
                        "INCOMPLETE_TICKET_INFORMATION");

                return result;
            }

            putValue(
                    workingDetails,
                    "ticketId",
                    ticketId);

            putValue(
                    workingDetails,
                    "ticketTypeId",
                    ticketTypeId);

            putValue(
                    result,
                    "ticketId",
                    ticketId);

            // Step 4: Validate zone access
            stage = "ZONE_VALIDATION";

            if (!validateZoneAccess(workingDetails)) {

                rejectScan(
                        result,
                        "ZONE_ACCESS_DENIED");

                return result;
            }

            // Step 5: Record the check-in
            stage = "RECORD_CHECK_IN";

            recordingStarted = true;

            ArrayList<KeyValuePair<String, String>>
                    recordingResult =
                    recordCheckIn(workingDetails);

            if (recordingResult == null) {

                markFailed(
                        result,
                        "CHECK_IN_OUTCOME_UNKNOWN");

                return result;
            }

            String status = getValue(
                    recordingResult,
                    "checkInStatus");

            String valid = getValue(
                    recordingResult,
                    "valid");

            // Only these statuses represent admissions
            boolean successfulAdmission =
                    ("CONFIRMED".equals(status)
                    || "PROVISIONAL".equals(status))
                    && "true".equalsIgnoreCase(valid);

            // These statuses represent terminal rejection
            boolean terminalRejection =
                    ("REJECTED".equals(status)
                    || "REJECTED_ON_SYNC".equals(status)
                    || "CONFLICT".equals(status))
                    && "false".equalsIgnoreCase(valid);

            if (!successfulAdmission
                    && !terminalRejection) {

                markFailed(
                        result,
                        "INVALID_RECORDING_RESULT");

                return result;
            }

            // Preserve the recording operation's outcome
            putValue(
                    result,
                    "valid",
                    successfulAdmission
                            ? "true"
                            : "false");

            putValue(
                    result,
                    "checkInStatus",
                    status);

            copyField(
                    recordingResult,
                    result,
                    "recordId");

            copyField(
                    recordingResult,
                    result,
                    "checkInTime");

            copyField(
                    recordingResult,
                    result,
                    "reconciledAt");

            copyField(
                    recordingResult,
                    result,
                    "rejectionReason");

            return result;

        } catch (ScanIntegrityException e) {
            if (recordingStarted) {
                markFailed(result, "CHECK_IN_OUTCOME_UNKNOWN");
            } else {
                putValue(result, "valid", "false");
                putValue(result, "checkInStatus", "CONFLICT");
                putValue(result, "rejectionReason", "INVALID_SCAN_TIME_INTEGRITY");
            }
            return result;
        } catch (RuntimeException e) {

            // Do not claim a definite rejection if
            // attendance recording may have occurred.
            if (recordingStarted) {

                markFailed(
                        result,
                        "CHECK_IN_OUTCOME_UNKNOWN");

            } else {

                markFailed(
                        result,
                        stage + "_FAILED");
            }

            return result;

        } finally {

            // Steps 6 and 7 always execute,
            // including for rejected scans.
            ArrayList<KeyValuePair<String, String>>
                    auditDetails =
                    copyDetails(workingDetails);

            for (KeyValuePair<String, String> field
                    : result) {

                putValue(
                        auditDetails,
                        field.getKey(),
                        field.getValue());
            }

            // Step 6: Log the scan attempt
            try {

                logScanAttempt(auditDetails);

            } catch (RuntimeException e) {

                putValue(
                        result,
                        "auditStatus",
                        "FAILED");
            }

            // Step 7: Evaluate suspicious activity
            try {

                boolean suspicious =
                        evaluateSuspiciousActivity(
                                auditDetails);

                putValue(
                        result,
                        "suspiciousActivity",
                        Boolean.toString(suspicious));

            } catch (RuntimeException e) {

                putValue(
                        result,
                        "suspiciousActivityStatus",
                        "UNAVAILABLE");
            }

            // Step 8: The result is returned.
        }
    }

    // Step 2: implemented by concrete subclasses
    protected abstract boolean verifyStaffAccess(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails);

    // Step 3: implemented by concrete subclasses
    protected abstract
            ArrayList<KeyValuePair<String, String>>
            validateTicket(
                    ArrayList<KeyValuePair<String, String>>
                            scanDetails);

    // Step 4: implemented by concrete subclasses
    protected abstract boolean validateZoneAccess(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails);

    // Step 5: implemented by concrete subclasses
    protected abstract
            ArrayList<KeyValuePair<String, String>>
            recordCheckIn(
                    ArrayList<KeyValuePair<String, String>>
                            scanDetails);

    // Connect the shared server-side audit log and the
    // Chain of Responsibility detector (one instance each,
    // owned by EventManagementServer).
    public final void connectAuditServices(
            AuditLogService auditLogService,
            SuspiciousActivityDetector suspiciousActivityDetector) {

        this.auditLogService = Objects.requireNonNull(
                auditLogService,
                "AuditLogService is required");

        this.suspiciousActivityDetector = Objects.requireNonNull(
                suspiciousActivityDetector,
                "SuspiciousActivityDetector is required");
    }

    // Step 6: customizable audit logging
    protected void logScanAttempt(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        // Copy only the fields required for auditing.
        // Session credentials and raw QR payloads are not copied.
        ArrayList<KeyValuePair<String, String>> auditEntry =
                new ArrayList<>();

        copyField(scanDetails, auditEntry, "requestId");

        copyField(scanDetails, auditEntry, "recordId");

        copyField(scanDetails, auditEntry, "ticketId");

        copyField(scanDetails, auditEntry, "eventId");

        copyField(scanDetails, auditEntry, "gateId");

        copyField(scanDetails, auditEntry, "zoneId");

        copyField(scanDetails, auditEntry, "staffId");

        copyField(scanDetails, auditEntry, "scanTime");

        copyField(scanDetails, auditEntry, "checkInStatus");

        copyField(scanDetails, auditEntry, "rejectionReason");

        putValue(auditEntry, "checkInMode", "ONLINE");

        storeScanOutcome(scanDetails, auditEntry);
    }

    // Send a prepared audit entry to the central AuditLogService.
    // The stored scanId is written back into scanDetails so that
    // Step 7 evaluates exactly the persisted (canonical) scan.
    protected final void storeScanOutcome(
            ArrayList<KeyValuePair<String, String>> scanDetails,
            ArrayList<KeyValuePair<String, String>> auditEntry) {

        AuditLogService service = auditLogService;

        if (service == null) {

            throw new IllegalStateException(
                    "AuditLogService is not integrated");
        }

        ArrayList<KeyValuePair<String, String>> outcome =
                new ArrayList<>();

        putValue(
                outcome,
                "status",
                toScanOutcome(scanDetails));

        String scanId =
                service.recordScanOutcome(auditEntry, outcome);

        putValue(scanDetails, "scanId", scanId);
    }

    // Map the check-in status to the audit scan outcome:
    // admissions are ACCEPTED, terminal rejections are REJECTED,
    // anything else (unknown outcome) is FAILED.
    private String toScanOutcome(
            ArrayList<KeyValuePair<String, String>> scanDetails) {

        String status = getValue(scanDetails, "checkInStatus");

        String valid = getValue(scanDetails, "valid");

        if (("CONFIRMED".equals(status)
                || "PROVISIONAL".equals(status))
                && "true".equalsIgnoreCase(valid)) {

            return "ACCEPTED";
        }

        if ("REJECTED".equals(status)
                || "REJECTED_ON_SYNC".equals(status)
                || "CONFLICT".equals(status)) {

            return "REJECTED";
        }

        return "FAILED";
    }

    // Step 7: customizable suspicious activity evaluation
    protected boolean evaluateSuspiciousActivity(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        SuspiciousActivityDetector detector =
                suspiciousActivityDetector;

        if (detector == null) {

            throw new IllegalStateException(
                    "SuspiciousActivityDetector is not integrated");
        }

        String scanId = getValue(scanDetails, "scanId");

        if (scanId == null || scanId.isBlank()) {

            throw new IllegalStateException(
                    "Scan outcome was not recorded");
        }

        // The detector only evaluates accepted or rejected scans.
        // Detection never changes the check-in outcome.
        if ("FAILED".equals(toScanOutcome(scanDetails))) {

            return false;
        }

        ArrayList<KeyValuePair<String, String>> request =
                new ArrayList<>();

        putValue(request, "scanId", scanId);

        // Runs the full chain:
        // Rejected -> Duplicate -> HighFrequency
        return Boolean.TRUE.equals(
                detector.evaluateSuspiciousScanActivity(request));
    }

    // Validate basic scan input
    protected boolean validateScanInput(
            ArrayList<KeyValuePair<String, String>>
                    scanDetails) {

        if (scanDetails == null
                || scanDetails.isEmpty()) {

            return false;
        }

        ArrayList<String> encounteredKeys =
                new ArrayList<>();

        // Reject invalid or duplicate field names
        for (KeyValuePair<String, String> field
                : scanDetails) {

            if (field == null
                    || !isValidValue(field.getKey())) {

                return false;
            }

            if (encounteredKeys.contains(field.getKey())) {

                return false;
            }

            encounteredKeys.add(field.getKey());
        }

        if (!isValidValue(
                    getValue(scanDetails, "requestId"))

                || !isValidValue(
                    getValue(scanDetails, "qrPayload"))

                || !isValidValue(
                    getValue(scanDetails, "eventId"))

                || !isValidValue(
                    getValue(scanDetails, "gateId"))

                || !isValidValue(
                    getValue(scanDetails, "staffId"))

                || !isValidValue(
                    getValue(scanDetails, "scanTime"))) {

            return false;
        }

        // Zone ID is optional, but cannot be blank
        String zoneId =
                getValue(scanDetails, "zoneId");

        if (zoneId != null && zoneId.isBlank()) {

            return false;
        }

        // Validate original timestamp format
        try {

            Instant.parse(
                    getValue(scanDetails, "scanTime"));

        } catch (DateTimeParseException e) {

            return false;
        }

        return true;
    }

    // Check whether a value is present
    protected final boolean isValidValue(String value) {

        return value != null
                && !value.isBlank();
    }

    // Retrieve a field from an ArrayList of key-value pairs
    protected final String getValue(
            ArrayList<KeyValuePair<String, String>> details,
            String key) {

        if (details == null || key == null) {

            return null;
        }

        for (KeyValuePair<String, String> field
                : details) {

            if (field != null
                    && key.equals(field.getKey())) {

                return field.getValue();
            }
        }

        return null;
    }

    // Add or replace a field
    protected final void putValue(
            ArrayList<KeyValuePair<String, String>> details,
            String key,
            String value) {

        for (int i = 0; i < details.size(); i++) {

            KeyValuePair<String, String> field =
                    details.get(i);

            if (field != null
                    && key.equals(field.getKey())) {

                details.set(
                        i,
                        new KeyValuePair<>(key, value));

                return;
            }
        }

        details.add(
                new KeyValuePair<>(key, value));
    }

    // Remove a field
    private void removeField(
            ArrayList<KeyValuePair<String, String>> details,
            String key) {

        for (int i = details.size() - 1;
                i >= 0;
                i--) {

            KeyValuePair<String, String> field =
                    details.get(i);

            if (field != null
                    && key.equals(field.getKey())) {

                details.remove(i);
            }
        }
    }

    // Copy one field between two collections
    protected final void copyField(
            ArrayList<KeyValuePair<String, String>> source,
            ArrayList<KeyValuePair<String, String>> target,
            String key) {

        String value = getValue(source, key);

        if (value != null) {

            putValue(target, key, value);
        }
    }

    // Create an independent copy of scan details
    protected final
            ArrayList<KeyValuePair<String, String>>
            copyDetails(
                    ArrayList<KeyValuePair<String, String>>
                            original) {

        ArrayList<KeyValuePair<String, String>> copy =
                new ArrayList<>();

        if (original == null) {

            return copy;
        }

        for (KeyValuePair<String, String> field
                : original) {

            if (field != null) {

                copy.add(
                        new KeyValuePair<>(
                                field.getKey(),
                                field.getValue()));
            }
        }

        return copy;
    }

            
// Determine the rejection status for the process
   protected String getRejectionStatus(
            ArrayList<KeyValuePair<String, String>> details) {

        return "REJECTED";
    }

    // Create a rejected scan result
    protected final void rejectScan(
            ArrayList<KeyValuePair<String, String>> result,
            String reason) {

        putValue(result, "valid", "false");

        putValue(
                result,
                "checkInStatus",
                getRejectionStatus(result));

        putValue(
                result,
                "rejectionReason",
                reason);
    }

    // Create a failed or unresolved operation result
    protected final void markFailed(
            ArrayList<KeyValuePair<String, String>> result,
            String reason) {

        putValue(result, "valid", "false");

        putValue(
                result,
                "checkInStatus",
                "FAILED");

        putValue(
                result,
                "rejectionReason",
                reason);
    }
}