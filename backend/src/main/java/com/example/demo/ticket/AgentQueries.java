package com.example.demo.ticket;

import java.util.List;

import com.example.demo.common.ApiException;
import com.example.demo.member.Member;
import com.example.demo.member.MemberView;
import com.example.demo.member.Role;
import com.example.demo.user.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;

@Repository
public class AgentQueries {

	private final EntityManager em;

	AgentQueries(EntityManager em) {
		this.em= em;
	}

	private record Row(Member member, Long ticketId, String title, String status) {
		MemberView view() {
			User user =  member.getUser();
			return new MemberView(member.getId(), user.getId(), user.getName(), user.getEmail(),
					member.getRole(),member.isActive(), member.isAvailable(), member.getJoinedAt(),
					ticketId == null ? null : new MemberView.CurrentTicket(ticketId, title));
		}
	}

	public List<MemberView> list(long workspaceId, boolean assignable) {
		return rows(workspaceId,null, assignable).stream().map(Row::view).toList();
	}

	public MemberView member(long workspaceId, long memberId) {
		return row(workspaceId, memberId).view();
	}

	public MemberView.Me me(long workspaceId, long memberId) {
		Row row = row(workspaceId, memberId);
		Member member =  row.member();
		MemberView.MyTicket ticket = null;
		if (row.ticketId() != null) {
			ticket = new MemberView.MyTicket(row.ticketId(),row.title(), row.status());
		}

		return new MemberView.Me(memberId,member.getRole(), member.isAvailable(), member.isActive(), ticket);
	}

	private Row row(long workspaceId, long memberId) {
		List<Row> matches = rows(workspaceId, memberId, false);
		if (matches.isEmpty()) throw missing();
		return matches.getFirst();
	}

	// ticket sirf is workspace ka dikhao, par agent kahin bhi busy ho toh assign nahi kar sakte
	private List<Row> rows(long workspaceId, Long memberId, boolean assignable) {
		return em.createQuery("""
				select m, t.id, t.title, t.status from Member m join fetch m.user
				left join Ticket t on t.assignee = m and t.activeUserId is not null
				where m.workspace.id = :workspaceId and (:memberId is null or m.id = :memberId)
				and (:assignable = false or (m.role = AGENT and m.active and m.available and not exists
					(select 1 from Ticket other where other.activeUserId = m.user.id)))
				order by m.id
				""", Row.class)
				.setParameter("workspaceId", workspaceId).setParameter("memberId", memberId)
				.setParameter("assignable", assignable).getResultList();
	}

	public long lockUser(long workspaceId,long memberId) {
		User user = em.createQuery("""
				select u from User u where u.id =
					(select m.user.id from Member m where m.workspace.id = :workspaceId and m.id = :memberId)
				""", User.class)
				.setParameter("workspaceId", workspaceId).setParameter("memberId", memberId)
				.setLockMode(LockModeType.PESSIMISTIC_WRITE)
				.getSingleResultOrNull();
		if (user == null) throw missing();
		return user.getId();
	}

	public boolean busy(long userId) {
		return em.createQuery("select count(t) > 0 from Ticket t where t.activeUserId = :userId", Boolean.class)
				.setParameter("userId", userId).getSingleResult();
	}

	public void setAvailability(long workspaceId, long memberId, boolean available) {
		lockUser(workspaceId, memberId);
		Member member = em.find(Member.class, memberId);
		em.refresh(member);
		if (!member.isActive() || member.getRole() != Role.AGENT) {
			throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only active agents can change availability.");
		}
		member.setAvailable(available);
	}

	private ApiException missing() {
		return new ApiException(HttpStatus.NOT_FOUND, "MEMBER_NOT_FOUND", "Member not found.");
	}
}
