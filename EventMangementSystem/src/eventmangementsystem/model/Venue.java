package eventmangementsystem.model;

/**
 * «entity» Venue  (NEW - UML change approved by Rawan)
 *
 * A place that can host events, with the most people it can hold.
 * Needed by ResourceAllocator.validateVenueCapacity() and
 * findAvailableVenues(). Stored in MongoDB "venues" by ResourceAllocator.
 */
public class Venue implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    private String venueId;
    private String name;
    private int capacity;

    /** Empty constructor: Gson uses it when reading from MongoDB. */
    public Venue() {
    }

    public Venue(String venueId, String name, int capacity) {
        if (venueId == null || venueId.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Venue id and name cannot be empty.");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero.");
        }
        this.venueId = venueId.trim();
        this.name = name.trim();
        this.capacity = capacity;
    }

    /** True if the venue can hold this many people. */
    public boolean canHold(int people) {
        return people >= 0 && people <= capacity;
    }

    public String getVenueId() { return venueId; }
    public String getName() { return name; }
    public int getCapacity() { return capacity; }

    @Override
    public String toString() {
        return venueId + " | " + name + " | capacity " + capacity;
    }
}
