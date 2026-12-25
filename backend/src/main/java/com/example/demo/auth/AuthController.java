package com.example.demo.auth;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nimbusds.jose.JOSEException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/auth")
class AuthController {

	record LoginRequest(@NotBlank @Email @Size(max = 255) String email,
			@NotBlank @Size(max = 72) String password) {
		LoginRequest {
			if (email != null) email = email.strip();
		}
	}

	record RegisterRequest(@NotBlank @Size(max = 100) String name,
			@NotBlank @Email @Size(max = 255) String email,
			@NotBlank @Size(min = 8, max = 72) String password) {
		RegisterRequest {
			if (name != null) name = name.strip();
			if (email != null) email = email.strip();
		}
	}

	private final AuthService auth;
	private final SessionCookie session;

	AuthController(AuthService auth, SessionCookie session) {
		this.auth = auth;
		this.session = session;
	}

	@PostMapping("/register")
	ResponseEntity<AuthUser> register(@Valid @RequestBody RegisterRequest request) throws JOSEException {
		AuthUser user = auth.register(request.name(), request.email(), request.password());
		return signedIn(user, HttpStatus.CREATED);
	}

	@PostMapping("/login")
	ResponseEntity<AuthUser> login(@Valid @RequestBody LoginRequest request) throws JOSEException {
		AuthUser user = auth.login(request.email(), request.password());
		return signedIn(user, HttpStatus.OK);
	}

	@GetMapping("/me")
	AuthUser me(@AuthenticationPrincipal AuthUser user) {
		return user;
	}

	@PostMapping("/logout")
	ResponseEntity<Void> logout() {
		String cookie = session.clear().toString();
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie).build();
	}

	private ResponseEntity<AuthUser> signedIn(AuthUser user, HttpStatus status) throws JOSEException {
		String cookie = session.issue(user.id()).toString();
		return ResponseEntity.status(status).header(HttpHeaders.SET_COOKIE, cookie).body(user);
	}
}
