package com.lapis0875.api.ai;

import java.net.SocketTimeoutException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.lapis0875.api.common.AiUnavailableException;
import com.lapis0875.api.common.AiUnavailableException.Reason;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * {@link ApplicationAi} backed by the OpenAI Responses API with Structured Outputs ({@code strict: true}).
 */
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "openai")
public class OpenAiApplicationAi implements ApplicationAi {

	private static final Logger log = LoggerFactory.getLogger(OpenAiApplicationAi.class);

	private static final String RESPONSES_PATH = "/v1/responses";
	private static final int MAX_OUTPUT_TOKENS = 8192;
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
	private static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(22);
	private static final Duration SHORTEN_READ_TIMEOUT = Duration.ofSeconds(12);

	private final RestClient defaultClient;
	private final RestClient shortenClient;
	private final ObjectMapper objectMapper;
	private final String model;
	private final String reasoningEffort;

	@Autowired
	public OpenAiApplicationAi(
			ObjectMapper objectMapper,
			@Value("${app.ai.openai.base-url:https://api.openai.com}") String baseUrl,
			@Value("${app.ai.openai.api-key:}") String apiKey,
			@Value("${app.ai.openai.model:gpt-6-luna}") String model,
			@Value("${app.ai.openai.reasoning-effort:low}") String reasoningEffort) {
		validateApiKey(apiKey);
		this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
		this.model = requireNonBlank(model, "app.ai.openai.model");
		this.reasoningEffort = requireNonBlank(reasoningEffort, "app.ai.openai.reasoning-effort");
		String normalizedBaseUrl = normalizeBaseUrl(baseUrl);

		HttpClient httpClient = HttpClient.newBuilder()
				.connectTimeout(CONNECT_TIMEOUT)
				.build();
		this.defaultClient = buildClient(RestClient.builder(), httpClient, DEFAULT_READ_TIMEOUT, normalizedBaseUrl, apiKey);
		this.shortenClient = buildClient(RestClient.builder(), httpClient, SHORTEN_READ_TIMEOUT, normalizedBaseUrl, apiKey);
	}

