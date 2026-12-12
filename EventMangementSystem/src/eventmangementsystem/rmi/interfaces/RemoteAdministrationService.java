package eventmangementsystem.rmi.interfaces;

import eventmangementsystem.util.KeyValuePair;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.ArrayList;

/**
 * Administration operations used by Nany's administrator GUI:
 * user accounts, roles, role permissions and audit investigation.
 *
 * Every operation takes the caller's session ID. The server derives the
 * acting user from it and checks the required permission itself.
 * Records are returned as lists of key-value pairs (no User objects, so
 * password hashes and reset tokens never leave the server).
 *
 * @author Nany
 */
public interface RemoteAdministrationService extends Remote {

    // ---------- User accounts (MANAGE_USERS) ----------

    // Safe account summaries: userId, fullName, email, accountType,
    // accountStatus, createdAt, roles
    ArrayList<ArrayList<KeyValuePair<String, String>>>
            listUsers(String sessionId)
            throws RemoteException;

    ArrayList<ArrayList<KeyValuePair<String, String>>>
            searchUsers(String sessionId, String keyword)
            throws RemoteException;

    Boolean updateUserProfile(String sessionId, String userId,
            String fullName, String email)
            throws RemoteException;

    Boolean activateAccount(String sessionId, String userId)
            throws RemoteException;

    // Creates an ACTIVE ENTRANCE_STAFF or EVENT_ORGANIZER account and
    // gives it the matching role. Needs MANAGE_USERS.
    // Returns the new userId, or null if the details are not valid.
    String createStaffAccount(String sessionId, String fullName, String email,
            String password, String accountType, String organizationName)
            throws RemoteException;

    Boolean suspendAccount(String sessionId, String userId, String reason)
            throws RemoteException;

    Boolean deactivateAccount(String sessionId, String userId)
            throws RemoteException;

    // ---------- Roles and permissions (MANAGE_ROLES) ----------

    ArrayList<String> listRoles(String sessionId)
            throws RemoteException;

    ArrayList<String> getUserRoles(String sessionId, String userId)
            throws RemoteException;

    Boolean assignRole(String sessionId, String userId, String role)
            throws RemoteException;

    Boolean removeRole(String sessionId, String userId, String role)
            throws RemoteException;

    // key = permission allowed for the role, value = "GRANTED" / "REVOKED"
    ArrayList<KeyValuePair<String, String>>
            getRolePermissionStates(String sessionId, String role)
            throws RemoteException;

    Boolean grantPermission(String sessionId, String role, String permission)
            throws RemoteException;

    Boolean revokePermission(String sessionId, String role, String permission)
            throws RemoteException;

    // ---------- Audit (VIEW_AUDIT_LOGS) ----------

    ArrayList<String> listAuditCategories(String sessionId)
            throws RemoteException;

    // All filters optional (null or blank = not used).
    // startIso / endIso are ISO-8601 instants, both inclusive.
    ArrayList<ArrayList<KeyValuePair<String, String>>>
            queryAuditLog(String sessionId, String category, String userId,
                    String searchText, String startIso, String endIso)
            throws RemoteException;

    ArrayList<KeyValuePair<String, String>>
            getAuditEntry(String sessionId, String entryId)
            throws RemoteException;

    // Exports ALL authorized audit records (not only filtered ones).
    // format = "CSV" or "JSON".
    String exportAuditLog(String sessionId, String format)
            throws RemoteException;

    // ---------- Suspicious activity (INVESTIGATE_SCANS) ----------

    // Findings persisted by SuspiciousActivityDetector
    ArrayList<ArrayList<KeyValuePair<String, String>>>
            getSuspiciousActivities(String sessionId)
            throws RemoteException;

    ArrayList<ArrayList<KeyValuePair<String, String>>>
            getTicketScanHistory(String sessionId, String ticketId)
            throws RemoteException;

    // Audit records linked to an entry (e.g. investigation findings)
    ArrayList<ArrayList<KeyValuePair<String, String>>>
            getRelatedEntries(String sessionId, String entryId)
            throws RemoteException;

    Boolean recordInvestigationFinding(String sessionId, String entryId,
            String finding)
            throws RemoteException;
}
