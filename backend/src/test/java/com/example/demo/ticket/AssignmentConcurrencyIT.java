package com.example.demo.ticket;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.example.demo.auth.AuthUser;
import com.example.demo.common.ApiException;
import com.example.demo.category.Category;
import com.example.demo.member.Member;
import com.example.demo.member.Role;
import com.example.demo.user.User;
import com.example.demo.workspace.Workspace;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:mysql://localhost:3306/ticketflow_test?connectionTimeZone=UTC")
@ActiveProfiles("local")
class AssignmentConcurrencyIT {

	@Autowired EntityManager em;
	@Autowired AssignmentService service;
	@Autowired TransactionTemplate transaction;

	private record Target(long workspace, long ticket, long member) {}
	private record Fixture(long owner, long agent, Target first, Target second) {}

	@Test
	void onlyOneWorkspaceCanAssignTheSameUser() throws Exception {
		assertThat(em.createNativeQuery("select database()").getSingleResult()).isEqualTo("ticketflow_test");
		Fixture fixture = transaction.execute(tx -> {
			User owner = user("Owner");
			User agent = user("Agent");
			return new Fixture(owner.getId(), agent.getId(), target(owner, agent), target(owner, agent));
		});
		var start = new CyclicBarrier(2);
		try (var pool = Executors.newFixedThreadPool(2)) {
			var first = pool.submit(() -> assign(start, fixture.owner(), fixture.first()));
			var second = pool.submit(() -> assign(start, fixture.owner(), fixture.second()));
			assertThat(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
					.containsExactlyInAnyOrder("ASSIGNED", "AGENT_BUSY");
			assertThat(em.createNativeQuery("select count(*) from tickets where active_user_id = ?1")
					.setParameter(1, fixture.agent()).getSingleResult()).isEqualTo(1L);
			var ids = List.of(fixture.first().ticket(), fixture.second().ticket());
			assertThat(em.createQuery("select t.status from Ticket t where t.id in :ids", String.class)
					.setParameter("ids", ids).getResultList()).containsExactlyInAnyOrder("OPEN", "ASSIGNED");
			assertThat(em.createQuery("select e.eventType from TicketEvent e where e.ticketId in :ids", String.class)
					.setParameter("ids", ids).getResultList()).containsExactly("ASSIGNED");
		} finally {
			transaction.executeWithoutResult(tx -> {
				for (Target target : List.of(fixture.first(), fixture.second())) {
					em.createQuery("delete from TicketEvent where ticketId = :id").setParameter("id", target.ticket()).executeUpdate();
					em.createQuery("delete from Ticket where id = :id").setParameter("id", target.ticket()).executeUpdate();
					em.createQuery("delete from Category where workspaceId = :id").setParameter("id", target.workspace()).executeUpdate();
					em.createQuery("delete from Member where workspace.id = :id").setParameter("id", target.workspace()).executeUpdate();
					em.remove(em.find(Workspace.class, target.workspace()));
				}
				em.remove(em.find(User.class, fixture.owner()));
				em.remove(em.find(User.class, fixture.agent()));
			});
		}
	}

	private String assign(CyclicBarrier start, long owner, Target target) throws Exception {
		var user = new AuthUser(owner, "Owner", "owner@example.test");
		SecurityContextHolder.getContext().setAuthentication(
				UsernamePasswordAuthenticationToken.authenticated(user, null, List.of()));
		try {
			start.await(10, TimeUnit.SECONDS);
			return service.apply(target.workspace(), target.ticket(), "assign", target.member(), null).summary().status();
		} catch (ApiException ex) {
			assertThat(ex).extracting("status", "code").containsExactly(HttpStatus.CONFLICT, "AGENT_BUSY");
			return "AGENT_BUSY";
		} finally {
			SecurityContextHolder.clearContext();
		}
	}

	private User user(String name) {
		User user = new User(name, UUID.randomUUID() + "@example.test", "disabled");
		em.persist(user);
		return user;
	}

	private Target target(User owner, User agent) {
		var workspace = new Workspace("Concurrency", UUID.randomUUID().toString(), null);
		em.persist(workspace);
		Member creator = new Member(workspace, owner, Role.OWNER);
		Member candidate = new Member(workspace, agent, Role.AGENT);
		candidate.setAvailable(true);
		em.persist(creator);
		em.persist(candidate);
		var category = new Category(workspace.getId(), "Billing", "#64748b", null);
		em.persist(category);
		var input = new TicketInput("Invoice", "Missing invoice", category.getId(), "MEDIUM", "Customer", null, null);
		var ticket = new Ticket(workspace.getId(), creator, category, input);
		em.persist(ticket);
		return new Target(workspace.getId(), ticket.id, candidate.getId());
	}
}
