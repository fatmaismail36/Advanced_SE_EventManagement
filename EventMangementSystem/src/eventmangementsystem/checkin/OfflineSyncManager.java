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
import eventmangementsystem.util.KeyValuePair;
import eventmangementsystem.rmi.dto.ValidationCacheDTO;
import eventmangementsystem.rmi.dto.CachedTicketDTO;
import eventmangementsystem.rmi.dto.CachedStaffAssignmentDTO;
import eventmangementsystem.rmi.dto.OfflineCheckInRecordDTO;
import eventmangementsystem.rmi.interfaces.RemoteCheckInService;
import java.rmi.RemoteException;
import java.time.Instant;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Objects;
import eventmangementsystem.rmi.dto.OfflineCheckInBatchDTO;
import eventmangementsystem.rmi.dto.SynchronizationResultDTO;
import eventmangementsystem.rmi.dto.ScanResultDTO;
import java.util.UUID;
import java.time.LocalDateTime;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.JsonDeserializer;
import com.mongodb.WriteConcern;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;
public class OfflineSyncManager {

    // Pending provisional attendance records
    private final ArrayList<CheckInRecord> pendingOfflineScans;

    // Preserve original offline scan metadata
    private final ArrayList<OfflineCheckInRecordDTO> pendingScanDetails;

    // Admissions known to be confirmed by the server, including duplicate conflicts.
    private final ArrayList<KeyValuePair<String, String>> confirmedOfflineAdmissions = new ArrayList<>();

    // Synchronization conflicts
    private final ArrayList<KeyValuePair<String, String>> syncConflicts;

    // Synchronization retry counters
    private final ArrayList<KeyValuePair<String, Integer>> retryCounts;

    private final int maxRetryAttempts;

    private Instant lastSyncAt;

    private String syncStatus;

    // Event-specific validation caches
    private final ArrayList<ValidationCacheDTO> validationCaches;

    private final int maxCacheAgeMinutes;

    // Pending offline audit entries
    private final ArrayList<
    ArrayList<KeyValuePair<String, String>>> pendingAuditEntries;

    // Original cache generation time for each offline scan
    private final ArrayList<KeyValuePair<String, Instant>>
    pendingCacheGenerationTimes = new ArrayList<>();

    // The current entrance device and staff session
    private String sessionId;

    private String deviceId;

    private String activeStaffId;

    // Batch currently awaiting a server response
    private OfflineCheckInBatchDTO activeBatch;

    // Prevent overlapping synchronization requests
    private boolean synchronizationInProgress;

    // Optional local-only persistence, isolated from generic database sync.
    private MongoCollection<Document> stateCollection;

    private String storageDeviceId;

    private long stateRevision;

    private boolean storageFailed;

    private static final Gson STATE_JSON = new GsonBuilder() .serializeNulls()
    .registerTypeAdapter(Instant.class, (JsonSerializer<Instant>) (value, type, context) ->
        new JsonPrimitive(value.toString())) .registerTypeAdapter(Instant.class,
        (JsonDeserializer<Instant>) (value, type, context) -> Instant.parse(value.getAsString()))
    .create();

    private static class PendingSnapshot {
        String eventId;
        Instant cacheGeneratedAt;
        OfflineCheckInRecordDTO details;
    }

    private static class LocalSnapshot {
        String staffId;
        Instant lastSyncAt;
        ArrayList<PendingSnapshot> pending = new ArrayList<>();
        ArrayList<ValidationCacheDTO> caches = new ArrayList<>();
        ArrayList<KeyValuePair<String, String>> confirmed = new ArrayList<>();
        ArrayList<KeyValuePair<String, String>> conflicts = new ArrayList<>();
        ArrayList<KeyValuePair<String, Integer>> retries = new ArrayList<>();
        ArrayList<ArrayList<KeyValuePair<String, String>>> audits = new ArrayList<>();
    }

    // Pass a dedicated LOCAL database, never the shared database.
    public OfflineSyncManager(MongoDatabase localOfflineDatabase,
        String deviceId, int maxRetryAttempts, int maxCacheAgeMinutes) {
        this(maxRetryAttempts, maxCacheAgeMinutes);
        Objects.requireNonNull(localOfflineDatabase, "Local offline database required");
        if (!isValidId(deviceId)) {
            throw new IllegalArgumentException("Device ID required");
        }
        storageDeviceId = deviceId;
        this.deviceId = deviceId;
        stateCollection = localOfflineDatabase.getCollection("offline_checkin_state")
        .withWriteConcern(WriteConcern.JOURNALED);
        Document saved = stateCollection.find(Filters.eq("_id", deviceId)).first();
        if (saved == null) {
            stateCollection.insertOne(new Document("_id", deviceId)
                .append("revision", 0L).append("schemaVersion", 1)
                .append("state", STATE_JSON.toJson(new LocalSnapshot())));
        } else {
            if (!Integer.valueOf(1).equals(saved.getInteger("schemaVersion"))) {
                throw new IllegalStateException("Unsupported offline state schema");
            }
            stateRevision = saved.getLong("revision");
            restoreSnapshot(STATE_JSON.fromJson(saved.getString("state"), LocalSnapshot.class));
        }
    }

