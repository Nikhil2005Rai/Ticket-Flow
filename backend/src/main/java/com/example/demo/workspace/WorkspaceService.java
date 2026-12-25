package com.example.demo.workspace;

import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.common.WorkspaceAccess;
import com.example.demo.member.Member;
import com.example.demo.member.MemberRepository;
import com.example.demo.member.Role;
import com.example.demo.ticket.WorkspaceHubQueries;
import com.example.demo.user.UserRepository;

@Service
@Transactional(readOnly = true)
class WorkspaceService {

	private final WorkspaceRepository workspaces;
	private final MemberRepository members;
	private final UserRepository users;
	private final WorkspaceAccess access;
	private final WorkspaceHubQueries hub;
	private final EntityManager em;

	WorkspaceService(WorkspaceRepository workspaces, MemberRepository members,
			UserRepository users, WorkspaceAccess access, WorkspaceHubQueries hub, EntityManager em) {
		this.workspaces = workspaces;
		this.members = members;
		this.users = users;
		this.access = access;
		this.hub = hub;
		this.em = em;
	}

	List<WorkspaceListItem> list() {
		long userId = access.userId();
		List<Member> joined = members.joinedBy(userId);
		return hub.list(userId, joined);
	}

	@Transactional
	WorkspaceView create(String name, String description) {
		long userId = access.userId();
		String urlName = slug(name);
		Workspace workspace = workspaces.save(new Workspace(name, urlName, description));
		var owner = users.getReferenceById(userId);
		members.save(new Member(workspace,owner,Role.OWNER));

		return WorkspaceView.of(workspace, Role.OWNER, false);
	}

	WorkspaceView get(long workspaceId) {
		var caller = access.require(workspaceId);
		Workspace workspace = workspaces.findById(workspaceId).orElseThrow();
		return WorkspaceView.of(workspace, caller.role(), caller.available());
	}

	@Transactional
	WorkspaceView edit(long workspaceId, String name, String description) {
		var caller = access.require(workspaceId, Role.OWNER);
		Workspace workspace = workspaces.findById(workspaceId).orElseThrow();
		workspace.update(name, description);
		return WorkspaceView.of(workspace, caller.role(), caller.available());
	}

	@Transactional
	void delete(long id) {
		access.require(id, Role.OWNER);
		// pehle events hatao phir tickets, user ka account dusre workspaces me bhi ho sakta hai
		em.createQuery("delete from TicketEvent where workspaceId = :id").setParameter("id", id).executeUpdate();
		em.createQuery("delete from Ticket where workspaceId = :id").setParameter("id", id).executeUpdate();
		em.createQuery("delete from Category where workspaceId = :id").setParameter("id", id).executeUpdate();
		em.createQuery("delete from Invitation where workspace.id = :id").setParameter("id", id).executeUpdate();
		em.createQuery("delete from Member where workspace.id = :id").setParameter("id", id).executeUpdate();
		workspaces.deleteById(id);
	}

	private String slug(String name) {
		String base = name.toLowerCase();
		base = base.replaceAll("[^a-z0-9]+", "-");
		base = base.replaceAll("^-|-$", "");
		if (base.isEmpty()) base = "workspace";

		String candiate = base.substring(0, Math.min(80, base.length()));
		while (workspaces.existsBySlug(candiate)) {
			String suffix = UUID.randomUUID().toString().substring(0,8);
			// 80 me se 8 suffix ke aur 1 dash ke liye chhoda hai
			candiate = base.substring(0, Math.min(71, base.length())) + "-" + suffix;
		}
		return candiate;
	}
}
