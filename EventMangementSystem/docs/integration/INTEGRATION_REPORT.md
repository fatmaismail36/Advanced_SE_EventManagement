# Event Management System: integration repair report

Date: 2026-12-12 · Java 24.0.2 · NetBeans Ant project · MongoDB driver 5.15.0
Scope: the "Complete, Repair, Integrate and Verify" prompt (§1–34) plus the
mandatory Map → `ArrayList<KeyValuePair>` correction (`MAP_REPLACEMENT_REPORT.md`).

Nothing was committed or pushed. Git history was not rewritten. No production
(Atlas) data was read, changed or deleted: every test ran against the local
`EventManagementDB_Test` database (`db.test.properties`). The contents of
`db.properties` were never opened or printed.

Companion documents in this folder:

| File | Deliverable |
|---|---|
| `INTEGRATION_REPORT.md` (this file) | 3 issue report, 4 architecture, 5 GUI inventory, 6 pattern verification, 8 database, 11 run instructions |
| `TEST_EVIDENCE.md` | 7 test evidence (real output of the final run) |
| `UML_CHANGE_LOG.md` | 9 UML changes |
| `METRICS.md` | 10 CK / JDepend / MOOD metrics |
| `modified-files.zip` | 2 every new or changed file (no credentials, no build output) |
| `../../MAP_REPLACEMENT_REPORT.md` | Map → KeyValuePair before/after report |

---

## 1. Result in one paragraph

Pressing **F6** now opens one window (`MainFrame`). Nany's two-panel login
signs in over RMI to one server (`EventManagementServer` → `ApplicationServices`,
the single composition root). After sign-in, every team member's screens open
inside that window and call the server with the signed-in session: Rawan's
event operations (9 screens), Andro's booking app (GUI21–25), Fatma's EVENTIFY
payments/refunds/promotions, Zeinab's entrance staff pages (GUI11–15) and Nany's
administration pages. The client has no database connection. The server checks
the session and the permission for every remote call and takes the user's
identity from the session, never from a typed ID. The three core workflows
(organizer → attendee booking with real checkout and payment → staff QR
check-in feeding Nany's Chain of Responsibility, stored in MongoDB and shown in
her audit screen) pass end to end over real RMI.

## 2. Execution instructions (deliverable 11)

1. Start MongoDB locally (tests) or have `db.properties` for the team database (real use).
   Copy `db.properties.example` to `db.properties` and fill it in. Never commit it.
2. Set two secrets as environment variables **for the server process** (any long random values; the server refuses to start without them):
   - `QR_SIGNING_KEY`: signs and verifies ticket QR codes (Andro ↔ Zeinab)
   - `EMS_GATEWAY_SECRET`: the simulated payment gateway's callback secret (Fatma)
3. Start the server (run file `rmi/EventManagementServer.java`, Shift+F6), optional args `[port] [config]`, default `1099 db.properties`.
   It prints the 8 registered services. RMI listens on localhost only.
4. Start the client: **F6** (main class `eventmangementsystem.EventMangementSystem`). To reach another port: `-Deventsys.rmi.port=...`.
5. Tests: `java -cp <lib jars>;<classes>;<test classes> <TestName> db.test.properties` (GUI tests also `-Dgui.silent=true` and a display). Tests refuse any database that is not a local `*_Test` database.

## 3. Issue report (deliverable 3): what was wrong and what was done

Priority as in the prompt: P0 = broken or unsafe, P1 = integration, P2 = quality.

