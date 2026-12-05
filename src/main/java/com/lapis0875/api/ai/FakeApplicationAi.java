package com.lapis0875.api.ai;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.lapis0875.api.common.AiUnavailableException;
import com.lapis0875.api.common.AiUnavailableException.Reason;

/**
 * Deterministic fake {@link ApplicationAi} for tests and optional local development.
 * Any input containing {@value #FAIL_MARKER} throws {@link AiUnavailableException} with {@link Reason#INVALID_OUTPUT}.
 */
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "fake")
public class FakeApplicationAi implements ApplicationAi {

	private static final Logger log = LoggerFactory.getLogger(FakeApplicationAi.class);

	static final String FAIL_MARKER = "__AI_FAIL__";

	private static final Pattern DATE_PATTERN = Pattern.compile(
			"(?<ky>\\d{4})년\\s*(?<km>\\d{1,2})월\\s*(?<kd>\\d{1,2})일|(?<iy>\\d{4})-(?<im>\\d{1,2})-(?<id>\\d{1,2})");
	private static final Pattern NUMBERED_QUESTION_PATTERN = Pattern.compile("^\\s*\\d+[.)]\\s+(.+?)\\s*$");
	private static final Pattern CHAR_LIMIT_PATTERN = Pattern.compile("(\\d[\\d,]*)\\s*자");

	private static final List<AiRequirement> FIXED_REQUIREMENTS = List.of(
			new AiRequirement("직무 관련 개발 및 문제 해결 경험", "REQUIRED"),
			new AiRequirement("협업 및 커뮤니케이션 역량", "PREFERRED"));

	private static final List<AiCoachingQuestion> FIXED_COACHING_QUESTIONS = List.of(
			new AiCoachingQuestion(0, "SITUATION", "핵심 경험의 배경과 상황을 알려 주세요."),
			new AiCoachingQuestion(0, "ROLE", "핵심 경험에서 맡은 역할을 알려 주세요."),
			new AiCoachingQuestion(0, "RESULT", "핵심 경험의 구체적인 결과를 알려 주세요."));

	private static final String BLANK_SENTENCE = "[빈칸: 결과 수치]";
	private static final List<String> FIXED_COACHING_COMMENTS = List.of(
			"구체적인 경험과 수치를 중심으로 문장을 다듬어 보세요.");

	public FakeApplicationAi() {
		log.warn("Using FakeApplicationAi (app.ai.provider=fake); do not use in production.");
	}

	@Override
	public AiAnalysis analyze(String postingText, String memoText, LocalDate today) {
		checkFailMarker(postingText);
		checkFailMarker(memoText);

		ExtractedDate extractedDate = extractFirstDate(postingText);
		List<AiQuestion> questions = extractQuestions(postingText);
		String firstMemoLine = firstNonBlankLine(memoText);

		List<AiCard> cards = firstMemoLine == null
				? List.of()
				: List.of(new AiCard("핵심 경험", null, null, firstMemoLine, null, List.of(0)));

		List<AiCoachingQuestion> coachingQuestions = cards.isEmpty() ? List.of() : FIXED_COACHING_QUESTIONS;

		return new AiAnalysis(
				"예시 회사",
				"예시 직무",
				extractedDate != null ? extractedDate.isoDate() : null,
				extractedDate != null ? extractedDate.sourceText() : null,
				questions,
				FIXED_REQUIREMENTS,
				cards,
				coachingQuestions);
	}

	@Override
	public AiDraftSet draft(AiDraftRequest request) {
		if (request == null) {
			return new AiDraftSet(List.of());
		}
		checkDraftFailMarker(request);

		List<AiSource> sources = request.sources() != null ? request.sources() : List.of();
		List<AiDraftQuestion> questions = request.questions() != null ? request.questions() : List.of();

		AiSource firstCard = null;
		List<AiSource> answers = new ArrayList<>();
		for (AiSource source : sources) {
			if (source == null) {
				continue;
			}
			if ("CARD".equals(source.sourceType()) && firstCard == null) {
				firstCard = source;
			} else if ("ANSWER".equals(source.sourceType())) {
				answers.add(source);
			}
		}

		List<AiDraft> drafts = new ArrayList<>(questions.size());
		for (AiDraftQuestion question : questions) {
			List<AiSentence> sentences = buildSentences(firstCard, answers, question);
			drafts.add(new AiDraft(question.questionId(), sentences, FIXED_COACHING_COMMENTS));
		}
		return new AiDraftSet(drafts);
	}

	private static List<AiSentence> buildSentences(
			AiSource firstCard,
			List<AiSource> answers,
			AiDraftQuestion question) {
		List<AiSentence> sentences = new ArrayList<>();
		if (firstCard != null && firstCard.text() != null && !firstCard.text().isBlank()) {
			sentences.add(new AiSentence(firstCard.text().trim(), "CARD", firstCard.sourceId()));
		}
		for (AiSource answer : answers) {
			if (answer.text() != null && !answer.text().isBlank()) {
				sentences.add(new AiSentence(answer.text().trim(), "ANSWER", answer.sourceId()));
			}
		}
		sentences.add(new AiSentence(BLANK_SENTENCE, "NONE", null));

		if (question.previousText() != null && question.targetChars() != null && question.targetChars() > 0) {
			return shortenSentences(sentences, question.targetChars());
		}
		return sentences;
	}

