package com.acme.supportdesk.ticket.dto;

import java.time.Instant;

import com.acme.supportdesk.agent.Agent;
import com.acme.supportdesk.ticket.Priority;
import com.acme.supportdesk.ticket.Ticket;
import com.acme.supportdesk.ticket.TicketStatus;

/** What the API returns for a ticket. Entities are never serialised directly. */
public record TicketResponse(
        Long id,
        String title,
        String description,
        String customerEmail,
        Priority priority,
        TicketStatus status,
        Instant createdAt,
        Instant slaDeadline,
        Instant resolvedAt,
        Long assigneeId,
        String assigneeName) {

    public static TicketResponse from(Ticket ticket, Instant slaDeadline) {
        Agent assignee = ticket.getAssignee();
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCustomerEmail(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getCreatedAt(),
                slaDeadline,
                ticket.getResolvedAt(),
                assignee == null ? null : assignee.getId(),
                assignee == null ? null : assignee.getName());
    }
}
