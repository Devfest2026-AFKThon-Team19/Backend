package com.lapis0875.api.application;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.lapis0875.api.ai.AiAnalysis;
import com.lapis0875.api.ai.AiCard;
import com.lapis0875.api.ai.AiCoachingQuestion;
import com.lapis0875.api.ai.AiQuestion;
import com.lapis0875.api.ai.AiRequirement;
import com.lapis0875.api.application.CoachingQuestionResponse.Field;
import com.lapis0875.api.application.QuestionResponse.Origin;
import com.lapis0875.api.application.RequirementResponse.Category;

/** Applies deterministic BE checks to raw AI analysis output before persistence. */
public final class AnalysisAssembler {

	private static final int MAX_QUESTIONS = 5;
	private static final int MAX_REQUIREMENTS = 8;
	private static final int MAX_CARDS = 5;
	private static final int MAX_SHORT_TEXT = 200;
	private static final String DEFAULT_QUESTION_TEXT = "지원 동기와 직무 관련 강점을 작성해 주세요.";
	private static final List<Field> FIELD_ORDER = List.of(Field.SITUATION, Field.ROLE, Field.ACTION, Field.RESULT);

	private AnalysisAssembler() {
	}

	public static AnalysisResult assemble(
			AiAnalysis ai,
			String postingText,
			String memoText,
			LocalDate deadlineOverride) {
		String safePosting = postingText == null ? "" : postingText;
		String safeMemo = memoText == null ? "" : memoText;
		Set<String> postingTokens = NumberGuard.extractTokens(safePosting);

		String companyName = ai == null ? null : truncate(trimToNull(ai.companyName()), MAX_SHORT_TEXT);
		String positionTitle = ai == null ? null : truncate(trimToNull(ai.positionTitle()), MAX_SHORT_TEXT);

		LocalDate deadline;
		String deadlineSourceText;
		if (deadlineOverride != null) {
			deadline = deadlineOverride;
			deadlineSourceText = null;
		} else {
			deadline = verifyDeadline(ai == null ? null : ai.deadline(), postingTokens);
			deadlineSourceText = deadline != null
					? verifyDeadlineSource(ai == null ? null : ai.deadlineSourceText(), safePosting)
					: null;
		}

		List<QuestionResponse> questions = assembleQuestions(ai == null ? null : ai.questions(), postingTokens);

		Map<Integer, String> origReqIndexToId = new HashMap<>();
		List<PendingRequirement> pendingRequirements = new ArrayList<>();
		Map<String, Set<String>> matchedCardsByReqId = new LinkedHashMap<>();
		if (ai != null && ai.requirements() != null) {
			List<AiRequirement> aiReqs = ai.requirements();
			for (int i = 0; i < aiReqs.size() && pendingRequirements.size() < MAX_REQUIREMENTS; i++) {
				AiRequirement r = aiReqs.get(i);
				if (r == null) {
					continue;
				}
				String text = trimToNull(r.text());
				if (text == null) {
					continue;
				}
				String id = "r" + (pendingRequirements.size() + 1);
				origReqIndexToId.put(i, id);
				pendingRequirements.add(new PendingRequirement(id, text, parseCategory(r.category())));
				matchedCardsByReqId.put(id, new LinkedHashSet<>());
			}
		}

		Map<Integer, String> origCardIndexToId = new HashMap<>();
		List<ExperienceCardResponse> cards = new ArrayList<>();
		if (ai != null && ai.cards() != null) {
			List<AiCard> aiCards = ai.cards();
			for (int i = 0; i < aiCards.size() && cards.size() < MAX_CARDS; i++) {
				AiCard c = aiCards.get(i);
				if (c == null) {
					continue;
				}
				String title = trimToNull(c.title());
				String situation = filterCardField(c.situation(), safeMemo);
				String role = filterCardField(c.role(), safeMemo);
				String action = filterCardField(c.action(), safeMemo);
				String result = filterCardField(c.result(), safeMemo);
				if (title == null && situation == null && role == null && action == null && result == null) {
					continue;
				}
				int cardNumber = cards.size() + 1;
				String cardId = "c" + cardNumber;
				origCardIndexToId.put(i, cardId);
				String resolvedTitle = title != null ? title : ("경험 " + cardNumber);

				Set<String> reqIds = new LinkedHashSet<>();
				if (c.requirementIndexes() != null) {
					for (Integer reqIdx : c.requirementIndexes()) {
						if (reqIdx == null) {
							continue;
						}
						String reqId = origReqIndexToId.get(reqIdx);
						if (reqId != null) {
							reqIds.add(reqId);
							matchedCardsByReqId.get(reqId).add(cardId);
						}
					}
				}
				cards.add(new ExperienceCardResponse(
						cardId, resolvedTitle, situation, role, action, result, List.copyOf(reqIds)));
			}
		}

		List<RequirementResponse> requirements = new ArrayList<>(pendingRequirements.size());
		for (PendingRequirement pr : pendingRequirements) {
			requirements.add(new RequirementResponse(
					pr.id(), pr.text(), pr.category(), List.copyOf(matchedCardsByReqId.get(pr.id()))));
		}

		List<CoachingQuestionResponse> coachingQuestions = assembleCoachingQuestions(
				ai == null ? null : ai.coachingQuestions(), origCardIndexToId, cards);

		AnalysisData data = new AnalysisData(
				deadlineSourceText,
				List.copyOf(questions),
				List.copyOf(requirements),
				List.copyOf(cards),
				List.copyOf(coachingQuestions));
		return new AnalysisResult(companyName, positionTitle, deadline, data);
	}

