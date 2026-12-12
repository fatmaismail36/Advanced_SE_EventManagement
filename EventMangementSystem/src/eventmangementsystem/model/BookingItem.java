/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.model;

public class BookingItem implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    private String bookingItemId;
    private String ticketTypeId;
    private int quantity;
    private float unitPrice;

    // Default constructor for database deserialization
    public BookingItem() {
    }

    // Parameterized constructor
    public BookingItem(String bookingItemId,
                       String ticketTypeId,
                       int quantity,
                       float unitPrice) {

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero.");
        }

        if (!Float.isFinite(unitPrice) || unitPrice < 0) {
            throw new IllegalArgumentException(
                    "Unit price must be finite and non-negative.");
        }

        this.bookingItemId = bookingItemId;
        this.ticketTypeId = ticketTypeId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    // Getters
    public String getBookingItemId() {
        return bookingItemId;
    }

    public String getTicketTypeId() {
        return ticketTypeId;
    }

    public int getQuantity() {
        return quantity;
    }

    public float getUnitPrice() {
        return unitPrice;
    }

    // Calculate the subtotal
    public float getSubtotal() {
        return quantity * unitPrice;
    }
}

