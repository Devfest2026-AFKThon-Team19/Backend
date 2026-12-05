package com.lapis0875.api.application;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

/** A null situation/role/action/result is not in the memo; exactly one coaching question exists for it. */
public record ExperienceCardResponse(
		@Schema(requiredMode = REQUIRED, example = "c1") String id,
		@Schema(requiredMode = REQUIRED) String title,
		String situation,
		String role,
		String action,
		String result,
		@Schema(requiredMode = REQUIRED, description = "Reverse of matchedCardIds") List<String> requirementIds) {
}
