/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Booking implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    private String bookingId;
    private String attendeeId;
    private String eventId;
    private String bookingType;
    private LocalDateTime bookingDate;
    private float discountAmount;
    private float totalAmount;
    private String bookingStatus;

    private List<BookingItem> items = new ArrayList<>();
    private List<Ticket> tickets = new ArrayList<>();
    private List<GroupInvitation> invitations = new ArrayList<>();

    // Default constructor
    public Booking() {
        this.bookingStatus = "PENDING";
        this.bookingDate = LocalDateTime.now();
    }

    // Parameterized constructor
    public Booking(String bookingId,
                   String attendeeId,
                   String eventId,
                   String bookingType) {

        this();

        this.bookingId = bookingId;
        this.attendeeId = attendeeId;
        this.eventId = eventId;
        this.bookingType = bookingType;
        this.discountAmount = 0.0f;
        this.totalAmount = 0.0f;
    }

    // Calculate the total after discount
    public float calculateTotal() {

        float subtotal = 0.0f;

        for (BookingItem item : items) {
            subtotal += item.getSubtotal();
        }

        totalAmount = Math.max(
                0.0f, subtotal - discountAmount);

        return totalAmount;
    }

    // Apply a discount calculated by PromotionManager
    public void applyDiscount(float amount) {

        if (!"PENDING".equals(bookingStatus)) {
            throw new IllegalStateException(
                    "Booking is not pending.");
        }

        float subtotal = 0.0f;

        for (BookingItem item : items) {
            subtotal += item.getSubtotal();
        }

        if (!Float.isFinite(amount)
                || amount < 0
                || amount > subtotal) {

            throw new IllegalArgumentException(
                    "Invalid discount amount.");
        }

        this.discountAmount = amount;
        calculateTotal();
    }

    // Add a booking item
    public void addItem(BookingItem item) {

        if (!"PENDING".equals(bookingStatus)) {
            throw new IllegalStateException(
                    "Cannot modify this booking.");
        }

        if (item == null || item.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Invalid booking item.");
        }

        for (BookingItem existing : items) {
            if (java.util.Objects.equals(
                    existing.getBookingItemId(),
                    item.getBookingItemId())) {

                throw new IllegalArgumentException(
                        "Duplicate booking item.");
            }
        }

        items.add(item);

        // Previous discount must be recalculated
        discountAmount = 0.0f;

        calculateTotal();
    }

    // Confirm the booking
    public boolean confirm() {

        if (!"PENDING".equals(bookingStatus)) {
            return false;
        }

        if (items.isEmpty()) {
            return false;
        }

        calculateTotal();
        bookingStatus = "CONFIRMED";

        return true;
    }

    // Cancel the booking
    public boolean cancel() {

        if (!"PENDING".equals(bookingStatus)
                && !"CONFIRMED".equals(bookingStatus)) {

            return false;
        }

        bookingStatus = "CANCELLED";

        return true;
    }

    // Mark the booking as failed
    public boolean markFailed(String reason) {

        if (!"PENDING".equals(bookingStatus)) {
            return false;
        }

        if (reason == null || reason.isBlank()) {
            return false;
        }

        bookingStatus = "FAILED";

        return true;
    }

    // Get booking status
    public String getStatus() {
        return bookingStatus;
    }

    // Verify booking ownership
    public boolean isOwnedBy(String userId) {

        return userId != null
                && userId.equals(attendeeId);
    }

    // Associate an issued ticket
    public void addTicket(Ticket ticket) {

        if (!"CONFIRMED".equals(bookingStatus)) {
            throw new IllegalStateException(
                    "Booking must be confirmed.");
        }

        if (ticket == null
                || bookingId == null
                || !bookingId.equals(ticket.getBookingId())) {

            throw new IllegalArgumentException(
                    "Invalid ticket for this booking.");
        }

        for (Ticket existing : tickets) {
            if (java.util.Objects.equals(
                    existing.getTicketId(),
                    ticket.getTicketId())) {

                throw new IllegalArgumentException(
                        "Duplicate ticket.");
            }
        }

        tickets.add(ticket);
    }

    // Associate a group invitation
    public void addInvitation(GroupInvitation invitation) {

        if (!"GROUP".equalsIgnoreCase(bookingType)) {
            throw new IllegalStateException(
                    "Not a group booking.");
        }

        if (!"PENDING".equals(bookingStatus)
                && !"CONFIRMED".equals(bookingStatus)) {

            throw new IllegalStateException(
                    "Booking is not active.");
        }

        if (invitation == null
                || bookingId == null
                || !bookingId.equals(
                        invitation.getBookingId())) {

            throw new IllegalArgumentException(
                    "Invalid invitation.");
        }

        for (GroupInvitation existing : invitations) {
            if (java.util.Objects.equals(
                    existing.getInvitationId(),
                    invitation.getInvitationId())) {

                throw new IllegalArgumentException(
                        "Duplicate invitation.");
            }
        }

        invitations.add(invitation);
    }

    // Getters
    public String getBookingId() {
        return bookingId;
    }

    public String getAttendeeId() {
        return attendeeId;
    }

    public String getEventId() {
        return eventId;
    }

    public String getBookingType() {
        return bookingType;
    }

    public LocalDateTime getBookingDate() {
        return bookingDate;
    }

    public float getDiscountAmount() {
        return discountAmount;
    }

    public float getTotalAmount() {
        return totalAmount;
    }

    public List<BookingItem> getItems() {
        return new ArrayList<>(items);
    }

    public List<Ticket> getTickets() {
        return new ArrayList<>(tickets);
    }

    public List<GroupInvitation> getInvitations() {
        return new ArrayList<>(invitations);
    }
}
