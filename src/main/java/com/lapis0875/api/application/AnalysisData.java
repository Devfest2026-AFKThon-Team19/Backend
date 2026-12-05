package com.lapis0875.api.application;

import java.util.List;

/** The analysis part of an application, stored as JSON in {@code Application.analysisJson}. */
public record AnalysisData(
		String deadlineSourceText,
		List<QuestionResponse> questions,
		List<RequirementResponse> requirements,
		List<ExperienceCardResponse> cards,
		List<CoachingQuestionResponse> coachingQuestions) {
}
