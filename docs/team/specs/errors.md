# 에러 규약

Readers: BE, FE.

The boilerplate's `GlobalExceptionHandler` (a `ResponseEntityExceptionHandler`) renders Spring MVC errors and its own handlers as RFC 9457 `application/problem+json` `{type, title, status, detail, instance}`; `instance` is filled by Spring. New handlers follow the existing 409 handler: `ProblemDetail.forStatusAndDetail(...)`, `setTitle(...)`, `setProperty(...)` when needed. Every controller method documents its errors with `@ApiResponse(..., content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailSchema.class)))`; `ProblemDetailSchema` gets an optional `reason` string.

The FE turns a body into text with `problemMessage()` from `src/api/client.ts`: the `errors` lines when present (`<field>: <message>`), else `detail`, else `title`, else `요청에 실패했습니다`.

| Status | When | BE returns | FE shows | Reachable from the UI |
| --- | --- | --- | --- | --- |
| 400 | a body breaks `validation.md` (Bean Validation) | title `Bad Request`, detail `Validation failed`, `errors[{field, message}]` | the `errors` lines under the form; inputs keep their values | yes: an empty posting. The BE side is checked with curl in AT-02, because the FE is built outside this plan; the FE teammate checks the screen |
| 400 | unknown or duplicate `coachingQuestionId`; a status change `state.md` forbids | title `Bad Request`, detail = the exception message, `errors` with exactly one entry (`field` `answers[<i>].coachingQuestionId` or `status`). New: `common/InvalidRequestException(field, message)` + handler | the `errors` line as a toast | no: the UI only sends listed ids and only offers `제출 완료로 표시`; checked with curl (AT-05, AT-08) |
| 400 | unreadable JSON, unknown enum literal, bad date, non-numeric `{id}` | Spring's ProblemDetail without `errors` | a toast with `detail` | no; checked with curl (AT-08) |
| 401 | no token, invalid or expired token | title `Unauthorized`, detail `Missing or invalid Bearer token` (existing) | nothing: the FE re-issues a guest token and retries once (`auth.md`) | after a token expires; checked with curl (AT-03) |
| 404 | missing id, or another user's id | title `Application not found`, detail `Application <id> not found`. New: `common/ApplicationNotFoundException` + handler | a toast, then the `/applications` list | no: other users' rows are never listed; checked with curl (AT-03, AT-06, AT-09) |
| 502 | the AI call timed out, returned 4xx/5xx, `status` other than `completed`, a refusal, or JSON that cannot be parsed (`events.md`) | title `AI service unavailable`, detail `AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.`, property `reason`: `TIMEOUT` \| `UPSTREAM_ERROR` \| `INVALID_OUTPUT`. New: `common/AiUnavailableException(reason)` + handler | `detail` under the button that sent the request; the button is enabled again | only when the AI provider fails. No acceptance scenario: causing it on the real provider needs fault injection. Covered by N4's MockMvc tests with the fake AI (`__AI_FAIL__`) |
| 5xx | any other unexpected exception | Spring Boot's default error JSON (not a ProblemDetail); unchanged | `요청에 실패했습니다` | no scenario: needs fault injection |

- After a 502, M1 saves nothing; M2 has already saved the sent answers (they are written before the AI call), while `status` and `drafts` stay as they were.
- No other statuses are used by the endpoints of `api.md`.
