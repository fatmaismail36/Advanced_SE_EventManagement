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
import eventmangementsystem.model.Attendee;
import eventmangementsystem.model.Admin;
import eventmangementsystem.model.EntranceStaff;
import eventmangementsystem.model.EventOrganizer;
import eventmangementsystem.audit.AuditLogService;
import eventmangementsystem.db.UserRepository;
import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Locale;
import java.util.Base64;
import java.util.function.BiPredicate;
import java.time.Instant;
import java.security.SecureRandom;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class UserAccountManager {
    private final ArrayList<User> users = new ArrayList<>();
    private final ArrayList<KeyValuePair<String, String>> accountIndex = new ArrayList<>();
    private final ArrayList<KeyValuePair<String, String>> accountPolicy = new ArrayList<>();
    private final List<String> allowedStatuses = new ArrayList<>();
    private final ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String, String>>>>
            passwordResetTokens = new ArrayList<>();
    private final int resetTokenExpiryMinutes = 15;
    private final BiPredicate<String, String> notificationService;
    private final AuditLogService auditLogService;
    private final UserRepository repository;
    private final SecureRandom secureRandom = new SecureRandom();
    private static final int PASSWORD_ITERATIONS = 600000;
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH = 256;
    
    

    // Original in-memory constructor, kept for your existing tests.
    public UserAccountManager(AuditLogService auditLogService,
            BiPredicate<String, String> notificationService) {
        this(auditLogService, notificationService, null);
    }

    // Persistent constructor: use on the RMI server with one shared manager instance.
    public UserAccountManager(AuditLogService auditLogService,
            BiPredicate<String, String> notificationService, UserRepository repository) {
        if (auditLogService == null || notificationService == null)
            throw new IllegalArgumentException("Required services cannot be null.");
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
        this.repository = repository;
        allowedStatuses.addAll(List.of("ACTIVE", "INACTIVE", "SUSPENDED"));
        accountPolicy.add(new KeyValuePair<>("minPasswordLength", "12"));
        accountPolicy.add(new KeyValuePair<>("maxPasswordLength", "128"));
    }

    public synchronized String createUserAccount(ArrayList<KeyValuePair<String, String>> userData) {
        if (!validateUserData(userData)) return null;
        String type = getValue(userData, "userType");
        if (type != null && !"ATTENDEE".equals(type)) return null;
        String id = UUID.randomUUID().toString();
        String language = getValue(userData, "preferredLanguage");
        String notifications = getValue(userData, "notificationPreference");
        User user;
        try {
            user = new Attendee(id, getValue(userData, "fullName"),
                    normalizeEmail(getValue(userData, "email")), hashPassword(getValue(userData, "password")),
                    language == null ? "EN" : language, notifications == null ? "EMAIL" : notifications);
        } catch (IllegalArgumentException ex) {
            return null;
        }
        return registerUser(user) ? id : null;
    }

    public synchronized Boolean validateUserData(ArrayList<KeyValuePair<String, String>> userData) {
        if (userData == null || userData.isEmpty()) return false;
        String name = getValue(userData, "fullName");
        String email = getValue(userData, "email");
        String type = getValue(userData, "userType");
        String language = getValue(userData, "preferredLanguage");
        String preference = getValue(userData, "notificationPreference");
        return name != null && !name.isBlank() && isValidEmail(email) && !isEmailRegistered(email)
                && isValidPassword(getValue(userData, "password"))
                && (type == null || "ATTENDEE".equals(type))
                && (language == null || List.of("EN", "AR").contains(language))
                && (preference == null || List.of("EMAIL", "IN_APP", "BOTH", "NONE").contains(preference));
    }

    // Read-only copy of the account policy (e.g. password length),
    // so clients can show the real rules instead of inventing their own.
    public synchronized ArrayList<KeyValuePair<String, String>> getAccountPolicy() {
        ArrayList<KeyValuePair<String, String>> copy = new ArrayList<>();
        for (KeyValuePair<String, String> pair : accountPolicy) {
            copy.add(new KeyValuePair<>(pair.getKey(), pair.getValue()));
        }
        return copy;
    }

    public synchronized Boolean isEmailRegistered(String email) {
        if (email == null) return false;
        if (repository != null) return repository.emailExists(email);
        String normalized = normalizeEmail(email);
        for (KeyValuePair<String, String> pair : accountIndex) {
            if (normalized.equals(pair.getKey())) return true;
        }
        return false;
    }

    public synchronized Boolean updateUserAccount(String userId,
            ArrayList<KeyValuePair<String, String>> changes) {
        User user = getUserProfile(userId);
        if (user == null || changes == null || changes.isEmpty()) return false;
        String oldEmail = normalizeEmail(user.getEmail());
        String oldName = user.getFullName();
        ArrayList<KeyValuePair<String, String>> validated = new ArrayList<>();
        for (KeyValuePair<String, String> change : changes) {
            if (change == null || change.getKey() == null || change.getValue() == null) return false;
            if ("email".equals(change.getKey())) {
                if (!isValidEmail(change.getValue())) return false;
                String newEmail = normalizeEmail(change.getValue());
                if (!oldEmail.equals(newEmail) && isEmailRegistered(newEmail)) return false;
                validated.add(new KeyValuePair<>("email", newEmail));
            } else if ("fullName".equals(change.getKey())) {
                validated.add(new KeyValuePair<>(change.getKey(), change.getValue()));
            } else return false;
        }
        if (!user.updateProfile(validated)) return false;
        if (repository != null && !repository.updateProfile(user, oldEmail, oldName)) return false;
        String newEmail = normalizeEmail(user.getEmail());
        if (!oldEmail.equals(newEmail)) {
            if (repository == null) {
                accountIndex.removeIf(pair -> userId.equals(pair.getValue()));
                accountIndex.add(new KeyValuePair<>(newEmail, userId));
            }
            invalidateResetTokens(userId);
        }
        recordAccountActivity("ACCOUNT_UPDATED", userId, "SUCCESS", null);
        return true;
    }

    public synchronized Boolean removeUserAccount(String userId) {
        return changeStatus(userId, "INACTIVE", "ACCOUNT_REMOVED", null);
    }

    public synchronized List<User> listUserAccounts() {
        return repository == null ? new ArrayList<>(users) : repository.findAll();
    }

    public synchronized User getUserProfile(String userId) {
        if (userId == null) return null;
        if (repository != null) return repository.findById(userId);
        for (User user : users) if (userId.equals(user.getUserId())) return user;
        return null;
    }

    public synchronized List<User> searchUsers(String keyword) {
        ArrayList<User> results = new ArrayList<>();
        if (keyword == null || keyword.isBlank()) return results;
        String query = keyword.trim().toLowerCase(Locale.ROOT);
        for (User user : listUserAccounts()) {
            if (user.getFullName().toLowerCase(Locale.ROOT).contains(query) ||
                    user.getEmail().toLowerCase(Locale.ROOT).contains(query) ||
                    user.getUserId().toLowerCase(Locale.ROOT).contains(query)) results.add(user);
        }
        return results;
    }

    public synchronized String getAccountStatus(String userId) {
        User user = getUserProfile(userId);
        return user == null ? null : user.getAccountStatus();
    }

    public synchronized Boolean activateAccount(String userId) {
        return changeStatus(userId, "ACTIVE", "ACCOUNT_ACTIVATED", null);
    }

    public synchronized Boolean deactivateAccount(String userId) {
        return changeStatus(userId, "INACTIVE", "ACCOUNT_DEACTIVATED", null);
    }

    public synchronized Boolean suspendAccount(String userId, String reason) {
        if (reason == null || reason.isBlank()) return false;
        return changeStatus(userId, "SUSPENDED", "ACCOUNT_SUSPENDED", reason.trim());
    }

    public synchronized String verifyCredentials(String email, String password) {
        User user = findUserByEmail(email);
        if (user == null || !"ACTIVE".equals(user.getAccountStatus())) return null;
        if (!verifyPassword(password, user.getPasswordHash())) {
            recordAccountActivity("LOGIN_FAILED", user.getUserId(), "FAILED", null);
            return null;
        }
        recordAccountActivity("CREDENTIALS_VERIFIED", user.getUserId(), "SUCCESS", null);
        return user.getUserId();
    }

    public synchronized Boolean changePassword(String userId, String oldPassword, String newPassword) {
        User user = getUserProfile(userId);
        if (user == null || !"ACTIVE".equals(user.getAccountStatus()) || !isValidPassword(newPassword)) return false;
        String previousHash = user.getPasswordHash();
        if (!verifyPassword(oldPassword, previousHash) || verifyPassword(newPassword, previousHash)) return false;
        user.setPasswordHash(hashPassword(newPassword));
        if (repository != null && !repository.updatePassword(user, previousHash)) return false;
        invalidateResetTokens(userId);
        recordAccountActivity("PASSWORD_CHANGED", userId, "SUCCESS", null);
        return true;
    }

    public synchronized Boolean resetPassword(String userId) {
        User user = getUserProfile(userId);
        return user != null && requestPasswordReset(user.getEmail());
    }

    public synchronized Boolean requestPasswordReset(String email) {
        if (!isValidEmail(email)) return false;
        User user = findUserByEmail(email);
        if (user == null || !"ACTIVE".equals(user.getAccountStatus())) return true;
        invalidateResetTokens(user.getUserId());
        String token = createPasswordResetToken(email);
        if (token == null) return true;
        boolean delivered;
        try { delivered = notificationService.test(user.getEmail(), token); }
        catch (RuntimeException ex) { delivered = false; }
        if (!delivered) {
            invalidateResetTokens(user.getUserId());
            recordAccountActivity("PASSWORD_RESET_DELIVERY_FAILED", user.getUserId(), "FAILED", null);
        } else recordAccountActivity("PASSWORD_RESET_REQUESTED", user.getUserId(), "SUCCESS", null);
        return true; // Generic public response.
    }

    public synchronized Boolean completePasswordReset(String token, String newPassword) {
        if (!isValidPassword(newPassword)) return false;
        String userId = validatePasswordResetToken(token);
        if (userId == null) return false;
        User user = getUserProfile(userId);
        if (user == null || !"ACTIVE".equals(user.getAccountStatus())) return false;
        String previousHash = user.getPasswordHash();
        if (verifyPassword(newPassword, previousHash)) return false;
        user.setPasswordHash(hashPassword(newPassword));
        if (repository != null) {
            // Consume once, then perform a conditional password update.
            // If the update fails, a new recovery request is required.
            if (!repository.consumeResetToken(digestToken(token), userId)) return false;
            if (!repository.updatePassword(user, previousHash)) return false;
        }
        invalidateResetTokens(userId);
        recordAccountActivity("PASSWORD_RESET_COMPLETED", userId, "SUCCESS", null);
        return true;
    }
    
    public synchronized String createAdminAccount(
        String fullName,
        String email,
        String password,
        String adminLevel) {

    
    if (fullName == null || fullName.isBlank()) {
        return null;
    }

    
    if (!isValidEmail(email) || isEmailRegistered(email)) {
        return null;
    }

    
    if (!isValidPassword(password)) {
        return null;
    }

    
    if (!"ADMIN".equals(adminLevel) &&
            !"SUPER_ADMIN".equals(adminLevel)) {

        return null;
    }

    
    String userId = UUID.randomUUID().toString();

    
    Admin admin = new Admin(
            userId,
            fullName,
            normalizeEmail(email),
            hashPassword(password),
            adminLevel
    );

    
    if (!registerUser(admin)) {
        return null;
    }

    return userId;
   }


    
    /**
     * Creates an ACTIVE staff-side account (admin use only, never public
     * sign-up). accountType: ENTRANCE_STAFF or EVENT_ORGANIZER (which also
     * needs organizationName). The caller assigns the matching role.
     * Returns the new userId, or null if the details are not valid.
     */
    public synchronized String createStaffAccount(String fullName, String email, String password,
                                                  String accountType, String organizationName) {
        if (fullName == null || fullName.isBlank() || !isValidEmail(email) || isEmailRegistered(email)
                || !isValidPassword(password)) {
            return null;
        }
        String userId = UUID.randomUUID().toString();
        User user;
        try {
            if ("ENTRANCE_STAFF".equals(accountType)) {
                user = new EntranceStaff(userId, fullName.trim(), normalizeEmail(email), hashPassword(password),
                        "ACTIVE", java.time.LocalDateTime.now(), null);
            } else if ("EVENT_ORGANIZER".equals(accountType)) {
                user = new EventOrganizer(userId, fullName.trim(), normalizeEmail(email), hashPassword(password),
                        "ACTIVE", java.time.LocalDateTime.now(), organizationName, null);
            } else {
                return null;
            }
        } catch (IllegalArgumentException ex) {
            return null;
        }
        return registerUser(user) ? userId : null;
    }

    public synchronized Boolean registerUser(User user) {
        if (user == null || getUserProfile(user.getUserId()) != null || isEmailRegistered(user.getEmail())) return false;
        if (repository != null) {
            if (!repository.insert(user)) return false;
        } else {
            users.add(user);
            accountIndex.add(new KeyValuePair<>(normalizeEmail(user.getEmail()), user.getUserId()));
        }
        recordAccountActivity("ACCOUNT_CREATED", user.getUserId(), "SUCCESS", null);
        return true;
    }

    private String createPasswordResetToken(String email) {
        User user = findUserByEmail(email);
        if (user == null) return null;
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        Instant expiresAt = Instant.now().plusSeconds(resetTokenExpiryMinutes * 60L);
        String digest = digestToken(token);
        if (repository != null) {
            repository.saveResetToken(digest, user.getUserId(), expiresAt);
        } else {
            ArrayList<KeyValuePair<String, String>> data = new ArrayList<>();
            data.add(new KeyValuePair<>("userId", user.getUserId()));
            data.add(new KeyValuePair<>("expiresAt", expiresAt.toString()));
            passwordResetTokens.add(new KeyValuePair<>(digest, data));
        }
        return token;
    }

    private String validatePasswordResetToken(String token) {
        if (token == null || token.isBlank() || token.length() != 43) return null;
        String hash = digestToken(token);
        if (repository != null) return repository.findResetToken(hash);
        passwordResetTokens.removeIf(pair -> !Instant.now().isBefore(
                Instant.parse(getValue(pair.getValue(), "expiresAt"))));
        for (KeyValuePair<String, ArrayList<KeyValuePair<String, String>>> pair : passwordResetTokens) {
            if (hash.equals(pair.getKey())) return getValue(pair.getValue(), "userId");
        }
        return null;
    }

    private void invalidateResetTokens(String userId) {
        if (repository != null) repository.invalidateResetTokens(userId);
        else passwordResetTokens.removeIf(pair -> userId.equals(getValue(pair.getValue(), "userId")));
    }

    private String hashPassword(String password) {
        byte[] salt = new byte[SALT_LENGTH];
        secureRandom.nextBytes(salt);
        byte[] hash = derivePasswordHash(password, salt, PASSWORD_ITERATIONS);
        return "PBKDF2_SHA256$" + PASSWORD_ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt)
                + "$" + Base64.getEncoder().encodeToString(hash);
    }

    private byte[] derivePasswordHash(String password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_LENGTH);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (Exception ex) {
            throw new IllegalStateException("Password hashing failed.", ex);
        } finally { spec.clearPassword(); }
    }

    private boolean verifyPassword(String password, String storedHash) {
        if (password == null || storedHash == null || password.length() > 128) return false;
        try {
            String[] parts = storedHash.split("\\$");
            if (parts.length != 4 || !"PBKDF2_SHA256".equals(parts[0])) return false;
            int iterations = Integer.parseInt(parts[1]);
            if (iterations != PASSWORD_ITERATIONS) return false;
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            if (salt.length != SALT_LENGTH || expected.length != HASH_LENGTH / 8) return false;
            return MessageDigest.isEqual(expected, derivePasswordHash(password, salt, iterations));
        } catch (IllegalArgumentException ex) { return false; }
    }

    private String digestToken(String token) {
        try {
            return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) { throw new IllegalStateException("Token hashing failed.", ex); }
    }

    private Boolean changeStatus(String userId, String status, String eventType, String reason) {
        User user = getUserProfile(userId);
        if (user == null || !allowedStatuses.contains(status)) return false;
        String previousStatus = user.getAccountStatus();
        if (!user.changeAccountStatus(status)) return false;
        if (repository != null && !repository.updateStatus(user, previousStatus)) return false;
        if (!"ACTIVE".equals(status)) invalidateResetTokens(userId);
        recordAccountActivity(eventType, userId, "SUCCESS", reason);
        return true;
    }

    synchronized  User findUserByEmail(String email) {
        if (email == null) return null;
        if (repository != null) return repository.findByEmail(email);
        String normalized = normalizeEmail(email);
        for (KeyValuePair<String, String> pair : accountIndex) {
            if (normalized.equals(pair.getKey())) return getUserProfile(pair.getValue());
        }
        return null;
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private boolean isValidEmail(String email) {
        return email != null && email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }
    private boolean isValidPassword(String password) {
        int min = Integer.parseInt(getValue(accountPolicy, "minPasswordLength"));
        int max = Integer.parseInt(getValue(accountPolicy, "maxPasswordLength"));
        return password != null && password.length() >= min && password.length() <= max && !password.isBlank();
    }
    private String getValue(ArrayList<KeyValuePair<String, String>> data, String key) {
        if (data != null) for (KeyValuePair<String, String> pair : data) {
            if (pair != null && key.equals(pair.getKey())) return pair.getValue();
        }
        return null;
    }
    private void recordAccountActivity(String type, String userId, String status, String reason) {
        ArrayList<KeyValuePair<String, String>> data = new ArrayList<>();
        data.add(new KeyValuePair<>("category", "USER_MANAGEMENT"));
        data.add(new KeyValuePair<>("userId", userId));
        data.add(new KeyValuePair<>("status", status));
        if (reason != null) data.add(new KeyValuePair<>("reason", reason));
        auditLogService.recordAuditEntry(type, data);
    }
    // Temporary server-side administrator password recovery
public synchronized Boolean resetAdminPassword(
        String email, String newPassword) {

    User user = findUserByEmail(email);

    if (!(user instanceof Admin)) {
        return false;
    }

    if (!"ACTIVE".equals(user.getAccountStatus())) {
        return false;
    }

    if (!isValidPassword(newPassword)) {
        return false;
    }

    if (repository == null) {
        return false;
    }

    String previousHash = user.getPasswordHash();

    user.setPasswordHash(hashPassword(newPassword));

    if (!repository.updatePassword(user, previousHash)) {
        return false;
    }

    invalidateResetTokens(user.getUserId());

    recordAccountActivity(
            "ADMIN_PASSWORD_RESET",
            user.getUserId(),
            "SUCCESS",
            null);

    return true;
}
}
