package com.example.demo.common;

import java.util.LinkedHashMap;
import java.util.Map;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ApiErrorHandler {

	record ApiError(String code, String message, Map<String, String> fieldErrors) {}

	private ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
		return ResponseEntity.status(status).body(new ApiError(code, message, Map.of()));
	}

	@ExceptionHandler(ApiException.class)
	ResponseEntity<ApiError> handle(ApiException error) {
		return ResponseEntity.status(error.status).body(new ApiError(error.code, error.getMessage(), error.fieldErrors));
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ApiError> conflict(DataIntegrityViolationException ex) {
		if (!(ex.getCause() instanceof ConstraintViolationException cause)) return internalError();
		String key = cause.getConstraintName();
		if (key == null) return internalError();

		// kabhi MySQL table ka naam bhi bhejta hai, last dot ke baad wali key chahiye
		key = key.substring(key.lastIndexOf('.') + 1);
		if (key.equals("uq_users_email")) {
			String message = "This email is already registered.";
			return handle(new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", message, Map.of("email", message)));
		}
		if (key.equals("uq_categories_ws_name")) {
			return handle(new ApiException(HttpStatus.CONFLICT, "CATEGORY_NAME_TAKEN",
					"Category name already exists.", Map.of("name", "Choose a different category name.")));
		}
		if (key.equals("uq_members_ws_user")) return handle(ApiException.alreadyMember());
		if (key.equals("uq_tickets_one_active_per_user")) return handle(ApiException.agentBusy());
		return internalError();
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiError> validationError(MethodArgumentNotValidException invalid) {
		Map<String, String> feildErrors = new LinkedHashMap<>();
		for (var error : invalid.getBindingResult().getFieldErrors()) {
			feildErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		return handle(ApiException.validation(feildErrors));
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiError> fallback(Exception ex) {
		if (ex instanceof AuthenticationException) {
			return error(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Please sign in.");
		}
		if (ex instanceof AccessDeniedException) {
			return error(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied.");
		}
		if (ex instanceof HttpMessageNotReadableException) {
			return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Expected a valid JSON request.");
		}
		if (ex instanceof ErrorResponse response && response.getStatusCode() instanceof HttpStatus status
				&& status.is4xxClientError()) {
			return error(status, status.name(), status.getReasonPhrase());
		}
		return internalError();
	}

	private ResponseEntity<ApiError> internalError() {
		return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong.");
	}
}
