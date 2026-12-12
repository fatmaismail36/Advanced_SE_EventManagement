package eventmangementsystem.model;

import java.time.LocalDateTime;

/**
 * EntranceStaff  (UML package 1, a fixed account type that extends User)
 *
 * A staff member who scans tickets at the gates. The only extra data is
 * the scan device they hold right now (0 or 1 device: UML [0..1]).
 *
 * No database code here:
 *  - the staff account is stored by Nany's UserAccountManager (users);
 *  - which event / gate / shift a staff member works is stored by
 *    EntranceStaffManager and StaffShiftScheduler;
 *  - which device is assigned is recorded by ResourceAllocator.
 */
public class EntranceStaff extends User {

    // ----- Attribute from the UML: scanDeviceId [0..1] (null = no device) -----
    private String scanDeviceId;

    public EntranceStaff(
            String userId,
            String fullName,
            String email,
            String passwordHash,
            String accountStatus,
            LocalDateTime createdAt,
            String scanDeviceId) {

        super(userId, fullName, email, passwordHash, accountStatus, createdAt);

        // An empty text means "no device", stored as null.
        this.scanDeviceId = isBlank(scanDeviceId) ? null : scanDeviceId.trim();
    }

    // ===================== UML methods =====================

    /** The device this staff member holds, or null if none. */
    public String getScanDeviceId() {
        return scanDeviceId;
    }

    /**
     * Gives a device to this staff member.
     * False if the id is empty or they already hold a device
     * (they must release it first: only one device at a time).
     */
    public Boolean assignScanDevice(String deviceId) {
        if (isBlank(deviceId) || scanDeviceId != null) {
            return false;
        }
        this.scanDeviceId = deviceId.trim();
        return true;
    }

    /** Takes the device back. False if they did not hold one. */
    public Boolean releaseScanDevice() {
        if (scanDeviceId == null) {
            return false;
        }
        this.scanDeviceId = null;
        return true;
    }

    // ===================== Helpers =====================

    /** True if this staff member currently holds a device. */
    public boolean hasScanDevice() {
        return scanDeviceId != null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public String toString() {
        return getUserId() + " | " + getFullName() + " | device "
                + (scanDeviceId == null ? "none" : scanDeviceId);
    }
}
