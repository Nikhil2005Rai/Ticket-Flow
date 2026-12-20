package com.example.demo.category;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface CategoryRepository extends JpaRepository<Category, Long> {

	@Query("""
			select c from Category c where c.workspaceId = :workspaceId
			and (:includeInactive = true or c.active = true) order by c.name
			""")
	List<Category> list(long workspaceId, boolean includeInactive);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Category> findByWorkspaceIdAndId(long workspaceId, long id);

	@Lock(LockModeType.PESSIMISTIC_READ)
	Optional<Category> findLockedByWorkspaceIdAndId(long workspaceId, long id);
}