    private void restoreSnapshot(LocalSnapshot state) {
        Objects.requireNonNull(state, "Offline state is missing");
        activeStaffId = state.staffId;
        lastSyncAt = state.lastSyncAt;
        validationCaches.addAll(state.caches);
        confirmedOfflineAdmissions.addAll(state.confirmed);
        syncConflicts.addAll(state.conflicts);
        retryCounts.addAll(state.retries);
        pendingAuditEntries.addAll(state.audits);
        for (PendingSnapshot entry : state.pending) {
            OfflineCheckInRecordDTO d = entry.details;
            CheckInRecord record = new CheckInRecord(d.getRecordId(),
                d.getTicketId(), entry.eventId, d.getGateId(), d.getZoneId(),
                d.getStaffId(), LocalDateTime.ofInstant(d.getScanTime(), ZoneOffset.UTC), "OFFLINE");
            pendingOfflineScans.add(record);
            pendingScanDetails.add(d);
            pendingCacheGenerationTimes.add(new KeyValuePair<>(d.getRecordId(), entry.cacheGeneratedAt));
        }
        // A crash during transmission leaves the original records queued.
        // A session token is never restored from disk.
        updateSynchronizationStatus();
    }

    private void requireHealthyStorage() {
        if (storageFailed) {
            throw new IllegalStateException("Offline storage failed; recreate manager before continuing");
        }
    }

    private void persistSnapshot() {
        if (stateCollection == null) return;
        requireHealthyStorage();
        try {
            LocalSnapshot state = new LocalSnapshot();
            state.staffId = activeStaffId;
            state.lastSyncAt = lastSyncAt;
            state.caches.addAll(validationCaches);
            state.confirmed.addAll(confirmedOfflineAdmissions);
            state.conflicts.addAll(syncConflicts);
            state.retries.addAll(retryCounts);
            state.audits.addAll(pendingAuditEntries);
            for (CheckInRecord record : pendingOfflineScans) {
                PendingSnapshot entry = new PendingSnapshot();
                entry.eventId = record.getEventId();
                entry.details = Objects.requireNonNull(findPendingScanDetails(record.getRecordId()));
                entry.cacheGeneratedAt = Objects.requireNonNull(findOriginalCacheGeneration(record.getRecordId()));
                state.pending.add(entry);
            }
            long nextRevision = stateRevision + 1;
            Document replacement = new Document("_id", storageDeviceId)
            .append("revision", nextRevision).append("schemaVersion", 1)
            .append("state", STATE_JSON.toJson(state));
            // Atomic compare-and-replace prevents a stale manager overwriting newer state.
            if (stateCollection.replaceOne(Filters.and(Filters.eq("_id", storageDeviceId),
                Filters.eq("revision", stateRevision)), replacement).getMatchedCount() != 1) {
                throw new IllegalStateException("Offline state changed by another manager");
            }
            stateRevision = nextRevision;
        } catch (RuntimeException e) {
            storageFailed = true;
            throw new IllegalStateException("Offline state could not be safely saved", e);
        }
    }

    public OfflineSyncManager() {
        this(3, 60);
    }

    public OfflineSyncManager( int maxRetryAttempts, int maxCacheAgeMinutes) {
        if (maxRetryAttempts <= 0 || maxCacheAgeMinutes <= 0) {
            throw new IllegalArgumentException( "Configuration values must be positive");
        }
        this.maxRetryAttempts = maxRetryAttempts;
        this.maxCacheAgeMinutes = maxCacheAgeMinutes;
        pendingOfflineScans = new ArrayList<>();
        pendingScanDetails = new ArrayList<>();
        syncConflicts = new ArrayList<>();
        retryCounts = new ArrayList<>();
        validationCaches = new ArrayList<>();
        pendingAuditEntries = new ArrayList<>();
        lastSyncAt = null;
        syncStatus = "IDLE";
    }

    // Validate a required identifier
    private boolean isValidId(String id) {
        return id != null && !id.isBlank();
    }

    // Find the validation cache of an event
    private ValidationCacheDTO findValidationCache( String eventId) {
        for (ValidationCacheDTO cache : validationCaches) {
            if (eventId.equals(cache.getEventId())) {
                return cache;
            }
        }
        return null;
    }

    private static ArrayList<KeyValuePair<String, String>> copyPairs(
        ArrayList<KeyValuePair<String, String>> source) {
        ArrayList<KeyValuePair<String, String>> copy = new ArrayList<>();
        for (KeyValuePair<String, String> field : source) {
            copy.add(new KeyValuePair<>(field.getKey(), field.getValue()));
        }
        return copy;
    }

    // Copy a cached ticket
    private CachedTicketDTO copyCachedTicket( CachedTicketDTO original) {
        CachedTicketDTO copy = new CachedTicketDTO();
        copy.setTicketId(original.getTicketId());
        copy.setTicketTypeId(original.getTicketTypeId());
        copy.setQrPayloadHash(original.getQrPayloadHash());
        copy.setTicketStatus(original.getTicketStatus());
        copy.setBookingConfirmedAndPaid( original.isBookingConfirmedAndPaid());
        copy.setValidFrom(original.getValidFrom());
        copy.setValidUntil(original.getValidUntil());
        copy.setCheckedIn(original.isCheckedIn());
        return copy;
    }

    // Copy a cached staff assignment
    private CachedStaffAssignmentDTO copyStaffAssignment( CachedStaffAssignmentDTO original) {
        CachedStaffAssignmentDTO copy = new CachedStaffAssignmentDTO();
        copy.setShiftId(original.getShiftId());
        copy.setGateId(original.getGateId());
        copy.setShiftStart(original.getShiftStart());
        copy.setShiftEnd(original.getShiftEnd());
        return copy;
    }