	private static LocalDate verifyDeadline(String rawDeadline, Set<String> postingTokens) {
		String trimmed = trimToNull(rawDeadline);
		if (trimmed == null) {
			return null;
		}
		LocalDate parsed;
		try {
			parsed = LocalDate.parse(trimmed);
		} catch (DateTimeParseException ex) {
			return null;
		}
		boolean monthAndDay = hasDateComponent(postingTokens, parsed.getMonthValue())
				&& hasDateComponent(postingTokens, parsed.getDayOfMonth());
		if (monthAndDay || hasDotDateToken(postingTokens, parsed)) {
			return parsed;
		}
		return null;
	}

	private static boolean hasDateComponent(Set<String> tokens, int value) {
		if (tokens.contains(String.valueOf(value))) {
			return true;
		}
		return value < 10 && tokens.contains("0" + value);
	}

	private static boolean hasDotDateToken(Set<String> tokens, LocalDate date) {
		int y = date.getYear();
		int m = date.getMonthValue();
		int d = date.getDayOfMonth();
		for (String token : tokens) {
			String[] parts = token.split("\\.");
			if (parts.length == 3
					&& matchesInt(parts[0], y)
					&& matchesInt(parts[1], m)
					&& matchesInt(parts[2], d)) {
				return true;
			}
		}
		return false;
	}

	private static boolean matchesInt(String part, int expected) {
		try {
			return Integer.parseInt(part) == expected;
		} catch (NumberFormatException ex) {
			return false;
		}
	}

	private static String verifyDeadlineSource(String rawSource, String postingText) {
		String trimmed = trimToNull(rawSource);
		if (trimmed == null) {
			return null;
		}
		String normalizedPosting = normalizeWhitespace(postingText);
		String normalizedSource = normalizeWhitespace(trimmed);
		return normalizedPosting.contains(normalizedSource) ? trimmed : null;
	}

	private static String normalizeWhitespace(String text) {
		return text.trim().replaceAll("\\s+", " ");
	}

