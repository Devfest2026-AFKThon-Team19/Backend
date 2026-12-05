package com.lapis0875.api.ai;

import java.util.List;

public record AiDraftRequest(
		String companyName,
		String positionTitle,
		List<String> requirements,
		List<AiDraftQuestion> questions,
		List<AiSource> sources) {
}
