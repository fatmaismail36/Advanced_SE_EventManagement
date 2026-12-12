package eventmangementsystem.analytics;

import eventmangementsystem.auth.AuthorizationService;
import com.google.gson.GsonBuilder;
import com.mongodb.MongoException;
import eventmangementsystem.booking.BookingManager;
import eventmangementsystem.booking.TicketInventoryManager;
import eventmangementsystem.booking.WaitingListManager;
import eventmangementsystem.db.SyncedRepository;
import eventmangementsystem.event.EventManager;
import eventmangementsystem.event.EventObserver;
import eventmangementsystem.model.Booking;
import eventmangementsystem.model.BookingItem;
import eventmangementsystem.model.Event;
import eventmangementsystem.model.StaffShift;
import eventmangementsystem.model.TicketType;
import eventmangementsystem.payment.Payment;
import eventmangementsystem.payment.PaymentProcessor;
import eventmangementsystem.payment.PaymentRecordsRepository;
import eventmangementsystem.payment.Refund;
import eventmangementsystem.staff.ResourceAllocator;
import eventmangementsystem.staff.StaffShiftScheduler;
import eventmangementsystem.util.KeyValuePair;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * EventReportGenerator  (UML package 7: Analytics and Auditing)
 *
 * Builds a report of one event from several parts (templates):
 *   TICKET_SALES  - tickets sold (Andro), payments and refunds (Fatma)
 *   BOOKINGS      - bookings, cancellations       (Andro)
 *   ATTENDANCE    - from AttendanceDashboardService (check-ins from Zeinab's CheckInManager)
 *   OPERATIONS    - staff shifts + venue/equipment (works now)
 *   PERFORMANCE   - the short overview of all of it
 * Every value is a KeyValuePair "SECTION.key" -> value, e.g.
 * "OPERATIONS.shiftsAccepted" -> "3". A value that is not known yet is
 * "UNKNOWN" - never a made-up number.
 *
 * Reports are saved in MongoDB "event_reports" (UML generatedReports),
 * so they can be listed, read, exported or deleted later.
 * exportReport returns the TEXT / CSV / JSON as a String; it does not
 * write files, so the GUI or RMI side decides where it goes.
 *
 * Andro's BookingManager and TicketInventoryManager (UML attributes) are
 * connected with connectBookingServices(...). Not connected (stand-alone
 * tests): TICKET_SALES and BOOKINGS stay UNKNOWN, as before.
 * Revenue = totals of CONFIRMED bookings. Real payments and refunds need
 * Fatma's PaymentProcessor, so dataStatus says so.
 *
 * Filters (UML reportFilters), keys:
 *   "sections" : comma list of templates, e.g. "ATTENDANCE,OPERATIONS"
 *   "format"   : default export format of the report (TEXT, CSV, JSON)
 */
public class EventReportGenerator {

    public static final String TICKET_SALES = "TICKET_SALES";
    public static final String BOOKINGS = "BOOKINGS";
    public static final String ATTENDANCE = "ATTENDANCE";
    public static final String OPERATIONS = "OPERATIONS";
    public static final String PERFORMANCE = "PERFORMANCE";
    public static final String FILTER_SECTIONS = "sections";
    public static final String FILTER_FORMAT = "format";
    public static final String UNKNOWN = "UNKNOWN";
    public static final String DATA_STATUS = "dataStatus";
    /**
     * Nany's permission name for reports. Security: every public report
     * method needs it for the event (its organizer or a SUPER_ADMIN).
     * The checks are done once per call; the private "...Data" helpers do
     * the work, so one report does not ask AuthorizationService six times.
     */
    public static final String VIEW_EVENT_REPORTS = "VIEW_EVENT_REPORTS";

    // ----- Attributes from the UML -----
    private final List<String> reportTemplates =
            Arrays.asList(TICKET_SALES, BOOKINGS, ATTENDANCE, OPERATIONS, PERFORMANCE);
    private String reportExportFormat = "TEXT";
    private final List<String> supportedFormats = Arrays.asList("TEXT", "CSV", "JSON");
    private ArrayList<KeyValuePair<String, String>> reportFilters = new ArrayList<>();
    private final SyncedRepository<ReportRecord> generatedReports;     // "event_reports"
    private final EventManager eventManager;
    private volatile BookingManager bookingManager;                     // null = not connected
    private volatile TicketInventoryManager ticketInventoryManager;     // null = not connected
    private volatile WaitingListManager waitingListManager;             // for the waiting-list count
    private final AttendanceDashboardService attendanceDashboardService;
    private volatile PaymentProcessor paymentProcessor;                 // Fatma: payment attempts (null = not connected)
    private volatile PaymentRecordsRepository paymentRecords;           // Fatma: refunds (read only)
    private final StaffShiftScheduler staffShiftScheduler;
    private final ResourceAllocator resourceAllocator;

    /** Private storage format of "event_reports". */
    private static class ReportRecord {
        String reportId;
        String eventId;
        String generatedAt;
        String format;
        List<KeyValuePair<String, String>> data = new ArrayList<>();
    }

    public EventReportGenerator(EventManager eventManager, AttendanceDashboardService attendanceDashboardService,
                                StaffShiftScheduler staffShiftScheduler, ResourceAllocator resourceAllocator) {
        if (eventManager == null || attendanceDashboardService == null
                || staffShiftScheduler == null || resourceAllocator == null) {
            throw new IllegalArgumentException("All managers are required.");
        }
        this.eventManager = eventManager;
        this.attendanceDashboardService = attendanceDashboardService;
        this.staffShiftScheduler = staffShiftScheduler;
        this.resourceAllocator = resourceAllocator;
        this.generatedReports = new SyncedRepository<>("event_reports", ReportRecord.class, r -> r.reportId);
    }

    /** Connects Andro's booking side, so sales and bookings are real numbers. */
    public void connectBookingServices(BookingManager bookingManager,
                                       TicketInventoryManager ticketInventoryManager,
                                       WaitingListManager waitingListManager) {
        this.bookingManager = bookingManager;
        this.ticketInventoryManager = ticketInventoryManager;
        this.waitingListManager = waitingListManager;
    }

    /** Connects Fatma's payment records, so revenue is real payments minus completed refunds. */
    public void connectPaymentServices(PaymentProcessor paymentProcessor, PaymentRecordsRepository paymentRecords) {
        this.paymentProcessor = paymentProcessor;
        this.paymentRecords = paymentRecords;
    }

    // ===================== Reports =====================

    /**
     * Builds and saves a report. Returns its reportId, or null if the
     * event's data is not valid or a filter is wrong.
     */
    public String generateEventReport(String eventId, ArrayList<KeyValuePair<String, String>> filters) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        if (!validateReportData(eventId)) {
            return null;
        }
        try {
            applyFilters(filters);
        } catch (IllegalArgumentException e) {
            return null;
        }
        Event event = eventManager.getEventDetails(eventId);
        List<String> sections = chosenSections();
        ReportRecord r = new ReportRecord();
        r.reportId = "RPT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        r.eventId = event.getEventId();
        r.generatedAt = now().toString();
        r.format = reportExportFormat;
        r.data.add(new KeyValuePair<>("reportId", r.reportId));
        r.data.add(new KeyValuePair<>("eventId", r.eventId));
        r.data.add(new KeyValuePair<>("eventName", event.getEventName()));
        r.data.add(new KeyValuePair<>("generatedAt", r.generatedAt));
        r.data.add(new KeyValuePair<>("sections", String.join(",", sections)));
        for (String section : sections) {
            for (KeyValuePair<String, String> kv : sectionData(section, eventId)) {
                r.data.add(new KeyValuePair<>(section + "." + kv.getKey(), kv.getValue()));
            }
        }
        try {
            generatedReports.save(r);
            return r.reportId;
        } catch (MongoException e) {
            System.err.println("Could not save report: " + e.getMessage());
            return null;
        }
    }

    /** All values of a saved report, or null if there is no such report. */
    public ArrayList<KeyValuePair<String, String>> getReport(String reportId) {
        ReportRecord r = find(reportId);
        requirePermission(VIEW_EVENT_REPORTS, r == null ? null : r.eventId);
        return r == null ? null : copy(r.data);
    }

    /** The saved reports of an event, newest first. */
    public List<ArrayList<KeyValuePair<String, String>>> listReports(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        List<ReportRecord> found = new ArrayList<>();
        if (eventId != null) {
            for (ReportRecord r : generatedReports.findAll()) {
                if (eventId.trim().equals(r.eventId)) found.add(r);
            }
        }
        found.sort(Comparator.comparing((ReportRecord r) -> r.generatedAt).reversed());
        List<ArrayList<KeyValuePair<String, String>>> result = new ArrayList<>();
        for (ReportRecord r : found) result.add(copy(r.data));
        return result;
    }

    /**
     * The report as TEXT, CSV or JSON. format null = the report's own
     * format. Returns null for an unknown report or format.
     */
    public String exportReport(String reportId, String format) {
        ReportRecord r = find(reportId);
        requirePermission(VIEW_EVENT_REPORTS, r == null ? null : r.eventId);
        String f = format == null ? (r == null ? null : r.format) : format.trim().toUpperCase(Locale.ROOT);
        if (r == null || !validateExportFormat(f)) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        switch (f) {
            case "CSV":
                out.append("key,value\n");
                for (KeyValuePair<String, String> kv : r.data) {
                    out.append(csv(kv.getKey())).append(',').append(csv(kv.getValue())).append('\n');
                }
                return out.toString();
            case "JSON":
                // Gson's own JSON object keeps insertion order and a repeated key keeps its first position,
                // so the output is the same as the earlier LinkedHashMap version.
                com.google.gson.JsonObject json = new com.google.gson.JsonObject();
                for (KeyValuePair<String, String> kv : r.data) {
                    json.addProperty(kv.getKey(), kv.getValue());
                }
                return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json);
            default:                                          // TEXT
                out.append("EVENT REPORT ").append(r.reportId).append('\n');
                for (KeyValuePair<String, String> kv : r.data) {
                    out.append(kv.getKey()).append(": ").append(kv.getValue()).append('\n');
                }
                return out.toString();
        }
    }

    /** Deletes a saved report. False if it does not exist. */
    public Boolean deleteReport(String reportId) {
        ReportRecord r = find(reportId);
        requirePermission(VIEW_EVENT_REPORTS, r == null ? null : r.eventId);
        if (r == null) {
            return false;
        }
        try {
            generatedReports.delete(r.reportId);
            return true;
        } catch (MongoException e) {
            System.err.println("Could not delete report " + reportId + ": " + e.getMessage());
            return false;
        }
    }

    // ===================== Sections =====================

    /**
     * Tickets sold (in CONFIRMED bookings), tickets still available,
     * sell-through (sold / ticket capacity) and revenue (CONFIRMED booking
     * totals). UNKNOWN while Andro's side is not connected.
     */
    public ArrayList<KeyValuePair<String, String>> calculateTicketSales(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        return ticketSalesData(eventId);
    }

    private ArrayList<KeyValuePair<String, String>> ticketSalesData(String eventId) {
        ArrayList<KeyValuePair<String, String>> s = new ArrayList<>();
        Event event = eventManager.getEventDetails(eventId);
        if (event == null) return s;
        s.add(new KeyValuePair<>("capacity", String.valueOf(event.getCapacity())));
        BookingManager bookings = bookingManager;
        TicketInventoryManager inventory = ticketInventoryManager;
        if (bookings != null && inventory != null) {
            int ticketCapacity = 0;
            int available = 0;
            for (TicketType t : inventory.getTicketTypes(event.getEventId())) {
                ticketCapacity += t.getCapacity();
                available += inventory.getAvailableQuantity(t.getTicketTypeId());
            }
            int sold = 0;
            double revenue = 0;
            for (Booking b : bookings.getEventBookings(event.getEventId())) {
                if ("CONFIRMED".equals(b.getStatus())) {
                    for (BookingItem item : b.getItems()) sold += item.getQuantity();
                    revenue += b.getTotalAmount();
                }
            }
            s.add(new KeyValuePair<>("ticketTypes", String.valueOf(inventory.getTicketTypes(event.getEventId()).size())));
            s.add(new KeyValuePair<>("ticketCapacity", String.valueOf(ticketCapacity)));
            s.add(new KeyValuePair<>("ticketsSold", String.valueOf(sold)));
            s.add(new KeyValuePair<>("ticketsAvailable", String.valueOf(available)));
            s.add(new KeyValuePair<>("sellThroughRate", ticketCapacity == 0 ? "0.0"
                    : String.format(Locale.ROOT, "%.1f", 100.0 * sold / ticketCapacity)));
            s.add(new KeyValuePair<>("bookingTotals", String.format(Locale.ROOT, "%.2f", revenue)));
            PaymentProcessor payments = paymentProcessor;
            PaymentRecordsRepository records = paymentRecords;
            if (payments == null || records == null) {
                s.add(new KeyValuePair<>("revenue", String.format(Locale.ROOT, "%.2f", revenue)));
                s.add(new KeyValuePair<>(DATA_STATUS, "BOOKING TOTALS (payment records not connected)"));
                return s;
            }
            addPaymentFigures(s, bookings.getEventBookings(event.getEventId()), payments, records);
            s.add(new KeyValuePair<>(DATA_STATUS, "PAYMENT RECORDS"));
            return s;
        }
        s.add(new KeyValuePair<>("ticketsSold", UNKNOWN));
        s.add(new KeyValuePair<>("ticketsAvailable", UNKNOWN));
        s.add(new KeyValuePair<>("sellThroughRate", UNKNOWN));
        s.add(new KeyValuePair<>("revenue", UNKNOWN));
        s.add(new KeyValuePair<>(DATA_STATUS, "BOOKING SIDE NOT CONNECTED"));
        return s;
    }

    /**
     * Real money of the event's bookings: SUCCESSFUL payments, COMPLETED refunds,
     * net revenue (= successful - completed refunds), pending and failed attempts.
     */
    private static void addPaymentFigures(ArrayList<KeyValuePair<String, String>> s, List<Booking> eventBookings,
                                          PaymentProcessor payments, PaymentRecordsRepository records) {
        double successful = 0;
        double refunded = 0;
        int pending = 0;
        int failed = 0;
        int successfulCount = 0;
        for (Booking b : eventBookings) {
            for (Payment p : payments.getBookingPayments(b.getBookingId())) {
                if (Payment.SUCCESSFUL.equals(p.getPaymentStatus())) {
                    successful += p.getAmount();
                    successfulCount++;
                    for (Refund r : records.findRefunds(p.getPaymentId())) {
                        if (Refund.COMPLETED.equals(r.getRefundStatus())) {
                            refunded += r.getAmount();
                        }
                    }
                } else if (Payment.PENDING.equals(p.getPaymentStatus())) {
                    pending++;
                } else if (Payment.FAILED.equals(p.getPaymentStatus())) {
                    failed++;
                }
            }
        }
        s.add(new KeyValuePair<>("successfulPayments", String.format(Locale.ROOT, "%.2f", successful)));
        s.add(new KeyValuePair<>("successfulPaymentCount", String.valueOf(successfulCount)));
        s.add(new KeyValuePair<>("completedRefunds", String.format(Locale.ROOT, "%.2f", refunded)));
        s.add(new KeyValuePair<>("netRevenue", String.format(Locale.ROOT, "%.2f", successful - refunded)));
        s.add(new KeyValuePair<>("revenue", String.format(Locale.ROOT, "%.2f", successful - refunded)));
        s.add(new KeyValuePair<>("pendingPayments", String.valueOf(pending)));
        s.add(new KeyValuePair<>("failedPayments", String.valueOf(failed)));
    }

    /** Bookings by status, group bookings and people waiting. UNKNOWN if not connected. */
    public ArrayList<KeyValuePair<String, String>> calculateBookingStatistics(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        return bookingStatisticsData(eventId);
    }

    private ArrayList<KeyValuePair<String, String>> bookingStatisticsData(String eventId) {
        ArrayList<KeyValuePair<String, String>> s = new ArrayList<>();
        Event event = eventManager.getEventDetails(eventId);
        if (event == null) return s;
        BookingManager bookings = bookingManager;
        if (bookings != null) {
            int total = 0, confirmed = 0, pending = 0, cancelled = 0, failed = 0, group = 0;
            for (Booking b : bookings.getEventBookings(event.getEventId())) {
                total++;
                switch (String.valueOf(b.getStatus())) {
                    case "CONFIRMED": confirmed++; break;
                    case "PENDING":   pending++;   break;
                    case "CANCELLED": cancelled++; break;
                    case "FAILED":    failed++;    break;
                    default: break;
                }
                if ("GROUP".equals(b.getBookingType())) group++;
            }
            s.add(new KeyValuePair<>("totalBookings", String.valueOf(total)));
            s.add(new KeyValuePair<>("confirmedBookings", String.valueOf(confirmed)));
            s.add(new KeyValuePair<>("pendingBookings", String.valueOf(pending)));
            s.add(new KeyValuePair<>("cancelledBookings", String.valueOf(cancelled)));
            s.add(new KeyValuePair<>("failedBookings", String.valueOf(failed)));
            s.add(new KeyValuePair<>("groupBookings", String.valueOf(group)));
            s.add(new KeyValuePair<>("cancellationRate", total == 0 ? "0.0"
                    : String.format(Locale.ROOT, "%.1f", 100.0 * cancelled / total)));
            s.add(new KeyValuePair<>("waitingList", waitingCount(event.getEventId())));
            s.add(new KeyValuePair<>(DATA_STATUS, "AVAILABLE"));
            return s;
        }
        s.add(new KeyValuePair<>("totalBookings", UNKNOWN));
        s.add(new KeyValuePair<>("confirmedBookings", UNKNOWN));
        s.add(new KeyValuePair<>("cancelledBookings", UNKNOWN));
        s.add(new KeyValuePair<>("waitingList", UNKNOWN));
        s.add(new KeyValuePair<>(DATA_STATUS, "BOOKING SIDE NOT CONNECTED"));
        return s;
    }

    /** From the attendance dashboard (fresh, not the cached snapshot). */
    public ArrayList<KeyValuePair<String, String>> calculateAttendanceStatistics(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        return attendanceStatisticsData(eventId);
    }

    private ArrayList<KeyValuePair<String, String>> attendanceStatisticsData(String eventId) {
        ArrayList<KeyValuePair<String, String>> s = new ArrayList<>();
        ArrayList<KeyValuePair<String, String>> d = attendanceDashboardService.getAttendanceStatistics(eventId);
        if (d.isEmpty()) return s;
        for (String key : new String[]{
                AttendanceDashboardService.KEY_CAPACITY, AttendanceDashboardService.KEY_CHECKED_IN,
                AttendanceDashboardService.KEY_REMAINING, AttendanceDashboardService.KEY_RATE,
                AttendanceDashboardService.KEY_ACTIVE_GATES, AttendanceDashboardService.KEY_BUSIEST_GATE,
                AttendanceDashboardService.KEY_PHASE}) {
            s.add(new KeyValuePair<>(key, EventObserver.valueOf(d, key)));
        }
        String data = EventObserver.valueOf(d, AttendanceDashboardService.KEY_CHECKIN_DATA);
        s.add(new KeyValuePair<>(DATA_STATUS, "WAITING".equals(data) ? "CHECK-IN DATA NOT CONNECTED" : "AVAILABLE"));
        return s;
    }

    /** Staff shifts, gates, venue and equipment of the event (works now). */
    public ArrayList<KeyValuePair<String, String>> calculateOperationsSummary(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        return operationsSummaryData(eventId);
    }

    private ArrayList<KeyValuePair<String, String>> operationsSummaryData(String eventId) {
        ArrayList<KeyValuePair<String, String>> s = new ArrayList<>();
        if (eventManager.getEventDetails(eventId) == null) return s;
        List<StaffShift> shifts = staffShiftScheduler.getEventStaffAssignments(eventId);
        int accepted = 0;
        double hours = 0;
        Set<String> staff = new HashSet<>();
        Set<String> gates = new HashSet<>();
        for (StaffShift sh : shifts) {
            staff.add(sh.getStaffId());
            hours += sh.getDurationHours();
            if (sh.isAccepted()) {
                accepted++;
                if (sh.getGateId() != null) gates.add(sh.getGateId());
            }
        }
        String venue = resourceAllocator.getEventVenue(eventId);
        s.add(new KeyValuePair<>("shiftsTotal", String.valueOf(shifts.size())));
        s.add(new KeyValuePair<>("shiftsAccepted", String.valueOf(accepted)));
        s.add(new KeyValuePair<>("shiftsPending", String.valueOf(shifts.size() - accepted)));
        s.add(new KeyValuePair<>("staffOnShifts", String.valueOf(staff.size())));
        s.add(new KeyValuePair<>("staffHours", String.format(Locale.ROOT, "%.1f", hours)));
        s.add(new KeyValuePair<>("gatesCovered", String.valueOf(gates.size())));
        s.add(new KeyValuePair<>("shiftCoverageComplete", String.valueOf(staffShiftScheduler.validateShiftCoverage(eventId))));
        s.add(new KeyValuePair<>("venue", venue == null ? "-" : venue));
        s.add(new KeyValuePair<>("equipmentCount", String.valueOf(resourceAllocator.getEventEquipment(eventId).size())));
        s.add(new KeyValuePair<>("resourcesValid", String.valueOf(resourceAllocator.validateResourceAllocation(eventId))));
        return s;
    }

    /** The short overview: event facts + the main number of each part. */
    public ArrayList<KeyValuePair<String, String>> getEventPerformanceSummary(String eventId) {
        requirePermission(VIEW_EVENT_REPORTS, eventId);
        return performanceSummaryData(eventId);
    }

    private ArrayList<KeyValuePair<String, String>> performanceSummaryData(String eventId) {
        ArrayList<KeyValuePair<String, String>> s = new ArrayList<>();
        Event event = eventManager.getEventDetails(eventId);
        if (event == null) return s;
        ArrayList<KeyValuePair<String, String>> att = attendanceStatisticsData(eventId);
        ArrayList<KeyValuePair<String, String>> ops = operationsSummaryData(eventId);
        ArrayList<KeyValuePair<String, String>> sales = ticketSalesData(eventId);
        s.add(new KeyValuePair<>("eventName", event.getEventName()));
        s.add(new KeyValuePair<>("status", event.getStatus()));
        s.add(new KeyValuePair<>("category", event.getCategory()));
        s.add(new KeyValuePair<>("durationMinutes", String.valueOf(event.getDuration() / 60000)));   // ms -> minutes
        s.add(new KeyValuePair<>("capacity", String.valueOf(event.getCapacity())));
        s.add(new KeyValuePair<>("eventPhase", EventObserver.valueOf(att, AttendanceDashboardService.KEY_PHASE)));
        s.add(new KeyValuePair<>("attendanceRate", EventObserver.valueOf(att, AttendanceDashboardService.KEY_RATE)));
        s.add(new KeyValuePair<>("ticketsSold", EventObserver.valueOf(sales, "ticketsSold")));
        s.add(new KeyValuePair<>("revenue", EventObserver.valueOf(sales, "revenue")));
        s.add(new KeyValuePair<>("operationsReady", String.valueOf(
                "true".equals(EventObserver.valueOf(ops, "shiftCoverageComplete"))
                && "true".equals(EventObserver.valueOf(ops, "resourcesValid")))));
        return s;
    }

    // ===================== Checks / filters =====================

    /** True if the event exists and its data can be reported (dates, capacity). */
    public Boolean validateReportData(String eventId) {
        Event event = eventManager.getEventDetails(eventId);
        if (event == null || event.getCapacity() <= 0) {
            return false;
        }
        try {
            return event.getStartDateTime().isBefore(event.getEndDateTime());
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Sets the filters for the next report. null / empty = defaults (all
     * sections, TEXT). Wrong key, section or format -> IllegalArgumentException
     * and the old filters stay.
     */
    public void applyFilters(ArrayList<KeyValuePair<String, String>> filters) {
        ArrayList<KeyValuePair<String, String>> clean = new ArrayList<>();
        String format = "TEXT";
        if (filters != null) {
            for (KeyValuePair<String, String> kv : filters) {
                String key = kv.getKey();
                String value = kv.getValue() == null ? "" : kv.getValue().trim().toUpperCase(Locale.ROOT);
                if (FILTER_SECTIONS.equals(key)) {
                    if (value.isEmpty()) throw new IllegalArgumentException("No sections chosen.");
                    for (String sec : value.split(",")) {
                        if (!reportTemplates.contains(sec.trim())) {
                            throw new IllegalArgumentException("Unknown section: " + sec);
                        }
                    }
                } else if (FILTER_FORMAT.equals(key)) {
                    if (!validateExportFormat(value)) throw new IllegalArgumentException("Unknown format: " + value);
                    format = value;
                } else {
                    throw new IllegalArgumentException("Unknown filter: " + key);
                }
                clean.add(new KeyValuePair<>(key, value));
            }
        }
        reportFilters = clean;
        reportExportFormat = format;
    }

    /** True for TEXT, CSV or JSON (any upper/lower case). */
    public Boolean validateExportFormat(String format) {
        return format != null && supportedFormats.contains(format.trim().toUpperCase(Locale.ROOT));
    }

    // ===================== Getters (extra) =====================

    public List<String> getReportTemplates() { return new ArrayList<>(reportTemplates); }
    public List<String> getSupportedFormats() { return new ArrayList<>(supportedFormats); }
    public String getReportExportFormat() { return reportExportFormat; }
    public ArrayList<KeyValuePair<String, String>> getReportFilters() { return copy(reportFilters); }

    // ===================== Private helpers =====================

    /** Sections from the filter, in the templates' order, no repeats. */
    private List<String> chosenSections() {
        String chosen = EventObserver.valueOf(reportFilters, FILTER_SECTIONS);
        if (chosen == null) {
            return new ArrayList<>(reportTemplates);
        }
        List<String> wanted = new ArrayList<>();
        for (String sec : chosen.split(",")) wanted.add(sec.trim());
        List<String> result = new ArrayList<>();
        for (String t : reportTemplates) {
            if (wanted.contains(t)) result.add(t);
        }
        return result;
    }

    private ArrayList<KeyValuePair<String, String>> sectionData(String section, String eventId) {
        switch (section) {
            case TICKET_SALES: return ticketSalesData(eventId);
            case BOOKINGS:     return bookingStatisticsData(eventId);
            case ATTENDANCE:   return attendanceStatisticsData(eventId);
            case OPERATIONS:   return operationsSummaryData(eventId);
            default:           return performanceSummaryData(eventId);
        }
    }

    /** People on the waiting lists of the event's ticket types, or UNKNOWN. */
    private String waitingCount(String eventId) {
        WaitingListManager waiting = waitingListManager;
        TicketInventoryManager inventory = ticketInventoryManager;
        if (waiting == null || inventory == null) {
            return UNKNOWN;
        }
        int count = 0;
        for (TicketType t : inventory.getTicketTypes(eventId)) {
            count += waiting.getQueue(t.getTicketTypeId()).size();
        }
        return String.valueOf(count);
    }

    private ReportRecord find(String reportId) {
        return reportId == null || reportId.isBlank() ? null : generatedReports.findById(reportId.trim());
    }

    /** CSV value: quoted if it has a comma, quote or new line. */
    private static String csv(String value) {
        String v = value == null ? "" : value;
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    private static ArrayList<KeyValuePair<String, String>> copy(List<KeyValuePair<String, String>> list) {
        ArrayList<KeyValuePair<String, String>> out = new ArrayList<>();
        if (list != null) {
            for (KeyValuePair<String, String> kv : list) out.add(new KeyValuePair<>(kv.getKey(), kv.getValue()));
        }
        return out;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of(eventManager.getDefaultTimezone()));
    }

    // ===================== Security (Nany's AuthorizationService) =====================

    /** Nany's AuthorizationService. null = not connected (stand-alone tests): no checks. */
    private AuthorizationService authorizationService;
    /** Gives the signed-in session ID (null = nobody signed in). */
    private Supplier<String> currentSession = () -> null;

    /** Connects Nany's AuthorizationService and the signed-in session (done once by the app). */
    public void connectSecurity(AuthorizationService authorizationService, Supplier<String> currentSession) {
        this.authorizationService = authorizationService;
        this.currentSession = currentSession == null ? () -> null : currentSession;
    }

    /** The signed-in user's ID, or null. */
    private String signedInUser() {
        return authorizationService == null ? null
                : authorizationService.getSessionUser(currentSession.get());
    }

    /**
     * Stops the operation (SecurityException) unless the signed-in user has
     * the permission - and, when eventId is given, may work on that event
     * (Nany's authorizeEventAccess: its organizer or a SUPER_ADMIN).
     * Does nothing while security is not connected.
     */
    private void requirePermission(String permission, String eventId) {
        if (authorizationService == null) {
            return;
        }
        String userId = signedInUser();
        if (userId == null) {
            throw new SecurityException("Please sign in first.");
        }
        boolean forEvent = eventId != null && !eventId.isBlank();
        boolean allowed = forEvent
                ? authorizationService.authorizeEventAccess(userId, eventId.trim(), permission)
                : authorizationService.authorize(userId, permission);
        if (!allowed) {
            throw new SecurityException("Permission denied: this needs " + permission
                    + (forEvent ? " for event " + eventId.trim() + " (only its organizer or a super admin)" : "")
                    + ".");
        }
    }
}
