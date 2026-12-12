# UML change log: integration repair (2026-12-12)

Each entry says which diagram to update, what changes and why. "Unchanged"
means the team's existing diagram still matches the code. Attribute and
operation names are exact (copy them into the class diagram as written).

## 1. Deployment / component diagram (new structure)

| Element | Change | Reason |
|---|---|---|
| Client node | One executable entry point: `EventMangementSystem.main` → `gui.MainFrame` (F6). Every old `main()` (BookingApp, BookingGUI, EventOperationsMenu, the 9 Rawan screens, StartWindow) now forwards to it. | One authenticated window (prompt §1). |
| Server node | `rmi.EventManagementServer` → `rmi.ApplicationServices` (composition root, one instance of every manager). | One shared state and one authorization path (§2). |
| RMI registry (localhost) | 8 bound services: `AuthenticationService`, `HealthService`, `AdministrationService`, `CheckInService`, `PaymentService`, `EventOperationsService`, `BookingService`, `CommerceService`. | Complete registration (§3). |
| Database | The server is the only writer of the shared MongoDB (`DatabaseManager.enableAuthoritativeMode()`). The client has no database connection, except the entrance-staff offline device store. | Authoritative persistence (§8). |

## 2. Class diagram: new classes

| Package | Class | Stereotype / role | Key members |
|---|---|---|---|
| rmi | `ApplicationServices` | composition root | constructor `(DatabaseManager, PasswordResetDelivery)`; getters for every service; `shutdown()` |
| rmi | `RequestSession` | utility (ThreadLocal) | `+SUPPLIER: Supplier<String>`, `+current(): String`, `+runAs(sessionId, Supplier<T>): T` |
| rmi | `RemoteRequestGate` | security gate | `call(sessionId, op, Function<String,T>)`, `requirePermission`, `requireEvent`, `requireSelf`, `requireBookingOwner`, `requireBookingViewer`, `requireTicketOwner`, … |
| rmi | `EventOperationsRemoteEndpoint`, `BookingRemoteEndpoint`, `CommerceRemoteEndpoint` | «Remote Facade» | implement the new remote interfaces; every method = gate + manager call |
| rmi | `EventChangeFeed` | «Observer» (ConcreteObserver on the server) | `update(change)`, `changesAfter(userId, afterSeq)` (bounded 500) |
| rmi | `InProcessEndpoints` | test support | the same endpoints without RMI |
| rmi.interfaces | `RemoteEventOperationsService`, `RemoteBookingService`, `RemoteCommerceService` | «interface» Remote | same operation names as the managers, first parameter `sessionId` |
| rmi.client | 16 `*Client` classes + `EventChangePoller`, `RemoteFailure` | «Proxy» | same public operations as the manager they stand for |
| gui | `RemoteEventifyBackend` | «Adapter» (EventifyBackend over RMI) | implements `EventifyBackend` |
| gui | `BookingPayment` | helper | `pay(bookingId)`, `payInBackground(...)`, `describe(status)` |
| gui | `ScreenHost` | helper | `install(Consumer<JFrame>)`, `uninstall()`, `isEmbedded()`, `open(next, current)` |
| gui | `TeamScreenPage` | MainFrame page | `showScreen(JFrame)`, `restart()`, implements `NavigationManager.Page` |

## 3. Class diagram: changed classes (new or changed members)

