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

public class RejectedScanHandler
        extends SuspiciousScanHandler {

    // Original UML attribute
    private final int rejectedScanThreshold;

    // Constructor with default threshold
    public RejectedScanHandler(
            AuditLogService auditLogService) {

        this(auditLogService, 3);
    }

    // Constructor with configurable threshold
    public RejectedScanHandler(
            AuditLogService auditLogService,
            int rejectedScanThreshold) {

        super(auditLogService, "REPEATED_REJECTION");

        if (rejectedScanThreshold <= 0) {

            throw new IllegalArgumentException(
                    "Rejected scan threshold must be positive.");
        }

        this.rejectedScanThreshold =
                rejectedScanThreshold;
    }

    // 1. Process the current scan
    @Override
    public List<ArrayList<KeyValuePair<String, String>>>
            handle(
            ArrayList<KeyValuePair<String, String>> scanDetails,
            List<ArrayList<KeyValuePair<String, String>>> findings) {

        if (scanDetails == null || findings == null) {

            throw new IllegalArgumentException(
                    "Scan details and findings are required.");
        }

        String ticketId =
                getValue(scanDetails, "ticketId");

        String status =
                getValue(scanDetails, "status");

        // Only investigate rejected scans with a known ticket ID
        if (ticketId != null &&
                !ticketId.isBlank() &&
                "REJECTED".equalsIgnoreCase(status)) {

            // Detect repeated rejected scans
            if (detectRepeatedRejectedScans(ticketId)) {

                addFinding(
                        findings,
                        "Repeated rejected scans detected for ticket "
                        + ticketId
                        + ". Rejection threshold reached: "
                        + rejectedScanThreshold);
            }
        }

        // Always continue to the next handler
        return forwardToNext(
                scanDetails, findings);
    }

    // 2. Detect repeated rejected scans
    private Boolean detectRepeatedRejectedScans(
            String ticketId) {

        if (ticketId == null || ticketId.isBlank()) {

            return false;
        }

        // Retrieve recorded scans from the audit service
        List<ArrayList<KeyValuePair<String, String>>>
                scanHistory =
                auditLogService.getTicketScanHistory(
                        ticketId);

        int rejectedCount = 0;

        ArrayList<String> countedScanIds =
                new ArrayList<>();

        for (ArrayList<KeyValuePair<String, String>> scan
                : scanHistory) {

            String status =
                    getValue(scan, "status");

            String scanId =
                    getValue(scan, "scanId");

            // Count each recorded rejected scan only once
            if ("REJECTED".equalsIgnoreCase(status) &&
                    scanId != null &&
                    !scanId.isBlank() &&
                    !countedScanIds.contains(scanId)) {

                countedScanIds.add(scanId);

                rejectedCount++;
            }

            // Stop counting once the threshold is reached
            if (rejectedCount >= rejectedScanThreshold) {

                return true;
            }
        }

        return false;
    }
}
