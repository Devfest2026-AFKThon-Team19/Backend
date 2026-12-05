package com.lapis0875.api.application;

import io.swagger.v3.oas.annotations.media.Schema;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record CoachingQuestionResponse(
		@Schema(requiredMode = REQUIRED, example = "cq1") String id,
		@Schema(requiredMode = REQUIRED, example = "c1") String cardId,
		@Schema(requiredMode = REQUIRED) Field field,
		@Schema(requiredMode = REQUIRED, example = "결과") String fieldLabel,
		@Schema(requiredMode = REQUIRED) String question,
		@Schema(description = "Filled by the drafts request") String answer) {

	public enum Field {
		SITUATION("상황"),
		ROLE("역할"),
		ACTION("행동"),
		RESULT("결과");

		private final String label;

		Field(String label) {
			this.label = label;
		}

		/** Korean label sent as {@code fieldLabel}. */
		public String label() {
			return label;
		}
	}
}
