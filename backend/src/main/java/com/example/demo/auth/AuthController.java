package com.example.demo.auth;

import com.example.demo.common.ApiException;
import com.nimbusds.jose.JOSEException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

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

	@GetMapping("/csrf")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void csrf(CsrfToken token) {
		token.getToken();
	}

	@PostMapping("/register")
	ResponseEntity<AuthUser> register(@Valid @RequestBody RegisterRequest request) throws JOSEException {
		return signedIn(auth.register(request.name(), request.email(), request.password()), HttpStatus.CREATED);
	}

	@PostMapping("/login")
	ResponseEntity<AuthUser> login(@Valid @RequestBody LoginRequest request) throws JOSEException {
		return signedIn(auth.login(request.email(), request.password()), HttpStatus.OK);
	}

	@GetMapping("/me")
	AuthUser me(@AuthenticationPrincipal AuthUser user) {
		if (user == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Please sign in.");
		}
		return user;
	}

	@PostMapping("/logout")
	ResponseEntity<Void> logout() {
		return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, session.clear().toString()).build();
	}

	private ResponseEntity<AuthUser> signedIn(AuthUser user, HttpStatus status) throws JOSEException {
		return ResponseEntity.status(status)
				.header(HttpHeaders.SET_COOKIE, session.issue(user.id()).toString()).body(user);
	}
}
