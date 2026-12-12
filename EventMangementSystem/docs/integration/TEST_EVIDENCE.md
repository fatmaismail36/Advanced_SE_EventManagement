# Test evidence (final build)

All results below come from ONE clean build of the final working tree (193 source files, 83 test files, javac 24.0.2, 0 errors), run on 2026-12-12 against the local `EventManagementDB_Test` database with a fresh random `QR_SIGNING_KEY` / `EMS_GATEWAY_SECRET` per run. Exit code 0 means the test finished without a failed check (the tests call `System.exit(1)` or throw on the first failure).

## Summary

| Group | Suites | Passed | Failed |
|---|---|---|---|
| Headless unit and integration | 64 | 64 | 0 |
| GUI and end-to-end (display, `-Dgui.silent=true`) | 10 | 10 | 0 |
| Two-phase restart tests (write JVM → verify JVM) | 5 | 5 | 0 |
| Separate-JVM RMI (RMITestServer + RMITestClient) | 1 | 1 | 0 |
| Manual (console credentials): EventManagementClientTest | 1 | not run | — |

## GUI and end-to-end suites

| Test | Exit | Result |
|---|---|---|
| BookingAppTest | 0 | Result: 25 passed, 0 failed |
| WaitingInventoryPanelTest | 0 | Result: 29 passed, 0 failed |
| MyTicketsPanelTest | 0 | Result: 13 passed, 0 failed |
| BookingHistoryPanelTest | 0 | Result: 16 passed, 0 failed |
| GuiPermissionTest | 0 | Result: 14 passed, 0 failed |
| BookingGuiTest | 0 | Result: 25 passed, 0 failed |
| RawanGuiTest | 0 | Result: 30 passed, 0 failed |
| TicketBookingPanelTest | 0 | Result: 27 passed, 0 failed |
| MainFrameIntegrationTest | 0 | Result: 19 passed, 0 failed |
| CoreWorkflowRmiTest | 0 | Result: 37 passed, 0 failed |

## Headless suites

