package com.example.demo.common;

import com.example.demo.member.Role;

public record MemberContext(long workspaceId, long memberId, long userId, Role role, boolean available) {}
