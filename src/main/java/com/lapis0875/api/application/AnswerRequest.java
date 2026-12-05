package com.lapis0875.api.application;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record AnswerRequest(
		@Schema(requiredMode = REQUIRED, description = "A cq… id of this application", example = "cq1") @NotBlank String coachingQuestionId,
		@Schema(requiredMode = REQUIRED) @NotBlank @Size(max = 1000) String answer) {
}
