# ACME-142 tasks

Order matters: every task leaves the build green. After each task run `.\mvnw.cmd test`, stop if anything is red, then tick the box. Tasks touching more than one file: show the plan and the diff before applying (CLAUDE.md). `main/` = `src/main/java/com/acme/supportdesk/`, `test/` = `src/test/java/com/acme/supportdesk/`.

**Test location (your instruction):** the service-level tests live in a new `test/ticket/OverdueTicketsTest.java` that copies `TicketServiceTest`'s setup exactly, one test per criterion 1-5. The HTTP-level tests (T6, T7) stay in `TicketControllerTest`, because that class already has MockMvc and `TicketServiceTest`'s setup does not.

**JDK:** tests run on the JDK 25 bundled with PyCharm (`C:\Program Files\JetBrains\PyCharm 2026.3.0.2\jbr`), set as `JAVA_HOME` per command. The project targets Java 21 and no JDK 21 is installed.

## T0. Baseline (criterion 6)
- Run `.\mvnw.cmd test` on the untouched code. Expect 11 tests green.
- Files: none.
- [x] T0 done: 11 tests, 0 failures, BUILD SUCCESS (JDK 25 from PyCharm; Mockito self-attach warning only)

## T1. Response record (criterion 1: the fields)
- Add `OverdueTicketResponse(Long id, String title, Priority priority, TicketStatus status, String assigneeName, Instant slaDeadline, long hoursOverdue)` with a static `from(Ticket, Instant slaDeadline, long hoursOverdue)`; `assigneeName` is null when there is no assignee.
- Files: `main/ticket/dto/OverdueTicketResponse.java` (new). Mirror: `TicketResponse.java`.
- Done when: it compiles and the 11 tests are green.
- [x] T1 done: compiled 24 sources with release 21; 11 tests, 0 failures

## T2. Overdue rule (criterion 1)
- `TicketService.listOverdue()`, `@Transactional(readOnly = true)`: read `now = clock.instant()` once; load `tickets.findByStatusInOrderByCreatedAtAsc(TicketStatus.ACTIVE)`; `deadline = slaPolicy.deadlineFor(...)`; keep tickets where `now.isAfter(deadline)`; `hoursOverdue = Duration.between(deadline, now).toHours()`. No sorting yet.
- Test (new `OverdueTicketsTest`, order-independent asserts): OPEN and IN_PROGRESS both listed at START+5h with `hoursOverdue` 1; not listed at exactly START+4h; listed with 0 at +1s.
- Files: `main/ticket/TicketService.java`, `test/ticket/OverdueTicketsTest.java` (new). Mirror: `list`, `toResponse`, `TicketServiceTest`.
- [x] T2 done: `listOverdue()` + `OverdueTicketsTest` (criterion 1); 12 tests, 0 failures

## T3. Resolved and closed excluded (criterion 2)
- Test only: RESOLVED and CLOSED tickets are absent at START+100h. Sanity check, not kept: temporarily swap the ACTIVE query for `findAll()`; the test must go red; revert.
- Files: `test/ticket/OverdueTicketsTest.java`.
- [x] T3 done: criterion 2 test added; 13 tests, 0 failures. Mutation check: with the ACTIVE query swapped for `findAll()` the new test failed (and only it); reverted, 13 green

## T4. Targets come from SlaPolicy (criterion 3)
- Test only: P1, P2, P3 boundaries at +4h+1s, +24h+1s, +72h+1s. Then grep main for hour values outside `SlaPolicy` (expect nothing new; `DemoDataLoader.hours` is an existing seed helper).
- Files: `test/ticket/OverdueTicketsTest.java`.
- [x] T4 done: criterion 3 test added; 14 tests, 0 failures. Grep of main: the 4/24/72 targets exist only at `SlaPolicy.java:20-22`; other hits are the existing seed helper `DemoDataLoader.java:82` and `toHours()` at `TicketService.java:103`

