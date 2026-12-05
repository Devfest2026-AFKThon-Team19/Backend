package com.lapis0875.api.application;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

/** Maps {@link Application} entities and their JSON columns to/from API response records. */
@Component
public class ApplicationMapper {

	private final ObjectMapper objectMapper;

	public ApplicationMapper(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public String writeAnalysis(AnalysisData analysis) {
		return objectMapper.writeValueAsString(analysis);
	}

	public AnalysisData readAnalysis(String analysisJson) {
		return objectMapper.readValue(analysisJson, AnalysisData.class);
	}

	public String writeDrafts(List<DraftResponse> drafts) {
		return objectMapper.writeValueAsString(drafts);
	}

	public List<DraftResponse> readDrafts(String draftsJson) {
		if (draftsJson == null || draftsJson.isBlank()) {
			return List.of();
		}
		DraftResponse[] array = objectMapper.readValue(draftsJson, DraftResponse[].class);
		return array == null ? List.of() : List.of(array);
	}

	public ApplicationResponse toResponse(Application application) {
		return toResponse(application, LocalDate.now(DdayCalculator.KST));
	}

	ApplicationResponse toResponse(Application application, LocalDate today) {
		AnalysisData analysis = readAnalysis(application.getAnalysisJson());
		List<DraftResponse> drafts = readDrafts(application.getDraftsJson());
		Integer daysLeft = DdayCalculator.daysLeft(application.getDeadline(), today);
		String ddayLabel = DdayCalculator.label(daysLeft);
		return new ApplicationResponse(
				application.getId(),
				application.getCompanyName(),
				application.getPositionTitle(),
				application.getDeadline(),
				analysis.deadlineSourceText(),
				daysLeft,
				ddayLabel,
				application.getStatus(),
				application.getStatus().label(),
				application.getPostingText(),
				application.getMemoText(),
				analysis.questions() != null ? analysis.questions() : List.of(),
				analysis.requirements() != null ? analysis.requirements() : List.of(),
				analysis.cards() != null ? analysis.cards() : List.of(),
				analysis.coachingQuestions() != null ? analysis.coachingQuestions() : List.of(),
				drafts,
				application.getCreatedAt(),
				application.getUpdatedAt());
	}

	public ApplicationSummaryResponse toSummary(Application application) {
		return toSummary(application, LocalDate.now(DdayCalculator.KST));
	}

	ApplicationSummaryResponse toSummary(Application application, LocalDate today) {
		Integer daysLeft = DdayCalculator.daysLeft(application.getDeadline(), today);
		String ddayLabel = DdayCalculator.label(daysLeft);
		return new ApplicationSummaryResponse(
				application.getId(),
				application.getCompanyName(),
				application.getPositionTitle(),
				application.getDeadline(),
				daysLeft,
				ddayLabel,
				application.getStatus(),
				application.getStatus().label(),
				application.getCreatedAt(),
				application.getUpdatedAt(),
				application.getQuestionCount());
	}
}
