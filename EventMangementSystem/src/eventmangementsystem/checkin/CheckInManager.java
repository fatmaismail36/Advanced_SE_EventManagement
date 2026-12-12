/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.checkin;

/**
 *
 * @author zeina
 */
import eventmangementsystem.model.CheckInRecord;
import eventmangementsystem.db.DatabaseManager;
import com.mongodb.ErrorCategory;
import com.mongodb.MongoWriteException;
import com.mongodb.ReadPreference;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import org.bson.Document;
import org.bson.conversions.Bson;
import eventmangementsystem.util.KeyValuePair;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
public class CheckInManager {

    private final ArrayList<CheckInRecord> attendanceRecords;

    private final ArrayList<KeyValuePair<String, List<String>>>
            eventCheckInIndex;

    private final ArrayList<KeyValuePair<String, String>>
            reconciliationOutcomes;

    // Immutable final decisions used by in-memory mode.
    private final ArrayList<ReconciliationDecision> decisionHistory = new ArrayList<>();

    // A decision preserves the domain scan identity and the original server outcome.
    public record ReconciliationDecision(
            String recordId, String ticketId, String eventId, String gateId,
            String zoneId, String staffId, LocalDateTime checkInTime,
            String status, String reason, LocalDateTime reconciledAt, String scanFingerprint) {
    }

    // Null means explicit in-memory mode, for independent tests.
    private final MongoCollection<Document> confirmedCollection;

    public CheckInManager() {
        this(null);
    }

    // Production factory: requires DatabaseManager.init(...) first.
    public static CheckInManager usingSharedDatabase() {
        return new CheckInManager(Objects.requireNonNull(DatabaseManager.get().shared(),
                "Shared database is required"));
    }

    // Also permits an isolated MongoDB database for integration tests.
    public CheckInManager(MongoDatabase database) {
        confirmedCollection = database == null ? null
                : database.getCollection("check_in_records")
                        .withReadPreference(ReadPreference.primary())
                        .withWriteConcern(WriteConcern.MAJORITY);

        attendanceRecords = new ArrayList<>();

        eventCheckInIndex = new ArrayList<>();

        reconciliationOutcomes = new ArrayList<>();

        if (confirmedCollection != null) {
            // One _id namespace prevents contradictory outcomes for a record ID.
            // Only CONFIRMED documents participate in admission uniqueness.
            confirmedCollection.createIndex(
                    Indexes.ascending("eventId", "ticketId", "recordStatus"),
                    new IndexOptions().name("unique_confirmed_admission")
                            .unique(true)
                            .partialFilterExpression(Filters.eq("recordStatus", "CONFIRMED")));
            // Part 1 used an unconditional unique index. It must not coexist
            // with terminal non-admission documents for the same ticket.
            for (Document index : confirmedCollection.listIndexes()) {
                Document keys = index.get("key", Document.class);
                if (Boolean.TRUE.equals(index.getBoolean("unique"))
                        && keys != null && keys.size() == 2
                        && keys.containsKey("eventId") && keys.containsKey("ticketId")
                        && !index.containsKey("partialFilterExpression")) {
                    throw new IllegalStateException(
                            "Legacy attendance index requires a coordinated migration: "
                            + index.getString("name"));
                }
            }
        }
    }

    private Bson admissionFilter(String ticketId, String eventId) {
        return confirmedOnly(Filters.and(Filters.eq("eventId", eventId),
                Filters.eq("ticketId", ticketId)));
    }

    private Bson confirmedOnly(Bson filter) {
        return Filters.and(Filters.eq("recordStatus", "CONFIRMED"), filter);
    }

    private ArrayList<CheckInRecord> loadRecords(Bson filter) {
        ArrayList<CheckInRecord> result = new ArrayList<>();
        for (Document doc : confirmedCollection.find(confirmedOnly(filter))) {
            result.add(CheckInDocumentMapper.fromDocument(doc));
        }
        return result;
    }

    private boolean isDuplicate(MongoWriteException e) {
        return e.getError().getCategory() == ErrorCategory.DUPLICATE_KEY;
    }

    // Validate a required identifier
    private boolean isValidId(String id) {

        return id != null && !id.isBlank();
    }

    // Validate required check-in information
    private void validateCheckInDetails(
            String ticketId,
            String eventId,
            String gateId,
            String zoneId,
            String staffId) {

        if (!isValidId(ticketId)
                || !isValidId(eventId)
                || !isValidId(gateId)
                || !isValidId(staffId)) {

            throw new IllegalArgumentException(
                    "Required check-in information is missing");
        }

        if (zoneId != null && zoneId.isBlank()) {

            throw new IllegalArgumentException(
                    "Zone ID cannot be blank");
        }
    }