    // Copy a complete validation cache
    private ValidationCacheDTO copyValidationCache( ValidationCacheDTO original) {
        ValidationCacheDTO copy = new ValidationCacheDTO();
        copy.setEventId(original.getEventId());
        copy.setStaffId(original.getStaffId());
        copy.setGeneratedAt(original.getGeneratedAt());
        copy.setExpiresAt(original.getExpiresAt());
        copy.setQrVerificationKey( original.getQrVerificationKey());
        ArrayList<CachedTicketDTO> tickets = new ArrayList<>();
        for (CachedTicketDTO ticket : original.getTicketRecords()) {
            tickets.add(copyCachedTicket(ticket));
        }
        copy.setTicketRecords(tickets);
        copy.setZonePermissions(copyPairs(original.getZonePermissions()));
        ArrayList<CachedStaffAssignmentDTO> assignments = new ArrayList<>();
        for (CachedStaffAssignmentDTO assignment : original.getStaffAssignments()) {
            assignments.add( copyStaffAssignment(assignment));
        }
        copy.setStaffAssignments(assignments);
        return copy;
    }

    // Validate downloaded cache structure
    private boolean isValidCache( ValidationCacheDTO cache, String expectedEventId) {
        if (cache == null) {
            return false;
        }
        if (!expectedEventId.equals(cache.getEventId()) || !isValidId(cache.getStaffId())) {
            return false;
        }
        if (cache.getGeneratedAt() == null || cache.getExpiresAt() == null) {
            return false;
        }
        if (!cache.getExpiresAt().isAfter( cache.getGeneratedAt())) {
            return false;
        }
        if (!isValidId(cache.getQrVerificationKey())) {
            return false;
        }
        if (cache.getTicketRecords() == null || cache.getZonePermissions() == null
            || cache.getStaffAssignments() == null) {
            return false;
        }
        for (CachedTicketDTO ticket : cache.getTicketRecords()) {
            if (ticket == null || !isValidId(ticket.getTicketId())) {
                return false;
            }
        }
        for (KeyValuePair<String, String> grant : cache.getZonePermissions()) {
            if (grant == null || !isValidId(grant.getKey()) || !isValidId(grant.getValue())) {
                return false;
            }
        }
        for (CachedStaffAssignmentDTO assignment : cache.getStaffAssignments()) {
            if (assignment == null || !isValidId(assignment.getShiftId())) {
                return false;
            }
        }
        return true;
    }

    // Check cache timestamps and maximum age
    private boolean isCacheTimeValid( ValidationCacheDTO cache, Instant at) {
        if (cache == null || at == null) {
            return false;
        }
        Instant generatedAt = cache.getGeneratedAt();
        Instant expiresAt = cache.getExpiresAt();
        if (generatedAt == null || expiresAt == null) {
            return false;
        }
        if (!expiresAt.isAfter(generatedAt)) {
            return false;
        }
        // Cache cannot be used before its generation
        if (at.isBefore(generatedAt)) {
            return false;
        }
        // Reject expired cache
        if (!at.isBefore(expiresAt)) {
            return false;
        }
        Duration cacheAge = Duration.between(generatedAt, at);
        Duration maximumAge = Duration.ofMinutes(maxCacheAgeMinutes);
        return cacheAge.compareTo(maximumAge) < 0;
    }

    // Store or replace an event's validation cache
    private void storeValidationCache( ValidationCacheDTO cache) {
        ValidationCacheDTO copy = copyValidationCache(cache);
        applyConfirmedAdmissions(copy);
        for (int i = 0;
            i < validationCaches.size();
            i++) {
            ValidationCacheDTO existing = validationCaches.get(i);
            if (cache.getEventId().equals( existing.getEventId())) {
                validationCaches.set(i, copy);
                return;
            }
        }
        validationCaches.add(copy);
    }

    // Download trusted validation data using Java RMI
    public synchronized boolean refreshValidationCache( String sessionId, String eventId,
        RemoteCheckInService service) {
        requireHealthyStorage();
        if (!isValidId(sessionId) || !isValidId(eventId) || service == null) {
            return false;
        }
        try {
            ValidationCacheDTO downloadedCache = service.downloadValidationCache( sessionId, eventId);
            if (!isValidCache(downloadedCache, eventId)) {
                return false;
            }
            if (!Objects.equals(this.sessionId, sessionId) || !isValidId(activeStaffId)
                || !activeStaffId.equals(downloadedCache.getStaffId())) {
                return false;
            }
            if (!isCacheTimeValid( downloadedCache, Instant.now())) {
                return false;
            }
            storeValidationCache(downloadedCache);
            persistSnapshot();
            return true;
        } catch (RemoteException e) {
            // Preserve previously downloaded data.
            // Its freshness must still be checked.
            return false;
        }
    }

    // Check whether an event's cache is fresh
    public synchronized boolean isCacheFresh( String eventId, Instant at) {
        requireHealthyStorage();
        if ((stateCollection != null && sessionId == null) || !isValidId(eventId) || at == null) {
            return false;
        }
        ValidationCacheDTO cache = findValidationCache(eventId);
        return isCacheTimeValid(cache, at);
    }

    // Convenience overload using the current time
    public synchronized boolean isCacheFresh( String eventId) {
        requireHealthyStorage();
        return isCacheFresh( eventId, Instant.now());
    }

    // Retrieve a defensive copy of a fresh cache
    public synchronized ValidationCacheDTO
    getValidationCache(String eventId) {
        requireHealthyStorage();
        if (!isCacheFresh(eventId)) {
            return null;
        }
        return copyValidationCache( findValidationCache(eventId));
    }

    // Retrieve cached tickets belonging to an event
    public synchronized ArrayList<CachedTicketDTO> getCachedTicketRecords(String eventId) {
        requireHealthyStorage();
        ValidationCacheDTO cache = getValidationCache(eventId);
        if (cache == null) {
            return new ArrayList<>();
        }
        return cache.getTicketRecords();
    }

