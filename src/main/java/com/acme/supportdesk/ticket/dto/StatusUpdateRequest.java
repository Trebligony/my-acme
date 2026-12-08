package com.acme.supportdesk.ticket.dto;

import jakarta.validation.constraints.NotNull;

import com.acme.supportdesk.ticket.TicketStatus;

/** Body of PATCH /api/tickets/{id}/status. */
public record StatusUpdateRequest(@NotNull TicketStatus status) {
}
