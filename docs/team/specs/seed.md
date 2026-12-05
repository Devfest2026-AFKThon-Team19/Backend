# 데모·시드 데이터

Readers: FE (example button, MSW handlers, tests), BE (tests), tester.

The BE starts empty (no seed script). Accounts are guests created by `POST /api/auth/guest`; scenario users A and B are two guest tokens. The example texts below are what `예시로 체험하기` puts into the two textareas, and what the scenarios send.

## Example posting (`postingText`)
```text
[예시 공고] 하늘핀테크 2027 상반기 백엔드 개발 신입 채용

■ 모집 직무: 백엔드 개발(신입)
■ 자격 요건
- Java 또는 Kotlin과 Spring Boot로 REST API를 개발해 본 경험
- 관계형 데이터베이스와 SQL에 대한 이해
- 동료와 적극적으로 소통하고 협업하는 태도
■ 우대 사항
- AWS 등 클라우드에 서비스를 배포해 본 경험
■ 접수 기간: 2026년 12월 8일(화) ~ 2026년 12월 19일(토) 23:59
■ 자기소개서 문항
1. 하늘핀테크에 지원한 동기와 입사 후 이루고 싶은 목표를 작성해 주세요. (500자 이내, 공백 포함)
2. 팀 프로젝트에서 의견 충돌을 해결한 경험을 작성해 주세요. (700자 이내, 공백 포함)
```

## Example memo (`memoText`)
```text
[예시 메모]
- 캡스톤디자인(2026년 1학기): 캠퍼스 중고거래 앱 '캠퍼스마켓'. 팀원 4명, 나는 백엔드 담당. Spring Boot, JPA, MySQL로 상품 등록·채팅 API를 만듦
- 프론트 팀원이랑 API 응답 형식 때문에 자주 부딪힘. 노션에 API 명세를 정리하고 매주 화요일 30분씩 맞추는 회의를 하자고 제안함
- 출시는 했는데 결과는 정리 못 함
- GDGoC 백엔드 스터디 6개월 운영
```

Expected shape (not exact AI wording): deadline `2026-12-19`, questions `q1` (charLimit 500) and `q2` (charLimit 700), requirements including Spring Boot REST API and 협업, at least one card about 캠퍼스마켓 whose `result` is null, so a coaching question with `field` `RESULT` exists.

## Example payloads (MSW and tests use these shapes)
| Entity | Example |
| --- | --- |
| `TokenResponse` | `{ "accessToken": "<jwt>", "tokenType": "Bearer", "expiresIn": 604800 }` |
| `ApplicationCreateRequest` | `{ "postingText": "<example posting>", "memoText": "<example memo>", "deadline": null }` |
| `DraftCreateRequest` | `{ "answers": [{ "coachingQuestionId": "cq1", "answer": "출시 후 한 달 동안 가입자 120명" }] }` |
| `StatusUpdateRequest` | `{ "status": "SUBMITTED" }` |
| 400 body, empty posting | `{ "type": "about:blank", "title": "Bad Request", "status": 400, "detail": "Validation failed", "instance": "/api/applications", "errors": [{ "field": "postingText", "message": "must not be blank" }] }` |
| 502 body | `{ "type": "about:blank", "title": "AI service unavailable", "status": 502, "detail": "AI 응답을 받지 못했습니다. 잠시 후 다시 시도해 주세요.", "instance": "/api/applications", "reason": "TIMEOUT" }` |

`ApplicationResponse` after M2 (abridged: one card, one question):

```json
{
  "id": 1, "companyName": "하늘핀테크", "positionTitle": "백엔드 개발(신입)",
  "deadline": "2026-12-19", "deadlineSourceText": "2026년 12월 19일(토) 23:59",
  "daysLeft": 14, "ddayLabel": "D-14", "status": "DRAFTED", "statusLabel": "초안 완료",
  "postingText": "…", "memoText": "…",
  "questions": [{ "id": "q1", "order": 1, "text": "하늘핀테크에 지원한 동기와 입사 후 이루고 싶은 목표를 작성해 주세요.", "charLimit": 500, "limitIncludesSpaces": true, "origin": "POSTING" }],
  "requirements": [{ "id": "r1", "text": "Spring Boot로 REST API를 개발해 본 경험", "category": "REQUIRED", "matchedCardIds": ["c1"] }],
  "cards": [{ "id": "c1", "title": "캠퍼스마켓 백엔드 개발", "situation": "캡스톤디자인에서 팀원 4명과 캠퍼스 중고거래 앱을 만들었다", "role": "백엔드 담당", "action": "Spring Boot, JPA, MySQL로 상품 등록·채팅 API를 만들었다", "result": null, "requirementIds": ["r1"] }],
  "coachingQuestions": [{ "id": "cq1", "cardId": "c1", "field": "RESULT", "fieldLabel": "결과", "question": "캠퍼스마켓을 출시한 뒤 어떤 변화나 성과가 있었나요?", "answer": "출시 후 한 달 동안 가입자 120명" }],
  "drafts": [{
    "questionId": "q1",
    "text": "캡스톤디자인에서 팀원 4명과 캠퍼스마켓의 백엔드를 맡았습니다. 출시 후 한 달 동안 가입자 120명을 모았습니다. [빈칸: 하늘핀테크를 고른 이유]",
    "sentences": [
      { "text": "캡스톤디자인에서 팀원 4명과 캠퍼스마켓의 백엔드를 맡았습니다.", "sourceType": "CARD", "sourceId": "c1", "sourceLabel": "캠퍼스마켓 백엔드 개발", "verified": true, "verifyNote": null, "hasBlank": false },
      { "text": "출시 후 한 달 동안 가입자 120명을 모았습니다.", "sourceType": "ANSWER", "sourceId": "cq1", "sourceLabel": "답변: 캠퍼스마켓을 출시한 뒤 어떤 변화나", "verified": true, "verifyNote": null, "hasBlank": false },
      { "text": "[빈칸: 하늘핀테크를 고른 이유]", "sourceType": "NONE", "sourceId": null, "sourceLabel": null, "verified": false, "verifyNote": "NO_SOURCE", "hasBlank": true }
    ],
    "charCountWithSpaces": 96, "charCountWithoutSpaces": 77, "charLimit": 500,
    "overLimit": false, "shortened": false, "blanks": ["하늘핀테크를 고른 이유"],
    "coachingComments": ["지원 동기를 회사의 서비스와 연결해 보세요.", "빈칸 1곳을 본인 경험으로 채워 주세요.", "출처가 확인되지 않은 문장 1개를 직접 확인해 주세요."]
  }],
  "createdAt": "2026-12-05T05:00:00Z", "updatedAt": "2026-12-05T05:01:00Z"
}
```

The two counts in the example are illustrative; real values come from `CharCounter`.

## MSW (FE)
- Keeps applications in memory per token, starts empty, ids from 1, nested ids as in `api.md`.
- `POST /api/applications` returns the example above with `status` `ANALYZED`, `drafts` `[]`, and `answer` null after a 1.5 s delay; `POST .../drafts` returns it with `drafts` filled; `PATCH .../status` updates `status`/`statusLabel`.
- Returns the 400 body above for an empty or whitespace-only `postingText` or `memoText`, a 404 ProblemDetail for an unknown id, and the 502 body when `postingText` contains `__AI_FAIL__`.
