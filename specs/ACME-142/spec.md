# ACME-142: Show tickets that have breached their SLA

**Goal:** `GET /api/tickets/overdue` lists every active ticket past its SLA deadline, most overdue first.

## API contract
- `GET /api/tickets/overdue`: no parameters, no body, always `200 OK`.
- Body: a JSON array; each element has exactly these fields:

| Field | Type | Notes |
|---|---|---|
| `id` | number | |
| `title` | string | |
| `priority` | `P1`/`P2`/`P3` | |
| `status` | `OPEN`/`IN_PROGRESS` | never RESOLVED/CLOSED |
| `assigneeName` | string or `null` | `null` if unassigned |
| `slaDeadline` | ISO-8601 UTC string | like `TicketResponse`, e.g. `2026-11-02T13:00:00Z` |
| `hoursOverdue` | number | whole hours past the deadline, rounded down |

- **Order:** `hoursOverdue` descending; ties: earlier `slaDeadline`, then lower `id`.
- **Empty:** `200` with `[]`.
- **Overdue** = OPEN or IN_PROGRESS and "now" strictly after the deadline. "Now" comes from the injected `Clock`, read once per request.

**Decisions the ticket left open (veto any):** strictly after (at exactly the deadline: not overdue); round down (59 min over is listed with `0`); the tie-break above; a new 7-field record `OverdueTicketResponse` (`TicketResponse` untouched); the breach check lives in `TicketService`, `SlaPolicy` unchanged.

## Acceptance criteria (Given / When / Then)
START = `TestClockConfig.START` (2026-11-02T09:00Z). Tickets are created at START unless stated.

1. **Active and past deadline.**
   - Given one OPEN and one IN_PROGRESS P1 ticket, when the clock is START+5h, then both are listed with `slaDeadline` START+4h and `hoursOverdue` 1.
   - Given one OPEN P1 ticket, when the clock is exactly START+4h, then the list is empty; at START+4h+1s it is listed with `hoursOverdue` 0.
2. **Resolved/closed never listed.** Given a P1 ticket moved to RESOLVED and another to CLOSED, when the clock is START+100h, then neither is listed.
3. **Targets come from `SlaPolicy`.** Given one OPEN P1, P2 and P3 ticket, when the clock is START+4h+1s, then +24h+1s, then +72h+1s, the list holds P1; then P1 and P2; then all three. No hour value is added to main code outside `SlaPolicy` (checked by grep).
4. **Most overdue first.**
   - Given OPEN tickets created as P3, P1, P2, when the clock is START+80h, then the order is P1 (76), P2 (56), P3 (8).
   - Given two P1 tickets created at START and START+10min, when the clock is START+5h30, then both show `hoursOverdue` 1, the START ticket first.
5. **Empty case.** Given nothing is overdue (empty DB, or one P1 ticket with the clock at START+1h), when I `GET /api/tickets/overdue`, then `200 OK` and `[]`.
6. **Tests.** At least one test per criterion 1-5 (rules in the new `OverdueTicketsTest`, which copies `TicketServiceTest`'s setup; route/status/JSON in `TicketControllerTest`); the 11 existing tests still pass.

## Reuse (do not duplicate)
- `SlaPolicy.deadlineFor` (`sla/SlaPolicy.java:26`): the only source of deadlines; never compute `createdAt + hours`.
- `TicketStatus.ACTIVE` (`ticket/TicketStatus.java:24`) and `TicketRepository.findByStatusInOrderByCreatedAtAsc` (`ticket/TicketRepository.java:16`): both exist, no callers yet. No new repository method.
- `Clock` already injected into `TicketService` (`:28`, `:30`): `clock.instant()`, never `Instant.now()`.
- Mirror `TicketService.list` / `toResponse`, `TicketController.list`, `TicketResponse.from`, and the existing test setups.
- New code only: `OverdueTicketResponse`, `TicketService.listOverdue()`, one `@GetMapping("/overdue")`, tests.

## Constraints from CLAUDE.md
Thin controller (one service call); service returns a DTO record and is `@Transactional(readOnly = true)`; constructor injection; time only via `Clock`; SLA hours only in `SlaPolicy`; use `TicketStatus.ACTIVE`; tests use the documented setup and reset the clock in `@BeforeEach`. Process: mirror the closest example; plan before multi-file changes, diff before applying; `./mvnw test` green after every task; no code before you approve this spec and `tasks.md`.

## Risks
1. **No JDK on this machine** (install declined): tests can't run, so criterion 6 can't be verified yet.
2. **Route clash:** `/overdue` sits beside `/{id}` (a `Long`). Spring should prefer the literal path (inferred, not run); the HTTP test proves it.
3. **First use** of `ACTIVE` and the status-list query; criteria 1 and 2 cover them.
4. **Scale:** all active tickets are loaded and filtered in Java (the deadline depends on priority, and SQL would repeat the hours). Fine at this size; no pagination.

## Out of scope
Filters, parameters, pagination, "about to breach" lists, notifications/export/UI; changing SLA targets, calendars or `SlaPolicy`; changing existing endpoints or `TicketResponse`; fixing quirks found while mapping (stale `TicketStatus` diagram, assigning CLOSED tickets, `resolvedAt` on direct close); refreshing the endpoint lists in `docs/ONBOARDING.md` and `README.md` (follow-up).
