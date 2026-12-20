package com.example.demo.ticket;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.example.demo.member.Member;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

final class TicketView {

	private TicketView() {}

	record Category(long id, String name, String color) {}
	record Person(long memberId,String name) {}

	static Person person(Member member) {
		return member == null ? null : new Person(member.getId(), member.getUser().getName());
	}

	record Summary(long id, String title, String status, String priority, Category category, String customerName,
			Person assignee,Instant dueAt, boolean overdue, Instant createdAt, Instant updatedAt) {}

	record Detail(@JsonUnwrapped Summary summary, String description, String customerEmail, Person creator,
			Instant assignedAt, Instant acceptedAt, Instant startedAt, Instant resolvedAt, Instant closedAt,
			String resolutionSummary, List<String> allowedActions) {}

	record Event(long id,String eventType, Map<String, ?> payload, Person actor, String assigneeName,
			String previousAssigneeName, Instant createdAt) {}

	record Page<T>(List<T> items, int page, int size, long totalElements, long totalPages) {
		Page(List<T> items, int page, int size, long total) {
			this(items,page, size, total, (total + size - 1) / size);
		}
	}
}
