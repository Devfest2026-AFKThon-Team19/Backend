package com.lapis0875.api.application;

import java.util.List;

import com.lapis0875.api.ai.AiDraft;
import com.lapis0875.api.ai.AiDraftQuestion;
import com.lapis0875.api.ai.AiDraftRequest;
import com.lapis0875.api.ai.AiDraftSet;
import com.lapis0875.api.ai.AiSentence;
import com.lapis0875.api.ai.AiSource;
import com.lapis0875.api.application.CoachingQuestionResponse.Field;
import com.lapis0875.api.application.DraftSentenceResponse.SourceType;
import com.lapis0875.api.application.DraftSentenceResponse.VerifyNote;
import com.lapis0875.api.application.QuestionResponse.Origin;
import com.lapis0875.api.application.RequirementResponse.Category;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DraftAssemblerTest {

	private static AnalysisData sampleAnalysis() {
		return new AnalysisData(
				"2026년 12월 19일(토) 23:59",
				List.of(
						new QuestionResponse("q1", 1, "지원 동기와 목표를 작성해 주세요.", 500, true, Origin.POSTING),
						new QuestionResponse("q2", 2, "협업 경험을 작성해 주세요.", 700, true, Origin.POSTING),
						new QuestionResponse("q3", 3, "자유롭게 작성해 주세요.", null, true, Origin.POSTING)),
				List.of(new RequirementResponse("r1", "Spring Boot 경험", Category.REQUIRED, List.of("c1"))),
				List.of(new ExperienceCardResponse(
						"c1", "캠퍼스마켓 백엔드 개발", "팀원 4명과 진행", "백엔드 담당", "Spring Boot API 개발", null, List.of("r1"))),
				List.of(
						new CoachingQuestionResponse(
								"cq1", "c1", Field.RESULT, "결과",
								"캠퍼스마켓을 출시한 뒤 어떤 변화나 성과가 있었나요?",
								"출시 후 한 달 동안 가입자 120명"),
						new CoachingQuestionResponse(
								"cq2", "c1", Field.ACTION, "행동",
								"답변하지 않은 질문입니다.",
								null)));
	}

	@Test
	void toAiRequestComputesTargetCharsAndIncludesOnlyAnsweredCoachingSources() {
		AnalysisData analysis = sampleAnalysis();

		AiDraftRequest request = DraftAssembler.toAiRequest("하늘핀테크", "백엔드 개발", analysis, null);

		assertThat(request.companyName()).isEqualTo("하늘핀테크");
		assertThat(request.positionTitle()).isEqualTo("백엔드 개발");
		assertThat(request.requirements()).containsExactly("Spring Boot 경험");
		assertThat(request.questions()).containsExactly(
				new AiDraftQuestion("q1", "지원 동기와 목표를 작성해 주세요.", 450, null),
				new AiDraftQuestion("q2", "협업 경험을 작성해 주세요.", 600, null),
				new AiDraftQuestion("q3", "자유롭게 작성해 주세요.", 400, null));
		assertThat(request.sources()).containsExactly(
				new AiSource("CARD", "c1", "캠퍼스마켓 백엔드 개발 팀원 4명과 진행 백엔드 담당 Spring Boot API 개발"),
				new AiSource("ANSWER", "cq1", "출시 후 한 달 동안 가입자 120명"));
	}

	@Test
	void toAiRequestForShortenBuildsOnlyOverLimitQuestionsWith85PercentTarget() {
		AnalysisData analysis = sampleAnalysis();
		DraftResponse overDraft = new DraftResponse(
				"q1", "매우 긴 초안 텍스트", List.of(), 550, 500, 500, true, false, List.of(), List.of());

		AiDraftRequest shortenReq = DraftAssembler.toAiRequest("하늘핀테크", "백엔드 개발", analysis, List.of(overDraft));

		assertThat(shortenReq.questions()).containsExactly(
				new AiDraftQuestion("q1", "지원 동기와 목표를 작성해 주세요.", 425, "매우 긴 초안 텍스트"));
	}

	@Test
	void assembleVerifiesSourcesNumbersLabelsBlanksCommentsAndFallbacks() {
		AnalysisData analysis = sampleAnalysis();
		AiDraftSet raw = new AiDraftSet(List.of(
				// Unknown questionId is dropped
				new AiDraft("q999", List.of(new AiSentence("무시될 문장", "NONE", null)), List.of()),
				new AiDraft(
						"q1",
						List.of(
								new AiSentence("팀원 4명과 캠퍼스마켓 백엔드를 개발했습니다.", "CARD", "c1"),
								new AiSentence("출시 후 한 달 동안 가입자 120명을 모았습니다.", "ANSWER", "cq1"),
								new AiSentence("응답 속도를 50% 단축했습니다.", "CARD", "c1"),
								new AiSentence("답변 없는 질문 참조", "ANSWER", "cq2"),
								new AiSentence("[빈칸: 하늘핀테크를 고른 이유]", "NONE", "ignored")),
						List.of("코멘트 1", "코멘트 2", "코멘트 3", "코멘트 4는 절삭됨"))));

		List<DraftResponse> drafts = DraftAssembler.assemble(raw, analysis);

		assertThat(drafts).hasSize(3);
		assertThat(drafts.stream().map(DraftResponse::questionId)).containsExactly("q1", "q2", "q3");

		DraftResponse d1 = drafts.get(0);
		assertThat(d1.sentences()).containsExactly(
				new DraftSentenceResponse(
						"팀원 4명과 캠퍼스마켓 백엔드를 개발했습니다.", SourceType.CARD, "c1", "캠퍼스마켓 백엔드 개발",
						true, null, false),
				new DraftSentenceResponse(
						"출시 후 한 달 동안 가입자 120명을 모았습니다.", SourceType.ANSWER, "cq1", "답변: 캠퍼스마켓을 출시한 뒤 어떤 변화나",
						true, null, false),
				new DraftSentenceResponse(
						"응답 속도를 50% 단축했습니다.", SourceType.CARD, "c1", "캠퍼스마켓 백엔드 개발",
						false, VerifyNote.NUMBER_NOT_IN_SOURCE, false),
				new DraftSentenceResponse(
						"답변 없는 질문 참조", SourceType.NONE, null, null,
						false, VerifyNote.NO_SOURCE, false),
				new DraftSentenceResponse(
						"[빈칸: 하늘핀테크를 고른 이유]", SourceType.NONE, null, null,
						false, VerifyNote.NO_SOURCE, true));
		assertThat(d1.text()).isEqualTo(
				"팀원 4명과 캠퍼스마켓 백엔드를 개발했습니다. 출시 후 한 달 동안 가입자 120명을 모았습니다. "
						+ "응답 속도를 50% 단축했습니다. 답변 없는 질문 참조 [빈칸: 하늘핀테크를 고른 이유]");
		assertThat(d1.charCountWithSpaces()).isEqualTo(CharCounter.withSpaces(d1.text()));
		assertThat(d1.charCountWithoutSpaces()).isEqualTo(CharCounter.withoutSpaces(d1.text()));
		assertThat(d1.charLimit()).isEqualTo(500);
		assertThat(d1.overLimit()).isFalse();
		assertThat(d1.shortened()).isFalse();
		assertThat(d1.blanks()).containsExactly("하늘핀테크를 고른 이유");
		assertThat(d1.coachingComments()).containsExactly(
				"코멘트 1",
				"코멘트 2",
				"코멘트 3",
				"빈칸 1곳을 본인 경험으로 채워 주세요.",
				"출처가 확인되지 않은 문장 3개를 직접 확인해 주세요.");

		// q2 had no AI draft -> gets fallback one-sentence draft
		DraftResponse d2 = drafts.get(1);
		assertThat(d2.text()).isEqualTo("[빈칸: 이 문항에 쓸 경험]");
		assertThat(d2.sentences()).containsExactly(
				new DraftSentenceResponse(
						"[빈칸: 이 문항에 쓸 경험]", SourceType.NONE, null, null, false, VerifyNote.NO_SOURCE, true));
		assertThat(d2.blanks()).containsExactly("이 문항에 쓸 경험");
		assertThat(d2.coachingComments()).containsExactly(
				"빈칸 1곳을 본인 경험으로 채워 주세요.",
				"출처가 확인되지 않은 문장 1개를 직접 확인해 주세요.");
	}

	@Test
	void overLimitRespectsLimitIncludesSpacesAndMergeShortenedAdoptsOnlyShorter() {
		AnalysisData analysis = new AnalysisData(
				null,
				List.of(
						new QuestionResponse("q1", 1, "공백 제외 문항", 10, false, Origin.POSTING),
						new QuestionResponse("q2", 2, "공백 포함 문항", 10, true, Origin.POSTING)),
				List.of(),
				List.of(new ExperienceCardResponse("c1", "카드", null, null, "개발", null, List.of())),
				List.of());

		// "가나 다라 마바 사아 자차 카" -> without spaces = 11 (> 10 -> overLimit)
		// "가 나 다 라 마 바" -> with spaces = 11 (> 10 -> overLimit), without spaces = 6
		AiDraftSet initialRaw = new AiDraftSet(List.of(
				new AiDraft("q1", List.of(new AiSentence("가나 다라 마바 사아 자차 카", "CARD", "c1")), List.of()),
				new AiDraft("q2", List.of(new AiSentence("가 나 다 라 마 바", "CARD", "c1")), List.of())));

		List<DraftResponse> initial = DraftAssembler.assemble(initialRaw, analysis);
		assertThat(initial.get(0).overLimit()).isTrue();
		assertThat(initial.get(0).coachingComments()).contains("글자 수 제한(10자)을 넘었습니다.");
		assertThat(initial.get(1).overLimit()).isTrue();
		assertThat(initial.get(1).coachingComments()).contains("글자 수 제한(10자)을 넘었습니다.");

		// q1 shortened to 6 non-space chars (adopted); q2 became longer (rejected, original kept)
		AiDraftSet shortenRaw = new AiDraftSet(List.of(
				new AiDraft("q1", List.of(new AiSentence("가나 다라 마바", "CARD", "c1")), List.of()),
				new AiDraft("q2", List.of(new AiSentence("가 나 다 라 마 바 사 아", "CARD", "c1")), List.of())));

		List<DraftResponse> merged = DraftAssembler.mergeShortened(initial, shortenRaw, analysis);

		assertThat(merged.get(0).text()).isEqualTo("가나 다라 마바");
		assertThat(merged.get(0).shortened()).isTrue();
		assertThat(merged.get(0).overLimit()).isFalse();
		assertThat(merged.get(0).coachingComments()).doesNotContain("글자 수 제한(10자)을 넘었습니다.");

		assertThat(merged.get(1).text()).isEqualTo("가 나 다 라 마 바");
		assertThat(merged.get(1).shortened()).isFalse();
		assertThat(merged.get(1).overLimit()).isTrue();
	}
}
