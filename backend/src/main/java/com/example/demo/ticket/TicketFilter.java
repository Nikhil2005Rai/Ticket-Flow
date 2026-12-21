package com.example.demo.ticket;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;

record TicketFilter(
		@Pattern(regexp = "all|queue|mine") String view,
		List<@NotNull @Pattern(regexp = "OPEN|ASSIGNED|ACCEPTED|IN_PROGRESS|ON_HOLD|RESOLVED|CLOSED") String> status,
		List<@NotNull @Pattern(regexp = TicketFilter.PRIORITIES) String> priority,
		List<@NotNull @Positive Long> categoryId,
		@Positive Long assignedMemberId,
		Boolean overdue,
		@Size(max = 255) String q,
		@DateTimeFormat(iso = ISO.DATE_TIME) Instant createdFrom,
		@DateTimeFormat(iso = ISO.DATE_TIME) Instant createdTo,
		@Pattern(regexp = "createdAt|priority|status|dueAt|updatedAt|title") String sort,
		@Pattern(regexp = "asc|desc") String dir,
		@Min(0) Integer page,
		@Min(1) @Max(100) Integer size) {

	static final String PRIORITIES = "LOW|MEDIUM|HIGH|CRITICAL";

	TicketFilter {
		if(view == null) view = "all";
		if (sort == null) sort = "createdAt";
		if (dir == null) dir = "desc";
		if (page == null) page= 0;
		if (size == null) size = 20;

		q = q == null || q.isBlank() ? null : q.strip();
		if(status == null) status = List.of();
		if (priority == null) priority = List.of();
		if (categoryId == null) categoryId = List.of();
	}

	// searching for 42 should find ticket #42 too
	Long searchId() {
		if (q == null || !q.matches("[0-9]+")) return null;
		try {
			return Long.valueOf(q);
		} catch (NumberFormatException ignored) {
			return null;
		}
	}

	PageRequest pagination() {
		Sort order;
		if(view.equals("queue")) {
			// priority aur time same ho toh id se order fix rahega, warna page badalne pe ticket repeat ho sakta hai
			order = Sort.by(Sort.Order.desc("priority"),
					Sort.Order.asc("createdAt"), Sort.Order.asc("id"));
		} else {
			var sortDireciton = Sort.Direction.fromString(dir);
			order =  Sort.by(sortDireciton, sort, "id");
		}

		return PageRequest.of(page, size, order);
	}
}
