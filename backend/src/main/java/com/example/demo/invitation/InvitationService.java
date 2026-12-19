package com.example.demo.invitation;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

import com.example.demo.common.ApiException;
import com.example.demo.common.WorkspaceAccess;
import com.example.demo.member.Member;
import com.example.demo.member.MemberRepository;
import com.example.demo.member.Role;
import com.example.demo.member.RolePolicy;
import com.example.demo.user.UserRepository;
import com.example.demo.workspace.Workspace;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class InvitationService {

	record Created(long id, Role role, Instant expiresAt, String token) {}
	record Summary(long id, Role role, Invitation.Status status, Instant createdAt, Instant expiresAt) {}
	record Preview(String workspaceName, Role role, Invitation.Status status) {}
	record Joined(long workspaceId, String slug) {}

	private final SecureRandom random = new SecureRandom();
	private final InvitationRepository invitations;
	private final MemberRepository members;
	private final UserRepository users;
	private final EntityManager entityManager;
	private final WorkspaceAccess access;

	InvitationService(InvitationRepository invitations, MemberRepository members, UserRepository users,
			EntityManager entityManager, WorkspaceAccess access) {
		this.invitations = invitations;
		this.members = members;
		this.users = users;
		this.entityManager = entityManager;
		this.access = access;
	}

	@Transactional
	Created create(long workspaceId, Role role) {
		var caller = access.require(workspaceId, Role.OWNER, Role.ADMIN);
		if (!RolePolicy.canManage(caller.role(), role)) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You cannot invite someone to this role.");
		}
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		Workspace workspace = entityManager.getReference(Workspace.class, workspaceId);
		// asli token sirf link banate waqt milega, db me bas hash jayega
		var invite = invitations.save(new Invitation(workspace, caller.memberId(), role, hash(token)));
		return new Created(invite.getId(), role, invite.getExpiresAt(), token);
	}

	@Transactional(readOnly = true)
	List<Summary> list(long workspaceId) {
		access.require(workspaceId, Role.OWNER, Role.ADMIN);
		Instant now = Instant.now();
		List<Summary> invitaionLinks = new ArrayList<>();
		for (Invitation invite : invitations.findByWorkspaceIdOrderByIdDesc(workspaceId)) {
			var status = invite.statusAt(now);
			invitaionLinks.add(new Summary(invite.getId(), invite.getRole(), status,
					invite.getCreatedAt(), invite.getExpiresAt()));
		}
		return List.copyOf(invitaionLinks);
	}

	@Transactional
	void revoke(long workspaceId, long id) {
		access.require(workspaceId, Role.OWNER, Role.ADMIN);
		Invitation invite = invitations.findByWorkspaceIdAndId(workspaceId, id).orElseThrow(this::missing);
		requirePending(invite);
		invite.revoke();
	}

	@Transactional(readOnly = true)
	Preview preview(String token) {
		Invitation invite = invitations.findByTokenHash(hash(token)).orElseThrow(this::missing);
		Workspace workspace = checkInvitation(invite, access.userId());
		return new Preview(workspace.getName(), invite.getRole(), Invitation.Status.PENDING);
	}

	@Transactional
	Joined accept(String token) {
		long userId = access.userId();
		// do log ek hi link saath me khol sakte hain, accept ek hi kar payega
		Invitation invite = invitations.findLockedByTokenHash(hash(token)).orElseThrow(this::missing);
		Workspace workspace = checkInvitation(invite, userId);
		if (invitations.acceptPending(workspace.getId(), invite.getId()) != 1) throw expired();

		members.saveAndFlush(new Member(workspace, users.getReferenceById(userId), invite.getRole()));
		return new Joined(workspace.getId(), workspace.getSlug());
	}

	private void requirePending(Invitation invite) {
		switch (invite.statusAt(Instant.now())) {
			case ACCEPTED -> throw new ApiException(HttpStatus.CONFLICT, "INVITE_USED", "This invitation has already been used.");
			case REVOKED -> throw new ApiException(HttpStatus.GONE, "INVITE_REVOKED", "This invitation was revoked.");
			case EXPIRED -> throw expired();
			case PENDING -> { }
		}
	}

	private Workspace checkInvitation(Invitation invite, long userId) {
		requirePending(invite);
		Workspace workspace = invite.getWorkspace();
		if (members.existsByWorkspaceIdAndUserId(workspace.getId(), userId)) throw ApiException.alreadyMember();
		return workspace;
	}

	private ApiException missing() {
		return new ApiException(HttpStatus.NOT_FOUND, "INVITE_NOT_FOUND", "Invitation not found.");
	}

	private ApiException expired() {
		return new ApiException(HttpStatus.GONE, "INVITE_EXPIRED", "This invitation has expired. Ask for a new link.");
	}

	private String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
