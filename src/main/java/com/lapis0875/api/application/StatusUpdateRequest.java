package com.lapis0875.api.application;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record StatusUpdateRequest(
		@Schema(requiredMode = REQUIRED) @NotNull ApplicationStatus status) {
}
