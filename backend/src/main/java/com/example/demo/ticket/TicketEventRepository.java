package com.example.demo.ticket;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface TicketEventRepository extends JpaRepository<TicketEvent, Long> {

	@Modifying
	@Query("delete from TicketEvent where workspaceId = :workspaceId and ticketId = :ticketId")
	void deleteForTicket(long workspaceId, long ticketId);

	@EntityGraph(attributePaths = "actor.user")
	@Query("""
			select e from TicketEvent e where e.workspaceId = :workspaceId and e.ticketId = :ticketId
			order by e.createdAt, e.id
			""")
	Page<TicketEvent> timeline(long workspaceId, long ticketId, Pageable page);

	@Query("select e from TicketEvent e where e.workspaceId = :workspaceId and e.ticketId = :ticketId order by e.id")
	List<TicketEvent> creationOrder(long workspaceId, long ticketId);
}
