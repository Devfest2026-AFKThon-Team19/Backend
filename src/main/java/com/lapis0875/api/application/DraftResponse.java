package com.lapis0875.api.application;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

/** One draft per question, in question order. */
public record DraftResponse(
		@Schema(requiredMode = REQUIRED, example = "q1") String questionId,
		@Schema(requiredMode = REQUIRED, description = "sentences[].text joined with one space") String text,
		@Schema(requiredMode = REQUIRED) List<DraftSentenceResponse> sentences,
		@Schema(requiredMode = REQUIRED) int charCountWithSpaces,
		@Schema(requiredMode = REQUIRED) int charCountWithoutSpaces,
		@Schema(description = "Copied from the question") Integer charLimit,
		@Schema(requiredMode = REQUIRED, description = "False when charLimit is null") boolean overLimit,
		@Schema(requiredMode = REQUIRED, description = "The shorten retry's text was adopted") boolean shortened,
		@Schema(requiredMode = REQUIRED, description = "The X of every [빈칸: X] in text") List<String> blanks,
		@Schema(requiredMode = REQUIRED) List<String> coachingComments) {
}
