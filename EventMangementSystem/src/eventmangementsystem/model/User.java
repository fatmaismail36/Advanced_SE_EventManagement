/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.model;

/**
 *
 * @author DELL
 */
import java.time.LocalDateTime;
import java.util.ArrayList;
import eventmangementsystem.util.KeyValuePair;


public class User {
   
    private final String userId;
    private String fullName;
    private String email;
    private String passwordHash;
    private String accountStatus;
    private final LocalDateTime createdAt;


    public User(String userId, String fullName,
                String email, String passwordHash) {

        this(userId, fullName, email, passwordHash,
                "ACTIVE", LocalDateTime.now());
    }

   
    public User(String userId, String fullName,
                String email, String passwordHash,
                String accountStatus,
                LocalDateTime createdAt) {

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException(
                    "User ID cannot be empty.");
        }

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException(
                    "Full name cannot be empty.");
        }

        if (!isValidEmail(email)) {
            throw new IllegalArgumentException(
                    "Invalid email address.");
        }

        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException(
                    "Password hash cannot be empty.");
        }

        if (!isValidStatus(accountStatus)) {
            throw new IllegalArgumentException(
                    "Invalid account status.");
        }

        if (createdAt == null) {
            throw new IllegalArgumentException(
                    "Creation date cannot be null.");
        }

        this.userId = userId;
        this.fullName = fullName.trim();
        this.email = email.trim();
        this.passwordHash = passwordHash;
        this.accountStatus = accountStatus;
        this.createdAt = createdAt;
    }

   
    public String getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

  
    public Boolean updateProfile(
            ArrayList<KeyValuePair<String, String>> profileData) {

        if (profileData == null || profileData.isEmpty()) {
            return false;
        }

        String newFullName = this.fullName;
        String newEmail = this.email;

        for (KeyValuePair<String, String> item : profileData) {

            if (item == null ||
                item.getKey() == null ||
                item.getValue() == null) {

                return false;
            }

            switch (item.getKey()) {

                case "fullName":

                    if (item.getValue().isBlank()) {
                        return false;
                    }

                    newFullName = item.getValue().trim();
                    break;

                case "email":

                    if (!isValidEmail(item.getValue())) {
                        return false;
                    }

                    newEmail = item.getValue().trim();
                    break;

                default:
                    return false;
            }
        }

        
        this.fullName = newFullName;
        this.email = newEmail;

        return true;
    }


    public Boolean changeAccountStatus(String status) {

        if (!isValidStatus(status)) {
            return false;
        }

        if (accountStatus.equals(status)) {
            return true;
        }

        switch (accountStatus) {

            case "ACTIVE":
                if (status.equals("SUSPENDED") ||
                    status.equals("INACTIVE")) {

                    this.accountStatus = status;
                    return true;
                }
                break;

            case "SUSPENDED":
                if (status.equals("ACTIVE") ||
                    status.equals("INACTIVE")) {

                    this.accountStatus = status;
                    return true;
                }
                break;

            case "INACTIVE":
                if (status.equals("ACTIVE")) {

                    this.accountStatus = status;
                    return true;
                }
                break;

            default:
                return false;
        }

        return false;
    }

   
    public void setPasswordHash(String passwordHash) {

        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException(
                    "Password hash cannot be empty.");
        }

        this.passwordHash = passwordHash;
    }


    private boolean isValidEmail(String email) {

        return email != null &&
               email.trim().matches(
                       "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }

    
    private boolean isValidStatus(String status) {

        return "ACTIVE".equals(status) ||
               "INACTIVE".equals(status) ||
               "SUSPENDED".equals(status);
    }
}

