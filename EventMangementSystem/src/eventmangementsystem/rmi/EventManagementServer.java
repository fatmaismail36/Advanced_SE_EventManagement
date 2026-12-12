/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi;

import eventmangementsystem.rmi.interfaces.RemoteServiceNames;

/**
 *
 * @author DELL
 */

import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.analytics.SystemHealthMonitor;

import eventmangementsystem.auth.UserAccountManager;
import eventmangementsystem.auth.RolePermissionManager;
import eventmangementsystem.auth.AuthorizationService;

import eventmangementsystem.checkin.SuspiciousActivityDetector;

import eventmangementsystem.db.DatabaseConfig;
import eventmangementsystem.db.DatabaseManager;

import eventmangementsystem.rmi.interfaces.RemoteAuthenticationService;
import eventmangementsystem.rmi.interfaces.RemoteHealthService;

import eventmangementsystem.util.KeyValuePair;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.Registry;
import java.rmi.registry.LocateRegistry;
import java.rmi.server.UnicastRemoteObject;
import java.rmi.server.RMIServerSocketFactory;

import java.net.InetAddress;
import java.net.ServerSocket;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

public class EventManagementServer {

    // Original UML attribute
    private volatile int registryPort;

    // RMI lifecycle attributes
    private volatile Registry registry;

    private volatile boolean running;

    // Remote service implementations registered for export
    private final ArrayList<KeyValuePair<String, Remote>>
            remoteServices = new ArrayList<>();

    // Successfully exported service implementations
    private final ArrayList<KeyValuePair<String, Remote>>
            exportedServices = new ArrayList<>();

    // Successfully bound registration names
    private final ArrayList<String>
            boundServiceNames = new ArrayList<>();

    // Shared application services
    private final DatabaseManager databaseManager;

    private final AuditLogService auditLogService;

    private final UserAccountManager userAccountManager;

    private final RolePermissionManager rolePermissionManager;

    private final AuthorizationService authorizationService;

    private final SuspiciousActivityDetector
            suspiciousActivityDetector;

    private final SystemHealthMonitor systemHealthMonitor;

    // The single server composition root (all shared services)
    private final ApplicationServices applicationServices;

    // Password reset token delivery. No real e-mail channel exists yet,
    // so delivery always fails and password reset is reported as
    // unavailable to clients (see isPasswordResetAvailable()).
    private static final java.util.function.BiPredicate<String, String>
            RESET_TOKEN_DELIVERY = (email, token) -> false;

    private static final boolean RESET_DELIVERY_AVAILABLE = false;

    // Restrict development RMI communication to localhost
    private static final RMIServerSocketFactory
            LOCAL_SOCKET_FACTORY =
            port -> new ServerSocket(
                    port,
                    50,
                    InetAddress.getByName("127.0.0.1"));

    // Constructor: initialize shared application services
    public EventManagementServer(
            DatabaseManager databaseManager) {

        if (databaseManager == null) {

            throw new IllegalArgumentException(
                    "DatabaseManager is required.");
        }

        if (!databaseManager.isSharedAvailable()) {

            throw new IllegalStateException(
                    "MongoDB Atlas is unavailable.");
        }

        this.databaseManager = databaseManager;

        // Server = the authoritative copy: every SyncedRepository reads and
        // writes the shared database only (no stale local reads, no queued
        // "success" for a write that did not reach the database).
        databaseManager.enableAuthoritativeMode();

        // 1. THE composition root: one shared instance of every stateful
        //    service (security, events, booking, payment, check-in).
        applicationServices =
                new ApplicationServices(databaseManager, RESET_TOKEN_DELIVERY);

        auditLogService = applicationServices.auditLogService();
        userAccountManager = applicationServices.userAccountManager();
        rolePermissionManager = applicationServices.rolePermissionManager();
        authorizationService = applicationServices.authorizationService();
        suspiciousActivityDetector = applicationServices.suspiciousActivityDetector();
        systemHealthMonitor = applicationServices.systemHealthMonitor();

        // Register an actual RMI registry health check
        systemHealthMonitor.registerService(
                "RMI_SERVER",
                this::isRegistryReachable);

        // 2. Register every remote service (exported once in startServer)
        registerRemoteService(
                RemoteServiceNames.AUTHENTICATION_SERVICE,
                new AuthenticationRemoteEndpoint());

        registerRemoteService(
                RemoteServiceNames.HEALTH_SERVICE,
                new HealthRemoteEndpoint());

        registerRemoteService(
                RemoteServiceNames.ADMINISTRATION_SERVICE,
                new AdministrationRemoteEndpoint(
                        authorizationService,
                        userAccountManager,
                        rolePermissionManager,
                        auditLogService));

        // Zeinab's Remote Facade, connected to the same audit log and
        // Chain of Responsibility detector, so every real scan is
        // recorded and evaluated by Nany's handlers.
        registerRemoteService(
                RemoteServiceNames.CHECK_IN_SERVICE,
                applicationServices.checkInRemoteFacade());

        // Fatma's Remote Adapter: pay / retry / status over RMI
        registerRemoteService(
                RemoteServiceNames.PAYMENT_SERVICE,
                applicationServices.paymentRemoteAdapter());

        RemoteRequestGate gate = new RemoteRequestGate(applicationServices);

        registerRemoteService(
                RemoteServiceNames.EVENT_OPERATIONS_SERVICE,
                new EventOperationsRemoteEndpoint(applicationServices, gate));

        registerRemoteService(
                RemoteServiceNames.BOOKING_SERVICE,
                new BookingRemoteEndpoint(applicationServices, gate));

        registerRemoteService(
                RemoteServiceNames.COMMERCE_SERVICE,
                new CommerceRemoteEndpoint(applicationServices, gate));
    }

