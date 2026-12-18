package com.example.demo.common;

import java.util.Arrays;

import com.example.demo.auth.AuthUser;
import com.example.demo.member.Member;
import com.example.demo.member.MemberRepository;
import com.example.demo.member.Role;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class WorkspaceAccess {

	private final MemberRepository members;

	public WorkspaceAccess(MemberRepository members) {
		this.members = members;
	}

	public long userId() {
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser user)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Please sign in.");
		}
		return user.id();
	}

	public MemberContext require(long workspaceId, Role... allowed) {
		long userId = userId();
		Member member = members.activeMembership(workspaceId, userId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "WORKSPACE_NOT_FOUND", "Workspace not found."));
		if (allowed.length > 0 && !Arrays.asList(allowed).contains(member.getRole())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have access to this action.");
		}
		return new MemberContext(workspaceId, member.getId(), userId, member.getRole(), member.isAvailable());
	}
}
