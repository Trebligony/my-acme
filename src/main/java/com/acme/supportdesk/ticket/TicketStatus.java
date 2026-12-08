package com.acme.supportdesk.ticket;

import java.util.EnumSet;
import java.util.Set;

/**
 * Ticket lifecycle.
 *
 * <pre>
 *   OPEN <-> IN_PROGRESS --> RESOLVED --> CLOSED
 *     \_____________________/^   |
 *                 (reopen) <-----+
 * </pre>
 *
 * A ticket is "active" (still owed a response) while it is OPEN or IN_PROGRESS.
 */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    /** Statuses that still count against the SLA. */
    public static final Set<TicketStatus> ACTIVE = EnumSet.of(OPEN, IN_PROGRESS);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    public boolean canMoveTo(TicketStatus next) {
        return switch (this) {
            case OPEN -> next == IN_PROGRESS || next == RESOLVED || next == CLOSED;
            case IN_PROGRESS -> next == OPEN || next == RESOLVED || next == CLOSED;
            case RESOLVED -> next == OPEN || next == CLOSED;
            case CLOSED -> false;
        };
    }
}
