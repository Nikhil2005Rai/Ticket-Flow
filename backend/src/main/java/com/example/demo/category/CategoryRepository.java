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

	@Query("select count(t) > 0 from Ticket t where t.workspaceId = :workspaceId and t.category.id = :id")
	boolean hasTickets(long workspaceId, long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Category> findByWorkspaceIdAndId(long workspaceId, long id);

	@Lock(LockModeType.PESSIMISTIC_READ)
	Optional<Category> findLockedByWorkspaceIdAndId(long workspaceId, long id);
}