    /** The single composition root (for in-process tests and diagnostics). */
    public ApplicationServices getApplicationServices() {
        return applicationServices;
    }

    // Supporting operation: register a remote implementation
    public synchronized void registerRemoteService(
            String serviceName,
            Remote implementation) {

        if (running || registry != null) {

            throw new IllegalStateException(
                    "Register services before starting the server.");
        }

        if (serviceName == null ||
                serviceName.isBlank() ||
                implementation == null) {

            throw new IllegalArgumentException(
                    "Valid service name and implementation are required.");
        }

        String name = serviceName.trim();

        for (var service : remoteServices) {

            if (name.equals(service.getKey())) {

                throw new IllegalArgumentException(
                        "Remote service name already registered.");
            }

            if (service.getValue() == implementation) {

                throw new IllegalArgumentException(
                        "Remote implementation already registered.");
            }
        }

        remoteServices.add(
                new KeyValuePair<>(name, implementation));
    }

    // 1. Start the RMI server
    public synchronized void startServer(int port)
            throws RemoteException {

        if (port <= 0 || port > 65535) {

            throw new IllegalArgumentException(
                    "Registry port must be between 1 and 65535.");
        }

        if (running || registry != null) {

            throw new IllegalStateException(
                    "Server is already running.");
        }

        registryPort = port;

        // Development mode: advertise localhost
        System.setProperty(
                "java.rmi.server.hostname",
                "127.0.0.1");

        try {

            // Create a registry owned by this server
            registry = LocateRegistry.createRegistry(
                    registryPort,
                    null,
                    LOCAL_SOCKET_FACTORY);

            System.out.println(
                    "RMI registry created on port "
                    + registryPort);

            // Export and register remote objects
            exportAndBind(registry);

            running = true;

            System.out.println(
                    "\nEVENT MANAGEMENT SERVER STARTED.");

            System.out.println(
                    "Server JVM PID: "
                    + ProcessHandle.current().pid());

            System.out.println(
                    "Registry port: " + registryPort);

            System.out.println(
                    "Registered remote services: "
                    + boundServiceNames);

        } catch (Exception e) {

            // Release partially initialized resources
            stopServer();

            if (e instanceof RemoteException) {

                throw (RemoteException) e;
            }

            throw new RemoteException(
                    "Server startup failed.", e);
        }
    }

    // 2. Export and bind all registered services
    private void exportAndBind(Registry registry)
            throws RemoteException {

        for (var service : remoteServices) {

            String serviceName =
                    service.getKey();

            Remote implementation =
                    service.getValue();

            // Export the ordinary Java object
            Remote stub =
                    UnicastRemoteObject.exportObject(
                            implementation,
                            0,
                            null,
                            LOCAL_SOCKET_FACTORY);

            // Track exported object for shutdown
            exportedServices.add(
                    new KeyValuePair<>(
                            serviceName,
                            implementation));

            try {

                // Register without replacing existing services
                registry.bind(serviceName, stub);

                boundServiceNames.add(serviceName);

                System.out.println(
                        "Remote service exported and bound: "
                        + serviceName);

            } catch (java.rmi.AlreadyBoundException e) {

                throw new RemoteException(
                        "Service name already bound: "
                        + serviceName,
                        e);
            }
        }
    }

