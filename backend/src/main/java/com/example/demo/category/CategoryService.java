package com.example.demo.category;

import java.util.List;
import java.util.Map;

import com.example.demo.common.ApiException;
import com.example.demo.common.WorkspaceAccess;
import com.example.demo.member.Role;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

	private final CategoryRepository categories;
	private final WorkspaceAccess access;

	CategoryService(CategoryRepository categories,WorkspaceAccess access) {
		this.categories = categories;
		this.access= access;
	}

	@Transactional(readOnly = true)
	List<CategoryView> list(long workspaceId, boolean includeInactive) {
		access.require(workspaceId);
		List<Category> found =  categories.list(workspaceId, includeInactive);
		return found.stream().map(Category::view).toList();
	}

	@Transactional
	CategoryView create(long workspaceId, CategoryController.Create request) {
		access.require(workspaceId, Role.OWNER, Role.ADMIN);
		Category newCatgory = new Category(workspaceId, request.name(),
				request.color(),request.description());
		var saved = categories.saveAndFlush(newCatgory);
		return saved.view();
	}

	@Transactional
	CategoryView edit(long workspaceId, long id, CategoryController.Edit request) {
		access.require(workspaceId, Role.OWNER, Role.ADMIN);
		Category category = categories.findByWorkspaceIdAndId(workspaceId, id).orElseThrow(this::missing);
		category.update(request.name(), request.color(), request.description(), request.active());

		return categories.saveAndFlush(category).view();
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	void delete(long workspaceId, long id) {
		access.require(workspaceId, Role.OWNER, Role.ADMIN);
		Category category = categories.findByWorkspaceIdAndId(workspaceId,id).orElseThrow(this::missing);
		if (categories.hasTickets(workspaceId, id)) {
			throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_IN_USE",
					"Tickets use this category. You can deactivate it instead.");
		}
		categories.delete(category);
	}

	// ticket save hone se pehle koi category deactivate na kar de, isliye lock
	public Category requireActive(long workspaceId, long id) {
		Category category = categories.findLockedByWorkspaceIdAndId(workspaceId, id).orElseThrow(this::missing);
		if(!category.isActive()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "CATEGORY_INACTIVE", "Choose an active category.",
					Map.of("categoryId", "This category is inactive."));
		}
		return category;
	}

	private ApiException missing() {
		return new ApiException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category not found.");
	}
}
