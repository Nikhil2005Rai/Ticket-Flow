package com.example.demo.workspace;

import java.time.Instant;
import java.util.Map;

import com.example.demo.member.MemberView.MyTicket;
import com.example.demo.member.Role;

public record WorkspaceListItem(long id, String name, String slug, String description, Role role,
		boolean available, Instant lastActivityAt, Map<String, Integer> stats, MyTicket myCurrentTicket) {}
