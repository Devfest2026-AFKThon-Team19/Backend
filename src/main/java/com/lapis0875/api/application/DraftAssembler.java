package com.lapis0875.api.application;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.lapis0875.api.ai.AiDraft;
import com.lapis0875.api.ai.AiDraftQuestion;
import com.lapis0875.api.ai.AiDraftRequest;
import com.lapis0875.api.ai.AiDraftSet;
import com.lapis0875.api.ai.AiSentence;
import com.lapis0875.api.ai.AiSource;
import com.lapis0875.api.application.DraftSentenceResponse.SourceType;
import com.lapis0875.api.application.DraftSentenceResponse.VerifyNote;

/** Builds AI draft/shorten requests and applies deterministic source, number, blank, and length checks. */
public final class DraftAssembler {

	private static final int DEFAULT_TARGET_CHARS = 400;
	private static final int MAX_INITIAL_TARGET_CHARS = 600;
	private static final int MAX_AI_COACHING_COMMENTS = 3;
	private static final int ANSWER_LABEL_MAX_CHARS = 20;
	private static final String FALLBACK_SENTENCE = "[빈칸: 이 문항에 쓸 경험]";
	private static final Pattern BLANK_PATTERN = Pattern.compile("\\[빈칸:\\s*([^\\]]+)\\]");

	private DraftAssembler() {
	}

	/**
	 * Builds an {@link AiDraftRequest}. When {@code overLimitOrNull} is {@code null}, requests drafts
	 * for every question in {@code analysis}; when non-null, builds a shorten request for those drafts.
	 */
	public static AiDraftRequest toAiRequest(
			String companyName,
			String positionTitle,
			AnalysisData analysis,
			List<DraftResponse> overLimitOrNull) {
		List<String> requirements = analysis.requirements() == null
				? List.of()
				: analysis.requirements().stream().map(RequirementResponse::text).toList();

		List<AiSource> sources = buildAiSources(analysis);
		List<QuestionResponse> questions = analysis.questions() == null ? List.of() : analysis.questions();

		List<AiDraftQuestion> draftQuestions = new ArrayList<>();
		if (overLimitOrNull == null) {
			for (QuestionResponse q : questions) {
				int targetChars = q.charLimit() == null
						? DEFAULT_TARGET_CHARS
						: Math.min((int) Math.floor(q.charLimit() * 0.9), MAX_INITIAL_TARGET_CHARS);
				draftQuestions.add(new AiDraftQuestion(q.id(), q.text(), targetChars, null));
			}
		} else {
			Map<String, QuestionResponse> questionById = new HashMap<>();
			for (QuestionResponse q : questions) {
				questionById.put(q.id(), q);
			}
			for (DraftResponse draft : overLimitOrNull) {
				QuestionResponse q = questionById.get(draft.questionId());
				if (q == null) {
					continue;
				}
				int targetChars = q.charLimit() == null
						? DEFAULT_TARGET_CHARS
						: (int) Math.floor(q.charLimit() * 0.85);
				draftQuestions.add(new AiDraftQuestion(q.id(), q.text(), targetChars, draft.text()));
			}
		}

		return new AiDraftRequest(companyName, positionTitle, requirements, List.copyOf(draftQuestions), sources);
	}

	/** Verifies and assembles one {@link DraftResponse} per question in {@code analysis} order. */
	public static List<DraftResponse> assemble(AiDraftSet set, AnalysisData analysis) {
		SourceRegistry sources = SourceRegistry.from(analysis);
		List<QuestionResponse> questions = analysis.questions() == null ? List.of() : analysis.questions();
		Map<String, AiDraft> aiDraftByQuestionId = indexDrafts(set, questions);

		List<DraftResponse> result = new ArrayList<>(questions.size());
		for (QuestionResponse q : questions) {
			AiDraft aiDraft = aiDraftByQuestionId.get(q.id());
			result.add(assembleOne(q, aiDraft, sources, false));
		}
		return List.copyOf(result);
	}

