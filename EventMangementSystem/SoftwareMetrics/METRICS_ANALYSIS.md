# Software Metrics Analysis: Before and After Refactoring

**Before:** commit `ab6f08b` (main). **After:** branch `refactor/software-quality` (uncommitted working tree).
**Scope for every tool:** all compiled **production** classes (`src/`), the same for both versions. Tests and libraries are excluded.

## 1. Tools and how each result was produced

| Suite | Tool used | Before | After | Status |
|---|---|---|---|---|
| CK (CKJM Extended) | Original **CKJM Extended** jar (run by the team) | `CKJM_Before.txt` (UTF-8 copy of `CKJM_Results_Extended.txt`) | – | That jar is not on this computer. `ckjm-1.8.jar` in this folder bundles BCEL 5.1 and fails on Java 24 class files: `ClassFormatException: Invalid byte tag in constant pool: 18`. |
| CK | `tools/CkCalculator.java`: the CKJM counting rules re-implemented with the JDK 24 Class-File API | `CKJM_Before_Recomputed.txt` | `CKJM_After.txt` | **Validated** against the original baseline (§2). |
| JDepend | **JDepend 2.10** (`jdepend-2.10.jar`, `jdepend.textui.JDepend`) | `JDepend_Before.txt` | `JDepend_After.txt` | Same jar, same scope. |
| Package graph | JDK 24 `jdeps -verbose:class` + strongly-connected-component analysis | `data/package_edges_before.txt` | `data/package_edges_after.txt` | Independent cross-check of JDepend. |
| MOOD | MetricsTree (IntelliJ) raw values | `MOOD_Before.csv` | unavailable | Plugin anomalies; see `MOOD_Validation_Report.md`. |
| MOOD | `tools/MoodCalculator.java` (documented formulas) | `MOOD_Before.csv` | `MOOD_After.csv` | Same rules for both versions. |

The project was **not** downgraded to suit the old tools. Java 24, records and lambdas stay.

## 2. Validation of the CK re-implementation

`CkCalculator` was run on the **baseline** bytecode and compared, class by class, with the original CKJM Extended output (`tools/ck_validation_against_baseline.csv`):

| Metric | Identical values (516 classes) |
|---|---|
| WMC, DIT, NOC, RFC, LCOM, Ca, NPM | 516 / 516 (100 %) |
| CBO, Ce | 515 / 516 (99.8 %); the only difference is the enum `EventifyBackend$Feature` (13 vs 12) |

That is 4,643 of 4,644 values. Two CKJM Extended behaviours had to be replicated for this agreement, and they apply equally to both versions:
1. An interface has DIT = 1, because BCEL reports `java.lang.Object` as its superclass.
2. The call-site **name** of each `invokedynamic` (`toString`, `run`, `accept` …) is counted as a coupled "class". This is a BCEL artefact that slightly inflates CBO and Ce for classes with lambdas or records. It can be switched off with `-Dck.compat=false`.

The after-refactoring values in `CKJM_After.txt` therefore come from a method shown to reproduce the team's CKJM Extended results. They are still a re-implementation. If the original jar is available, re-running it on the branch gives the official file.

## 3. Package level (JDepend 2.10 + jdeps)

### 3.1 Cycles: the main result

| | Before | After |
|---|---:|---:|
| Packages listed in JDepend's *Package Dependency Cycles* report | **13** | **0** |
| Strongly connected components of size > 1 (jdeps graph) | **1**, containing 13 of 16 project packages | **0** |
| Project packages | 16 | 17 (new: `audit`) |
| Package-to-package dependency edges | 89 | 87 |

Before, every project package except `model`, `util` and `rmi.dto` was in one strongly connected component, so any package could reach almost any other. After, the package graph is a DAG with this layering:

```
util  <-  model  <-  db  <-  audit  <-  auth  <-  event  <-  booking  <-  staff
                                   ^                ^          ^
                         payment, checkin, analytics (each depends only downward)
rmi.dto <- rmi.interfaces <- { rmi (server) , rmi.client } <- gui <- (main)
```

`ArchitectureJUnitTest` now fails the build if a cycle or a forbidden dependency is reintroduced. It was checked against the original sources, where all 5 of its checks fail.

