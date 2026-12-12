
package eventmangementsystem.auth;

import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.db.AuditLogRepository;
import eventmangementsystem.db.DatabaseConfig;
import eventmangementsystem.db.DatabaseManager;
import eventmangementsystem.db.UserRepository;
import eventmangementsystem.db.RolePermissionRepository;
import eventmangementsystem.model.Admin;
import eventmangementsystem.model.User;

import java.io.Console;
import java.util.Arrays;

public class DatabaseInitializer {

    private static final String ADMIN_EMAIL =
            "nany@admin.com";

    // 1. Initialize database collections
    public static void initializeCollections() {

        DatabaseManager db = DatabaseManager.get();

        if (!db.isSharedAvailable()) {

            throw new IllegalStateException(
                    "MongoDB Atlas is unavailable.");
        }

        new UserRepository();

        System.out.println(
                "Users collection initialized.");

        System.out.println(
                "Password reset tokens collection initialized.");

        new AuditLogRepository();

        System.out.println(
                "Audit logs collection initialized.");
    }

    // 2. Initialize the first administrator
    private static void initializeAdmin(
            UserRepository userRepo,
            UserAccountManager accountManager) {

        boolean adminExists = userRepo.findAll()
                .stream()
                .anyMatch(user -> user instanceof Admin);
        

        if (adminExists) {

            System.out.println(
                    "An administrator already exists.");

            return;
        }

        Console console = System.console();

        if (console == null) {

            throw new IllegalStateException(
                    "Run this file from PowerShell.");
        }

        System.out.println("\n=== First Admin Setup ===");

        String name = console.readLine(
                "Administrator name: ");

        char[] password = console.readPassword(
                "Administrator password: ");

        char[] confirmation = console.readPassword(
                "Confirm password: ");

        try {

            if (password == null ||
                    !Arrays.equals(password, confirmation)) {

                throw new IllegalArgumentException(
                        "Passwords do not match.");
            }

            String adminId = accountManager.createAdminAccount(
                    name,
                    ADMIN_EMAIL,
                    new String(password),
                    "SUPER_ADMIN");

            if (adminId == null) {

                throw new IllegalStateException(
                        "Administrator creation failed.");
            }

            System.out.println(
                    "Administrator created successfully.");

        } finally {

            if (password != null) {
                Arrays.fill(password, '\0');
            }

            if (confirmation != null) {
                Arrays.fill(confirmation, '\0');
            }
        }
    }

    // 3. Initialize roles and permissions
    private static void initializeRoles(
            UserRepository userRepo,
            RolePermissionManager roleManager) {

        System.out.println(
                "\n=== Role Initialization ===");

        System.out.println(
                "Role permission definitions initialized.");

        User admin = userRepo.findByEmail(ADMIN_EMAIL);

        if (!(admin instanceof Admin)) {

            throw new IllegalStateException(
                    "Administrator account not found.");
        }

        // Assign the initial role only if missing
        if (!roleManager.getUserRoles(admin.getUserId())
                .contains("SUPER_ADMIN")) {

            if (!roleManager.assignRole(
                    admin.getUserId(), "SUPER_ADMIN")) {

                throw new IllegalStateException(
                        "Administrator role assignment failed.");
            }
        }

        System.out.println(
                "SUPER_ADMIN role verified.");

        System.out.println(
                "Administrator roles: " +
                roleManager.getUserRoles(
                        admin.getUserId()));

        if (!roleManager.getUserPermissions(
                admin.getUserId()).contains("MANAGE_ROLES")) {

            throw new IllegalStateException(
                    "Administrator permissions verification failed.");
        }

        System.out.println(
                "Administrator permissions verified.");
    }

