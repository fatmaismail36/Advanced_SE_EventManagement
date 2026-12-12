/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.rmi.dto;

/**
 *
 * @author zeina
 */

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import eventmangementsystem.util.KeyValuePair;

public class ValidationCacheDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String eventId;
    private String staffId;

    private Instant generatedAt;
    private Instant expiresAt;

    private String qrVerificationKey;

    private ArrayList<CachedTicketDTO> ticketRecords;

    private ArrayList<KeyValuePair<String, String>>
            zonePermissions;

    private ArrayList<CachedStaffAssignmentDTO>
            staffAssignments;

    public ValidationCacheDTO() {
        ticketRecords = new ArrayList<>();
        zonePermissions = new ArrayList<>();
        staffAssignments = new ArrayList<>();
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(Instant generatedAt) {
        this.generatedAt = generatedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getQrVerificationKey() {
        return qrVerificationKey;
    }

    public void setQrVerificationKey(
            String qrVerificationKey) {
        this.qrVerificationKey = qrVerificationKey;
    }

    public ArrayList<CachedTicketDTO> getTicketRecords() {
        return ticketRecords;
    }

    public void setTicketRecords(
            ArrayList<CachedTicketDTO> ticketRecords) {
        this.ticketRecords = ticketRecords;
    }

    public ArrayList<KeyValuePair<String, String>>
            getZonePermissions() {
        return zonePermissions;
    }

    public void setZonePermissions(
            ArrayList<KeyValuePair<String, String>>
                    zonePermissions) {
        this.zonePermissions = zonePermissions;
    }

    public ArrayList<CachedStaffAssignmentDTO>
            getStaffAssignments() {
        return staffAssignments;
    }

    public void setStaffAssignments(
            ArrayList<CachedStaffAssignmentDTO>
                    staffAssignments) {
        this.staffAssignments = staffAssignments;
    }
}
