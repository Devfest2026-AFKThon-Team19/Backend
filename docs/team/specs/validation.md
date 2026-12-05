# 검증 규칙

Readers: BE (enforces), FE (shows). The server is the source of truth: the FE does not pre-validate these fields, it sends the request and shows the server's 400 with `problemMessage()` (`errors.md`). A broken rule saves nothing.

| DTO | Field | Rule | BE annotation | `errors[].field` |
| --- | --- | --- | --- | --- |
| `ApplicationCreateRequest` | `postingText` | required, not blank, at most 12,000 characters | `@NotBlank @Size(max = 12000)` | `postingText` |
| `ApplicationCreateRequest` | `memoText` | required, not blank, at most 12,000 characters | `@NotBlank @Size(max = 12000)` | `memoText` |
| `ApplicationCreateRequest` | `deadline` | optional ISO date | `LocalDate`, no annotation; a malformed date is Spring's 400 without `errors` | — |
| `DraftCreateRequest` | `answers` | required array, at most 30 items | `@NotNull @Valid @Size(max = 30)` | `answers` |
| `AnswerRequest` | `coachingQuestionId` | not blank; must be a `cq…` id of this application, at most once per request | `@NotBlank`; existence and duplicates checked in the service (`InvalidRequestException`) | `answers[<i>].coachingQuestionId`, where `<i>` is the index of the first entry, in array order, that is unknown or repeats an earlier id |
| `AnswerRequest` | `answer` | not blank, at most 1,000 characters | `@NotBlank @Size(max = 1000)` | `answers[<i>].answer` |
| `StatusUpdateRequest` | `status` | required; a transition `state.md` allows | `@NotNull`; transition checked in the service (`InvalidRequestException`) | `status` |

- `message` texts are the BE's defaults (Bean Validation) or the exception message; scenarios compare the screen with the response body, not with fixed wording.
- Whitespace-only counts as blank. Texts are stored as sent (no trimming).