    // Retrieve a specific cached ticket
    public synchronized CachedTicketDTO getCachedTicket( String eventId, String ticketId) {
        requireHealthyStorage();
        if (!isValidId(ticketId)) {
            return null;
        }
        for (CachedTicketDTO ticket : getCachedTicketRecords(eventId)) {
            if (ticketId.equals(ticket.getTicketId())) {
                return ticket;
            }
        }
        return null;
    }

    // Check whether a ticket exists in the fresh cache
    public synchronized boolean hasCachedTicket( String eventId, String ticketId) {
        requireHealthyStorage();
        return getCachedTicket( eventId, ticketId) != null;
    }

    // Retrieve cached zone grants
    public synchronized
    ArrayList<KeyValuePair<String, String>> getCachedZoneGrants(String eventId) {
        requireHealthyStorage();
        ValidationCacheDTO cache = getValidationCache(eventId);
        if (cache == null) {
            return new ArrayList<>();
        }
        return cache.getZonePermissions();
    }

    // Retrieve cached staff assignments
    public synchronized ArrayList<CachedStaffAssignmentDTO> getCachedStaffAssignments( String eventId,
        String staffId) {
        requireHealthyStorage();
        if (!isValidId(staffId)) {
            return new ArrayList<>();
        }
        ValidationCacheDTO cache = getValidationCache(eventId);
        if (cache == null || !staffId.equals(cache.getStaffId())) {
            return new ArrayList<>();
        }
        return cache.getStaffAssignments();
    }

    // Retrieve trusted public verification key
    public synchronized String getCachedVerificationKey( String eventId) {
        requireHealthyStorage();
        ValidationCacheDTO cache = getValidationCache(eventId);
        return cache != null
        ? cache.getQrVerificationKey()
        : null;
    }

    // Retrieve cache generation time
    public synchronized Instant getCacheGeneratedAt( String eventId) {
        requireHealthyStorage();
        ValidationCacheDTO cache = getValidationCache(eventId);
        return cache != null
        ? cache.getGeneratedAt()
        : null;
    }

    // Retrieve cache expiration time
    public synchronized Instant getCacheExpiresAt( String eventId) {
        requireHealthyStorage();
        ValidationCacheDTO cache = getValidationCache(eventId);
        return cache != null
        ? cache.getExpiresAt()
        : null;
    }

    // Find a pending offline record
    private CheckInRecord findPendingRecord( String recordId) {
        for (CheckInRecord record : pendingOfflineScans) {
            if (recordId.equals(record.getRecordId())) {
                return record;
            }
        }
        return null;
    }

    // Detect repeated offline admission attempts
    public synchronized boolean hasPendingCheckIn( String eventId, String ticketId) {
        requireHealthyStorage();
        if (!isValidId(eventId) || !isValidId(ticketId)) {
            return false;
        }
        for (CheckInRecord record : pendingOfflineScans) {
            if (eventId.equals(record.getEventId()) && ticketId.equals( record.getTicketId())) {
                return true;
            }
        }
        return false;
    }

    // Check whether the server established that this ticket was admitted.
    public synchronized boolean hasConfirmedOfflineCheckIn( String eventId, String ticketId) {
        requireHealthyStorage();
        if (!isValidId(eventId) || !isValidId(ticketId)) {
            return false;
        }
        for (KeyValuePair<String, String> admission : confirmedOfflineAdmissions) {
            if (eventId.equals(admission.getKey()) && ticketId.equals(admission.getValue())) {
                return true;
            }
        }
        return false;
    }

    // Check both pending and confirmed local admissions
    public synchronized boolean hasLocalCheckIn( String eventId, String ticketId) {
        requireHealthyStorage();
        return hasPendingCheckIn(eventId, ticketId) || hasConfirmedOfflineCheckIn(eventId, ticketId);
    }

    // Preserve evidence of an existing admission and update the current cached ticket.
    private void rememberConfirmedAdmission( String eventId, String ticketId) {
        if (!hasConfirmedOfflineCheckIn(eventId, ticketId)) {
            confirmedOfflineAdmissions.add( new KeyValuePair<>(eventId, ticketId));
        }
        ValidationCacheDTO cache = findValidationCache(eventId);
        if (cache != null) {
            applyConfirmedAdmissions(cache);
        }
    }

    // Prevent stale cache snapshots from undoing confirmations
    private void applyConfirmedAdmissions(ValidationCacheDTO cache) {
        for (CachedTicketDTO ticket : cache.getTicketRecords()) {
            if (hasConfirmedOfflineCheckIn( cache.getEventId(), ticket.getTicketId())) {
                ticket.setCheckedIn(true);
            }
        }
    }

    // Copy original offline scan metadata
    private OfflineCheckInRecordDTO copyScanDetails( OfflineCheckInRecordDTO original) {
        OfflineCheckInRecordDTO copy = new OfflineCheckInRecordDTO();
        copy.setRecordId(original.getRecordId());
        copy.setQrPayload(original.getQrPayload());
        copy.setTicketId(original.getTicketId());
        copy.setGateId(original.getGateId());
        copy.setZoneId(original.getZoneId());
        copy.setStaffId(original.getStaffId());
        copy.setScanTime(original.getScanTime());
        copy.setDeviceSequence( original.getDeviceSequence());
        copy.setOfflineOutcome( original.getOfflineOutcome());
        copy.setRejectionReason( original.getRejectionReason());
        return copy;
    }

    // Queue a provisional record together with its

    // original scan metadata.

