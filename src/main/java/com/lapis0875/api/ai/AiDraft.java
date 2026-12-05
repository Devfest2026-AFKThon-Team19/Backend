package com.lapis0875.api.ai;

import java.util.List;

public record AiDraft(
		String questionId,
		List<AiSentence> sentences,
		List<String> coachingComments) {
}
