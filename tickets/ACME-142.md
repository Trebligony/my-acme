# ACME-142 · Show tickets that have breached their SLA

**Reporter:** Dana Ruiz (Support Lead) · **Priority:** High · **Status:** To Do

## The problem
Every morning I export all tickets to a spreadsheet and work out by hand which ones have
blown their SLA. It takes 30 minutes and I still miss some. I need the API to tell me.

## What I need
A new endpoint:

    GET /api/tickets/overdue

It returns every ticket that has **breached its SLA**, **most overdue first**. For each one I
need at least: `id`, `title`, `priority`, `status`, `assigneeName`, `slaDeadline`, and
`hoursOverdue` (whole hours past the deadline).

## Acceptance criteria
1. A ticket is overdue when it is still **active** (OPEN or IN_PROGRESS) and "now" is past
   its SLA deadline.
2. RESOLVED and CLOSED tickets are **never** in the list, however old they are.
3. SLA targets must come from the existing SLA rules. Do not hard-code hours a second time.
4. Sorted by `hoursOverdue`, largest first.
5. No overdue tickets → `200 OK` with an empty list `[]`, not an error.
6. Covered by automated tests (one per criterion above), and all existing tests stay green.

## Notes from the platform team
- Please follow the existing structure and conventions of the codebase.
- "Now" must be testable. Look at how the code already handles time.
