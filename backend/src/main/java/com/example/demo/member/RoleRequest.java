package com.example.demo.member;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RoleRequest(
		@NotBlank @Pattern(regexp = "ADMIN|AGENT", message = "Choose Admin or Agent.") String role) {

	public Role requestedRole() {
		return Role.valueOf(role);
	}
}
