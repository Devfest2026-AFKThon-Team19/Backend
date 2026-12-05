package com.lapis0875.api.ai;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Strict JSON Schemas for OpenAI Responses API Structured Outputs ({@code strict: true}).
 * Every object sets {@code additionalProperties: false} and lists every property in {@code required}.
 * Property names mirror {@link AiAnalysis} and {@link AiDraftSet} records directly.
 */
final class OpenAiSchemas {

	static final String ANALYSIS_SCHEMA_NAME = "application_analysis";
	static final String DRAFT_SCHEMA_NAME = "application_drafts";

	private static final Map<String, Object> ANALYSIS_SCHEMA = buildAnalysisSchema();
	private static final Map<String, Object> DRAFT_SCHEMA = buildDraftSchema();

	private OpenAiSchemas() {
	}

	static Map<String, Object> analysisSchema() {
		return ANALYSIS_SCHEMA;
	}

	static Map<String, Object> draftSchema() {
		return DRAFT_SCHEMA;
	}

	private static Map<String, Object> buildAnalysisSchema() {
		Map<String, Object> questionProps = new LinkedHashMap<>();
		questionProps.put("text", stringType("자기소개서 문항 내용"));
		questionProps.put("charLimit", nullableIntegerType("공고에 명시된 글자 수 제한 정수, 없으면 null"));
		questionProps.put("limitIncludesSpaces", booleanType("공백 제외라고 명시된 경우에만 false, 그 외 true"));
		Map<String, Object> questionSchema = objectSchema(questionProps);

		Map<String, Object> requirementProps = new LinkedHashMap<>();
		requirementProps.put("text", stringType("요구 역량 또는 우대 사항 요약"));
		requirementProps.put("category", enumType(List.of("REQUIRED", "PREFERRED"), "필수(REQUIRED) 또는 우대(PREFERRED)"));
		Map<String, Object> requirementSchema = objectSchema(requirementProps);

		Map<String, Object> cardProps = new LinkedHashMap<>();
		cardProps.put("title", stringType("경험 카드의 짧은 제목"));
		cardProps.put("situation", nullableStringType("경험의 배경·상황, 메모에 없으면 null"));
		cardProps.put("role", nullableStringType("맡은 역할, 메모에 없으면 null"));
		cardProps.put("action", nullableStringType("구체적 행동·기여, 메모에 없으면 null"));
		cardProps.put("result", nullableStringType("성과·결과, 메모에 없거나 미정리면 null"));
		cardProps.put("requirementIndexes", arraySchema(integerType("연결되는 requirements의 0-based 인덱스")));
		Map<String, Object> cardSchema = objectSchema(cardProps);

		Map<String, Object> coachingQuestionProps = new LinkedHashMap<>();
		coachingQuestionProps.put("cardIndex", integerType("해당 경험 카드의 0-based 인덱스"));
		coachingQuestionProps.put("field", enumType(List.of("SITUATION", "ROLE", "ACTION", "RESULT"), "비어 있는 카드 필드"));
		coachingQuestionProps.put("question", stringType("해당 비어 있는 필드를 채우기 위한 한국어 코칭 질문"));
		Map<String, Object> coachingQuestionSchema = objectSchema(coachingQuestionProps);

		Map<String, Object> rootProps = new LinkedHashMap<>();
		rootProps.put("companyName", nullableStringType("공고의 회사명, 없으면 null"));
		rootProps.put("positionTitle", nullableStringType("공고의 모집 직무명, 없으면 null"));
		rootProps.put("deadline", nullableStringType("접수 마감일 YYYY-MM-DD, 공고에 없으면 null"));
		rootProps.put("deadlineSourceText", nullableStringType("공고 원문에서 그대로 발췌한 마감일 문구, 없으면 null"));
		rootProps.put("questions", arraySchema(questionSchema));
		rootProps.put("requirements", arraySchema(requirementSchema));
		rootProps.put("cards", arraySchema(cardSchema));
		rootProps.put("coachingQuestions", arraySchema(coachingQuestionSchema));
		return objectSchema(rootProps);
	}

	private static Map<String, Object> buildDraftSchema() {
		Map<String, Object> sentenceProps = new LinkedHashMap<>();
		sentenceProps.put("text", stringType("초안 문장 1개"));
		sentenceProps.put("sourceType", enumType(List.of("CARD", "ANSWER", "NONE"), "문장 출처 유형"));
		sentenceProps.put("sourceId", nullableStringType("CARD면 c..., ANSWER면 cq..., NONE이면 null"));
		Map<String, Object> sentenceSchema = objectSchema(sentenceProps);

		Map<String, Object> draftProps = new LinkedHashMap<>();
		draftProps.put("questionId", stringType("입력된 문항의 questionId"));
		draftProps.put("sentences", arraySchema(sentenceSchema));
		draftProps.put("coachingComments", arraySchema(stringType("짧은 한국어 코칭 코멘트 (최대 3개)")));
		Map<String, Object> draftSchema = objectSchema(draftProps);

		Map<String, Object> rootProps = new LinkedHashMap<>();
		rootProps.put("drafts", arraySchema(draftSchema));
		return objectSchema(rootProps);
	}

	private static Map<String, Object> objectSchema(Map<String, Object> properties) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "object");
		schema.put("properties", Collections.unmodifiableMap(new LinkedHashMap<>(properties)));
		schema.put("required", List.copyOf(properties.keySet()));
		schema.put("additionalProperties", false);
		return Collections.unmodifiableMap(schema);
	}

	private static Map<String, Object> arraySchema(Map<String, Object> itemSchema) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "array");
		schema.put("items", itemSchema);
		return Collections.unmodifiableMap(schema);
	}

	private static Map<String, Object> stringType(String description) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "string");
		schema.put("description", description);
		return Collections.unmodifiableMap(schema);
	}

	private static Map<String, Object> nullableStringType(String description) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", List.of("string", "null"));
		schema.put("description", description);
		return Collections.unmodifiableMap(schema);
	}

	private static Map<String, Object> integerType(String description) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "integer");
		schema.put("description", description);
		return Collections.unmodifiableMap(schema);
	}

	private static Map<String, Object> nullableIntegerType(String description) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", List.of("integer", "null"));
		schema.put("description", description);
		return Collections.unmodifiableMap(schema);
	}

	private static Map<String, Object> booleanType(String description) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "boolean");
		schema.put("description", description);
		return Collections.unmodifiableMap(schema);
	}

	private static Map<String, Object> enumType(List<String> values, String description) {
		Map<String, Object> schema = new LinkedHashMap<>();
		schema.put("type", "string");
		schema.put("enum", List.copyOf(values));
		schema.put("description", description);
		return Collections.unmodifiableMap(schema);
	}
}
