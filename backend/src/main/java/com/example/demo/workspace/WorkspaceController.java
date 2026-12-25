package com.example.demo.workspace;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces")
class WorkspaceController {

	record CreateWorkspace(@NotBlank @Size(max = 100) String name, @Size(max = 500) String description) {}
	record EditWorkspace(
			@Size(max = 100) @Pattern(regexp = "(?s).*\\S.*", message = "Enter a name.") String name,
			@Size(max = 500) String description) {}

	private final WorkspaceService service;

	WorkspaceController(WorkspaceService service) {
		this.service = service;
	}

	@GetMapping
	List<WorkspaceListItem> list() {
		return service.list();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	WorkspaceView create(@Valid @RequestBody CreateWorkspace request) {
		return service.create(request.name(), request.description());
	}

	@GetMapping("/{workspaceId}")
	WorkspaceView get(@PathVariable long workspaceId) {
		return service.get(workspaceId);
	}

	@PatchMapping("/{workspaceId}")
	WorkspaceView edit(@PathVariable long workspaceId, @Valid @RequestBody EditWorkspace request) {
		return service.edit(workspaceId, request.name(), request.description());
	}

	@DeleteMapping("/{workspaceId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable long workspaceId) {
		service.delete(workspaceId);
	}
}
