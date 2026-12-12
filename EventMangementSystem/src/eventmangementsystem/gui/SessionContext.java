package eventmangementsystem.gui;

import eventmangementsystem.rmi.client.RemoteServiceLocator;
import eventmangementsystem.rmi.interfaces.RemoteAdministrationService;
import eventmangementsystem.rmi.interfaces.RemoteAuthenticationService;
import eventmangementsystem.rmi.interfaces.RemoteHealthService;
import eventmangementsystem.util.KeyValuePair;

import java.rmi.ConnectException;
import java.rmi.ConnectIOException;
import java.rmi.RemoteException;
import java.rmi.ServerException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The signed-in client session, kept in memory only (Nany's GUI).
 *
 * Holds the session token and the access information the server returned
 * (user ID, name, account type, roles, permissions). The roles and
 * permissions are only used to decide what to show; every protected
 * operation is checked again on the server. No password is ever stored and
 * nothing is written to disk.
 *
 * @author Nany
 */
public final class SessionContext {

    private static final SessionContext CURRENT = new SessionContext();

    // RMI registry location: -Deventsys.rmi.host=... -Deventsys.rmi.port=...
    private final RemoteServiceLocator locator = new RemoteServiceLocator(
            System.getProperty("eventsys.rmi.host", "localhost"),
            Integer.getInteger("eventsys.rmi.port", 1099));

    private volatile String sessionId;
    private volatile String userId;
    private volatile String fullName;
    private volatile String accountType;
    private volatile List<String> roles = Collections.emptyList();
    private volatile List<String> permissions = Collections.emptyList();

    private SessionContext() {
    }

    public static SessionContext get() {
        return CURRENT;
    }

    // ---------- Session state ----------

    /** Stores the session returned by login() and getUserAccess(). */
    public synchronized void start(String sessionId,
            List<KeyValuePair<String, String>> access) {
        this.sessionId = sessionId;
        this.userId = value(access, "userId");
        this.fullName = value(access, "fullName");
        this.accountType = value(access, "accountType");
        this.roles = split(value(access, "roles"));
        this.permissions = split(value(access, "permissions"));
    }

    public synchronized void clear() {
        sessionId = null;
        userId = null;
        fullName = null;
        accountType = null;
        roles = Collections.emptyList();
        permissions = Collections.emptyList();
    }

    public boolean isAuthenticated() {
        return sessionId != null;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName == null ? "" : fullName;
    }

    public String getAccountType() {
        return accountType;
    }

    public List<String> getRoles() {
        return roles;
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    public boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }

    /** The highest role, used to pick the start page and the sidebar label. */
    public String getPrimaryRole() {
        for (String r : List.of("SUPER_ADMIN", "ADMIN", "EVENT_ORGANIZER",
                "ENTRANCE_STAFF", "ATTENDEE")) {
            if (roles.contains(r)) {
                return r;
            }
        }
        return null;
    }

    /** "SUPER_ADMIN" -> "Super Admin" */
    public static String displayRole(String role) {
        if (role == null || role.isBlank()) {
            return "No role";
        }
        StringBuilder sb = new StringBuilder();
        for (String part : role.toLowerCase().split("_")) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    // ---------- Remote services (looked up on demand, never at design time) ----------

    public RemoteAuthenticationService auth() throws RemoteException {
        return locator.getAuthenticationService();
    }

    public RemoteAdministrationService admin() throws RemoteException {
        return locator.getAdministrationService();
    }

    public RemoteHealthService health() throws RemoteException {
        return locator.getHealthService();
    }

    /** Rawan's event, staff, resource, zone, attendance and report services. */
    public eventmangementsystem.rmi.interfaces.RemoteEventOperationsService eventOperations() throws RemoteException {
        return locator.getEventOperationsService();
    }

    /** Andro's booking, ticket, waiting-list and cancellation services. */
    public eventmangementsystem.rmi.interfaces.RemoteBookingService booking() throws RemoteException {
        return locator.getBookingService();
    }

    /** Fatma's promotions, checkout and payment records. */
    public eventmangementsystem.rmi.interfaces.RemoteCommerceService commerce() throws RemoteException {
        return locator.getCommerceService();
    }

    /** Fatma's Remote Adapter (pay, retry, status). */
    public eventmangementsystem.rmi.interfaces.RemotePaymentService payment() throws RemoteException {
        return locator.getPaymentService();
    }

    /** Zeinab's check-in Remote Facade (CheckInRemoteFacade on the server). */
    public eventmangementsystem.rmi.interfaces.RemoteCheckInService checkIn() throws RemoteException {
        return locator.getCheckInService();
    }

    // ---------- Readable error messages (no stack traces, no secrets) ----------

    public static String describe(Throwable error) {
        if (error instanceof ServerException && error.getCause() != null) {
            // Message written by our own server code, e.g. "Access denied."
            String m = error.getCause().getMessage();
            return m == null || m.isBlank() ? "The server refused the request." : m;
        }
        if (error instanceof ConnectException || error instanceof ConnectIOException) {
            return "The EventSys server is not reachable. Start EventManagementServer and try again.";
        }
        if (error instanceof RemoteException) {
            String m = error.getMessage() == null ? "" : error.getMessage();
            if (m.contains("not registered")) {
                return "The required service is not running on the server.";
            }
            return "The connection to the server failed. Please try again.";
        }
        if (error != null && error.getClass().getName().startsWith("com.mongodb")) {
            return "The server cannot reach the database right now. Please try again later.";
        }
        if (error instanceof IllegalArgumentException) {
            return error.getMessage() == null ? "Invalid input." : error.getMessage();
        }
        return "Unexpected error (" + (error == null ? "unknown" : error.getClass().getSimpleName()) + ").";
    }

    /** True when the server answered "Access denied." (no permission or session ended). */
    public static boolean isAccessDenied(Throwable error) {
        return error instanceof ServerException && error.getCause() != null
                && "Access denied.".equals(error.getCause().getMessage());
    }

    // ---------- Helpers ----------

    public static String value(List<KeyValuePair<String, String>> data, String key) {
        return KeyValuePair.valueOf(data, key);
    }

    private static List<String> split(String csv) {
        if (csv == null || csv.isBlank()) {
            return Collections.emptyList();
        }
        List<String> out = new ArrayList<>();
        for (String s : Arrays.asList(csv.split(","))) {
            if (!s.isBlank()) {
                out.add(s.trim());
            }
        }
        return Collections.unmodifiableList(out);
    }
}