## T5. Ordering (criterion 4)
- Sort in `listOverdue`: `hoursOverdue` descending, then `slaDeadline` ascending, then `id` ascending.
- One test. Both examples from the spec run on the same four tickets (P3, P2, P1 at START; P1 at START+10min), because one test shares one DB: the tie at START+5h30, then the order at START+80h.
- Files: `main/ticket/TicketService.java`, `test/ticket/OverdueTicketsTest.java`.
- [x] T5 done: sorting + criterion 4 test; 15 tests, 0 failures

## T6. Endpoint and empty case (criterion 5)
- Add `@GetMapping("/overdue")` that returns `ticketService.listOverdue()`, nothing else.
- Tests: service level in `OverdueTicketsTest` (nothing overdue gives an empty list); HTTP level in `TicketControllerTest` (nothing overdue gives `200` and `[]`).
- Files: `main/ticket/TicketController.java`, `test/ticket/OverdueTicketsTest.java`, `test/ticket/TicketControllerTest.java`. Mirror: `TicketController.list`.
- [x] T6 done: `GET /api/tickets/overdue` added; criterion 5 tested at service level (`OverdueTicketsTest`) and HTTP level (`TicketControllerTest`, 200 and `[]`); 17 tests, 0 failures

## T7. HTTP contract (criteria 1 and 4 over HTTP)
- Test: POST a P1 ticket, advance the clock 5h, GET `/api/tickets/overdue`: one element with exactly the 7 fields, `hoursOverdue` 1, `slaDeadline` `2026-11-02T13:00:00Z`, `assigneeName` null. This also proves `/overdue` is not swallowed by `/{id}`.
- Files: `test/ticket/TicketControllerTest.java`.
- [x] T7 done: HTTP contract test added (exactly 7 fields, `hoursOverdue` 1, `slaDeadline` `2026-11-02T13:00:00Z`, `assigneeName` null); 18 tests, 0 failures

## T8. Final verification (all criteria)
- Full `.\mvnw.cmd test`: the 11 existing tests plus the new ones, all green.
- Fresh `.\mvnw.cmd spring-boot:run`, then GET `/api/tickets/overdue`. Right after start, exactly 3 tickets in this order: "How do I rotate my API key?" (8h, unassigned), "CSV export missing the last row" (6h, Lena Fischer), "Checkout page returns 500 for EU customers" (2h, Priya Nair). The RESOLVED and CLOSED seed tickets are absent.
- Walk criteria 1-6 and report each as met or not, naming the test that proves it.
- Files: none.
- [x] T8 done: 18 tests (11 existing + 7 new), 0 failures. Live run on fresh start: `GET /api/tickets/overdue` gave 200 `application/json` with exactly the 3 expected tickets in order (8h unassigned, 6h Lena Fischer, 2h Priya Nair); seed tickets 7 (RESOLVED) and 8 (CLOSED) absent. Grep: the only hour values in main are `SlaPolicy.java:20-22` and the existing seed helper `DemoDataLoader.java:82`. Existing files changed additively only (+30/-0, +7/-0, +29/-0).

## Criteria walk

| # | Met | Proved by |
|---|---|---|
| 1 | yes | `OverdueTicketsTest.activeTicketsPastTheirDeadlineAreListed`; `TicketControllerTest.overdueListsABreachedTicketWithExactlyTheSevenFields` |
| 2 | yes | `OverdueTicketsTest.resolvedAndClosedTicketsAreNeverListed` (mutation-checked in T3); live run |
| 3 | yes | `OverdueTicketsTest.deadlinesComeFromTheSlaPolicy`; grep above |
| 4 | yes | `OverdueTicketsTest.mostOverdueComesFirst`; live run order |
| 5 | yes | `OverdueTicketsTest.nothingOverdueGivesAnEmptyList`; `TicketControllerTest.overdueReturns200WithAnEmptyListWhenNothingIsOverdue` |
| 6 | yes | 5 tests for criteria 1-5 in `OverdueTicketsTest` (+2 HTTP tests); all 11 existing tests still green |
