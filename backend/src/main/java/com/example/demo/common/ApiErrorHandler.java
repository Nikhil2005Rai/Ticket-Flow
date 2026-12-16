package com.example.demo.common;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ApiErrorHandler {

	record ApiError(String code, String message, Map<String, String> fieldErrors, String requestId) {}

	@ExceptionHandler(ApiException.class)
	ResponseEntity<ApiError> handle(ApiException error, HttpServletRequest request) {
		return ResponseEntity.status(error.status).body(new ApiError(error.code, error.getMessage(),
				error.fieldErrors, (String) request.getAttribute("requestId")));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ResponseEntity<ApiError> badRequest(HttpServletRequest request) {
		return handle(new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Expected a valid JSON request."), request);
	}

	@ExceptionHandler(AuthenticationException.class)
	ResponseEntity<ApiError> unauthorized(HttpServletRequest request) {
		return handle(new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Please sign in."), request);
	}

	@ExceptionHandler(CsrfException.class)
	ResponseEntity<ApiError> csrf(HttpServletRequest request) {
		return handle(new ApiException(HttpStatus.FORBIDDEN, "INVALID_CSRF_TOKEN", "Reload the page and try again."), request);
	}

	@ExceptionHandler(AccessDeniedException.class)
	ResponseEntity<ApiError> forbidden(HttpServletRequest request) {
		return handle(new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied."), request);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ApiError> conflict(DataIntegrityViolationException error, HttpServletRequest request) {
		return handle(databaseError(error), request);
	}

	private ApiException databaseError(DataIntegrityViolationException error) {
		if (!(error.getCause() instanceof ConstraintViolationException cause)) return internalError();
		String name = cause.getConstraintName();
		if (name == null) return internalError();

		// kabhi MySQL table ka naam bhi bhejta hai, last dot ke baad wali key chahiye
		return switch (name.substring(name.lastIndexOf('.') + 1)) {
			case "uq_users_email" -> new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN",
					"This email is already registered.", Map.of("email", "This email is already registered."));
			case "uq_categories_ws_name" -> new ApiException(HttpStatus.CONFLICT, "CATEGORY_NAME_TAKEN",
					"Category name already exists.", Map.of("name", "Choose a different category name."));
			case "uq_members_ws_user" -> ApiException.alreadyMember();
			case "uq_tickets_one_active_per_user" -> ApiException.agentBusy();
			default -> internalError();
		};
	}

	private ApiException internalError() {
		return new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong.");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<ApiError> validationError(MethodArgumentNotValidException invalid, HttpServletRequest request) {
		Map<String, String> feildErrors = new LinkedHashMap<>();
		for (var error : invalid.getBindingResult().getFieldErrors()) {
			feildErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		return handle(new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Check the highlighted fields.", feildErrors), request);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ApiError> fallback(Exception error, HttpServletRequest request) {
		if (error instanceof ErrorResponse response && response.getStatusCode() instanceof HttpStatus status
				&& status.is4xxClientError()) {
			return handle(new ApiException(status, status.name(), status.getReasonPhrase()), request);
		}
		return handle(internalError(), request);
	}
}
