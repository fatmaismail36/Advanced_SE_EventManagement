# UML Change Log: Software-Quality Refactoring

**Input:** `EventManagementSystem_Before_CodeAligned.xml` (copy of the team's `EventManagementSystem_Final_CodeAligned.xml`, 11 pages)
**Output:** `EventManagementSystem_Refactored.drawio` and the identical `EventManagementSystem_Refactored.xml`. Both open in draw.io / diagrams.net and stay editable.
**How:** `update_uml.js` edits only the cells affected by the refactoring and keeps every other cell byte for byte, so the original style and layout are preserved. Re-run with:

```
node update_uml.js EventManagementSystem_Before_CodeAligned.xml EventManagementSystem_Refactored.drawio uml_changes_generated.md
```

`uml_changes_generated.md` is the cell-level list the script produced (49 changes).

**Checks on the result:** no duplicate cell IDs within a page; no relationship pointing to a missing cell; the enlarged subsystem folders on page 1 do not overlap.

## Page by page

| Page | Changes |
|---|---|
| **1. Integrated Class Diagram** | **Added** «interface» `EventTicketInventory`, `EventBookingCanceller`, `EventResourceReleaser`, `EventAttendeeDirectory` (folder 2, Events); «interface» `RefundGateway` (folder 3, Booking); `SimulatedPaymentGateway` (folder 4, Payments); `CheckInDocumentMapper`, `OfflineCheckInDevice` (folder 6, Check-in); `AuditLogExporter` (folder 7, Analytics and Auditing); `RemoteServiceNames` (folder 8, Remote Communication). **Retargeted** dependencies `EventManager → TicketInventoryManager / ResourceAllocator / CancellationManager`, `EventCatalog → TicketInventoryManager`, `NotificationService → BookingHistoryService` and `CancellationManager → PaymentProcessor` to the new interfaces. **Added realizations** `TicketInventoryManager ⇢ EventTicketInventory`, `CancellationManager ⇢ EventBookingCanceller`, `ResourceAllocator ⇢ EventResourceReleaser`, `BookingHistoryService ⇢ EventAttendeeDirectory`, `PaymentProcessor ⇢ RefundGateway`. **Added** composition `PaymentProcessor ◆→ SimulatedPaymentGateway`, composition `OfflineCheckInDevice ◆→ OfflineSyncManager`, and «use» dependencies `AuditLogService → AuditLogExporter` and `CheckInManager → CheckInDocumentMapper`. **Members:** attribute and parameter types of `EventManager`, `EventCatalog`, `NotificationService` and `CancellationManager` now use the interfaces. `PaymentProcessor` lost its simulated-gateway rows and gained `- gateway: SimulatedPaymentGateway` and `+ findSuccessfulPaymentId(...)`. `AuditLogService` gained `- entriesWith(...)`. `SuspiciousScanHandler.nextHandler` is now `-` (private). |
| **2. Template Method** | `AuditLogService` member update (`entriesWith`). Pattern classes unchanged. |
| **3. Observer** | Added «interface» `EventBookingCanceller` and `EventAttendeeDirectory`. `EventManager → CancellationManager` and `NotificationService → BookingHistoryService` now point to them, with realizations from `CancellationManager` and `BookingHistoryService`. Member types of `EventManager`, `EventCatalog`, `NotificationService` and `CancellationManager` updated. Subject/Observer structure unchanged. |
| **4. Strategy** | No change needed (verified against the code). |
| **5. State** | No change needed (verified against the code). |
| **6. Chain of Responsibility** | `SuspiciousScanHandler.nextHandler`: `#` → `-`. `AuditLogService` member update. |
| **7. Remote Facade + DTO** | `AuditLogService` member update. Facade and DTOs unchanged. |
| **8. Remote Adapter** | `PaymentProcessor` members updated as on page 1. Added `SimulatedPaymentGateway` with a composition from `PaymentProcessor`. |
| **9. Persistence** | `AuditLogRepository` gained `+ findByField(key, value)`. `DatabaseInitializer` is labelled *(moved to package auth)*. |
| **10. RMI service integration** | `InProcessEndpoints` and its relationships **removed** (class deleted). |
| **11. RMI client proxies** | No change needed. |

## Not shown in the diagram (same scope as before)

The code-aligned diagram never contained the GUI classes or Fatma's commerce view layer: `EventifyViews`, `EventifyBackend`, `DatabaseEventifyBackend`, `LiveEventifyBackend`, `RemoteEventifyBackend`, `IntegrationStatus`, `EventOperationsContext`, `StartWindow`, `FriendlyErrors`. Their package moves are documented in `REFACTORING_REPORT.md` §3.2. Pages 1, 7 and 8 do not show Java package names, so `RemoteServiceLocator` (now in `rmi.client`) keeps the same box.

## Visual check still recommended

The new boxes were placed in free space at the bottom of their subsystem folders, and retargeted connectors were reset to automatic routing. Open the file in draw.io once, and use *Arrange → Layout* or drag a box if a connector crosses other shapes. No classes are drawn that do not exist in the final Java code.
