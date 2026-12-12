/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.auth;

/**
 *
 * @author DELL
 */


import eventmangementsystem.model.User;
import eventmangementsystem.model.Admin;
import eventmangementsystem.model.Attendee;
import eventmangementsystem.util.KeyValuePair;
import eventmangementsystem.db.RolePermissionRepository;

import java.util.ArrayList;
import java.util.List;

public class RolePermissionManager {

    // Original UML attributes
    private final ArrayList<KeyValuePair<String, List<String>>>
            userRoles = new ArrayList<>();

    private final ArrayList<KeyValuePair<String, List<String>>>
            rolePermissions = new ArrayList<>();

    private final List<String> systemRoles;

    private final UserAccountManager userAccountManager;

    // Database dependency
    private final RolePermissionRepository repository;

    // Constructor for independent in-memory testing
    public RolePermissionManager(
            UserAccountManager userAccountManager) {

        this(userAccountManager, null);
    }

    // Constructor for MongoDB persistence
    public RolePermissionManager(
            UserAccountManager userAccountManager,
            RolePermissionRepository repository) {

        if (userAccountManager == null) {

            throw new IllegalArgumentException(
                    "UserAccountManager is required.");
        }

        this.userAccountManager = userAccountManager;
        this.repository = repository;

        this.systemRoles = List.of(
                "SUPER_ADMIN",
                "ADMIN",
                "ATTENDEE",
                "EVENT_ORGANIZER",
                "ENTRANCE_STAFF"
        );

        initializeDefaultPermissions();
    }

    // 1. Assign a single role
    public synchronized Boolean assignRole(
            String userId, String role) {

        if (role == null) {
            return false;
        }

        return assignUserRoles(userId, List.of(role));
    }

    // 2. Assign multiple roles
    public synchronized Boolean assignUserRoles(
            String userId, List<String> roles) {

        if (roles == null || roles.isEmpty()) {
            return false;
        }

        // Validate all roles before changing anything
        for (String role : roles) {

            if (!validateRoleAssignment(userId, role)) {
                return false;
            }
        }

        if (repository != null) {

            repository.assignRoles(userId, roles);

        } else {

            List<String> assigned =
                    findValues(userRoles, userId);

            if (assigned == null) {

                assigned = new ArrayList<>();

                userRoles.add(
                        new KeyValuePair<>(userId, assigned));
            }

            for (String role : roles) {

                if (!assigned.contains(role)) {
                    assigned.add(role);
                }
            }
        }

        return true;
    }

    // 3. Remove an assigned role
    public synchronized Boolean removeRole(
            String userId, String role) {

        if (userId == null || role == null) {
            return false;
        }

        // Protect the highest administrative role
        if ("SUPER_ADMIN".equals(role)) {
            return false;
        }

        if (repository != null) {

            return repository.removeRole(userId, role);
        }

        List<String> assigned =
                findValues(userRoles, userId);

        return assigned != null && assigned.remove(role);
    }

    // 4. Validate role assignment
    public synchronized Boolean validateRoleAssignment(
            String userId, String role) {

        if (userId == null || role == null ||
                !systemRoles.contains(role)) {

            return false;
        }

        User user =
                userAccountManager.getUserProfile(userId);

        if (user == null ||
                !"ACTIVE".equals(user.getAccountStatus())) {

            return false;
        }

        // Administrator roles
        if (user instanceof Admin admin) {

            if ("SUPER_ADMIN".equals(role)) {

                return "SUPER_ADMIN".equals(
                        admin.getAdminLevel());
            }

            return "ADMIN".equals(role);
        }

        // Attendee role
        if (user instanceof Attendee) {

            return "ATTENDEE".equals(role);
        }

        // Temporary compatibility with Rawan's classes
        String accountType =
                user.getClass().getSimpleName();

        if ("EventOrganizer".equals(accountType)) {

            return "EVENT_ORGANIZER".equals(role);
        }

        if ("EntranceStaff".equals(accountType)) {

            return "ENTRANCE_STAFF".equals(role);
        }

        return false;
    }

    // 5. Retrieve available system roles
    public synchronized List<String> listAvailableRoles() {

        return new ArrayList<>(systemRoles);
    }

    // 6. Retrieve roles assigned to a user
    public synchronized List<String> getUserRoles(
            String userId) {

        if (userId == null) {
            return new ArrayList<>();
        }

        if (repository != null) {

            return repository.findUserRoles(userId);
        }

        List<String> roles =
                findValues(userRoles, userId);

        return roles == null
                ? new ArrayList<>()
                : new ArrayList<>(roles);
    }

    // 7. Retrieve users assigned to a role
    public synchronized List<String> getUsersByRole(
            String role) {

        List<String> results = new ArrayList<>();

        if (role == null ||
                !systemRoles.contains(role)) {

            return results;
        }

        if (repository != null) {

            return repository.findUsersByRole(role);
        }

        for (KeyValuePair<String, List<String>> pair
                : userRoles) {

            if (pair.getValue().contains(role)) {

                results.add(pair.getKey());
            }
        }

        return results;
    }

    // 8. Retrieve permissions associated with a role
    public synchronized List<String> getRolePermissions(
            String role) {

        if (role == null ||
                !systemRoles.contains(role)) {

            return new ArrayList<>();
        }

        List<String> permissions;

        if (repository != null) {

            permissions =
                    repository.findRolePermissions(role);

        } else {

            permissions =
                    findValues(rolePermissions, role);
        }

        if (permissions == null) {
            return new ArrayList<>();
        }

        // Prevent permissions outside the allowed role policy
        List<String> result =
                new ArrayList<>(permissions);

        result.retainAll(defaultPermissions(role));

        return result;
    }

