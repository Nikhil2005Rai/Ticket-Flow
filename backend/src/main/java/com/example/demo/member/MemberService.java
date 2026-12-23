package com.example.demo.member;

import java.util.List;

import com.example.demo.common.ApiException;
import com.example.demo.common.WorkspaceAccess;
import com.example.demo.ticket.AgentQueries;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
class MemberService {

	private final MemberRepository members;
	private final WorkspaceAccess access;
	private final AgentQueries agents;

	MemberService(MemberRepository members, WorkspaceAccess access, AgentQueries agents) {
		this.members = members;
		this.access = access;
		this.agents = agents;
	}

	@Transactional(readOnly = true)
	List<MemberView> list(long workspaceId, boolean assignable) {
		access.require(workspaceId, Role.OWNER, Role.ADMIN);
		return agents.list(workspaceId, assignable);
	}

	@Transactional(readOnly = true)
	MemberView.Me me(long workspaceId) {
		var caller = access.require(workspaceId);
		return agents.me(workspaceId, caller.memberId());
	}

	void availability(long workspaceId, boolean available) {
		var caller = access.require(workspaceId, Role.AGENT);
		agents.setAvailability(workspaceId, caller.memberId(), available);
	}

	MemberView changeRole(long workspaceId, long memberId, Role role) {
		var caller = access.require(workspaceId, Role.OWNER);
		Member target = target(workspaceId, memberId);
		if (!RolePolicy.canChangeRole(caller.role(), target.getRole()) || role == Role.OWNER) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Workspace ownership cannot be changed.");
		}
		if (target.getRole() != role) {
			requireIdle(target);
		}

		target.changeRole(role);
		members.flush();
		return agents.member(workspaceId, memberId);
	}

	MemberView setActive(long workspaceId, long memberId, boolean active) {
		var caller = access.require(workspaceId, Role.OWNER, Role.ADMIN);
		Member target = target(workspaceId, memberId);
		if (!RolePolicy.canManage(caller.role(), target.getRole())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot change this member's access.");
		}
		boolean deactivting = !active && target.isActive();
		if (deactivting) requireIdle(target);
		target.setActive(active);
		members.flush();
		return agents.member(workspaceId, memberId);
	}

	private void requireIdle(Member target) {
		// member id har workspace me alag hai, busy check user id se hoga
		long userId = target.getUser().getId();
		if (agents.busy(userId)) {
			throw new ApiException(HttpStatus.CONFLICT, "MEMBER_HAS_ACTIVE_TICKET",
					"This member has an active ticket. Unassign it before changing access.");
		}
	}

	private Member target(long workspaceId, long memberId) {
		agents.lockUser(workspaceId, memberId);
		return members.findByWorkspaceIdAndId(workspaceId, memberId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "Member not found."));
	}
}