| Test | Exit | Checks counted (PASS lines) | Last line |
|---|---|---|---|
| AdminTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| AttendanceDashboardServiceTest | 0 | 24 | Result: 24 passed, 0 failed |
| AttendeeTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| AuditLogServiceTest | 0 | — | === Retrieve Scan Result === |
| AuthorizationServiceTest | 0 | 49 | ALL AUTHORIZATION TESTS PASSED. |
| BookingHistoryServiceTest | 0 | — | Failed Booking Status: FAILED |
| BookingManagerTest | 0 | — | Total Event Bookings: 2 |
| BookingPersistenceRestartTest | 0 | 37 | === RESULT: 37 passed, 0 failed === |
| BookingTest | 0 | — | Failed Booking Status: FAILED |
| CancellationManagerTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| CatalogZoneIntegrationTest | 0 | 23 | === RESULT: 23 passed, 0 failed === |
| CheckInDTOTest | 0 | 8 | ALL DTO TESTS PASSED! |
| CheckInDetectionIntegrationTest | 0 | 14 | ALL CHECK-IN DETECTION TESTS PASSED. |
| CheckInMongoDBTest | 0 | 12 | Tests passed: 12/12 |
| CheckInRecordTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| CheckInRmiTransportTest | 0 | 8 | Tests passed: 8/8 |
| DuplicateScanHandlerTest | 0 | 19 | ALL DUPLICATE SCAN HANDLER TESTS PASSED. |
| EntranceStaffManagerTest | 0 | 20 | Result: 20 passed, 0 failed |
| EntranceStaffTest | 0 | 10 | Result: 10 passed, 0 failed |
| EventBookingIntegrationTest | 0 | 28 | === RESULT: 28 passed, 0 failed === |
| EventCatalogTest | 0 | 23 | Result: 23 passed, 0 failed |
| EventManagementServerTest | 0 | 35 | ALL EVENT MANAGEMENT SERVER TESTS PASSED. |
| EventManagerTest | 0 | 45 | Result: 45 passed, 0 failed |
| EventObserverTest | 0 | 6 | Result: 6 passed, 0 failed |
| EventOrganizerTest | 0 | 15 | Result: 15 passed, 0 failed |
| EventReportGeneratorTest | 0 | 27 | Result: 27 passed, 0 failed |
| EventSubjectTest | 0 | 6 | Result: 6 passed, 0 failed |
| EventTest | 0 | 25 | Result: 25 passed, 0 failed |
| EventZoneTest | 0 | 18 | Result: 18 passed, 0 failed |
| GroupInvitationTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| GroupInvitationWorkflowTest | 0 | 45 | === RESULT: 45 passed, 0 failed === |
| HighFrequencyScanHandlerTest | 0 | 25 | ALL HIGH FREQUENCY SCAN HANDLER TESTS PASSED. |
| KeyValuePairTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| MapReplacementRegressionTest | 0 | 26 | RESULT: 26 passed, 0 failed |
| NotificationIntegrationTest | 0 | 29 | === RESULT: 29 passed, 0 failed === |
| NotificationServiceTest | 0 | 29 | Result: 29 passed, 0 failed |
| OfflinePersistenceTest | 0 | 15 | Tests passed: 15/15 |
| OfflineSyncRegressionTest | 0 | 16 | Tests passed: 16/16 |
| OfflineSynchronizationTest | 0 | 35 | Tests passed: 35/35 |
| QrContractTest | 0 | 9 | Result: 9 passed, 0 failed |
| ReconciliationOutcomeTest | 0 | 19 | Tests passed: 19/19 |
| RejectedScanHandlerTest | 0 | 15 | ALL REJECTED SCAN HANDLER TESTS PASSED. |
| RemoteServiceLocatorTest | 0 | 27 | ALL REMOTE SERVICE LOCATOR TESTS PASSED. |
| ReportIntegrationTest | 0 | 37 | === RESULT: 37 passed, 0 failed === |
| ResourceAllocatorTest | 0 | 45 | Result: 45 passed, 0 failed |
| RolePermissionManagerTest | 0 | 25 | ALL ROLE PERMISSION TESTS PASSED. |
| SeatReservationManagerTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| SecurityIntegrationTest | 0 | 45 | Result: 45 passed, 0 failed |
| StaffShiftSchedulerTest | 0 | 34 | Result: 34 passed, 0 failed |
| StaffShiftTest | 0 | 26 | Result: 26 passed, 0 failed |
| SuspiciousActivityDetectorTest | 0 | 36 | ALL SUSPICIOUS ACTIVITY DETECTOR TESTS PASSED. |
| SuspiciousScanHandlerTest | 0 | 12 | ALL HANDLER FOUNDATION TESTS PASSED. |
| SystemHealthMonitorTest | 0 | 45 | ALL SYSTEM HEALTH MONITOR TESTS PASSED. |
| TicketInventoryManagerTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| TicketIssuerTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| TicketTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| TicketTypeTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| TicketValidatorTest | 0 | 9 | ALL TICKET VALIDATOR PHASE 1 TESTS PASSED! |
| UserAccountManagerTest | 0 | — | Total accounts: 1 |
| UserTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| WaitingListManagerTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| WaitingListOfferTest | 0 | — | (prints its own checks; exit code 0 = all passed) |
| ZoneAccessManagerTest | 0 | 29 | Result: 29 passed, 0 failed |
| eventmangementsystem.model.BookingItemTest | 0 | — | Subtotal: 1500.0 |

## Two-phase restart tests (Nany)

Phase 1 = copy of the test with `VERIFY_ONLY = false` (writes), phase 2 = the unchanged test (verifies) in a NEW JVM. Their own `nany_test_*` collections in the local test database were cleared first (seeds are one-time by design).

```
MongoPersistenceTest | write JVM exit=0 passes=14 WRITE PHASE COMPLETE. Set VERIFY_ONLY=true and run again. | verify JVM exit=0 passes=8 PERSISTENCE VERIFICATION COMPLETE.
AdminProvisioningTest | write JVM exit=0 passes=10 ADMIN WRITE PHASE COMPLETE. | verify JVM exit=0 passes=9 ADMIN PERSISTENCE VERIFICATION COMPLETE.
RolePermissionPersistenceTest | write JVM exit=0 passes=8 WRITE PHASE COMPLETE. | verify JVM exit=0 passes=10 ROLE PERSISTENCE VERIFICATION COMPLETE.
SuspiciousActivityMongoTest | write JVM exit=0 passes=7 MONGODB WRITE TEST PASSED. | verify JVM exit=0 passes=10 ALL MONGODB PERSISTENCE TESTS PASSED.
SystemHealthMongoTest | write JVM exit=0 passes=9 MONGODB HEALTH WRITE TEST PASSED. | verify JVM exit=0 passes=7 ALL MONGODB HEALTH TESTS PASSED.
```

## Separate-JVM RMI

```
PASS: Connected to remote registry
PASS: Remote payment stub retrieved
PASS: Remote method executed successfully
SEPARATE JVM RMI TEST PASSED.
```

