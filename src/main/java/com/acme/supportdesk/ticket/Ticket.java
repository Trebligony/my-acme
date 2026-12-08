package com.acme.supportdesk.ticket;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import com.acme.supportdesk.agent.Agent;
import com.acme.supportdesk.common.BusinessRuleException;

/** A customer support request. Persisted to the TICKET table by JPA/Hibernate. */
@Entity
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(nullable = false)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.OPEN;

    @Column(nullable = false)
    private Instant createdAt;

    /** Set when the ticket moves to RESOLVED; cleared if it is reopened. */
    private Instant resolvedAt;

    /** Null until someone is assigned. */
    @ManyToOne
    private Agent assignee;

    protected Ticket() {
        // required by JPA
    }

    public Ticket(String title, String description, String customerEmail, Priority priority, Instant createdAt) {
        this.title = title;
        this.description = description;
        this.customerEmail = customerEmail;
        this.priority = priority;
        this.createdAt = createdAt;
    }

    /** Moves the ticket through its lifecycle, enforcing TicketStatus.canMoveTo. */
    public void moveTo(TicketStatus next, Instant now) {
        if (!status.canMoveTo(next)) {
            throw new BusinessRuleException("Ticket " + id + " cannot move from " + status + " to " + next);
        }
        this.status = next;
        if (next == TicketStatus.RESOLVED) {
            this.resolvedAt = now;
        } else if (next == TicketStatus.OPEN) {
            this.resolvedAt = null;   // reopened
        }
    }

    public void assignTo(Agent agent) {
        this.assignee = agent;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public Priority getPriority() {
        return priority;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public Agent getAssignee() {
        return assignee;
    }
}
