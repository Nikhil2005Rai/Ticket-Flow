package com.example.demo.ticket;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import static com.example.demo.ticket.TicketView.*;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/tickets")
class TicketController {

	record Comment(@NotBlank @Size(max = 2000) String body) {}

	private final TicketService service;

	TicketController(TicketService service) {
		this.service = service;
	}

	@GetMapping
	Page<Summary> list(@PathVariable long workspaceId, @Valid @ModelAttribute TicketFilter filter) {
		return service.list(workspaceId, filter);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	Detail create(@PathVariable long workspaceId, @Valid @RequestBody TicketInput request) {
		return service.create(workspaceId,request);
	}

	@GetMapping("/{id}")
	Detail get(@PathVariable long workspaceId, @PathVariable long id) {
		return service.get(workspaceId, id);
	}

	@PatchMapping("/{id}")
	Detail edit(@PathVariable long workspaceId, @PathVariable long id, @RequestBody TicketPatch patch){
		return service.edit(workspaceId, id, patch);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable long workspaceId, @PathVariable long id) {
		service.delete(workspaceId,id);
	}

	@PostMapping("/{id}/comments")
	@ResponseStatus(HttpStatus.CREATED)
	Event comment(@PathVariable long workspaceId, @PathVariable long id, @Valid @RequestBody Comment request) {
		return service.comment(workspaceId,id, request.body());
	}

	@GetMapping("/{id}/events")
	Page<Event> events(@PathVariable long workspaceId, @PathVariable long id,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return service.events(workspaceId, id, page, size);
	}
}
