package com.example.demo.member;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface MemberRepository extends JpaRepository<Member, Long> {

	@Query("select m from Member m where m.workspace.id = :workspaceId and m.user.id = :userId and m.active")
	Optional<Member> activeMembership(long workspaceId, long userId);

	boolean existsByWorkspaceIdAndUserId(long workspaceId,long userId);

	@Query("select m from Member m join fetch m.workspace w where m.user.id = :userId and m.active = true order by w.name, w.id")
	List<Member> joinedBy(long userId);

	@Query("""
			select count(m) > 0 from Member m
			where m.workspace.id = :workspaceId and m.id = :memberId and m.active and m.role in (OWNER, ADMIN)
			""")
	boolean isManager(long workspaceId, long memberId);

	@Query("""
			select m from Member m where m.workspace.id = :workspaceId and m.id = :memberId
			and m.user.id = :userId and m.active and m.role = AGENT
			""")
	Optional<Member> activeAgent(long workspaceId, long memberId, long userId);

	@EntityGraph(attributePaths = "user")
	@Query("select m from Member m where m.workspace.id = :workspaceId and m.id in :ids")
	List<Member> membersById(long workspaceId,Set<Long> ids);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Member> findByWorkspaceIdAndId(long workspaceId, long id);
}
