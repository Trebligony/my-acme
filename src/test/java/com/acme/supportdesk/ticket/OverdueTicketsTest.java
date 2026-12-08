package com.acme.supportdesk.ticket;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.acme.supportdesk.agent.Agent;
import com.acme.supportdesk.agent.AgentRepository;
import com.acme.supportdesk.support.MutableClock;
import com.acme.supportdesk.support.TestClockConfig;
import com.acme.supportdesk.ticket.dto.CreateTicketRequest;
import com.acme.supportdesk.ticket.dto.OverdueTicketResponse;
import com.acme.supportdesk.ticket.dto.TicketResponse;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestClockConfig.class)
@Transactional   // each test runs in a transaction that is rolled back afterwards
class OverdueTicketsTest {

    @Autowired TicketService ticketService;
    @Autowired AgentRepository agents;
    @Autowired MutableClock clock;

    /** The clock bean is shared by every test in the run, so put it back to START each time. */
    @BeforeEach
    void resetClock() {
        clock.setInstant(TestClockConfig.START);
    }

    /** Criterion 1: an OPEN or IN_PROGRESS ticket is overdue once "now" is strictly past its deadline. */
    @Test
    void activeTicketsPastTheirDeadlineAreListed() {
        TicketResponse open = ticketService.create(request(Priority.P1));
        TicketResponse inProgress = ticketService.create(request(Priority.P1));
        ticketService.updateStatus(inProgress.id(), TicketStatus.IN_PROGRESS);
        Agent priya = agents.save(new Agent("Priya Nair", "priya.nair@acme.example", true));
        ticketService.assign(inProgress.id(), priya.getId());

        // Exactly at the deadline is not overdue yet; one second later it is, with 0 whole hours.
        clock.setInstant(TestClockConfig.START.plus(Duration.ofHours(4)));
        assertThat(ticketService.listOverdue()).isEmpty();
        clock.advance(Duration.ofSeconds(1));
        assertThat(ticketService.listOverdue())
                .extracting(OverdueTicketResponse::hoursOverdue)
                .containsExactlyInAnyOrder(0L, 0L);

        clock.setInstant(TestClockConfig.START.plus(Duration.ofHours(5)));
        List<OverdueTicketResponse> overdue = ticketService.listOverdue();

        assertThat(overdue).extracting(OverdueTicketResponse::id)
                .containsExactlyInAnyOrder(open.id(), inProgress.id());
        assertThat(overdue).extracting(OverdueTicketResponse::status)
                .containsExactlyInAnyOrder(TicketStatus.OPEN, TicketStatus.IN_PROGRESS);
        assertThat(overdue).extracting(OverdueTicketResponse::assigneeName)
                .containsExactlyInAnyOrder(null, "Priya Nair");
        assertThat(overdue).allSatisfy(ticket -> {
            assertThat(ticket.slaDeadline()).isEqualTo(TestClockConfig.START.plus(Duration.ofHours(4)));
            assertThat(ticket.hoursOverdue()).isEqualTo(1);
        });
    }

    /** Criterion 2: RESOLVED and CLOSED tickets are never listed, however old they are. */
    @Test
    void resolvedAndClosedTicketsAreNeverListed() {
        TicketResponse resolved = ticketService.create(request(Priority.P1));
        ticketService.updateStatus(resolved.id(), TicketStatus.RESOLVED);
        TicketResponse closed = ticketService.create(request(Priority.P1));
        ticketService.updateStatus(closed.id(), TicketStatus.CLOSED);
        TicketResponse open = ticketService.create(request(Priority.P1));   // control: the list is not just empty

        clock.setInstant(TestClockConfig.START.plus(Duration.ofHours(100)));

        assertThat(ticketService.listOverdue()).extracting(OverdueTicketResponse::id)
                .containsExactly(open.id());
    }

    /** Criterion 3: each priority becomes overdue exactly when its SlaPolicy target (4h, 24h, 72h) has passed. */
    @Test
    void deadlinesComeFromTheSlaPolicy() {
        ticketService.create(request(Priority.P1));
        ticketService.create(request(Priority.P2));
        ticketService.create(request(Priority.P3));

        clock.setInstant(TestClockConfig.START.plus(Duration.ofHours(4)).plusSeconds(1));
        assertThat(overduePriorities()).containsExactly(Priority.P1);

        clock.setInstant(TestClockConfig.START.plus(Duration.ofHours(24)).plusSeconds(1));
        assertThat(overduePriorities()).containsExactlyInAnyOrder(Priority.P1, Priority.P2);

        clock.setInstant(TestClockConfig.START.plus(Duration.ofHours(72)).plusSeconds(1));
        assertThat(overduePriorities()).containsExactlyInAnyOrder(Priority.P1, Priority.P2, Priority.P3);
    }

    /** Criterion 4: largest hoursOverdue first; ties go to the earlier deadline. */
    @Test
    void mostOverdueComesFirst() {
        TicketResponse p3 = ticketService.create(request(Priority.P3));
        TicketResponse p1 = ticketService.create(request(Priority.P1));
        TicketResponse p2 = ticketService.create(request(Priority.P2));
        clock.advance(Duration.ofMinutes(10));
        TicketResponse laterP1 = ticketService.create(request(Priority.P1));

        // Tie: both P1 tickets are 1 whole hour overdue, so the earlier deadline (created at START) comes first.
        clock.setInstant(TestClockConfig.START.plus(Duration.ofHours(5)).plus(Duration.ofMinutes(30)));
        assertThat(ticketService.listOverdue()).extracting(OverdueTicketResponse::id)
                .containsExactly(p1.id(), laterP1.id());
        assertThat(ticketService.listOverdue()).extracting(OverdueTicketResponse::hoursOverdue)
                .containsExactly(1L, 1L);

        // Order: P1 is 76h overdue, the later P1 75h, P2 56h, P3 8h.
        clock.setInstant(TestClockConfig.START.plus(Duration.ofHours(80)));
        List<OverdueTicketResponse> overdue = ticketService.listOverdue();
        assertThat(overdue).extracting(OverdueTicketResponse::id)
                .containsExactly(p1.id(), laterP1.id(), p2.id(), p3.id());
        assertThat(overdue).extracting(OverdueTicketResponse::hoursOverdue)
                .containsExactly(76L, 75L, 56L, 8L);
    }

    /** Criterion 5: nothing overdue gives an empty list, not an error. */
    @Test
    void nothingOverdueGivesAnEmptyList() {
        assertThat(ticketService.listOverdue()).isEmpty();

        ticketService.create(request(Priority.P1));
        clock.setInstant(TestClockConfig.START.plus(Duration.ofHours(1)));

        assertThat(ticketService.listOverdue()).isEmpty();
    }

    private List<Priority> overduePriorities() {
        return ticketService.listOverdue().stream().map(OverdueTicketResponse::priority).toList();
    }

    private static CreateTicketRequest request(Priority priority) {
        return new CreateTicketRequest("Cannot log in", "Password reset email never arrives.",
                "user@customer.example", priority);
    }
}
