# Map → ArrayList&lt;KeyValuePair&gt; correction — before/after report

Date: 2026-12-12 · Java: javac/java 24.0.2 · Scope: `EventMangementSystem/src` (production) + callers in `test`.

## 1. Approach

* The existing `eventmangementsystem.util.KeyValuePair<K, V>` is reused. No new pair/collection class was added.
* To avoid repeating the same search loop in 18 classes (rule 11), `KeyValuePair` got six **static** helpers that work on an
  `ArrayList<KeyValuePair<K, V>>`:

  | Helper | Replaces | Behaviour kept |
  |---|---|---|
  | `find(list, key)` | — | linear search, `null` key allowed |
  | `valueOf(list, key)` | `Map.get` | `null` when missing |
  | `containsKey(list, key)` | `Map.containsKey` | |
  | `put(list, key, value)` | `Map.put` / `LinkedHashMap.put` | key stays unique; replacing a value keeps its position (insertion order) |
  | `remove(list, key)` | `Map.remove` | returns old value or `null` |
  | `keys(list)` | `new ArrayList<>(map.keySet())` | copy, safe to remove while looping |

  The helpers are not thread-safe on their own. Every list that was a `ConcurrentHashMap` is now guarded with
  `synchronized (list)`, and compound steps (read-then-write) run inside one `synchronized` block (rule 8).
* `KeyValuePair` is Nany's shared class (its header asks for team agreement). Only static methods were added; the
  instance shape (`key`, `value`, getters, `setValue`, `toString`, `Serializable`) is unchanged, so RMI/Gson data is
  unaffected. **Tell the team about this change.**

## 2. Before / after per class

| # | Class (owner) | Original declaration | Corrected declaration | Operations changed |
|---|---|---|---|---|
| 1 | `booking.BookingManager` (Andro) | `private final HashMap<String,String> savedState` | `private final ArrayList<KeyValuePair<String,String>> savedState` | `get`/`put` in booking save loop → `valueOf`/`put` |
| 2 | `booking.CancellationManager` (Andro) | same `HashMap` | same `ArrayList<KeyValuePair<String,String>>` | save loop |
| 3 | `booking.SeatReservationManager` (Andro) | same `HashMap` | same `ArrayList<KeyValuePair<String,String>>` | save loop |
| 4 | `booking.TicketInventoryManager` (Andro) | same `HashMap` | same `ArrayList<KeyValuePair<String,String>>` | type save, `saveHolds`, stale-hold delete loop (`keySet` copy → `keys()`, `remove`) |
| 5 | `booking.WaitingListManager` (Andro) | `private final ConcurrentHashMap<String,String> savedState` | `private final ArrayList<KeyValuePair<String,String>> savedState` + `synchronized (savedState)` | `saveIfChanged` (shared with BookingManager via `saveOffer`) |
| 6 | `payment.PaymentProcessor` (Fatma) | `private final ConcurrentHashMap<String,String[]> simulatedGatewayLedger` | `private final ArrayList<KeyValuePair<String,String[]>> simulatedGatewayLedger` + `synchronized` | `simulatedGatewayCharge`, `simulatedGatewayQuery` (read-and-settle now one atomic block), `deliverSimulatedCallback` |
| 7 | `payment.PaymentRecordsRepository` (Fatma) | `public Map<String,Integer> promotionUsage()`; `public Map<String,String> attendeesOfBookings()` | `public ArrayList<KeyValuePair<String,Integer>> promotionUsage()`; `public ArrayList<KeyValuePair<String,String>> attendeesOfBookings()` | return types; `attendeesOfBookings` uses `put` so a booking appears once (last checkout session wins, as before) |
| 8 | `gui.DatabaseEventifyBackend` (Fatma) — caller of 7 | locals `Map<String,Integer> usage`, `Map<String,String> attendees` | `ArrayList<KeyValuePair<…>>` locals | `getOrDefault` → `valueOf` + null check; `get` → `valueOf` |
| 9 | `gui.MainDashboard` (Fatma) | `Map<String,JButton> navButtons`, `Map<String,String> titles`, `Map<String,EventifyScreen> screens` (all `LinkedHashMap`) | three `ArrayList<KeyValuePair<String, …>>` | `addScreen`, nav wiring, `showScreen`, `search`, `checkConnection`, screen binding loop |
| 10 | `gui.PaymentFlow` (Fatma) | `private static final Map<String,String> PENDING_REQUESTS = new ConcurrentHashMap<>()` | `private static final ArrayList<KeyValuePair<String,String>> PENDING_REQUESTS` + `synchronized` | `requestIdFor` (was `computeIfAbsent`; reuse-or-create is still atomic → payment idempotency kept), `newRequestId`, `onStatus` |
| 11 | `gui.NavigationManager` (Nany) | `Map<String,JComponent> pages`, `Map<String,BooleanSupplier> rules` (`LinkedHashMap`) | two `ArrayList<KeyValuePair<String, …>>` | `register`, `registerTeamPage`, `isRegistered`, `canShow`, `show`, `clearSessionData` |
| 12 | `gui.AuditInvestigationPanel` (Nany) | `Map<String, ArrayList<KeyValuePair<String,String>>> auditRows, findingRows` (`LinkedHashMap`) | `ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String,String>>>>` | row fill + row lookup |
| 13 | `gui.SystemHealthPanel` (Nany) | `Map<…> alerts, errors` (`LinkedHashMap`); param of `selected(JTable, Map<…>)` | `ArrayList<KeyValuePair<String, ArrayList<KeyValuePair<String,String>>>>`; same for the parameter | row fill, `selected(...)` |
| 14 | `gui.CheckInContext` (Zeinab) | `static final Map<String,String> REASONS`, `Map<String,Integer> STEPS` (`LinkedHashMap`) | `static final ArrayList<KeyValuePair<String,String>> REASONS`, `ArrayList<KeyValuePair<String,Integer>> STEPS` | `reason`, `explain`, `stepOf` (read-only after static init) |
| 15 | `analytics.EventReportGenerator` (Rawan) | local `LinkedHashMap<String,String> map` in `exportReport` JSON branch | Gson `JsonObject` built from `r.data` | JSON output identical (Gson keeps insertion order; repeated key keeps first position) |
| 16 | `gui.AttendeeDashboardPanel` (Andro) | `Map<String,JPanel> cardsByEvent` (`LinkedHashMap`) | `ArrayList<KeyValuePair<String,JPanel>>` | card fill, `cardFor(eventId)` |
| 17 | `gui.BookingApp` (Andro) | `Map<String,JButton> navButtons` (`LinkedHashMap`) | `ArrayList<KeyValuePair<String,JButton>>` | nav wiring, `show(panel)` loop |
| 18 | `gui.TicketInventoryPanel` (Andro) | local `Map<String,Integer> sold = new HashMap<>()` in `refresh()` | local `ArrayList<KeyValuePair<String,Integer>> sold` | `merge(…, Integer::sum)` → `valueOf` + `put`; `getOrDefault` → `valueOf` + null check |
| — | `checkin.TicketCheckInProcess` (Zeinab) | listed by a text search only | no change | the only hit is the English word "Map" in a comment (line 476) |

