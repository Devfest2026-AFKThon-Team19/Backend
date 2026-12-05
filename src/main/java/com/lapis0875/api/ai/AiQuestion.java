package com.lapis0875.api.ai;

public record AiQuestion(
		String text,
		Integer charLimit,
		Boolean limitIncludesSpaces) {
}
