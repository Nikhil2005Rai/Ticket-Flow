package com.example.demo.auth;

import com.example.demo.user.User;

public record AuthUser(long id, String name, String email) {

	static AuthUser from(User user) {
		return new AuthUser(user.getId(), user.getName(), user.getEmail());
	}
}