    // Call only after successful offline validation.
    public synchronized String queueOfflineCheckIn( CheckInRecord record,
        OfflineCheckInRecordDTO scanDetails) {
        requireHealthyStorage();
        if (record == null || scanDetails == null) {
            throw new IllegalArgumentException( "Record and scan details are required");
        }
        if (!record.isProvisional() || !"OFFLINE".equals( record.getCheckInMode())) {
            throw new IllegalArgumentException( "Only provisional offline records are allowed");
        }
        if (!isValidId(record.getRecordId()) || !isValidId(record.getEventId())
            || !isValidId(record.getTicketId()) || !isValidId(record.getGateId())
            || !isValidId(record.getStaffId())) {
            throw new IllegalArgumentException( "Required record information is missing");
        }
        if (record.getCheckInTime() == null || scanDetails.getScanTime() == null
            || !isValidId(scanDetails.getQrPayload()) || scanDetails.getDeviceSequence() <= 0) {
            throw new IllegalArgumentException( "Original scan metadata is incomplete");
        }
        if (!"PROVISIONAL".equals( scanDetails.getOfflineOutcome())) {
            throw new IllegalArgumentException( "Invalid offline outcome");
        }
        if (!Objects.equals( record.getRecordId(), scanDetails.getRecordId()) || !Objects.equals(
            record.getTicketId(), scanDetails.getTicketId()) || !Objects.equals( record.getGateId(),
            scanDetails.getGateId()) || !Objects.equals( record.getZoneId(), scanDetails.getZoneId())
            || !Objects.equals( record.getStaffId(), scanDetails.getStaffId())) {
            throw new IllegalArgumentException( "Record and scan metadata do not match");
        }
        // Both timestamps must describe the original scan.
        // CheckInRecord LocalDateTime is assumed to use UTC.
        if (!record.getCheckInTime() .toInstant(ZoneOffset.UTC) .equals(scanDetails.getScanTime())) {
            throw new IllegalArgumentException( "Original scan timestamps do not match");
        }
        // Ensure the correct event and staff cache
        // was valid at the original scan time.
        ValidationCacheDTO cache = findValidationCache(record.getEventId());
        if (!isCacheTimeValid( cache, scanDetails.getScanTime()) || !record.getStaffId().equals(
            cache.getStaffId())) {
            throw new IllegalStateException( "No valid cache for this event and staff member");
        }
        // Prevent duplicate record identifiers
        if (findPendingRecord( record.getRecordId()) != null) {
            throw new IllegalStateException( "Record ID is already queued");
        }
        // Prevent repeated offline admissions
        if (hasLocalCheckIn( record.getEventId(), record.getTicketId())) {
            throw new IllegalStateException( "Ticket already has a pending or confirmed local check-in");
        }
        // Ensure the manager belongs to the original staff member
        if (!isValidId(sessionId) || !isValidId(activeStaffId)
            || !activeStaffId.equals(record.getStaffId()) || !isValidId(deviceId)) {
            throw new IllegalStateException( "Synchronization context is not configured");
        }
        pendingOfflineScans.add(record);
        pendingScanDetails.add(copyScanDetails(scanDetails));
        // Preserve the original cache generation timestamp.
        pendingCacheGenerationTimes.add(new KeyValuePair<>(
            record.getRecordId(), cache.getGeneratedAt()));
        if (!synchronizationInProgress) {
            syncStatus = "PENDING";
        }
        persistSnapshot();
        return record.getRecordId();
    }

    // Retrieve pending provisional attendance records
    public synchronized ArrayList<CheckInRecord> getPendingOfflineScans() {
        requireHealthyStorage();
        return new ArrayList<>(pendingOfflineScans);
    }

    // Retrieve original pending scan metadata
    public synchronized ArrayList<OfflineCheckInRecordDTO> getPendingScanDetails() {
        requireHealthyStorage();
        ArrayList<OfflineCheckInRecordDTO> copy = new ArrayList<>();
        for (OfflineCheckInRecordDTO details : pendingScanDetails) {
            copy.add(copyScanDetails(details));
        }
        return copy;
    }

    // Queue an offline audit entry
    public synchronized void queueAuditEntry( ArrayList<KeyValuePair<String, String>> entry) {
        requireHealthyStorage();
        if (entry == null || entry.isEmpty()) {
            throw new IllegalArgumentException( "Audit entry cannot be empty");
        }
        for (KeyValuePair<String, String> field : entry) {
            if (field == null || !isValidId(field.getKey())) {
                throw new IllegalArgumentException( "Invalid audit field");
            }
        }
        pendingAuditEntries.add(copyPairs(entry));
        persistSnapshot();
    }

    // Retrieve queued audit entries
    public synchronized
    ArrayList<ArrayList<KeyValuePair<String, String>>> getPendingAuditEntries() {
        requireHealthyStorage();
        ArrayList<ArrayList<KeyValuePair<String, String>>> copy = new ArrayList<>();
        for (ArrayList<KeyValuePair<String, String>> entry : pendingAuditEntries) {
            copy.add(copyPairs(entry));
        }
        return copy;
    }

    // Retrieve current synchronization status
    public synchronized String getSyncStatus() {
        requireHealthyStorage();
        return syncStatus;
    }

    public synchronized Instant getLastSyncAt() {
        requireHealthyStorage();
        return lastSyncAt;
    }

    public int getMaxRetryAttempts() {
        return maxRetryAttempts;
    }

    public int getMaxCacheAgeMinutes() {
        return maxCacheAgeMinutes;
    }

