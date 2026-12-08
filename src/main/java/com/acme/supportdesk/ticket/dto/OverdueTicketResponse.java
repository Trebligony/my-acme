package com.acme.supportdesk.ticket.dto;

import java.time.Instant;

import com.acme.supportdesk.agent.Agent;
import com.acme.supportdesk.ticket.Priority;
import com.acme.supportdesk.ticket.Ticket;
import com.acme.supportdesk.ticket.TicketStatus;

/** One entry in the SLA-breach report (GET /api/tickets/overdue). Entities are never serialised directly. */
public record OverdueTicketResponse(
        Long id,
        String title,
        Priority priority,
        TicketStatus status,
        String assigneeName,
        Instant slaDeadline,
        long hoursOverdue) {

    public static OverdueTicketResponse from(Ticket ticket, Instant slaDeadline, long hoursOverdue) {
        Agent assignee = ticket.getAssignee();
        return new OverdueTicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getPriority(),
                ticket.getStatus(),
                assignee == null ? null : assignee.getName(),
                slaDeadline,
                hoursOverdue);
    }
}