| # | P | Problem found | Fix | Verified by |
|---|---|---|---|---|
| I01 | P0 | F6 opened an old launcher; ~14 classes had their own `main()` with their own database connection. | `EventMangementSystem.main` → `MainFrame.main`; every other `main()` forwards there. | MainFrameIntegrationTest |
| I02 | P0 | Each GUI built its own managers ("many servers in the client"); state was not shared and permissions were bypassable. | `rmi.ApplicationServices`: one instance of every manager, wired once on the server; `EventManagementServer` uses it. | EventManagementServerTest, CoreWorkflowRmiTest |
| I03 | P0 | Only 2 RMI services were registered; Payment was never bound; Rawan/Andro/Fatma services had no remote interface. | 8 services bound; generated remote interfaces, endpoints (Remote Facade) and client proxies with the managers' own method names, so the screens' code did not change. Model classes made `Serializable`. | EventManagementServerTest (8 services), MainFrameIntegrationTest |
| I04 | P0 | Identity came from text boxes (`txtAttendeeId`, organizer ID). Anyone could act as anyone. | `RemoteRequestGate`: validates the session, derives the user from it, checks permission and ownership per method (policy table in the generator). Screens show the signed-in ID read-only. | SecurityIntegrationTest, CoreWorkflowRmiTest ("cannot book in someone else's name", "cannot get this ticket's QR", "cannot scan", …) |
| I05 | P0 | Payment action name and permission did not match (`PAYMENT_SUBMIT` vs `MAKE_PAYMENT`), so real checkout was always refused. | `CheckoutService.ACTION_PAYMENT_SUBMIT = "MAKE_PAYMENT"`; `PaymentRemoteAdapter` maps submit/retry → `MAKE_PAYMENT`, view → `VIEW_OWN_BOOKINGS`. | TicketBookingPanelTest, CoreWorkflowRmiTest |
| I06 | P0 | "Test payment" buttons confirmed bookings without paying (TicketBookingPanel, WaitingListPanel, BookingGUI); waiting-list offers never reached FULFILLED. | All three use `BookingPayment` → real checkout + PaymentService; `confirmBooking`, `confirmOfferPurchase`, `notifyWaitingListOffer`, `sendPasswordResetLink` are server-only; checkout step `OFFER_FULFILLED`. | WaitingInventoryPanelTest ("Pay → FULFILLED"), BookingGuiTest |
| I07 | P0 | Checkout failed for real bookings: `START_CHECKOUT` not supported, `SUCCESSFUL` vs `SUCCESS`, seat step ran for seat-less bookings. | `BookingManager.updateBookingStatus` START/CANCEL_CHECKOUT; `confirmBooking` accepts both spellings; seat step only with chosen seats. | TicketBookingPanelTest 27/0 |
| I08 | P0 | Clients wrote to the shared database directly; failed writes were queued silently. | `DatabaseManager.enableAuthoritativeMode()` on the server: shared database only; a failed save throws a clear message ("The change could not be saved…"). | BookingPersistenceRestartTest |
| I09 | P0 | Offline sync copied every collection (users, payments, audit) to staff laptops. | `SyncService.OFFLINE_ALLOWLIST` (7 reference collections). | OfflineSyncRegressionTest |
| I10 | P0 | `db.properties` (team database credentials) is tracked by Git. | Removed from the index only (`git rm --cached`, staged, file kept on disk); `.gitignore` already covers it; redacted `db.properties.example`. **Rotate the database password**: it is still in the Git history (not rewritten, as you asked). | `git status` shows `D db.properties`, `git check-ignore` matches |
| I11 | P0 | Tests used production `db.properties`. | All tests default to `db.test.properties` (first argument overrides); helper refuses non-local / non-`_Test` databases. | all runs |
| **I12** | **P0** | **Found by the new end-to-end test:** Andro's `TicketIssuer` signs QR codes with URL-safe Base64 (`-`, `_`) but Zeinab's `TicketValidator` decoded with standard Base64, so ~3 of 4 real tickets were refused as `INVALID_QR_STRUCTURE`. | `TicketValidator.decodeSignature`: URL-safe first, standard still accepted. Authenticity is still checked against the issued payload. | QrContractTest: old validator 115/500, fixed 500/500 |
| I13 | P1 | Organizer/attendee dashboards were "not connected yet" placeholders. | `TeamScreenPage` + `ScreenHost`: the teammates' own forms run inside MainFrame; sidebar buttons by permission; sign-out removes them. | MainFrameIntegrationTest 19/0 |
| I14 | P1 | Observer only worked inside one JVM. | Remote Observer bridge: `EventChangeFeed` (server observer) + `EventChangePoller` (client, 2 s Swing timer and immediate delivery after the client's own change). | RawanGuiTest (PUBLISHED/UPDATED/CANCELLED announcements) |
| I15 | P1 | Cancelling a paid booking only set "PENDING_REFUND"; no money moved. | `CancellationManager.connectPaymentProcessor`; refunds the remaining refundable amount of the successful payment once; `retryRefund`; statuses shown in My Bookings. | CoreWorkflowRmiTest ("REFUND_COMPLETED") |
| I16 | P1 | Attendance dashboard and reports used placeholder values. | `AttendanceDashboardService.connectCheckInManager` (real check-ins); `EventReportGenerator.connectPaymentServices` (revenue from payment records, label "PAYMENT RECORDS"). | ReportIntegrationTest, RawanGuiTest, CoreWorkflowRmiTest |
| I17 | P1 | Waiting-list offers only expired when a screen was open. | Server maintenance timer: `expireDueOffers()` every 30 s. | WaitingListManagerTest |
| I18 | P1 | Fatma's screens connected to MongoDB from the client. | `RemoteEventifyBackend` over `CommerceService` + `PaymentService`; finance views need `MANAGE_ROLES`, promotions `MANAGE_PROMOTIONS` + event access. | MainFrameIntegrationTest, CoreWorkflowRmiTest |
| I19 | P1 | Attendees could see other people's IDs in the waiting queue. | `WaitingListManager.getQueueSize` (count only) for attendees; full queue stays organizer-only. | WaitingInventoryPanelTest |
| I20 | P1 | A friend who received a group ticket could not open that booking. | Booking view allowed for the owner, a ticket holder or an invitee (by e-mail), else organizer/report permission. | MyTicketsPanelTest, BookingHistoryPanelTest |
| I21 | P1 | A test was inside `src` (`model/BookingItemTest`). | Moved to `test/eventmangementsystem/model/`. | runs in suite |
| I22 | P2 | Committed `HEAD` does not compile on Java 24 (102 errors: GUI files at the `src` root, `booking/NewClass.java` declaring a public `CheckInRecord`, missing `gui.booking` package). The working tree already had these moves (staged renames); they are kept. | — | clean build: 193 sources, 83 tests, 0 errors |

Nothing above changed a teammate's responsibilities or patterns; where their
classes were touched it was to connect them (wiring, permissions, serialization)
or to fix a bug proven by a test.

## 4. Architecture (deliverable 4)

```
 Client JVM (F6)                                   Server JVM (EventManagementServer)
 ───────────────                                   ──────────────────────────────────
 MainFrame (Nany)                                  ApplicationServices  (composition root)
  ├ AuthenticationPanel ── RMI ──────────────────►  AuthenticationService ─┐
  ├ Admin pages (Nany) ─── RMI ──────────────────►  AdministrationService   │  RemoteRequestGate
  ├ Staff pages (Zeinab) ─ RMI ──────────────────►  CheckInService (facade) │  (session → user,
  ├ TeamScreenPage: Rawan menu + 9 screens ┐        EventOperationsService  │   permission,
  ├ TeamScreenPage: Andro BookingApp       ├ RMI ►  BookingService          │   ownership)
  └ TeamScreenPage: Fatma EVENTIFY ────────┘        CommerceService, PaymentService
       EventOperationsContext (client façade)       HealthService           ┘
       *Client proxies, EventChangePoller ◄─ poll ─ EventChangeFeed (Observer)
       RemoteEventifyBackend                        managers ─► MongoDB (authoritative)
```

- **One composition root** (`ApplicationServices`): Nany's audit/accounts/roles/AuthorizationService
  (with an event-access checker: organizer of the event or SUPER_ADMIN), Rawan's EventManager +
  catalog + notifications + staff/zones/attendance/reports, Andro's booking managers, Fatma's
  promotions/payment processor/checkout/records, Zeinab's CheckInManager + facade, the health and
  suspicious-activity services. Every manager gets `connectSecurity(authz, RequestSession.SUPPLIER)`,
  so the manager's own permission checks see the caller of the current remote request.
- **Remote calls** carry the session ID as the first argument; the endpoint runs the manager call
  inside `RequestSession.runAs(sessionId, …)`. Exceptions are reduced to safe messages.
- **Test mode** (`EventOperationsContext.init("db.test.properties")`) builds the same
  ApplicationServices in the test JVM and calls the same endpoint objects without RMI
  (`InProcessEndpoints`), so tests check the same rules.

## 5. GUI inventory (deliverable 5)

Every screen is reachable from the one window after sign-in. Visibility follows
permissions; the server enforces them again.

| Owner | Screen | Where in MainFrame | Who sees it |
|---|---|---|---|
| Nany | AuthenticationPanel (two-panel login), RegistrationDialog, PasswordResetDialog | start page | everyone |
| Nany | AdminDashboardPanel, UserManagementPanel (+CreateStaffAccountDialog), AuditInvestigationPanel, SystemHealthPanel | sidebar Dashboard / Users / Audit / Health | admins by permission |
| Zeinab | EntranceStaffDashboardPanel, OnlineCheckInPanel, ValidationResultsPanel, OfflineCheckInPanel, OfflineSynchronizationPanel (GUI11–15) | staff sidebar | `SCAN_TICKETS` |
| Rawan | EventOperationsMenu → EventManagementGUI, EventCatalogGUI, NotificationGUI, EntranceStaffGUI, StaffShiftGUI, ResourceAllocationGUI, ZoneAccessGUI, AttendanceDashboardGUI, EventReportGUI (GUI1–9) | organizer home / "Event Operations"; menu buttons and Back stay inside the page | `MANAGE_EVENTS` or `VIEW_EVENT_REPORTS`; buttons by permission |
| Andro | BookingApp: AttendeeDashboardPanel (GUI21), TicketBookingPanel (22), BookingHistoryPanel (23), MyTicketsPanel (24), WaitingListPanel (25), TicketInventoryPanel (organizer) | attendee home / "Bookings & Tickets" | `BROWSE_EVENTS` (inventory: `MANAGE_EVENTS`) |
| Fatma | MainDashboard (EVENTIFY): DashboardPanel, PaymentsPanel, RefundsPanel, PromotionsPanel, CheckoutPanel | "Payments & Promotions" | `MANAGE_PROMOTIONS` or `MANAGE_ROLES` |
| Andro | BookingGUI (developer console) | not in the menu (its `main` opens MainFrame); kept for the GUI test | — |

Inside MainFrame the standalone Exit/Close/Logout buttons of the embedded screens are hidden
(sign-out is MainFrame's). Their `.form` files are unchanged except the button text
"Pay" (TicketBookingPanel, WaitingListPanel, BookingGUI) and one tooltip (BookingApp), edited
in both `.java` and `.form` so the NetBeans designer stays in step.

Colours: MainFrame and Nany's/Zeinab's pages use the agreed palette (`UITheme`:
sidebar #9CB5CD, title #214CA1, background #F0F0F0, surfaces #FFFFFF, primary #3498DB,
purple #A23DB5, success #4CAF50, warning #F0A12B, navigation #607D8B, destructive #DC2626).
Rawan's, Andro's and Fatma's screens keep their own form colours. Recolouring them means
editing each `.form`; this was left as cosmetic (you asked for function first).

## 6. Design pattern verification (deliverable 6)

| Pattern | Owner | Where | Evidence it still works after integration |
|---|---|---|---|
| Chain of Responsibility | Nany | `SuspiciousActivityDetector` → `RejectedScanHandler` → `DuplicateScanHandler` → `HighFrequencyScanHandler` (`SuspiciousScanHandler` base) | Real check-in over RMI → `TicketCheckInProcess.evaluateSuspiciousActivity` runs the full chain → findings `DUPLICATE_SCAN`, `REPEATED_REJECTION` stored in MongoDB `audit_logs` (8 documents for the ticket) → read by admin over RMI and shown in AuditInvestigationPanel (CoreWorkflowRmiTest). Unit tests: RejectedScanHandlerTest, DuplicateScanHandlerTest, HighFrequencyScanHandlerTest, SuspiciousScanHandlerTest, SuspiciousActivityDetectorTest, CheckInDetectionIntegrationTest, SuspiciousActivityMongoTest (two-JVM). HIGH_FREQUENCY did not trigger in the workflow test because 4 scans of one ticket stay below its threshold; its own test covers it. |
| Observer | Rawan | `EventManager` (Subject) → `EventCatalog`, `NotificationService`, `EventChangeFeed`; client observers via `EventChangePoller` | RawanGuiTest: screen receives PUBLISHED, UPDATED (new location) and CANCELLED with the reason; EventObserverTest, EventSubjectTest |
| Template Method | Zeinab | `TicketCheckInProcess` → `OnlineCheckInProcess`, `OfflineCheckInProcess`, `OfflineReconciliationProcess` | CoreWorkflowRmiTest (online), OfflineSynchronizationTest, ReconciliationOutcomeTest |
| Strategy | Fatma | `DiscountStrategy` → EarlyBird, Group, Voucher; `PromotionManager` | PromotionManager wired in ApplicationServices with the 3 strategies; EVENTIFY screens reach it through CommerceService |
| State | Andro | `OfferState` (5 states) in `WaitingListOffer` | WaitingListOfferTest; WaitingInventoryPanelTest: offer → AWAITING_PAYMENT → real payment → FULFILLED; server timer for EXPIRED |
| Remote Facade + DTO | Zeinab | `CheckInRemoteFacade`, `ScanRequestDTO`/`ScanResultDTO` | CheckInRmiTransportTest, CheckInDTOTest, CoreWorkflowRmiTest |
| Remote Adapter | Fatma | `PaymentRemoteAdapter` | RMITestServer/Client (two JVMs), checkout through it in the workflow test |

## 7. Database report (deliverable 8)

- **Authoritative server**: `EventManagementServer` calls `DatabaseManager.enableAuthoritativeMode()`; `SyncedRepository` then reads and writes the shared database only and throws on failure. The client never opens the shared database.
- **Offline device store** (entrance staff only): `SyncService.OFFLINE_ALLOWLIST` = `events, event_zones, zone_access_grants, venues, equipment, event_staff, staff_shifts`. Users, bookings, payments and audit records never leave the server.
- **Persistence across restarts** verified on the test database: BookingPersistenceRestartTest (37/0) and Nany's two-phase tests (write in JVM 1, verify in a new JVM 2): MongoPersistenceTest, AdminProvisioningTest, RolePermissionPersistenceTest, SuspiciousActivityMongoTest, SystemHealthMongoTest, all passed.
- **Data structures**: no `Map`/`HashMap` in the code; `ArrayList<KeyValuePair>` everywhere, MongoDB document shapes unchanged (see MAP_REPLACEMENT_REPORT.md).
- **Collections touched by the workflow** (test DB): `events`, `ticket_types`, `bookings`, `inventory_holds`, `checkout_sessions`/finalisation records, payment records, `cancellations`, `staff_shifts`, `event_staff`, check-in records, `audit_logs`.

## 8. Security notes

- RMI registry and objects listen on localhost only (`LOCAL_SOCKET_FACTORY`).
- Password recovery stays **unavailable**: the server's reset delivery returns false (no e-mail service exists), so no token is created or shown. The reset button in NotificationGUI is disabled (server-only).
- The payment gateway is **simulated** and labelled as such in the payment messages and EVENTIFY (`isGatewaySimulated()`).
- `QR_SIGNING_KEY` and `EMS_GATEWAY_SECRET` come from environment variables, never from files. Tests generate random values per run.
- **Action for the team**: rotate the MongoDB Atlas password. `db.properties` stays in older commits (history not rewritten, as you instructed), then commit the staged removal.

## 9. Remaining limitations (honest list)

1. **Two manual tests**: `EventManagementClientTest` asks for an administrator e-mail and password in a console (run it by hand against a running server); `RMITestServer` + `RMITestClient` need two JVMs. Run together, they passed.
2. **Nany's restart tests are two-phase by design** (`VERIFY_ONLY` flag): run once with `false` (write), then with `true` in a new JVM. They are not part of the one-shot suite; both phases passed on the test database. Running the verify phase twice in a row fails the revocation check, because the first verify run restores the permission (her test's design).
3. **Observer over RMI is polling** (2 s, plus immediate delivery after the client's own change), not a server push (RMI callbacks to clients behind firewalls were avoided).
4. **Embedded screens are hosted, not rebuilt**: Rawan's/Andro's/Fatma's JFrames have their content moved into MainFrame. Dialogs from those screens centre on the screen rather than on MainFrame, and they keep their own colours.
5. **The payment gateway is simulated** (Fatma's SimulatedGateway); there is no real money provider.
6. **Metrics** were computed by our own script from the bytecode (CKJM/JDepend not installed; downloading them needs your approval). No "before" metrics: the committed HEAD does not compile (I22).
7. **No commit was made.** All changes are in the working tree; `db.properties` removal is staged only.
8. Line endings: new files are LF, most teammates' files are CRLF. Git handles both; NetBeans shows no difference.