    // Configure the current synchronization context
    public synchronized void configureSynchronization( String sessionId, String deviceId,
        String staffId) {
        requireHealthyStorage();
        if (!isValidId(sessionId) || !isValidId(deviceId) || !isValidId(staffId)) {
            throw new IllegalArgumentException( "Invalid synchronization context");
        }
        if (synchronizationInProgress) {
            throw new IllegalStateException( "Synchronization is in progress");
        }
        if (storageDeviceId != null && !storageDeviceId.equals(deviceId)) {
            throw new IllegalArgumentException("Persistent manager is bound to its original device");
        }
        // Do not transfer pending records to another
        // staff member or entrance device.
        if (!pendingOfflineScans.isEmpty()) {
            if (!Objects.equals(this.deviceId, deviceId) || !Objects.equals(
                this.activeStaffId, staffId)) {
                throw new IllegalStateException( "Pending records belong to another context");
            }
        }
        // Prevent reuse of the previous staff member's cache
        if (!Objects.equals(this.activeStaffId, staffId)) {
            validationCaches.clear();
        }
        this.sessionId = sessionId;
        this.deviceId = deviceId;
        this.activeStaffId = staffId;
        // A previously prepared batch must use the new session
        activeBatch = null;
        persistSnapshot();
    }

    // Retrieve the original cache generation timestamp
    private Instant findOriginalCacheGeneration(String recordId) {
        int index = findPairIndex(pendingCacheGenerationTimes, recordId);
        return index < 0 ? null : pendingCacheGenerationTimes.get(index).getValue();
    }

    // Find original offline scan metadata
    private OfflineCheckInRecordDTO findPendingScanDetails( String recordId) {
        for (OfflineCheckInRecordDTO details : pendingScanDetails) {
            if (recordId.equals(details.getRecordId())) {
                return details;
            }
        }
        return null;
    }

    // Retrieve retry count for a pending record
    public synchronized int getRetryCount(String recordId) {
        requireHealthyStorage();
        int index = findPairIndex(retryCounts, recordId);
        return index < 0 ? 0 : retryCounts.get(index).getValue();
    }

    // Increment retry count
    private void incrementRetryCount(String recordId) {
        int index = findPairIndex(retryCounts, recordId);
        if (index < 0) {
            retryCounts.add(new KeyValuePair<>(recordId, 1));
        } else {
            retryCounts.set(index, new KeyValuePair<>(recordId, retryCounts.get(index).getValue() + 1));
        }
    }

    // Search lists whose keys are unique, such as retry counters and scan metadata.
    private static <V> int findPairIndex(ArrayList<KeyValuePair<String, V>> entries, String key) {
        for (int i = 0; i < entries.size(); i++) {
            if (Objects.equals(key, entries.get(i).getKey())) {
                return i;
            }
        }
        return -1;
    }

    // Remove retry counter for a processed record
    private void removeRetryCount(String recordId) {
        retryCounts.removeIf(entry -> recordId.equals(entry.getKey()));
    }

    // Determine whether a record is eligible for retry
    private boolean canRetry(String recordId) {
        return getRetryCount(recordId)
        < maxRetryAttempts;
    }

    // Remove repeated record IDs from a candidate list
    private ArrayList<CheckInRecord> reconcileDuplicateRecords( ArrayList<CheckInRecord> records) {
        ArrayList<CheckInRecord> uniqueRecords = new ArrayList<>();
        ArrayList<String> recordIds = new ArrayList<>();
        for (CheckInRecord record : records) {
            if (record == null || !isValidId(record.getRecordId())) {
                continue;
            }
            if (!recordIds.contains(record.getRecordId())) {
                recordIds.add(record.getRecordId());
                uniqueRecords.add(record);
            }
        }
        return uniqueRecords;
    }

    // Build a synchronization batch
    public synchronized OfflineCheckInBatchDTO buildSyncBatch() {
        requireHealthyStorage();
        if (synchronizationInProgress) {
            throw new IllegalStateException( "Synchronization is already in progress");
        }
        if (!isValidId(sessionId) || !isValidId(deviceId) || !isValidId(activeStaffId)) {
            throw new IllegalStateException( "Synchronization context is not configured");
        }
        if (pendingOfflineScans.isEmpty()) {
            return null;
        }
        ArrayList<CheckInRecord> uniqueRecords = reconcileDuplicateRecords( pendingOfflineScans);
        CheckInRecord firstRecord = null;
        // Find the first record eligible for synchronization
        for (CheckInRecord record : uniqueRecords) {
            if (!record.isProvisional() || !activeStaffId.equals( record.getStaffId())
                || !canRetry(record.getRecordId())) {
                continue;
            }
            if (findPendingScanDetails( record.getRecordId()) == null || findOriginalCacheGeneration(
                record.getRecordId()) == null) {
                continue;
            }
            firstRecord = record;
            break;
        }
        if (firstRecord == null) {
            return null;
        }
        String eventId = firstRecord.getEventId();
        String staffId = firstRecord.getStaffId();
        Instant originalCacheGeneratedAt = findOriginalCacheGeneration( firstRecord.getRecordId());
        ArrayList<OfflineCheckInRecordDTO> batchRecords = new ArrayList<>();
        // Collect compatible pending records
        for (CheckInRecord record : uniqueRecords) {
            if (!record.isProvisional() || !canRetry(record.getRecordId())) {
                continue;
            }
            if (!eventId.equals(record.getEventId()) || !staffId.equals(record.getStaffId())) {
                continue;
            }
            Instant recordCacheGeneratedAt = findOriginalCacheGeneration( record.getRecordId());
            if (!Objects.equals( originalCacheGeneratedAt, recordCacheGeneratedAt)) {
                continue;
            }
            OfflineCheckInRecordDTO details = findPendingScanDetails( record.getRecordId());
            if (details == null) {
                continue;
            }
            batchRecords.add( copyScanDetails(details));
        }
        if (batchRecords.isEmpty()) {
            return null;
        }
        // Preserve original device scan order
        batchRecords.sort( (first, second) -> Integer.compare( first.getDeviceSequence(),
            second.getDeviceSequence()));
        OfflineCheckInBatchDTO batch = new OfflineCheckInBatchDTO();
        batch.setBatchId( UUID.randomUUID().toString());
        batch.setSessionId(sessionId);
        batch.setEventId(eventId);
        batch.setDeviceId(deviceId);
        batch.setStaffId(staffId);
        batch.setCacheGeneratedAt( originalCacheGeneratedAt);
        batch.setSentAt(Instant.now());
        batch.setRecords(batchRecords);
        return batch;
    }

