package com.example.demo.ticket;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.category.CategoryService;
import com.example.demo.common.ApiException;
import com.example.demo.common.MemberContext;
import com.example.demo.common.WorkspaceAccess;
import com.example.demo.member.MemberRepository;
import com.example.demo.member.Role;
import com.example.demo.ticket.TicketView.Detail;
import com.example.demo.ticket.TicketView.Event;
import com.example.demo.ticket.TicketView.Page;
import com.example.demo.ticket.TicketView.Summary;

import jakarta.validation.Validator;

@Service
@Transactional(readOnly = true)
class TicketService {

	private final WorkspaceAccess access;
	private final CategoryService categories;
	private final TicketRepository tickets;
	private final MemberRepository members;
	private final TicketEvents events;
	private final Validator validator;

	TicketService(WorkspaceAccess access,CategoryService categories, TicketRepository tickets,
			MemberRepository members, TicketEvents events, Validator validator) {
		this.access = access;
		this.categories = categories;
		this.tickets= tickets;
		this.members = members;
		this.events = events;
		this.validator = validator;
	}

	Page<Summary> list(long workspaceId, TicketFilter filter) {
		MemberContext caller = access.require(workspaceId);
		boolean agent = caller.role() == Role.AGENT;
		if (agent && filter.view().equals("queue")) {
			throw ApiException.forbidden("Only owners and admins can view the queue.");
		}
		// filter aur list dono me same time lo warna beech me ticket overdue ho sakta hai
		Instant now= Instant.now();
		Long agentId = agent || filter.view().equals("mine") ? caller.memberId() : null;

		var page = tickets.search(workspaceId, agentId, filter, filter.searchId(), now, filter.pagination());
		var ticketSummries = page.stream().map(ticket -> ticket.summary(now)).toList();
		return new Page<>(ticketSummries, filter.page(), filter.size(), page.getTotalElements());
	}

	Detail get(long workspaceId, long id) {
		MemberContext caller = access.require(workspaceId);
		Ticket ticket =  tickets.require(caller, id, false);
		return ticket.detail(caller.role() != Role.AGENT);
	}

	@Transactional
	void delete(long workspaceId, long id) {
		var caller = access.require(workspaceId, Role.OWNER, Role.ADMIN);
		Ticket ticket = tickets.require(caller, id, true);
		events.deleteForTicket(workspaceId, id);
		tickets.delete(ticket);
	}

	Page<Event> events(long workspaceId, long id, int page, int size) {
		var caller = access.require(workspaceId);
		tickets.require(caller,id, false);
		return events.list(workspaceId, id, page, size);
	}

	@Transactional
	Event comment(long workspaceId, long id, String body) {
		MemberContext caller = access.require(workspaceId);
		Ticket ticket = tickets.require(caller, id, true);
		if (ticket.status.equals("CLOSED")) {
			throw new ApiException(HttpStatus.CONFLICT, "TICKET_CLOSED", "Closed tickets cannot be commented on.");
		}
		return events.comment(caller, id, body.strip());
	}

	@Transactional(isolation = Isolation.READ_COMMITTED)
	Detail transition(long workspaceId, long id, String action, String reason, String summary) {
		MemberContext caller = access.require(workspaceId);
		boolean manager= caller.role() != Role.AGENT;
		Ticket ticket = tickets.require(caller,id, true);
		if (TicketStateMachine.requiresOtherRole(manager, action)) {
			throw ApiException.forbidden("You cannot perform this action.");
		}
		String next = TicketStateMachine.transition(ticket.status, action).orElseThrow(() ->
				new ApiException(HttpStatus.CONFLICT, "INVALID_TRANSITION", "This action is not available for the ticket."));

		Map<String, String> payload = Map.of();
		switch (action) {
			case "decline", "hold", "reopen" -> payload = Map.of("reason", requiredReason(reason));
			case "resolve" -> {
				summary = requiredSummary(summary);
				payload = Map.of("summary", summary);
			}
		}
		// decline karne pe status OPEN hota hai par timeline me DECLINED dikhana hai
		String event =  switch (action) {
			case "decline" -> "DECLINED";
			case "start" -> "STARTED";
			case "hold" -> "HELD";
			case "resume" -> "RESUMED";
			case "reopen" -> "REOPENED";
			default -> next;
		};
		ticket.transition(action,next, summary);

		events.append(caller, id, event, payload);
		return ticket.detail(manager);
	}

