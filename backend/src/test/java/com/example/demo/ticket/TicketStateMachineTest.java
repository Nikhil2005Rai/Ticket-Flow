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
	void agentCanWorkHoldResumeAndResolveThenManagerCanClose() {
		assertEquals(Optional.of("ACCEPTED"), transition("ASSIGNED", "accept"));
		assertEquals(Optional.of("IN_PROGRESS"), transition("ACCEPTED", "start"));
		assertEquals(Optional.of("ON_HOLD"), transition("IN_PROGRESS", "hold"));
		assertEquals(Optional.of("IN_PROGRESS"), transition("ON_HOLD", "resume"));
		assertEquals(Optional.of("RESOLVED"), transition("IN_PROGRESS", "resolve"));
		assertEquals(Optional.of("CLOSED"), transition("RESOLVED", "close"));
	}

	@Test
	void declineAndReopenReturnToQueue() {
		assertEquals(Optional.of("OPEN"), transition("ASSIGNED", "decline"));
		assertEquals(Optional.of("OPEN"), transition("RESOLVED", "reopen"));
		assertEquals(Optional.of("OPEN"), transition("CLOSED", "reopen"));
	}

	@Test
	void rejectsSkippedStepsAndInvalidReturnsToQueue() {
		assertTrue(transition("OPEN", "accept").isEmpty());
		assertTrue(transition("ASSIGNED", "start").isEmpty());
		assertTrue(transition("ACCEPTED", "decline").isEmpty());
		assertTrue(transition("ON_HOLD", "resolve").isEmpty());
		assertTrue(transition("IN_PROGRESS", "close").isEmpty());
		assertTrue(transition("CLOSED", "resume").isEmpty());
		assertTrue(transition("OPEN", "reopen").isEmpty());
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
