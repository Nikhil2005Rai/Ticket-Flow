package com.example.demo.invitation;

import java.util.List;

import com.example.demo.member.RoleRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class InvitationController {

	record TokenRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}", message = "Invalid invitation link.") String token) {}

	private final InvitationService service;

	InvitationController(InvitationService service) {
		this.service = service;
	}

	@PostMapping("/workspaces/{workspaceId}/invitations")
	@ResponseStatus(HttpStatus.CREATED)
	InvitationService.Created create(@PathVariable long workspaceId, @Valid @RequestBody RoleRequest request) {
		return service.create(workspaceId, request.requestedRole());
	}

	@GetMapping("/workspaces/{workspaceId}/invitations")
	List<InvitationService.Summary> list(@PathVariable long workspaceId) {
		return service.list(workspaceId);
	}

	@PostMapping("/workspaces/{workspaceId}/invitations/{id}/revoke")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void revoke(@PathVariable long workspaceId, @PathVariable long id) {
		service.revoke(workspaceId, id);
	}

	@PostMapping("/invitations/preview")
	InvitationService.Preview preview(@Valid @RequestBody TokenRequest request) {
		return service.preview(request.token());
	}

	@PostMapping("/invitations/accept")
	InvitationService.Joined accept(@Valid @RequestBody TokenRequest request) {
		return service.accept(request.token());
	}
}