    // 4. Verify authentication and authorization
    private static void verifyAuthorization(
            AuthorizationService authService) {

        System.out.println(
                "\n=== Authorization Verification ===");

        Console console = System.console();

        if (console == null) {

            throw new IllegalStateException(
                    "Run this file from PowerShell.");
        }

        System.out.println(
                "Administrator email: " + ADMIN_EMAIL);

        char[] password = console.readPassword(
                "Enter administrator password: ");

        if (password == null) {

            throw new IllegalStateException(
                    "Password is required.");
        }

        String sessionId;

        try {

            sessionId = authService.authenticate(
                    ADMIN_EMAIL,
                    new String(password));

        } finally {

            Arrays.fill(password, '\0');
        }

        check(sessionId != null,
                "Administrator authenticated using MongoDB");

        try {

            check(authService.validateSession(sessionId),
                    "Administrator session valid");

            String userId =
                    authService.getSessionUser(sessionId);

            check(userId != null,
                    "Authenticated user retrieved");

            check(authService.authorize(
                    userId, "MANAGE_USERS"),
                    "User management permission verified");

            check(authService.authorize(
                    userId, "MANAGE_ROLES"),
                    "Role management permission verified");

            check(authService.authorize(
                    userId, "VIEW_AUDIT_LOGS"),
                    "Audit access permission verified");

            check(authService.authorize(
                    userId, "VIEW_SYSTEM_HEALTH"),
                    "System health permission verified");

            check(!authService.authorize(
                    userId, "UNKNOWN_PERMISSION"),
                    "Unknown permission rejected");

            check(authService.refreshSession(sessionId),
                    "Session refreshed successfully");

            check(!authService.getUserAccess(sessionId)
                    .isEmpty(),
                    "User access information retrieved");

            check(!authService.validateSession(
                    "INVALID_SESSION"),
                    "Invalid session rejected");

        } finally {

            // Always terminate the verification session
            authService.terminateSession(sessionId);
        }

        check(!authService.validateSession(sessionId),
                "Terminated session rejected");

        System.out.println(
                "\nAUTHORIZATION VERIFICATION COMPLETE.");
    }

    // Supporting verification method
    private static void check(
            boolean condition, String message) {

        if (!condition) {

            throw new IllegalStateException(
                    "FAIL: " + message);
        }

        System.out.println("PASS: " + message);
    }

    // Main execution
    public static void main(String[] args) {

        DatabaseManager db = DatabaseManager.init(
                new DatabaseConfig("db.properties"));

        try {

            System.out.println(
                    "=== Database Initialization ===");

            initializeCollections();

            // Initialize shared service instances

            AuditLogRepository auditRepo =
                    new AuditLogRepository();

            UserRepository userRepo =
                    new UserRepository();

            AuditLogService auditService =
                    new AuditLogService(
                            "EventManagementSystem",
                            90,
                            auditRepo);

            UserAccountManager accountManager =
                    new UserAccountManager(
                            auditService,
                            (email, token) -> false,
                            userRepo);

            // Initialize administrator
            initializeAdmin(
                    userRepo,
                    accountManager);
            if (Arrays.asList(args).contains("--reset-admin")) {

    recoverAdminPassword(accountManager);

    return;
}

            // Initialize role service
            RolePermissionRepository roleRepo =
                    new RolePermissionRepository();

            RolePermissionManager roleManager =
                    new RolePermissionManager(
                            accountManager,
                            roleRepo);

            initializeRoles(
                    userRepo,
                    roleManager);

            // Initialize authorization service
            AuthorizationService authService =
                    new AuthorizationService(
                            accountManager,
                            roleManager,
                            auditService);

            // Run optional authorization verification
            if (Arrays.asList(args)
                    .contains("--verify-auth")) {

                verifyAuthorization(authService);
            }

            System.out.println(
                    "\nDatabase initialization complete.");

        } finally {

            db.close();
        }
    }
    private static void recoverAdminPassword(
        UserAccountManager accountManager) {

    Console console = System.console();

    if (console == null) {
        throw new IllegalStateException(
                "Run this file from PowerShell.");
    }

    System.out.println("\n=== Admin Password Recovery ===");
    System.out.println("Administrator: " + ADMIN_EMAIL);

    char[] password = console.readPassword(
            "Enter new password: ");

    char[] confirmation = console.readPassword(
            "Confirm new password: ");

    try {

        if (password == null ||
                !Arrays.equals(password, confirmation)) {

            throw new IllegalArgumentException(
                    "Passwords do not match.");
        }

        if (!accountManager.resetAdminPassword(
                ADMIN_EMAIL, new String(password))) {

            throw new IllegalStateException(
                    "Password reset failed.");
        }

        System.out.println(
                "Administrator password reset successfully.");

    } finally {

        if (password != null) {
            Arrays.fill(password, '\0');
        }

        if (confirmation != null) {
            Arrays.fill(confirmation, '\0');
        }
    }
}
}
