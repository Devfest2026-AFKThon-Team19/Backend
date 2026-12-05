package com.lapis0875.api.common;

/** A missing application id, or another user's: both answer 404 with the same body. */
public class ApplicationNotFoundException extends RuntimeException {

	public ApplicationNotFoundException(Long id) {
		super("Application " + id + " not found");
	}
}