No `.form` file referenced any of these fields (search of all 40 `.form` files: 0 hits), so NetBeans guarded
blocks were not touched.

## 3. Remaining `Map` usage — justified exceptions (rule 12, not application-owned fields)

| Location | Usage | Justification |
|---|---|---|
| `db/DatabaseConfig.java:20` | `java.util.Properties` (a `Hashtable` subclass) | JDK API used only to read `db.properties`; local variable, not a domain collection. |
| Everywhere `org.bson.Document` is used | `Document implements Map<String,Object>` | MongoDB driver API; changing it would break the persistent document structure (rule 10). |
| `analytics/EventReportGenerator.exportReport` | Gson `JsonObject` (internally `LinkedTreeMap`) | Gson library type used only to produce the JSON export text. |

Final search: `grep -rnE "\b(Map|HashMap|LinkedHashMap|ConcurrentHashMap|ConcurrentMap|TreeMap|Hashtable|EnumMap)\b" src`
now returns only comments (5 explanatory comments + the word "Map" in `TicketCheckInProcess`). No Map-related import remains.
`test/` had no Map usage before or after.

## 4. Behaviour notes

* Lookups are now linear (`O(n)`) instead of hashed. Sizes here are small (screens, buttons, rows on screen, records
  saved by one server). `PaymentRecordsRepository.attendeesOfBookings()` is `O(n²)` over **all** checkout sessions; fine
  for coursework data, worth a filtered query if that collection grows large.
* MongoDB documents and collection names are unchanged (only in-memory caches and return types changed).
* No design-pattern participant changed its role (State, Strategy, Observer, Template Method, Chain of Responsibility,
  Remote Facade+DTO, Remote Adapter untouched apart from the field types above).

