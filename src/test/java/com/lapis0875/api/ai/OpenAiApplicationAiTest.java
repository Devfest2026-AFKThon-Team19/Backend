package com.lapis0875.api.ai;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.lapis0875.api.common.AiUnavailableException;
import com.lapis0875.api.common.AiUnavailableException.Reason;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiApplicationAiTest {

	private static final String BASE_URL = "https://api.openai.com";
	private static final String RESPONSES_URL = BASE_URL + "/v1/responses";
	private static final String API_KEY = "sk-test-secret-key";
	private static final String MODEL = "gpt-6-luna";
	private static final String REASONING_EFFORT = "low";

	private ObjectMapper objectMapper;
	private MockRestServiceServer server;
	private OpenAiApplicationAi ai;

	@BeforeEach
	void setUp() {
		objectMapper = JsonMapper.builder().build();
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		ai = new OpenAiApplicationAi(builder, objectMapper, BASE_URL, API_KEY, MODEL, REASONING_EFFORT);
	}

	@Test
	void analyze_sendsExpectedRequestBodyHeadersAndStrictSchema_andMapsCompletedReply() {
		String analysisJson = """
				{
				  "companyName": "하늘핀테크",
				  "positionTitle": "백엔드 개발(신입)",
				  "deadline": "2026-12-19",
				  "deadlineSourceText": "2026년 12월 19일(토) 23:59",
				  "questions": [
				    { "text": "지원 동기를 작성해 주세요.", "charLimit": 500, "limitIncludesSpaces": true }
				  ],
				  "requirements": [
				    { "text": "Spring Boot REST API 개발 경험", "category": "REQUIRED" }
				  ],
				  "cards": [
				    {
				      "title": "캠퍼스마켓 백엔드 개발",
				      "situation": "캡스톤디자인 팀원 4명",
				      "role": "백엔드 담당",
				      "action": "Spring Boot로 API를 만듦",
				      "result": null,
				      "requirementIndexes": [0]
				    }
				  ],
				  "coachingQuestions": [
				    { "cardIndex": 0, "field": "RESULT", "question": "출시 후 어떤 성과가 있었나요?" }
				  ]
				}
				""";
		String responseEnvelope = completedEnvelope(analysisJson);

		server.expect(requestTo(RESPONSES_URL))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + API_KEY))
				.andExpect(request -> {
					String rawBody = ((MockClientHttpRequest) request).getBodyAsString(StandardCharsets.UTF_8);
					JsonNode body = objectMapper.readTree(rawBody);

					assertThat(body.path("model").asString()).isEqualTo(MODEL);
					assertThat(body.path("instructions").asString()).contains("<DATA>");
					assertThat(body.path("store").asBoolean()).isFalse();
					assertThat(body.path("max_output_tokens").asInt()).isEqualTo(8192);
					assertThat(body.path("reasoning").path("effort").asString()).isEqualTo(REASONING_EFFORT);

					JsonNode input = body.path("input");
					assertThat(input.isArray()).isTrue();
					assertThat(input.size()).isEqualTo(1);
					assertThat(input.get(0).path("role").asString()).isEqualTo("user");
					assertThat(input.get(0).path("content").asString()).contains("하늘핀테크").contains("캠퍼스마켓");

					JsonNode format = body.path("text").path("format");
					assertThat(format.path("type").asString()).isEqualTo("json_schema");
					assertThat(format.path("name").asString()).isEqualTo(OpenAiSchemas.ANALYSIS_SCHEMA_NAME);
					assertThat(format.path("strict").asBoolean()).isTrue();
					assertStrictJsonSchema(format.path("schema"), "$");
				})
				.andRespond(withSuccess(responseEnvelope, MediaType.APPLICATION_JSON));

		AiAnalysis result = ai.analyze("하늘핀테크 공고", "캠퍼스마켓 메모", LocalDate.of(2026, 12, 5));

		server.verify();
		assertThat(result.companyName()).isEqualTo("하늘핀테크");
		assertThat(result.positionTitle()).isEqualTo("백엔드 개발(신입)");
		assertThat(result.deadline()).isEqualTo("2026-12-19");
		assertThat(result.deadlineSourceText()).isEqualTo("2026년 12월 19일(토) 23:59");
		assertThat(result.questions()).containsExactly(new AiQuestion("지원 동기를 작성해 주세요.", 500, true));
		assertThat(result.requirements()).containsExactly(new AiRequirement("Spring Boot REST API 개발 경험", "REQUIRED"));
		assertThat(result.cards()).hasSize(1);
		assertThat(result.cards().get(0).result()).isNull();
		assertThat(result.coachingQuestions())
				.containsExactly(new AiCoachingQuestion(0, "RESULT", "출시 후 어떤 성과가 있었나요?"));
	}

	@Test
	void draft_sendsStrictDraftSchema_andMapsCompletedReply() {
		String draftJson = """
				{
				  "drafts": [
				    {
				      "questionId": "q1",
				      "sentences": [
				        { "text": "Spring Boot로 상품 API를 개발했습니다.", "sourceType": "CARD", "sourceId": "c1" },
				        { "text": "출시 후 한 달 동안 가입자 120명을 확보했습니다.", "sourceType": "ANSWER", "sourceId": "cq1" },
				        { "text": "[빈칸: 지원 동기]", "sourceType": "NONE", "sourceId": null }
				      ],
				      "coachingComments": ["지원 동기를 구체화해 보세요."]
				    }
				  ]
				}
				""";
		String responseEnvelope = completedEnvelope(draftJson);

		server.expect(requestTo(RESPONSES_URL))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + API_KEY))
				.andExpect(request -> {
					String rawBody = ((MockClientHttpRequest) request).getBodyAsString(StandardCharsets.UTF_8);
					JsonNode body = objectMapper.readTree(rawBody);

					assertThat(body.path("store").asBoolean()).isFalse();
					assertThat(body.path("max_output_tokens").asInt()).isEqualTo(8192);
					assertThat(body.path("reasoning").path("effort").asString()).isEqualTo(REASONING_EFFORT);

					JsonNode format = body.path("text").path("format");
					assertThat(format.path("type").asString()).isEqualTo("json_schema");
					assertThat(format.path("name").asString()).isEqualTo(OpenAiSchemas.DRAFT_SCHEMA_NAME);
					assertThat(format.path("strict").asBoolean()).isTrue();
					assertStrictJsonSchema(format.path("schema"), "$");
				})
				.andRespond(withSuccess(responseEnvelope, MediaType.APPLICATION_JSON));

		AiDraftRequest request = new AiDraftRequest(
				"하늘핀테크",
				"백엔드 개발(신입)",
				List.of("Spring Boot REST API 개발 경험"),
				List.of(new AiDraftQuestion("q1", "지원 동기를 작성해 주세요.", 450, null)),
				List.of(
						new AiSource("CARD", "c1", "Spring Boot로 상품 API를 만듦"),
						new AiSource("ANSWER", "cq1", "출시 후 한 달 동안 가입자 120명")));

		AiDraftSet result = ai.draft(request);

		server.verify();
		assertThat(result.drafts()).hasSize(1);
		AiDraft draft = result.drafts().get(0);
		assertThat(draft.questionId()).isEqualTo("q1");
		assertThat(draft.sentences()).hasSize(3);
		assertThat(draft.sentences().get(1)).isEqualTo(
				new AiSentence("출시 후 한 달 동안 가입자 120명을 확보했습니다.", "ANSWER", "cq1"));
		assertThat(draft.coachingComments()).containsExactly("지원 동기를 구체화해 보세요.");
	}

	@Test
	void draft_shortenRequest_includesPreviousTextInUserPrompt() {
		String shortenedJson = """
				{
				  "drafts": [
				    {
				      "questionId": "q1",
				      "sentences": [
				        { "text": "Spring Boot API를 개발했습니다.", "sourceType": "CARD", "sourceId": "c1" }
				      ],
				      "coachingComments": ["간결하게 정리되었습니다."]
				    }
				  ]
				}
				""";
		server.expect(requestTo(RESPONSES_URL))
				.andExpect(method(HttpMethod.POST))
				.andExpect(request -> {
					String rawBody = ((MockClientHttpRequest) request).getBodyAsString(StandardCharsets.UTF_8);
					JsonNode body = objectMapper.readTree(rawBody);
					String userContent = body.path("input").get(0).path("content").asString();
					assertThat(userContent).contains("previousText:").contains("매우 긴 기존 초안 문장입니다.");
				})
				.andRespond(withSuccess(completedEnvelope(shortenedJson), MediaType.APPLICATION_JSON));

		AiDraftRequest shortenRequest = new AiDraftRequest(
				"하늘핀테크",
				"백엔드 개발(신입)",
				List.of("Spring Boot"),
				List.of(new AiDraftQuestion("q1", "지원 동기", 425, "매우 긴 기존 초안 문장입니다.")),
				List.of(new AiSource("CARD", "c1", "Spring Boot API 개발")));

		AiDraftSet result = ai.draft(shortenRequest);

		server.verify();
		assertThat(result.drafts()).hasSize(1);
		assertThat(result.drafts().get(0).sentences()).containsExactly(
				new AiSentence("Spring Boot API를 개발했습니다.", "CARD", "c1"));
	}

	@Test
	void http500_mapsToUpstreamError() {
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withServerError().body("{\"error\":\"server failure\"}"));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.UPSTREAM_ERROR);
		server.verify();
	}

	@Test
	void http400_mapsToUpstreamError() {
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withBadRequest().body("{\"error\":\"bad request\"}"));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.UPSTREAM_ERROR);
		server.verify();
	}

	@Test
	void incompleteStatus_mapsToInvalidOutput() {
		String body = """
				{
				  "status": "incomplete",
				  "output": [
				    {
				      "type": "message",
				      "content": [{ "type": "output_text", "text": "{}" }]
				    }
				  ]
				}
				""";
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.INVALID_OUTPUT);
		server.verify();
	}

	@Test
	void refusalContent_mapsToInvalidOutput() {
		String body = """
				{
				  "status": "completed",
				  "output": [
				    {
				      "type": "message",
				      "content": [{ "type": "refusal", "refusal": "I cannot comply." }]
				    }
				  ]
				}
				""";
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.INVALID_OUTPUT);
		server.verify();
	}

	@Test
	void brokenEnvelopeJson_mapsToInvalidOutput() {
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withSuccess("{not-valid-json", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.INVALID_OUTPUT);
		server.verify();
	}

	@Test
	void brokenOutputTextJson_mapsToInvalidOutput() {
		String body = completedEnvelope("{broken-structured-json");
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.INVALID_OUTPUT);
		server.verify();
	}

	@Test
	void topLevelOutputTextWithoutOutputMessage_mapsToInvalidOutput() {
		String body = """
				{
				  "status": "completed",
				  "output_text": "{\\"drafts\\":[]}",
				  "output": []
				}
				""";
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.INVALID_OUTPUT);
		server.verify();
	}

	@Test
	void httpTimeoutException_mapsToTimeout() {
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withException(new HttpTimeoutException("request timed out")));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.TIMEOUT);
		server.verify();
	}

	@Test
	void socketTimeoutException_mapsToTimeout() {
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withException(new SocketTimeoutException("Read timed out")));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.TIMEOUT);
		server.verify();
	}

	@Test
	void connectErrors_mapToUpstreamError() {
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withException(new ConnectException("Connection refused")));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.UPSTREAM_ERROR);
		server.verify();

		server.reset();
		server.expect(requestTo(RESPONSES_URL))
				.andRespond(withException(new HttpConnectTimeoutException("connect timed out")));

		assertThatThrownBy(() -> ai.analyze("공고", "메모", LocalDate.of(2026, 12, 5)))
				.isInstanceOf(AiUnavailableException.class)
				.extracting(ex -> ((AiUnavailableException) ex).reason())
				.isEqualTo(Reason.UPSTREAM_ERROR);
		server.verify();
	}

	@Test
	void emptyOrBlankApiKey_failsConstruction() {
		assertThatThrownBy(() -> new OpenAiApplicationAi(objectMapper, BASE_URL, "", MODEL, REASONING_EFFORT))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> new OpenAiApplicationAi(objectMapper, BASE_URL, "   ", MODEL, REASONING_EFFORT))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> new OpenAiApplicationAi(objectMapper, BASE_URL, null, MODEL, REASONING_EFFORT))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> new OpenAiApplicationAi(RestClient.builder(), objectMapper, BASE_URL, "", MODEL, REASONING_EFFORT))
				.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void conditionalBeanSelection_registersOnlyConfiguredProvider() {
		ApplicationContextRunner runner = new ApplicationContextRunner()
				.withUserConfiguration(OpenAiApplicationAi.class, FakeApplicationAi.class)
				.withBean(ObjectMapper.class, () -> JsonMapper.builder().build());

		runner.withPropertyValues("app.ai.provider=openai", "app.ai.openai.api-key=sk-test")
				.run(context -> {
					assertThat(context).hasSingleBean(OpenAiApplicationAi.class);
					assertThat(context).doesNotHaveBean(FakeApplicationAi.class);
				});

		runner.withPropertyValues("app.ai.provider=openai", "app.ai.openai.api-key=")
				.run(context -> assertThat(context).hasFailed());

		runner.withPropertyValues("app.ai.provider=fake")
				.run(context -> {
					assertThat(context).hasSingleBean(FakeApplicationAi.class);
					assertThat(context).doesNotHaveBean(OpenAiApplicationAi.class);
				});

		runner.withPropertyValues("app.ai.provider=unknown")
				.run(context -> assertThat(context).doesNotHaveBean(ApplicationAi.class));
	}

	private String completedEnvelope(String outputText) {
		Map<String, Object> envelope = Map.of(
				"id", "resp_test_1",
				"status", "completed",
				"usage", Map.of("input_tokens", 100, "output_tokens", 50, "total_tokens", 150),
				"output", List.of(
						Map.of("type", "reasoning", "summary", List.of()),
						Map.of(
								"type", "message",
								"role", "assistant",
								"content", List.of(
										Map.of("type", "output_text", "text", outputText)))));
		return objectMapper.writeValueAsString(envelope);
	}

	private static void assertStrictJsonSchema(JsonNode node, String path) {
		JsonNode typeNode = node.path("type");
		boolean isObject = typeNode.isString() && "object".equals(typeNode.asString());
		boolean isArray = typeNode.isString() && "array".equals(typeNode.asString());

		if (isObject) {
			assertThat(node.path("additionalProperties").isBoolean() && !node.path("additionalProperties").asBoolean())
					.as("additionalProperties must be false at %s", path)
					.isTrue();

			JsonNode properties = node.path("properties");
			assertThat(properties.isObject())
					.as("properties must be an object at %s", path)
					.isTrue();

			JsonNode requiredNode = node.path("required");
			assertThat(requiredNode.isArray())
					.as("required must be an array at %s", path)
					.isTrue();

			Set<String> requiredNames = new HashSet<>();
			for (JsonNode req : requiredNode) {
				requiredNames.add(req.asString());
			}
			Set<String> propertyNames = new HashSet<>(properties.propertyNames());
			assertThat(requiredNames)
					.as("required must list every property at %s", path)
					.containsExactlyInAnyOrderElementsOf(propertyNames);

			for (Map.Entry<String, JsonNode> entry : properties.properties()) {
				assertStrictJsonSchema(entry.getValue(), path + "." + entry.getKey());
			}
		} else if (isArray) {
			JsonNode items = node.path("items");
			assertThat(items.isObject())
					.as("array items must be an object schema at %s", path)
					.isTrue();
			assertStrictJsonSchema(items, path + "[]");
		}
	}
}
