# Regression Test Report: Software-Quality Refactoring

**Before:** commit `ab6f08b` (main). **After:** branch `refactor/software-quality` (uncommitted).
**Environment:** Windows 11, Oracle JDK 24.0.2, JUnit 4.13.2 and Hamcrest 1.3 from the NetBeans 25 installation. The local MongoDB test database comes from `db.test.properties`; the shared Atlas database was not used.

## 1. Summary

| | Baseline | Final |
|---|---:|---:|
| Test suites | 6 | 11 |
| Test cases executed | 27 | 51 |
| Passed | 27 | 51 |
| Failed / errors | 0 | 0 |
| Skipped (assumptions) | 0 | 0 |
| Production classes compiled | 516 | 525 |

Every result in this report was executed. None is predicted or copied.

## 2. How the tests were run

1. **Baseline:** the original sources (`git` HEAD, clean tree) were compiled with `javac` from JDK 24 and run with `org.junit.runner.JUnitCore`. The console output is in `docs/test-evidence/junit_baseline_console.txt`: `OK (27 tests)` in 2.66 s.
2. **During refactoring:** the project was recompiled and all tests re-run after every significant step: after each cycle was removed, after each Extract Class, and after the database change. All runs passed.
3. **Final, through NetBeans' own build:** `ant test` from the NetBeans 25 installation (`extide/ant`), using the project's `build.xml` / `nbproject` and the NetBeans JUnit library. The output went to a separate folder so the IDE's `build/` was not touched. Result: `BUILD SUCCESSFUL`, 11 suites, 51 tests, 0 failures, 0 errors, 0 skipped. The JUnit XML reports are in `docs/test-evidence/netbeans-ant-junit-after/`.
4. **Final, with a listener that also counts skipped tests:** `docs/test-evidence/junit_after_summary.txt` reports `run=51 failed=0 ignored=0 assumptionSkipped=0`.

The coursework asks for a screenshot of the tests running inside NetBeans. That screenshot still has to be taken by the team (*Test Project*, Alt+F6), because this environment cannot drive the IDE window.

## 3. Existing tests (unchanged assertions)

| Suite | Tests | Result before | Result after |
|---|---:|---|---|
| AuthorizationJUnitTest | 4 | pass | pass |
| BookingPromotionJUnitTest | 6 | pass | pass |
| CheckInChainJUnitTest | 6 | pass | pass |
| EventObserverJUnitTest | 3 | pass | pass |
| SystemHealthJUnitTest | 3 | pass | pass |
| WaitingListStateJUnitTest | 5 | pass | pass |

Three test files changed by **one import line each**, because `AuditLogService` moved from `analytics` to `audit`: `AuthorizationJUnitTest`, `CheckInChainJUnitTest` and `SystemHealthJUnitTest`. No assertion, expected value or test was removed or weakened. `TestData.java` is unchanged.

## 4. New regression tests

| Suite | Tests | What it protects |
|---|---:|---|
| `tests.RefactoringRegressionJUnitTest` | 10 | **Dependency inversion in `event`:** publishing is refused until the injected `EventTicketInventory` reports ticket types, and refused when they exceed capacity. Cancelling an event calls the injected `EventBookingCanceller` (with the trimmed reason) and `EventResourceReleaser`. `EventCatalog` shows availability from the injected inventory. **RefundGateway:** its FAILED status equals `payment.Refund.FAILED`. **KeyValuePair:** null-safe look-up, key uniqueness, `textOf`. **FriendlyErrors** keeps the exact user wording. **RemoteServiceNames** match the client locator constants. **AuditLogExporter:** CSV formula injection is neutralised and JSON export works. Audit filters return only matching entries. |
| `tests.ArchitectureJUnitTest` | 5 | No package dependency cycle in `src/`. Remote contracts (`rmi.interfaces`, `rmi.dto`) do not use GUI, server or client packages. The GUI does not use the server package and vice versa. `event` does not depend on `booking` or `staff`. Domain packages do not depend on `analytics` or `payment`. **Run against the original sources, all 5 tests fail**, so the test really detects the old problems. |
| `payment.SimulatedPaymentGatewayJUnitTest` | 5 | Behaviour of the class extracted from `PaymentProcessor`: a signed callback verifies; a changed amount or empty signature is rejected; an unknown reference gives UNKNOWN and no callback; the FAILURE, PENDING and refund-FAILED modes are honoured; a different secret does not verify; a weak secret fails closed. |
| `checkin.CheckInDocumentMapperJUnitTest` | 3 | The attendance document format extracted from `CheckInManager` is unchanged: nanosecond-precise UTC timestamps, `recordStatus` CONFIRMED, non-confirmed documents rejected, and reconciliation decisions read back. |
| `tests.AuditLogRepositoryIntegrationJUnitTest` | 1 | **Integration (local MongoDB):** the new indexed `findByField` query and `AuditLogService` persistent-mode look-ups return exactly the matching entries, and the `{fields.key, fields.value}` index exists. It runs only if `local.uri` is `localhost`/`127.0.0.1`, uses a random collection name and drops the collection afterwards. In this run MongoDB was available and the test executed (not skipped). |

