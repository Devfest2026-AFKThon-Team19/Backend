package com.lapis0875.api.application;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record RequirementResponse(
		@Schema(requiredMode = REQUIRED, example = "r1") String id,
		@Schema(requiredMode = REQUIRED) String text,
		@Schema(requiredMode = REQUIRED) Category category,
		@Schema(requiredMode = REQUIRED, description = "Empty: no matching experience") List<String> matchedCardIds) {

	public enum Category {
		REQUIRED,
		PREFERRED
	}
}