### 3.2 Which dependencies created the cycles and how each was removed

| Cycle edge (before) | Introduced by | Fix |
|---|---|---|
| auth, checkin, db, payment → analytics | all used `analytics.AuditLogService` | moved `AuditLogService` to a new cohesive `audit` package. Auditing is a cross-cutting service, not an analytics report. |
| db → auth | `db.DatabaseInitializer` (seeds the admin account and roles) | moved to `auth`, since it bootstraps authentication data |
| event → booking | `EventManager`, `EventCatalog` → `TicketInventoryManager`, `CancellationManager`; `NotificationService` → `BookingHistoryService` | event-owned interfaces `EventTicketInventory`, `EventBookingCanceller`, `EventAttendeeDirectory`, implemented by the booking classes (DIP + ISP) |
| event → staff | `EventManager` → `ResourceAllocator` | `EventResourceReleaser` interface implemented by `ResourceAllocator` |
| booking → payment | `CancellationManager` → `PaymentProcessor`, `Payment`, `Refund` | booking-owned `RefundGateway` implemented by `PaymentProcessor` |
| rmi.interfaces → gui, rmi → gui | `RemoteCommerceService` / `CommerceRemoteEndpoint` used `gui.EventifyViews` and `gui.LiveEventifyBackend` | DTO records moved to `rmi.dto.EventifyViews`; server-side backends (`EventifyBackend`, `DatabaseEventifyBackend`, `LiveEventifyBackend`, `IntegrationStatus`) moved to `payment`; client adapter `RemoteEventifyBackend` moved to `rmi.client` |
| gui → rmi (server) | `EventOperationsContext` test mode built `ApplicationServices`; `SessionContext` used `rmi.RemoteServiceLocator`; `CheckInContext` used `rmi.CheckInRuntime.OfflineDevice` | removed the unused in-process test mode and `InProcessEndpoints`; moved `RemoteServiceLocator` to `rmi.client` with names in `rmi.interfaces.RemoteServiceNames`; extracted `checkin.OfflineCheckInDevice` |
| gui → main package | 12 screens' `main()` called `EventMangementSystem.main`; `StartWindow` (main package) used gui screens | screens call `MainFrame.main` (same behaviour); `StartWindow` (+ .form) moved to `gui` |

### 3.3 Per-package measures (JDepend summary)

| Package | Classes | Ca | Ce | A | I | D | In a cycle |
|---|---|---|---|---|---|---|---|
| (main) | 5 → 1 | 1 → 0 | 5 → 2 | 0 | 0.83 → 1.00 | 0.17 → 0.00 | yes → no |
| analytics | 5 → 4 | 5 → 1 | 20 | 0 | 0.80 → 0.95 | 0.20 → 0.05 | yes → no |
| audit (new) | – → 2 | – → 5 | – → 8 | 0 | 0.62 | 0.38 | – → no |
| auth | 4 → 5 | 8 → 6 | 13 → 15 | 0.25 → 0.20 | 0.62 → 0.71 | 0.13 → 0.09 | yes → no |
| booking | 21 → 22 | 6 → 5 | 15 → 14 | 0.05 → 0.09 | 0.71 → 0.74 | 0.24 → 0.17 | yes → no |
| checkin | 22 → 24 | 3 | 27 → 29 | 0.09 → 0.08 | 0.90 → 0.91 | 0.01 | yes → no |
| db | 9 → 8 | 9 → 10 | 22 → 19 | 0 | 0.71 → 0.66 | 0.29 → 0.34 | yes → no |
| event | 6 → 10 | 8 | 17 → 15 | 0.33 → 0.60 | 0.68 → 0.65 | 0.01 → 0.25 | yes → no |
| gui | 355 → 342 | 3 → 1 | 44 → 40 | 0.03 → 0.02 | 0.94 → 0.98 | 0.04 → 0.00 | yes → no |
| model | 16 | 12 | 7 | 0 | 0.37 | 0.63 | no → no |
| payment | 12 → 20 | 4 | 24 → 28 | 0.17 → 0.15 | 0.86 → 0.88 | 0.02 | yes → no |
| rmi (server) | 17 → 14 | 1 → 0 | 33 → 29 | 0 | 0.97 → 1.00 | 0.03 → 0.00 | yes → no |
| rmi.client | 18 → 21 | 1 | 11 → 15 | 0 → 0.05 | 0.92 → 0.94 | 0.08 → 0.01 | yes → no |
| rmi.dto | 8 → 16 | 4 → 6 | 4 → 6 | 0 | 0.50 | 0.50 | no → no |
| rmi.interfaces | 8 → 9 | 4 → 5 | 7 → 6 | 1.00 → 0.89 | 0.64 → 0.55 | 0.64 → 0.43 | yes → no |
| staff | 9 | 4 → 3 | 14 | 0 | 0.78 → 0.82 | 0.22 → 0.18 | yes → no |
| util | 1 → 2 | 11 → 13 | 4 → 6 | 0 | 0.27 → 0.32 | 0.73 → 0.68 | no → no |

