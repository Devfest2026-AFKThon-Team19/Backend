package com.lapis0875.api;

import java.time.LocalDate;
import java.util.List;

import com.lapis0875.api.application.AnswerRequest;
import com.lapis0875.api.application.ApplicationCreateRequest;
import com.lapis0875.api.application.ApplicationStatus;
import com.lapis0875.api.application.DdayCalculator;
import com.lapis0875.api.application.DraftCreateRequest;
import com.lapis0875.api.application.StatusUpdateRequest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApplicationFlowTest {

	private static final String SAMPLE_POSTING = """
			[예시 공고] 하늘핀테크 2027 상반기 백엔드 개발 신입 채용
			■ 접수 기간: 2026년 12월 19일(토) 23:59
			■ 자기소개서 문항
			1. 하늘핀테크에 지원한 동기와 입사 후 이루고 싶은 목표를 작성해 주세요. (500자 이내, 공백 포함)
			2. 팀 프로젝트에서 의견 충돌을 해결한 경험을 작성해 주세요. (700자 이내, 공백 포함)
			""";

	private static final String SAMPLE_MEMO = """
			- 캡스톤디자인(2026년 1학기): 캠퍼스 중고거래 앱 '캠퍼스마켓'. 팀원 4명, 나는 백엔드 담당.
			- 출시는 했는데 결과는 정리 못 함
			""";

	@Autowired
	MockMvc mvc;

	@Autowired
	ObjectMapper json;

	@Test
	void createAndGet_returnsConsistentAnalysisResponse() throws Exception {
		String token = issueGuestToken();
		ApplicationCreateRequest req = new ApplicationCreateRequest(SAMPLE_POSTING, SAMPLE_MEMO, null);

		MvcResult created = mvc.perform(post("/api/applications")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(req)))
				.andExpect(status().isCreated())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.companyName").isString())
				.andExpect(jsonPath("$.positionTitle").isString())
				.andExpect(jsonPath("$.deadline").value("2026-12-19"))
				.andExpect(jsonPath("$.deadlineSourceText").value("2026년 12월 19일"))
				.andExpect(jsonPath("$.daysLeft").value(
						DdayCalculator.daysLeft(LocalDate.of(2026, 12, 19), LocalDate.now(DdayCalculator.KST))))
				.andExpect(jsonPath("$.ddayLabel").isString())
				.andExpect(jsonPath("$.status").value("ANALYZED"))
				.andExpect(jsonPath("$.statusLabel").value("분석 완료"))
				.andExpect(jsonPath("$.postingText").value(SAMPLE_POSTING))
				.andExpect(jsonPath("$.memoText").value(SAMPLE_MEMO))
				.andExpect(jsonPath("$.questions", hasSize(2)))
				.andExpect(jsonPath("$.questions[0].id").value("q1"))
				.andExpect(jsonPath("$.questions[0].charLimit").value(500))
				.andExpect(jsonPath("$.questions[1].id").value("q2"))
				.andExpect(jsonPath("$.questions[1].charLimit").value(700))
				.andExpect(jsonPath("$.requirements", hasSize(2)))
				.andExpect(jsonPath("$.cards", hasSize(1)))
				.andExpect(jsonPath("$.coachingQuestions", hasSize(3)))
				.andExpect(jsonPath("$.drafts", hasSize(0)))
				.andExpect(jsonPath("$.createdAt").isString())
				.andExpect(jsonPath("$.updatedAt").isString())
				.andReturn();

		JsonNode createdBody = json.readTree(created.getResponse().getContentAsString());
		long id = createdBody.get("id").asLong();

		MvcResult fetched = mvc.perform(get("/api/applications/" + id)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn();

		assertThat(json.readTree(fetched.getResponse().getContentAsString())).isEqualTo(createdBody);
	}

	@Test
	void create_validation400AndAiFailure502SaveNothing() throws Exception {
		String token = issueGuestToken();

		String emptyPosting = json.writeValueAsString(new ApplicationCreateRequest("   ", SAMPLE_MEMO, null));
		mvc.perform(post("/api/applications")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(emptyPosting))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.detail").value("Validation failed"))
				.andExpect(jsonPath("$.errors[0].field").value("postingText"));

		String aiFailBody = json.writeValueAsString(
				new ApplicationCreateRequest(SAMPLE_POSTING + "\n__AI_FAIL__", SAMPLE_MEMO, null));
		mvc.perform(post("/api/applications")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(aiFailBody))
				.andExpect(status().isBadGateway())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("AI service unavailable"))
				.andExpect(jsonPath("$.detail").value("AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요."))
				.andExpect(jsonPath("$.reason").value("INVALID_OUTPUT"));

		mvc.perform(get("/api/applications").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void createDrafts_withAnswersAndEmptyAnswersAndValidationErrors() throws Exception {
		String token = issueGuestToken();
		JsonNode created = createApplication(token, SAMPLE_POSTING, SAMPLE_MEMO, null);
		long id = created.get("id").asLong();
		String resultCqId = findCoachingQuestionId(created, "RESULT");

		// Invalid unknown id -> 400 with answers[0].coachingQuestionId
		mvc.perform(post("/api/applications/" + id + "/drafts")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(
								new DraftCreateRequest(List.of(new AnswerRequest("cq999", "x"))))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.errors[0].field").value("answers[0].coachingQuestionId"));

		// Duplicate coachingQuestionId -> 400 with answers[1].coachingQuestionId
		mvc.perform(post("/api/applications/" + id + "/drafts")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new DraftCreateRequest(List.of(
								new AnswerRequest(resultCqId, "첫 답변"),
								new AnswerRequest(resultCqId, "중복 답변"))))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors[0].field").value("answers[1].coachingQuestionId"));

		// Blank answer -> 400 with answers[0].answer
		mvc.perform(post("/api/applications/" + id + "/drafts")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(
								new DraftCreateRequest(List.of(new AnswerRequest(resultCqId, ""))))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors[0].field").value("answers[0].answer"));

		// Valid answer -> 200, DRAFTED, drafts populated, analysis questions/requirements/cards unchanged
		String answer = "출시 후 한 달 동안 가입자 120명";
		MvcResult drafted = mvc.perform(post("/api/applications/" + id + "/drafts")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(
								new DraftCreateRequest(List.of(new AnswerRequest(resultCqId, answer))))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DRAFTED"))
				.andExpect(jsonPath("$.statusLabel").value("초안 완료"))
				.andExpect(jsonPath("$.drafts", hasSize(2)))
				.andExpect(jsonPath("$.drafts[0].questionId").value("q1"))
				.andExpect(jsonPath("$.drafts[0].charCountWithSpaces").isNumber())
				.andExpect(jsonPath("$.drafts[0].charCountWithoutSpaces").isNumber())
				.andExpect(jsonPath("$.drafts[0].charLimit").value(500))
				.andExpect(jsonPath("$.drafts[0].overLimit").value(false))
				.andExpect(jsonPath("$.drafts[0].shortened").value(false))
				.andExpect(jsonPath("$.drafts[0].blanks", hasSize(1)))
				.andExpect(jsonPath("$.drafts[0].sentences[1].sourceType").value("ANSWER"))
				.andExpect(jsonPath("$.drafts[0].sentences[1].sourceId").value(resultCqId))
				.andExpect(jsonPath("$.drafts[0].sentences[1].verified").value(true))
				.andReturn();

		JsonNode draftedBody = json.readTree(drafted.getResponse().getContentAsString());
		assertThat(draftedBody.get("questions")).isEqualTo(created.get("questions"));
		assertThat(draftedBody.get("requirements")).isEqualTo(created.get("requirements"));
		assertThat(draftedBody.get("cards")).isEqualTo(created.get("cards"));

		// Empty answers array is allowed and preserves previously saved answers
		MvcResult emptyAnswersResult = mvc.perform(post("/api/applications/" + id + "/drafts")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new DraftCreateRequest(List.of()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DRAFTED"))
				.andExpect(jsonPath("$.drafts", hasSize(2)))
				.andReturn();

		JsonNode afterEmpty = json.readTree(emptyAnswersResult.getResponse().getContentAsString());
		assertThat(findCoachingAnswer(afterEmpty, resultCqId)).isEqualTo(answer);
	}

	@Test
	void createDrafts_persistsAnswersBeforeAiFailure502() throws Exception {
		String token = issueGuestToken();
		JsonNode created = createApplication(token, SAMPLE_POSTING, SAMPLE_MEMO, null);
		long id = created.get("id").asLong();
		String cqId = findCoachingQuestionId(created, "RESULT");

		String failingAnswer = "가입자 120명 __AI_FAIL__";
		mvc.perform(post("/api/applications/" + id + "/drafts")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(
								new DraftCreateRequest(List.of(new AnswerRequest(cqId, failingAnswer))))))
				.andExpect(status().isBadGateway())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("AI service unavailable"))
				.andExpect(jsonPath("$.reason").value("INVALID_OUTPUT"));

		// Answer was saved before the AI call; status and drafts remain unchanged.
		MvcResult afterFail = mvc.perform(get("/api/applications/" + id)
						.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ANALYZED"))
				.andExpect(jsonPath("$.drafts", hasSize(0)))
				.andReturn();
		assertThat(findCoachingAnswer(json.readTree(afterFail.getResponse().getContentAsString()), cqId))
				.isEqualTo(failingAnswer);
	}

	@Test
	void createDrafts_runsShortenRetryWhenOverLimit() throws Exception {
		String token = issueGuestToken();
		String tightPosting = "■ 문항\n1. 핵심 경험을 요약해 주세요. (30자 이내, 공백 포함)";
		String longMemo = "캡스톤디자인에서 백엔드 API 서버 설계와 데이터베이스 튜닝과 테스트 자동화를 모두 담당했습니다";
		JsonNode created = createApplication(token, tightPosting, longMemo, null);
		long id = created.get("id").asLong();

		mvc.perform(post("/api/applications/" + id + "/drafts")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new DraftCreateRequest(List.of()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.drafts[0].shortened").value(true));
	}

	@Test
	void listOrderAndStatusTransitionsFollowContract() throws Exception {
		String token = issueGuestToken();
		long idLater1 = createApplication(token, SAMPLE_POSTING, SAMPLE_MEMO, LocalDate.of(2026, 12, 19)).get("id").asLong();
		long idNoDate1 = createApplication(token, "■ 문항\n1. 지원 동기 (500자)", SAMPLE_MEMO, null).get("id").asLong();
		long idEarlier = createApplication(token, SAMPLE_POSTING, SAMPLE_MEMO, LocalDate.of(2026, 12, 10)).get("id").asLong();
		long idLater2 = createApplication(token, SAMPLE_POSTING, SAMPLE_MEMO, LocalDate.of(2026, 12, 19)).get("id").asLong();
		long idNoDate2 = createApplication(token, "■ 문항\n1. 지원 동기 (500자)", SAMPLE_MEMO, null).get("id").asLong();

		// Order: deadline asc (earlier, later tie by id desc), nulls last (tie by id desc)
		mvc.perform(get("/api/applications").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(5)))
				.andExpect(jsonPath("$[0].id").value(idEarlier))
				.andExpect(jsonPath("$[0].deadline").value("2026-12-10"))
				.andExpect(jsonPath("$[0].questionCount").value(2))
				.andExpect(jsonPath("$[1].id").value(idLater2))
				.andExpect(jsonPath("$[2].id").value(idLater1))
				.andExpect(jsonPath("$[3].id").value(idNoDate2))
				.andExpect(jsonPath("$[3].ddayLabel").value("마감일 미정"))
				.andExpect(jsonPath("$[4].id").value(idNoDate1));

		// No drafts yet: ANALYZED -> DRAFTED forbidden (400 field=status)
		mvc.perform(patch("/api/applications/" + idNoDate1 + "/status")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new StatusUpdateRequest(ApplicationStatus.DRAFTED))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors[0].field").value("status"));

		// No drafts yet: ANALYZED -> SUBMITTED -> ANALYZED allowed
		mvc.perform(patch("/api/applications/" + idNoDate1 + "/status")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new StatusUpdateRequest(ApplicationStatus.SUBMITTED))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUBMITTED"))
				.andExpect(jsonPath("$.statusLabel").value("제출 완료"));

		mvc.perform(patch("/api/applications/" + idNoDate1 + "/status")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new StatusUpdateRequest(ApplicationStatus.ANALYZED))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("ANALYZED"));

		// Drafted -> SUBMITTED, regenerating drafts keeps SUBMITTED, SUBMITTED -> ANALYZED forbidden
		mvc.perform(post("/api/applications/" + idEarlier + "/drafts")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new DraftCreateRequest(List.of()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DRAFTED"));

		mvc.perform(patch("/api/applications/" + idEarlier + "/status")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new StatusUpdateRequest(ApplicationStatus.SUBMITTED))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUBMITTED"));

		mvc.perform(post("/api/applications/" + idEarlier + "/drafts")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new DraftCreateRequest(List.of()))))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUBMITTED"));

		mvc.perform(patch("/api/applications/" + idEarlier + "/status")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new StatusUpdateRequest(ApplicationStatus.ANALYZED))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("status"));

		// Unknown enum literal -> 400 ProblemDetail without errors
		mvc.perform(patch("/api/applications/" + idEarlier + "/status")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"DONE\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors").doesNotExist());
	}

	@Test
	void auth401AndCrossGuestOwnership404AndBadPathId400() throws Exception {
		// Unauthenticated -> 401
		mvc.perform(post("/api/applications")
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new ApplicationCreateRequest(SAMPLE_POSTING, SAMPLE_MEMO, null))))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Unauthorized"));

		mvc.perform(get("/api/applications"))
				.andExpect(status().isUnauthorized());

		String tokenA = issueGuestToken();
		String tokenB = issueGuestToken();
		long idA = createApplication(tokenA, SAMPLE_POSTING, SAMPLE_MEMO, null).get("id").asLong();

		// Guest B cannot read, draft, update status, or list Guest A's application
		mvc.perform(get("/api/applications/" + idA).header("Authorization", "Bearer " + tokenB))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Application not found"))
				.andExpect(jsonPath("$.detail").value("Application " + idA + " not found"));

		mvc.perform(post("/api/applications/" + idA + "/drafts")
						.header("Authorization", "Bearer " + tokenB)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new DraftCreateRequest(List.of()))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Application not found"));

		mvc.perform(patch("/api/applications/" + idA + "/status")
						.header("Authorization", "Bearer " + tokenB)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new StatusUpdateRequest(ApplicationStatus.SUBMITTED))))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Application not found"));

		mvc.perform(get("/api/applications").header("Authorization", "Bearer " + tokenB))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		// Missing id -> 404; non-numeric id -> 400
		mvc.perform(get("/api/applications/999999").header("Authorization", "Bearer " + tokenA))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Application not found"))
				.andExpect(jsonPath("$.detail").value("Application 999999 not found"));

		mvc.perform(get("/api/applications/not-a-number").header("Authorization", "Bearer " + tokenA))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void openApi_exposesAllApplicationEndpointsAndSchemas() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/applications'].post.responses['201']").exists())
				.andExpect(jsonPath("$.paths['/api/applications'].post.responses['502'].content['application/problem+json'].schema['$ref']")
						.value("#/components/schemas/ProblemDetail"))
				.andExpect(jsonPath("$.paths['/api/applications'].get.responses['200']").exists())
				.andExpect(jsonPath("$.paths['/api/applications/{id}'].get.responses['404']").exists())
				.andExpect(jsonPath("$.paths['/api/applications/{id}/drafts'].post.responses['502']").exists())
				.andExpect(jsonPath("$.paths['/api/applications/{id}/status'].patch.responses['400']").exists())
				.andExpect(jsonPath("$.components.schemas.ApplicationCreateRequest").exists())
				.andExpect(jsonPath("$.components.schemas.DraftCreateRequest").exists())
				.andExpect(jsonPath("$.components.schemas.AnswerRequest").exists())
				.andExpect(jsonPath("$.components.schemas.StatusUpdateRequest").exists())
				.andExpect(jsonPath("$.components.schemas.ApplicationResponse").exists())
				.andExpect(jsonPath("$.components.schemas.ApplicationSummaryResponse").exists());
	}

	private String issueGuestToken() throws Exception {
		MvcResult result = mvc.perform(post("/api/auth/guest"))
				.andExpect(status().isCreated())
				.andReturn();
		return json.readTree(result.getResponse().getContentAsString()).get("accessToken").asString();
	}

	private JsonNode createApplication(String token, String posting, String memo, LocalDate deadline) throws Exception {
		MvcResult result = mvc.perform(post("/api/applications")
						.header("Authorization", "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(json.writeValueAsString(new ApplicationCreateRequest(posting, memo, deadline))))
				.andExpect(status().isCreated())
				.andReturn();
		return json.readTree(result.getResponse().getContentAsString());
	}

	private static String findCoachingQuestionId(JsonNode app, String field) {
		for (JsonNode cq : app.get("coachingQuestions")) {
			if (field.equals(cq.get("field").asString())) {
				return cq.get("id").asString();
			}
		}
		throw new AssertionError("No coaching question with field " + field);
	}

	private static String findCoachingAnswer(JsonNode app, String cqId) {
		for (JsonNode cq : app.get("coachingQuestions")) {
			if (cqId.equals(cq.get("id").asString())) {
				return cq.get("answer").isNull() ? null : cq.get("answer").asString();
			}
		}
		throw new AssertionError("No coaching question with id " + cqId);
	}
}
