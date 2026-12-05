package com.lapis0875.api.common;

/** The AI call failed; answers 502 with the {@link Reason} as the {@code reason} property. */
public class AiUnavailableException extends RuntimeException {

	public enum Reason {
		/** Read timeout. */
		TIMEOUT,
		/** HTTP 4xx/5xx or a connection error. */
		UPSTREAM_ERROR,
		/** A status other than {@code completed}, a refusal, no output text, or unparseable JSON. */
		INVALID_OUTPUT
	}

	private final Reason reason;

	public AiUnavailableException(Reason reason, String message) {
		super(message);
		this.reason = reason;
	}

	public AiUnavailableException(Reason reason, String message, Throwable cause) {
		super(message, cause);
		this.reason = reason;
	}

	public Reason reason() {
		return reason;
	}
}