    // Check whether a record belongs to a submitted batch
    private boolean belongsToBatch( OfflineCheckInBatchDTO batch, String recordId) {
        if (batch == null || batch.getRecords() == null || !isValidId(recordId)) {
            return false;
        }
        for (OfflineCheckInRecordDTO record : batch.getRecords()) {
            if (recordId.equals(record.getRecordId())) {
                return true;
            }
        }
        return false;
    }

    // Record a failed attempt for each submitted record
    private void markBatchAttemptFailed( OfflineCheckInBatchDTO batch) {
        if (batch == null || batch.getRecords() == null) {
            return;
        }
        for (OfflineCheckInRecordDTO details : batch.getRecords()) {
            if (findPendingRecord( details.getRecordId()) != null) {
                incrementRetryCount( details.getRecordId());
            }
        }
        updateSynchronizationStatus();
    }

    // Send a batch to the remote server
    public SynchronizationResultDTO
    synchronizeOfflineRecords( RemoteCheckInService service) {
        if (service == null) {
            throw new IllegalArgumentException( "Remote service is required");
        }
        OfflineCheckInBatchDTO batch;
        synchronized (this) {
            if (synchronizationInProgress) {
                throw new IllegalStateException( "Synchronization is already in progress");
            }
            batch = buildSyncBatch();
            if (batch == null) {
                updateSynchronizationStatus();
                return null;
            }
            activeBatch = batch;
            synchronizationInProgress = true;
            syncStatus = "SYNCING";
        }
        try {
            // Remote call is performed outside the local lock
            SynchronizationResultDTO result = service.synchronizeOfflineRecords(batch);
            synchronized (this) {
                if (!isValidBatchResponse(batch, result)) {
                    markBatchAttemptFailed(batch);
                    return null;
                }
                applySyncResult(result);
                lastSyncAt = Instant.now();
                return result;
            }
        } catch (RemoteException e) {
            synchronized (this) {
                // Preserve all unresolved offline records
                markBatchAttemptFailed(batch);
            }
            return null;
        } finally {
            synchronized (this) {
                synchronizationInProgress = false;
                activeBatch = null;
                updateSynchronizationStatus();
                if (!storageFailed) persistSnapshot();
            }
        }
    }

    // Check for an unambiguous response for one record
    private ScanResultDTO findUniqueRecordResult( SynchronizationResultDTO result, String recordId) {
        ScanResultDTO matchingResult = null;
        for (ScanResultDTO recordResult : result.getRecordResults()) {
            if (recordResult == null || !recordId.equals( recordResult.getRecordId())) {
                continue;
            }
            if (matchingResult != null) {
                // Ambiguous response: retain the pending scan
                return null;
            }
            matchingResult = recordResult;
        }
        return matchingResult;
    }

    // Shared response-envelope validation for transport and result handling.
    private boolean isValidBatchResponse(OfflineCheckInBatchDTO batch, SynchronizationResultDTO result) {
        return batch != null && result != null && Objects.equals(batch.getBatchId(), result.getBatchId())
        && result.getRecordResults() != null
        && result.getReceivedAt() != null && result.getCompletedAt() != null
        && !result.getCompletedAt().isBefore(result.getReceivedAt());
    }

    // A terminal acknowledgement must identify the exact scan and preserve its time.

    // A stored decision returned on retry may predate this batch's receivedAt.
    private boolean isConsistentTerminalResult(OfflineCheckInRecordDTO submitted,
        ScanResultDTO result, Instant completedAt) {
        if (!Objects.equals(submitted.getRecordId(), result.getRequestId())
            || !Objects.equals(submitted.getRecordId(), result.getRecordId())
            || !Objects.equals(submitted.getTicketId(), result.getTicketId())
            || !Objects.equals(submitted.getScanTime(), result.getCheckInTime())
            || result.getReconciledAt() == null || result.getReconciledAt().isAfter(completedAt)) {
            return false;
        }
        String status = result.getCheckInStatus();
        if ("CONFIRMED".equals(status)) {
            return result.isValid() && !result.getReconciledAt().isBefore(submitted.getScanTime())
            && !isValidId(result.getRejectionReason());
        }
        // A negative decision can concern an invalid/future claimed scan time.
        return !result.isValid() && isValidId(result.getRejectionReason())
        && ("CONFLICT".equals(status) || "REJECTED_ON_SYNC".equals(status) || "REJECTED".equals(status));
    }