    // Find the ticket list associated with an event
    private List<String> findEventTicketList(String eventId) {

        for (KeyValuePair<String, List<String>> entry
                : eventCheckInIndex) {

            if (eventId.equals(entry.getKey())) {

                return entry.getValue();
            }
        }

        return null;
    }

    // Check whether a ticket has checked in for an event
    public synchronized boolean hasTicketCheckedIn(
            String ticketId,
            String eventId) {

        if (!isValidId(ticketId)
                || !isValidId(eventId)) {

            return false;
        }

        if (confirmedCollection != null) {
            return confirmedCollection.find(admissionFilter(ticketId, eventId)).first() != null;
        }

        List<String> tickets =
                findEventTicketList(eventId);

        return tickets != null
                && tickets.contains(ticketId);
    }

    // UML operation: check across all events
    public synchronized boolean hasTicketCheckedIn(
            String ticketId) {

        if (!isValidId(ticketId)) {
            return false;
        }

        if (confirmedCollection != null) {
            return confirmedCollection.find(confirmedOnly(Filters.eq("ticketId", ticketId))).first() != null;
        }

        for (KeyValuePair<String, List<String>> entry
                : eventCheckInIndex) {

            if (entry.getValue().contains(ticketId)) {

                return true;
            }
        }

        return false;
    }

    // Update the attendance index
    private void updateEventCheckInIndex(
            String eventId,
            String ticketId) {

        List<String> tickets =
                findEventTicketList(eventId);

        if (tickets == null) {

            tickets = new ArrayList<>();

            eventCheckInIndex.add(
                    new KeyValuePair<>(eventId, tickets));
        }

        // Prevent duplicate ticket IDs
        if (!tickets.contains(ticketId)) {

            tickets.add(ticketId);
        }
    }

    // Store a confirmed attendance record
    private void addConfirmedRecord(CheckInRecord record) {
        addConfirmedRecord(record, null);
    }

    private void addConfirmedRecord(CheckInRecord record, String scanFingerprint) {

        if (!"CONFIRMED".equals(record.getRecordStatus())) {

            throw new IllegalArgumentException(
                    "Only confirmed records can be stored");
        }

        if (confirmedCollection != null) {
            // No upsert and no local fallback: only an acknowledged insert counts.
            confirmedCollection.insertOne(CheckInDocumentMapper.toDocument(record).append("scanFingerprint", scanFingerprint));
            return;
        }

        if (hasTicketCheckedIn(
                record.getTicketId(),
                record.getEventId())) {

            throw new IllegalStateException(
                    "Ticket has already checked in");
        }

        attendanceRecords.add(record);

        updateEventCheckInIndex(
                record.getEventId(),
                record.getTicketId());
    }

    // Generate a unique record identifier
    private String generateRecordId() {

        return UUID.randomUUID().toString();
    }

    // Record a confirmed online check-in
    // Call only after successful ticket and staff validation
    public synchronized CheckInRecord recordAttendeeCheckIn(
            String ticketId,
            String eventId,
            String gateId,
            String zoneId,
            String staffId,
            LocalDateTime checkInTime) {

        validateCheckInDetails(
                ticketId,
                eventId,
                gateId,
                zoneId,
                staffId);

        if (checkInTime == null) {

            throw new IllegalArgumentException(
                    "Check-in time is required");
        }

        if (hasTicketCheckedIn(ticketId, eventId)) {

            throw new IllegalStateException(
                    "Ticket has already checked in");
        }

        CheckInRecord record = new CheckInRecord(
                generateRecordId(),
                ticketId,
                eventId,
                gateId,
                zoneId,
                staffId,
                checkInTime,
                "ONLINE");

        addConfirmedRecord(record);

        return record;
    }

    // Convenience overload using current UTC time
    public synchronized CheckInRecord recordAttendeeCheckIn(
            String ticketId,
            String eventId,
            String gateId,
            String zoneId,
            String staffId) {

        return recordAttendeeCheckIn(
                ticketId,
                eventId,
                gateId,
                zoneId,
                staffId,
                LocalDateTime.now(ZoneOffset.UTC));
    }

    // Find a confirmed record by its record ID
    private CheckInRecord findRecordById(String recordId) {
        if (confirmedCollection != null) {
            return CheckInDocumentMapper.fromDocument(confirmedCollection.find(confirmedOnly(Filters.eq("_id", recordId))).first());
        }

        for (CheckInRecord record : attendanceRecords) {

            if (recordId.equals(record.getRecordId())) {

                return record;
            }
        }

        return null;
    }

