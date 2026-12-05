package com.lapis0875.api.application;

import io.swagger.v3.oas.annotations.media.Schema;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record DraftSentenceResponse(
		@Schema(requiredMode = REQUIRED) String text,
		@Schema(requiredMode = REQUIRED) SourceType sourceType,
		@Schema(description = "c… or cq…; null for NONE") String sourceId,
		@Schema(description = "The card title, or 답변: + the start of the coaching question") String sourceLabel,
		@Schema(requiredMode = REQUIRED) boolean verified,
		@Schema(description = "Null when verified is true") VerifyNote verifyNote,
		@Schema(requiredMode = REQUIRED, description = "The sentence contains [빈칸:") boolean hasBlank) {

	public enum SourceType {
		CARD,
		ANSWER,
		NONE
	}

	public enum VerifyNote {
		NO_SOURCE,
		NUMBER_NOT_IN_SOURCE
	}
}
