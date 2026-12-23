package com.example.demo.ticket;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/tickets/{id}/actions")
class AssignmentController {

	record Request(@Positive Long memberId, @Size(max = 2000) String reason,
			@Size(max = 65535) String resolutionSummary) {}

	private final AssignmentService service;
	private final TicketService tickets;

	AssignmentController(AssignmentService service, TicketService tickets) {
		this.service = service;
		this.tickets = tickets;
	}

	@PostMapping("/{action}")
	TicketView.Detail action(@PathVariable long workspaceId, @PathVariable long id, @PathVariable String action,
			@Valid @RequestBody(required = false) Request request) {
		Request input = request == null ? new Request(null, null, null) : request;
		return switch (action) {
			case "assign", "unassign", "reassign" ->
					service.apply(workspaceId, id, action, input.memberId(), input.reason());
			default -> tickets.transition(workspaceId, id, action, input.reason(), input.resolutionSummary());
		};
	}
}