## Core workflows over real RMI (CoreWorkflowRmiTest, full output of the checks)

```
PASS  all five roles signed in over RMI
===== 1. organizer: event, ticket type, publish =====
PASS  event created by the organizer (server)
PASS  ticket type configured
PASS  event published
      refused: Permission denied: this needs MANAGE_EVENTS for event EVT-DC6E8519 (only its organizer or a super admin).
PASS  another user cannot change this event
===== 2. attendee: book, pay, ticket, QR =====
      refused: You can only do this for your own account.
PASS  attendee cannot book in someone else's name
PASS  booking held (PENDING)
PASS  checkout + payment through PaymentService -> PAYMENT_SUCCESSFUL
PASS  booking CONFIRMED by the server after the verified payment
PASS  ticket issued by the server
PASS  signed QR payload for the owner
      refused: Ticket not found or it is not yours.
PASS  another attendee cannot get this ticket's QR
      refused: Permission denied: this needs VIEW_EVENT_REPORTS for event EVT-DC6E8519 (only its organizer or a super admin).
PASS  another attendee cannot read this booking
PASS  second booking paid
PASS  cancel paid booking
PASS  refund requested from the payment processor -> REFUND_COMPLETED
PASS  cancelled booking's ticket revoked
===== 3. staff check-in -> CoR -> MongoDB -> admin =====
PASS  staff registered on the event
PASS  shift assigned
PASS  gate assigned
PASS  staff accepts own shift
PASS  attendee cannot scan tickets
PASS  staff cannot scan in another person's name
      first scan: valid=true status=CONFIRMED reason=null
PASS  QR from TicketIssuer accepted by TicketValidator (shared key) -> CHECKED IN
PASS  repeat scan 1 rejected (TICKET_ALREADY_CHECKED_IN)
PASS  repeat scan 2 rejected (TICKET_ALREADY_CHECKED_IN)
PASS  repeat scan 3 rejected (TICKET_ALREADY_CHECKED_IN)
PASS  tampered QR rejected
PASS  admin: 4 scans of the ticket in the audit log (RMI)
      findings for the ticket: [DUPLICATE_SCAN, REPEATED_REJECTION, DUPLICATE_SCAN, DUPLICATE_SCAN]
PASS  Chain of Responsibility produced findings for the ticket
PASS  RejectedScanHandler ran (3 rejections)
PASS  DuplicateScanHandler ran (repeated QR)
PASS  attendee cannot read the audit findings
      audit_logs documents for the ticket in MongoDB: 8
PASS  scans and findings persisted in MongoDB (audit_logs)
PASS  check-in counted by the attendance dashboard
===== admin GUI: Nany's AuditInvestigationPanel in MainFrame =====
PASS  admin signed in to MainFrame
PASS  findings for the ticket shown in the admin GUI
Result: 37 passed, 0 failed
```

## One window (MainFrameIntegrationTest)

```
===== attendee signs in =====
PASS  before sign-in: screens are standalone windows
PASS  signed in through Nany's login (RMI)
PASS  teammates' screens now open inside MainFrame
PASS  event operations context connected to the server with this session
PASS  attendee home = Andro's BookingApp inside MainFrame
PASS  its Close button is hidden (sign out is in the sidebar)
PASS  attendee ID box shows the signed-in user (not typed)
PASS  organizer and finance buttons hidden for an attendee
      server said: Permission denied: this needs MANAGE_EVENTS.
PASS  server refuses an organizer action for the attendee
PASS  sign out -> login page, screens disconnected
PASS  previous user's screen removed
===== super admin signs in =====
PASS  admin signed in
PASS  Event Operations and Payments buttons visible
PASS  Rawan's menu inside MainFrame
PASS  menu button opens Event Management in the same page
PASS  Back returns to the menu in the same page
PASS  Fatma's EVENTIFY screens inside MainFrame
PASS  EVENTIFY dashboard reads real data over RMI (no error)
PASS  admin sign out
Result: 19 passed, 0 failed
```

## QR contract (bug I12)

Before the fix (same test, old TicketValidator): `FAIL every issued QR is readable by the validator (115/500)`. After:

```
signatures using URL-safe characters: 368 of 500
PASS  every issued QR is readable by the validator (500/500)
PASS  the sample really contained URL-safe signatures
PASS  format is ticketId.signature
PASS  no padding in the signature
PASS  missing signature rejected
PASS  no separator rejected
PASS  extra part rejected
PASS  non-Base64 signature rejected
PASS  standard Base64 still accepted
Result: 9 passed, 0 failed
```

