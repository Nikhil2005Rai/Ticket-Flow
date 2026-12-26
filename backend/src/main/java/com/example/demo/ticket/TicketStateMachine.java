package com.example.demo.ticket;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

final class TicketStateMachine {

	static final Set<String> ACTIVE = Set.of("ASSIGNED", "ACCEPTED", "IN_PROGRESS", "ON_HOLD");
	private static final List<String> AGENT = List.of("accept", "decline", "start", "resolve", "hold", "resume");
	private static final List<String> MANAGER = List.of("assign", "reassign", "unassign", "close", "reopen");

	private TicketStateMachine() {}

	static Optional<String> transition(String status, String action) {
		String next = switch (action) {
			case "assign" -> status.equals("OPEN") ? "ASSIGNED" : null;
			case "reassign" -> ACTIVE.contains(status) ? "ASSIGNED" : null;
			case "unassign" -> ACTIVE.contains(status) ? "OPEN" : null;
			case "accept" -> status.equals("ASSIGNED") ? "ACCEPTED" : null;
			case "decline" -> status.equals("ASSIGNED") ? "OPEN" : null;
			case "start" -> status.equals("ACCEPTED") ? "IN_PROGRESS" : null;
			case "hold" -> status.equals("IN_PROGRESS") ? "ON_HOLD" : null;
			case "resume" -> status.equals("ON_HOLD") ? "IN_PROGRESS" : null;
			case "resolve" -> status.equals("IN_PROGRESS") ? "RESOLVED" : null;
			case "close" -> status.equals("RESOLVED") ? "CLOSED" : null;
			case "reopen" -> status.equals("RESOLVED") || status.equals("CLOSED") ? "OPEN" : null;
			default -> null;
		};
		return Optional.ofNullable(next);
	}

	static boolean requiresOtherRole(boolean manager, String action) {
		return manager ? AGENT.contains(action) : MANAGER.contains(action);
	}

	static List<String> allowedActions(String status, boolean manager) {
		if (!manager && status.equals("OPEN")) return List.of();
		List<String> allowedActons = new ArrayList<>();
		if (!status.equals("CLOSED")) {
			if (manager) allowedActons.add("edit");
			allowedActons.add("comment");
		}
		// button tabhi dikhe jab is status se wo action ho sake
		for (String action : manager ? MANAGER : AGENT) {
			if (transition(status, action).isPresent()) allowedActons.add(action);
		}
		if (manager) allowedActons.add("delete");
		return allowedActons;
	}
}
