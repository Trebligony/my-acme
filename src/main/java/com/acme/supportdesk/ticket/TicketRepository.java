package com.acme.supportdesk.ticket;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data generates the implementation of this interface at startup.
 * Query methods are derived from their names, e.g. findByStatusIn -> WHERE status IN (...).
 */
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByStatusOrderByCreatedAtAsc(TicketStatus status);

    List<Ticket> findByStatusInOrderByCreatedAtAsc(Collection<TicketStatus> statuses);

    long countByAssigneeIdAndStatusIn(Long assigneeId, Collection<TicketStatus> statuses);
}
