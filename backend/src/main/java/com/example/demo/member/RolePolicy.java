package com.example.demo.member;

public final class RolePolicy {

	private RolePolicy() {}

	public static boolean canManage(Role caller, Role target) {
		return switch (caller) {
			case OWNER -> target != Role.OWNER;
			case ADMIN -> target == Role.AGENT;
			case AGENT -> false;
		};
	}

	static boolean canChangeRole(Role caller, Role target) {
		return caller == Role.OWNER && target != Role.OWNER;
	}
}