    private void validateOfflineIdentity(CheckInRecord record) {
        if (record == null || !isValidId(record.getRecordId())
                || !"OFFLINE".equals(record.getCheckInMode())
                || record.getCheckInTime() == null) {
            throw new IllegalArgumentException("Complete offline record required");
        }
        validateCheckInDetails(record.getTicketId(), record.getEventId(),
                record.getGateId(), record.getZoneId(), record.getStaffId());
    }

    private ReconciliationDecision decisionFromRecord(CheckInRecord record,
            String status, String reason, LocalDateTime reconciledAt, String scanFingerprint) {
        return new ReconciliationDecision(record.getRecordId(), record.getTicketId(),
                record.getEventId(), record.getGateId(), record.getZoneId(),
                record.getStaffId(), record.getCheckInTime(), status, reason, reconciledAt, scanFingerprint);
    }

    private boolean sameIdentity(ReconciliationDecision decision, CheckInRecord scan, String scanFingerprint) {
        return Objects.equals(decision.recordId(), scan.getRecordId())
                && Objects.equals(decision.ticketId(), scan.getTicketId())
                && Objects.equals(decision.eventId(), scan.getEventId())
                && Objects.equals(decision.gateId(), scan.getGateId())
                && Objects.equals(decision.zoneId(), scan.getZoneId())
                && Objects.equals(decision.staffId(), scan.getStaffId())
                && Objects.equals(decision.checkInTime(), scan.getCheckInTime())
                && Objects.equals(decision.scanFingerprint(), scanFingerprint);
    }

    // Internal lookup. Do not expose by record ID alone to untrusted clients.
    private ReconciliationDecision findDecision(String recordId) {
        if (confirmedCollection != null) {
            Document doc = confirmedCollection.find(Filters.eq("_id", recordId)).first();
            if (doc == null) return null;
            if (!"OFFLINE".equals(doc.getString("checkInMode"))) {
                throw new IllegalArgumentException("Record ID belongs to an online admission");
            }
            return CheckInDocumentMapper.decisionFromDocument(doc);
        }
        for (ReconciliationDecision decision : decisionHistory) {
            if (recordId.equals(decision.recordId())) return decision;
        }
        CheckInRecord confirmed = findRecordById(recordId);
        if (confirmed != null) {
            if (!"OFFLINE".equals(confirmed.getCheckInMode())) {
                throw new IllegalArgumentException("Record ID belongs to an online admission");
            }
            return decisionFromRecord(confirmed, "CONFIRMED", null, confirmed.getReconciledAt(), null);
        }
        return null;
    }

    // Verify identity before returning a previously stored outcome.
    // Caller must already have authenticated the staff/device and validated the scan identity.
    public synchronized ReconciliationDecision getStoredReconciliationDecision(CheckInRecord scan) {
        return getStoredReconciliationDecision(scan, null);
    }

    public synchronized ReconciliationDecision getStoredReconciliationDecision(
            CheckInRecord scan, String scanFingerprint) {
        validateOfflineIdentity(scan);
        ReconciliationDecision existing = findDecision(scan.getRecordId());
        if (existing != null && !sameIdentity(existing, scan, scanFingerprint)) {
            throw new IllegalArgumentException("Record ID reused with different scan information");
        }
        return existing;
    }

    // Store a final negative decision. Never call this for a transient failure.
    // The caller must have obtained an authoritative outcome after authentication.
    public synchronized ReconciliationDecision recordTerminalReconciliationOutcome(
            CheckInRecord scan, String status, String reason) {
        return recordTerminalReconciliationOutcome(scan, status, reason, null);
    }

    public synchronized ReconciliationDecision recordTerminalReconciliationOutcome(
            CheckInRecord scan, String status, String reason, String scanFingerprint) {
        validateOfflineIdentity(scan);
        if (!"CONFLICT".equals(status) && !"REJECTED_ON_SYNC".equals(status)) {
            throw new IllegalArgumentException("Only terminal conflict or rejection can be stored");
        }
        if (!isValidId(reason)) throw new IllegalArgumentException("Reason is required");
        ReconciliationDecision existing = getStoredReconciliationDecision(scan, scanFingerprint);
        if (existing != null) return existing;
        if (!scan.isProvisional()) throw new IllegalArgumentException("Provisional scan required");

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        ReconciliationDecision decision = decisionFromRecord(scan, status, reason, now, scanFingerprint);
        if (confirmedCollection != null) {
            Document doc = CheckInDocumentMapper.toDocument(scan)
                    .append("recordStatus", status)
                    .append("rejectionReason", reason)
                    .append("reconciledAt", CheckInDocumentMapper.encodeTime(now))
                    .append("scanFingerprint", scanFingerprint);
            try {
                confirmedCollection.insertOne(doc);
            } catch (MongoWriteException e) {
                if (!isDuplicate(e)) throw e;
                // The first persisted decision wins, even across managers.
                existing = getStoredReconciliationDecision(scan, scanFingerprint);
                if (existing != null) return existing;
                throw e;
            }
        } else {
            decisionHistory.add(decision);
        }
        updateReconciliationOutcome(scan.getRecordId(), status);
        return decision;
    }

