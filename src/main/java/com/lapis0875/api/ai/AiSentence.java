package com.lapis0875.api.ai;

/** {@code sourceType} is the AI's value; an unknown type or {@code sourceId} becomes {@code NONE} in the BE. */
public record AiSentence(
		String text,
		String sourceType,
		String sourceId) {
}
