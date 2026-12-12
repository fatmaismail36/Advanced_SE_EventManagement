package eventmangementsystem.rmi;

// GENERATED from the GUI call inventory (see INTEGRATION_REPORT.md); edit policies with care.

import eventmangementsystem.rmi.interfaces.RemoteEventOperationsService;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

/**
 * Server endpoint of RemoteEventOperationsService: checks the session and the per-method rule
 * (permission, event ownership, booking/ticket/invitation ownership) with the
 * ONE shared AuthorizationService, then calls the SAME manager instance from
 * ApplicationServices. Methods marked server-only in the policy table (payment
 * confirmation, ticket issue, offer fulfilment, password-reset delivery) are
 * deliberately not exposed.
 */
final class EventOperationsRemoteEndpoint implements RemoteEventOperationsService {

    private final ApplicationServices s;
    private final RemoteRequestGate gate;

    EventOperationsRemoteEndpoint(ApplicationServices services, RemoteRequestGate gate) {
        this.s = services;
        this.gate = gate;
    }


    @Override
    public Boolean cancelEvent(String sessionId, String eventId, String reason) {
        return gate.call(sessionId, "eventManager.cancelEvent", uid -> {
            return s.eventManager().cancelEvent(eventId, reason);
        });
    }

    @Override
    public String createEvent(String sessionId, String organizerId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> details) {
        return gate.call(sessionId, "eventManager.createEvent", uid -> {
            gate.requireSelfOrPermission(uid, organizerId, "MANAGE_USERS");
            return s.eventManager().createEvent(organizerId, details);
        });
    }

    @Override
    public String duplicateEvent(String sessionId, String eventId, java.time.LocalDateTime newDate) {
        return gate.call(sessionId, "eventManager.duplicateEvent", uid -> {
            return s.eventManager().duplicateEvent(eventId, newDate);
        });
    }

