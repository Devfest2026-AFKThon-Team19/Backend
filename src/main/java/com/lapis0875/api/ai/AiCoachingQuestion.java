package com.lapis0875.api.ai;

/**
 * {@code cardIndex} is a 0-based index into {@link AiAnalysis#cards()}; {@code field} is the AI's value
 * ({@code SITUATION} / {@code ROLE} / {@code ACTION} / {@code RESULT}); the BE maps it.
 */
public record AiCoachingQuestion(
		Integer cardIndex,
		String field,
		String question) {
}
