package com.lapis0875.api.application;

import java.time.LocalDate;

/** Output of {@code AnalysisAssembler.assemble}: the checked AI analysis, ready to store. */
public record AnalysisResult(
		String companyName,
		String positionTitle,
		LocalDate deadline,
		AnalysisData analysis) {
}
