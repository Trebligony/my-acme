package com.acme.supportdesk.common;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.acme.supportdesk.agent.Agent;
import com.acme.supportdesk.agent.AgentRepository;
import com.acme.supportdesk.ticket.Priority;
import com.acme.supportdesk.ticket.Ticket;
import com.acme.supportdesk.ticket.TicketRepository;
import com.acme.supportdesk.ticket.TicketStatus;

/**
 * Seeds the in-memory database with realistic demo data on startup.
 * Not loaded under the "test" profile, so tests start from an empty database.
 * Timestamps are relative to the injected Clock, so the data always looks "live".
 */
@Component
@Profile("!test")
public class DemoDataLoader implements CommandLineRunner {

    private final AgentRepository agents;
    private final TicketRepository tickets;
    private final Clock clock;

    public DemoDataLoader(AgentRepository agents, TicketRepository tickets, Clock clock) {
        this.agents = agents;
        this.tickets = tickets;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Agent priya = agents.save(new Agent("Priya Nair", "priya.nair@acme.example", true));
        Agent marcus = agents.save(new Agent("Marcus Webb", "marcus.webb@acme.example", true));
        Agent lena = agents.save(new Agent("Lena Fischer", "lena.fischer@acme.example", true));
        agents.save(new Agent("Tom Okafor", "tom.okafor@acme.example", false)); // on leave

        Instant now = clock.instant();

        seed("Checkout page returns 500 for EU customers", "Since this morning's deploy.",
                "ops@brightcart.example", Priority.P1, now.minus(hours(6)), TicketStatus.OPEN, priya);
        seed("SSO login loop after password reset", "Users bounce between IdP and app.",
                "it@northwind.example", Priority.P1, now.minus(hours(1)), TicketStatus.IN_PROGRESS, marcus);
        seed("CSV export missing the last row", "Happens on exports over 10k rows.",
                "finance@globex.example", Priority.P2, now.minus(hours(30)), TicketStatus.IN_PROGRESS, lena);
        seed("Webhook retries hammering our endpoint", "We get the same event 40 times.",
                "dev@initech.example", Priority.P2, now.minus(hours(10)), TicketStatus.OPEN, null);
        seed("How do I rotate my API key?", "Docs link is broken.",
                "sam@umbrella.example", Priority.P3, now.minus(hours(80)), TicketStatus.OPEN, null);
        seed("Dashboard timezone shows UTC", "Expected local time.",
                "ana@hooli.example", Priority.P3, now.minus(hours(20)), TicketStatus.OPEN, priya);
        seed("Invoices PDF has wrong VAT number", "Fixed by updating billing profile.",
                "billing@vandelay.example", Priority.P2, now.minus(hours(50)), TicketStatus.RESOLVED, marcus);
        seed("Outage: API gateway timeouts", "Resolved by provider; postmortem sent.",
                "sre@brightcart.example", Priority.P1, now.minus(hours(26)), TicketStatus.CLOSED, lena);
    }

    private void seed(String title, String description, String email, Priority priority,
                      Instant createdAt, TicketStatus status, Agent assignee) {
        Ticket ticket = new Ticket(title, description, email, priority, createdAt);
        if (assignee != null) {
            ticket.assignTo(assignee);
        }
        if (status == TicketStatus.CLOSED) {
            ticket.moveTo(TicketStatus.RESOLVED, createdAt.plus(hours(2)));
        }
        if (status != TicketStatus.OPEN) {
            ticket.moveTo(status, createdAt.plus(hours(2)));
        }
        tickets.save(ticket);
    }

    private static Duration hours(long h) {
        return Duration.ofHours(h);
    }
}
