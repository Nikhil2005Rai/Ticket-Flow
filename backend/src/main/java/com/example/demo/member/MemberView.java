package com.example.demo.member;

import java.time.Instant;

record MemberView(long id, long userId, String name, String email, Role role, boolean active,
		boolean available, Instant joinedAt) {

	static MemberView from(Member member) {
		var user = member.getUser();
		return new MemberView(member.getId(), user.getId(), user.getName(), user.getEmail(), member.getRole(),
				member.isActive(), member.isAvailable(), member.getJoinedAt());
	}
}
