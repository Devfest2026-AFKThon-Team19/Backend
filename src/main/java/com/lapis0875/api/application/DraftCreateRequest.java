package com.lapis0875.api.application;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record DraftCreateRequest(
		@Schema(requiredMode = REQUIRED, description = "An empty array is allowed") @NotNull @Valid @Size(max = 30) List<AnswerRequest> answers) {
}
