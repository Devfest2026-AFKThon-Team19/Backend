package com.lapis0875.api.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record ApplicationResponse(
		@Schema(requiredMode = REQUIRED) Long id,
		String companyName,
		String positionTitle,
		LocalDate deadline,
		@Schema(description = "A verbatim quote of the posting") String deadlineSourceText,
		@Schema(description = "Null when deadline is null") Integer daysLeft,
		@Schema(requiredMode = REQUIRED, example = "D-7") String ddayLabel,
		@Schema(requiredMode = REQUIRED) ApplicationStatus status,
		@Schema(requiredMode = REQUIRED, example = "분석 완료") String statusLabel,
		@Schema(requiredMode = REQUIRED) String postingText,
		@Schema(requiredMode = REQUIRED) String memoText,
		@Schema(requiredMode = REQUIRED) List<QuestionResponse> questions,
		@Schema(requiredMode = REQUIRED) List<RequirementResponse> requirements,
		@Schema(requiredMode = REQUIRED) List<ExperienceCardResponse> cards,
		@Schema(requiredMode = REQUIRED) List<CoachingQuestionResponse> coachingQuestions,
		@Schema(requiredMode = REQUIRED, description = "Empty before drafts are requested") List<DraftResponse> drafts,
		@Schema(requiredMode = REQUIRED) Instant createdAt,
		@Schema(requiredMode = REQUIRED) Instant updatedAt) {
}
