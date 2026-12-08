package com.acme.supportdesk.sla;

import java.time.Duration;
import java.time.Instant;

import org.springframework.stereotype.Component;

import com.acme.supportdesk.ticket.Priority;

/**
 * Acme's contractual response targets (see the Acme Support SLA, rev. 2026-03).
 *
 * A ticket's SLA deadline is its creation time plus the target for its priority.
 */
@Component
public class SlaPolicy {

    public Duration targetFor(Priority priority) {
        return switch (priority) {
            case P1 -> Duration.ofHours(4);
            case P2 -> Duration.ofHours(24);
            case P3 -> Duration.ofHours(72);
        };
    }

    public Instant deadlineFor(Priority priority, Instant createdAt) {
        return createdAt.plus(targetFor(priority));
    }
}
