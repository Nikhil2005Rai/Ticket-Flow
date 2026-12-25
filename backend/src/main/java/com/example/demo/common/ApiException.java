package com.example.demo.common;

import java.util.Map;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {

	final HttpStatus status;
	final String code;
	final Map<String, String> fieldErrors;

	public ApiException(HttpStatus status, String code, String message) {
		this(status, code, message, Map.of());
	}

	public ApiException(HttpStatus status, String code, String message, Map<String, String> fieldErrors) {
		super(message);
		this.status = status;
		this.code = code;
		this.fieldErrors = fieldErrors;
	}

	public static ApiException forbidden(String message) {
		return new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
	}

	public static ApiException validation(Map<String, String> fields) {
		return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Check the highlighted fields.", fields);
	}

	public static ApiException invalidField(String field, String message) {
		return new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message, Map.of(field, message));
	}

	public static ApiException agentBusy() {
		return new ApiException(HttpStatus.CONFLICT, "AGENT_BUSY", "This agent already has an active ticket.");
	}

	public static ApiException alreadyMember() {
		return new ApiException(HttpStatus.CONFLICT, "ALREADY_MEMBER",
				"You already belong to this workspace. If your access is inactive, ask an admin to reactivate it.");
	}
}
