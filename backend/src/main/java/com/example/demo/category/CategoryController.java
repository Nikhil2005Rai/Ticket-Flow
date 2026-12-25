package com.example.demo.category;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/categories")
class CategoryController {

	private static final String COLOR = "#[0-9a-fA-F]{6}";

	record Create(@NotBlank @Size(max = 80) String name,
			@NotBlank @Pattern(regexp = COLOR, message = "Use a color like #64748b.") String color,
			@Size(max = 500) String description) {}

	record Edit(@Size(max = 80) @Pattern(regexp = "(?s).*\\S.*", message = "Enter a name.") String name,
			@Pattern(regexp = COLOR, message = "Use a color like #64748b.") String color,
			@Size(max = 500) String description, Boolean active) {}

	private final CategoryService service;

	CategoryController(CategoryService service) {
		this.service = service;
	}

	@GetMapping
	List<CategoryView> list(@PathVariable long workspaceId, @RequestParam(defaultValue = "false") boolean includeInactive) {
		return service.list(workspaceId, includeInactive);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	CategoryView create(@PathVariable long workspaceId, @Valid @RequestBody Create request) {
		return service.create(workspaceId, request);
	}

	@PatchMapping("/{id}")
	CategoryView edit(@PathVariable long workspaceId, @PathVariable long id, @Valid @RequestBody Edit request) {
		return service.edit(workspaceId, id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable long workspaceId, @PathVariable long id) {
		service.delete(workspaceId, id);
	}
}