(JDepend's `Ce` counts library packages such as `java.util` and `com.mongodb` as well as project packages; its CSV summary's last column is *Volatility*, not a cycle flag.)

**Reading the changes:**
* `gui`, `rmi` and the main package are now pure *clients* (I = 1.00, D = 0.00): nothing in the system depends on them, which is right for the presentation layer, the server composition root and the entry point.
* `analytics` Ca 5 → 1: other packages only depended on it for auditing.
* `event` D rose 0.01 → 0.25. It gained four interfaces (A 0.33 → 0.60) that booking and staff implement, while it still contains concrete managers. This is a deliberate trade-off: the abstractions sit with their client (`EventManager`), as DIP recommends. Moving them elsewhere only to improve D would be the "meaningless interface" manipulation the brief rules out.
* `db` D 0.29 → 0.34: `db` is a stable, concrete infrastructure package (I 0.66). It lost its upward dependency on `auth` and `analytics`, which is what matters.
* `rmi.interfaces` D 0.64 → 0.43: the contract package lost its GUI dependency and gained the shared `RemoteServiceNames`.

## 4. Class level (CK)

### 4.1 Classes named in the brief

| Class | WMC | CBO | RFC | LCOM | Ca | Ce |
|---|---|---|---|---|---|---|
| model.User | 13 | 13 | 28 | 52 | 12 | 1 |
| util.KeyValuePair | 11 → 12 | 72 → 74 | 21 → 23 | 0 → 6 | 71 → 73 | 1 |
| checkin.RejectedScanHandler | 4 | 4 | 21 | 0 | 1 | 3 |
| checkin.DuplicateScanHandler | 4 | 4 | 24 | 0 | 1 | 3 |
| checkin.HighFrequencyScanHandler | 4 | 5 | 27 | 0 | 1 | 4 |
| booking.BookingManager | 37 | 28 | 134 | 456 | 12 | 16 |
| checkin.CheckInManager | **46 → 41** | 27 → 28 | **136 → 130** | **747 → 532** | 6 | 21 → 22 |
| gui.MainFrame | 50 | 37 → 50 | 201 | 1125 | 20 → 33 | 36 |
| payment.PaymentProcessor | **53 → 48** | 32 → 33 | **173 → 150** | **1344 → 1068** | 7 → 6 | 25 → 27 |
| payment.CheckoutService | 39 | 36 | 155 | 611 | 3 | 33 |
| rmi.CheckInRemoteFacade | 33 | 37 | 227 | 470 | 3 | 34 |
| event.EventManager | 43 | 25 | 132 | 833 | 12 | 13 |
| event.NotificationService | 42 | 16 | 100 | 789 | 7 | 9 |
| booking.CancellationManager | 23 | 19 → 18 | 80 → 78 | 151 | 3 → 2 | 16 |
| booking.WaitingListManager | 34 | 20 | 108 | 401 | 5 | 15 |
| audit.AuditLogService (was analytics) | 30 | 21 | 81 → 75 | 423 → 415 | 16 | 5 |
| auth.AuthorizationService | 25 | 27 → 26 | 77 | 186 | 19 → 18 | 8 |
| rmi.ApplicationServices | 35 | 57 → 60 | 121 | 523 | 7 → 5 | 50 → 55 |
| gui.EventOperationsContext | **47 → 33** | **58 → 50** | **106 → 74** | **921 → 478** | 20 | 38 → 30 |
| gui.EventifyWorker | 6 | 29 → 26 | 23 → 18 | 15 | 23 → 21 | 6 → 5 |
| EventMangementSystem (main) | 2 | 14 → 1 | 4 | 1 | 13 → 0 | 1 |

