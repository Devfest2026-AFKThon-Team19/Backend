package com.lapis0875.api.application;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.lapis0875.api.ai.AiAnalysis;
import com.lapis0875.api.ai.AiCard;
import com.lapis0875.api.ai.AiCoachingQuestion;
import com.lapis0875.api.ai.AiQuestion;
import com.lapis0875.api.ai.AiRequirement;
import com.lapis0875.api.application.CoachingQuestionResponse.Field;
import com.lapis0875.api.application.QuestionResponse.Origin;
import com.lapis0875.api.application.RequirementResponse.Category;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisAssemblerTest {

	private static final String SAMPLE_POSTING = """
			[예시 공고] 하늘핀테크 2027 상반기 백엔드 개발 신입 채용
			■ 접수 기간: 2026년 12월 8일(화) ~ 2026년 12월 19일(토) 23:59
			■ 자기소개서 문항
			1. 지원 동기를 작성해 주세요. (500자 이내, 공백 포함)
			2. 협업 경험을 작성해 주세요. (1,000자 이내, 공백 제외)
			""";

	private static final String SAMPLE_MEMO = """
			- 캡스톤디자인: 팀원 4명, 캠퍼스마켓 백엔드 담당. Spring Boot API 개발
			- 출시는 했는데 결과는 정리 못 함
			""";

	@Test
	void verifiesDeadlineSourceAndKeepsMatchingCharLimits() {
		AiAnalysis ai = new AiAnalysis(
				"하늘핀테크",
				"백엔드 개발(신입)",
				"2026-12-19",
				"2026년   12월\n19일(토) 23:59",
				List.of(
						new AiQuestion("지원 동기를 작성해 주세요.", 500, true),
						new AiQuestion("협업 경험을 작성해 주세요.", 1000, false),
						new AiQuestion("가짜 글자 수 제한 문항", 999, null)),
				List.of(
						new AiRequirement("Spring Boot 경험", "REQUIRED"),
						new AiRequirement("AWS 배포", "PREFERRED"),
						new AiRequirement("소통 능력", "UNKNOWN_VALUE")),
				List.of(
						new AiCard("캠퍼스마켓", "팀원 4명과 캡스톤 진행", "백엔드 담당", "Spring Boot API 개발", null, List.of(0, 2, 99, -1))),
				List.of(
						new AiCoachingQuestion(0, "RESULT", "출시 후 어떤 성과가 있었나요?"),
						new AiCoachingQuestion(0, "ROLE", "이미 채워진 역할에 대한 질문은 무시되어야 함")));

		AnalysisResult result = AnalysisAssembler.assemble(ai, SAMPLE_POSTING, SAMPLE_MEMO, null);

		assertThat(result.companyName()).isEqualTo("하늘핀테크");
		assertThat(result.positionTitle()).isEqualTo("백엔드 개발(신입)");
		assertThat(result.deadline()).isEqualTo(LocalDate.of(2026, 12, 19));
		assertThat(result.analysis().deadlineSourceText()).isEqualTo("2026년   12월\n19일(토) 23:59");

		assertThat(result.analysis().questions()).containsExactly(
				new QuestionResponse("q1", 1, "지원 동기를 작성해 주세요.", 500, true, Origin.POSTING),
				new QuestionResponse("q2", 2, "협업 경험을 작성해 주세요.", 1000, false, Origin.POSTING),
				new QuestionResponse("q3", 3, "가짜 글자 수 제한 문항", null, true, Origin.POSTING));

		assertThat(result.analysis().requirements()).containsExactly(
				new RequirementResponse("r1", "Spring Boot 경험", Category.REQUIRED, List.of("c1")),
				new RequirementResponse("r2", "AWS 배포", Category.PREFERRED, List.of()),
				new RequirementResponse("r3", "소통 능력", Category.REQUIRED, List.of("c1")));

		assertThat(result.analysis().cards()).containsExactly(
				new ExperienceCardResponse(
						"c1", "캠퍼스마켓", "팀원 4명과 캡스톤 진행", "백엔드 담당", "Spring Boot API 개발", null, List.of("r1", "r3")));

		assertThat(result.analysis().coachingQuestions()).containsExactly(
				new CoachingQuestionResponse("cq1", "c1", Field.RESULT, "결과", "출시 후 어떤 성과가 있었나요?", null));
	}

	@Test
	void deadlineOverrideWinsAndRejectsHallucinatedDeadlinesAndQuotes() {
		AiAnalysis ai = new AiAnalysis(
				"구름커머스", null, "2026-12-19", "2026년 12월 19일(토) 23:59",
				List.of(), List.of(), List.of(), List.of());

		AnalysisResult overridden = AnalysisAssembler.assemble(
				ai, SAMPLE_POSTING, SAMPLE_MEMO, LocalDate.of(2026, 12, 10));
		assertThat(overridden.deadline()).isEqualTo(LocalDate.of(2026, 12, 10));
		assertThat(overridden.analysis().deadlineSourceText()).isNull();

		AiAnalysis hallucinatedDate = new AiAnalysis(
				"바다로지스", null, "2026-11-25", "없는 인용문",
				List.of(), List.of(), List.of(), List.of());
		AnalysisResult rejected = AnalysisAssembler.assemble(hallucinatedDate, "채용 공고 상시 모집", SAMPLE_MEMO, null);
		assertThat(rejected.deadline()).isNull();
		assertThat(rejected.analysis().deadlineSourceText()).isNull();

		AiAnalysis badQuote = new AiAnalysis(
				"하늘핀테크", null, "2026-12-19", "공고에 없는 마감일 문장",
				List.of(), List.of(), List.of(), List.of());
		AnalysisResult validDateBadQuote = AnalysisAssembler.assemble(badQuote, SAMPLE_POSTING, SAMPLE_MEMO, null);
		assertThat(validDateBadQuote.deadline()).isEqualTo(LocalDate.of(2026, 12, 19));
		assertThat(validDateBadQuote.analysis().deadlineSourceText()).isNull();
	}

	@Test
	void acceptsZeroPaddedAndDotSeparatedDatesButRejectsDecimalMismatch() {
		AiAnalysis padded = new AiAnalysis(null, null, "2026-12-08", "2026-12-08", List.of(), List.of(), List.of(), List.of());
		assertThat(AnalysisAssembler.assemble(padded, "마감: 2026-12-08", SAMPLE_MEMO, null).deadline())
				.isEqualTo(LocalDate.of(2026, 12, 8));

		AiAnalysis dotDate = new AiAnalysis(null, null, "2026-12-19", "2026.12.19", List.of(), List.of(), List.of(), List.of());
		assertThat(AnalysisAssembler.assemble(dotDate, "마감: 2026.12.19", SAMPLE_MEMO, null).deadline())
				.isEqualTo(LocalDate.of(2026, 12, 19));

		AiAnalysis decimalTrap = new AiAnalysis(null, null, "2026-03-05", "3.5", List.of(), List.of(), List.of(), List.of());
		assertThat(AnalysisAssembler.assemble(decimalTrap, "버전 3.5 이상 지원", SAMPLE_MEMO, null).deadline())
				.isNull();
	}

	@Test
	void addsDefaultQuestionWhenNoPostingQuestionsExist() {
		AnalysisResult result = AnalysisAssembler.assemble(null, "질문 없는 공고", SAMPLE_MEMO, null);

		assertThat(result.analysis().questions()).containsExactly(
				new QuestionResponse("q1", 1, "지원 동기와 직무 관련 강점을 작성해 주세요.", null, true, Origin.DEFAULT));
	}

	@Test
	void filtersCardFieldsWithUnsupportedNumbersDropsEmptyCardsAndGeneratesFallbackCoachingQuestions() {
		AiAnalysis ai = new AiAnalysis(
				"하늘핀테크",
				"백엔드",
				null,
				null,
				List.of(new AiQuestion("지원 동기", null, true)),
				List.of(),
				List.of(
						// Dropped: no title and its only field has an unsupported number 999
						new AiCard("   ", null, null, null, "매출 999% 증가", List.of()),
						// Kept: title defaults to "경험 1", result dropped due to unsupported number 500
						new AiCard(null, "  ", null, "Spring Boot API 개발", "가입자 500명 달성", List.of())),
				List.of(
						// Points at cardIndex 1 (the kept card -> c1), ACTION is non-null so ignored; SITUATION used
						new AiCoachingQuestion(1, "SITUATION", "어떤 배경에서 시작했나요?"),
						new AiCoachingQuestion(1, "ACTION", "무시되어야 함"),
						new AiCoachingQuestion(0, "RESULT", "드롭된 카드 질문은 무시")));

		AnalysisResult result = AnalysisAssembler.assemble(ai, SAMPLE_POSTING, SAMPLE_MEMO, null);

		assertThat(result.analysis().cards()).containsExactly(
				new ExperienceCardResponse("c1", "경험 1", null, null, "Spring Boot API 개발", null, List.of()));

		assertThat(result.analysis().coachingQuestions()).containsExactly(
				new CoachingQuestionResponse("cq1", "c1", Field.SITUATION, "상황", "어떤 배경에서 시작했나요?", null),
				new CoachingQuestionResponse("cq2", "c1", Field.ROLE, "역할", "경험 1 경험에서 역할을(를) 구체적으로 알려 주세요.", null),
				new CoachingQuestionResponse("cq3", "c1", Field.RESULT, "결과", "경험 1 경험에서 결과을(를) 구체적으로 알려 주세요.", null));
	}

	@Test
	void enforcesCapsOnQuestionsRequirementsAndCards() {
		List<AiQuestion> manyQuestions = new ArrayList<>();
		for (int i = 1; i <= 7; i++) {
			manyQuestions.add(new AiQuestion("문항 " + i, null, true));
		}
		List<AiRequirement> manyReqs = new ArrayList<>();
		for (int i = 1; i <= 10; i++) {
			manyReqs.add(new AiRequirement("역량 " + i, "REQUIRED"));
		}
		List<AiCard> manyCards = new ArrayList<>();
		for (int i = 1; i <= 7; i++) {
			manyCards.add(new AiCard("카드 " + i, null, null, "개발", null, List.of(0, 8, 9)));
		}

		AnalysisResult result = AnalysisAssembler.assemble(
				new AiAnalysis("회사", "직무", null, null, manyQuestions, manyReqs, manyCards, List.of()),
				"공고", "개발 메모", null);

		assertThat(result.analysis().questions()).hasSize(5);
		assertThat(result.analysis().questions().stream().map(QuestionResponse::id))
				.containsExactly("q1", "q2", "q3", "q4", "q5");
		assertThat(result.analysis().requirements()).hasSize(8);
		assertThat(result.analysis().cards()).hasSize(5);
		// Indexes 8 and 9 were truncated by the 8-requirement cap and dropped from card requirementIds
		assertThat(result.analysis().cards().get(0).requirementIds()).containsExactly("r1");
		assertThat(result.analysis().requirements().get(0).matchedCardIds())
				.containsExactly("c1", "c2", "c3", "c4", "c5");
		// Each of the 5 cards has 3 null fields (SITUATION, ROLE, RESULT) -> 15 coaching questions
		assertThat(result.analysis().coachingQuestions()).hasSize(15);
	}
}
