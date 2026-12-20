package com.example.demo.ticket;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

record TicketInput(
		@NotBlank @Size(max = 150) String title,
		@NotBlank String description,
		@NotNull @Positive Long categoryId,
		@NotBlank @Pattern(regexp = TicketFilter.PRIORITIES, message = "Choose a valid priority.") String priority,
		@NotBlank @Size(max = 100) String customerName,
		@Email @Size(max = 255) String customerEmail,
		Instant dueAt) {

	TicketInput {
		if(title != null) title = title.strip();
		if (description != null) description = description.strip();
		if (customerName != null) customerName= customerName.strip();
		if(customerEmail != null) {
			customerEmail = customerEmail.isBlank() ? null : customerEmail.strip().toLowerCase();
		}

		if (dueAt != null) dueAt = dueAt.truncatedTo(ChronoUnit.MICROS);
	}
}
