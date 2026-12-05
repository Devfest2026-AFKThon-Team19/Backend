package com.lapis0875.api.ai;

/** {@code sourceType} is {@code CARD} or {@code ANSWER}; {@code sourceId} a {@code c…} or {@code cq…} id. */
public record AiSource(
		String sourceType,
		String sourceId,
		String text) {
}