The Chain of Responsibility handlers keep their favourable values (WMC 4, DIT 2, CBO 4–5, LCOM 0) and were deliberately not redesigned.

### 4.2 Values that increased, and why

| Class | Increase | Explanation |
|---|---|---|
| `KeyValuePair` | CBO +2, WMC +1, LCOM 0 → 6 | Seven classes had private copies of the same key look-up loop; they now call `KeyValuePair.valueOf` / the new `textOf`. The added static helper does not use instance fields, hence LCOM 6. Duplicated logic was removed (DRY) at the price of two more afferent couplings to a class that was already the shared utility. |
| `MainFrame` | Ca 20 → 33 | The 12 stand-alone `main()` stubs of the older screens used to call `EventMangementSystem.main`, which forwarded to `MainFrame.main`. That indirection created the gui ↔ main-package cycle. They now call `MainFrame.main` directly. The dependency already existed transitively and is now explicit; behaviour is unchanged. |
| `ApplicationServices` | Ce 50 → 55 | The composition root now wires the new abstractions (`EventTicketInventory`, `EventBookingCanceller`, `EventResourceReleaser`, `EventAttendeeDirectory`, `RefundGateway`). A composition root is *expected* to know every concrete type and abstraction, and the brief asks not to cut these dependencies just for CBO. |
| `CheckInManager`, `PaymentProcessor` | Ce +1 / +2 | They now reference their extracted collaborator (`CheckInDocumentMapper`, `SimulatedPaymentGateway`) or interface (`RefundGateway`). In exchange WMC, RFC and LCOM fell. |
| `AuditLogRepository` | WMC 5 → 7, RFC 37 → 43 | New `findByField` query plus a shared `read` helper. These replace full-collection scans with indexed MongoDB filters (§6). |

### 4.3 Did the extracted classes really improve modularity?

| Extracted class | WMC / CBO / LCOM | Responsibility moved out of | Effect on the source class |
|---|---|---|---|
| `payment.SimulatedPaymentGateway` | 8 / 3 / 14 | `PaymentProcessor` (gateway key, private charge ledger, HMAC signing and verification, simulated outcomes) | WMC −5, RFC −23, LCOM −276. `PaymentProcessor` keeps the payment workflow (idempotency, verification, refunds, audit), and a real gateway could replace the simulated one without touching it. |
| `checkin.CheckInDocumentMapper` | 6 / 4 / 15 | `CheckInManager` (document format of attendance records and reconciliation decisions) | WMC −5, RFC −6, LCOM −215 |
| `audit.AuditLogExporter` | 3 / 4 / 3 | `AuditLogService` (JSON/CSV export and CSV-injection protection) | RFC −6, LCOM −8; Gson stays only where the JSON investigation history needs it |
| `checkin.OfflineCheckInDevice` | 4 / 16 / 2 | nested class of `rmi.CheckInRuntime` (server package) | unchanged code; correct package, no gui → server dependency |
| `util.FriendlyErrors` | 2 / 6 / 1 | Swing helper `EventifyWorker` | lets non-GUI classes share the same user messages; `EventifyWorker` CBO −3 |

Each extracted class has one clear reason to change, and every source class shrank in WMC, RFC or LCOM. Cohesive classes such as `BookingManager`, `WaitingListManager` and `EventManager` were **not** split only to reduce WMC or LCOM (§7).

### 4.4 System-wide distributions

Averages alone can be misleading, because adding small classes lowers them artificially. So totals and medians are reported, and the populations are stated. Full data: `data/ck_distribution.csv`, per class: `data/ck_per_class.csv`.

