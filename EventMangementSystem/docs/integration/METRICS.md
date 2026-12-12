# Software metrics (computed from the compiled classes)

Computed by `metrics.py` from `javap -p -v` output of the Java 24 build. CKJM and JDepend are not installed on this computer and were not downloaded; the formulas below are the standard CK, Martin (JDepend) and MOOD definitions applied to the bytecode. Inner and anonymous classes (Swing listeners) are counted with their outer class. Values are for comparison between versions of this project, not against other tools' exact numbers.

Top-level types measured: **193**

## Project averages (CK)

- **WMC**: mean 19.58, max 160 (rmi.EventOperationsRemoteEndpoint)
- **DIT**: mean 0.52, max 2 (StartWindow)
- **NOC**: mean 0.08, max 5 (booking.OfferState)
- **CBO**: mean 5.08, max 43 (rmi.ApplicationServices)
- **RFC**: mean 67.77, max 265 (rmi.EventOperationsRemoteEndpoint)

## MOOD

| Metric | Value | Meaning |
|---|---|---|
| MHF | 0.452 | share of methods that are private |
| AHF | 0.882 | share of attributes that are private |
| MIF | 0.585 | inherited share of methods in project subclasses |
| PF  | 0.224 | overrides / possible overrides (project hierarchies) |
| CF  | 0.026 | actual / possible class-to-class couplings |

## Packages (JDepend style)

| package | classes | Ca | Ce | I | A | D |
|---|---|---|---|---|---|---|
| (root) | 2 | 12 | 3 | 0.20 | 0.00 | 0.80 |
| analytics | 4 | 15 | 23 | 0.61 | 0.00 | 0.39 |
| auth | 3 | 18 | 9 | 0.33 | 0.00 | 0.67 |
| booking | 14 | 14 | 13 | 0.48 | 0.07 | 0.45 |
| checkin | 15 | 7 | 21 | 0.75 | 0.13 | 0.12 |
| db | 8 | 29 | 10 | 0.26 | 0.00 | 0.74 |
| event | 5 | 19 | 9 | 0.32 | 0.40 | 0.28 |
| gui | 61 | 4 | 63 | 0.94 | 0.05 | 0.01 |
| model | 16 | 47 | 1 | 0.02 | 0.00 | 0.98 |
| payment | 12 | 8 | 13 | 0.62 | 0.17 | 0.21 |
| rmi | 14 | 3 | 76 | 0.96 | 0.00 | 0.04 |
| rmi.client | 18 | 20 | 3 | 0.13 | 0.00 | 0.87 |
| rmi.dto | 8 | 6 | 0 | 0.00 | 0.00 | 1.00 |
| rmi.interfaces | 8 | 44 | 1 | 0.02 | 1.00 | 0.02 |
| staff | 4 | 7 | 15 | 0.68 | 0.00 | 0.32 |
| util | 1 | 70 | 0 | 0.00 | 0.00 | 1.00 |

Ca = classes outside the package that use it, Ce = outside classes it uses, I = Ce/(Ca+Ce), A = abstract share, D = |A+I-1| (distance from the main sequence).

## Classes (CK)

