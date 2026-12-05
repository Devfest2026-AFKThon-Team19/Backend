package com.lapis0875.api.ai;

import java.util.List;

/** {@code requirementIndexes} are 0-based indexes into {@link AiAnalysis#requirements()}. */
public record AiCard(
		String title,
		String situation,
		String role,
		String action,
		String result,
		List<Integer> requirementIndexes) {
}