	private static List<AiSentence> shortenSentences(List<AiSentence> sentences, int targetChars) {
		int total = joinedLength(sentences);
		if (total <= targetChars) {
			return sentences;
		}
		List<AiSentence> mutable = new ArrayList<>(sentences);
		for (int i = 0; i < mutable.size() && total > targetChars; i++) {
			AiSentence s = mutable.get(i);
			if ("NONE".equals(s.sourceType())) {
				continue;
			}
			int excess = total - targetChars;
			String shortened = dropTrailingWords(s.text(), Math.max(1, s.text().length() - excess));
			if (shortened.length() < s.text().length()) {
				mutable.set(i, new AiSentence(shortened, s.sourceType(), s.sourceId()));
				total = joinedLength(mutable);
			}
		}
		return mutable;
	}

	private static String dropTrailingWords(String text, int maxLen) {
		String[] words = text.split("\\s+");
		if (words.length <= 1) {
			return text;
		}
		StringBuilder sb = new StringBuilder(words[0]);
		for (int i = 1; i < words.length; i++) {
			if (sb.length() + 1 + words[i].length() > maxLen) {
				break;
			}
			sb.append(' ').append(words[i]);
		}
		return sb.toString();
	}

	private static int joinedLength(List<AiSentence> sentences) {
		int sum = 0;
		for (int i = 0; i < sentences.size(); i++) {
			if (i > 0) {
				sum++;
			}
			sum += sentences.get(i).text().length();
		}
		return sum;
	}

	private static ExtractedDate extractFirstDate(String postingText) {
		if (postingText == null || postingText.isBlank()) {
			return null;
		}
		Matcher matcher = DATE_PATTERN.matcher(postingText);
		while (matcher.find()) {
			String yearStr = matcher.group("ky") != null ? matcher.group("ky") : matcher.group("iy");
			String monthStr = matcher.group("km") != null ? matcher.group("km") : matcher.group("im");
			String dayStr = matcher.group("kd") != null ? matcher.group("kd") : matcher.group("id");
			try {
				LocalDate date = LocalDate.of(
						Integer.parseInt(yearStr),
						Integer.parseInt(monthStr),
						Integer.parseInt(dayStr));
				return new ExtractedDate(date.toString(), matcher.group(0));
			} catch (DateTimeException | NumberFormatException ignored) {
				// Ignore invalid calendar dates and continue searching.
			}
		}
		return null;
	}

	private static List<AiQuestion> extractQuestions(String postingText) {
		if (postingText == null || postingText.isBlank()) {
			return List.of();
		}
		List<AiQuestion> questions = new ArrayList<>();
		for (String line : postingText.split("\\R")) {
			Matcher lineMatcher = NUMBERED_QUESTION_PATTERN.matcher(line);
			if (!lineMatcher.matches()) {
				continue;
			}
			String questionText = lineMatcher.group(1).trim();
			Integer charLimit = extractCharLimit(questionText);
			boolean includesSpaces = !questionText.contains("공백 제외");
			questions.add(new AiQuestion(questionText, charLimit, includesSpaces));
		}
		return questions;
	}

	private static Integer extractCharLimit(String text) {
		Matcher matcher = CHAR_LIMIT_PATTERN.matcher(text);
		if (!matcher.find()) {
			return null;
		}
		try {
			return Integer.parseInt(matcher.group(1).replace(",", ""));
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private static String firstNonBlankLine(String memoText) {
		if (memoText == null || memoText.isBlank()) {
			return null;
		}
		for (String line : memoText.split("\\R")) {
			String trimmed = line.trim();
			if (!trimmed.isEmpty()) {
				return trimmed;
			}
		}
		return null;
	}

	private static void checkDraftFailMarker(AiDraftRequest request) {
		checkFailMarker(request.companyName());
		checkFailMarker(request.positionTitle());
		if (request.requirements() != null) {
			for (String req : request.requirements()) {
				checkFailMarker(req);
			}
		}
		if (request.questions() != null) {
			for (AiDraftQuestion q : request.questions()) {
				if (q != null) {
					checkFailMarker(q.questionId());
					checkFailMarker(q.text());
					checkFailMarker(q.previousText());
				}
			}
		}
		if (request.sources() != null) {
			for (AiSource s : request.sources()) {
				if (s != null) {
					checkFailMarker(s.sourceId());
					checkFailMarker(s.text());
				}
			}
		}
	}

	private static void checkFailMarker(String text) {
		if (text != null && text.contains(FAIL_MARKER)) {
			throw new AiUnavailableException(Reason.INVALID_OUTPUT, "Simulated AI failure (" + FAIL_MARKER + ")");
		}
	}

	private record ExtractedDate(String isoDate, String sourceText) {
	}
}
