package com.acme.supportdesk.ticket.dto;

import jakarta.validation.constraints.NotNull;

/** Body of PUT /api/tickets/{id}/assignee. */
public record AssignRequest(@NotNull Long agentId) {
}
