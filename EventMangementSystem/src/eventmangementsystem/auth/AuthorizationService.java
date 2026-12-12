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
import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.util.KeyValuePair;

import java.util.ArrayList;
import java.util.List;
import java.util.Base64;

import java.time.Instant;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

public class AuthorizationService {

    // Original UML attributes

    private final ArrayList<KeyValuePair<String, Instant>>
            activeSessions = new ArrayList<>();

    private final ArrayList<KeyValuePair<String, String>>
            sessionUsers = new ArrayList<>();

    private final int tokenExpiryMinutes;

    private final ArrayList<KeyValuePair<String, Integer>>
            failedLoginAttempts = new ArrayList<>();

    private final int maxFailedAttempts;
    private final int lockDurationMinutes;

    private final RolePermissionManager rolePermissionManager;
    private final UserAccountManager userAccountManager;
    private final AuditLogService auditLogService;

    // Temporary EventManager integration
    private final EventAccessChecker eventManager;

    // Additional security attributes

    private final ArrayList<KeyValuePair<String, Instant>>
            lockedUsers = new ArrayList<>();

    private final ArrayList<KeyValuePair<String, Instant>>
            sessionCreationTimes = new ArrayList<>();

    private final ArrayList<KeyValuePair<String, String>>
            sessionCredentialHashes = new ArrayList<>();

    private final SecureRandom secureRandom =
            new SecureRandom();

    private static final int MAX_SESSION_HOURS = 8;

    // Temporary interface for event-specific access
    @FunctionalInterface
    public interface EventAccessChecker {

        boolean canAccess(
                String userId,
                String eventId,
                String action);
    }

    // Constructor with default security settings
    public AuthorizationService(
            UserAccountManager userAccountManager,
            RolePermissionManager rolePermissionManager,
            AuditLogService auditLogService) {

        this(userAccountManager,
                rolePermissionManager,
                auditLogService,
                (userId, eventId, action) -> false,
                30, 5, 15);
    }

    // Constructor for complete system integration
    public AuthorizationService(
            UserAccountManager userAccountManager,
            RolePermissionManager rolePermissionManager,
            AuditLogService auditLogService,
            EventAccessChecker eventManager,
            int tokenExpiryMinutes,
            int maxFailedAttempts,
            int lockDurationMinutes) {

        if (userAccountManager == null ||
                rolePermissionManager == null ||
                auditLogService == null ||
                eventManager == null) {

            throw new IllegalArgumentException(
                    "Required services cannot be null.");
        }

        if (tokenExpiryMinutes <= 0 ||
                maxFailedAttempts <= 0 ||
                lockDurationMinutes <= 0) {

            throw new IllegalArgumentException(
                    "Security settings must be positive.");
        }

        this.userAccountManager = userAccountManager;
        this.rolePermissionManager = rolePermissionManager;
        this.auditLogService = auditLogService;
        this.eventManager = eventManager;

        this.tokenExpiryMinutes = tokenExpiryMinutes;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockDurationMinutes = lockDurationMinutes;
    }

    // ==========================================
    // AUTHENTICATION
    // ==========================================

