package com.example.demo.member;

import java.time.Instant;

import com.example.demo.user.User;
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
@Table(name = "workspace_members")
public class Member {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	private Workspace workspace;

	@ManyToOne(fetch = FetchType.LAZY)
	private User user;

	@Enumerated(EnumType.STRING)
	private Role role;
	private boolean active = true;
	private boolean available;
	@Column(insertable = false, updatable = false)
	private Instant joinedAt;

	protected Member() {}

	public Member(Workspace workspace, User user, Role role) {
		this.workspace = workspace;
		this.user = user;
		this.role = role;
	}

	public Long getId() { return id; }
	public Workspace getWorkspace() { return workspace; }
	public Role getRole() { return role; }
	public boolean isAvailable() { return available; }
	public void setAvailable(boolean available) { this.available = available; }
	public Instant getJoinedAt() { return joinedAt; }
	public User getUser() { return user; }
	public boolean isActive() { return active; }
	void changeRole(Role role) { this.role = role; }
	void setActive(boolean active) { this.active = active; }
}
