package com.example.demo.ticket;

import java.util.Map;

import org.springframework.http.HttpStatus;
import static org.springframework.http.HttpStatus.CONFLICT;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.common.ApiException;
import com.example.demo.common.WorkspaceAccess;
import com.example.demo.member.Member;
import com.example.demo.member.MemberRepository;
import com.example.demo.member.Role;

@Service
class AssignmentService {

	private final MemberRepository members;
	private final TicketEvents events;
	private final WorkspaceAccess access;
	private final AgentQueries agents;
	private final TicketRepository tickets;

	AssignmentService(MemberRepository members, WorkspaceAccess access, AgentQueries agents,
			TicketRepository tickets, TicketEvents events) {
		this.members = members;
		this.events = events;
		this.access = access;
		this.agents = agents;
		this.tickets = tickets;
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	TicketView.Detail apply(long workspaceId, long id, String action, Long memberId, String reason) {
		var caller = access.require(workspaceId, Role.OWNER, Role.ADMIN);
		boolean assign = action.equals("assign") || action.equals("reassign");
		boolean removePrevous = action.equals("unassign") || action.equals("reassign");
		if (assign && memberId == null) throw ApiException.invalidField("memberId", "Choose an agent.");
		if (removePrevous) reason = TicketService.requiredReason(reason);

		// ek hi agent ko do tickets saath me assign na ho jaayein, pehle user lock karo
		Long userId = assign ? agents.lockUser(workspaceId, memberId) : null;
		Ticket ticket = tickets.require(caller, id, true);
		if (!members.isManager(workspaceId, caller.memberId())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You can no longer assign tickets.");
		}
		String next = TicketStateMachine.transition(ticket.status, action).orElseThrow(() ->
				new ApiException(CONFLICT, "INVALID_TRANSITION", "This action is not available for the ticket."));
		Long prevAssigneId = ticket.assignee == null ? null : ticket.assignee.getId();
		Member agent = null;
		if (assign) {
			if (memberId.equals(prevAssigneId)) {
				throw new ApiException(CONFLICT, "AGENT_NOT_ELIGIBLE", "Choose a different agent.");
			}
			agent = requireAgent(workspaceId, memberId, userId);
		}

		ticket.assign(agent, next);
		tickets.flush();

		// reassign me dono entries chahiye, pehle purana agent hata phir naya laga
		if (removePrevous) {
			events.append(caller, id, "UNASSIGNED",
					Map.of("reason", reason, "previousAssigneeMemberId", prevAssigneId));
		}
		if (assign) {
			events.append(caller, id, "ASSIGNED", Map.of("assigneeMemberId", memberId));
		}
		return ticket.detail(true);
	}

	private Member requireAgent(long workspaceId, long memberId, long userId) {
		Member agent = members.activeAgent(workspaceId, memberId, userId)
				.orElseThrow(() -> new ApiException(CONFLICT, "AGENT_NOT_ELIGIBLE", "Choose an active agent in this workspace."));
		if (!agent.isAvailable()) {
			throw new ApiException(CONFLICT, "AGENT_UNAVAILABLE", "This agent is unavailable.");
		}
		if (agents.busy(userId)) throw ApiException.agentBusy();
		return agent;
	}
}
