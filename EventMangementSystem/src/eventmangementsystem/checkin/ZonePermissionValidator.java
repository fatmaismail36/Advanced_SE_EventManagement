/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.checkin;
import eventmangementsystem.util.KeyValuePair;
import java.time.Instant;
import java.util.ArrayList;


/**
 *
 * @author zeina
 */

public class ZonePermissionValidator {

    public ZonePermissionValidator() {
    }

    // Validate that an identifier is not null or blank
    private boolean isValidId(String id) {

        return id != null
                && !id.isBlank();
    }

    // Check whether cached permissions contain
    // a matching ticket type and zone
    private boolean hasCachedZonePermission(
            String ticketTypeId,
            String zoneId,
            ArrayList<KeyValuePair<String, String>> cachedGrants) {

        if (cachedGrants == null
                || cachedGrants.isEmpty()) {

            return false;
        }

        for (KeyValuePair<String, String> grant : cachedGrants) {

            if (grant == null) {
                continue;
            }

            if (ticketTypeId.equals(grant.getKey())
                    && zoneId.equals(grant.getValue())) {

                return true;
            }
        }

        return false;
    }

    // Verify offline zone access using trusted cached data
    public boolean validateOfflineZoneEntry(
            String ticketTypeId,
            String eventId,
            String zoneId,
            String cachedEventId,
            Instant cacheGeneratedAt,
            Instant cacheExpiresAt,
            Instant scanTime,
            ArrayList<KeyValuePair<String, String>> cachedGrants) {

        // Validate required identifiers
        if (!isValidId(ticketTypeId)
                || !isValidId(eventId)
                || !isValidId(zoneId)
                || !isValidId(cachedEventId)) {

            return false;
        }

        // Prevent using permissions from another event
        if (!eventId.equals(cachedEventId)) {

            return false;
        }

        // Validate cache timestamps
        if (cacheGeneratedAt == null
                || cacheExpiresAt == null
                || scanTime == null) {

            return false;
        }

        // Reject an invalid cache validity period
        if (!cacheExpiresAt.isAfter(cacheGeneratedAt)) {

            return false;
        }

        // Reject scans before the cache was generated
        if (scanTime.isBefore(cacheGeneratedAt)) {

            return false;
        }

        // Reject expired cache data
        if (!scanTime.isBefore(cacheExpiresAt)) {

            return false;
        }

        // Search for the requested zone permission
        return hasCachedZonePermission(
                ticketTypeId,
                zoneId,
                cachedGrants);
    }

    /*
     * Online functionality will be implemented
     * after integrating ZoneAccessManager.
     *
     * Remaining UML operations:
     *
     * validateZoneEntry()
     * getZoneGrants()
     * verifyTicketZonePermission()
     * verifyZoneBelongsToEvent()
     */
}