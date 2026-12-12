/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package eventmangementsystem.model;

public class TicketType implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    private String ticketTypeId;
    private String eventId;
    private String typeName;
    private float price;
    private int capacity;
    private int availableQuantity;

    // Default constructor
    public TicketType() {
    }

    // Parameterized constructor
    public TicketType(String ticketTypeId,
                      String eventId,
                      String typeName,
                      float price,
                      int capacity) {

        if (!Float.isFinite(price) || price < 0) {
            throw new IllegalArgumentException(
                    "Invalid ticket price.");
        }

        if (capacity < 0) {
            throw new IllegalArgumentException(
                    "Capacity cannot be negative.");
        }

        this.ticketTypeId = ticketTypeId;
        this.eventId = eventId;
        this.typeName = typeName;
        this.price = price;
        this.capacity = capacity;
        this.availableQuantity = capacity;
    }

    // Check whether enough tickets are available
    public synchronized boolean checkAvailability(
            int quantity) {

        return quantity > 0
                && quantity <= availableQuantity;
    }

    // Update the ticket price
    public synchronized boolean updatePrice(float price) {

        if (!Float.isFinite(price) || price < 0) {
            return false;
        }

        this.price = price;
        return true;
    }

    // Update the maximum ticket capacity
    public synchronized boolean updateCapacity(
            int capacity) {

        int allocatedQuantity =
                this.capacity - availableQuantity;

        if (capacity < 0
                || capacity < allocatedQuantity) {

            return false;
        }

        this.capacity = capacity;

        this.availableQuantity =
                capacity - allocatedQuantity;

        return true;
    }

    // Return the available ticket quantity
    public synchronized int getAvailableQuantity() {
        return availableQuantity;
    }

    // Reserve or allocate available tickets
    public synchronized boolean decreaseAvailableQuantity(
            int quantity) {

        if (!checkAvailability(quantity)) {
            return false;
        }

        availableQuantity -= quantity;

        return true;
    }

    // Restore tickets after cancellation or release
    public synchronized boolean restoreAvailableQuantity(
            int quantity) {

        if (quantity <= 0
                || quantity > capacity - availableQuantity) {

            return false;
        }

        availableQuantity += quantity;

        return true;
    }

    // Getters
    public String getTicketTypeId() {
        return ticketTypeId;
    }

    public String getEventId() {
        return eventId;
    }

    public String getTypeName() {
        return typeName;
    }

    public synchronized float getPrice() {
        return price;
    }

    public synchronized int getCapacity() {
        return capacity;
    }
}