    // Supporting operation: permissions a role is allowed to hold
    // (the role policy). grantPermission() only accepts these.
    public synchronized List<String> getAllowedPermissions(
            String role) {

        if (role == null || !systemRoles.contains(role)) {
            return new ArrayList<>();
        }

        return new ArrayList<>(defaultPermissions(role));
    }

    // 9. Grant a permission to a role
    public synchronized Boolean grantPermission(
            String role, String permission) {

        if (role == null || permission == null ||
                !systemRoles.contains(role)) {

            return false;
        }

        // Permissions must remain within the role policy
        if (!defaultPermissions(role)
                .contains(permission)) {

            return false;
        }

        if (repository != null) {

            return repository.grantPermission(
                    role, permission);
        }

        List<String> permissions =
                findValues(rolePermissions, role);

        if (permissions == null) {
            return false;
        }

        if (!permissions.contains(permission)) {

            permissions.add(permission);
        }

        return true;
    }

    // 10. Revoke a permission from a role
    public synchronized Boolean revokePermission(
            String role, String permission) {

        if (role == null || permission == null ||
                !systemRoles.contains(role)) {

            return false;
        }

        // Prevent administrative lockout through this operation
        if ("SUPER_ADMIN".equals(role)) {
            return false;
        }

        if (repository != null) {

            return repository.revokePermission(
                    role, permission);
        }

        List<String> permissions =
                findValues(rolePermissions, role);

        return permissions != null &&
                permissions.remove(permission);
    }

    // 11. Retrieve combined user permissions
    public synchronized List<String> getUserPermissions(
            String userId) {

        List<String> permissions = new ArrayList<>();

        User user =
                userAccountManager.getUserProfile(userId);

        if (user == null ||
                !"ACTIVE".equals(user.getAccountStatus())) {

            return permissions;
        }

        for (String role : getUserRoles(userId)) {

            // Revalidate stored assignments
            if (!validateRoleAssignment(userId, role)) {
                continue;
            }

            for (String permission :
                    getRolePermissions(role)) {

                if (!permissions.contains(permission)) {

                    permissions.add(permission);
                }
            }
        }

        return permissions;
    }

    // ------------------------------------------
    // Supporting methods
    // ------------------------------------------

    // Initialize the default role definitions
    private void initializeDefaultPermissions() {

        for (String role : systemRoles) {

            List<String> permissions =
                    defaultPermissions(role);

            if (repository != null) {

                repository.initializeRole(
                        role, permissions);

            } else {

                rolePermissions.add(
                        new KeyValuePair<>(
                                role,
                                new ArrayList<>(permissions)));
            }
        }
    }

    // Define the allowed permissions for each role
    private List<String> defaultPermissions(String role) {

        return switch (role) {

            case "SUPER_ADMIN" -> List.of(
                    "MANAGE_USERS",
                    "MANAGE_ROLES",
                    "VIEW_AUDIT_LOGS",
                    "INVESTIGATE_SCANS",
                    "VIEW_SYSTEM_HEALTH",
                    "BROWSE_EVENTS",
                    "UPDATE_OWN_PROFILE",
                    "BOOK_TICKETS",
                    "MAKE_PAYMENT",
                    "VIEW_OWN_BOOKINGS",
                    "CANCEL_BOOKING",
                    "JOIN_WAITING_LIST",
                    "MANAGE_EVENTS",
                    "MANAGE_STAFF",
                    "MANAGE_RESOURCES",
                    "MANAGE_PROMOTIONS",
                    "VIEW_EVENT_REPORTS",
                    "SCAN_TICKETS",
                    "VALIDATE_TICKETS",
                    "SYNC_OFFLINE_SCANS"
            );

            case "ADMIN" -> List.of(
                    "MANAGE_USERS",
                    "VIEW_AUDIT_LOGS",
                    "INVESTIGATE_SCANS",
                    "VIEW_SYSTEM_HEALTH",
                    "BROWSE_EVENTS",
                    "UPDATE_OWN_PROFILE"
            );

            case "ATTENDEE" -> List.of(
                    "BROWSE_EVENTS",
                    "UPDATE_OWN_PROFILE",
                    "BOOK_TICKETS",
                    "MAKE_PAYMENT",
                    "VIEW_OWN_BOOKINGS",
                    "CANCEL_BOOKING",
                    "JOIN_WAITING_LIST"
            );

            case "EVENT_ORGANIZER" -> List.of(
                    "BROWSE_EVENTS",
                    "UPDATE_OWN_PROFILE",
                    "MANAGE_EVENTS",
                    "MANAGE_STAFF",
                    "MANAGE_RESOURCES",
                    "MANAGE_PROMOTIONS",
                    "VIEW_EVENT_REPORTS"
            );

            case "ENTRANCE_STAFF" -> List.of(
                    "UPDATE_OWN_PROFILE",
                    "SCAN_TICKETS",
                    "VALIDATE_TICKETS",
                    "SYNC_OFFLINE_SCANS"
            );

            default -> new ArrayList<>();
        };
    }

    // Retrieve the list associated with a key
    private List<String> findValues(
            ArrayList<KeyValuePair<String, List<String>>> data,
            String key) {

        if (key == null) {
            return null;
        }

        for (KeyValuePair<String, List<String>> pair : data) {

            if (key.equals(pair.getKey())) {

                return pair.getValue();
            }
        }

        return null;
    }
}
