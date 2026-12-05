package com.lapis0875.api.ai;

import java.util.List;

/** Raw analysis from the AI; {@code deadline} is an ISO date string or null. */
public record AiAnalysis(
		String companyName,
		String positionTitle,
		String deadline,
		String deadlineSourceText,
		List<AiQuestion> questions,
		List<AiRequirement> requirements,
		List<AiCard> cards,
		List<AiCoachingQuestion> coachingQuestions) {
}
