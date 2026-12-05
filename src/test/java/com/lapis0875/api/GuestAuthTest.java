package com.lapis0875.api;

import java.util.List;
import java.util.Map;

import com.lapis0875.api.common.AiUnavailableException;
import com.lapis0875.api.common.AiUnavailableException.Reason;
import com.lapis0875.api.common.ApplicationNotFoundException;
import com.lapis0875.api.common.GlobalExceptionHandler;
import com.lapis0875.api.common.GlobalExceptionHandler.FieldErrorResponse;
import com.lapis0875.api.common.InvalidRequestException;
import com.lapis0875.api.security.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GuestAuthTest {

	private static final String GUEST_EMAIL_PATTERN =
			"^guest-[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}@guest\\.local$";

	@Autowired
	MockMvc mvc;

	@Autowired
	ObjectMapper json;

	@Test
	void guest_issuesBearerTokenAndMeReturnsGuestUser() throws Exception {
		MvcResult guestResult = mvc.perform(post("/api/auth/guest"))
				.andExpect(status().isCreated())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.accessToken").isString())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.expiresIn").value(86400))
				.andReturn();

		String token = json.readTree(guestResult.getResponse().getContentAsString()).get("accessToken").asString();
		assertThat(token).isNotBlank();

		MvcResult meResult = mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.email").value(matchesPattern(GUEST_EMAIL_PATTERN)))
				.andReturn();

		String guestEmail = json.readTree(meResult.getResponse().getContentAsString()).get("email").asString();

		// Random password hash prevents password login for a guest account.
		String loginBody = """
				{ "email": "%s", "password": "secret123" }""".formatted(guestEmail);
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginBody))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Unauthorized"));
	}

	@Test
	void guest_createsDistinctUsersOnEachCall() throws Exception {
		String tokenA = issueGuestToken();
		String tokenB = issueGuestToken();

		String emailA = fetchEmail(tokenA);
		String emailB = fetchEmail(tokenB);

		assertThat(emailA).matches(GUEST_EMAIL_PATTERN);
		assertThat(emailB).matches(GUEST_EMAIL_PATTERN);
		assertThat(emailA).isNotEqualTo(emailB);
	}

	@Test
	void cors_allowsConfiguredOriginAndRejectsOthers() throws Exception {
		mvc.perform(options("/api/auth/guest")
						.header("Origin", "http://localhost:5173")
						.header("Access-Control-Request-Method", "POST"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

		mvc.perform(options("/api/auth/guest")
						.header("Origin", "https://evil.example.com")
						.header("Access-Control-Request-Method", "POST"))
				.andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
	}

	@Test
	void cors_supportsCommaSeparatedWildcardOriginPatterns() {
		SecurityConfig config = new SecurityConfig("http://localhost:5173, https://*.vercel.app");
		CorsConfigurationSource source = config.corsConfigurationSource();
		CorsConfiguration cors = source.getCorsConfiguration(new MockHttpServletRequest("POST", "/api/applications"));

		assertThat(cors).isNotNull();
		assertThat(cors.checkOrigin("http://localhost:5173")).isEqualTo("http://localhost:5173");
		assertThat(cors.checkOrigin("https://cheotjaso-preview.vercel.app"))
				.isEqualTo("https://cheotjaso-preview.vercel.app");
		assertThat(cors.checkOrigin("https://evil.example.com")).isNull();
	}

	@Test
	void openApi_exposesGuestEndpointAndProblemReason() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/auth/guest'].post.responses['201'].content['application/json'].schema['$ref']")
						.value("#/components/schemas/TokenResponse"))
				.andExpect(jsonPath("$.components.schemas.ProblemDetail.properties.reason").exists());
	}

	@Test
	void exceptionHandlers_matchErrorContract() {
		GlobalExceptionHandler handler = new GlobalExceptionHandler();

		ProblemDetail invalid = handler.handleInvalidRequest(
				new InvalidRequestException("answers[0].coachingQuestionId", "Unknown coaching question id: cq999"));
		assertThat(invalid.getStatus()).isEqualTo(400);
		assertThat(invalid.getTitle()).isEqualTo("Bad Request");
		assertThat(invalid.getDetail()).isEqualTo("Unknown coaching question id: cq999");
		assertThat(invalid.getProperties()).containsEntry(
				"errors", List.of(new FieldErrorResponse("answers[0].coachingQuestionId", "Unknown coaching question id: cq999")));

		ProblemDetail notFound = handler.handleApplicationNotFound(new ApplicationNotFoundException(42L));
		assertThat(notFound.getStatus()).isEqualTo(404);
		assertThat(notFound.getTitle()).isEqualTo("Application not found");
		assertThat(notFound.getDetail()).isEqualTo("Application 42 not found");

		for (Reason reason : Reason.values()) {
			ProblemDetail aiError = handler.handleAiUnavailable(new AiUnavailableException(reason, "internal failure detail"));
			assertThat(aiError.getStatus()).isEqualTo(502);
			assertThat(aiError.getTitle()).isEqualTo("AI service unavailable");
			assertThat(aiError.getDetail()).isEqualTo("AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.");
			assertThat(aiError.getProperties()).isEqualTo(Map.of("reason", reason.name()));
		}
	}

	private String issueGuestToken() throws Exception {
		MvcResult result = mvc.perform(post("/api/auth/guest"))
				.andExpect(status().isCreated())
				.andReturn();
		return json.readTree(result.getResponse().getContentAsString()).get("accessToken").asString();
	}

	private String fetchEmail(String token) throws Exception {
		MvcResult result = mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn();
		return json.readTree(result.getResponse().getContentAsString()).get("email").asString();
	}
}