## 5. UML changes required

* `KeyValuePair<K,V>`: add static operations `find`, `valueOf`, `containsKey`, `put`, `remove`, `keys` (underlined = static).
* Attributes (all `- … : ArrayList<KeyValuePair<…>>`): `BookingManager.savedState`, `CancellationManager.savedState`,
  `SeatReservationManager.savedState`, `TicketInventoryManager.savedState`, `WaitingListManager.savedState`,
  `PaymentProcessor.simulatedGatewayLedger : ArrayList<KeyValuePair<String,String[]>>`,
  `MainDashboard.navButtons/titles/screens`, `PaymentFlow.PENDING_REQUESTS` (static),
  `NavigationManager.pages/rules`, `AuditInvestigationPanel.auditRows/findingRows`, `SystemHealthPanel.alerts/errors`,
  `CheckInContext.REASONS/STEPS` (static), `AttendeeDashboardPanel.cardsByEvent`, `BookingApp.navButtons`
  — only where these classes appear on the diagram (private caches are often left off a domain diagram).
* Operations: `PaymentRecordsRepository.promotionUsage() : ArrayList<KeyValuePair<String,Integer>>`,
  `PaymentRecordsRepository.attendeesOfBookings() : ArrayList<KeyValuePair<String,String>>`.
* Local variables (`TicketInventoryPanel.refresh().sold`, `EventReportGenerator.exportReport` JSON) are **not** UML attributes.

## 6. Test evidence (actual run, 2026-12-12, Java 24.0.2)

**Compilation** (javac 24.0.2, project libs only): before → 161 src files OK, 78 test files OK.
After → src OK (0 errors, 0 unchecked warnings with `-Xlint:unchecked`), 79 test files OK.

**Database:** every DB test used `db.test.properties` (local MongoDB on this PC, test database). `MongoPersistenceTest`,
`SystemHealthMongoTest`, `SuspiciousActivityMongoTest`, `EventManagementServerTest` were **not run** because they open
the production `db.properties`. `QR_SIGNING_KEY` / `EMS_GATEWAY_SECRET` were random throw-away values for the run only.

Each test was run on the **old build (before)** and the **new build (after)**:

| Test | Before | After |
|---|---|---|
| `MapReplacementRegressionTest` (new) | — | **26 passed, 0 failed** |
| `GroupInvitationWorkflowTest` | 45 / 0 | 45 / 0 |
| `BookingPersistenceRestartTest` | 37 / 0 | 37 / 0 |
| `EventReportGeneratorTest` | 27 / 0 | 27 / 0 |
| `ReportIntegrationTest` | 36 / 0 | 36 / 0 |
| `SecurityIntegrationTest` | 45 / 0 | 45 / 0 |
| `EventBookingIntegrationTest` | 28 / 0 | 28 / 0 |
| `CheckInDetectionIntegrationTest` | all passed | all passed |
| `BookingAppTest` | 25 / 0 | 25 / 0 |
| `TicketBookingPanelTest` | 24 / 0 | 24 / 0 |
| `WaitingInventoryPanelTest` | 29 / 0 | 29 / 0 |
| `MyTicketsPanelTest` | 13 / 0 | 13 / 0 |
| `BookingHistoryPanelTest` | 16 / 0 | 16 / 0 |
| `GuiPermissionTest` | 14 / 0 | 14 / 0 |
| `KeyValuePairTest`, `BookingManagerTest`, `CancellationManagerTest`, `SeatReservationManagerTest`, `TicketInventoryManagerTest`, `WaitingListManagerTest` | print-only, exit 0 | print-only, exit 0, **output identical** to before (ids/timestamps ignored) |

`MapReplacementRegressionTest` checks: unique keys, replace-in-place keeps order, `null` key, safe removal while looping,
payment requestId reuse / reset rules, **32 threads asking for the same booking's requestId get one id** (atomicity kept
after removing `ConcurrentHashMap.computeIfAbsent`), NavigationManager register / replace / rule / logout wipe,
CheckInContext reason and step lookup.

**Not executed by any test (compiled only):** `PaymentProcessor` simulated-gateway ledger, `PaymentRecordsRepository`,
`DatabaseEventifyBackend`, `MainDashboard`, `AuditInvestigationPanel`, `SystemHealthPanel` row tables. No existing test
covers them; they need a manual check in NetBeans (open the screens, make one simulated payment).
NetBeans Design View was not opened; the `.form` files were not edited.
