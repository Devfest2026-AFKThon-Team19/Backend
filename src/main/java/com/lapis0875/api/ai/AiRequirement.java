package com.lapis0875.api.ai;

/** {@code category} is the AI's value ({@code REQUIRED} / {@code PREFERRED}); the BE maps it. */
public record AiRequirement(
		String text,
		String category) {
}