| class | kind | wmc | dit | noc | cbo | rfc | fields |
|---|---|---|---|---|---|---|---|
| EventMangementSystem | class | 2 | 0 | 0 | 1 | 4 | 0 |
| StartWindow | class | 7 | 2 | 0 | 3 | 49 | 10 |
| analytics.AttendanceDashboardService | class | 34 | 0 | 0 | 7 | 104 | 24 |
| analytics.AuditLogService | class | 30 | 0 | 0 | 2 | 79 | 5 |
| analytics.EventReportGenerator | class | 40 | 0 | 0 | 20 | 150 | 26 |
| analytics.SystemHealthMonitor | class | 28 | 0 | 0 | 3 | 84 | 9 |
| auth.AuthorizationService | class | 25 | 0 | 0 | 5 | 76 | 15 |
| auth.RolePermissionManager | class | 17 | 0 | 0 | 6 | 51 | 5 |
| auth.UserAccountManager | class | 41 | 0 | 0 | 8 | 123 | 13 |
| booking.AwaitingPaymentState | class | 5 | 1 | 0 | 5 | 12 | 0 |
| booking.BookingHistoryService | class | 9 | 0 | 0 | 5 | 41 | 2 |
| booking.BookingManager | class | 37 | 0 | 0 | 13 | 131 | 13 |
| booking.CancellationManager | class | 23 | 0 | 0 | 13 | 77 | 12 |
| booking.DeclinedState | class | 2 | 1 | 0 | 1 | 3 | 0 |
| booking.ExpiredState | class | 2 | 1 | 0 | 1 | 3 | 0 |
| booking.FulfilledState | class | 2 | 1 | 0 | 1 | 3 | 0 |
| booking.OfferState | class | 6 | 0 | 5 | 0 | 7 | 1 |
| booking.OfferedState | class | 5 | 1 | 0 | 5 | 11 | 0 |
| booking.SeatReservationManager | class | 20 | 0 | 0 | 2 | 58 | 6 |
| booking.TicketInventoryManager | class | 25 | 0 | 0 | 3 | 76 | 7 |
| booking.TicketIssuer | class | 9 | 0 | 0 | 5 | 55 | 4 |
| booking.WaitingListManager | class | 34 | 0 | 0 | 8 | 102 | 11 |
| booking.WaitingListOffer | class | 16 | 0 | 0 | 7 | 39 | 7 |
| checkin.CheckInManager | class | 46 | 0 | 0 | 3 | 136 | 5 |
| checkin.DuplicateScanHandler | class | 4 | 1 | 0 | 2 | 20 | 1 |
| checkin.HighFrequencyScanHandler | class | 4 | 1 | 0 | 3 | 23 | 2 |
| checkin.IssuedCacheRegistry | class | 5 | 0 | 0 | 1 | 16 | 1 |
| checkin.IssuedTicketDirectory | class | 5 | 0 | 0 | 4 | 30 | 1 |
| checkin.OfflineCheckInProcess | class | 9 | 1 | 0 | 9 | 75 | 1 |
| checkin.OfflineReconciliationProcess | class | 10 | 1 | 0 | 11 | 52 | 6 |
| checkin.OfflineSyncManager | class | 74 | 0 | 0 | 10 | 241 | 23 |
| checkin.OnlineCheckInProcess | class | 6 | 1 | 0 | 11 | 42 | 7 |
| checkin.RejectedScanHandler | class | 4 | 1 | 0 | 2 | 18 | 1 |
| checkin.SuspiciousActivityDetector | class | 10 | 0 | 0 | 6 | 45 | 3 |
| checkin.SuspiciousScanHandler | class | 8 | 0 | 3 | 2 | 23 | 3 |
| checkin.TicketCheckInProcess | class | 21 | 0 | 3 | 5 | 48 | 4 |
| checkin.TicketValidator | class | 11 | 0 | 0 | 0 | 33 | 2 |
| checkin.ZonePermissionValidator | class | 4 | 0 | 0 | 1 | 15 | 0 |
| db.AuditLogRepository | class | 5 | 0 | 0 | 2 | 37 | 1 |
| db.DatabaseConfig | class | 4 | 0 | 0 | 0 | 14 | 3 |
| db.DatabaseInitializer | class | 10 | 0 | 0 | 11 | 56 | 1 |
| db.DatabaseManager | class | 15 | 0 | 0 | 1 | 35 | 6 |
| db.RolePermissionRepository | class | 10 | 0 | 0 | 1 | 35 | 2 |
| db.SyncService | class | 12 | 0 | 0 | 2 | 64 | 7 |
| db.SyncedRepository | class | 11 | 0 | 0 | 1 | 56 | 7 |
| db.UserRepository | class | 17 | 0 | 0 | 6 | 80 | 2 |
| event.EventCatalog | class | 19 | 0 | 0 | 7 | 74 | 5 |
| event.EventManager | class | 42 | 0 | 0 | 9 | 125 | 11 |
| event.EventObserver | interface | 2 | 0 | 0 | 1 | 8 | 0 |
| event.EventSubject | interface | 3 | 0 | 0 | 0 | 3 | 11 |
| event.NotificationService | class | 42 | 0 | 0 | 5 | 93 | 16 |
| gui.AdminDashboardPanel | class | 17 | 2 | 0 | 8 | 120 | 38 |
| gui.AttendanceDashboardGUI | class | 21 | 2 | 0 | 8 | 122 | 43 |
| gui.AttendeeDashboardPanel | class | 16 | 2 | 0 | 8 | 133 | 13 |
| gui.AuditInvestigationPanel | class | 53 | 2 | 0 | 8 | 232 | 81 |
| gui.AuthenticationPanel | class | 17 | 2 | 0 | 6 | 119 | 34 |
| gui.BookingApp | class | 20 | 2 | 0 | 12 | 118 | 30 |
| gui.BookingGUI | class | 48 | 2 | 0 | 14 | 197 | 52 |
| gui.BookingHistoryPanel | class | 30 | 2 | 0 | 14 | 176 | 25 |
| gui.BookingPayment | class | 6 | 0 | 0 | 5 | 29 | 0 |
| gui.BookingUi | class | 13 | 0 | 0 | 1 | 66 | 4 |
| gui.CheckInContext | class | 30 | 0 | 0 | 9 | 98 | 13 |
| gui.CheckoutPanel | class | 53 | 2 | 0 | 9 | 205 | 60 |
| gui.CreateStaffAccountDialog | class | 21 | 2 | 0 | 5 | 104 | 28 |
| gui.DashboardPanel | class | 16 | 2 | 0 | 8 | 133 | 51 |
| gui.DatabaseEventifyBackend | class | 36 | 0 | 1 | 10 | 114 | 3 |
| gui.EntranceStaffDashboardPanel | class | 19 | 2 | 0 | 7 | 113 | 41 |
| gui.EntranceStaffGUI | class | 26 | 2 | 0 | 5 | 123 | 30 |
| gui.EventCatalogGUI | class | 29 | 2 | 0 | 6 | 131 | 35 |
| gui.EventManagementGUI | class | 34 | 2 | 0 | 7 | 153 | 45 |
| gui.EventOperationsContext | class | 47 | 0 | 0 | 31 | 111 | 24 |
| gui.EventOperationsMenu | class | 17 | 2 | 0 | 12 | 82 | 23 |
| gui.EventReportGUI | class | 29 | 2 | 0 | 7 | 141 | 37 |
| gui.EventifyBackend | interface | 26 | 0 | 0 | 1 | 30 | 0 |
| gui.EventifyBackends | class | 7 | 0 | 0 | 5 | 18 | 1 |
| gui.EventifyNavigator | interface | 6 | 0 | 0 | 0 | 6 | 9 |
| gui.EventifyScreen | interface | 3 | 0 | 0 | 0 | 3 | 0 |
| gui.EventifyTheme | class | 13 | 0 | 0 | 0 | 141 | 19 |
| gui.EventifyViews | class | 1 | 0 | 0 | 0 | 4 | 0 |
| gui.EventifyWindow | class | 10 | 2 | 0 | 5 | 47 | 2 |
| gui.EventifyWorker | class | 6 | 0 | 0 | 0 | 29 | 0 |
| gui.IntegrationPendingPanel | class | 4 | 2 | 0 | 1 | 43 | 10 |
| gui.IntegrationStatus | class | 4 | 0 | 0 | 1 | 22 | 8 |
| gui.LiveEventifyBackend | class | 19 | 1 | 0 | 7 | 56 | 6 |
| gui.MainDashboard | class | 29 | 2 | 0 | 14 | 167 | 44 |
| gui.MainFrame | class | 49 | 2 | 0 | 22 | 178 | 34 |
| gui.MyTicketsPanel | class | 15 | 2 | 0 | 12 | 135 | 17 |
| gui.NavigationManager | class | 9 | 0 | 0 | 1 | 30 | 19 |
| gui.NotificationGUI | class | 29 | 2 | 0 | 6 | 133 | 40 |
| gui.OfflineCheckInPanel | class | 25 | 2 | 0 | 11 | 167 | 48 |
| gui.OfflineSynchronizationPanel | class | 28 | 2 | 0 | 12 | 152 | 34 |
| gui.OnlineCheckInPanel | class | 20 | 2 | 0 | 9 | 157 | 45 |
| gui.PasswordResetDialog | class | 20 | 2 | 0 | 4 | 98 | 21 |
| gui.PaymentFlow | class | 5 | 0 | 0 | 1 | 15 | 15 |
| gui.PaymentsPanel | class | 34 | 2 | 0 | 8 | 189 | 57 |
| gui.PromotionsPanel | class | 43 | 2 | 0 | 9 | 224 | 66 |
| gui.RefundsPanel | class | 35 | 2 | 0 | 8 | 187 | 51 |
| gui.RegistrationDialog | class | 19 | 2 | 0 | 5 | 102 | 27 |
| gui.RemoteEventifyBackend | class | 45 | 0 | 0 | 6 | 79 | 3 |
| gui.ResourceAllocationGUI | class | 40 | 2 | 0 | 7 | 150 | 51 |
| gui.ScreenHost | class | 5 | 0 | 0 | 0 | 9 | 1 |
| gui.SessionContext | class | 26 | 0 | 0 | 2 | 71 | 9 |
| gui.StaffShiftGUI | class | 36 | 2 | 0 | 6 | 146 | 41 |
| gui.SystemHealthPanel | class | 42 | 2 | 0 | 8 | 195 | 73 |
| gui.TeamScreenPage | class | 6 | 2 | 0 | 2 | 13 | 2 |
| gui.TicketBookingPanel | class | 37 | 2 | 0 | 17 | 207 | 39 |
| gui.TicketInventoryPanel | class | 27 | 2 | 0 | 11 | 150 | 35 |
| gui.UITheme | class | 9 | 0 | 0 | 0 | 67 | 22 |
| gui.UserManagementPanel | class | 71 | 2 | 0 | 8 | 243 | 67 |
| gui.ValidationResultsPanel | class | 19 | 2 | 0 | 8 | 145 | 36 |
| gui.WaitingListPanel | class | 30 | 2 | 0 | 13 | 142 | 22 |
| gui.ZoneAccessGUI | class | 31 | 2 | 0 | 7 | 140 | 34 |
| model.Admin | class | 3 | 1 | 0 | 1 | 8 | 1 |
| model.Attendee | class | 8 | 1 | 0 | 1 | 13 | 2 |
| model.Booking | class | 22 | 0 | 0 | 3 | 45 | 12 |
| model.BookingItem | class | 7 | 0 | 0 | 0 | 10 | 5 |
| model.CheckInRecord | class | 15 | 0 | 0 | 0 | 20 | 10 |
| model.EntranceStaff | class | 7 | 1 | 0 | 1 | 12 | 1 |
| model.Equipment | class | 6 | 0 | 0 | 0 | 13 | 3 |
| model.Event | class | 26 | 0 | 0 | 1 | 50 | 18 |
| model.EventOrganizer | class | 8 | 1 | 0 | 1 | 22 | 2 |
| model.EventZone | class | 10 | 0 | 0 | 1 | 26 | 5 |
| model.GroupInvitation | class | 13 | 0 | 0 | 0 | 20 | 9 |
| model.StaffShift | class | 21 | 0 | 0 | 0 | 35 | 10 |
| model.Ticket | class | 12 | 0 | 0 | 0 | 16 | 8 |
| model.TicketType | class | 13 | 0 | 0 | 0 | 16 | 7 |
| model.User | class | 13 | 0 | 4 | 1 | 28 | 6 |
| model.Venue | class | 7 | 0 | 0 | 0 | 12 | 4 |
| payment.CheckoutPaymentHandler | interface | 2 | 0 | 0 | 0 | 2 | 0 |
| payment.CheckoutService | class | 39 | 0 | 0 | 16 | 148 | 35 |
| payment.DiscountStrategy | interface | 2 | 0 | 0 | 0 | 2 | 0 |
| payment.EarlyBirdDiscountStrategy | class | 3 | 0 | 0 | 3 | 15 | 0 |
| payment.GroupDiscountStrategy | class | 4 | 0 | 0 | 4 | 19 | 0 |
| payment.Payment | class | 17 | 0 | 0 | 0 | 28 | 11 |
| payment.PaymentProcessor | class | 52 | 0 | 0 | 6 | 161 | 32 |
| payment.PaymentRecordsRepository | class | 16 | 0 | 0 | 5 | 53 | 1 |
| payment.PromotionManager | class | 30 | 0 | 0 | 6 | 118 | 9 |
| payment.PromotionRule | class | 26 | 0 | 0 | 1 | 57 | 17 |
| payment.Refund | class | 12 | 0 | 0 | 1 | 22 | 10 |
| payment.VoucherDiscountStrategy | class | 3 | 0 | 0 | 3 | 11 | 0 |
| rmi.AdministrationRemoteEndpoint | class | 36 | 0 | 0 | 7 | 107 | 8 |
| rmi.ApplicationServices | class | 35 | 0 | 0 | 43 | 119 | 33 |
| rmi.BookingRemoteEndpoint | class | 79 | 0 | 0 | 12 | 141 | 2 |
| rmi.CheckInRemoteFacade | class | 33 | 0 | 0 | 30 | 222 | 16 |
| rmi.CheckInRuntime | class | 3 | 0 | 0 | 8 | 41 | 0 |
| rmi.CommerceRemoteEndpoint | class | 52 | 0 | 0 | 17 | 134 | 4 |
| rmi.EventChangeFeed | class | 3 | 0 | 0 | 3 | 19 | 4 |
| rmi.EventManagementServer | class | 22 | 0 | 0 | 17 | 103 | 18 |
| rmi.EventOperationsRemoteEndpoint | class | 160 | 0 | 0 | 14 | 265 | 2 |
| rmi.InProcessEndpoints | class | 6 | 0 | 0 | 5 | 12 | 4 |
| rmi.PaymentRemoteAdapter | class | 9 | 0 | 0 | 5 | 34 | 21 |
| rmi.RemoteRequestGate | class | 18 | 0 | 0 | 14 | 71 | 1 |
| rmi.RemoteServiceLocator | class | 17 | 0 | 0 | 8 | 35 | 10 |
| rmi.RequestSession | class | 3 | 0 | 0 | 0 | 11 | 3 |
| rmi.client.AttendanceDashboardServiceClient | class | 6 | 0 | 0 | 2 | 14 | 2 |
| rmi.client.BookingHistoryServiceClient | class | 3 | 0 | 0 | 2 | 8 | 2 |
| rmi.client.BookingManagerClient | class | 12 | 0 | 0 | 2 | 26 | 2 |
| rmi.client.CancellationManagerClient | class | 6 | 0 | 0 | 2 | 14 | 2 |
| rmi.client.EntranceStaffManagerClient | class | 9 | 0 | 0 | 2 | 20 | 2 |
| rmi.client.EventCatalogClient | class | 8 | 0 | 0 | 2 | 18 | 2 |
| rmi.client.EventChangePoller | class | 7 | 0 | 0 | 1 | 28 | 7 |
| rmi.client.EventManagerClient | class | 13 | 0 | 0 | 3 | 31 | 3 |
| rmi.client.EventReportGeneratorClient | class | 10 | 0 | 0 | 2 | 22 | 2 |
| rmi.client.NotificationServiceClient | class | 11 | 0 | 0 | 2 | 23 | 2 |
| rmi.client.RemoteFailure | class | 2 | 0 | 0 | 0 | 8 | 0 |
| rmi.client.ResourceAllocatorClient | class | 14 | 0 | 0 | 2 | 30 | 2 |
| rmi.client.SeatReservationManagerClient | class | 3 | 0 | 0 | 2 | 8 | 2 |
| rmi.client.StaffShiftSchedulerClient | class | 12 | 0 | 0 | 2 | 26 | 2 |
| rmi.client.TicketInventoryManagerClient | class | 7 | 0 | 0 | 2 | 16 | 2 |
| rmi.client.TicketIssuerClient | class | 4 | 0 | 0 | 2 | 10 | 2 |
| rmi.client.WaitingListManagerClient | class | 13 | 0 | 0 | 2 | 28 | 2 |
| rmi.client.ZoneAccessManagerClient | class | 10 | 0 | 0 | 2 | 22 | 2 |
| rmi.dto.CachedStaffAssignmentDTO | class | 9 | 0 | 0 | 0 | 10 | 5 |
| rmi.dto.CachedTicketDTO | class | 17 | 0 | 0 | 0 | 18 | 9 |
| rmi.dto.OfflineCheckInBatchDTO | class | 17 | 0 | 0 | 0 | 19 | 9 |
| rmi.dto.OfflineCheckInRecordDTO | class | 21 | 0 | 0 | 0 | 22 | 11 |
| rmi.dto.ScanRequestDTO | class | 17 | 0 | 0 | 0 | 18 | 9 |
| rmi.dto.ScanResultDTO | class | 17 | 0 | 0 | 0 | 18 | 9 |
| rmi.dto.SynchronizationResultDTO | class | 15 | 0 | 0 | 0 | 17 | 8 |
| rmi.dto.ValidationCacheDTO | class | 17 | 0 | 0 | 0 | 19 | 9 |
| rmi.interfaces.RemoteAdministrationService | interface | 22 | 0 | 0 | 0 | 22 | 0 |
| rmi.interfaces.RemoteAuthenticationService | interface | 9 | 0 | 0 | 0 | 9 | 0 |
| rmi.interfaces.RemoteBookingService | interface | 39 | 0 | 0 | 0 | 39 | 0 |
| rmi.interfaces.RemoteCheckInService | interface | 6 | 0 | 0 | 0 | 7 | 0 |
| rmi.interfaces.RemoteCommerceService | interface | 22 | 0 | 0 | 1 | 22 | 0 |
| rmi.interfaces.RemoteEventOperationsService | interface | 79 | 0 | 0 | 0 | 79 | 0 |
| rmi.interfaces.RemoteHealthService | interface | 6 | 0 | 0 | 0 | 6 | 0 |
| rmi.interfaces.RemotePaymentService | interface | 4 | 0 | 0 | 0 | 4 | 0 |
| staff.EntranceStaffManager | class | 21 | 0 | 0 | 7 | 59 | 14 |
| staff.ResourceAllocator | class | 34 | 0 | 0 | 6 | 90 | 8 |
| staff.StaffShiftScheduler | class | 35 | 0 | 0 | 7 | 107 | 7 |
| staff.ZoneAccessManager | class | 24 | 0 | 0 | 10 | 80 | 6 |
| util.KeyValuePair | class | 11 | 0 | 0 | 0 | 21 | 3 |

WMC = methods declared (weight 1), DIT = depth of inheritance (JDK superclasses count), NOC = direct project subclasses, CBO = other project classes used, RFC = methods + distinct methods called.