    private void updateReconciliationOutcome(String recordId, String outcome) {
        for (int i = 0; i < reconciliationOutcomes.size(); i++) {
            if (recordId.equals(reconciliationOutcomes.get(i).getKey())) {
                reconciliationOutcomes.set(i, new KeyValuePair<>(recordId, outcome));
                return;
            }
        }
        reconciliationOutcomes.add(new KeyValuePair<>(recordId, outcome));
    }

    // Internal status lookup (not an authorization mechanism).
    public synchronized String getReconciliationOutcome(String recordId) {
        if (!isValidId(recordId)) return null;
        if (confirmedCollection != null) {
            Document doc = confirmedCollection.find(Filters.and(Filters.eq("_id", recordId),
                    Filters.eq("checkInMode", "OFFLINE"))).first();
            return doc == null ? null : doc.getString("recordStatus");
        }
        for (KeyValuePair<String, String> entry : reconciliationOutcomes) {
            if (recordId.equals(entry.getKey())) return entry.getValue();
        }
        return null;
    }

    private boolean reflectDecision(CheckInRecord record, ReconciliationDecision decision) {
        if ("CONFLICT".equals(decision.status()) && record.isProvisional()) {
            record.markConflict(decision.reason());
        }
        // The persisted decision (not the transient model) owns reconciledAt.
        return "CONFIRMED".equals(decision.status());
    }

    // Call only after authoritative historical validation.
    public synchronized boolean finaliseProvisionalCheckIn(CheckInRecord record) {
        return finaliseProvisionalCheckIn(record, null);
    }

    public synchronized boolean finaliseProvisionalCheckIn(CheckInRecord record, String scanFingerprint) {
        if (record == null || !isValidId(record.getRecordId())
                || !"OFFLINE".equals(record.getCheckInMode())
                || record.getCheckInTime() == null) return false;
        validateOfflineIdentity(record);
        ReconciliationDecision existing;
        try {
            existing = getStoredReconciliationDecision(record, scanFingerprint);
        } catch (IllegalArgumentException e) {
            // Preserve the existing outcome without exposing it to mismatched scans.
            return false;
        }
        if (existing != null) return reflectDecision(record, existing);
        if (!record.isProvisional()) return false;

        if (confirmedCollection != null) {
            CheckInRecord candidate = CheckInRecord.restoreConfirmed(
                    record.getRecordId(), record.getTicketId(), record.getEventId(),
                    record.getGateId(), record.getZoneId(), record.getStaffId(),
                    record.getCheckInTime(), "OFFLINE", LocalDateTime.now(ZoneOffset.UTC));
            try {
                addConfirmedRecord(candidate, scanFingerprint);
                updateReconciliationOutcome(record.getRecordId(), "CONFIRMED");
                return true;
            } catch (MongoWriteException e) {
                if (!isDuplicate(e)) throw e;
                try {
                    existing = getStoredReconciliationDecision(record, scanFingerprint);
                } catch (IllegalArgumentException mismatch) {
                    return false;
                }
                if (existing != null) return reflectDecision(record, existing);
                if (hasTicketCheckedIn(record.getTicketId(), record.getEventId())) {
                    return reflectDecision(record, recordTerminalReconciliationOutcome(record,
                            "CONFLICT", "TICKET_ALREADY_CHECKED_IN", scanFingerprint));
                }
                throw e;
            }
        }
        if (hasTicketCheckedIn(record.getTicketId(), record.getEventId())) {
            return reflectDecision(record, recordTerminalReconciliationOutcome(record,
                    "CONFLICT", "TICKET_ALREADY_CHECKED_IN", scanFingerprint));
        }
        record.confirm();
        if (!"CONFIRMED".equals(record.getRecordStatus())) return false;
        addConfirmedRecord(record);
        decisionHistory.add(decisionFromRecord(record, "CONFIRMED", null,
                record.getReconciledAt(), scanFingerprint));
        updateReconciliationOutcome(record.getRecordId(), "CONFIRMED");
        return true;
    }

