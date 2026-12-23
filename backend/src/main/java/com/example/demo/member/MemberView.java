package com.example.demo.member;

import java.time.Instant;

public record MemberView(long id, long userId, String name, String email, Role role, boolean active,
		boolean available, Instant joinedAt, CurrentTicket currentTicket) {

	public record CurrentTicket(long id, String title) {}
	public record MyTicket(long id, String title, String status) {}
	public record Me(long id, Role role, boolean available, boolean active, MyTicket currentTicket) {}
}
