package com.lapis0875.api.application;

import io.swagger.v3.oas.annotations.media.Schema;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record QuestionResponse(
		@Schema(requiredMode = REQUIRED, example = "q1") String id,
		@Schema(requiredMode = REQUIRED, description = "From 1") int order,
		@Schema(requiredMode = REQUIRED) String text,
		@Schema(description = "Null unless that number occurs in the posting") Integer charLimit,
		@Schema(requiredMode = REQUIRED, description = "True unless the posting says 공백 제외") boolean limitIncludesSpaces,
		@Schema(requiredMode = REQUIRED) Origin origin) {

	/** {@code DEFAULT}: the posting has no question and the BE added its default one. */
	public enum Origin {
		POSTING,
		DEFAULT
	}
}