    // 3. Stop the RMI server
    public synchronized void stopServer() {

        running = false;

        // Remove registered names
        if (registry != null) {

            for (String serviceName : boundServiceNames) {

                try {

                    registry.unbind(serviceName);

                } catch (Exception e) {

                    System.err.println(
                            "Could not unbind service: "
                            + serviceName);
                }
            }
        }

        boundServiceNames.clear();

        // Stop exported remote implementations
        for (var service : exportedServices) {

            try {

                UnicastRemoteObject.unexportObject(
                        service.getValue(), true);

            } catch (Exception e) {

                System.err.println(
                        "Could not unexport service: "
                        + service.getKey());
            }
        }

        exportedServices.clear();

        // Shut down the registry owned by this server
        if (registry != null) {

            try {

                UnicastRemoteObject.unexportObject(
                        registry, true);

            } catch (Exception e) {

                System.err.println(
                        "Registry shutdown incomplete.");
            }

            registry = null;
        }

        System.out.println("RMI server stopped.");
    }

    // Supporting operation: actual registry availability check
    private boolean isRegistryReachable() {

        if (!running || registry == null) {

            return false;
        }

        try {

            Registry remoteRegistry =
                    LocateRegistry.getRegistry(
                            "127.0.0.1",
                            registryPort);

            remoteRegistry.list();

            return true;

        } catch (RemoteException e) {

            return false;
        }
    }

    // Supporting operation: protect administrator operations
    private void requirePermission(
            String sessionId,
            String permission)
            throws RemoteException {

        String userId =
                authorizationService.getSessionUser(
                        sessionId);

        if (userId == null ||
                !authorizationService.authorize(
                        userId, permission)) {

            throw new RemoteException(
                    "Access denied.");
        }
    }

    // Authentication remote implementation
    private final class AuthenticationRemoteEndpoint
            implements RemoteAuthenticationService {

        @Override
        public String login(
                String email,
                String password)
                throws RemoteException {

            return authorizationService.authenticate(
                    email, password);
        }

        @Override
        public Boolean logout(String sessionId)
                throws RemoteException {

            return authorizationService.terminateSession(
                    sessionId);
        }

        @Override
        public Boolean validateSession(String sessionId)
                throws RemoteException {

            return authorizationService.validateSession(
                    sessionId);
        }

        @Override
        public ArrayList<KeyValuePair<String, String>>
                getUserAccess(String sessionId)
                throws RemoteException {

            return authorizationService.getUserAccess(sessionId);
        }

        @Override
        public ArrayList<KeyValuePair<String, String>>
                getAccountPolicy()
                throws RemoteException {

            return userAccountManager.getAccountPolicy();
        }

        @Override
        public Boolean registerAttendee(
                ArrayList<KeyValuePair<String, String>> userData)
                throws RemoteException {

            // Public registration can only ever create attendees
            ArrayList<KeyValuePair<String, String>> data =
                    new ArrayList<>();

            if (userData != null) {
                for (KeyValuePair<String, String> pair : userData) {
                    if (pair != null
                            && !"userType".equals(pair.getKey())) {
                        data.add(pair);
                    }
                }
            }

            data.add(new KeyValuePair<>("userType", "ATTENDEE"));

            String userId =
                    userAccountManager.createUserAccount(data);

            if (userId == null) {
                return false;
            }

            boolean roleAssigned;

            try {
                roleAssigned = Boolean.TRUE.equals(
                        rolePermissionManager.assignRole(
                                userId, "ATTENDEE"));
            } catch (RuntimeException e) {
                roleAssigned = false;
            }

            if (!roleAssigned) {

                // Compensation: never leave a usable account without
                // a role. The account is soft-deactivated and audited.
                userAccountManager.deactivateAccount(userId);

                ArrayList<KeyValuePair<String, String>> audit =
                        new ArrayList<>();
                audit.add(new KeyValuePair<>("category", "USER_MANAGEMENT"));
                audit.add(new KeyValuePair<>("userId", userId));
                audit.add(new KeyValuePair<>("status", "FAILED"));
                audit.add(new KeyValuePair<>("reason",
                        "Default ATTENDEE role could not be assigned"));
                auditLogService.recordAuditEntry(
                        "REGISTRATION_ROLLED_BACK", audit);

                return false;
            }

            return true;
        }

        @Override
        public Boolean isPasswordResetAvailable()
                throws RemoteException {

            return RESET_DELIVERY_AVAILABLE;
        }

        @Override
        public Boolean requestPasswordReset(String email)
                throws RemoteException {

            if (!RESET_DELIVERY_AVAILABLE) {
                throw new RemoteException(
                        "Password recovery delivery is not available.");
            }

            userAccountManager.requestPasswordReset(email);

            return true; // Generic answer
        }

        @Override
        public Boolean completePasswordReset(
                String token,
                String newPassword)
                throws RemoteException {

            if (!RESET_DELIVERY_AVAILABLE) {
                throw new RemoteException(
                        "Password recovery delivery is not available.");
            }

            return userAccountManager.completePasswordReset(
                    token, newPassword);
        }
    }

