package com.example.demo.ticket;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import com.example.demo.member.Member;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "ticket_events")
class TicketEvent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;
	long workspaceId;
	long ticketId;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "actor_member_id")
	Member actor;
	String eventType;
	@JdbcTypeCode(SqlTypes.JSON)
	Map<String, ?> payload;
	Instant createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);

	protected TicketEvent() {}

	TicketEvent(long workspaceId, long ticketId, Member actor, String type, Map<String, ?> payload) {
		this.workspaceId = workspaceId;
		this.ticketId = ticketId;
		this.actor = actor;
		eventType = type;
		this.payload = payload;
	}

	Long memberId(String key) {
		Object value = payload.get(key);
		return value instanceof Number number ? number.longValue() : null;
	}
}
