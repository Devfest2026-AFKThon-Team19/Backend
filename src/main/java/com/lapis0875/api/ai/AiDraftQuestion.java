package com.lapis0875.api.ai;

/** A non-null {@code previousText} asks the AI to shorten that draft to at most {@code targetChars}. */
public record AiDraftQuestion(
		String questionId,
		String text,
		Integer targetChars,
		String previousText) {
}
