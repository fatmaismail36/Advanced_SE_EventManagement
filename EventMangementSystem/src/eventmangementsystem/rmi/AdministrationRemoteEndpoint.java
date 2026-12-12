package eventmangementsystem.rmi;

import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.auth.AuthorizationService;
import eventmangementsystem.auth.RolePermissionManager;
import eventmangementsystem.auth.UserAccountManager;
import eventmangementsystem.model.User;
import eventmangementsystem.rmi.interfaces.RemoteAdministrationService;
import eventmangementsystem.util.KeyValuePair;

import java.rmi.RemoteException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Server-side implementation of RemoteAdministrationService.
 *
 * Uses the shared services created by EventManagementServer. Every
 * operation validates the session, derives the acting user from it and
 * checks the permission on the server; the GUI's own checks are only for
 * display. Account data goes out as safe summaries (no password hash).
 *
 * @author Nany
 */
final class AdministrationRemoteEndpoint
        implements RemoteAdministrationService {

    private static final String MANAGE_USERS = "MANAGE_USERS";
    private static final String MANAGE_ROLES = "MANAGE_ROLES";
    private static final String VIEW_AUDIT_LOGS = "VIEW_AUDIT_LOGS";
    private static final String INVESTIGATE_SCANS = "INVESTIGATE_SCANS";

    private final AuthorizationService authorizationService;
    private final UserAccountManager userAccountManager;
    private final RolePermissionManager rolePermissionManager;
    private final AuditLogService auditLogService;

    AdministrationRemoteEndpoint(
            AuthorizationService authorizationService,
            UserAccountManager userAccountManager,
            RolePermissionManager rolePermissionManager,
            AuditLogService auditLogService) {

        this.authorizationService = authorizationService;
        this.userAccountManager = userAccountManager;
        this.rolePermissionManager = rolePermissionManager;
        this.auditLogService = auditLogService;
    }

    // =====================================================
    // User accounts
    // =====================================================

    @Override
    public ArrayList<ArrayList<KeyValuePair<String, String>>>
            listUsers(String sessionId) throws RemoteException {

        requirePermission(sessionId, MANAGE_USERS);

        return toSummaries(userAccountManager.listUserAccounts());
    }

    @Override
    public ArrayList<ArrayList<KeyValuePair<String, String>>>
            searchUsers(String sessionId, String keyword)
            throws RemoteException {

        requirePermission(sessionId, MANAGE_USERS);

        if (keyword == null || keyword.isBlank()) {
            return toSummaries(userAccountManager.listUserAccounts());
        }

        return toSummaries(userAccountManager.searchUsers(keyword));
    }

    @Override
    public Boolean updateUserProfile(String sessionId, String userId,
            String fullName, String email) throws RemoteException {

        String actorId = requirePermission(sessionId, MANAGE_USERS);
        User target = requireUser(userId);
        requireMayModify(actorId, target, false);

        ArrayList<KeyValuePair<String, String>> changes = new ArrayList<>();

        if (fullName != null && !fullName.isBlank()) {
            changes.add(new KeyValuePair<>("fullName", fullName.trim()));
        }

        if (email != null && !email.isBlank()) {
            changes.add(new KeyValuePair<>("email", email.trim()));
        }

        boolean ok = Boolean.TRUE.equals(
                userAccountManager.updateUserAccount(userId, changes));

        recordAdminAction(actorId, userId, "UPDATE_PROFILE", ok, null);

        return ok;
    }

    @Override
    public String createStaffAccount(String sessionId, String fullName, String email,
            String password, String accountType, String organizationName)
            throws RemoteException {

        String actorId = requirePermission(sessionId, MANAGE_USERS);

        if (!"ENTRANCE_STAFF".equals(accountType)
                && !"EVENT_ORGANIZER".equals(accountType)) {
            return null;
        }

        String userId = userAccountManager.createStaffAccount(
                fullName, email, password, accountType, organizationName);

        if (userId == null) {
            recordAdminAction(actorId, null, "CREATE_STAFF_ACCOUNT", false, accountType);
            return null;
        }

        // The role must match the account type; undo the account if it fails
        if (!Boolean.TRUE.equals(rolePermissionManager.assignRole(userId, accountType))) {
            userAccountManager.deactivateAccount(userId);
            recordAdminAction(actorId, userId, "CREATE_STAFF_ACCOUNT", false,
                    "role could not be assigned; account deactivated");
            return null;
        }

        recordAdminAction(actorId, userId, "CREATE_STAFF_ACCOUNT", true, accountType);
        return userId;
    }

    @Override
    public Boolean activateAccount(String sessionId, String userId)
            throws RemoteException {

        String actorId = requirePermission(sessionId, MANAGE_USERS);
        User target = requireUser(userId);
        requireMayModify(actorId, target, false);

        boolean ok = Boolean.TRUE.equals(
                userAccountManager.activateAccount(userId));

        recordAdminAction(actorId, userId, "ACTIVATE_ACCOUNT", ok, null);

        return ok;
    }

    @Override
    public Boolean suspendAccount(String sessionId, String userId,
            String reason) throws RemoteException {

        String actorId = requirePermission(sessionId, MANAGE_USERS);
        User target = requireUser(userId);
        requireMayModify(actorId, target, true);

        if (reason == null || reason.isBlank()) {
            throw new RemoteException("A suspension reason is required.");
        }

        boolean ok = Boolean.TRUE.equals(
                userAccountManager.suspendAccount(userId, reason));

        if (ok) {
            // Suspended users must not keep using open sessions
            authorizationService.terminateUserSessions(userId);
        }

        recordAdminAction(actorId, userId, "SUSPEND_ACCOUNT", ok, reason);

        return ok;
    }

    @Override
    public Boolean deactivateAccount(String sessionId, String userId)
            throws RemoteException {

        String actorId = requirePermission(sessionId, MANAGE_USERS);
        User target = requireUser(userId);
        requireMayModify(actorId, target, true);

        // Soft deactivation: the document stays in MongoDB
        boolean ok = Boolean.TRUE.equals(
                userAccountManager.deactivateAccount(userId));

        if (ok) {
            authorizationService.terminateUserSessions(userId);
        }

        recordAdminAction(actorId, userId, "DEACTIVATE_ACCOUNT", ok, null);

        return ok;
    }

    // =====================================================
    // Roles and permissions
    // =====================================================

    @Override
    public ArrayList<String> listRoles(String sessionId)
            throws RemoteException {

        requirePermission(sessionId, MANAGE_ROLES);

        return new ArrayList<>(rolePermissionManager.listAvailableRoles());
    }

    @Override
    public ArrayList<String> getUserRoles(String sessionId, String userId)
            throws RemoteException {

        requirePermission(sessionId, MANAGE_ROLES);
        requireUser(userId);

        return new ArrayList<>(rolePermissionManager.getUserRoles(userId));
    }

    @Override
    public Boolean assignRole(String sessionId, String userId, String role)
            throws RemoteException {

        String actorId = requirePermission(sessionId, MANAGE_ROLES);
        requireUser(userId);

        // RolePermissionManager checks account type / role compatibility
        // (e.g. an Attendee can never become SUPER_ADMIN)
        boolean ok = Boolean.TRUE.equals(
                rolePermissionManager.assignRole(userId, role));

        recordAdminAction(actorId, userId, "ASSIGN_ROLE", ok, role);

        return ok;
    }

    @Override
    public Boolean removeRole(String sessionId, String userId, String role)
            throws RemoteException {

        String actorId = requirePermission(sessionId, MANAGE_ROLES);
        requireUser(userId);

        if (actorId.equals(userId)) {
            throw new RemoteException(
                    "You cannot remove roles from your own account.");
        }

        // SUPER_ADMIN removal is refused by RolePermissionManager
        boolean ok = Boolean.TRUE.equals(
                rolePermissionManager.removeRole(userId, role));

        recordAdminAction(actorId, userId, "REMOVE_ROLE", ok, role);

        return ok;
    }

    @Override
    public ArrayList<KeyValuePair<String, String>>
            getRolePermissionStates(String sessionId, String role)
            throws RemoteException {

        requirePermission(sessionId, MANAGE_ROLES);

        List<String> granted = rolePermissionManager.getRolePermissions(role);

        ArrayList<KeyValuePair<String, String>> states = new ArrayList<>();

        for (String permission
                : rolePermissionManager.getAllowedPermissions(role)) {

            states.add(new KeyValuePair<>(permission,
                    granted.contains(permission) ? "GRANTED" : "REVOKED"));
        }

        return states;
    }

    @Override
    public Boolean grantPermission(String sessionId, String role,
            String permission) throws RemoteException {

        String actorId = requirePermission(sessionId, MANAGE_ROLES);

        boolean ok = Boolean.TRUE.equals(
                rolePermissionManager.grantPermission(role, permission));

        recordAdminAction(actorId, null, "GRANT_PERMISSION", ok,
                role + ":" + permission);

        return ok;
    }

    @Override
    public Boolean revokePermission(String sessionId, String role,
            String permission) throws RemoteException {

        String actorId = requirePermission(sessionId, MANAGE_ROLES);

        // SUPER_ADMIN revocation is refused by RolePermissionManager
        boolean ok = Boolean.TRUE.equals(
                rolePermissionManager.revokePermission(role, permission));

        recordAdminAction(actorId, null, "REVOKE_PERMISSION", ok,
                role + ":" + permission);

        return ok;
    }

    // =====================================================
    // Audit log
    // =====================================================

    @Override
    public ArrayList<String> listAuditCategories(String sessionId)
            throws RemoteException {

        requirePermission(sessionId, VIEW_AUDIT_LOGS);

        // Same list as AuditLogService's accepted categories
        return new ArrayList<>(List.of("SECURITY", "AUTHENTICATION",
                "USER_MANAGEMENT", "CHECK_IN", "SUSPICIOUS_ACTIVITY",
                "EVENT_MANAGEMENT", "BOOKING", "PAYMENT", "SYSTEM",
                "INVESTIGATION"));
    }

    @Override
    public ArrayList<ArrayList<KeyValuePair<String, String>>>
            queryAuditLog(String sessionId, String category, String userId,
                    String searchText, String startIso, String endIso)
            throws RemoteException {

        requirePermission(sessionId, VIEW_AUDIT_LOGS);

        // Start from the category filter (or everything) ...
        List<ArrayList<KeyValuePair<String, String>>> result =
                isSet(category)
                        ? auditLogService.filterByCategory(category.trim())
                        : auditLogService.viewAuditLog(new ArrayList<>());

        // ... then keep only entries also matched by each other filter
        if (isSet(userId)) {
            result = keepCommon(result,
                    auditLogService.filterByUser(userId.trim()));
        }

        if (isSet(searchText)) {
            result = keepCommon(result,
                    auditLogService.searchAuditLog(searchText.trim()));
        }

        if (isSet(startIso) || isSet(endIso)) {

            Instant start;
            Instant end;

            try {
                start = isSet(startIso) ? Instant.parse(startIso.trim()) : Instant.EPOCH;
                end = isSet(endIso) ? Instant.parse(endIso.trim()) : Instant.now();
            } catch (DateTimeParseException e) {
                throw new RemoteException("Invalid date format.");
            }

            if (start.isAfter(end)) {
                throw new RemoteException("Start date is after end date.");
            }

            result = keepCommon(result,
                    auditLogService.filterByDateRange(start, end));
        }

        return newestFirst(result);
    }

    @Override
    public ArrayList<KeyValuePair<String, String>>
            getAuditEntry(String sessionId, String entryId)
            throws RemoteException {

        requirePermission(sessionId, VIEW_AUDIT_LOGS);

        return auditLogService.getAuditEntry(entryId);
    }

    @Override
    public String exportAuditLog(String sessionId, String format)
            throws RemoteException {

        String actorId = requirePermission(sessionId, VIEW_AUDIT_LOGS);

        if (!"CSV".equalsIgnoreCase(format)
                && !"JSON".equalsIgnoreCase(format)) {
            throw new RemoteException("Unsupported export format.");
        }

        // Sensitive fields are never stored by AuditLogService
        String export = auditLogService.exportAuditLog(format);

        recordAdminAction(actorId, null, "EXPORT_AUDIT_LOG", true,
                format.toUpperCase());

        return export;
    }

    // =====================================================
    // Suspicious activity (Chain of Responsibility results)
    // =====================================================

    @Override
    public ArrayList<ArrayList<KeyValuePair<String, String>>>
            getSuspiciousActivities(String sessionId)
            throws RemoteException {

        requirePermission(sessionId, INVESTIGATE_SCANS);

        // Read only: refreshing never runs the detection chain again
        ArrayList<KeyValuePair<String, String>> filters = new ArrayList<>();
        filters.add(new KeyValuePair<>("eventType", "SUSPICIOUS_SCAN_ACTIVITY"));
        filters.add(new KeyValuePair<>("category", "SUSPICIOUS_ACTIVITY"));

        return newestFirst(auditLogService.viewAuditLog(filters));
    }

    @Override
    public ArrayList<ArrayList<KeyValuePair<String, String>>>
            getTicketScanHistory(String sessionId, String ticketId)
            throws RemoteException {

        requirePermission(sessionId, INVESTIGATE_SCANS);

        if (!isSet(ticketId)) {
            throw new RemoteException("Ticket ID is required.");
        }

        ArrayList<ArrayList<KeyValuePair<String, String>>> history =
                new ArrayList<>(auditLogService.getTicketScanHistory(ticketId.trim()));

        // Chronological order, using the original scan time when present
        history.sort(Comparator.comparing(
                AdministrationRemoteEndpoint::scanInstant));

        return history;
    }

    @Override
    public ArrayList<ArrayList<KeyValuePair<String, String>>>
            getRelatedEntries(String sessionId, String entryId)
            throws RemoteException {

        requirePermission(sessionId, INVESTIGATE_SCANS);

        if (!isSet(entryId)) {
            return new ArrayList<>();
        }

        ArrayList<KeyValuePair<String, String>> filters = new ArrayList<>();
        filters.add(new KeyValuePair<>("relatedEntryId", entryId.trim()));

        return newestFirst(auditLogService.viewAuditLog(filters));
    }

    @Override
    public Boolean recordInvestigationFinding(String sessionId,
            String entryId, String finding) throws RemoteException {

        String actorId = requirePermission(sessionId, INVESTIGATE_SCANS);

        if (!isSet(entryId) || !isSet(finding)) {
            throw new RemoteException(
                    "An audit entry and an investigation note are required.");
        }

        return auditLogService.recordInvestigationFinding(
                entryId.trim(), finding.trim(), actorId);
    }

    // =====================================================
    // Supporting operations
    // =====================================================

    // Validate session + permission, return the acting user ID
    private String requirePermission(String sessionId, String permission)
            throws RemoteException {

        String userId = authorizationService.getSessionUser(sessionId);

        if (userId == null
                || !Boolean.TRUE.equals(
                        authorizationService.authorize(userId, permission))) {

            throw new RemoteException("Access denied.");
        }

        return userId;
    }

    private User requireUser(String userId) throws RemoteException {

        User user = isSet(userId)
                ? userAccountManager.getUserProfile(userId.trim())
                : null;

        if (user == null) {
            throw new RemoteException("User account not found.");
        }

        return user;
    }

    // Protect Super Admin accounts and the actor's own account
    private void requireMayModify(String actorId, User target,
            boolean disablesAccount) throws RemoteException {

        boolean targetIsSuperAdmin = rolePermissionManager
                .getUserRoles(target.getUserId()).contains("SUPER_ADMIN");

        if (targetIsSuperAdmin
                && !Boolean.TRUE.equals(
                        authorizationService.authorize(actorId, MANAGE_ROLES))) {

            throw new RemoteException(
                    "Only a Super Admin can modify a Super Admin account.");
        }

        if (!disablesAccount) {
            return;
        }

        if (actorId.equals(target.getUserId())) {
            throw new RemoteException(
                    "You cannot suspend or deactivate your own account.");
        }

        if (targetIsSuperAdmin && countActiveSuperAdmins() <= 1) {
            throw new RemoteException(
                    "The last active Super Admin account cannot be disabled.");
        }
    }

    private int countActiveSuperAdmins() {

        int count = 0;

        for (String id : rolePermissionManager.getUsersByRole("SUPER_ADMIN")) {

            if ("ACTIVE".equals(userAccountManager.getAccountStatus(id))) {
                count++;
            }
        }

        return count;
    }

    // Record who did an administrative change
    private void recordAdminAction(String actorId, String targetUserId,
            String action, boolean success, String detail) {

        ArrayList<KeyValuePair<String, String>> data = new ArrayList<>();
        data.add(new KeyValuePair<>("category", "USER_MANAGEMENT"));
        data.add(new KeyValuePair<>("actorId", actorId));
        data.add(new KeyValuePair<>("action", action));
        data.add(new KeyValuePair<>("status", success ? "SUCCESS" : "FAILED"));

        if (targetUserId != null) {
            data.add(new KeyValuePair<>("userId", targetUserId));
        }

        if (detail != null && !detail.isBlank()) {
            data.add(new KeyValuePair<>("reason", detail.trim()));
        }

        auditLogService.recordAuditEntry("ADMIN_ACTION", data);
    }

    // Safe account summary: never includes the password hash
    private ArrayList<ArrayList<KeyValuePair<String, String>>>
            toSummaries(List<User> users) {

        ArrayList<ArrayList<KeyValuePair<String, String>>> rows =
                new ArrayList<>();

        for (User user : users) {

            ArrayList<KeyValuePair<String, String>> row = new ArrayList<>();
            row.add(new KeyValuePair<>("userId", user.getUserId()));
            row.add(new KeyValuePair<>("fullName", user.getFullName()));
            row.add(new KeyValuePair<>("email", user.getEmail()));
            row.add(new KeyValuePair<>("accountType",
                    user.getClass().getSimpleName()));
            row.add(new KeyValuePair<>("accountStatus", user.getAccountStatus()));
            row.add(new KeyValuePair<>("createdAt",
                    user.getCreatedAt() == null ? "" : user.getCreatedAt().toString()));
            row.add(new KeyValuePair<>("roles", String.join(",",
                    rolePermissionManager.getUserRoles(user.getUserId()))));
            rows.add(row);
        }

        return rows;
    }

    private static List<ArrayList<KeyValuePair<String, String>>> keepCommon(
            List<ArrayList<KeyValuePair<String, String>>> current,
            List<ArrayList<KeyValuePair<String, String>>> other) {

        Set<String> ids = new HashSet<>();

        for (ArrayList<KeyValuePair<String, String>> entry : other) {
            ids.add(value(entry, "entryId"));
        }

        List<ArrayList<KeyValuePair<String, String>>> kept = new ArrayList<>();

        for (ArrayList<KeyValuePair<String, String>> entry : current) {
            if (ids.contains(value(entry, "entryId"))) {
                kept.add(entry);
            }
        }

        return kept;
    }

    private static ArrayList<ArrayList<KeyValuePair<String, String>>> newestFirst(
            List<ArrayList<KeyValuePair<String, String>>> entries) {

        ArrayList<ArrayList<KeyValuePair<String, String>>> sorted =
                new ArrayList<>(entries);

        sorted.sort(Comparator.comparing(
                (ArrayList<KeyValuePair<String, String>> e) ->
                        parseOrEpoch(value(e, "timestamp"))).reversed());

        return sorted;
    }

    private static Instant scanInstant(ArrayList<KeyValuePair<String, String>> e) {

        String scanTime = value(e, "scanTime");

        return parseOrEpoch(isSet(scanTime) ? scanTime : value(e, "timestamp"));
    }

    private static Instant parseOrEpoch(String text) {

        try {
            return text == null ? Instant.EPOCH : Instant.parse(text);
        } catch (DateTimeParseException e) {
            return Instant.EPOCH;
        }
    }

    private static String value(List<KeyValuePair<String, String>> entry, String key) {
        return KeyValuePair.valueOf(entry, key);
    }

    private static boolean isSet(String text) {
        return text != null && !text.isBlank();
    }
}
