package com.example.demo.workspace;

import com.example.demo.member.Role;

record WorkspaceView(long id, String name, String slug, String description, Role role, boolean available) {

	static WorkspaceView of(Workspace workspace, Role role, boolean available) {
		return new WorkspaceView(workspace.getId(), workspace.getName(), workspace.getSlug(),
				workspace.getDescription(), role, available);
	}
}