    @Override
    public int getEventCapacity(String sessionId, String eventId) {
        return gate.call(sessionId, "eventManager.getEventCapacity", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.eventManager().getEventCapacity(eventId);
        });
    }

    @Override
    public eventmangementsystem.model.Event getEventDetails(String sessionId, String eventId) {
        return gate.call(sessionId, "eventManager.getEventDetails", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.eventManager().getEventDetails(eventId);
        });
    }

    @Override
    public List<eventmangementsystem.model.Event> listOrganizerEvents(String sessionId, String organizerId) {
        return gate.call(sessionId, "eventManager.listOrganizerEvents", uid -> {
            gate.requireSelfOrPermission(uid, organizerId, "MANAGE_USERS");
            return s.eventManager().listOrganizerEvents(organizerId);
        });
    }

    @Override
    public Boolean publishEvent(String sessionId, String eventId) {
        return gate.call(sessionId, "eventManager.publishEvent", uid -> {
            return s.eventManager().publishEvent(eventId);
        });
    }

    @Override
    public Boolean updateEvent(String sessionId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> changes) {
        return gate.call(sessionId, "eventManager.updateEvent", uid -> {
            return s.eventManager().updateEvent(eventId, changes);
        });
    }

    @Override
    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> browseEvents(String sessionId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> filters) {
        return gate.call(sessionId, "eventCatalog.browseEvents", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.eventCatalog().browseEvents(filters);
        });
    }

    @Override
    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> filterEventsByCategory(String sessionId, String category) {
        return gate.call(sessionId, "eventCatalog.filterEventsByCategory", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.eventCatalog().filterEventsByCategory(category);
        });
    }

    @Override
    public void rebuildIndex(String sessionId) {
        gate.call(sessionId, "eventCatalog.rebuildIndex", uid -> {
            gate.requirePermission(uid, "MANAGE_EVENTS");
            s.eventCatalog().rebuildIndex();
            return null;
        });
    }

    @Override
    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> searchEvents(String sessionId, String query) {
        return gate.call(sessionId, "eventCatalog.searchEvents", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.eventCatalog().searchEvents(query);
        });
    }

    @Override
    public int size(String sessionId) {
        return gate.call(sessionId, "eventCatalog.size", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.eventCatalog().size();
        });
    }

    @Override
    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> sortEventsByDate(String sessionId, List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> events) {
        return gate.call(sessionId, "eventCatalog.sortEventsByDate", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.eventCatalog().sortEventsByDate(events);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> viewEventDetails(String sessionId, String eventId) {
        return gate.call(sessionId, "eventCatalog.viewEventDetails", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.eventCatalog().viewEventDetails(eventId);
        });
    }

    @Override
    public String getDeliveryChannel(String sessionId) {
        return gate.call(sessionId, "notificationService.getDeliveryChannel", uid -> {
            return s.notificationService().getDeliveryChannel();
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>>> getFailedNotifications(String sessionId) {
        return gate.call(sessionId, "notificationService.getFailedNotifications", uid -> {
            gate.requirePermission(uid, "MANAGE_EVENTS");
            return s.notificationService().getFailedNotifications();
        });
    }

    @Override
    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> getNotificationsForRecipient(String sessionId, String recipientId) {
        return gate.call(sessionId, "notificationService.getNotificationsForRecipient", uid -> {
            gate.requireSelf(uid, recipientId);
            return s.notificationService().getNotificationsForRecipient(recipientId);
        });
    }

    @Override
    public int getRetryLimit(String sessionId) {
        return gate.call(sessionId, "notificationService.getRetryLimit", uid -> {
            return s.notificationService().getRetryLimit();
        });
    }

    @Override
    public int getUnreadCount(String sessionId, String recipientId) {
        return gate.call(sessionId, "notificationService.getUnreadCount", uid -> {
            gate.requireSelf(uid, recipientId);
            return s.notificationService().getUnreadCount(recipientId);
        });
    }

    @Override
    public Boolean markAsRead(String sessionId, String notificationId) {
        return gate.call(sessionId, "notificationService.markAsRead", uid -> {
            gate.requireNotificationRecipient(uid, notificationId);
            return s.notificationService().markAsRead(notificationId);
        });
    }

    @Override
    public Boolean retryFailedNotification(String sessionId, String notificationId) {
        return gate.call(sessionId, "notificationService.retryFailedNotification", uid -> {
            gate.requirePermission(uid, "MANAGE_EVENTS");
            return s.notificationService().retryFailedNotification(notificationId);
        });
    }

    @Override
    public Boolean sendQRTicket(String sessionId, String ticketId, String attendeeId) {
        return gate.call(sessionId, "notificationService.sendQRTicket", uid -> {
            if (!uid.equals(attendeeId)) { gate.requireTicketEventOrganizer(uid, ticketId, attendeeId); } else { gate.requireTicketOwner(uid, ticketId); }
            return s.notificationService().sendQRTicket(ticketId, attendeeId);
        });
    }

    @Override
    public Boolean allocateEquipment(String sessionId, String eventId, List<String> equipmentIds) {
        return gate.call(sessionId, "resourceAllocator.allocateEquipment", uid -> {
            return s.resourceAllocator().allocateEquipment(eventId, equipmentIds);
        });
    }

    @Override
    public Boolean allocateVenue(String sessionId, String eventId, String venueId) {
        return gate.call(sessionId, "resourceAllocator.allocateVenue", uid -> {
            return s.resourceAllocator().allocateVenue(eventId, venueId);
        });
    }

    @Override
    public Boolean checkResourceAvailability(String sessionId, String resourceId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        return gate.call(sessionId, "resourceAllocator.checkResourceAvailability", uid -> {
            gate.requirePermission(uid, "MANAGE_RESOURCES");
            return s.resourceAllocator().checkResourceAvailability(resourceId, start, end);
        });
    }

    @Override
    public List<String> findAvailableEquipment(String sessionId, String equipmentType, java.time.LocalDateTime start, java.time.LocalDateTime end, int quantity) {
        return gate.call(sessionId, "resourceAllocator.findAvailableEquipment", uid -> {
            gate.requirePermission(uid, "MANAGE_RESOURCES");
            return s.resourceAllocator().findAvailableEquipment(equipmentType, start, end, quantity);
        });
    }

    @Override
    public List<String> findAvailableVenues(String sessionId, java.time.LocalDateTime start, java.time.LocalDateTime end, int minCapacity) {
        return gate.call(sessionId, "resourceAllocator.findAvailableVenues", uid -> {
            gate.requirePermission(uid, "MANAGE_RESOURCES");
            return s.resourceAllocator().findAvailableVenues(start, end, minCapacity);
        });
    }

    @Override
    public String getDeviceHolder(String sessionId, String deviceId) {
        return gate.call(sessionId, "resourceAllocator.getDeviceHolder", uid -> {
            gate.requirePermission(uid, "MANAGE_RESOURCES");
            return s.resourceAllocator().getDeviceHolder(deviceId);
        });
    }

    @Override
    public List<String> getEventEquipment(String sessionId, String eventId) {
        return gate.call(sessionId, "resourceAllocator.getEventEquipment", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_RESOURCES");
            return s.resourceAllocator().getEventEquipment(eventId);
        });
    }

    @Override
    public String getEventVenue(String sessionId, String eventId) {
        return gate.call(sessionId, "resourceAllocator.getEventVenue", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.resourceAllocator().getEventVenue(eventId);
        });
    }

    @Override
    public Boolean reallocateResource(String sessionId, String eventId, String oldResourceId, String newResourceId) {
        return gate.call(sessionId, "resourceAllocator.reallocateResource", uid -> {
            return s.resourceAllocator().reallocateResource(eventId, oldResourceId, newResourceId);
        });
    }

    @Override
    public Boolean registerEquipment(String sessionId, eventmangementsystem.model.Equipment item) {
        return gate.call(sessionId, "resourceAllocator.registerEquipment", uid -> {
            return s.resourceAllocator().registerEquipment(item);
        });
    }

    @Override
    public Boolean registerVenue(String sessionId, eventmangementsystem.model.Venue venue) {
        return gate.call(sessionId, "resourceAllocator.registerVenue", uid -> {
            return s.resourceAllocator().registerVenue(venue);
        });
    }

    @Override
    public Boolean releaseEventResources(String sessionId, String eventId) {
        return gate.call(sessionId, "resourceAllocator.releaseEventResources", uid -> {
            return s.resourceAllocator().releaseEventResources(eventId);
        });
    }

    @Override
    public Boolean validateResourceAllocation(String sessionId, String eventId) {
        return gate.call(sessionId, "resourceAllocator.validateResourceAllocation", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_RESOURCES");
            return s.resourceAllocator().validateResourceAllocation(eventId);
        });
    }

    @Override
    public int getEntranceStaffCount(String sessionId, String eventId) {
        return gate.call(sessionId, "entranceStaffManager.getEntranceStaffCount", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_STAFF");
            return s.entranceStaffManager().getEntranceStaffCount(eventId);
        });
    }

    @Override
    public List<String> getStaffEvents(String sessionId, String staffId) {
        return gate.call(sessionId, "entranceStaffManager.getStaffEvents", uid -> {
            gate.requireSelfOrPermission(uid, staffId, "MANAGE_STAFF");
            return s.entranceStaffManager().getStaffEvents(staffId);
        });
    }

    @Override
    public String getStaffStatus(String sessionId, String staffId) {
        return gate.call(sessionId, "entranceStaffManager.getStaffStatus", uid -> {
            gate.requireSelfOrPermission(uid, staffId, "MANAGE_STAFF");
            return s.entranceStaffManager().getStaffStatus(staffId);
        });
    }

    @Override
    public List<String> listEntranceStaffIds(String sessionId, String eventId) {
        return gate.call(sessionId, "entranceStaffManager.listEntranceStaffIds", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_STAFF");
            return s.entranceStaffManager().listEntranceStaffIds(eventId);
        });
    }

    @Override
    public Boolean registerEntranceStaff(String sessionId, String eventId, String staffId) {
        return gate.call(sessionId, "entranceStaffManager.registerEntranceStaff", uid -> {
            return s.entranceStaffManager().registerEntranceStaff(eventId, staffId);
        });
    }

    @Override
    public Boolean removeEntranceStaff(String sessionId, String eventId, String staffId) {
        return gate.call(sessionId, "entranceStaffManager.removeEntranceStaff", uid -> {
            return s.entranceStaffManager().removeEntranceStaff(eventId, staffId);
        });
    }

    @Override
    public Boolean updateStaffStatus(String sessionId, String staffId, String status) {
        return gate.call(sessionId, "entranceStaffManager.updateStaffStatus", uid -> {
            return s.entranceStaffManager().updateStaffStatus(staffId, status);
        });
    }

    @Override
    public Boolean validateStaffEligibility(String sessionId, String eventId, String staffId) {
        return gate.call(sessionId, "entranceStaffManager.validateStaffEligibility", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_STAFF");
            return s.entranceStaffManager().validateStaffEligibility(eventId, staffId);
        });
    }

    @Override
    public Boolean acceptShift(String sessionId, String staffId, String shiftId) {
        return gate.call(sessionId, "staffShiftScheduler.acceptShift", uid -> {
            return s.staffShiftScheduler().acceptShift(staffId, shiftId);
        });
    }

    @Override
    public Boolean assignEntranceGate(String sessionId, String staffId, String gateId, String shiftId) {
        return gate.call(sessionId, "staffShiftScheduler.assignEntranceGate", uid -> {
            return s.staffShiftScheduler().assignEntranceGate(staffId, gateId, shiftId);
        });
    }

    @Override
    public String assignStaffShift(String sessionId, String staffId, String eventId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        return gate.call(sessionId, "staffShiftScheduler.assignStaffShift", uid -> {
            return s.staffShiftScheduler().assignStaffShift(staffId, eventId, start, end);
        });
    }

    @Override
    public Double calculateStaffWorkload(String sessionId, String staffId) {
        return gate.call(sessionId, "staffShiftScheduler.calculateStaffWorkload", uid -> {
            gate.requireSelfOrPermission(uid, staffId, "MANAGE_STAFF");
            return s.staffShiftScheduler().calculateStaffWorkload(staffId);
        });
    }

    @Override
    public Boolean checkStaffAvailability(String sessionId, String staffId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        return gate.call(sessionId, "staffShiftScheduler.checkStaffAvailability", uid -> {
            gate.requireSelfOrPermission(uid, staffId, "MANAGE_STAFF");
            return s.staffShiftScheduler().checkStaffAvailability(staffId, start, end);
        });
    }

    @Override
    public List<eventmangementsystem.model.StaffShift> getEventStaffAssignments(String sessionId, String eventId) {
        return gate.call(sessionId, "staffShiftScheduler.getEventStaffAssignments", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_STAFF");
            return s.staffShiftScheduler().getEventStaffAssignments(eventId);
        });
    }

    @Override
    public int getMaxHoursPerStaff(String sessionId) {
        return gate.call(sessionId, "staffShiftScheduler.getMaxHoursPerStaff", uid -> {
            return s.staffShiftScheduler().getMaxHoursPerStaff();
        });
    }

    @Override
    public List<eventmangementsystem.model.StaffShift> getStaffSchedule(String sessionId, String staffId) {
        return gate.call(sessionId, "staffShiftScheduler.getStaffSchedule", uid -> {
            gate.requireSelfOrPermission(uid, staffId, "MANAGE_STAFF");
            return s.staffShiftScheduler().getStaffSchedule(staffId);
        });
    }

    @Override
    public Boolean reassignStaffShift(String sessionId, String shiftId, String newStaffId) {
        return gate.call(sessionId, "staffShiftScheduler.reassignStaffShift", uid -> {
            return s.staffShiftScheduler().reassignStaffShift(shiftId, newStaffId);
        });
    }

    @Override
    public Boolean validateShiftCoverage(String sessionId, String eventId) {
        return gate.call(sessionId, "staffShiftScheduler.validateShiftCoverage", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_STAFF");
            return s.staffShiftScheduler().validateShiftCoverage(eventId);
        });
    }

    @Override
    public Boolean verifyStaffAssignment(String sessionId, String staffId, String eventId, String gateId, java.time.LocalDateTime at) {
        return gate.call(sessionId, "staffShiftScheduler.verifyStaffAssignment", uid -> {
            gate.requireSelfOrPermission(uid, staffId, "MANAGE_STAFF");
            return s.staffShiftScheduler().verifyStaffAssignment(staffId, eventId, gateId, at);
        });
    }

    @Override
    public Boolean assignTicketZoneAccess(String sessionId, String ticketTypeId, List<String> zoneIds) {
        return gate.call(sessionId, "zoneAccessManager.assignTicketZoneAccess", uid -> {
            return s.zoneAccessManager().assignTicketZoneAccess(ticketTypeId, zoneIds);
        });
    }

    @Override
    public String createEventZone(String sessionId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> zoneData) {
        return gate.call(sessionId, "zoneAccessManager.createEventZone", uid -> {
            return s.zoneAccessManager().createEventZone(eventId, zoneData);
        });
    }

    @Override
    public List<String> getAllowedZonesForTicketType(String sessionId, String ticketTypeId) {
        return gate.call(sessionId, "zoneAccessManager.getAllowedZonesForTicketType", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.zoneAccessManager().getAllowedZonesForTicketType(ticketTypeId);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getEventZoneGrants(String sessionId, String eventId) {
        return gate.call(sessionId, "zoneAccessManager.getEventZoneGrants", uid -> {
            gate.requireEvent(uid, eventId, "MANAGE_EVENTS");
            return s.zoneAccessManager().getEventZoneGrants(eventId);
        });
    }

    @Override
    public List<eventmangementsystem.model.EventZone> getEventZones(String sessionId, String eventId) {
        return gate.call(sessionId, "zoneAccessManager.getEventZones", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.zoneAccessManager().getEventZones(eventId);
        });
    }

    @Override
    public Boolean removeEventZone(String sessionId, String eventId, String zoneId) {
        return gate.call(sessionId, "zoneAccessManager.removeEventZone", uid -> {
            return s.zoneAccessManager().removeEventZone(eventId, zoneId);
        });
    }

    @Override
    public Boolean removeZoneAccess(String sessionId, String ticketTypeId, String zoneId) {
        return gate.call(sessionId, "zoneAccessManager.removeZoneAccess", uid -> {
            return s.zoneAccessManager().removeZoneAccess(ticketTypeId, zoneId);
        });
    }

    @Override
    public Boolean updateEventZone(String sessionId, String zoneId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> changes) {
        return gate.call(sessionId, "zoneAccessManager.updateEventZone", uid -> {
            return s.zoneAccessManager().updateEventZone(zoneId, changes);
        });
    }

    @Override
    public boolean isZoneAllowed(String sessionId, String ticketTypeId, String zoneId) {
        return gate.call(sessionId, "zoneAccessManager.isZoneAllowed", uid -> {
            gate.requirePermission(uid, "BROWSE_EVENTS");
            return s.zoneAccessManager().isZoneAllowed(ticketTypeId, zoneId);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getEntranceGateActivity(String sessionId, String eventId) {
        return gate.call(sessionId, "attendanceDashboardService.getEntranceGateActivity", uid -> {
            return s.attendanceDashboardService().getEntranceGateActivity(eventId);
        });
    }

    @Override
    public int getRefreshIntervalSeconds(String sessionId) {
        return gate.call(sessionId, "attendanceDashboardService.getRefreshIntervalSeconds", uid -> {
            return s.attendanceDashboardService().getRefreshIntervalSeconds();
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> refreshDashboard(String sessionId, String eventId) {
        return gate.call(sessionId, "attendanceDashboardService.refreshDashboard", uid -> {
            return s.attendanceDashboardService().refreshDashboard(eventId);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> viewRealTimeAttendanceDashboard(String sessionId, String eventId) {
        return gate.call(sessionId, "attendanceDashboardService.viewRealTimeAttendanceDashboard", uid -> {
            return s.attendanceDashboardService().viewRealTimeAttendanceDashboard(eventId);
        });
    }

    @Override
    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> getRecentCheckIns(String sessionId, String eventId) {
        return gate.call(sessionId, "attendanceDashboardService.getRecentCheckIns", uid -> {
            return s.attendanceDashboardService().getRecentCheckIns(eventId);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> calculateOperationsSummary(String sessionId, String eventId) {
        return gate.call(sessionId, "eventReportGenerator.calculateOperationsSummary", uid -> {
            return s.eventReportGenerator().calculateOperationsSummary(eventId);
        });
    }

    @Override
    public Boolean deleteReport(String sessionId, String reportId) {
        return gate.call(sessionId, "eventReportGenerator.deleteReport", uid -> {
            return s.eventReportGenerator().deleteReport(reportId);
        });
    }

    @Override
    public String exportReport(String sessionId, String reportId, String format) {
        return gate.call(sessionId, "eventReportGenerator.exportReport", uid -> {
            return s.eventReportGenerator().exportReport(reportId, format);
        });
    }

    @Override
    public String generateEventReport(String sessionId, String eventId, ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> filters) {
        return gate.call(sessionId, "eventReportGenerator.generateEventReport", uid -> {
            return s.eventReportGenerator().generateEventReport(eventId, filters);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getEventPerformanceSummary(String sessionId, String eventId) {
        return gate.call(sessionId, "eventReportGenerator.getEventPerformanceSummary", uid -> {
            return s.eventReportGenerator().getEventPerformanceSummary(eventId);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> getReport(String sessionId, String reportId) {
        return gate.call(sessionId, "eventReportGenerator.getReport", uid -> {
            return s.eventReportGenerator().getReport(reportId);
        });
    }

    @Override
    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> listReports(String sessionId, String eventId) {
        return gate.call(sessionId, "eventReportGenerator.listReports", uid -> {
            return s.eventReportGenerator().listReports(eventId);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> calculateTicketSales(String sessionId, String eventId) {
        return gate.call(sessionId, "eventReportGenerator.calculateTicketSales", uid -> {
            return s.eventReportGenerator().calculateTicketSales(eventId);
        });
    }

    @Override
    public ArrayList<eventmangementsystem.util.KeyValuePair<String, String>> calculateBookingStatistics(String sessionId, String eventId) {
        return gate.call(sessionId, "eventReportGenerator.calculateBookingStatistics", uid -> {
            return s.eventReportGenerator().calculateBookingStatistics(eventId);
        });
    }

    @Override
    public List<ArrayList<eventmangementsystem.util.KeyValuePair<String, String>>> pollEventChanges(String sessionId, long afterSeq) {
        return gate.call(sessionId, "eventManager.pollEventChanges", uid -> {
            gate.requirePermission(uid, "MANAGE_EVENTS");
            return s.eventChangeFeed().changesAfter(afterSeq, eventId -> gate.canAccessEvent(uid, eventId, "MANAGE_EVENTS"));
        });
    }

}