    // 1. Authenticate user and create a session
    public synchronized String authenticate(
            String email, String password) {

        purgeExpiredSessions();

        if (email == null || email.isBlank() ||
                password == null ||
                password.length() > 128) {

            return null;
        }

        User user =
                userAccountManager.findUserByEmail(email);

        if (user == null) {

            recordSecurityActivity(
                    "AUTHENTICATION_FAILED",
                    null,
                    "FAILED");

            return null;
        }

        String userId = user.getUserId();

        // Reject temporarily locked accounts
        if (isLoginLocked(userId)) {

            recordSecurityActivity(
                    "LOGIN_BLOCKED",
                    userId,
                    "FAILED");

            return null;
        }

        // Reject suspended and inactive accounts
        if (!"ACTIVE".equals(user.getAccountStatus())) {

            terminateUserSessions(userId);

            recordSecurityActivity(
                    "AUTHENTICATION_FAILED",
                    userId,
                    "FAILED");

            return null;
        }

        // Delegate password verification
        String verifiedUserId =
                userAccountManager.verifyCredentials(
                        email, password);

        if (verifiedUserId == null) {

            recordFailedLogin(userId);

            return null;
        }

        // Confirm account has not changed during login
        User currentUser =
                userAccountManager.getUserProfile(
                        verifiedUserId);

        if (currentUser == null ||
                !"ACTIVE".equals(
                        currentUser.getAccountStatus()) ||
                !user.getPasswordHash().equals(
                        currentUser.getPasswordHash())) {

            return null;
        }

        // Successful login resets failed attempts
        removeValue(failedLoginAttempts, userId);
        removeValue(lockedUsers, userId);

        String sessionId = generateSessionToken();

        // Store the digest rather than the original token
        String sessionKey = digest(sessionId);

        Instant now = Instant.now();

        activeSessions.add(new KeyValuePair<>(
                sessionKey,
                now.plusSeconds(tokenExpiryMinutes * 60L)));

        sessionUsers.add(new KeyValuePair<>(
                sessionKey, userId));

        sessionCreationTimes.add(new KeyValuePair<>(
                sessionKey, now));

        sessionCredentialHashes.add(new KeyValuePair<>(
                sessionKey,
                digest(currentUser.getPasswordHash())));

        recordSecurityActivity(
                "AUTHENTICATION_SUCCESS",
                userId,
                "SUCCESS");

        return sessionId;
    }

    // ==========================================
    // AUTHORIZATION
    // ==========================================

    // 2. Authorize a requested action
    public synchronized Boolean authorize(
            String userId, String action) {

        boolean permitted =
                checkPermission(userId, action);

        if (!permitted) {

            recordSecurityActivity(
                    "AUTHORIZATION_DENIED",
                    userId,
                    "FAILED");
        }

        return permitted;
    }

    // 3. Check a specific permission
    public synchronized Boolean checkPermission(
            String userId, String permission) {

        if (userId == null ||
                permission == null ||
                permission.isBlank()) {

            return false;
        }

        User user =
                userAccountManager.getUserProfile(userId);

        if (user == null ||
                !"ACTIVE".equals(user.getAccountStatus())) {

            return false;
        }

        return rolePermissionManager
                .getUserPermissions(userId)
                .contains(permission);
    }

    // 4. Check access to a specific event
    public synchronized Boolean authorizeEventAccess(
            String userId,
            String eventId,
            String action) {

        if (eventId == null || eventId.isBlank()) {

            return false;
        }

        // Check general permission first
        if (!checkPermission(userId, action)) {

            return false;
        }

        // Check event-specific ownership or assignment
        boolean permitted =
                eventManager.canAccess(
                        userId, eventId, action);

        if (!permitted) {

            recordSecurityActivity(
                    "EVENT_ACCESS_DENIED",
                    userId,
                    "FAILED");
        }

        return permitted;
    }

    // ==========================================
    // SESSION MANAGEMENT
    // ==========================================

    // 5. Validate an existing session
    public synchronized Boolean validateSession(
            String sessionId) {

        if (!isValidTokenFormat(sessionId)) {
            return false;
        }

        String sessionKey = digest(sessionId);

        KeyValuePair<String, Instant> expiry =
                findPair(activeSessions, sessionKey);

        KeyValuePair<String, String> owner =
                findPair(sessionUsers, sessionKey);

        KeyValuePair<String, Instant> creation =
                findPair(sessionCreationTimes, sessionKey);

        KeyValuePair<String, String> credential =
                findPair(sessionCredentialHashes, sessionKey);

        if (expiry == null || owner == null ||
                creation == null || credential == null) {

            removeSessionByKey(sessionKey);

            return false;
        }

        Instant now = Instant.now();

        // Check inactivity expiry and maximum lifetime
        if (!now.isBefore(expiry.getValue()) ||
                !now.isBefore(
                        creation.getValue().plusSeconds(
                                MAX_SESSION_HOURS * 3600L))) {

            removeSessionByKey(sessionKey);

            recordSecurityActivity(
                    "SESSION_EXPIRED",
                    owner.getValue(),
                    "SUCCESS");

            return false;
        }

        User user = userAccountManager.getUserProfile(
                owner.getValue());

        // Invalidate session if account is disabled
        if (user == null ||
                !"ACTIVE".equals(user.getAccountStatus())) {

            removeSessionByKey(sessionKey);

            return false;
        }

        // Invalidate session after password changes
        if (!credential.getValue().equals(
                digest(user.getPasswordHash()))) {

            removeSessionByKey(sessionKey);

            return false;
        }

        return true;
    }