The two suites in `test/eventmangementsystem/payment` and `test/eventmangementsystem/checkin` sit in the same package as the package-private classes they test. NetBeans' `test` folder picks them up automatically, as the Ant run confirms.

## 5. Integration workflows

### Verified
* Full compilation of all production and test sources with the NetBeans Ant build (Java 24).
* Event lifecycle with the booking and staff sides connected through the new interfaces (create → publish → cancel), in memory.
* The Observer flow (`EventManager` → `EventCatalog`) with an injected inventory.
* Chain of Responsibility, State, Strategy and Template-Method behaviour through the original suites.
* Audit persistence against a real (local) MongoDB through the new query path.
* Package dependency rules on the source code (architecture test) and on bytecode (JDepend and jdeps).

### Not verified (and why)
| Workflow | Reason |
|---|---|
| Client ↔ RMI server end to end (`EventManagementServer` + `MainFrame` sign-in) | Needs the server running with `QR_SIGNING_KEY` and `EMS_GATEWAY_SECRET` and a shared database. Starting it also starts `SyncService`, which writes to the shared Atlas database, and the team has decided not to do that from this machine. The RMI contracts (method signatures, DTO fields, service names) are unchanged, except that the DTO records moved from `gui` to `rmi.dto`. **Client and server must be rebuilt from the same sources** (they always are, in one project) because the DTO class names changed. |
| GUI click-through in NetBeans Design/Run | No interactive IDE session here. All `.form` files and generated code sections are untouched. `StartWindow.java` + `.form` moved together, and only the package line and a comment changed. |
| `PaymentProcessor` / `CheckoutService` against MongoDB | These classes use `DatabaseManager.get().shared()` directly. The gateway logic they delegate to is unit-tested (§4). |
| `CancellationManager` refund path through `RefundGateway` with real payments | Needs booking and payment collections in a shared database. The refund code is a 1:1 move of the former loop (latest SUCCESSFUL payment), now in `PaymentProcessor.findSuccessfulPaymentId`. |
| Offline device (`OfflineCheckInDevice`) | Code moved unchanged. It needs a dedicated local offline database and a running server to synchronise. |

## 6. Outstanding defects and observations

* **Pre-existing, not introduced:** with no booking side connected, `EventManager.cancelEvent` prints *"Booking side not connected: bookings of … were not cancelled."* (seen in `EventObserverJUnitTest`). The new regression test shows that with a canceller injected the bookings path is called.
* **Pre-existing:** several older Swing screens (`EventManagementGUI`, `EventCatalogGUI`, `ZoneAccessGUI`, `StaffShiftGUI`, `ResourceAllocationGUI`, `NotificationGUI`, `EventReportGUI`, `BookingGUI`, `AttendanceDashboardGUI`, `EntranceStaffGUI`) call the RMI client directly in their button handlers, i.e. on the Event Dispatch Thread. The newer screens already use `EventifyWorker` / `SwingWorker`. Converting the older handlers is listed as remaining work in `REFACTORING_REPORT.md` §8.
* No test failed at any point after the refactoring steps.
