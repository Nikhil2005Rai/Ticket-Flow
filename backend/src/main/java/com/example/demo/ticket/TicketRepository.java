package com.example.demo.ticket;

import java.time.Instant;
import java.util.Optional;

import com.example.demo.common.ApiException;
import com.example.demo.common.MemberContext;
import com.example.demo.member.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.http.HttpStatus;

interface TicketRepository extends JpaRepository<Ticket, Long> {

	// Spring binds each #filter property from the request and uses this query for both the page and its count.
	@EntityGraph(attributePaths = {"category", "assignee.user"})
	@Query("""
			select t from Ticket t
			where t.workspaceId = :workspaceId
			and (:agentId is null or t.assignee.id = :agentId)
			and (:#{#filter.view} <> 'queue' or t.status = 'OPEN')
			and (:#{#filter.status.isEmpty()} = true or t.status in :#{#filter.status})
			and (:#{#filter.priority.isEmpty()} = true or t.priority in :#{#filter.priority})
			and (:#{#filter.categoryId.isEmpty()} = true or t.category.id in :#{#filter.categoryId})
			and (:#{#filter.assignedMemberId} is null or t.assignee.id = :#{#filter.assignedMemberId})
			and (:#{#filter.createdFrom} is null or t.createdAt >= :#{#filter.createdFrom})
			and (:#{#filter.createdTo} is null or t.createdAt < :#{#filter.createdTo})
			and (:#{#filter.overdue} is null or :#{#filter.overdue} =
				case when t.dueAt < :now and t.status not in ('RESOLVED','CLOSED') then true else false end)
			and (:#{#filter.q} is null or t.id = :searchId or locate(:#{#filter.q}, t.title) > 0
				or locate(:#{#filter.q}, t.customerName) > 0 or locate(:#{#filter.q}, t.customerEmail) > 0)
			""")
	Page<Ticket> search(long workspaceId, Long agentId, TicketFilter filter, Long searchId, Instant now, Pageable page);

	String VISIBLE = """
			select t from Ticket t where t.workspaceId = :workspaceId and t.id = :id
			and (:agentId is null or t.assignee.id = :agentId)
			""";

	@Query(VISIBLE)
	Optional<Ticket> findVisible(long workspaceId, long id, Long agentId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query(VISIBLE)
	Optional<Ticket> lockVisible(long workspaceId, long id, Long agentId);

	default Ticket require(MemberContext caller, long id, boolean lock) {
		// agent ke liye id pata hona kaafi nahi, ticket usi ko assigned hona chahiye
		Long agentId = caller.role() == Role.AGENT ? caller.memberId() : null;
		var ticket = lock ? lockVisible(caller.workspaceId(), id, agentId) : findVisible(caller.workspaceId(), id, agentId);
		return ticket.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Ticket not found."));
	}
}