    // System health remote implementation
    private final class HealthRemoteEndpoint
            implements RemoteHealthService {

        @Override
        public ArrayList<KeyValuePair<String, String>>
                getSystemHealth(String sessionId)
                throws RemoteException {

            requirePermission(
                    sessionId, "VIEW_SYSTEM_HEALTH");

            return systemHealthMonitor
                    .monitorSystemOperation();
        }

        @Override
        public ArrayList<KeyValuePair<String, String>>
                getSystemMetrics(String sessionId)
                throws RemoteException {

            requirePermission(
                    sessionId, "VIEW_SYSTEM_HEALTH");

            return systemHealthMonitor
                    .getSystemMetrics();
        }

        @Override
        public ArrayList<ArrayList<KeyValuePair<String, String>>>
                getActiveAlerts(String sessionId)
                throws RemoteException {

            requirePermission(
                    sessionId, "VIEW_SYSTEM_HEALTH");

            return new ArrayList<>(
                    systemHealthMonitor.getActiveAlerts());
        }

        @Override
        public Boolean resolveAlert(
                String sessionId,
                String alertId)
                throws RemoteException {

            requirePermission(
                    sessionId, "VIEW_SYSTEM_HEALTH");

            // Persists HEALTH_ALERT_RESOLVED; service status unchanged
            return systemHealthMonitor.resolveAlert(alertId);
        }

        @Override
        public ArrayList<ArrayList<KeyValuePair<String, String>>>
                getErrorLog(String sessionId)
                throws RemoteException {

            requirePermission(
                    sessionId, "VIEW_SYSTEM_HEALTH");

            return new ArrayList<>(
                    systemHealthMonitor.getErrorLog());
        }

        @Override
        public void configureAlertThreshold(
                String sessionId,
                int thresholdMs)
                throws RemoteException {

            requirePermission(
                    sessionId, "VIEW_SYSTEM_HEALTH");

            try {
                systemHealthMonitor.configureAlertThreshold(
                        thresholdMs);
            } catch (IllegalArgumentException e) {
                throw new RemoteException(
                        "Invalid alert threshold.");
            }
        }
    }

    // Supporting getters for server-side team integration

    public DatabaseManager getDatabaseManager() {

        return databaseManager;
    }

    public AuditLogService getAuditLogService() {

        return auditLogService;
    }

    public UserAccountManager getUserAccountManager() {

        return userAccountManager;
    }

    public RolePermissionManager getRolePermissionManager() {

        return rolePermissionManager;
    }

    public AuthorizationService getAuthorizationService() {

        return authorizationService;
    }

    public SuspiciousActivityDetector
            getSuspiciousActivityDetector() {

        return suspiciousActivityDetector;
    }

    public SystemHealthMonitor getSystemHealthMonitor() {

        return systemHealthMonitor;
    }

    public boolean isRunning() {

        return running;
    }

    public int getRegistryPort() {

        return registryPort;
    }

    public synchronized List<String>
            getRegisteredServiceNames() {

        return new ArrayList<>(boundServiceNames);
    }

    // Main server entry point
    public static void main(String[] args)
            throws Exception {

        // args: [port] [config file]   (defaults: 1099, db.properties)
        int port = 1099;

        if (args.length > 0) {

            port = Integer.parseInt(args[0]);
        }

        String configPath = args.length > 1 ? args[1] : "db.properties";

        DatabaseManager db =
                DatabaseManager.init(
                        new DatabaseConfig(configPath));

        EventManagementServer server = null;

        boolean shutdownHookInstalled = false;

        try {

            System.out.println(
                    "=== EVENT MANAGEMENT SERVER ===");

            System.out.println(
                    "Initializing application services...");

            server = new EventManagementServer(db);

            EventManagementServer runningServer = server;

            // Release resources when the JVM shuts down
            Runtime.getRuntime().addShutdownHook(
                    new Thread(() -> {

                        try {

                            runningServer.stopServer();
                            runningServer.getApplicationServices().shutdown();

                        } finally {

                            DatabaseManager.shutdown();
                        }
                    }));

            shutdownHookInstalled = true;

            server.startServer(port);

            System.out.println(
                    "\nWaiting for remote client requests...");

            // Keep the server JVM running
            new CountDownLatch(1).await();

        } finally {

            // If startup failed before the hook was installed
            if (!shutdownHookInstalled) {

                if (server != null) {

                    server.stopServer();
                }

                DatabaseManager.shutdown();
            }
        }
    }
}

