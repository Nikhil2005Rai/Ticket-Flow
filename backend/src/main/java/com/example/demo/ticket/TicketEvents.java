package com.example.demo.ticket;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.example.demo.common.MemberContext;
import com.example.demo.member.Member;
import com.example.demo.member.MemberRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
class TicketEvents {

	private final TicketEventRepository events;
	private final MemberRepository members;

	TicketEvents(TicketEventRepository events, MemberRepository members) {
		this.events = events;
		this.members = members;
	}

	TicketEvent append(MemberContext caller, long id, String type, Map<String, ?> payload) {
		Member actor = members.getReferenceById(caller.memberId());
		return events.save(new TicketEvent(caller.workspaceId(), id, actor, type, payload));
	}

	void deleteForTicket(long workspaceId, long ticketId) {
		events.deleteForTicket(workspaceId, ticketId);
	}

	TicketView.Event comment(MemberContext caller, long id, String body) {
		var event = append(caller, id, "COMMENT_ADDED", Map.of("body", body));
		return view(event, null, null);
	}

	TicketView.Page<TicketView.Event> list(long workspaceId, long id, int page, int size) {
		var pageRequest = PageRequest.of(page,size);
		var result = events.timeline(workspaceId, id, pageRequest);
		var names = assigneeNames(workspaceId, result);

		var items = new ArrayList<TicketView.Event>();
		for (TicketEvent event : result) {
			String assigneeName = names.get(event.memberId("assigneeMemberId"));
			String oldName = names.get(event.memberId("previousAssigneeMemberId"));
			items.add(view(event, assigneeName, oldName));
		}
		return new TicketView.Page<>(items, page, size, result.getTotalElements());
	}

	// har event ke liye alag query nahi chahiye, inactive members ke naam bhi yahin le lo
	private Map<Long, String> assigneeNames(long workspaceId, Iterable<TicketEvent> page) {
		Set<Long> ids = new HashSet<>();
		for (TicketEvent event : page) {
			Long assignedTo = event.memberId("assigneeMemberId");
			Long previosId = event.memberId("previousAssigneeMemberId");
			if (assignedTo != null) ids.add(assignedTo);
			if (previosId != null) ids.add(previosId);
		}

		Map<Long, String> names = new HashMap<>();
		if (ids.isEmpty()) return names;
		for (Member member : members.membersById(workspaceId, ids)) {
			names.put(member.getId(), member.getUser().getName());
		}
		return names;
	}

	private TicketView.Event view(TicketEvent event, String assigned, String previous) {
		return new TicketView.Event(event.id, event.eventType, event.payload, TicketView.person(event.actor),
				assigned, previous, event.createdAt);
	}
}
