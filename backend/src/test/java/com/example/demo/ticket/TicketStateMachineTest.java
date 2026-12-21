package com.example.demo.ticket;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import static com.example.demo.ticket.TicketStateMachine.transition;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketStateMachineTest {

	@Test
	void openCanOnlyBeAssigned() {
		assertEquals(Optional.of("ASSIGNED"), transition("OPEN", "assign"));
		assertTrue(transition("OPEN", "unassign").isEmpty());
		assertTrue(transition("OPEN", "reassign").isEmpty());
		assertTrue(transition("OPEN", "unknown").isEmpty());
	}

	@Test
	void activeCanBeUnassignedOrReassigned() {
		for (String status : List.of("ASSIGNED", "ACCEPTED", "IN_PROGRESS", "ON_HOLD")) {
			assertTrue(transition(status, "assign").isEmpty());
			assertEquals(Optional.of("OPEN"), transition(status, "unassign"));
			assertEquals(Optional.of("ASSIGNED"), transition(status, "reassign"));
		}
	}

	@Test
	void resolvedAndClosedCannotChangeAssignment() {
		for (String status : List.of("RESOLVED", "CLOSED")) {
			for (String action : List.of("assign", "unassign", "reassign")) {
				assertTrue(transition(status, action).isEmpty());
			}
		}
	}
}
