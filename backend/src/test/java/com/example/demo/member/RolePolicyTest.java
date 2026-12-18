package com.example.demo.member;

import static com.example.demo.member.Role.ADMIN;
import static com.example.demo.member.Role.AGENT;
import static com.example.demo.member.Role.OWNER;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RolePolicyTest {

	@Test
	void onlyOwnersCanChangeNonOwnerRoles() {
		assertTrue(RolePolicy.canChangeRole(OWNER, ADMIN));
		assertTrue(RolePolicy.canChangeRole(OWNER, AGENT));
		assertFalse(RolePolicy.canChangeRole(OWNER, OWNER));
		assertFalse(RolePolicy.canChangeRole(ADMIN, AGENT));
		assertFalse(RolePolicy.canChangeRole(AGENT, ADMIN));
	}

	@Test
	void ownersManageNonOwnersAndAdminsManageOnlyAgents() {
		assertTrue(RolePolicy.canManage(OWNER, ADMIN));
		assertTrue(RolePolicy.canManage(OWNER, AGENT));
		assertTrue(RolePolicy.canManage(ADMIN, AGENT));
		assertFalse(RolePolicy.canManage(ADMIN, ADMIN));
		for (Role role : Role.values()) {
			assertFalse(RolePolicy.canManage(role, OWNER));
			assertFalse(RolePolicy.canManage(AGENT, role));
		}
	}
}
