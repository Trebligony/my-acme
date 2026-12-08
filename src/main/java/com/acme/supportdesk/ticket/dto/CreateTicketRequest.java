package com.acme.supportdesk.ticket.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.acme.supportdesk.ticket.Priority;

/** Body of POST /api/tickets. Validated before the controller method runs. */
public record CreateTicketRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 4000) String description,
        @NotBlank @Email String customerEmail,
        @NotNull Priority priority) {
}
