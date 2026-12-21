package com.example.demo.ticket;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class TicketStateMachine {

	private static final Set<String> ACTIVE = Set.of("ASSIGNED", "ACCEPTED", "IN_PROGRESS", "ON_HOLD");
	private static final Map<String, Set<String>> FROM = Map.of(
			"assign", Set.of("OPEN"),
			"unassign", ACTIVE,
			"reassign", ACTIVE);

	private TicketStateMachine() {}

	static Optional<String> transition(String status, String action) {
		if (!FROM.getOrDefault(action, Set.of()).contains(status)) return Optional.empty();
		return Optional.of(action.equals("unassign") ? "OPEN" : "ASSIGNED");
	}
}
