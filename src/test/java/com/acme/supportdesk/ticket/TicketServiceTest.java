package com.acme.supportdesk.ticket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.acme.supportdesk.agent.Agent;
import com.acme.supportdesk.agent.AgentRepository;
import com.acme.supportdesk.common.BusinessRuleException;
import com.acme.supportdesk.common.NotFoundException;
import com.acme.supportdesk.support.MutableClock;
import com.acme.supportdesk.support.TestClockConfig;
import com.acme.supportdesk.ticket.dto.CreateTicketRequest;
import com.acme.supportdesk.ticket.dto.TicketResponse;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestClockConfig.class)
@Transactional   // each test runs in a transaction that is rolled back afterwards
class TicketServiceTest {

    @Autowired TicketService ticketService;
    @Autowired AgentRepository agents;
    @Autowired MutableClock clock;

    /** The clock bean is shared by every test in the run, so put it back to START each time. */
    @BeforeEach
    void resetClock() {
        clock.setInstant(TestClockConfig.START);
    }

    @Test
    void newTicketIsOpenAndStampedWithTheClock() {
        TicketResponse created = ticketService.create(request(Priority.P2));

        assertThat(created.status()).isEqualTo(TicketStatus.OPEN);
        assertThat(created.createdAt()).isEqualTo(clock.instant());
        assertThat(created.slaDeadline()).isEqualTo(clock.instant().plus(Duration.ofHours(24)));
    }

    @Test
    void resolvingRecordsWhenItWasResolved() {
        TicketResponse created = ticketService.create(request(Priority.P1));

        clock.advance(Duration.ofHours(3));
        TicketResponse resolved = ticketService.updateStatus(created.id(), TicketStatus.RESOLVED);

        assertThat(resolved.resolvedAt()).isEqualTo(created.createdAt().plus(Duration.ofHours(3)));
    }

    @Test
    void closedTicketsCannotBeReopened() {
        TicketResponse created = ticketService.create(request(Priority.P3));
        ticketService.updateStatus(created.id(), TicketStatus.CLOSED);

        assertThatThrownBy(() -> ticketService.updateStatus(created.id(), TicketStatus.OPEN))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotAssignAnInactiveAgent() {
        TicketResponse created = ticketService.create(request(Priority.P2));
        Agent onLeave = agents.save(new Agent("On Leave", "leave@acme.example", false));

        assertThatThrownBy(() -> ticketService.assign(created.id(), onLeave.getId()))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void unknownTicketIsNotFound() {
        assertThatThrownBy(() -> ticketService.get(9_999L)).isInstanceOf(NotFoundException.class);
    }

    private static CreateTicketRequest request(Priority priority) {
        return new CreateTicketRequest("Cannot log in", "Password reset email never arrives.",
                "user@customer.example", priority);
    }
}
