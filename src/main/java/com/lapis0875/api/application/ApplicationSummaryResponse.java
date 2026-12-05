package com.lapis0875.api.application;

import java.time.Instant;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

public record ApplicationSummaryResponse(
		@Schema(requiredMode = REQUIRED) Long id,
		String companyName,
		String positionTitle,
		LocalDate deadline,
		@Schema(description = "Null when deadline is null") Integer daysLeft,
		@Schema(requiredMode = REQUIRED, example = "D-7") String ddayLabel,
		@Schema(requiredMode = REQUIRED) ApplicationStatus status,
		@Schema(requiredMode = REQUIRED, example = "분석 완료") String statusLabel,
		@Schema(requiredMode = REQUIRED) Instant createdAt,
		@Schema(requiredMode = REQUIRED) Instant updatedAt,
		@Schema(requiredMode = REQUIRED) int questionCount) {
}
