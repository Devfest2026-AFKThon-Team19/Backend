package com.lapis0875.api.ai;

import java.time.LocalDate;

import com.lapis0875.api.common.AiUnavailableException;

/**
 * The AI provider behind analysis and drafts. Implementations throw {@link AiUnavailableException}
 * when the provider fails; their output is checked by the BE before use.
 */
public interface ApplicationAi {

	AiAnalysis analyze(String postingText, String memoText, LocalDate today);

	/** A question with {@code previousText != null} is a shorten request. */
	AiDraftSet draft(AiDraftRequest request);
}
