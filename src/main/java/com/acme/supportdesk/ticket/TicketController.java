package com.acme.supportdesk.ticket;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.acme.supportdesk.ticket.dto.AssignRequest;
import com.acme.supportdesk.ticket.dto.CreateTicketRequest;
import com.acme.supportdesk.ticket.dto.OverdueTicketResponse;
import com.acme.supportdesk.ticket.dto.StatusUpdateRequest;
import com.acme.supportdesk.ticket.dto.TicketResponse;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    /** GET /api/tickets or GET /api/tickets?status=OPEN */
    @GetMapping
    public List<TicketResponse> list(@RequestParam(required = false) TicketStatus status) {
        return ticketService.list(status);
    }

    /** GET /api/tickets/overdue */
    @GetMapping("/overdue")
    public List<OverdueTicketResponse> overdue() {
        return ticketService.listOverdue();
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable Long id) {
        return ticketService.get(id);
    }

    @PostMapping
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody CreateTicketRequest request) {
        TicketResponse created = ticketService.create(request);
        return ResponseEntity.created(URI.create("/api/tickets/" + created.id())).body(created);
    }

    @PatchMapping("/{id}/status")
    public TicketResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        return ticketService.updateStatus(id, request.status());
    }

    @PutMapping("/{id}/assignee")
    public TicketResponse assign(@PathVariable Long id, @Valid @RequestBody AssignRequest request) {
        return ticketService.assign(id, request.agentId());
    }
}
