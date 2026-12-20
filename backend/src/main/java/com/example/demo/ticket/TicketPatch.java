package com.example.demo.ticket;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import org.springframework.http.HttpStatus;

import com.example.demo.common.ApiException;
import com.fasterxml.jackson.annotation.JsonAnySetter;

// PATCH me dueAt na bheja toh purani date rahegi, null bheja toh hat jayegi
class TicketPatch {

	private final Set<String> fields = new HashSet<>();
	private String title;
	private String description;
	private Long categoryId;
	private String priority;
	private String customerName;
	private String customerEmail;
	private Instant dueAt;
	private boolean unknownField;

	public void setTitle(String value) { title= value; fields.add("title"); }
	public void setDescription(String value) { description = value; fields.add("description"); }
	public void setCategoryId(Long value) { categoryId = value; fields.add("categoryId"); }
	public void setPriority(String value) { priority = value; fields.add("priority"); }
	public void setCustomerName(String value) { customerName= value; fields.add("customerName"); }
	public void setCustomerEmail(String value) { customerEmail = value; fields.add("customerEmail"); }
	public void setDueAt(Instant value) { dueAt = value; fields.add("dueAt"); }

	@JsonAnySetter
	void unknown(String name,Object value) {
		unknownField =  true;
	}

	TicketInput applyTo(Ticket ticket) {
		if(unknownField) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "This field cannot be edited.");
		}
		return new TicketInput(
				fields.contains("title") ? title : ticket.title,
				fields.contains("description") ? description : ticket.description,
				fields.contains("categoryId") ? categoryId : ticket.category.getId(),
				fields.contains("priority") ? priority : ticket.priority,
				fields.contains("customerName") ? customerName : ticket.customerName,
				fields.contains("customerEmail") ? customerEmail : ticket.customerEmail,
				fields.contains("dueAt") ? dueAt : ticket.dueAt);
	}
}
