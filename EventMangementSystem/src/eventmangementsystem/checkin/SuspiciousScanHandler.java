/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.checkin;

/**
 *
 * @author DELL
 */

import java.time.Instant;
import java.time.format.DateTimeParseException;
import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.List;

public abstract class SuspiciousScanHandler {

    // Original UML attributes
    private SuspiciousScanHandler nextHandler;   // private: only setNext() may link handlers (it rejects loops)

    protected final AuditLogService auditLogService;

    protected final String ruleId;

    // Constructor
    protected SuspiciousScanHandler(
            AuditLogService auditLogService,
            String ruleId) {

        if (auditLogService == null) {

            throw new IllegalArgumentException(
                    "AuditLogService is required.");
        }

        if (ruleId == null || ruleId.isBlank()) {

            throw new IllegalArgumentException(
                    "Rule ID cannot be empty.");
        }

        this.auditLogService = auditLogService;
        this.ruleId = ruleId.trim();
        this.nextHandler = null;
    }

    // 1. Connect this handler to the next handler
    public SuspiciousScanHandler setNext(
            SuspiciousScanHandler next) {

        // Prevent circular handler chains
        SuspiciousScanHandler current = next;

        while (current != null) {

            if (current == this) {

                throw new IllegalArgumentException(
                        "Circular handler chain is not allowed.");
            }

            current = current.nextHandler;
        }

        this.nextHandler = next;

        return next;
    }

    // 2. Abstract operation implemented by subclasses
    public abstract List<ArrayList<KeyValuePair<String, String>>>
            handle(
            ArrayList<KeyValuePair<String, String>> scanDetails,
            List<ArrayList<KeyValuePair<String, String>>> findings);

    // 3. Forward scan details to the next handler
    protected List<ArrayList<KeyValuePair<String, String>>>
            forwardToNext(
            ArrayList<KeyValuePair<String, String>> scanDetails,
            List<ArrayList<KeyValuePair<String, String>>> findings) {

        if (scanDetails == null || findings == null) {

            throw new IllegalArgumentException(
                    "Scan details and findings are required.");
        }

        if (nextHandler != null) {

            return nextHandler.handle(
                    scanDetails, findings);
        }

        // End of the chain
        return findings;
    }

    // 4. Add a suspicious activity finding
    protected void addFinding(
            List<ArrayList<KeyValuePair<String, String>>> findings,
            String reason) {

        if (findings == null) {

            throw new IllegalArgumentException(
                    "Findings list is required.");
        }

        if (reason == null || reason.isBlank()) {

            throw new IllegalArgumentException(
                    "Finding reason cannot be empty.");
        }

        ArrayList<KeyValuePair<String, String>> finding =
                new ArrayList<>();

        finding.add(new KeyValuePair<>(
                "ruleId", ruleId));

        finding.add(new KeyValuePair<>(
                "reason", reason.trim()));

        finding.add(new KeyValuePair<>(
                "suspicious", "true"));

        findings.add(finding);
    }

    // 5. Retrieve this handler's rule identifier
    public String getRuleId() {

        return ruleId;
    }

    // Supporting method for retrieving scan information
    protected String getValue(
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
    
protected Instant getScanTime(
        ArrayList<KeyValuePair<String, String>> scan) {

    String timestamp = getValue(scan, "scanTime");

    // Prefer the original scan timestamp
    if (timestamp == null || timestamp.isBlank()) {

        timestamp = getValue(scan, "timestamp");
    }

    if (timestamp == null || timestamp.isBlank()) {

        return null;
    }

    try {

        return Instant.parse(timestamp);

    } catch (DateTimeParseException e) {

        return null;
    }
}

}