    // Apply synchronization outcomes from the server
    public synchronized void applySyncResult( SynchronizationResultDTO result) {
        requireHealthyStorage();
        if (!isValidBatchResponse(activeBatch, result)) {
            return;
        }
        // Process only records belonging to the submitted batch
        for (OfflineCheckInRecordDTO submittedRecord : activeBatch.getRecords()) {
            String recordId = submittedRecord.getRecordId();
            CheckInRecord pendingRecord = findPendingRecord(recordId);
            if (pendingRecord == null) {
                continue;
            }
            ScanResultDTO recordResult = findUniqueRecordResult( result, recordId);
            // Missing or ambiguous results remain queued
            if (recordResult == null) {
                incrementRetryCount(recordId);
                continue;
            }
            String status = recordResult.getCheckInStatus();
            if (!isConsistentTerminalResult(submittedRecord, recordResult, result.getCompletedAt())) {
                incrementRetryCount(recordId);
                continue;
            }
            if ("CONFIRMED".equals(status)) {
                // The server's confirmation is authoritative.
                // Do not generate a new reconciliation time.
                rememberConfirmedAdmission( pendingRecord.getEventId(), pendingRecord.getTicketId());
                markRecordSynchronized(recordId);
            } else {
                // Only an explicit duplicate-admission conflict establishes
                // that the ticket already has an authoritative admission.
                if ("CONFLICT".equals(status)
                    && "TICKET_ALREADY_CHECKED_IN".equals(recordResult.getRejectionReason())) {
                    rememberConfirmedAdmission(pendingRecord.getEventId(), pendingRecord.getTicketId());
                }
                handleSyncConflict(recordId, status);
                markRecordSynchronized(recordId);
            }
        }
        updateSynchronizationStatus();
    }

    // Store a synchronization conflict or rejection
    public synchronized String handleSyncConflict( String scanId, String serverStatus) {
        requireHealthyStorage();
        if (!isValidId(scanId) || !isValidId(serverStatus)) {
            throw new IllegalArgumentException( "Invalid conflict information");
        }
        if (!"CONFLICT".equals(serverStatus) && !"REJECTED_ON_SYNC".equals(serverStatus)
            && !"REJECTED".equals(serverStatus)) {
            throw new IllegalArgumentException( "Unsupported conflict status");
        }
        String normalizedStatus = serverStatus;
        if ("REJECTED".equals(serverStatus)) {
            normalizedStatus = "REJECTED_ON_SYNC";
        }
        // Update an existing outcome rather than duplicate it
        int index = findPairIndex(syncConflicts, scanId);
        KeyValuePair<String, String> outcome = new KeyValuePair<>(scanId, normalizedStatus);
        if (index < 0) {
            syncConflicts.add(outcome);
        } else {
            syncConflicts.set(index, outcome);
        }
        if (!synchronizationInProgress) persistSnapshot();
        return normalizedStatus;
    }

    // Remove a terminally processed record from the queue
    private boolean markRecordSynchronized(String scanId) {
        // Do not remove records that were not submitted.
        if (!belongsToBatch(activeBatch, scanId)) {
            return false;
        }
        boolean removed = pendingOfflineScans.removeIf(record -> scanId.equals(record.getRecordId()));
        pendingScanDetails.removeIf(details -> scanId.equals(details.getRecordId()));
        pendingCacheGenerationTimes.removeIf(entry -> scanId.equals(entry.getKey()));
        removeRetryCount(scanId);
        return removed;
    }

    // Determine retry eligibility for unresolved scans
    public synchronized
    ArrayList<KeyValuePair<String, String>> retryFailedSynchronization() {
        requireHealthyStorage();
        ArrayList<KeyValuePair<String, String>> results = new ArrayList<>();
        for (CheckInRecord record : pendingOfflineScans) {
            String recordId = record.getRecordId();
            String retryStatus;
            if (canRetry(recordId)) {
                retryStatus = "READY_FOR_RETRY";
            } else {
                retryStatus = "MAX_RETRIES_REACHED";
            }
            results.add( new KeyValuePair<>( recordId, retryStatus));
        }
        return results;
    }

    // Explicitly retry a record that needs manual intervention
    public synchronized boolean resetRetryCount( String recordId) {
        requireHealthyStorage();
        if (synchronizationInProgress || !isValidId(recordId) || findPendingRecord(recordId) == null) {
            return false;
        }
        removeRetryCount(recordId);
        updateSynchronizationStatus();
        persistSnapshot();
        return true;
    }

    // Retrieve synchronization conflicts using the UML structure
    public synchronized
    ArrayList<ArrayList<KeyValuePair<String, String>>> getSyncConflicts() {
        requireHealthyStorage();
        ArrayList<ArrayList<KeyValuePair<String, String>>> results = new ArrayList<>();
        for (KeyValuePair<String, String> conflict : syncConflicts) {
            ArrayList<KeyValuePair<String, String>> entry = new ArrayList<>();
            entry.add(new KeyValuePair<>( "recordId", conflict.getKey()));
            entry.add(new KeyValuePair<>( "serverStatus", conflict.getValue()));
            results.add(entry);
        }
        return results;
    }

    // Update the overall synchronization status
    private void updateSynchronizationStatus() {
        if (pendingOfflineScans.isEmpty()) {
            if (!syncConflicts.isEmpty()) {
                syncStatus = "COMPLETED_WITH_CONFLICTS";
            } else if (lastSyncAt != null) {
                syncStatus = "SYNCHRONIZED";
            } else {
                syncStatus = "IDLE";
            }
            return;
        }
        boolean retryAvailable = false;
        boolean failedAttempts = false;
        for (CheckInRecord record : pendingOfflineScans) {
            if (canRetry(record.getRecordId())) {
                retryAvailable = true;
            }
            if (getRetryCount(record.getRecordId()) > 0) {
                failedAttempts = true;
            }
        }
        if (!retryAvailable) {
            syncStatus = "RETRY_LIMIT_REACHED";
        } else if (failedAttempts) {
            syncStatus = "RETRY_PENDING";
        } else {
            syncStatus = "PENDING";
        }
    }

    // Verify the locally configured staff session
    public synchronized boolean matchesSynchronizationContext( String sessionId, String staffId) {
        requireHealthyStorage();
        return isValidId(sessionId) && isValidId(staffId) && isValidId(deviceId)
        && Objects.equals(this.sessionId, sessionId) && Objects.equals(this.activeStaffId, staffId);
    }
}
