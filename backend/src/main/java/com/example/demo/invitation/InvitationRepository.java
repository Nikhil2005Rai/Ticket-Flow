package com.example.demo.invitation;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface InvitationRepository extends JpaRepository<Invitation, Long> {

	List<Invitation> findByWorkspaceIdOrderByIdDesc(long workspaceId);
	Optional<Invitation> findByTokenHash(String tokenHash);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Invitation> findByWorkspaceIdAndId(long workspaceId, long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Invitation> findLockedByTokenHash(String tokenHash);

	@Modifying
	@Query(value = """
			UPDATE workspace_invitations
			SET status = 'ACCEPTED', accepted_at = UTC_TIMESTAMP(6)
			WHERE workspace_id = :workspaceId AND id = :id
			  AND status = 'PENDING' AND expires_at > UTC_TIMESTAMP(6)
			""", nativeQuery = true)
	int acceptPending(long workspaceId, long id);
}
