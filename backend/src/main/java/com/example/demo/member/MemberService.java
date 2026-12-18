package com.example.demo.member;

import java.util.List;

import com.example.demo.common.ApiException;
import com.example.demo.common.WorkspaceAccess;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class MemberService {

	private final MemberRepository members;
	private final WorkspaceAccess access;

	MemberService(MemberRepository members, WorkspaceAccess access) {
		this.members = members;
		this.access = access;
	}

	@Transactional(readOnly = true)
	List<MemberView> list(long workspaceId) {
		access.require(workspaceId, Role.OWNER, Role.ADMIN);
		return members.listByWorkspace(workspaceId).stream().map(MemberView::from).toList();
	}

	@Transactional
	MemberView changeRole(long workspaceId, long memberId, Role role) {
		var caller = access.require(workspaceId, Role.OWNER);
		Member target = target(workspaceId, memberId);
		if (!RolePolicy.canChangeRole(caller.role(), target.getRole()) || role == Role.OWNER) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Workspace ownership cannot be changed.");
		}
		target.changeRole(role);
		return MemberView.from(target);
	}

	@Transactional
	MemberView setActive(long workspaceId, long memberId, boolean active) {
		var caller = access.require(workspaceId, Role.OWNER, Role.ADMIN);
		Member target = target(workspaceId, memberId);
		if (!RolePolicy.canManage(caller.role(), target.getRole())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot change this member's access.");
		}
		target.setActive(active);
		return MemberView.from(target);
	}

	private Member target(long workspaceId, long memberId) {
		return members.findByWorkspaceIdAndId(workspaceId, memberId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "Member not found."));
	}
}
