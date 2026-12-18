package com.example.demo.member;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/members")
class MemberController {

	record ActiveRequest(@NotNull Boolean active) {}

	private final MemberService service;

	MemberController(MemberService service) {
		this.service = service;
	}

	@GetMapping
	List<MemberView> list(@PathVariable long workspaceId) {
		return service.list(workspaceId);
	}

	@PatchMapping("/{id}/role")
	MemberView changeRole(@PathVariable long workspaceId, @PathVariable long id,
			@Valid @RequestBody RoleRequest request) {
		return service.changeRole(workspaceId, id, request.requestedRole());
	}

	@PatchMapping("/{id}/active")
	MemberView setActive(@PathVariable long workspaceId, @PathVariable long id,
			@Valid @RequestBody ActiveRequest request) {
		return service.setActive(workspaceId, id, request.active());
	}
}