	/**
	 * Merges a shorten retry's output into {@code original}: for each over-limit question present in
	 * {@code shortenedSet}, adopts the candidate (with {@code shortened = true}) only if its measured
	 * character count is strictly smaller than the original's.
	 */
	public static List<DraftResponse> mergeShortened(
			List<DraftResponse> original,
			AiDraftSet shortenedSet,
			AnalysisData analysis) {
		if (shortenedSet == null || shortenedSet.drafts() == null || shortenedSet.drafts().isEmpty()) {
			return original;
		}
		SourceRegistry sources = SourceRegistry.from(analysis);
		List<QuestionResponse> questions = analysis.questions() == null ? List.of() : analysis.questions();
		Map<String, QuestionResponse> questionById = new HashMap<>();
		for (QuestionResponse q : questions) {
			questionById.put(q.id(), q);
		}
		Map<String, AiDraft> shortenedByQuestionId = indexDrafts(shortenedSet, questions);

		List<DraftResponse> merged = new ArrayList<>(original.size());
		for (DraftResponse prev : original) {
			AiDraft aiDraft = prev.overLimit() ? shortenedByQuestionId.get(prev.questionId()) : null;
			QuestionResponse q = questionById.get(prev.questionId());
			if (aiDraft == null || q == null || !hasNonBlankSentence(aiDraft)) {
				merged.add(prev);
				continue;
			}
			DraftResponse candidate = assembleOne(q, aiDraft, sources, true);
			int prevCount = q.limitIncludesSpaces() ? prev.charCountWithSpaces() : prev.charCountWithoutSpaces();
			int candidateCount = q.limitIncludesSpaces() ? candidate.charCountWithSpaces() : candidate.charCountWithoutSpaces();
			merged.add(candidateCount < prevCount ? candidate : prev);
		}
		return List.copyOf(merged);
	}

	private static boolean hasNonBlankSentence(AiDraft draft) {
		if (draft.sentences() == null) {
			return false;
		}
		for (AiSentence s : draft.sentences()) {
			if (s != null && s.text() != null && !s.text().isBlank()) {
				return true;
			}
		}
		return false;
	}

	private static Map<String, AiDraft> indexDrafts(AiDraftSet set, List<QuestionResponse> questions) {
		Map<String, QuestionResponse> validQuestions = new HashMap<>();
		for (QuestionResponse q : questions) {
			validQuestions.put(q.id(), q);
		}
		Map<String, AiDraft> byId = new LinkedHashMap<>();
		if (set != null && set.drafts() != null) {
			for (AiDraft draft : set.drafts()) {
				if (draft == null || draft.questionId() == null) {
					continue;
				}
				if (validQuestions.containsKey(draft.questionId())) {
					byId.putIfAbsent(draft.questionId(), draft);
				}
			}
		}
		return byId;
	}

	private static DraftResponse assembleOne(
			QuestionResponse question,
			AiDraft aiDraft,
			SourceRegistry sources,
			boolean shortened) {
		List<DraftSentenceResponse> sentences = new ArrayList<>();
		if (aiDraft != null && aiDraft.sentences() != null) {
			for (AiSentence raw : aiDraft.sentences()) {
				if (raw == null || raw.text() == null || raw.text().isBlank()) {
					continue;
				}
				sentences.add(verifySentence(raw.text().trim(), raw.sourceType(), raw.sourceId(), sources));
			}
		}
		if (sentences.isEmpty()) {
			sentences.add(new DraftSentenceResponse(
					FALLBACK_SENTENCE,
					SourceType.NONE,
					null,
					null,
					false,
					VerifyNote.NO_SOURCE,
					true));
		}

		String text = sentences.stream()
				.map(DraftSentenceResponse::text)
				.collect(Collectors.joining(" "));

		int withSpaces = CharCounter.withSpaces(text);
		int withoutSpaces = CharCounter.withoutSpaces(text);
		Integer charLimit = question.charLimit();
		int relevantCount = question.limitIncludesSpaces() ? withSpaces : withoutSpaces;
		boolean overLimit = charLimit != null && relevantCount > charLimit;

		List<String> blanks = extractBlanks(text);
		List<String> coachingComments = buildComments(aiDraft, blanks.size(), sentences, charLimit, overLimit);

		return new DraftResponse(
				question.id(),
				text,
				List.copyOf(sentences),
				withSpaces,
				withoutSpaces,
				charLimit,
				overLimit,
				shortened,
				blanks,
				coachingComments);
	}

	private static DraftSentenceResponse verifySentence(
			String text,
			String rawSourceType,
			String rawSourceId,
			SourceRegistry sources) {
		String normalizedType = rawSourceType == null ? "" : rawSourceType.trim().toUpperCase(Locale.ROOT);
		String sourceId = rawSourceId == null ? null : rawSourceId.trim();
		boolean hasBlank = text.contains("[빈칸:");

		SourceInfo source = switch (normalizedType) {
			case "CARD" -> sourceId == null ? null : sources.cards().get(sourceId);
			case "ANSWER" -> sourceId == null ? null : sources.answers().get(sourceId);
			default -> null;
		};

		if (source == null) {
			return new DraftSentenceResponse(
					text,
					SourceType.NONE,
					null,
					null,
					false,
					VerifyNote.NO_SOURCE,
					hasBlank);
		}

		SourceType resolvedType = "CARD".equals(normalizedType) ? SourceType.CARD : SourceType.ANSWER;
		boolean verified = NumberGuard.unsupported(text, source.text()).isEmpty();
		VerifyNote verifyNote = verified ? null : VerifyNote.NUMBER_NOT_IN_SOURCE;
		return new DraftSentenceResponse(
				text,
				resolvedType,
				source.id(),
				source.label(),
				verified,
				verifyNote,
				hasBlank);
	}

