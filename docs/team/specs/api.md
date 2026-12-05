# API 명세

Readers: BE, FE. Package root: `be/src/main/java/com/lapis0875/api/`.

## Conventions
- Base path `/api`. `Authorization: Bearer <jwt>` on every endpoint except `/api/auth/*` (`auth.md`).
- Success bodies are `application/json`; every error the endpoints return on purpose is RFC 9457 `application/problem+json` (`errors.md`).
- DTOs are Java records named `…Request` / `…Response`. The FE's types are generated from the BE's `/v3/api-docs`, so every DTO and field name below is binding.
- OpenAPI: a field whose Null cell is `no` carries `@Schema(requiredMode = REQUIRED)`; a `yes` field is optional in the generated TS type (`field?:`) but is sent as JSON `null` when empty. The FE treats `null` and missing the same.
- Nested object IDs are strings unique only inside one application: `q1…` (questions), `r1…` (requirements), `c1…` (cards), `cq1…` (coaching questions), numbered from 1, never changed after creation.
- Existing and unchanged: `POST /api/auth/signup`, `POST /api/auth/login`, `GET /api/me`.
- Formats (IDs, timestamps, D-day, enums, character counts): `shared-values.md`. Field rules: `validation.md`.

## Endpoints
| Method and path | Auth | Request | Success | Errors | Must |
| --- | --- | --- | --- | --- | --- |
| `POST /api/auth/guest` | public | no body | 201 `TokenResponse` (existing record) | — | M1 |
| `POST /api/applications` | Bearer | `ApplicationCreateRequest` | 201 `ApplicationResponse`, `status` `ANALYZED`, `drafts` `[]` | 400, 401, 502 | M1 |
| `GET /api/applications/{id}` | Bearer | — | 200 `ApplicationResponse` | 400 (`{id}` not a number), 401, 404 | M1, M2 |
| `POST /api/applications/{id}/drafts` | Bearer | `DraftCreateRequest` | 200 `ApplicationResponse` with `drafts` filled, `status` `DRAFTED` (stays `SUBMITTED` if it was) | 400, 401, 404, 502 | M2 |
| `GET /api/applications` | Bearer | — | 200 `ApplicationSummaryResponse[]`, no paging, order of `shared-values.md` | 401 | M3 |
| `PATCH /api/applications/{id}/status` | Bearer | `StatusUpdateRequest` | 200 `ApplicationResponse` | 400, 401, 404 | M3 |

## DTOs

### Requests
| DTO | Field | JSON type | Null | Note | Must |
| --- | --- | --- | --- | --- | --- |
| `ApplicationCreateRequest` | `postingText` | string | no | the job posting as pasted | M1 |
| `ApplicationCreateRequest` | `memoText` | string | no | unorganized resume/portfolio memo | M1 |
| `ApplicationCreateRequest` | `deadline` | string (`YYYY-MM-DD`) | yes | when set, wins over the extracted deadline | M1 |
| `DraftCreateRequest` | `answers` | `AnswerRequest[]` | no | `[]` allowed | M2 |
| `AnswerRequest` | `coachingQuestionId` | string | no | a `cq…` id of this application | M2 |
| `AnswerRequest` | `answer` | string | no | the user's answer | M2 |
| `StatusUpdateRequest` | `status` | `"ANALYZED"` \| `"DRAFTED"` \| `"SUBMITTED"` | no | transitions: `state.md` | M3 |

Answers sent in `DraftCreateRequest` overwrite `coachingQuestions[].answer` of the same id; answers not sent keep their stored value.

### `ApplicationResponse`
| Field | JSON type | Null | Source | Must |
| --- | --- | --- | --- | --- |
| `id` | number | no | entity | M1 |
| `companyName` | string | yes | AI | M1 |
| `positionTitle` | string | yes | AI | M1 |
| `deadline` | string (`YYYY-MM-DD`) | yes | request override, else the verified AI value (`events.md`) | M1 |
| `deadlineSourceText` | string | yes | a quote that occurs verbatim (whitespace-normalized) in `postingText` | M1 |
| `daysLeft` | number | yes | `shared-values.md`; null when `deadline` is null | M1, M3 |
| `ddayLabel` | string | no | `D-7`, `D-DAY`, `D+2`, `마감일 미정` | M1, M3 |
| `status` | enum | no | `state.md` | M1–M3 |
| `statusLabel` | string | no | `분석 완료`, `초안 완료`, `제출 완료` | M1–M3 |
| `postingText` | string | no | as sent | M1 |
| `memoText` | string | no | as sent | M1 |
| `questions` | `QuestionResponse[]` | no | at least 1 | M1 |
| `requirements` | `RequirementResponse[]` | no | | M1 |
| `cards` | `ExperienceCardResponse[]` | no | | M1 |
| `coachingQuestions` | `CoachingQuestionResponse[]` | no | | M1, M2 |
| `drafts` | `DraftResponse[]` | no | `[]` before M2 | M2 |
| `createdAt` | string (date-time) | no | `shared-values.md` | M1 |
| `updatedAt` | string (date-time) | no | | M1–M3 |

