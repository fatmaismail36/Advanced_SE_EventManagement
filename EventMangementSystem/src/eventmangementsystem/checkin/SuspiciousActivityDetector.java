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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SuspiciousActivityDetector {

    // Original UML attributes
    private SuspiciousScanHandler firstHandler;

    private final ArrayList<
            KeyValuePair<String,
            ArrayList<KeyValuePair<String, String>>>>
            flaggedActivities = new ArrayList<>();

    private final AuditLogService auditLogService;

    // Constructor with default detection chain
    public SuspiciousActivityDetector(
            AuditLogService auditLogService) {

        if (auditLogService == null) {

            throw new IllegalArgumentException(
                    "AuditLogService is required.");
        }

        this.auditLogService = auditLogService;

        configureChain(List.of(
                new RejectedScanHandler(auditLogService),
                new DuplicateScanHandler(auditLogService),
                new HighFrequencyScanHandler(auditLogService)
        ));
    }

    // Constructor with custom detection chain
    public SuspiciousActivityDetector(
            AuditLogService auditLogService,
            List<SuspiciousScanHandler> handlers) {

        if (auditLogService == null) {

            throw new IllegalArgumentException(
                    "AuditLogService is required.");
        }

        this.auditLogService = auditLogService;

        configureChain(handlers);
    }

    // 1. Configure the Chain of Responsibility
    public synchronized void configureChain(
            List<SuspiciousScanHandler> handlers) {

        if (handlers == null || handlers.isEmpty()) {

            throw new IllegalArgumentException(
                    "At least one handler is required.");
        }

        ArrayList<String> ruleIds = new ArrayList<>();

        // Validate all handlers before connecting them
        for (SuspiciousScanHandler handler : handlers) {

            if (handler == null) {

                throw new IllegalArgumentException(
                        "Handler cannot be null.");
            }

            if (handler.auditLogService != auditLogService) {

                throw new IllegalArgumentException(
                        "All handlers must use the same audit service.");
            }

            if (ruleIds.contains(handler.getRuleId())) {

                throw new IllegalArgumentException(
                        "Duplicate handler rule ID.");
            }

            ruleIds.add(handler.getRuleId());
        }

        // Remove previously configured connections
        for (SuspiciousScanHandler handler : handlers) {

            handler.setNext(null);
        }

        // Connect handlers in the supplied order
        for (int i = 0; i < handlers.size() - 1; i++) {

            handlers.get(i).setNext(
                    handlers.get(i + 1));
        }

        // Store the starting point of the chain
        firstHandler = handlers.get(0);
    }

    // 2. Evaluate a recorded scanning attempt
    public synchronized Boolean evaluateSuspiciousScanActivity(
            ArrayList<KeyValuePair<String, String>> scanDetails) {

        if (scanDetails == null || scanDetails.isEmpty()) {

            throw new IllegalArgumentException(
                    "Scan details are required.");
        }

        String scanId =
                getValue(scanDetails, "scanId");

        if (scanId == null || scanId.isBlank()) {

            throw new IllegalArgumentException(
                    "Scan ID is required.");
        }

        if (firstHandler == null) {

            throw new IllegalStateException(
                    "Detection chain is not configured.");
        }

        // Retrieve the authoritative stored scan
        ArrayList<KeyValuePair<String, String>>
                recordedScan =
                auditLogService.getScanResult(scanId);

        if (recordedScan.isEmpty()) {

            throw new IllegalArgumentException(
                    "Scan must be recorded before evaluation.");
        }

        String status =
                getValue(recordedScan, "status");

        if (!"ACCEPTED".equalsIgnoreCase(status) &&
                !"REJECTED".equalsIgnoreCase(status)) {

            throw new IllegalArgumentException(
                    "Unsupported scan outcome.");
        }

        // Create a new findings list for this request
        List<ArrayList<KeyValuePair<String, String>>>
                findings = new ArrayList<>();

        // Execute the complete detection chain
        findings = firstHandler.handle(
                recordedScan, findings);

        // Check whether findings already exist for this scan
        boolean previouslyFlagged =
                !getFindingsForScan(scanId).isEmpty();

        // Persist all detected suspicious activities
        for (ArrayList<KeyValuePair<String, String>>
                finding : findings) {

            String ruleId =
                    getValue(finding, "ruleId");

            String reason =
                    getValue(finding, "reason");

            if (ruleId == null || ruleId.isBlank() ||
                    reason == null || reason.isBlank()) {

                throw new IllegalStateException(
                        "Handler returned an invalid finding.");
            }

            flagSuspiciousActivity(
                    recordedScan,
                    ruleId,
                    reason);
        }

        // Return whether suspicious activity was identified
        return previouslyFlagged || !findings.isEmpty();
    }

    // 3. Retrieve suspicious activities for a ticket
    public synchronized
            List<ArrayList<KeyValuePair<String, String>>>
            getFlaggedActivities(String ticketId) {

        List<ArrayList<KeyValuePair<String, String>>>
                result = new ArrayList<>();

        if (ticketId == null || ticketId.isBlank()) {

            return result;
        }

        ArrayList<KeyValuePair<String, String>>
                filters = new ArrayList<>();

        filters.add(new KeyValuePair<>(
                "eventType", "SUSPICIOUS_SCAN_ACTIVITY"));

        filters.add(new KeyValuePair<>(
                "category", "SUSPICIOUS_ACTIVITY"));

        filters.add(new KeyValuePair<>(
                "ticketId", ticketId));

        // Audit storage is the source of truth
        List<ArrayList<KeyValuePair<String, String>>>
                storedActivities =
                auditLogService.viewAuditLog(filters);

        // Refresh the in-memory snapshot
        flaggedActivities.clear();

        for (ArrayList<KeyValuePair<String, String>>
                activity : storedActivities) {

            flaggedActivities.add(
                    new KeyValuePair<>(
                            ticketId,
                            copyActivity(activity)));
        }

        // Return defensive copies
        for (KeyValuePair<String,
                ArrayList<KeyValuePair<String, String>>>
                pair : flaggedActivities) {

            if (ticketId.equals(pair.getKey())) {

                result.add(
                        copyActivity(pair.getValue()));
            }
        }

        return result;
    }

    // 4. Persist an individual suspicious activity
    private String flagSuspiciousActivity(
            ArrayList<KeyValuePair<String, String>> scanDetails,
            String ruleId,
            String reason) {

        String scanId =
                getValue(scanDetails, "scanId");

        // Prevent duplicate findings for the same scan and rule
        for (ArrayList<KeyValuePair<String, String>>
                existing : getFindingsForScan(scanId)) {

            if (ruleId.equals(
                    getValue(existing, "ruleId"))) {

                return getValue(existing, "activityId");
            }
        }

        String activityId =
                UUID.randomUUID().toString();

        ArrayList<KeyValuePair<String, String>>
                activity = new ArrayList<>();

        activity.add(new KeyValuePair<>(
                "activityId", activityId));

        activity.add(new KeyValuePair<>(
                "category", "SUSPICIOUS_ACTIVITY"));

        activity.add(new KeyValuePair<>(
                "ruleId", ruleId));

        activity.add(new KeyValuePair<>(
                "reason", reason));

        activity.add(new KeyValuePair<>(
                "suspicious", "true"));

        // Preserve relevant information from the recorded scan
        copyField(scanDetails, activity, "scanId");
        copyField(scanDetails, activity, "ticketId");
        copyField(scanDetails, activity, "staffId");
        copyField(scanDetails, activity, "eventId");
        copyField(scanDetails, activity, "scanTime");
        copyField(scanDetails, activity, "status");

        // Link the finding to its original audit entry
        String originalEntryId =
                getValue(scanDetails, "entryId");

        if (originalEntryId != null) {

            activity.add(new KeyValuePair<>(
                    "relatedEntryId", originalEntryId));
        }

        // Persist through the existing audit infrastructure
        auditLogService.recordAuditEntry(
                "SUSPICIOUS_SCAN_ACTIVITY",
                activity);

        return activityId;
    }

    // Supporting method: retrieve findings for a scan
    private List<ArrayList<KeyValuePair<String, String>>>
            getFindingsForScan(String scanId) {

        ArrayList<KeyValuePair<String, String>>
                filters = new ArrayList<>();

        filters.add(new KeyValuePair<>(
                "eventType", "SUSPICIOUS_SCAN_ACTIVITY"));

        filters.add(new KeyValuePair<>(
                "category", "SUSPICIOUS_ACTIVITY"));

        filters.add(new KeyValuePair<>(
                "scanId", scanId));

        return auditLogService.viewAuditLog(filters);
    }

    // Supporting method: retrieve a field
    private String getValue(
            ArrayList<KeyValuePair<String, String>> data,
            String key) {

        if (data == null || key == null) {

            return null;
        }

        for (KeyValuePair<String, String> pair : data) {

            if (pair != null &&
                    key.equals(pair.getKey())) {

                return pair.getValue();
            }
        }

        return null;
    }

    // Supporting method: copy a selected field
    private void copyField(
            ArrayList<KeyValuePair<String, String>> source,
            ArrayList<KeyValuePair<String, String>> target,
            String key) {

        String value = getValue(source, key);

        if (value != null) {

            target.add(new KeyValuePair<>(
                    key, value));
        }
    }

    // Supporting method: create a defensive copy
    private ArrayList<KeyValuePair<String, String>>
            copyActivity(
            ArrayList<KeyValuePair<String, String>> activity) {

        ArrayList<KeyValuePair<String, String>>
                copy = new ArrayList<>();

        for (KeyValuePair<String, String> pair : activity) {

            copy.add(new KeyValuePair<>(
                    pair.getKey(),
                    pair.getValue()));
        }

        return copy;
    }
}