	private static List<String> extractBlanks(String text) {
		List<String> blanks = new ArrayList<>();
		Matcher matcher = BLANK_PATTERN.matcher(text);
		while (matcher.find()) {
			blanks.add(matcher.group(1));
		}
		return List.copyOf(blanks);
	}

	private static List<String> buildComments(
			AiDraft aiDraft,
			int blankCount,
			List<DraftSentenceResponse> sentences,
			Integer charLimit,
			boolean overLimit) {
		List<String> comments = new ArrayList<>();
		if (aiDraft != null && aiDraft.coachingComments() != null) {
			for (String c : aiDraft.coachingComments()) {
				if (comments.size() >= MAX_AI_COACHING_COMMENTS) {
					break;
				}
				if (c != null && !c.isBlank()) {
					comments.add(c.trim());
				}
			}
		}
		if (blankCount > 0) {
			comments.add("빈칸 " + blankCount + "곳을 본인 경험으로 채워 주세요.");
		}
		long unverifiedCount = sentences.stream().filter(s -> !s.verified()).count();
		if (unverifiedCount > 0) {
			comments.add("출처가 확인되지 않은 문장 " + unverifiedCount + "개를 직접 확인해 주세요.");
		}
		if (overLimit) {
			comments.add("글자 수 제한(" + charLimit + "자)을 넘었습니다.");
		}
		return List.copyOf(comments);
	}

	private static List<AiSource> buildAiSources(AnalysisData analysis) {
		List<AiSource> sources = new ArrayList<>();
		if (analysis.cards() != null) {
			for (ExperienceCardResponse card : analysis.cards()) {
				sources.add(new AiSource("CARD", card.id(), cardSourceText(card)));
			}
		}
		if (analysis.coachingQuestions() != null) {
			for (CoachingQuestionResponse cq : analysis.coachingQuestions()) {
				if (cq.answer() != null && !cq.answer().isBlank()) {
					sources.add(new AiSource("ANSWER", cq.id(), cq.answer()));
				}
			}
		}
		return List.copyOf(sources);
	}

	private static String cardSourceText(ExperienceCardResponse card) {
		List<String> parts = new ArrayList<>();
		addIfNotBlank(parts, card.title());
		addIfNotBlank(parts, card.situation());
		addIfNotBlank(parts, card.role());
		addIfNotBlank(parts, card.action());
		addIfNotBlank(parts, card.result());
		return String.join(" ", parts);
	}

	private static void addIfNotBlank(List<String> list, String value) {
		if (value != null && !value.isBlank()) {
			list.add(value.trim());
		}
	}

	private static String answerSourceLabel(String question) {
		String q = question == null ? "" : question;
		int codePointCount = q.codePointCount(0, q.length());
		String prefix = codePointCount <= ANSWER_LABEL_MAX_CHARS
				? q
				: q.substring(0, q.offsetByCodePoints(0, ANSWER_LABEL_MAX_CHARS));
		return "답변: " + prefix.stripTrailing();
	}

	private record SourceInfo(String id, String label, String text) {
	}

	private record SourceRegistry(Map<String, SourceInfo> cards, Map<String, SourceInfo> answers) {

		static SourceRegistry from(AnalysisData analysis) {
			Map<String, SourceInfo> cards = new HashMap<>();
			if (analysis.cards() != null) {
				for (ExperienceCardResponse c : analysis.cards()) {
					cards.put(c.id(), new SourceInfo(c.id(), c.title(), cardSourceText(c)));
				}
			}
			Map<String, SourceInfo> answers = new HashMap<>();
			if (analysis.coachingQuestions() != null) {
				for (CoachingQuestionResponse cq : analysis.coachingQuestions()) {
					if (cq.answer() != null && !cq.answer().isBlank()) {
						answers.put(cq.id(), new SourceInfo(cq.id(), answerSourceLabel(cq.question()), cq.answer()));
					}
				}
			}
			return new SourceRegistry(cards, answers);
		}
	}
}
