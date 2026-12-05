package com.lapis0875.api.application;

import java.time.LocalDate;
import java.util.List;

import com.lapis0875.api.application.CoachingQuestionResponse.Field;
import com.lapis0875.api.application.DraftSentenceResponse.SourceType;
import com.lapis0875.api.application.QuestionResponse.Origin;
import com.lapis0875.api.application.RequirementResponse.Category;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationMapperTest {

	private final ApplicationMapper mapper = new ApplicationMapper(JsonMapper.builder().build());

	@Test
	void mapsAnalyzedApplicationWithEmptyDraftsAndComputesDday() {
		AnalysisData analysis = new AnalysisData(
				"2026년 12월 19일(토) 23:59",
				List.of(new QuestionResponse("q1", 1, "지원 동기", 500, true, Origin.POSTING)),
				List.of(new RequirementResponse("r1", "Spring Boot", Category.REQUIRED, List.of("c1"))),
				List.of(new ExperienceCardResponse("c1", "캠퍼스마켓", "상황", "역할", "행동", null, List.of("r1"))),
				List.of(new CoachingQuestionResponse("cq1", "c1", Field.RESULT, "결과", "결과가 무엇인가요?", null)));

		String analysisJson = mapper.writeAnalysis(analysis);
		Application app = new Application(
				"guest-1@guest.local",
				"하늘핀테크",
				"백엔드 개발(신입)",
				LocalDate.of(2026, 12, 19),
				1,
				"공고 원문",
				"메모 원문",
				analysisJson);

		LocalDate today = LocalDate.of(2026, 12, 5);
		ApplicationResponse response = mapper.toResponse(app, today);
		assertThat(response.companyName()).isEqualTo("하늘핀테크");
		assertThat(response.positionTitle()).isEqualTo("백엔드 개발(신입)");
		assertThat(response.deadline()).isEqualTo(LocalDate.of(2026, 12, 19));
		assertThat(response.deadlineSourceText()).isEqualTo("2026년 12월 19일(토) 23:59");
		assertThat(response.daysLeft()).isEqualTo(14);
		assertThat(response.ddayLabel()).isEqualTo("D-14");
		assertThat(response.status()).isEqualTo(ApplicationStatus.ANALYZED);
		assertThat(response.statusLabel()).isEqualTo("분석 완료");
		assertThat(response.postingText()).isEqualTo("공고 원문");
		assertThat(response.memoText()).isEqualTo("메모 원문");
		assertThat(response.questions()).isEqualTo(analysis.questions());
		assertThat(response.requirements()).isEqualTo(analysis.requirements());
		assertThat(response.cards()).isEqualTo(analysis.cards());
		assertThat(response.coachingQuestions()).isEqualTo(analysis.coachingQuestions());
		assertThat(response.drafts()).isEmpty();
		assertThat(response.createdAt().getNano()).isZero();
		assertThat(response.updatedAt().getNano()).isZero();

		ApplicationSummaryResponse summary = mapper.toSummary(app, today);
		assertThat(summary.companyName()).isEqualTo("하늘핀테크");
		assertThat(summary.daysLeft()).isEqualTo(14);
		assertThat(summary.ddayLabel()).isEqualTo("D-14");
		assertThat(summary.status()).isEqualTo(ApplicationStatus.ANALYZED);
		assertThat(summary.statusLabel()).isEqualTo("분석 완료");
		assertThat(summary.questionCount()).isEqualTo(1);
	}

	@Test
	void roundTripsDraftsAndHandlesNullDeadline() {
		AnalysisData analysis = new AnalysisData(
				null,
				List.of(new QuestionResponse("q1", 1, "지원 동기", null, true, Origin.DEFAULT)),
				List.of(),
				List.of(),
				List.of());
		Application app = new Application(
				"guest-2@guest.local", null, null, null, 1, "공고", "메모", mapper.writeAnalysis(analysis));

		List<DraftResponse> drafts = List.of(new DraftResponse(
				"q1",
				"캠퍼스마켓 백엔드를 개발했습니다.",
				List.of(new DraftSentenceResponse(
						"캠퍼스마켓 백엔드를 개발했습니다.", SourceType.CARD, "c1", "캠퍼스마켓", true, null, false)),
				19, 17, null, false, false, List.of(), List.of("구체적인 수치를 더해 보세요.")));
		app.saveDrafts(mapper.writeDrafts(drafts));

		ApplicationResponse response = mapper.toResponse(app, LocalDate.of(2026, 12, 5));
		assertThat(response.deadline()).isNull();
		assertThat(response.daysLeft()).isNull();
		assertThat(response.ddayLabel()).isEqualTo("마감일 미정");
		assertThat(response.status()).isEqualTo(ApplicationStatus.DRAFTED);
		assertThat(response.statusLabel()).isEqualTo("초안 완료");
		assertThat(response.drafts()).isEqualTo(drafts);

		app.changeStatus(ApplicationStatus.SUBMITTED);
		ApplicationSummaryResponse submittedSummary = mapper.toSummary(app, LocalDate.of(2026, 12, 5));
		assertThat(submittedSummary.status()).isEqualTo(ApplicationStatus.SUBMITTED);
		assertThat(submittedSummary.statusLabel()).isEqualTo("제출 완료");
	}
}
