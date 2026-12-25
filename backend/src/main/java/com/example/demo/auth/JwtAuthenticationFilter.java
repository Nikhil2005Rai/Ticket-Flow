package com.example.demo.auth;

import java.io.IOException;
import java.util.List;

import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.util.WebUtils;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private final SessionCookie session;
	private final UserRepository users;
	private final HandlerExceptionResolver errors;

	public JwtAuthenticationFilter(SessionCookie session, UserRepository users, HandlerExceptionResolver errors) {
		this.session = session;
		this.users = users;
		this.errors = errors;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain chain) throws ServletException, IOException {
		try {
			authenticate(request);
		} catch (RuntimeException ex) {
			errors.resolveException(request, response, null, ex);
			return;
		}
		chain.doFilter(request, response);
	}

	private void authenticate(HttpServletRequest request) {
		Cookie cookie = WebUtils.getCookie(request, SessionCookie.NAME);
		if (cookie == null) return;

		Long userId = session.readUserId(cookie.getValue());
		if (userId == null) return;

		User user = users.findById(userId).orElse(null);
		if (user == null) return;

		AuthUser principal = AuthUser.from(user);
		var authentiction = UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of());
		SecurityContextHolder.getContext().setAuthentication(authentiction);
	}
}
