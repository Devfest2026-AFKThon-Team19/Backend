package com.lapis0875.api.application;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record ApplicationCreateRequest(
		@Schema(requiredMode = REQUIRED, description = "The job posting as pasted") @NotBlank @Size(max = 12000) String postingText,
		@Schema(requiredMode = REQUIRED, description = "Unorganized resume/portfolio memo") @NotBlank @Size(max = 12000) String memoText,
		@Schema(description = "When set, wins over the extracted deadline") LocalDate deadline) {
}