    // Count confirmed attendance for an event
    public synchronized int countCheckedIn(String eventId) {

        if (!isValidId(eventId)) {

            return 0;
        }

        if (confirmedCollection != null) {
            return Math.toIntExact(confirmedCollection.countDocuments(confirmedOnly(Filters.eq("eventId", eventId))));
        }
        List<String> tickets =
                findEventTicketList(eventId);

        return tickets != null
                ? tickets.size()
                : 0;
    }

    // Retrieve attendance by ticket and event
    public synchronized CheckInRecord getCheckInRecord(
            String ticketId,
            String eventId) {

        if (!isValidId(ticketId)
                || !isValidId(eventId)) {

            return null;
        }

        if (confirmedCollection != null) {
            return CheckInDocumentMapper.fromDocument(confirmedCollection.find(admissionFilter(ticketId, eventId)).first());
        }
        for (CheckInRecord record : attendanceRecords) {

            if (ticketId.equals(record.getTicketId())
                    && eventId.equals(record.getEventId())) {

                return record;
            }
        }

        return null;
    }

    // UML operation: retrieve attendance by ticket ID
    public synchronized CheckInRecord getCheckInRecord(
            String ticketId) {

        if (!isValidId(ticketId)) {

            return null;
        }

        CheckInRecord result = null;
        List<CheckInRecord> candidates = confirmedCollection == null
                ? attendanceRecords : loadRecords(Filters.eq("ticketId", ticketId));

        for (CheckInRecord record : candidates) {

            if (ticketId.equals(record.getTicketId())) {

                if (result != null) {

                    throw new IllegalStateException(
                            "Multiple records found. Specify event ID.");
                }

                result = record;
            }
        }

        return result;
    }

    // Retrieve all confirmed attendance for an event
    public synchronized List<CheckInRecord>
            getEventAttendanceRecords(String eventId) {

        List<CheckInRecord> records = new ArrayList<>();

        if (!isValidId(eventId)) {

            return records;
        }

        if (confirmedCollection != null) {
            return loadRecords(Filters.eq("eventId", eventId));
        }
        for (CheckInRecord record : attendanceRecords) {

            if (eventId.equals(record.getEventId())) {

                records.add(record);
            }
        }

        return records;
    }

    // Retrieve confirmed attendance for a specific gate
    public synchronized List<CheckInRecord>
            getGateAttendanceRecords(
                    String eventId,
                    String gateId) {

        List<CheckInRecord> records = new ArrayList<>();

        if (!isValidId(eventId)
                || !isValidId(gateId)) {

            return records;
        }

        if (confirmedCollection != null) {
            return loadRecords(Filters.and(Filters.eq("eventId", eventId), Filters.eq("gateId", gateId)));
        }
        for (CheckInRecord record : attendanceRecords) {

            if (eventId.equals(record.getEventId())
                    && gateId.equals(record.getGateId())) {

                records.add(record);
            }
        }

        return records;
    }

    // Retrieve check-in time for a specific event
    public synchronized LocalDateTime getCheckInTime(
            String ticketId,
            String eventId) {

        CheckInRecord record =
                getCheckInRecord(ticketId, eventId);

        return record != null
                ? record.getCheckInTime()
                : null;
    }

    // UML operation: retrieve check-in time by ticket ID
    public synchronized LocalDateTime getCheckInTime(
            String ticketId) {

        CheckInRecord record =
                getCheckInRecord(ticketId);

        return record != null
                ? record.getCheckInTime()
                : null;
    }

    // Return a copy of the attendance list
    public synchronized List<CheckInRecord>
            getAttendanceRecords() {

        if (confirmedCollection != null) {
            return loadRecords(new Document());
        }
        return new ArrayList<>(attendanceRecords);
    }

    // Return a copy of the reconciliation outcomes
    public synchronized ArrayList<KeyValuePair<String, String>>
            getReconciliationOutcomes() {

        ArrayList<KeyValuePair<String, String>> copy = new ArrayList<>();
        if (confirmedCollection != null) {
            for (Document doc : confirmedCollection.find(Filters.eq("checkInMode", "OFFLINE"))) {
                copy.add(new KeyValuePair<>(doc.getString("_id"), doc.getString("recordStatus")));
            }
            return copy;
        }
        for (KeyValuePair<String, String> entry : reconciliationOutcomes) {
            copy.add(new KeyValuePair<>(entry.getKey(), entry.getValue()));
        }
        return copy;
    }

    /*
     * Remaining UML operations:
     *
     * handleTicketScan()
     * synchronizeProvisionalRecords()
     * reconcileProvisionalCheckIn()
     *
     * These operations will be implemented after
     * creating TicketCheckInProcess and its subclasses.
     */
}