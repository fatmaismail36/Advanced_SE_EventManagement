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

public class Attendee extends User {

   
    private String preferredLanguage;
    private String notificationPreference;

   
    public Attendee(String userId, String fullName,
                String email, String passwordHash,
                String preferredLanguage,
                String notificationPreference) {

    this(userId, fullName, email, passwordHash,
         "ACTIVE", LocalDateTime.now(),
         preferredLanguage, notificationPreference);
    }

   
    public Attendee(String userId, String fullName,
                    String email, String passwordHash,
                    String accountStatus,
                    LocalDateTime createdAt,
                    String preferredLanguage,
                    String notificationPreference) {

        super(userId, fullName, email, passwordHash,
              accountStatus, createdAt);

        if (!isValidLanguage(preferredLanguage)) {
            throw new IllegalArgumentException(
                    "Invalid preferred language.");
        }

        if (!isValidNotificationPreference(
                notificationPreference)) {
            throw new IllegalArgumentException(
                    "Invalid notification preference.");
        }

        this.preferredLanguage = preferredLanguage;
        this.notificationPreference = notificationPreference;
    }

    
    public String getPreferredLanguage() {
        return preferredLanguage;
    }

   
    public String getNotificationPreference() {
        return notificationPreference;
    }

    
    public Boolean setPreferredLanguage(String preferredLanguage) {

        if (!isValidLanguage(preferredLanguage)) {
            return false;
        }

        this.preferredLanguage = preferredLanguage;
        return true;
    }

    
    public Boolean setNotificationPreference(
            String notificationPreference) {

        if (!isValidNotificationPreference(
                notificationPreference)) {
            return false;
        }

        this.notificationPreference = notificationPreference;
        return true;
    }

    
    private boolean isValidLanguage(String language) {

        return "EN".equals(language) ||
               "AR".equals(language);
    }

    
    private boolean isValidNotificationPreference(
            String preference) {

        return "EMAIL".equals(preference) ||
               "IN_APP".equals(preference) ||
               "BOTH".equals(preference) ||
               "NONE".equals(preference);
    }
}