	private static List<QuestionResponse> assembleQuestions(List<AiQuestion> aiQuestions, Set<String> postingTokens) {
		List<QuestionResponse> questions = new ArrayList<>();
		if (aiQuestions != null) {
			for (AiQuestion q : aiQuestions) {
				if (questions.size() >= MAX_QUESTIONS) {
					break;
				}
				if (q == null) {
					continue;
				}
				String text = trimToNull(q.text());
				if (text == null) {
					continue;
				}
				Integer charLimit = (q.charLimit() != null
						&& q.charLimit() > 0
						&& postingTokens.contains(String.valueOf(q.charLimit())))
						? q.charLimit()
						: null;
				boolean limitIncludesSpaces = q.limitIncludesSpaces() == null || q.limitIncludesSpaces();
				int order = questions.size() + 1;
				questions.add(new QuestionResponse(
						"q" + order, order, text, charLimit, limitIncludesSpaces, Origin.POSTING));
			}
		}
		if (questions.isEmpty()) {
			questions.add(new QuestionResponse("q1", 1, DEFAULT_QUESTION_TEXT, null, true, Origin.DEFAULT));
		}
		return questions;
	}

	private static Category parseCategory(String raw) {
		String trimmed = trimToNull(raw);
		if (trimmed != null && "PREFERRED".equalsIgnoreCase(trimmed)) {
			return Category.PREFERRED;
		}
		return Category.REQUIRED;
	}

	private static String filterCardField(String raw, String memoText) {
		String trimmed = trimToNull(raw);
		if (trimmed == null) {
			return null;
		}
		if (!NumberGuard.unsupported(trimmed, memoText).isEmpty()) {
			return null;
		}
		return trimmed;
	}

	private static List<CoachingQuestionResponse> assembleCoachingQuestions(
			List<AiCoachingQuestion> aiCoachingQuestions,
			Map<Integer, String> origCardIndexToId,
			List<ExperienceCardResponse> cards) {
		Map<CardFieldKey, String> aiQuestions = new HashMap<>();
		if (aiCoachingQuestions != null) {
			for (AiCoachingQuestion acq : aiCoachingQuestions) {
				if (acq == null || acq.cardIndex() == null) {
					continue;
				}
				String cardId = origCardIndexToId.get(acq.cardIndex());
				if (cardId == null) {
					continue;
				}
				Field field = parseField(acq.field());
				if (field == null) {
					continue;
				}
				String question = trimToNull(acq.question());
				if (question == null) {
					continue;
				}
				aiQuestions.putIfAbsent(new CardFieldKey(cardId, field), question);
			}
		}

		List<CoachingQuestionResponse> result = new ArrayList<>();
		for (ExperienceCardResponse card : cards) {
			for (Field field : FIELD_ORDER) {
				if (cardFieldValue(card, field) != null) {
					continue;
				}
				String id = "cq" + (result.size() + 1);
				String question = aiQuestions.getOrDefault(
						new CardFieldKey(card.id(), field),
						card.title() + " 경험에서 " + field.label() + "을(를) 구체적으로 알려 주세요.");
				result.add(new CoachingQuestionResponse(id, card.id(), field, field.label(), question, null));
			}
		}
		return result;
	}

	private static Field parseField(String raw) {
		String trimmed = trimToNull(raw);
		if (trimmed == null) {
			return null;
		}
		return switch (trimmed.toUpperCase(Locale.ROOT)) {
			case "SITUATION" -> Field.SITUATION;
			case "ROLE" -> Field.ROLE;
			case "ACTION" -> Field.ACTION;
			case "RESULT" -> Field.RESULT;
			default -> null;
		};
	}

	private static String cardFieldValue(ExperienceCardResponse card, Field field) {
		return switch (field) {
			case SITUATION -> card.situation();
			case ROLE -> card.role();
			case ACTION -> card.action();
			case RESULT -> card.result();
		};
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	private static String truncate(String value, int maxLength) {
		if (value == null || value.length() <= maxLength) {
			return value;
		}
		return value.substring(0, maxLength);
	}

	private record PendingRequirement(String id, String text, Category category) {
	}

	private record CardFieldKey(String cardId, Field field) {
	}
}