### Nested responses
| DTO | Field | JSON type | Null | Note | Must |
| --- | --- | --- | --- | --- | --- |
| `QuestionResponse` | `id` | string | no | `q1…` | M1 |
| `QuestionResponse` | `order` | number | no | from 1 | M1 |
| `QuestionResponse` | `text` | string | no | | M1 |
| `QuestionResponse` | `charLimit` | number | yes | null unless that number occurs in the posting | M1 |
| `QuestionResponse` | `limitIncludesSpaces` | boolean | no | `true` unless the posting says 공백 제외 | M1 |
| `QuestionResponse` | `origin` | `"POSTING"` \| `"DEFAULT"` | no | `DEFAULT`: the posting has no question, the BE added `지원 동기와 직무 관련 강점을 작성해 주세요.` | M1 |
| `RequirementResponse` | `id` | string | no | `r1…` | M1 |
| `RequirementResponse` | `text` | string | no | | M1 |
| `RequirementResponse` | `category` | `"REQUIRED"` \| `"PREFERRED"` | no | | M1 |
| `RequirementResponse` | `matchedCardIds` | string[] | no | `[]`: no matching experience | M1 |
| `ExperienceCardResponse` | `id` | string | no | `c1…` | M1 |
| `ExperienceCardResponse` | `title` | string | no | `경험 n` when the AI gave none | M1 |
| `ExperienceCardResponse` | `situation`, `role`, `action`, `result` | string | yes | null: not in the memo; then exactly one coaching question exists for that field | M1 |
| `ExperienceCardResponse` | `requirementIds` | string[] | no | reverse of `matchedCardIds` | M1 |
| `CoachingQuestionResponse` | `id` | string | no | `cq1…` | M1 |
| `CoachingQuestionResponse` | `cardId` | string | no | | M1 |
| `CoachingQuestionResponse` | `field` | `"SITUATION"` \| `"ROLE"` \| `"ACTION"` \| `"RESULT"` | no | | M1 |
| `CoachingQuestionResponse` | `fieldLabel` | string | no | `상황`, `역할`, `행동`, `결과` | M1 |
| `CoachingQuestionResponse` | `question` | string | no | | M1 |
| `CoachingQuestionResponse` | `answer` | string | yes | filled by M2 | M2 |
| `DraftResponse` | `questionId` | string | no | one draft per question, in question order | M2 |
| `DraftResponse` | `text` | string | no | `sentences[].text` joined with one space | M2 |
| `DraftResponse` | `sentences` | `DraftSentenceResponse[]` | no | | M2 |
| `DraftResponse` | `charCountWithSpaces` | number | no | `shared-values.md` | M2 |
| `DraftResponse` | `charCountWithoutSpaces` | number | no | | M2 |
| `DraftResponse` | `charLimit` | number | yes | copied from the question | M2 |
| `DraftResponse` | `overLimit` | boolean | no | `false` when `charLimit` is null | M2 |
| `DraftResponse` | `shortened` | boolean | no | the shorten retry's text was adopted (`events.md`) | M2 |
| `DraftResponse` | `blanks` | string[] | no | the X of every `[빈칸: X]` in `text` | M2 |
| `DraftResponse` | `coachingComments` | string[] | no | up to 3 from the AI, then the BE's own (`events.md`) | M2 |
| `DraftSentenceResponse` | `text` | string | no | | M2 |
| `DraftSentenceResponse` | `sourceType` | `"CARD"` \| `"ANSWER"` \| `"NONE"` | no | | M2 |
| `DraftSentenceResponse` | `sourceId` | string | yes | `c…` or `cq…`; null for `NONE` | M2 |
| `DraftSentenceResponse` | `sourceLabel` | string | yes | the card title, or `답변: ` + the first 20 characters of the question with trailing whitespace removed | M2 |
| `DraftSentenceResponse` | `verified` | boolean | no | rule in `events.md` | M2 |
| `DraftSentenceResponse` | `verifyNote` | `"NO_SOURCE"` \| `"NUMBER_NOT_IN_SOURCE"` | yes | null when `verified` is true | M2 |
| `DraftSentenceResponse` | `hasBlank` | boolean | no | the sentence contains `[빈칸:` | M2 |

### `ApplicationSummaryResponse` (M3)
`id`, `companyName`, `positionTitle`, `deadline`, `daysLeft`, `ddayLabel`, `status`, `statusLabel`, `createdAt`, `updatedAt`: same JSON type and Null as the field of the same name in `ApplicationResponse`; plus `questionCount` (number, not null).

Example bodies: `seed.md`.

## API types
- At each wave close with a BE node, the orchestrator saves `GET /v3/api-docs` to `plan/openapi.json`, checks that the paths and DTO names of every Must whose BE node is done are in it, and copies it to `be/docs/team/openapi.json` on `main` for the FE teammate.
- The FE generates `src/api/schema.d.ts` from that file (`pnpm gen:api:local` after copying it to the FE root); it is never edited by hand. Before it exists the FE works on MSW with the examples of `seed.md`.
