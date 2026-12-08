package com.acme.supportdesk.sla;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.acme.supportdesk.ticket.Priority;

class SlaPolicyTest {

    private final SlaPolicy policy = new SlaPolicy();

    @Test
    void targetsMatchTheContract() {
        assertThat(policy.targetFor(Priority.P1)).isEqualTo(Duration.ofHours(4));
        assertThat(policy.targetFor(Priority.P2)).isEqualTo(Duration.ofHours(24));
        assertThat(policy.targetFor(Priority.P3)).isEqualTo(Duration.ofHours(72));
    }

    @Test
    void deadlineIsCreationPlusTarget() {
        Instant created = Instant.parse("2026-11-02T09:00:00Z");
        assertThat(policy.deadlineFor(Priority.P1, created)).isEqualTo(Instant.parse("2026-11-02T13:00:00Z"));
    }
}