	static String requiredReason(String reason) {
		if (reason == null || reason.isBlank()) throw ApiException.invalidField("reason", "Enter a reason.");
		return reason.strip();
	}

	private String requiredSummary(String summary) {
		if (summary == null || summary.isBlank()) {
			throw ApiException.invalidField("resolutionSummary", "Enter a resolution summary.");
		}
		summary = summary.strip();
		if (exceedsTextLimit(summary)) {
			throw ApiException.invalidField("resolutionSummary", "Summary exceeds 65,535 UTF-8 bytes.");
		}
		return summary;
	}

	@Transactional
	Detail create(long workspaceId, TicketInput input) {
		MemberContext caller = access.require(workspaceId, Role.OWNER, Role.ADMIN);

		validate(input);
		var category = categories.requireActive(workspaceId, input.categoryId());
		var creator= members.getReferenceById(caller.memberId());
		Ticket ticket = tickets.save(new Ticket(workspaceId, creator, category, input));
		events.append(caller, ticket.id, "CREATED", Map.of());
		return ticket.detail(true);
	}

	@Transactional
	Detail edit(long workspaceId, long id, TicketPatch patch) {
		MemberContext caller = access.require(workspaceId, Role.OWNER, Role.ADMIN);
		Ticket ticket = tickets.require(caller, id, true);
		if (ticket.status.equals("CLOSED")) {
			throw new ApiException(HttpStatus.CONFLICT, "TICKET_CLOSED", "Closed tickets cannot be edited.");
		}

		TicketInput input = patch.applyTo(ticket);
		validate(input);
		List<String> changedFeilds = changes(ticket, input);
		if (changedFeilds.isEmpty()) return ticket.detail(true);

		// purani category inactive ho sakti hai, sirf nayi select karne pe check karo
		var category = ticket.category;
		if (changedFeilds.contains("categoryId")) {
			category =  categories.requireActive(workspaceId, input.categoryId());
		}
		ticket.edit(category, input);
		events.append(caller, id, "UPDATED", Map.of("changed", changedFeilds));
		return ticket.detail(true);
	}

	// MySQL TEXT holds up to 65,535 bytes.
	private boolean exceedsTextLimit(String text) {
		return text != null && text.getBytes(StandardCharsets.UTF_8).length > 65535;
	}

	private void validate(TicketInput input) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (var violation : validator.validate(input)) {
			errors.putIfAbsent(violation.getPropertyPath().toString(),violation.getMessage());
		}
		if (exceedsTextLimit(input.description())) {
			errors.put("description", "Description overflow");
		}
		if(input.dueAt() != null) {
			int year = input.dueAt().atZone(ZoneOffset.UTC).getYear();
			if (year < 1000 || year > 9999) errors.put("dueAt", "Choose a year from 1000 through 9999.");
		}
		if (!errors.isEmpty()) {
			throw ApiException.validation(errors);
		}
	}

	private List<String> changes(Ticket before, TicketInput after) {
		List<String> changed = new ArrayList<>();
		if(!before.title.equals(after.title())) changed.add("title");
		if (!before.description.equals(after.description())) changed.add("description");
		if (!after.categoryId().equals(before.category.getId())) changed.add("categoryId");
		if (!before.priority.equals(after.priority())) changed.add("priority");
		if (!before.customerName.equals(after.customerName())) changed.add("customerName");
		if (!Objects.equals(before.customerEmail, after.customerEmail())) changed.add("customerEmail");
		if (!Objects.equals(before.dueAt, after.dueAt())) changed.add("dueAt");
		return changed;
	}
}
