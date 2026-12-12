/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.model;

import java.time.LocalDateTime;

public class GroupInvitation implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    private String invitationId;
    private String bookingId;
    private String ticketId;
    private String inviteeEmail;
    private String acceptedByAttendeeId;
    private String status;
    private LocalDateTime sentAt;
    private LocalDateTime respondedAt;

    // Default constructor
    public GroupInvitation() {
    }

    // Parameterized constructor
    public GroupInvitation(String invitationId,
                           String bookingId,
                           String ticketId,
                           String inviteeEmail) {

        if (inviteeEmail == null || inviteeEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Invitee email cannot be empty.");
        }

        this.invitationId = invitationId;
        this.bookingId = bookingId;
        this.ticketId = ticketId;
        this.inviteeEmail = inviteeEmail.trim();
        this.acceptedByAttendeeId = null;
        this.status = "PENDING";
        this.sentAt = LocalDateTime.now();
        this.respondedAt = null;
    }

    // Accept the invitation
    public boolean accept(String attendeeId) {

        if (!"PENDING".equals(status)) {
            return false;
        }

        if (attendeeId == null || attendeeId.isBlank()) {
            return false;
        }

        this.acceptedByAttendeeId = attendeeId;
        this.status = "ACCEPTED";
        this.respondedAt = LocalDateTime.now();

        return true;
    }

    // Decline the invitation
    public boolean decline() {

        if (!"PENDING".equals(status)) {
            return false;
        }

        this.status = "DECLINED";
        this.respondedAt = LocalDateTime.now();

        return true;
    }

    // Check whether the invitation belongs to an email
    public boolean isAddressedTo(String email) {

        if (email == null || inviteeEmail == null) {
            return false;
        }

        return inviteeEmail.equalsIgnoreCase(email.trim());
    }

    // Return the invitation status
    public String getStatus() {
        return status;
    }

    // Getters
    public String getInvitationId() {
        return invitationId;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getTicketId() {
        return ticketId;
    }

    public String getInviteeEmail() {
        return inviteeEmail;
    }

    public String getAcceptedByAttendeeId() {
        return acceptedByAttendeeId;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }
}
