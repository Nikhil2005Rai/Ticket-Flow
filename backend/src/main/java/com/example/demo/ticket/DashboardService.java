package com.example.demo.ticket;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.example.demo.common.WorkspaceAccess;
import com.example.demo.member.Role;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class DashboardService {

	@JsonInclude(JsonInclude.Include.NON_NULL)
	record Dashboard(Map<String,Long> byStatus, long overdue, Map<String, Long> byPriorityOpenAndActive,
			Long queueSize, Agents agents) {}
	record Agents(Long available, Long busy, Long total) {}
	private record StatusCount(String status, Long total, Long overdue) {}
	private record PriorityCount(String priority, Long total) {}

	private static final List<String> STATUSES = List.of(
			"OPEN", "ASSIGNED", "ACCEPTED", "IN_PROGRESS", "ON_HOLD", "RESOLVED", "CLOSED");
	private static final List<String> PRIORITIES = List.of("CRITICAL", "HIGH", "MEDIUM", "LOW");

	private final EntityManager em;
	private final WorkspaceAccess access;

	DashboardService(EntityManager em, WorkspaceAccess access) {
		this.em =  em;
		this.access = access;
	}

	@Transactional(readOnly = true)
	Dashboard get(long workspaceId) {
		var caller= access.require(workspaceId);
		boolean isAgent = caller.role() == Role.AGENT;
		Long agentId = isAgent ? caller.memberId() : null;

		var counts = em.createQuery("""
				select t.status, count(t),
					count(case when t.dueAt < :now and t.status not in ('RESOLVED','CLOSED') then 1 end)
				from Ticket t where t.workspaceId = :id and (:agentId is null or t.assignee.id = :agentId)
				group by t.status
				""", StatusCount.class)
				.setParameter("id", workspaceId).setParameter("agentId", agentId)
				.setParameter("now", Instant.now()).getResultList();

		// group by me zero wale status nahi aate, pehle sabko 0 rakh lo
		var statuses =  emptyCounts(STATUSES);
		long overdue = 0;
		for(StatusCount row : counts) {
			statuses.put(row.status(),row.total());
			overdue += row.overdue();
		}

		if (isAgent) {
			return new Dashboard(statuses, overdue, null, null, null);
		}

		return new Dashboard(statuses, overdue, priorities(workspaceId), statuses.get("OPEN"), agents(workspaceId));
	}

	private Map<String, Long> emptyCounts(List<String> labels) {
		Map<String, Long> counts = new LinkedHashMap<>();
		for (String label : labels) {
			counts.put(label,0L);
		}
		return counts;
	}

	private Map<String, Long> priorities(long workspaceId) {
		var priortyCounts = emptyCounts(PRIORITIES);
		var counts = em.createQuery("""
				select t.priority, count(t) from Ticket t
				where t.workspaceId = :id and t.status not in ('RESOLVED','CLOSED') group by t.priority
				""", PriorityCount.class).setParameter("id", workspaceId).getResultList();
		for (var row : counts) priortyCounts.put(row.priority(), row.total());
		return priortyCounts;
	}

	private Agents agents(long workspaceId) {
		return em.createQuery("""
				select count(case when m.available and t.id is null then 1 end), count(t), count(m)
				from Member m left join Ticket t on t.activeUserId = m.user.id
				where m.workspace.id = :id and m.active and m.role = AGENT
				""", Agents.class)
				.setParameter("id", workspaceId).getSingleResult();
	}
}
