package com.example.demo.auth;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.common.ApiException;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;

@Service
class AuthService {

	private final UserRepository users;
	private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();

	AuthService(UserRepository users) {
		this.users= users;
	}

	@Transactional
	AuthUser register(String name,String email, String password) {
		if(tooLong(password)) {
			throw ApiException.validation(Map.of("password", "Password must fit within 72 bytes."));
		}

		User user = new User(name, email.toLowerCase(), passwords.encode(password));
		return AuthUser.from(users.saveAndFlush(user));
	}

	AuthUser login(String email, String password) {
		User user =  users.findByEmail(email.toLowerCase()).orElse(null);
		if(user == null || tooLong(password) || !passwords.matches(password, user.getPasswordHash())) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Incorrect email or password.");
		}

		return AuthUser.from(user);
	}

	private boolean tooLong(String password) {
		// BCrypt limits passwords to 72 bytes.
		return password.getBytes().length > 72;
	}
}