    // 6. Extend a valid session
    public synchronized Boolean refreshSession(
            String sessionId) {

        if (!validateSession(sessionId)) {

            return false;
        }

        String sessionKey = digest(sessionId);

        KeyValuePair<String, Instant> expiry =
                findPair(activeSessions, sessionKey);

        KeyValuePair<String, Instant> creation =
                findPair(sessionCreationTimes, sessionKey);

        Instant proposedExpiry =
                Instant.now().plusSeconds(
                        tokenExpiryMinutes * 60L);

        Instant maximumExpiry =
                creation.getValue().plusSeconds(
                        MAX_SESSION_HOURS * 3600L);

        // Never exceed the absolute session lifetime
        expiry.setValue(
                proposedExpiry.isBefore(maximumExpiry)
                        ? proposedExpiry
                        : maximumExpiry);

        return true;
    }

    // 7. Terminate one session
    public synchronized Boolean terminateSession(
            String sessionId) {

        if (!isValidTokenFormat(sessionId)) {

            return false;
        }

        String sessionKey = digest(sessionId);

        KeyValuePair<String, String> owner =
                findPair(sessionUsers, sessionKey);

        if (owner == null) {

            return false;
        }

        String userId = owner.getValue();

        removeSessionByKey(sessionKey);

        recordSecurityActivity(
                "SESSION_TERMINATED",
                userId,
                "SUCCESS");

        return true;
    }

    // 8. Terminate all sessions of a user
    public synchronized int terminateUserSessions(
            String userId) {

        if (userId == null) {
            return 0;
        }

        ArrayList<String> sessionsToRemove =
                new ArrayList<>();

        for (KeyValuePair<String, String> pair
                : sessionUsers) {

            if (userId.equals(pair.getValue())) {

                sessionsToRemove.add(pair.getKey());
            }
        }

        for (String sessionKey : sessionsToRemove) {

            removeSessionByKey(sessionKey);
        }

        if (!sessionsToRemove.isEmpty()) {

            recordSecurityActivity(
                    "USER_SESSIONS_TERMINATED",
                    userId,
                    "SUCCESS");
        }

        return sessionsToRemove.size();
    }

    // 9. Retrieve the authenticated session owner
    public synchronized String getSessionUser(
            String sessionId) {

        if (!validateSession(sessionId)) {

            return null;
        }

        String sessionKey = digest(sessionId);

        KeyValuePair<String, String> owner =
                findPair(sessionUsers, sessionKey);

        return owner == null
                ? null
                : owner.getValue();
    }

    // 10. Retrieve user access information
    public synchronized ArrayList<KeyValuePair<String, String>>
            getUserAccess(String sessionId) {

        ArrayList<KeyValuePair<String, String>> access =
                new ArrayList<>();

        String userId = getSessionUser(sessionId);

        if (userId == null) {

            return access;
        }

        User user =
                userAccountManager.getUserProfile(userId);

        if (user == null ||
                !"ACTIVE".equals(user.getAccountStatus())) {

            return access;
        }

        List<String> roles =
                rolePermissionManager.getUserRoles(userId);

        List<String> permissions =
                rolePermissionManager.getUserPermissions(userId);

        access.add(new KeyValuePair<>(
                "userId", user.getUserId()));

        access.add(new KeyValuePair<>(
                "fullName", user.getFullName()));

        access.add(new KeyValuePair<>(
                "accountType",
                user.getClass().getSimpleName()));

        access.add(new KeyValuePair<>(
                "accountStatus", user.getAccountStatus()));

        access.add(new KeyValuePair<>(
                "roles", String.join(",", roles)));

        access.add(new KeyValuePair<>(
                "permissions",
                String.join(",", permissions)));

        return access;
    }

    // ==========================================
    // FAILED LOGIN PROTECTION
    // ==========================================

