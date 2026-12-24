package com.example.demo.ticket;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class DashboardController {

	private final DashboardService dashboards;

	DashboardController(DashboardService dashboards) {
		this.dashboards = dashboards;
	}

	@GetMapping("/api/workspaces/{workspaceId}/dashboard")
	DashboardService.Dashboard get(@PathVariable long workspaceId) {
		return dashboards.get(workspaceId);
	}
}