| Population | Classes | WMC mean / median / sum | CBO mean / median | RFC mean / median / sum | LCOM mean / median / sum |
|---|---|---|---|---|---|
| All compiled, before | 516 | 8.84 / 2 / 4563 | 6.41 / 1 | 29.38 / 4 / 15162 | 79.5 / 0 / 41044 |
| All compiled, after | 525 | 8.70 / 2 / 4569 | 6.30 / 1 | 28.93 / 4 / 15190 | 76.5 / 0 / 40154 |
| Top-level classes, before | 193 | 19.77 / 15 / 3815 | 14.65 / 13 | 70.77 / 45 / 13659 | 209.8 / 45 / 40485 |
| Top-level classes, after | 203 | 18.84 / 14 / 3825 | 14.01 / 12 | 67.57 / 39 / 13717 | 195.1 / 40 / 39597 |

* **Totals** are nearly unchanged: WMC +6, RFC +28 and CBO +1 across about 520 classes, while total LCOM fell by 890. The refactoring **redistributed** responsibilities and removed dead code; it did not hide size by splitting classes.
* **Medians** of top-level classes fell (WMC 15 → 14, CBO 13 → 12, RFC 45 → 39, LCOM 45 → 40). That is a better indicator than the mean that the typical class became more focused.
* **Class count:** 516 → 525 compiled classes (+9 = 11 new − 2 removed). New: 5 interfaces (`EventTicketInventory`, `EventBookingCanceller`, `EventResourceReleaser`, `EventAttendeeDirectory`, `RefundGateway`), 4 extracted classes (`SimulatedPaymentGateway`, `CheckInDocumentMapper`, `AuditLogExporter`, `FriendlyErrors`), `OfflineCheckInDevice` (formerly a nested class) and `RemoteServiceNames`. Removed: `InProcessEndpoints` and the nested `CheckInRuntime$OfflineDevice`. 24 compiled classes (including nested ones) changed package without changing behaviour.

## 5. MOOD

Summary only; the full method, populations, numerators and denominators are in `MOOD_Validation_Report.md`.

| Metric | Independent before | Independent after | MetricsTree raw (before) |
|---|---:|---:|---:|
| MHF | 37.30 % | 37.44 % | 0.00 % (artefact) |
| AHF | 92.02 % | 91.76 % | 0.00 % (artefact) |
| MIF | 3.69 % | 3.68 % | 4.39 % |
| AIF | 0.57 % | 0.45 % | 67.02 % (different population) |
| CF | 2.21 % | 2.04 % | 2.69 % |
| PF | 71.05 % (system) / 82.14 % (incl. external) | 71.80 % / 82.60 % | 123.19 % (impossible by definition) |

## 6. Efficiency changes visible outside the metrics

* `AuditLogService` used to read the **whole** `audit_logs` collection for every look-up (`getAuditEntry`, `filterByUser`, `filterByCategory`, scan history, suspicious history). In persistent mode these now use `AuditLogRepository.findByField`, an `$elemMatch` query backed by a new multikey index `{fields.key, fields.value}`. This is covered by an integration test on a disposable local collection. The index is created when the server starts, the same way the existing `recordedAt` index is created.
* `KeyValuePair.find` is null-safe and shared, so duplicated searches over the same list were removed.

## 7. Limitations and threats to validity

1. **CK after-values** come from a validated re-implementation (§2), not from the original CKJM Extended jar, which is unavailable here.
2. **MetricsTree** was not re-run (no IntelliJ plugin here). Its before-values are retained but are not comparable with anything else.
3. **GUI classes** dominate the class count (342 of 525 compiled classes are in `gui`, many generated by the NetBeans form editor). The non-GUI and top-level figures are reported separately for that reason.
4. Large classes that were **not** split: `BookingManager`, `WaitingListManager`, `EventManager`, `NotificationService`, `CheckoutService`, `CheckInRemoteFacade`, `UserAccountManager`, `AuthorizationService`, `SystemHealthMonitor`, `MainFrame`. Their responsibilities are cohesive around one aggregate or one remote contract, or splitting them would have meant redesigning concurrency-sensitive code (inventory locks, payment idempotency, check-in reconciliation) without integration tests strong enough to prove it safe before the deadline. See `REFACTORING_REPORT.md` §8.
