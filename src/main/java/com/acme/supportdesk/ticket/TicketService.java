package com.acme.supportdesk.ticket;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acme.supportdesk.agent.Agent;
import com.acme.supportdesk.agent.AgentRepository;
import com.acme.supportdesk.common.BusinessRuleException;
import com.acme.supportdesk.common.NotFoundException;
import com.acme.supportdesk.sla.SlaPolicy;
import com.acme.supportdesk.ticket.dto.CreateTicketRequest;
import com.acme.supportdesk.ticket.dto.OverdueTicketResponse;
import com.acme.supportdesk.ticket.dto.TicketResponse;

/**
 * Business logic for tickets. Controllers stay thin and call into here;
 * this class returns DTOs so entities never leak out of the service layer.
 */
@Service
@Transactional
public class TicketService {

    /** Largest whole-hours overdue first; ties go to the earlier deadline, then the lower id. */
    private static final Comparator<OverdueTicketResponse> MOST_OVERDUE_FIRST =
            Comparator.comparingLong(OverdueTicketResponse::hoursOverdue).reversed()
                    .thenComparing(OverdueTicketResponse::slaDeadline)
                    .thenComparing(OverdueTicketResponse::id);

    private final TicketRepository tickets;
    private final AgentRepository agents;
    private final SlaPolicy slaPolicy;
    private final Clock clock;

    public TicketService(TicketRepository tickets, AgentRepository agents, SlaPolicy slaPolicy, Clock clock) {
        this.tickets = tickets;
        this.agents = agents;
        this.slaPolicy = slaPolicy;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> list(TicketStatus status) {
        List<Ticket> found = (status == null)
                ? tickets.findAll()
                : tickets.findByStatusOrderByCreatedAtAsc(status);
        return found.stream().map(this::toResponse).toList();
    }

    /** Active tickets whose SLA deadline has passed, most overdue first. */
    @Transactional(readOnly = true)
    public List<OverdueTicketResponse> listOverdue() {
        Instant now = clock.instant();
        return tickets.findByStatusInOrderByCreatedAtAsc(TicketStatus.ACTIVE).stream()
                .filter(ticket -> now.isAfter(deadlineOf(ticket)))
                .map(ticket -> toOverdueResponse(ticket, now))
                .sorted(MOST_OVERDUE_FIRST)
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketResponse get(Long id) {
        return toResponse(load(id));
    }

    public TicketResponse create(CreateTicketRequest request) {
        Ticket ticket = new Ticket(
                request.title(),
                request.description(),
                request.customerEmail(),
                request.priority(),
                clock.instant());
        return toResponse(tickets.save(ticket));
    }

    public TicketResponse updateStatus(Long id, TicketStatus next) {
        Ticket ticket = load(id);
        ticket.moveTo(next, clock.instant());
        return toResponse(ticket);
    }

    public TicketResponse assign(Long id, Long agentId) {
        Ticket ticket = load(id);
        Agent agent = agents.findById(agentId).orElseThrow(() -> new NotFoundException("Agent", agentId));
        if (!agent.isActive()) {
            throw new BusinessRuleException("Agent " + agentId + " is inactive and cannot take tickets");
        }
        ticket.assignTo(agent);
        return toResponse(ticket);
    }

    private Ticket load(Long id) {
        return tickets.findById(id).orElseThrow(() -> new NotFoundException("Ticket", id));
    }

    private TicketResponse toResponse(Ticket ticket) {
        return TicketResponse.from(ticket, slaPolicy.deadlineFor(ticket.getPriority(), ticket.getCreatedAt()));
    }

    private Instant deadlineOf(Ticket ticket) {
        return slaPolicy.deadlineFor(ticket.getPriority(), ticket.getCreatedAt());
    }

    private OverdueTicketResponse toOverdueResponse(Ticket ticket, Instant now) {
        Instant deadline = deadlineOf(ticket);
        return OverdueTicketResponse.from(ticket, deadline, Duration.between(deadline, now).toHours());
    }
}
