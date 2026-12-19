package com.example.demo.invitation;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.example.demo.member.Role;
import com.example.demo.workspace.Workspace;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "workspace_invitations")
class Invitation {

	enum Status { PENDING, ACCEPTED, REVOKED, EXPIRED }

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	@ManyToOne(fetch = FetchType.LAZY)
	private Workspace workspace;
	private long invitedByMemberId;
	@Enumerated(EnumType.STRING)
	private Role role;
	private String tokenHash;
	@Enumerated(EnumType.STRING)
	private Status status = Status.PENDING;
	private Instant expiresAt;
	@Column(insertable = false, updatable = false)
	private Instant createdAt;

	protected Invitation() {}

	Invitation(Workspace workspace, long invitedByMemberId, Role role, String tokenHash) {
		this.workspace = workspace;
		this.invitedByMemberId = invitedByMemberId;
		this.role = role;
		this.tokenHash = tokenHash;
		this.expiresAt = Instant.now().plus(24, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MICROS);
	}

	long getId() { return id; }
	Workspace getWorkspace() { return workspace; }
	Role getRole() { return role; }
	Instant getExpiresAt() { return expiresAt; }
	Instant getCreatedAt() { return createdAt; }
	void revoke() { status = Status.REVOKED; }

	Status statusAt(Instant now) {
		return status == Status.PENDING && !expiresAt.isAfter(now) ? Status.EXPIRED : status;
	}
}