    // 11. Record a failed login attempt
    public synchronized int recordFailedLogin(
            String userId) {

        if (userId == null ||
                userAccountManager.getUserProfile(userId)
                        == null) {

            return 0;
        }

        if (isLoginLocked(userId)) {

            return maxFailedAttempts;
        }

        KeyValuePair<String, Integer> attempt =
                findPair(failedLoginAttempts, userId);

        if (attempt == null) {

            attempt = new KeyValuePair<>(userId, 0);

            failedLoginAttempts.add(attempt);
        }

        int count = attempt.getValue() + 1;

        attempt.setValue(count);

        recordSecurityActivity(
                "FAILED_LOGIN_ATTEMPT",
                userId,
                "FAILED");

        lockLoginAfterFailedAttempts(userId);

        return count;
    }

    // 12. Check whether a login is temporarily locked
    public synchronized Boolean isLoginLocked(
            String userId) {

        KeyValuePair<String, Instant> lock =
                findPair(lockedUsers, userId);

        if (lock == null) {

            return false;
        }

        if (Instant.now().isBefore(lock.getValue())) {

            return true;
        }

        // Lock expired: reset the failed attempt counter
        removeValue(lockedUsers, userId);
        removeValue(failedLoginAttempts, userId);

        return false;
    }

    // 13. Lock login after repeated failed attempts
    public synchronized Boolean lockLoginAfterFailedAttempts(
            String userId) {

        if (userId == null) {

            return false;
        }

        if (isLoginLocked(userId)) {

            return true;
        }

        KeyValuePair<String, Integer> attempt =
                findPair(failedLoginAttempts, userId);

        if (attempt == null ||
                attempt.getValue() < maxFailedAttempts) {

            return false;
        }

        Instant unlockTime =
                Instant.now().plusSeconds(
                        lockDurationMinutes * 60L);

        lockedUsers.add(new KeyValuePair<>(
                userId, unlockTime));

        recordSecurityActivity(
                "LOGIN_TEMPORARILY_LOCKED",
                userId,
                "SUCCESS");

        return true;
    }

    // ==========================================
    // PRIVATE SUPPORTING METHODS
    // ==========================================

    private String generateSessionToken() {

        byte[] randomBytes = new byte[32];

        String token;

        do {

            secureRandom.nextBytes(randomBytes);

            token = Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(randomBytes);

        } while (findPair(
                activeSessions, digest(token)) != null);

        return token;
    }

    private boolean isValidTokenFormat(String token) {

        return token != null &&
                token.length() == 43 &&
                token.matches("[A-Za-z0-9_-]+");
    }

    private String digest(String value) {

        try {

            MessageDigest messageDigest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = messageDigest.digest(
                    value.getBytes(StandardCharsets.UTF_8));

            return Base64.getEncoder()
                    .encodeToString(hash);

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Security digest generation failed.", e);
        }
    }

    private <T> KeyValuePair<String, T> findPair(
            ArrayList<KeyValuePair<String, T>> data,
            String key) {

        if (key == null) {
            return null;
        }

        for (KeyValuePair<String, T> pair : data) {

            if (key.equals(pair.getKey())) {

                return pair;
            }
        }

        return null;
    }

    private <T> void removeValue(
            ArrayList<KeyValuePair<String, T>> data,
            String key) {

        if (key != null) {

            data.removeIf(
                    pair -> key.equals(pair.getKey()));
        }
    }

    private void removeSessionByKey(String sessionKey) {

        removeValue(activeSessions, sessionKey);
        removeValue(sessionUsers, sessionKey);
        removeValue(sessionCreationTimes, sessionKey);
        removeValue(sessionCredentialHashes, sessionKey);
    }

    private void purgeExpiredSessions() {

        ArrayList<String> expired = new ArrayList<>();

        Instant now = Instant.now();

        for (KeyValuePair<String, Instant> pair
                : activeSessions) {

            if (!now.isBefore(pair.getValue())) {

                expired.add(pair.getKey());
            }
        }

        for (String sessionKey : expired) {

            removeSessionByKey(sessionKey);
        }
    }

    private void recordSecurityActivity(
            String eventType,
            String userId,
            String status) {

        ArrayList<KeyValuePair<String, String>> data =
                new ArrayList<>();

        data.add(new KeyValuePair<>(
                "category", "AUTHENTICATION"));

        if (userId != null) {

            data.add(new KeyValuePair<>(
                    "userId", userId));
        }

        data.add(new KeyValuePair<>(
                "status", status));

        auditLogService.recordAuditEntry(
                eventType, data);
    }
}
