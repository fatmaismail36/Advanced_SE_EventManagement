# Refactoring Report: Event Management System

**Branch:** `refactor/software-quality`, created from `main` @ `ab6f08b`. Nothing is committed, pushed or merged. Rollback: `git checkout main`, or `git stash` on the branch.
**Scope:** the integrated system (all five members' code), the class diagram, and the three metric suites.
**Companion documents:** `REGRESSION_TEST_REPORT.md`, `SoftwareMetrics/METRICS_ANALYSIS.md`, `SoftwareMetrics/MOOD_Validation_Report.md`, `docs/uml/UML_CHANGE_LOG_REFACTORING.md`.

## 1. Headline results

| Goal | Before | After |
|---|---|---|
| Project packages in a dependency cycle (JDepend 2.10) | 13 of 16 | **0 of 17** |
| Strongly connected package components | 1 (13 packages) | **0** |
| Remote contracts depending on GUI classes | yes (`RemoteCommerceService` → `gui.EventifyViews`) | **no** |
| Server code depending on GUI classes | yes (`CommerceRemoteEndpoint` → `gui.LiveEventifyBackend`) | **no** |
| GUI building the server composition root | yes (dead test mode in `EventOperationsContext`) | **no** |
| Full-collection scans for audit look-ups | every look-up | indexed `$elemMatch` query |
| JUnit tests | 27 pass | **51 pass** (27 unchanged + 24 new), also through the NetBeans Ant build |
| Seven design patterns | present | **present and tested** |

## 2. Original problems and root causes

| # | Problem | Evidence | Root cause |
|---|---|---|---|
| P1 | One package-level dependency tangle | JDepend listed 13 cyclic packages; jdeps showed a single strongly connected component | Shared services lived in the wrong package (`AuditLogService` in `analytics`, `DatabaseInitializer` in `db`), and managers referenced each other's **concrete** classes in both directions (event ↔ booking, event ↔ staff, booking ↔ payment). |
| P2 | Remote contracts depended on Swing-package types | `RemoteCommerceService` imported `gui.EventifyViews`; `CommerceRemoteEndpoint` built `gui.LiveEventifyBackend` | Fatma's commerce DTOs and server-side backends had been written inside the GUI package. |
| P3 | The GUI depended on server internals | `EventOperationsContext.init()` built `ApplicationServices` / `InProcessEndpoints`; `SessionContext` used `rmi.RemoteServiceLocator`; `CheckInContext` used `rmi.CheckInRuntime.OfflineDevice` | A left-over in-process test mode (no callers), and client-side classes kept in the server package. |
| P4 | The entry package and GUI depended on each other | 12 screens' `main()` → `EventMangementSystem.main`; `StartWindow` (main package) → GUI screens | Historic launchers. |
| P5 | Low cohesion in large services | `PaymentProcessor` WMC 53 / LCOM 1344; `CheckInManager` WMC 46 / LCOM 747; `EventOperationsContext` LCOM 921 | Gateway simulation, document mapping and dead test-mode code were mixed with the core workflow. |
| P6 | Duplicated key-value look-ups | 7 private copies of the same loop (`EventObserver`, `BookingUi`, `SessionContext`, `PaymentProcessor`, `PromotionManager`, `AdministrationRemoteEndpoint`, `CheckoutPanel`, `AttendanceDashboardGUI`) | Each member wrote a local helper. |
| P7 | Inefficient audit queries | `AuditLogService.entries()` read the entire `audit_logs` collection for every look-up | No filtered repository query. |
| P8 | Over-exposed state | `SuspiciousScanHandler.nextHandler` was protected and mutable; `EventCatalog.FILTER_KEYS` was a public list that could be modified | Defaults never tightened. |
| P9 | Misleading metrics | MetricsTree MHF = AHF = 0 %, PF = 123 %; CKJM jar unusable on Java 24 | Tool defects and incompatible populations (see `SoftwareMetrics/MOOD_Validation_Report.md`). |

## 3. Changes implemented

### 3.1 Package cycles removed (P1)

| Change | Classes | SOLID principle |
|---|---|---|
| New package **`audit`**: `AuditLogService` moved from `analytics` | `audit.AuditLogService` (+ imports in auth, checkin, payment, analytics, rmi, tests) | SRP at package level: auditing is a cross-cutting service used by every subsystem, not a report. |
| `DatabaseInitializer` moved from `db` to `auth` | `auth.DatabaseInitializer` | It seeds the administrator and roles, i.e. authentication data, so persistence no longer depends on security. |
| Event-owned interfaces | `event.EventTicketInventory` (implemented by `TicketInventoryManager`), `event.EventBookingCanceller` (`CancellationManager`), `event.EventResourceReleaser` (`ResourceAllocator`), `event.EventAttendeeDirectory` (`BookingHistoryService`) | **DIP:** `EventManager`, `EventCatalog` and `NotificationService` depend on abstractions owned by their own package. **ISP:** each interface contains only the 1–4 operations the event side calls. |
| Booking-owned interface | `booking.RefundGateway` (implemented by `PaymentProcessor`, which gained `findSuccessfulPaymentId`) | **DIP:** cancellation asks for refunds without knowing `PaymentProcessor`, `Payment` or `Refund`. Refund-once and atomic ledger rules are unchanged. |

The `connect…` setter-injection methods keep their names (`connectBookingServices`, `connectTicketInventory`, `connectBookingHistory`, `connectPaymentProcessor`), so `ApplicationServices` wires exactly the same instances. No duplicate service instances were created.

### 3.2 GUI / RMI architecture corrected (P2, P3, P4)

Enforced direction: **GUI → client services (`rmi.client`) → remote interfaces → shared DTOs (`rmi.dto`)**. The server (`rmi`) depends on contracts and business services only.

| Change | Detail |
|---|---|
| `gui.EventifyViews` → **`rmi.dto.EventifyViews`** | The seven serializable records (`DashboardStats`, `PromotionView`, `PaymentView`, `RefundView`, `TicketLine`, `BookingPreview`, `RefundableInfo`) are unchanged: same fields, still `Serializable`. Client and server are built from the same project, so both use the new class names. |
| Server-side commerce backends → **`payment`** | `EventifyBackend` (application-service interface), `DatabaseEventifyBackend`, `LiveEventifyBackend`, `IntegrationStatus` (its reflective class names were checked and updated) |
| Client adapter → **`rmi.client.RemoteEventifyBackend`** | Implements `EventifyBackend` over `RemoteCommerceService` / `RemotePaymentService` |
| `util.FriendlyErrors` extracted | The user-message translation used by non-GUI classes. `EventifyWorker.friendly` delegates to it, so the wording is identical. |
| `RemoteServiceLocator` → **`rmi.client`**; names → **`rmi.interfaces.RemoteServiceNames`** | The server no longer reads registry names from client code. The locator's public constants keep their values (tested). |
| `CheckInRuntime.OfflineDevice` → **`checkin.OfflineCheckInDevice`** | Client-side offline store, code unchanged (localhost-only, single endpoint, `_offline_checkin` database) |
| Dead in-process test mode removed | `EventOperationsContext.init/signIn/useSession/signOut(test)/server/endpoints/...` and `rmi.InProcessEndpoints`. A search of all sources, tests, forms and NetBeans configuration found no caller. |
| `StartWindow` (.java + .form) → `gui`; 12 screens' `main()` → `MainFrame.main(args)` | Same behaviour (`EventMangementSystem.main` only forwarded to `MainFrame.main`). The `.form` file was moved with its class; the GUI Builder sections are untouched. |

No new communication mechanism was introduced and RMI was not replaced.

### 3.3 Large classes: responsibilities redistributed (P5)

| Class | Extracted to | Moved responsibility | Effect (CK) |
|---|---|---|---|
| `PaymentProcessor` | `payment.SimulatedPaymentGateway` (package-private) | gateway HMAC key resolution (fail-closed), private charge ledger, charge/query/refund simulation, signed callback, constant-time signature verification | WMC 53 → 48, RFC 173 → 150, LCOM 1344 → 1068 |
| `CheckInManager` | `checkin.CheckInDocumentMapper` (package-private) | MongoDB document format of attendance records and reconciliation decisions | WMC 46 → 41, RFC 136 → 130, LCOM 747 → 532 |
| `AuditLogService` | `audit.AuditLogExporter` (package-private) | JSON/CSV export with spreadsheet-formula protection | RFC 81 → 75, LCOM 423 → 415 |
| `EventOperationsContext` | – (dead code removed) | in-process test mode | WMC 47 → 33, CBO 58 → 50, LCOM 921 → 478 |

`PaymentProcessor` keeps idempotency, payment verification, booking finalisation through `CheckoutPaymentHandler`, refunds and audit. **A booking still cannot be confirmed without a verified successful payment**: `verifyAndRecordGatewayCallback` → `confirmWithCheckout` is unchanged, and only the signature check now lives in the gateway class.

### 3.4 Encapsulation (P8)

* `SuspiciousScanHandler.nextHandler`: protected → **private**. Subclasses never used it, and only `setNext()`, which rejects loops, can link handlers.
* `EventCatalog.FILTER_KEYS`: `Arrays.asList` → **`List.of`** (immutable).
* New collaborators are package-private where only their package uses them (`SimulatedPaymentGateway`, `CheckInDocumentMapper`, `AuditLogExporter`).
* The server-side gateway secret now lives only inside `SimulatedPaymentGateway` (private final, never logged).
* Not changed, on purpose: public operations that appear in the design document's class diagram, even when only one class calls them today. Hiding them would break design/code consistency. Persistence records with package-level fields are private nested classes, so those fields are already confined to their enclosing class.

### 3.5 Shared utility usage (P6)

`KeyValuePair.find/valueOf` now accept any `List`, skip null entries and handle a null list. A new `textOf` returns `""` for display. The eight private copies listed in P6 now delegate to these helpers. The ArrayList + KeyValuePair convention is kept: no `Map`/`HashMap` was introduced into application code. Key uniqueness (`put`), insertion order and serialization (`serialVersionUID`) are unchanged.

### 3.6 Database efficiency (P7)

* `AuditLogRepository.findByField(key, value)`: an `$elemMatch` query on the `fields` array, backed by a new multikey index `{fields.key: 1, fields.value: 1}` created alongside the existing `recordedAt` index.
* `AuditLogService` (persistent mode) uses it for `getAuditEntry`, `filterByUser`, `filterByCategory`, scan look-ups (`getTicketScanHistory`, `getScanResult`, `getLatestScanResult`) and `getSuspiciousTicketAuditHistory`, instead of loading every entry. In-memory mode behaves as before.
* The shared production database was **not** touched during testing. The integration test uses a random, dropped-afterwards collection on the local test database.

### 3.7 Inheritance and polymorphism

* Inheritance was reviewed: `User` subclasses, `SuspiciousScanHandler` handlers, `TicketCheckInProcess` workflows, `OfferState` states and `DiscountStrategy` strategies are all genuine is-a relationships and were kept. No hierarchy was added to raise MIF, AIF or PF.
* Composition was used for every extraction (e.g. `PaymentProcessor` *has a* `SimulatedPaymentGateway`).
* `@Override` was added to all new interface implementations (12 methods).

## 4. Dependencies removed (package level)

`analytics ← auth / checkin / db / payment` (4 edges) · `db → auth` · `event → booking` · `event → staff` · `booking → payment` · `rmi.interfaces → gui` · `rmi → gui` · `gui → rmi` · `gui → main package` · `main package → gui` for `StartWindow` (the entry point still opens `MainFrame`, which is required).

The complete before/after edge lists are in `SoftwareMetrics/data/package_edges_*.txt`. `ArchitectureJUnitTest` enforces the new rules.

## 5. Design patterns preserved

| Pattern (owner) | Classes | Status | Evidence |
|---|---|---|---|
| Chain of Responsibility (Nany) | `SuspiciousScanHandler`, `RejectedScanHandler`, `DuplicateScanHandler`, `HighFrequencyScanHandler`, `SuspiciousActivityDetector` | Unchanged logic, thresholds and audit outcomes. `nextHandler` is now private. Handlers keep WMC 4 / CBO 4–5 / LCOM 0. | `CheckInChainJUnitTest` (6) |
| Observer (Rawan) | `EventSubject`, `EventObserver`, `EventManager`, `EventCatalog`, `NotificationService` | Unchanged. Observers now reach the booking side through interfaces, not concrete classes. | `EventObserverJUnitTest` (3), `RefactoringRegressionJUnitTest` (catalogue with injected inventory) |
| Template Method (Zeinab) | `TicketCheckInProcess`, `OnlineCheckInProcess`, `OfflineCheckInProcess`, `OfflineReconciliationProcess` | Unchanged (import line only) | compile + check-in suites |
| Remote Facade + DTO (Zeinab) | `RemoteCheckInService`, `CheckInRemoteFacade`, check-in DTOs | Unchanged. The offline device moved to `checkin`. | compile, architecture test |
| Strategy (Fatma) | `DiscountStrategy`, `EarlyBird…`, `Group…`, `Voucher…`, `PromotionManager` | Unchanged (shared look-up helper only) | `BookingPromotionJUnitTest` (6) |
| Remote Adapter (Fatma) | `RemotePaymentService`, `PaymentRemoteAdapter`, `PaymentProcessor` | Unchanged contract. `PaymentProcessor` delegates gateway simulation to `SimulatedPaymentGateway`. | `SimulatedPaymentGatewayJUnitTest` (5) |
| State (Andro) | `WaitingListOffer`, `OfferState`, `OfferedState`, `AwaitingPaymentState`, `FulfilledState`, `DeclinedState`, `ExpiredState` | Unchanged | `WaitingListStateJUnitTest` (5) |

## 6. Functionality preserved

No workflow was removed or simplified, and no database-backed operation was replaced with hard-coded data. Behaviour-relevant edits are limited to:
* the refund lookup (same "latest SUCCESSFUL payment" rule, now inside `PaymentProcessor`);
* null-safe key look-ups (previously some call sites would throw on a null list);
* indexed audit queries returning the same entries in the same `recordedAt, _id` order.

Everything else is relocation, delegation or removal of code with no callers.

## 7. NetBeans compatibility

* All `.form` files are unchanged except `StartWindow.form`, which moved with its class (a `.form` file contains no package name).
* No generated `initComponents()` or variables section was edited. The only GUI-class edits are in hand-written code: `main()` bodies, imports, helper methods.
* The NetBeans Ant build (`build.xml` / `nbproject`) compiles the project and runs all 51 tests: `BUILD SUCCESSFUL`.
* Java 24 settings unchanged (`javac.source/target=24`).

## 8. Remaining limitations (honest list)

| Area | Status | Why it was not done now |
|---|---|---|
| Older Swing screens run server calls on the EDT (`EventManagementGUI`, `EventCatalogGUI`, `ZoneAccessGUI`, `StaffShiftGUI`, `ResourceAllocationGUI`, `NotificationGUI`, `EventReportGUI`, `BookingGUI`, `AttendanceDashboardGUI`, `EntranceStaffGUI`) | **Open** | Their `run(Runnable)` helper is synchronous. Wrapping each handler in `EventifyWorker` is mechanical but touches ten teammates' screens and needs manual click-testing in NetBeans, which was not possible here. The newer screens (login, admin, audit, commerce, check-in) already use workers. |
| `MainFrame` (WMC 50, LCOM 1125) | Not split | It is a NetBeans form whose size comes mostly from generated code and navigation handlers. `NavigationManager`/`SessionContext` already hold the navigation and session logic. Further splitting would mean editing generated GUI code. |
| `BookingManager`, `WaitingListManager`, `CheckoutService`, `CheckInRemoteFacade`, `UserAccountManager`, `AuthorizationService`, `SystemHealthMonitor`, `NotificationService`, `EventManager` | Not split | Each is cohesive around one aggregate or one remote contract, and several hold fixed lock orders (CancellationManager → BookingManager, WaitingListManager → BookingManager) and idempotency guarantees. Splitting them without end-to-end tests against a database would risk inventory or payment consistency. |
| CKJM Extended after-run with the original jar | Re-implementation used | Jar not available here. The re-implementation matches the baseline on 4,643 of 4,644 values. |
| MetricsTree after-run | Not run | IntelliJ plugin not available. The independent MOOD calculation is provided. |
| RMI and GUI end-to-end verification | Not run here | See `REGRESSION_TEST_REPORT.md` §5. |

## 9. Modified files summary

Legend: **M** modified, **A** added, **R** moved (renamed path), **D** deleted.

| File | Change | Purpose | Member / subsystem |
|---|---|---|---|
| `audit/AuditLogService.java` | R (from analytics) + M | own package; indexed look-ups; export delegated | Nany: auditing |
| `audit/AuditLogExporter.java` | A | Extract Class: export | Nany |
| `auth/DatabaseInitializer.java` | R (from db) | break db ↔ auth cycle | Nany: security |
| `auth/AuthorizationService.java`, `auth/UserAccountManager.java` | M | import of `audit.AuditLogService` | Nany |
| `db/AuditLogRepository.java` | M | `findByField` + index | Nany / persistence |
| `event/EventTicketInventory.java`, `EventBookingCanceller.java`, `EventResourceReleaser.java`, `EventAttendeeDirectory.java` | A | DIP interfaces | Rawan: events |
| `event/EventManager.java`, `EventCatalog.java`, `NotificationService.java` | M | depend on interfaces; `FILTER_KEYS` immutable | Rawan |
| `event/EventObserver.java` | M | shared look-up helper | Rawan |
| `booking/RefundGateway.java` | A | DIP interface | Andro: booking |
| `booking/CancellationManager.java`, `TicketInventoryManager.java`, `BookingHistoryService.java` | M | implement / use interfaces (`@Override`) | Andro |
| `staff/ResourceAllocator.java` | M | implements `EventResourceReleaser` | Rawan: staff |
| `payment/PaymentProcessor.java` | M | implements `RefundGateway`; delegates to gateway; shared helper | Fatma |
| `payment/SimulatedPaymentGateway.java` | A | Extract Class: gateway | Fatma |
| `payment/EventifyBackend.java`, `DatabaseEventifyBackend.java`, `LiveEventifyBackend.java`, `IntegrationStatus.java` | R (from gui) | server-side commerce out of the GUI | Fatma |
| `payment/PromotionManager.java` | M | shared look-up helper | Fatma |
| `checkin/CheckInManager.java` | M | mapping delegated | Zeinab |
| `checkin/CheckInDocumentMapper.java` | A | Extract Class: document format | Zeinab |
| `checkin/OfflineCheckInDevice.java` | A (extracted from `rmi/CheckInRuntime`) | client-side offline store in the correct package | Zeinab |
| `checkin/SuspiciousScanHandler.java` | M | `nextHandler` private; audit import | Nany: Chain of Responsibility |
| `checkin/RejectedScanHandler.java`, `DuplicateScanHandler.java`, `HighFrequencyScanHandler.java`, `SuspiciousActivityDetector.java`, `TicketCheckInProcess.java` | M | audit import only | Nany / Zeinab |
| `analytics/SystemHealthMonitor.java` | M | audit import | Nany |
| `rmi/dto/EventifyViews.java` | R (from gui) | shared DTOs | Fatma / RMI |
| `rmi/interfaces/RemoteServiceNames.java` | A | registry names shared by client and server | RMI |
| `rmi/interfaces/RemoteCommerceService.java` | M | uses `rmi.dto` | RMI |
| `rmi/client/RemoteEventifyBackend.java` | R (from gui) | client adapter | RMI client |
| `rmi/client/RemoteServiceLocator.java` | R (from rmi) + M | client lookup; names from `RemoteServiceNames` | RMI client |
| `rmi/InProcessEndpoints.java` | D | unused test mode | RMI |
| `rmi/CheckInRuntime.java` | M | offline device extracted | Zeinab / RMI |
| `rmi/EventManagementServer.java`, `CommerceRemoteEndpoint.java`, `AdministrationRemoteEndpoint.java`, `ApplicationServices.java`, `CheckInRemoteFacade.java` | M | imports / shared names / shared helper | RMI server |
| `gui/StartWindow.java` + `.form` | R (from main package) | break gui ↔ main cycle | GUI |
| `gui/EventOperationsContext.java` | M | dead test mode removed | GUI (Rawan / Andro) |
| `gui/SessionContext.java`, `CheckInContext.java`, `EventifyBackends.java`, `EventifyScreen.java`, `EventifyWorker.java`, `BookingPayment.java`, `MainDashboard.java`, `DashboardPanel.java`, `PaymentsPanel.java`, `PromotionsPanel.java`, `RefundsPanel.java`, `CheckoutPanel.java`, `BookingUi.java`, `AttendanceDashboardGUI.java` | M | new package imports / shared helpers | GUI (all) |
| `gui/BookingApp.java`, `BookingGUI.java`, `EntranceStaffGUI.java`, `EventCatalogGUI.java`, `EventManagementGUI.java`, `EventOperationsMenu.java`, `EventReportGUI.java`, `NotificationGUI.java`, `ResourceAllocationGUI.java`, `StaffShiftGUI.java`, `ZoneAccessGUI.java` | M | `main()` → `MainFrame.main` | GUI (Rawan / Andro) |
| `util/KeyValuePair.java` | M | null-safe `List` helpers, `textOf` | shared |
| `util/FriendlyErrors.java` | A | user messages without Swing | shared |
| `test/.../tests/RefactoringRegressionJUnitTest.java`, `ArchitectureJUnitTest.java`, `AuditLogRepositoryIntegrationJUnitTest.java` | A | regression / architecture / integration tests | all |
| `test/.../payment/SimulatedPaymentGatewayJUnitTest.java`, `test/.../checkin/CheckInDocumentMapperJUnitTest.java` | A | tests for extracted classes | Fatma / Zeinab |
| `test/.../tests/AuthorizationJUnitTest.java`, `CheckInChainJUnitTest.java`, `SystemHealthJUnitTest.java` | M | one import line each | Nany |
| `SoftwareMetrics/*` | A | before/after metrics, tools, analysis | all |
| `docs/uml/*` | A | refactored diagram, generator script, change log | all |
| `docs/test-evidence/*` | A | JUnit outputs | all |
| `REFACTORING_REPORT.md`, `REGRESSION_TEST_REPORT.md` | A | documentation | all |
