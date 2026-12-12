package eventmangementsystem.model;

/**
 * «entity» Equipment  (NEW - UML change approved by Rawan)
 *
 * One piece of equipment that can be reserved for events, e.g.
 * equipmentId "SCN-07", type "SCANNER". Needed by
 * ResourceAllocator.findAvailableEquipment(). Stored in MongoDB
 * "equipment" by ResourceAllocator.
 */
public class Equipment implements java.io.Serializable {

    private static final long serialVersionUID = 1L;   // sent to the Swing client over RMI as a read-only copy

    private String equipmentId;
    private String type;

    /** Empty constructor: Gson uses it when reading from MongoDB. */
    public Equipment() {
    }

    public Equipment(String equipmentId, String type) {
        if (equipmentId == null || equipmentId.isBlank() || type == null || type.isBlank()) {
            throw new IllegalArgumentException("Equipment id and type cannot be empty.");
        }
        this.equipmentId = equipmentId.trim();
        this.type = type.trim().toUpperCase();     // "scanner" and "Scanner" are the same type
    }

    /** True if this is of the given type (any upper/lower case). */
    public boolean isOfType(String type) {
        return type != null && this.type != null && this.type.equalsIgnoreCase(type.trim());
    }

    public String getEquipmentId() { return equipmentId; }
    public String getType() { return type; }

    @Override
    public String toString() {
        return equipmentId + " | " + type;
    }
}
