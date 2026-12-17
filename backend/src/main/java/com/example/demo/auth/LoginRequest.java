package com.example.demo.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record LoginRequest(
		@NotBlank @Email @Size(max = 255) String email,
		@NotBlank @Size(max = 72) String password) {

	LoginRequest {
		if (email != null) email = email.strip();
	}
}
