package com.example.demo.member;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/members")
class MemberController {

	record ActiveRequest(@NotNull Boolean active) {}
	record Availability(@NotNull Boolean available) {}

	private final MemberService service;

	MemberController(MemberService service) {
		this.service = service;
	}

	@GetMapping
	List<MemberView> list(@PathVariable long workspaceId, @RequestParam(defaultValue = "false") boolean assignable) {
		return service.list(workspaceId, assignable);
	}

	@GetMapping("/me")
	MemberView.Me me(@PathVariable long workspaceId) {
		return service.me(workspaceId);
	}

	@PatchMapping("/me/availability")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void availability(@PathVariable long workspaceId, @Valid @RequestBody Availability request) {
		service.availability(workspaceId, request.available());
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