| Class | Member | Change |
|---|---|---|
| `db.DatabaseManager` | `-authoritativeMode: boolean`, `+enableAuthoritativeMode()`, `+isAuthoritativeMode()`, `+isInitialized()`, `+shutdown()` | added |
| `db.SyncedRepository` | save/delete/find | in authoritative mode: shared database only, a failure throws (no silent local queue) |
| `db.SyncService` | `+OFFLINE_ALLOWLIST: List<String>` | replaces the deny-list; only 7 reference collections may be cached offline |
| `booking.BookingManager` | `+getWaitingListOfferId(bookingId)`, `+hasSeatSelection(bookingId)`; `updateBookingStatus` accepts `START_CHECKOUT`, `CANCEL_CHECKOUT`; `confirmBooking` accepts `SUCCESS`/`SUCCESSFUL` | added / changed |
| `booking.CancellationManager` | `+connectPaymentProcessor(PaymentProcessor)`, `+retryRefund(bookingId)`, `+getRefundId(bookingId)`, `-requestRefundFromPaymentProcessor(...)` | real refunds (§15) |
| `booking.WaitingListManager` | `+expireDueOffers()`, `+getQueueSize(ticketTypeId)` | server timer; attendees see the queue length without other people's IDs |
| `payment.CheckoutService` | `ACTION_PAYMENT_SUBMIT = "MAKE_PAYMENT"`; step `OFFER_FULFILLED` | permission mismatch fixed; offer State moves to FULFILLED |
| `rmi.PaymentRemoteAdapter` | action→permission mapping | `PAYMENT_SUBMIT/RETRY → MAKE_PAYMENT`, `PAYMENT_VIEW/REFUND_VIEW → VIEW_OWN_BOOKINGS` |
| `analytics.AttendanceDashboardService` | `+connectCheckInManager(...)`, `+getRecentCheckIns(eventId)` | real check-in data |
| `analytics.EventReportGenerator` | `+connectPaymentServices(...)` | revenue from payment records |
| `checkin.TicketValidator` | `-decodeSignature(String): byte[]` | accepts the issuer's URL-safe Base64 (bug fix, see report §4) |
| `rmi.EventManagementServer` | uses `ApplicationServices`; `+getApplicationServices()` | one composition root |
| `rmi.RemoteServiceLocator` | `EVENT_OPERATIONS_SERVICE`, `BOOKING_SERVICE`, `COMMERCE_SERVICE` + getters | added |
| `gui.EventOperationsContext` | `+connectRemote(Supplier<String>)`, `+disconnect()`, `+isConnected()`; `init(config)` = test mode only | client façade, no client database |
| `gui.SessionContext` | `eventOperations()`, `booking()`, `commerce()`, `payment()` | lookups |
| `gui.NavigationManager` | `+COMMERCE` | Fatma's page |
| `gui.MainFrame` | `organizerPage`, `attendeePage`, `commercePage`, `btnEventOperations`, `btnBookings`, `btnCommerce`, `addTeamButtons()`, `openTeamPage()`, `embedScreen()` | teammates' screens inside the window; placeholder pages removed |
| model classes, `WaitingListOffer`, `OfferState`, `EventifyViews` records | `implements Serializable` | sent over RMI |
| Map → ArrayList<KeyValuePair> | see `MAP_REPLACEMENT_REPORT.md` | mandatory correction |

## 4. Sequence diagrams to update

1. **Login** – `AuthenticationPanel → RemoteAuthenticationService.login → SessionContext.start → MainFrame.onAuthenticated → EventOperationsContext.connectRemote → ScreenHost.install`.
2. **Book and pay** – `TicketBookingPanel → BookingManagerClient.createPendingBooking → [RMI] BookingRemoteEndpoint → RemoteRequestGate.requireSelf → BookingManager`; then `BookingPayment.pay → RemoteEventifyBackend → [RMI] CommerceRemoteEndpoint.startCheckout / PaymentRemoteAdapter.submitPayment → CheckoutService (idempotent finalisation steps: BOOKING_CONFIRMED → INVENTORY_CONFIRMED → SEATS_CONFIRMED (only with chosen seats) → TICKETS_ISSUED → OFFER_FULFILLED (only waiting-list bookings) → PROMOTION_REDEEMED → NOTIFIED)`.
3. **Check-in** – `OnlineCheckInPanel → [RMI] CheckInRemoteFacade.processCheckIn → OnlineCheckInProcess (Template Method) → TicketValidator.extractTicketId → IssuedTicketDirectory → … → evaluateSuspiciousActivity → SuspiciousActivityDetector → RejectedScanHandler → DuplicateScanHandler → HighFrequencyScanHandler → AuditLogService (MongoDB audit_logs)`.
4. **Observer over RMI** – `EventManager.notifyObservers → EventChangeFeed.update`; client `EventChangePoller` (Swing timer + `pollNow()` after the client's own change) `→ RemoteEventOperationsService.pollEventChanges → EventObserver.update` on the screen.
5. **Cancellation and refund** – `CancellationManager.cancelBooking → requestRefundFromPaymentProcessor → PaymentProcessor.refund`.

## 5. State diagram

`WaitingListOffer` (Andro, State pattern): unchanged states; two new triggers:
`expireDueOffers()` (server timer, every 30 s) for OFFERED/AWAITING_PAYMENT → EXPIRED, and
the checkout step `OFFER_FULFILLED` for AWAITING_PAYMENT → FULFILLED after a verified payment.

## 6. Use-case diagram

Unchanged actors. "Pay for booking" now includes "Checkout" (Fatma) for every
attendee path (no direct "test payment" use case any more). "Send waiting-list
offer" and "Send password reset link" are system (server) use cases, not
organizer GUI actions.
