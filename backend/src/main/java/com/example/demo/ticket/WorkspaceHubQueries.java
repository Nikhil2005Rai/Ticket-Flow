package com.example.demo.ticket;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.example.demo.member.Member;
import com.example.demo.member.MemberView.MyTicket;
import com.example.demo.member.Role;
import com.example.demo.workspace.WorkspaceListItem;
import jakarta.persistence.EntityManager;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.max;

@Repository
public class WorkspaceHubQueries {

	private final EntityManager em;
	private final DSLContext db;

	WorkspaceHubQueries(EntityManager em,DSLContext db) {
		this.em= em;
		this.db = db;
	}

	public List<WorkspaceListItem> list(long userId, List<Member> joined) {
		if (joined.isEmpty()) return List.of();
		List<Long> ids = new ArrayList<>();
		List<Long> managedWorkpaces = new ArrayList<>();
		boolean hasAgentRole = false;

		for(Member member : joined) {
			long id= member.getWorkspace().getId();
			ids.add(id);
			if (member.getRole() == Role.AGENT) hasAgentRole = true;
			else managedWorkpaces.add(id);
		}

		var activity = lastActivity(ids);
		var stats = managedStats(managedWorkpaces);
		Ticket current =  hasAgentRole ? currentTicket(userId) : null;

		List<WorkspaceListItem> result = new ArrayList<>();
		for (Member member : joined) {
			var workspace = member.getWorkspace();
			long id = workspace.getId();
			MyTicket ticket = null;
			if(member.getRole() == Role.AGENT && current != null && current.workspaceId == id) {
				ticket = new MyTicket(current.id, current.title, current.status);
			}
			Stats counts = stats.get(id);
			result.add(new WorkspaceListItem(id, workspace.getName(), workspace.getSlug(),
					workspace.getDescription(), member.getRole(), member.isAvailable(),
					activity.get(id), counts == null ? Map.of() : counts.values(), ticket));
		}

		return result;
	}

	private Map<Long,Instant> lastActivity(List<Long> ids) {
		var workspace = field("workspace_id", Long.class);
		var latest = max(field("created_at", Instant.class));
		return db.select(workspace, latest).from("ticket_events")
				.where(workspace.in(ids)).groupBy(workspace).fetchMap(workspace, latest);
	}

	private record Stats(Long id, Long members, Long active, Long queue, Long overdue) {
		Map<String, Integer> values() {
			return Map.of("memberCount", members.intValue(), "activeTickets", active.intValue(),
					"queueSize", queue.intValue(), "overdue", overdue.intValue());
		}
	}

	private Map<Long, Stats> managedStats(List<Long> ids) {
		if (ids.isEmpty()) return Map.of();
		// Count each active member once, even if the workspace has no tickets.
		var rows = em.createQuery("""
				select w.id,
					(select count(m) from Member m where m.workspace = w and m.active),
					count(t), count(case when t.status = 'OPEN' then 1 end),
					count(case when t.dueAt < :now then 1 end)
				from Workspace w left join Ticket t on t.workspaceId = w.id and t.status not in ('RESOLVED','CLOSED')
				where w.id in :ids group by w.id
				""", Stats.class).setParameter("ids", ids).setParameter("now", Instant.now()).getResultList();

		Map<Long, Stats> stats = new HashMap<>();
		for (Stats row : rows) stats.put(row.id(), row);
		return stats;
	}

	private Ticket currentTicket(long userId) {
		return em.createQuery("select t from Ticket t where t.activeUserId = :userId", Ticket.class)
				.setParameter("userId", userId).getSingleResultOrNull();
	}
}
