package com.example.demo.ticket;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.example.demo.category.Category;
import com.example.demo.member.Member;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "tickets")
class Ticket {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;
	long workspaceId;
	@ManyToOne(fetch = FetchType.LAZY)
	Category category;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "creator_member_id")
	Member creator;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assigned_member_id")
	Member assignee;
	Long assignedUserId;
	// MySQL fills this only while the agent is busy.
	@Column(name = "active_user_id", insertable = false, updatable = false)
	Long activeUserId;

	String title;
	String description;
	String customerName;
	String customerEmail;
	String priority;
	String status = "OPEN";
	String resolutionSummary;
	Instant dueAt;
	Instant createdAt;
	Instant updatedAt;
	Instant assignedAt;
	Instant acceptedAt;
	Instant startedAt;
	Instant resolvedAt;
	Instant closedAt;

	protected Ticket() {}

	Ticket(long workspaceId, Member creator, Category category, TicketInput input) {
		this.workspaceId = workspaceId;
		this.creator = creator;
		edit(category,input);
		createdAt= updatedAt;
	}

	private static Instant now() {
		return Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	void edit(Category category, TicketInput input) {
		this.category = category;
		title= input.title();
		description = input.description();
		customerName =  input.customerName();
		customerEmail = input.customerEmail();
		priority = input.priority();
		dueAt = input.dueAt();
		updatedAt = now();
	}

	void assign(Member agent, String nextStatus) {

		status = nextStatus;
		updatedAt = now();
		assignee = agent;
		assignedUserId = agent == null ? null : agent.getUser().getId();
		assignedAt = agent == null ? null : updatedAt;
		acceptedAt = null;
		startedAt= null;
		resolvedAt = null;
		closedAt = null;
		resolutionSummary = null;
	}

	void transition(String action, String nextStatus, String summary) {
		status = nextStatus;
		updatedAt =  now();
		switch(action) {
			case "accept" -> acceptedAt = updatedAt;
			case "start" -> startedAt = updatedAt;
			case "resolve" -> {
				resolvedAt = updatedAt;
				resolutionSummary = summary;
			}
			case "close" -> closedAt = updatedAt;
			case "decline", "reopen" -> assign(null, nextStatus);
			case "hold", "resume" -> { /* Keep the original start time. */ }
			default -> throw new IllegalArgumentException("Unknown lifecycle action");
		}
	}

	TicketView.Summary summary(Instant now) {
		boolean overdue = dueAt != null && dueAt.isBefore(now) && !status.equals("RESOLVED") && !status.equals("CLOSED");
		var label = new TicketView.Category(category.getId(), category.getName(), category.getColor());
		return new TicketView.Summary(id,title, status, priority, label, customerName, TicketView.person(assignee),
				dueAt, overdue, createdAt, updatedAt);
	}

	TicketView.Detail detail(boolean manager) {
		return new TicketView.Detail(summary(Instant.now()), description, customerEmail, TicketView.person(creator),
				assignedAt, acceptedAt, startedAt, resolvedAt, closedAt, resolutionSummary,
				TicketStateMachine.allowedActions(status, manager));
	}
}
