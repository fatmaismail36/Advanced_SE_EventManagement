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

public class Admin extends User {

    private final String adminLevel;

    
    public Admin(String userId, String fullName,
                 String email, String passwordHash,
                 String adminLevel) {

        this(userId, fullName, email, passwordHash,
             "ACTIVE", LocalDateTime.now(), adminLevel);
    }

    
    public Admin(String userId, String fullName,
                 String email, String passwordHash,
                 String accountStatus,
                 LocalDateTime createdAt,
                 String adminLevel) {

        super(userId, fullName, email, passwordHash,
              accountStatus, createdAt);

        if (adminLevel == null || adminLevel.isBlank()) {
            throw new IllegalArgumentException(
                    "Admin level cannot be empty.");
        }

        this.adminLevel = adminLevel.trim();
    }

    public String getAdminLevel() {
        return adminLevel;
    }
}
