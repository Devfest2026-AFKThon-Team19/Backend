package com.lapis0875.api.common;

/** A rule checked in the service; answers 400 with exactly one {@code errors} entry for {@code field}. */
public class InvalidRequestException extends RuntimeException {

	private final String field;

	public InvalidRequestException(String field, String message) {
		super(message);
		this.field = field;
	}

	public String field() {
		return field;
	}
}
