package com.lapis0875.api.ai;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.lapis0875.api.common.AiUnavailableException;
import com.lapis0875.api.common.AiUnavailableException.Reason;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FakeApplicationAiTest {

	private final FakeApplicationAi ai = new FakeApplicationAi();

	@Test
	void analyze_extractsKoreanDateQuestionsMemoCardAndFixedRequirements() {
		String posting = """
				하늘핀테크 백엔드 신입 채용
				접수 마감: 2026년 12월 19일(토) 23:59
				1. 지원 동기를 작성해 주세요. (500자 이내, 공백 포함)
				2. 협업 경험을 작성해 주세요. (1,000자 이내, 공백 제외)
				""";
		String memo = """

				캡스톤디자인에서 Spring Boot API를 개발함
				두 번째 줄 메모
				""";

		AiAnalysis analysis = ai.analyze(posting, memo, LocalDate.of(2026, 12, 5));

		assertThat(analysis.deadline()).isEqualTo("2026-12-19");
		assertThat(analysis.deadlineSourceText()).isEqualTo("2026년 12월 19일");

		assertThat(analysis.questions()).hasSize(2);
		assertThat(analysis.questions().get(0).charLimit()).isEqualTo(500);
		assertThat(analysis.questions().get(0).limitIncludesSpaces()).isTrue();
		assertThat(analysis.questions().get(1).charLimit()).isEqualTo(1000);
		assertThat(analysis.questions().get(1).limitIncludesSpaces()).isFalse();

		assertThat(analysis.requirements()).hasSize(2);
		assertThat(analysis.requirements().get(0).category()).isEqualTo("REQUIRED");
		assertThat(analysis.requirements().get(1).category()).isEqualTo("PREFERRED");

		assertThat(analysis.cards()).hasSize(1);
		AiCard card = analysis.cards().get(0);
		assertThat(card.situation()).isNull();
		assertThat(card.role()).isNull();
		assertThat(card.action()).isEqualTo("캡스톤디자인에서 Spring Boot API를 개발함");
		assertThat(card.result()).isNull();
		assertThat(card.requirementIndexes()).containsExactly(0);

		assertThat(analysis.coachingQuestions())
				.extracting(AiCoachingQuestion::field)
				.containsExactly("SITUATION", "ROLE", "RESULT");
	}

	@Test
	void analyze_extractsIsoDateAndHandlesMissingDateOrQuestions() {
		AiAnalysis withIso = ai.analyze("마감일: 2026-05-03\n문항 없음", "경험 메모 첫 줄", LocalDate.of(2026, 1, 1));
		assertThat(withIso.deadline()).isEqualTo("2026-05-03");
		assertThat(withIso.deadlineSourceText()).isEqualTo("2026-05-03");
		assertThat(withIso.questions()).isEmpty();

		AiAnalysis noDate = ai.analyze("상시 채용\n1. 자유롭게 작성해 주세요.", "경험 메모 첫 줄", LocalDate.of(2026, 1, 1));
		assertThat(noDate.deadline()).isNull();
		assertThat(noDate.deadlineSourceText()).isNull();
		assertThat(noDate.questions()).hasSize(1);
		assertThat(noDate.questions().get(0).charLimit()).isNull();
		assertThat(noDate.questions().get(0).limitIncludesSpaces()).isTrue();
	}

	@Test
	void draft_producesOneCardSentenceOnePerAnswerAndBlank() {
		AiDraftRequest request = new AiDraftRequest(
				"하늘핀테크",
				"백엔드",
				List.of("Spring Boot"),
				List.of(
						new AiDraftQuestion("q1", "지원 동기", 450, null),
						new AiDraftQuestion("q2", "협업 경험", 600, null)),
				List.of(
						new AiSource("CARD", "c1", "Spring Boot로 상품 API를 만듦"),
						new AiSource("CARD", "c2", "두 번째 카드"),
						new AiSource("ANSWER", "cq1", "출시 후 한 달 동안 가입자 120명"),
						new AiSource("ANSWER", "cq2", "매주 30분 회의를 주도함")));

		AiDraftSet result = ai.draft(request);

		assertThat(result.drafts()).hasSize(2);
		for (AiDraft draft : result.drafts()) {
			assertThat(draft.sentences()).containsExactly(
					new AiSentence("Spring Boot로 상품 API를 만듦", "CARD", "c1"),
					new AiSentence("출시 후 한 달 동안 가입자 120명", "ANSWER", "cq1"),
					new AiSentence("매주 30분 회의를 주도함", "ANSWER", "cq2"),
					new AiSentence("[빈칸: 결과 수치]", "NONE", null));
			assertThat(draft.coachingComments()).isNotEmpty();
		}
	}

	@Test
	void draft_shortenRequest_reducesLength() {
		String longCard = "캡스톤디자인에서 팀원 4명과 함께 캠퍼스 중고거래 앱 백엔드 상품 등록 및 채팅 API를 설계하고 구현했습니다";
		AiDraftRequest request = new AiDraftRequest(
				"하늘핀테크",
				"백엔드",
				List.of("Spring Boot"),
				List.of(new AiDraftQuestion("q1", "지원 동기", 35, longCard + " [빈칸: 결과 수치]")),
				List.of(new AiSource("CARD", "c1", longCard)));

		AiDraftSet result = ai.draft(request);

		assertThat(result.drafts()).hasSize(1);
		String joined = String.join(" ", result.drafts().get(0).sentences().stream().map(AiSentence::text).toList());
		assertThat(joined.length()).isLessThan((longCard + " [빈칸: 결과 수치]").length());
		assertThat(joined).contains("[빈칸: 결과 수치]");
	}

	@Test
	void aiFailMarker_throwsInvalidOutputInAnalyzeAndDraft() {
		assertThatThrownBy(() -> ai.analyze("공고 __AI_FAIL__ 내용", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.INVALID_OUTPUT);

		assertThatThrownBy(() -> ai.analyze("공고", "메모 __AI_FAIL__", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.INVALID_OUTPUT);

		AiDraftRequest failingDraft = new AiDraftRequest(
				"회사",
				"직무",
				List.of(),
				List.of(new AiDraftQuestion("q1", "질문", 400, null)),
				List.of(new AiSource("ANSWER", "cq1", "답변 __AI_FAIL__")));

		assertThatThrownBy(() -> ai.draft(failingDraft))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.INVALID_OUTPUT);
	}
}
