package com.example.demo.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

import com.example.demo.common.ApiException;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuthService {

	private final UserRepository users;
	private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
	// Run BCrypt even when the email is unknown.
	private final String dummyHash = passwords.encode("invalid");

	AuthService(UserRepository users) {
		this.users= users;
	}

	@Transactional
	AuthUser register(RegisterRequest request) {
		String email = request.email().toLowerCase(Locale.ROOT);
		if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Check the highlighted fields.",
					Map.of("password", "Password must fit within 72 UTF-8 bytes."));
		}
		if (users.existsByEmail(email)) throw emailTaken();

		User user = new User(request.name(), email, passwords.encode(request.password()));
		try {
			return AuthUser.from(users.saveAndFlush(user));
		} catch (DataIntegrityViolationException ex) {
			// Another request can register the same email between the lookup and insert.
			if (ex.getCause() instanceof ConstraintViolationException violation
					&& violation.getConstraintName() != null
					&& violation.getConstraintName().endsWith("uq_users_email")) {
				throw emailTaken();
			}
			throw ex;
		}
	}

	AuthUser login(LoginRequest request) {
		User user = users.findByEmail(request.email().toLowerCase(Locale.ROOT)).orElse(null);
		String hash = user == null ? dummyHash : user.getPasswordHash();
		if (request.password().getBytes(StandardCharsets.UTF_8).length > 72
				|| !passwords.matches(request.password(), hash) || user == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Incorrect email or password.");
		}
		return AuthUser.from(user);
	}

	private ApiException emailTaken() {
		String message = "This email is already registered.";
		return new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", message, Map.of("email", message));
	}
}