	/** Package-private constructor accepting a caller-supplied {@link RestClient.Builder} for MockRestServiceServer tests. */
	OpenAiApplicationAi(
			RestClient.Builder restClientBuilder,
			ObjectMapper objectMapper,
			String baseUrl,
			String apiKey,
			String model,
			String reasoningEffort) {
		validateApiKey(apiKey);
		Objects.requireNonNull(restClientBuilder, "restClientBuilder must not be null");
		this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
		this.model = requireNonBlank(model, "app.ai.openai.model");
		this.reasoningEffort = requireNonBlank(reasoningEffort, "app.ai.openai.reasoning-effort");
		String normalizedBaseUrl = normalizeBaseUrl(baseUrl);

		RestClient client = restClientBuilder
				.baseUrl(normalizedBaseUrl)
				.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey.trim())
				.defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
				.build();
		this.defaultClient = client;
		this.shortenClient = client;
	}

	@Override
	public AiAnalysis analyze(String postingText, String memoText, LocalDate today) {
		String input = OpenAiPrompts.analyzeInput(postingText, memoText, today);
		return callResponses(
				defaultClient,
				"analyze",
				input,
				OpenAiSchemas.ANALYSIS_SCHEMA_NAME,
				OpenAiSchemas.analysisSchema(),
				AiAnalysis.class);
	}

	@Override
	public AiDraftSet draft(AiDraftRequest request) {
		Objects.requireNonNull(request, "request must not be null");
		boolean shorten = OpenAiPrompts.isShortenRequest(request);
		String input = OpenAiPrompts.draftInput(request);
		return callResponses(
				shorten ? shortenClient : defaultClient,
				shorten ? "shorten" : "draft",
				input,
				OpenAiSchemas.DRAFT_SCHEMA_NAME,
				OpenAiSchemas.draftSchema(),
				AiDraftSet.class);
	}

	private <T> T callResponses(
			RestClient client,
			String operation,
			String userContent,
			String schemaName,
			Map<String, Object> schema,
			Class<T> responseType) {
		String requestJson = buildRequestBody(userContent, schemaName, schema);
		long startedNanos = System.nanoTime();

		String responseBody;
		try {
			responseBody = client.post()
					.uri(RESPONSES_PATH)
					.contentType(MediaType.APPLICATION_JSON)
					.body(requestJson)
					.retrieve()
					.body(String.class);
		} catch (RestClientResponseException ex) {
			long latencyMs = elapsedMs(startedNanos);
			log.warn("OpenAI responses call failed: operation={}, model={}, httpStatus={}, latencyMs={}",
					operation, model, ex.getStatusCode().value(), latencyMs);
			throw new AiUnavailableException(
					Reason.UPSTREAM_ERROR,
					"OpenAI API returned HTTP " + ex.getStatusCode().value(),
					ex);
		} catch (ResourceAccessException ex) {
			long latencyMs = elapsedMs(startedNanos);
			Reason reason = isReadTimeout(ex) ? Reason.TIMEOUT : Reason.UPSTREAM_ERROR;
			log.warn("OpenAI responses call failed: operation={}, model={}, reason={}, latencyMs={}",
					operation, model, reason, latencyMs);
			String message = reason == Reason.TIMEOUT
					? "OpenAI API read timed out"
					: "OpenAI API connection failed";
			throw new AiUnavailableException(reason, message, ex);
		} catch (RestClientException ex) {
			long latencyMs = elapsedMs(startedNanos);
			log.warn("OpenAI responses call failed: operation={}, model={}, reason=UPSTREAM_ERROR, latencyMs={}",
					operation, model, latencyMs);
			throw new AiUnavailableException(Reason.UPSTREAM_ERROR, "OpenAI API request failed", ex);
		}

		long latencyMs = elapsedMs(startedNanos);
		if (responseBody == null || responseBody.isBlank()) {
			log.warn("OpenAI responses call returned empty body: operation={}, model={}, latencyMs={}",
					operation, model, latencyMs);
			throw new AiUnavailableException(Reason.INVALID_OUTPUT, "OpenAI response body was empty");
		}

		JsonNode root;
		try {
			root = objectMapper.readTree(responseBody);
		} catch (JacksonException ex) {
			log.warn("OpenAI responses call returned unparseable JSON: operation={}, model={}, latencyMs={}",
					operation, model, latencyMs);
			throw new AiUnavailableException(Reason.INVALID_OUTPUT, "Failed to parse OpenAI response JSON", ex);
		}

		String status = stringOrNull(root.path("status"));
		JsonNode usage = root.path("usage");
		log.info("OpenAI responses call finished: operation={}, model={}, status={}, latencyMs={}, inputTokens={}, outputTokens={}, totalTokens={}",
				operation,
				model,
				status,
				latencyMs,
				intOrNull(usage.path("input_tokens")),
				intOrNull(usage.path("output_tokens")),
				intOrNull(usage.path("total_tokens")));

		if (!"completed".equals(status)) {
			throw new AiUnavailableException(
					Reason.INVALID_OUTPUT,
					"OpenAI response status was not completed: " + status);
		}

		String outputText = extractOutputText(root);
		try {
			T parsed = objectMapper.readValue(outputText, responseType);
			if (parsed == null) {
				throw new AiUnavailableException(Reason.INVALID_OUTPUT, "OpenAI structured output deserialized to null");
			}
			return parsed;
		} catch (JacksonException ex) {
			throw new AiUnavailableException(Reason.INVALID_OUTPUT, "Failed to parse OpenAI structured output JSON", ex);
		}
	}

	private String buildRequestBody(String userContent, String schemaName, Map<String, Object> schema) {
		Map<String, Object> format = new LinkedHashMap<>();
		format.put("type", "json_schema");
		format.put("name", schemaName);
		format.put("strict", true);
		format.put("schema", schema);

		Map<String, Object> text = new LinkedHashMap<>();
		text.put("format", format);

		Map<String, Object> reasoning = new LinkedHashMap<>();
		reasoning.put("effort", reasoningEffort);

		Map<String, Object> userMessage = new LinkedHashMap<>();
		userMessage.put("role", "user");
		userMessage.put("content", userContent);

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("model", model);
		payload.put("instructions", OpenAiPrompts.instructions());
		payload.put("input", List.of(userMessage));
		payload.put("text", text);
		payload.put("reasoning", reasoning);
		payload.put("max_output_tokens", MAX_OUTPUT_TOKENS);
		payload.put("store", false);

		return objectMapper.writeValueAsString(payload);
	}

	private static String extractOutputText(JsonNode root) {
		JsonNode output = root.path("output");
		if (!output.isArray()) {
			throw new AiUnavailableException(Reason.INVALID_OUTPUT, "OpenAI response missing output array");
		}

		JsonNode firstMessage = null;
		for (JsonNode item : output) {
			if ("message".equals(stringOrNull(item.path("type")))) {
				firstMessage = item;
				break;
			}
		}
		if (firstMessage == null) {
			throw new AiUnavailableException(Reason.INVALID_OUTPUT, "OpenAI response missing message item in output");
		}

		JsonNode content = firstMessage.path("content");
		if (!content.isArray()) {
			throw new AiUnavailableException(Reason.INVALID_OUTPUT, "OpenAI response message missing content array");
		}

		String outputText = null;
		for (JsonNode part : content) {
			String partType = stringOrNull(part.path("type"));
			if ("refusal".equals(partType)) {
				throw new AiUnavailableException(Reason.INVALID_OUTPUT, "OpenAI response contained a refusal");
			}
			if (outputText == null && "output_text".equals(partType)) {
				outputText = stringOrNull(part.path("text"));
			}
		}

		if (outputText == null || outputText.isBlank()) {
			throw new AiUnavailableException(Reason.INVALID_OUTPUT, "OpenAI response missing output_text content");
		}
		return outputText;
	}

	private static RestClient buildClient(
			RestClient.Builder builder,
			HttpClient httpClient,
			Duration readTimeout,
			String baseUrl,
			String apiKey) {
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(readTimeout);
		return builder
				.requestFactory(requestFactory)
				.baseUrl(baseUrl)
				.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey.trim())
				.defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
				.build();
	}

	private static void validateApiKey(String apiKey) {
		if (apiKey == null || apiKey.isBlank()) {
			throw new IllegalStateException("app.ai.openai.api-key must not be blank when app.ai.provider=openai");
		}
	}

	private static String requireNonBlank(String value, String name) {
		if (value == null || value.isBlank()) {
			throw new IllegalStateException(name + " must not be blank");
		}
		return value.trim();
	}

	private static String normalizeBaseUrl(String baseUrl) {
		String trimmed = requireNonBlank(baseUrl, "app.ai.openai.base-url");
		while (trimmed.endsWith("/")) {
			trimmed = trimmed.substring(0, trimmed.length() - 1);
		}
		return trimmed;
	}

	private static boolean isReadTimeout(Throwable throwable) {
		Throwable current = throwable;
		while (current != null) {
			if (current instanceof HttpConnectTimeoutException) {
				return false;
			}
			if (current instanceof HttpTimeoutException
					|| current instanceof SocketTimeoutException
					|| current instanceof TimeoutException) {
				return true;
			}
			current = current.getCause();
		}
		return false;
	}

	private static long elapsedMs(long startedNanos) {
		return (System.nanoTime() - startedNanos) / 1_000_000L;
	}

	private static String stringOrNull(JsonNode node) {
		return node != null && node.isString() ? node.asString() : null;
	}

	private static Integer intOrNull(JsonNode node) {
		return node != null && node.isNumber() ? node.asInt() : null;
	}
}
