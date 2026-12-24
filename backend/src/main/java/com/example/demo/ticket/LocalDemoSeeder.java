package com.example.demo.ticket;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

import com.example.demo.auth.AuthUser;
import com.example.demo.category.Category;
import com.example.demo.member.Member;
import com.example.demo.member.Role;
import com.example.demo.user.User;
import com.example.demo.workspace.Workspace;
import jakarta.persistence.EntityManager;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local")
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
class LocalDemoSeeder implements ApplicationRunner {

	// Verifier for the public local demo accounts described in README.md.
	private static final String DEMO_VERIFIER = "$2a$10$uVCY1/qeYNu2Fssgi2RrD.j6oLvyfiHhuiRbi4evnZ68ur49R4Gue";

	private record Account(long memberId, AuthUser user) {}
	private record Example(String title, String customer, long category, String priority, int dueInHours,
			Account agent, String status, String resolution) {

		Example(String title, String customer, long category, String priority, int dueInHours) {
			this(title, customer, category, priority, dueInHours, null, "OPEN", null);
		}

		TicketInput input(Instant now) {
			String description = customer + " requested help with " + title.toLowerCase(Locale.ROOT) + ".";
			return new TicketInput(title, description, category, priority, customer, null,
					now.plus(dueInHours, ChronoUnit.HOURS));
		}
	}

	private final EntityManager em;
	private final TicketEventRepository events;
	private final TicketService tickets;
	private final AssignmentService assignments;

	LocalDemoSeeder(EntityManager em, TicketEventRepository events, TicketService tickets, AssignmentService assignments) {
		this.em = em;
		this.events = events;
		this.tickets = tickets;
		this.assignments = assignments;
	}

	@Override
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public void run(ApplicationArguments args) {
		if (em.createQuery("select count(u) from User u", Long.class).getSingleResult() > 0) return;
		var team = new Workspace("Harbor Support", "harbor-support", null);
		em.persist(team);
		long workspace = team.getId();
		account(team, "Jamie Chen", "owner", Role.OWNER);
		Account admin = account(team, "Morgan Reed", "admin", Role.ADMIN);
		Account avery = account(team, "Avery Shah", "avery", Role.AGENT);
		Account riley = account(team, "Riley Park", "riley", Role.AGENT);
		Account sam = account(team, "Sam Rivera", "sam", Role.AGENT);

		long billing = category(workspace, "Billing", "#64748b");
		long access = category(workspace, "Account access", "#537799");
		long shipping = category(workspace, "Shipping", "#68877d");
		long returns = category(workspace, "Returns", "#a08560");
		var examples = List.of(
				new Example("Receipt missing from order confirmation", "Ana Ross", billing, "LOW", -18,
						avery, "CLOSED", "Resent the receipt to the billing contact."),
				new Example("Refund for duplicate payment", "Leo Stone", billing, "HIGH", -24,
						riley, "CLOSED", "Refunded the second charge."),
				new Example("Replacement arrived damaged", "Mina Patel", returns, "MEDIUM", 24,
						sam, "CLOSED", "Arranged a replacement and pickup."),
				new Example("Update delivery instructions", "Eli Wade", shipping, "LOW", 12,
						avery, "RESOLVED", "Confirmed the new delivery instructions with the carrier."),
				new Example("Change the account contact", "Val Bell", access, "MEDIUM", -4,
						riley, "RESOLVED", "Verified and updated the contact details."),
				new Example("Return label will not print", "Jo Webb", returns, "HIGH", 36,
						sam, "RESOLVED", "Sent a printable PDF label."),
				new Example("Tracking link shows a different city", "Tara Moss", shipping, "HIGH", -2,
						avery, "ON_HOLD", null),
				new Example("Cannot sign in after changing phones", "Alex Kim", access, "CRITICAL", 3,
						riley, "IN_PROGRESS", null),
				new Example("Card charged but order missing", "Bea Lin", billing, "CRITICAL", -1),
				new Example("Correct company name on invoice", "Noah Wu", billing, "LOW", 48),
				new Example("Package delayed at warehouse", "Ivy Li", shipping, "HIGH", 10),
				new Example("Exchange for a different size", "Omar Khan", returns, "MEDIUM", 72),
				new Example("Account verification link expired", "Theo Ray", access, "HIGH", -3),
				new Example("Request an itemized statement", "Maya Cole", billing, "LOW", 96),
				new Example("Delivery marked complete too early", "Cam Hill", shipping, "MEDIUM", 18));

		var orignalContext = SecurityContextHolder.getContext();
		try {
			Instant now = Instant.now();
			Instant created = now.minus(examples.size(), ChronoUnit.DAYS);
			for (Example example : examples) {
				as(admin);
				long id = tickets.create(workspace, example.input(now)).summary().id();
				if (example.agent() != null) work(workspace, id, admin, example);
				dateHistory(workspace, id, created);
				created = created.plus(1, ChronoUnit.DAYS);
			}
		} finally {
			SecurityContextHolder.setContext(orignalContext);
		}
	}

	// sirf ticket ki date badli toh purane ticket ke bhi saare events aaj ke dikhenge
	private void dateHistory(long workspace, long id, Instant created) {
		Ticket ticket = em.find(Ticket.class, id);
		ticket.createdAt = created;
		Instant time = created;
		for (TicketEvent event : events.creationOrder(workspace, id)) {
			event.createdAt = time;
			ticket.updatedAt = time;
			switch (event.eventType) {
				case "ASSIGNED" -> ticket.assignedAt = time;
				case "ACCEPTED" -> ticket.acceptedAt = time;
				case "STARTED" -> ticket.startedAt = time;
				case "RESOLVED" -> ticket.resolvedAt = time;
				case "CLOSED" -> ticket.closedAt = time;
			}
			time = time.plus(15, ChronoUnit.MINUTES);
		}
	}

	private void work(long workspace, long id, Account admin, Example example) {
		assignments.apply(workspace, id, "assign", example.agent().memberId(), null);
		as(example.agent());
		tickets.transition(workspace, id, "accept", null, null);
		tickets.transition(workspace, id, "start", null, null);
		switch (example.status()) {
			case "ON_HOLD" -> tickets.transition(workspace, id, "hold", "Waiting for the carrier to confirm the route.", null);
			case "IN_PROGRESS" -> tickets.comment(workspace, id, "Contacted the customer to confirm the new device.");
			case "RESOLVED", "CLOSED" -> {
				tickets.transition(workspace, id, "resolve", null, example.resolution());
				if (example.status().equals("CLOSED")) {
					as(admin);
					tickets.transition(workspace, id, "close", null, null);
				}
			}
		}
	}

	private Account account(Workspace workspace, String name, String alias, Role role) {
		User user = new User(name, alias + "@ticketflow.example", DEMO_VERIFIER);
		em.persist(user);
		Member member = new Member(workspace, user, role);
		member.setAvailable(role == Role.AGENT);
		em.persist(member);
		return new Account(member.getId(), new AuthUser(user.getId(), name, user.getEmail()));
	}

	private long category(long workspace, String name, String color) {
		var category = new Category(workspace, name, color, null);
		em.persist(category);
		return category.getId();
	}

	private void as(Account account) {
		var context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(account.user(), null, List.of()));
		SecurityContextHolder.setContext(context);
	}
}
