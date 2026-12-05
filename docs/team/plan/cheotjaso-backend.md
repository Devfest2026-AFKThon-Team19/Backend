---
title: 첫자소 백엔드 (자기소개서 코칭 API)
slug: cheotjaso-backend
status: running
created: 2026-12-05
tier: team
team: agentic-dev-team
review: passed
---

# 첫자소 백엔드 (자기소개서 코칭 API)

## Request
> 채용 공고에 더 집중해서, 사용자의 이력서와 포트폴리오에 기반해 자기소개서 초안을 쓰고 채용 공고의 마감 기한을 추적해주는 서비스로 구체화해보자.
>
> 어디까지나 초안을 제시해주는거로 하자. 사회 초년생들은 자기소개서, 이력서, 포트폴리오 등을 잘 정리해본 경험이 없어서 가이드를 해주고 코칭해주는 방향이면 적절해보여.
>
> (hackathon-plan) 확정 / 개발자 4명 / 워크플로 적용. 단 나는 로컬 pc에서 백엔드 구현만 진행할거야. 프론트엔드 구현은 다른 사람이 작업할 수 있게 handoff를 써야 해. 그리고 구현 계획은 을 활용해.
>
> 개발자들이 볼 기획서 정리본과 제출용 기획서 markdown 파일 (한국어, 8000자 이내)를 작성해.
>
> (form) deploy: 내 홈서버 (ProxmoxVE) 에 배포할거야. DOCKER COMPOSE로 배ㅍ포를 준비해줘. · allow: https://github.com/Devfest2026-AFKThon-Team19/Backend 에 코드를 작성해. · LLM: Anthropic 및 OpenAI API 키를 가지고 있어. 모델: sonnet-5.5 또는 gpt-6-luna · start: guest · git: on · decision_log: no · fe_repo: https://github.com/Devfest2026-AFKThon-Team19/Frontend
>
> 잠시만, 내 도메인인 com.lapis0875 를 써.
>
> (approval form) 발표는 없고, 발표 대본만 제출하면 돼. 백엔드는 나 혼자 개발할거고 프론트엔드를 3명이서 개발할 수 있게 구현 범위를 분할해줘.

| ID | Decision | Confirmed |
| --- | --- | --- |
| D1 | Plan budget P = 30 min | default (no planning duration stated) |
| D2 | Build budget B = 2 h 08 min (changed from 3 h, `## Changes` C1). Clock: dispatch 15:22, skeleton gate target (50% of B) 16:26 (no separate skeleton gate, C1), feature freeze (5/6 of B) 17:09, end 17:30 (KST, 2026-12-05); submission deadline 18:00 | earlier request `3시간 안에 구현할 수 있는 아이디어로 결정해줘`; changed by the user during run: `제출 마감은 18시야. 우리 구현은 17:30까지 끝났야 해.` |
| D3 | Team `agentic-dev-team`; this session builds only `be/` | `워크플로 적용`, `나는 로컬 pc에서 백엔드 구현만`; project consent stored `accepted` |
| D4 | Git: on (default), base be@392d9db; 커밋 메시지: Conventional Commits, 한국어. One `<type>/<name>` branch per work node, merged into `main` with `--no-ff` once its check passes; after each wave's merges `main` is pushed to `origin` = `https://github.com/Devfest2026-AFKThon-Team19/Backend`. The three writers of wave 3 work in separate checkouts of the same repository: N2 in `be/`, N3 and N5 in the worktrees `wt/N3` and `wt/N5` (`git -C be worktree add ../wt/<ID> -b <branch> main`); their checks run in their worktrees; a worktree is removed after its merge | form: `git: on`, `…/Backend 에 코드를 작성해` (push authorized to that remote only) |
| D5 | The FE is built by three teammates (FE-A, FE-B, FE-C) in `Devfest2026-AFKThon-Team19/Frontend` from `hackathon-fe-vite`, not in this plan; this plan delivers the contract (`plan/specs/`) and `docs/fe-handoff.md`, which splits the FE into three slices with owned files, hook signatures and component contracts, published to the team in `be/docs/team/` (N0) | `프론트엔드 구현은 다른 사람이 작업할 수 있게 handoff를 써야 해`; form `fe_repo`; approval form `프론트엔드를 3명이서 개발할 수 있게 구현 범위를 분할해줘` |
| D6 | Product: 첫자소, a coach for first-time job seekers: posting analysis, experience cards with coaching questions, example drafts with sources and blanks (never final text), deadline tracking | the two quoted product messages |
| D7 | Start without signup: `POST /api/auth/guest` | form `start: guest` |
| D8 | LLM: OpenAI Responses API, model `gpt-6-luna` (Structured Outputs `strict`, `reasoning.effort` configurable); key in the environment only | form offered OpenAI or Anthropic and `sonnet-5.5 또는 gpt-6-luna`; proposed by Main, confirmed in the approval form 2026-12-05 |
| D9 | Deployment: Docker Compose (`backend` + `db` PostgreSQL with a named volume) that the user runs on the home server; domain, HTTPS and reverse proxy are the user's | form `deploy`; PostgreSQL proposed by Main, confirmed in the approval form 2026-12-05 |
| D10 | Java package `com.lapis0875.api`, Gradle group `com.lapis0875` (setup commit 392d9db) | `내 도메인인 com.lapis0875 를 써` |
| D11 | Planning documents `docs/planning-brief.md` (developers) and `docs/proposal.md` (submission, ≤ 8,000자) written before this plan | the 기획서 request |
| D12 | Decision log off | form `decision_log: no` |
| D13 | No presentation; the team submits a presentation script. `docs/planning-brief.md` assigns the script and the measurements; this plan builds no slides or script | approval form `발표는 없고, 발표 대본만 제출하면 돼` |

## Goal
A first-time job seeker, without signing up, can send a job posting and an experience memo to the deployed BE and get back a saved analysis with coaching questions, per-question example drafts with sources and server-computed character counts, and a deadline-ordered list of their applications, while the FE teammate builds against a fixed written contract.

## Acceptance criteria
Must cap 4: the smaller of B ÷ 45 min = 4 and P ÷ 7.5 min = 4. Login and signup already work in the boilerplate and are not listed.

- [ ] M1 User can start as a guest and submit a posting and a memo, and gets a saved application with deadline and D-day, questions with character limits, requirements matched to experience cards, and one coaching question per empty card field; reading it again returns the same content
- [ ] M2 User can answer coaching questions (zero or more) and gets one example draft per question, with a source and verification flag per sentence, `[빈칸: …]` where information is missing, server-computed character counts with an over-limit flag, and coaching comments
- [ ] M3 User can list their applications ordered by deadline with D-day and status, and mark one as submitted
- [ ] M4 Operator can start the BE and PostgreSQL with one `docker compose up -d`, and applications survive a restart of the stack

## Won't
- The FE code (built by three teammates from `docs/fe-handoff.md`); running or building the FE in this plan; the presentation script (D13)
- File (PDF) upload, posting URL crawling, notifications, `.ics` export, spell check, AI detection, portfolio design coaching
- Guest → registered account conversion, refresh tokens, roles, per-guest rate limiting
- Domain, HTTPS, reverse proxy and the Proxmox host setup (the user's)
- Anthropic provider (D8)

## References
From `be/docs/refs/INDEX.md`; read the file before using the library's API. Missing topics: Context7 with the pinned ID, or the official URL given.

| Topic | Source (`docs/refs/…` or Context7 ID + query) | Docs version | Project version | Used by |
| --- | --- | --- | --- | --- |
| REST controllers and validation | `be/docs/refs/spring-framework/rest-validation.md` (`/spring-projects/spring-framework/v7.0.5`) | v7.0.5 | 7.0.10 | N1, N2, N4 |
| ProblemDetail error handling | `be/docs/refs/spring-framework/problem-detail.md` | v7.0.5 | 7.0.10 | N2 |
| CORS | `be/docs/refs/spring-framework/cors.md` | v7.0.5 | 7.0.10 | N2 |
| Transactions | `be/docs/refs/spring-framework/transactions.md` | v7.0.5 | 7.0.10 | N4 |
| RestClient and MockRestServiceServer | Context7 `/spring-projects/spring-framework/v7.0.5`, query `RestClient builder requestFactory JdkClientHttpRequestFactory; MockRestServiceServer bindTo RestClient.Builder` (checked: `MockRestServiceServer.bindTo(RestClient.Builder)` and `JdkClientHttpRequestFactory.setReadTimeout(Duration)` exist in 7.0.10) | v7.0.5 | 7.0.10 | N3 |
| Repositories and query methods | `be/docs/refs/spring-data-jpa/query-methods.md` (`/spring-projects/spring-data-jpa/4.1.2`) | 4.1.2 | 4.1.2 | N2 |
| LOB / long text columns | `be/docs/refs/hibernate/lob.md` (`/hibernate/hibernate-orm/7.4.13`) | 7.4.13 | 7.4.13.Final | N2 |
| springdoc annotations | `be/docs/refs/springdoc/annotations.md` (`/springdoc/springdoc-openapi`) | latest | 3.2.0 | N1, N4 |
| Testing (@SpringBootTest, slices) | `be/docs/refs/spring-boot/testing.md` (`/spring-projects/spring-boot/v4.1.0`) | v4.1.0 | 4.1.2 | N2, N3, N4 |
| Externalized config and profiles | `be/docs/refs/spring-boot/config-profiles.md` | v4.1.0 | 4.1.2 | N2, N5 |
| DataSource (PostgreSQL profile) | `be/docs/refs/spring-boot/datasource.md` | v4.1.0 | 4.1.2 | N5 |
| Actuator health | `be/docs/refs/spring-boot/actuator.md` | v4.1.0 | 4.1.2 | N5 |
| OpenAI Responses API and Structured Outputs | https://developers.openai.com/api/docs/guides/structured-outputs, https://developers.openai.com/api/reference/resources/responses/methods/create, https://developers.openai.com/api/docs/models/gpt-6-luna (read 2026-12-05) | 2026-12 | `gpt-6-luna` | N3, N5 |
| Compose file | https://docs.docker.com/reference/compose-file/ | current | Docker Compose v2 | N5 |

Version mismatches: Spring Framework docs v7.0.5 vs project 7.0.10 (same minor; the two APIs N3 relies on were checked in the 7.0.10 jar).

Proposed `docs/refs/manifest.json` additions: Spring Framework `RestClient` (`/spring-projects/spring-framework/v7.0.5`, topic `rest-clients`); not fetched during the event.

## Contracts
Binding for the BE writers and the FE teammate. The specs live in `plan/specs/`, one file each, published unchanged in `be/docs/team/specs/` by N0. Before writing, every writer reads each file whose Readers cell names its side. A spec changes only through the orchestrator, with the user's confirmation, a `## Changes` entry, its sha256 here updated (`shasum -a 256 plan/specs/<file> | cut -c1-12`), the copy in `be/docs/team/specs/` updated and pushed, and the FE teammate told.

| Spec | File | Readers | sha256 |
| --- | --- | --- | --- |
| API 명세: endpoints, DTOs, API types flow | `plan/specs/api.md` | BE, FE | 3dd80b73012b |
| ERD: `Application`, guests as `User` rows | `plan/specs/erd.md` | BE, FE | eb1e03603be6 |
| 화면 명세: routes, labels, robot rules, demo path | `plan/specs/screens.md` | FE, BE | 51d398997306 |
| 에러 규약: 400/401/404/502 bodies and FE display | `plan/specs/errors.md` | BE, FE | bf48e2bbde88 |
| 인증·권한 규칙: guest start, ownership by email, CORS | `plan/specs/auth.md` | BE, FE | 7514b94baef4 |
| 검증 규칙 | `plan/specs/validation.md` | BE, FE | 84947a2327bd |
| 공유 값 규약: ids, dates, D-day, order, enums, character counts | `plan/specs/shared-values.md` | BE, FE | e8c4f46659bb |
| 상태 전이: `ANALYZED` / `DRAFTED` / `SUBMITTED` | `plan/specs/state.md` | BE, FE | 7c47ece7ea71 |
| 데모·시드 데이터: example posting and memo, payloads, MSW | `plan/specs/seed.md` | FE, BE | 956177b9d3db |
| 실시간·외부 연동: OpenAI Responses, provider selection, deterministic checks | `plan/specs/events.md` | BE, FE | 9666a409e3fc |

Internal BE signatures (N2 implements, N4 calls; fixed here so the two can be written apart):
- `AnalysisAssembler.assemble(AiAnalysis ai, String postingText, String memoText, LocalDate deadlineOverride) → AnalysisResult(companyName, positionTitle, deadline, AnalysisData analysis)`
- `DraftAssembler.toAiRequest(String companyName, String positionTitle, AnalysisData analysis, List<DraftResponse> overLimitOrNull) → AiDraftRequest` (non-null second argument: a shorten request for those drafts)
- `DraftAssembler.assemble(AiDraftSet set, AnalysisData analysis) → List<DraftResponse>`
- `CharCounter.withSpaces(String)`, `CharCounter.withoutSpaces(String)` → `int`
- `NumberGuard.unsupported(String text, String source) → Set<String>`
- `DdayCalculator.KST`, `DdayCalculator.daysLeft(LocalDate deadline, LocalDate today) → Integer`, `DdayCalculator.label(Integer daysLeft) → String`
- `ApplicationMapper.toResponse(Application)`, `ApplicationMapper.toSummary(Application)`; it reads and writes `analysisJson` / `draftsJson` with the injected `tools.jackson.databind.ObjectMapper` (Jackson 3). No new code imports `com.fasterxml.jackson.databind` (it may be on the classpath transitively); `com.fasterxml.jackson.annotation` is allowed
- Fixtures and checkers the scenarios use: `plan/fixtures/` (orchestrator-owned)

## Scenarios
Run on the real BE with the real OpenAI provider, in the order AT-01 … AT-09 on one fresh BE (H2), then AT-10 on Docker Compose. The fake AI and MSW are development aids, never evidence. The FE is outside this plan (D5), so every scenario uses curl; the FE teammate rehearses the robot's three steps (`## Verification`).

Common setup for AT-01 … AT-09 (from the workspace root `/Users/lapis0875/Projects/Devfest2026AFK`):
- `be/.env` exists: the orchestrator creates it with `JWT_SECRET` (48 random bytes, base64), `POSTGRES_PASSWORD` (32 random hex characters) and an empty `OPENAI_API_KEY=` line before the gates, and the user fills `OPENAI_API_KEY` themselves; the orchestrator never prints or reads the key back. It sets no `SPRING_PROFILES_ACTIVE`, no `DB_*` and no `OPENAI_REASONING_EFFORT` (so the `application.yml` default applies).
- Start: `(cd be && set -a && . ./.env && set +a && AI_PROVIDER=openai ./gradlew bootRun)` in its own terminal; wait until `curl -s localhost:8080/actuator/health` contains `"status":"UP"`.
- `B=http://localhost:8080`; `guest() { curl -s -X POST $B/api/auth/guest | jq -r .accessToken; }`; `H='Content-Type: application/json'`.
- "problem+json" below means the response header `Content-Type: application/problem+json`.

| Requirement | Happy path | Other checks | Not applicable (reason) |
| --- | --- | --- | --- |
| M1 | AT-01 | AT-02, AT-03 | boundary: the 12,000-character limit and the `DEFAULT` question are deterministic and covered by N2/N4 tests with the fake AI; 502 needs fault injection on the real provider (`plan/specs/errors.md`), covered by N4's tests |
| M2 | AT-04 | AT-05, AT-06 | boundary: `answers: []` and `overLimit` at limit and limit+1 are covered by N2/N4 tests with the fake AI; real AI output length cannot be steered to an exact boundary |
| M3 | AT-07 | AT-08, AT-09 | boundary: the null-deadline position is part of AT-07 |
| M4 | AT-10 | — | failure: a missing `OPENAI_API_KEY` stops startup (N3 test); authorization: no new endpoint, rules are AT-03's; validation: no input |

### AT-01 — a guest's posting and memo become a saved application
- Requirement: M1
- Preconditions / data: common setup on a fresh BE; `plan/fixtures/create.json` (the example posting and memo of `plan/specs/seed.md`)
- Actions: `curl -s -i -X POST $B/api/auth/guest`; `TA=$(guest)`; `curl -s -o /tmp/at01-create.json -w '%{http_code} %{time_total}\n' -X POST $B/api/applications -H "Authorization: Bearer $TA" -H "$H" --data @plan/fixtures/create.json`; `python3 plan/fixtures/check_analysis.py /tmp/at01-create.json 2026-12-19 500,700`; `ID_A=$(jq .id /tmp/at01-create.json)`; `curl -s -o /tmp/at01-get.json -w '%{http_code}\n' $B/api/applications/$ID_A -H "Authorization: Bearer $TA"`; `diff <(jq -S . /tmp/at01-create.json) <(jq -S . /tmp/at01-get.json)`
- Expected outcome: the guest call returns 201 with a JSON body whose `tokenType` is `Bearer`, `accessToken` a non-empty string and `expiresIn` a number; the create call prints `201` and a time below `25.0`; the checker prints `PASS`; the GET prints `200`; `diff` prints nothing
- Verification: curl, jq, the checker script
- Owners: implementer backend-implementer; executor tester
- Evidence required: the guest response headers and body, the create status and time, the checker output, `/tmp/at01-get.json`, the empty diff

### AT-02 — an empty posting is rejected and nothing is saved
- Requirement: M1
- Preconditions / data: the state after AT-01; `plan/fixtures/create-empty-posting.json`
- Actions: `curl -s -i -X POST $B/api/applications -H "Authorization: Bearer $TA" -H "$H" --data @plan/fixtures/create-empty-posting.json`; `curl -s $B/api/applications -H "Authorization: Bearer $TA" | jq '[.[].id]'`
- Expected outcome: status 400, problem+json, body `title` `Bad Request` and an `errors` entry with `field` `postingText`; the list prints `[<ID_A>]` (exactly AT-01's id)
- Verification: curl, jq
- Owners: implementer backend-implementer; executor tester
- Evidence required: the 400 headers and body, the list output

### AT-03 — no token is 401, and another guest cannot see A's application
- Requirement: M1
- Preconditions / data: the state after AT-02
- Actions: `curl -s -i -X POST $B/api/applications -H "$H" --data @plan/fixtures/create.json`; `TB=$(guest)`; `curl -s -i $B/api/applications/$ID_A -H "Authorization: Bearer $TB"`; `curl -s $B/api/applications -H "Authorization: Bearer $TB"`; `curl -s -i $B/api/applications/999999 -H "Authorization: Bearer $TA"`; `diff <(jq -S . /tmp/at01-get.json) <(curl -s $B/api/applications/$ID_A -H "Authorization: Bearer $TA" | jq -S .)`
- Expected outcome: the token-less POST returns 401 problem+json with `title` `Unauthorized`; B's GET of `ID_A` returns 404 problem+json with `title` `Application not found`; B's list is `[]`; A's GET of id 999999 returns 404 problem+json with `title` `Application not found`; the diff prints nothing
- Verification: curl, jq
- Owners: implementer backend-implementer; executor tester
- Evidence required: the 401 and both 404 responses, B's list, the empty diff

### AT-04 — answering a coaching question yields sourced example drafts
- Requirement: M2
- Preconditions / data: the state after AT-03
- Actions: `CQ=$(jq -r '[.coachingQuestions[] | select(.field=="RESULT")][0].id' /tmp/at01-get.json)`; `jq -n --arg id "$CQ" '{answers:[{coachingQuestionId:$id, answer:"출시 후 한 달 동안 가입자 120명"}]}' > /tmp/at04-req.json`; `curl -s -o /tmp/at04.json -w '%{http_code} %{time_total}\n' -X POST $B/api/applications/$ID_A/drafts -H "Authorization: Bearer $TA" -H "$H" --data @/tmp/at04-req.json`; `python3 plan/fixtures/check_drafts.py /tmp/at04.json "$CQ" "출시 후 한 달 동안 가입자 120명" 120`; `curl -s $B/api/applications/$ID_A -H "Authorization: Bearer $TA" -o /tmp/at04-get.json`; `diff <(jq -S . /tmp/at04.json) <(jq -S . /tmp/at04-get.json)`; `diff <(jq -S '{questions,requirements,cards}' /tmp/at01-get.json) <(jq -S '{questions,requirements,cards}' /tmp/at04.json)`
- Expected outcome: `CQ` is a non-empty `cq…` id; the POST prints `200` and a time below `25.0`; the checker prints `PASS`; both diffs print nothing
- Verification: curl, jq, the checker script
- Owners: implementer backend-implementer; executor tester
- Evidence required: the status and time, the checker output, `/tmp/at04.json`, both empty diffs

### AT-05 — an unknown question id or an empty answer is rejected and nothing changes
- Requirement: M2
- Preconditions / data: the state after AT-04
- Actions: `curl -s -i -X POST $B/api/applications/$ID_A/drafts -H "Authorization: Bearer $TA" -H "$H" -d '{"answers":[{"coachingQuestionId":"cq999","answer":"x"}]}'`; `curl -s -i -X POST $B/api/applications/$ID_A/drafts -H "Authorization: Bearer $TA" -H "$H" -d "{\"answers\":[{\"coachingQuestionId\":\"$CQ\",\"answer\":\"\"}]}"`; `diff <(jq -S . /tmp/at04-get.json) <(curl -s $B/api/applications/$ID_A -H "Authorization: Bearer $TA" | jq -S .)`
- Expected outcome: both POSTs return 400 problem+json with `title` `Bad Request`; the first body's `errors[0].field` is `answers[0].coachingQuestionId`, the second's is `answers[0].answer`; the diff prints nothing
- Verification: curl, jq
- Owners: implementer backend-implementer; executor tester
- Evidence required: both 400 responses, the empty diff

### AT-06 — another guest cannot generate drafts on A's application
- Requirement: M2
- Preconditions / data: the state after AT-05; `TB` from AT-03
- Actions: `curl -s -i -w '\n%{time_total}\n' -X POST $B/api/applications/$ID_A/drafts -H "Authorization: Bearer $TB" -H "$H" --data @/tmp/at04-req.json`; `diff <(jq -S . /tmp/at04-get.json) <(curl -s $B/api/applications/$ID_A -H "Authorization: Bearer $TA" | jq -S .)`
- Expected outcome: 404 problem+json with `title` `Application not found` in less than `1.0` s (no AI call); the diff prints nothing
- Verification: curl, jq
- Owners: implementer backend-implementer; executor tester
- Evidence required: the 404 response with its time (`-w '%{time_total}'`), the empty diff

### AT-07 — the list is ordered by deadline and an application can be marked submitted
- Requirement: M3
- Preconditions / data: the state after AT-06; `plan/fixtures/create-earlier.json` (deadline override `2026-12-10`), `plan/fixtures/create-nodate.json` (no date in the posting, no override)
- Actions: `curl -s -o /tmp/at07-e.json -w '%{http_code}\n' -X POST $B/api/applications -H "Authorization: Bearer $TA" -H "$H" --data @plan/fixtures/create-earlier.json`; `curl -s -o /tmp/at07-n.json -w '%{http_code}\n' -X POST $B/api/applications -H "Authorization: Bearer $TA" -H "$H" --data @plan/fixtures/create-nodate.json`; `python3 plan/fixtures/check_analysis.py /tmp/at07-e.json 2026-12-10 500,700`; `python3 plan/fixtures/check_analysis.py /tmp/at07-n.json none 500,700`; `ID_E=$(jq .id /tmp/at07-e.json)`; `ID_N=$(jq .id /tmp/at07-n.json)`; `curl -s $B/api/applications -H "Authorization: Bearer $TA" | jq -c '[.[] | {id, deadline, ddayLabel, status, statusLabel, questionCount}]'`; `curl -s -i -X PATCH $B/api/applications/$ID_A/status -H "Authorization: Bearer $TA" -H "$H" -d '{"status":"SUBMITTED"}'`; `curl -s $B/api/applications -H "Authorization: Bearer $TA" > /tmp/at07-list2.json`; `jq -c '[.[] | {id, status, statusLabel}]' /tmp/at07-list2.json`; `diff <(jq -S .drafts /tmp/at04-get.json) <(curl -s $B/api/applications/$ID_A -H "Authorization: Bearer $TA" | jq -S .drafts)`
- Expected outcome: both creates print `201` and both checkers print `PASS`; the first list has ids in the order `ID_E`, `ID_A`, `ID_N`, with deadlines `2026-12-10`, `2026-12-19`, null, `ddayLabel` `D-n` for the first two (n = days from today in Asia/Seoul) and `마감일 미정` for the third, statuses `ANALYZED`/`분석 완료`, `DRAFTED`/`초안 완료`, `ANALYZED`/`분석 완료`, and `questionCount` 2 each; the PATCH returns 200 with `status` `SUBMITTED` and `statusLabel` `제출 완료`; the second list shows `ID_A` as `SUBMITTED`/`제출 완료` and the others unchanged; the diff prints nothing
- Verification: curl, jq, the checker script
- Owners: implementer backend-implementer; executor tester
- Evidence required: both create outputs and checker outputs, both list outputs, the PATCH response, the empty diff

### AT-08 — forbidden status changes are rejected
- Requirement: M3
- Preconditions / data: the state after AT-07
- Actions: `curl -s -i -X PATCH $B/api/applications/$ID_A/status -H "Authorization: Bearer $TA" -H "$H" -d '{"status":"ANALYZED"}'`; `curl -s -i -X PATCH $B/api/applications/$ID_A/status -H "Authorization: Bearer $TA" -H "$H" -d '{"status":"DONE"}'`; `curl -s -i -X PATCH $B/api/applications/$ID_N/status -H "Authorization: Bearer $TA" -H "$H" -d '{"status":"DRAFTED"}'`; `curl -s $B/api/applications/$ID_A -H "Authorization: Bearer $TA" | jq -r .status`; `curl -s $B/api/applications/$ID_N -H "Authorization: Bearer $TA" | jq -r .status`
- Expected outcome: all three PATCHes return 400 problem+json; the first and third bodies have `errors[0].field` `status`; the two GETs print `SUBMITTED` and `ANALYZED`
- Verification: curl, jq
- Owners: implementer backend-implementer; executor tester
- Evidence required: the three 400 responses, the two statuses

### AT-09 — another guest cannot change or list A's applications
- Requirement: M3
- Preconditions / data: the state after AT-08; `TB` from AT-03
- Actions: `curl -s -i -X PATCH $B/api/applications/$ID_E/status -H "Authorization: Bearer $TB" -H "$H" -d '{"status":"SUBMITTED"}'`; `curl -s $B/api/applications -H "Authorization: Bearer $TB"`; `diff <(jq -S . /tmp/at07-list2.json) <(curl -s $B/api/applications -H "Authorization: Bearer $TA" | jq -S .)`
- Expected outcome: 404 problem+json with `title` `Application not found`; B's list is `[]`; the diff prints nothing
- Verification: curl, jq
- Owners: implementer backend-implementer; executor tester
- Evidence required: the 404 response, B's list, the empty diff

### AT-10 — the Compose stack starts with one command and keeps data across restarts
- Requirement: M4
- Preconditions / data: the local BE of AT-01 … AT-09 stopped (port 8080 free); Docker running; `be/.env` as in the common setup; the common shell setup (`B`, `guest`, `H`) applies; `plan/fixtures/create.json`
- Actions: in `be/`: `docker compose up -d --build`; poll `curl -s localhost:8080/actuator/health` until `"status":"UP"` (at most 180 s); `docker compose ps --format '{{.Service}} {{.State}}'`; `docker compose exec backend printenv SPRING_PROFILES_ACTIVE AI_PROVIDER`; `TC=$(guest)`; `curl -s -o /tmp/at10-c.json -w '%{http_code}\n' -X POST $B/api/applications -H "Authorization: Bearer $TC" -H "$H" --data @../plan/fixtures/create.json`; `ID_C=$(jq .id /tmp/at10-c.json)`; `docker compose restart backend`; poll health until UP; `curl -s -o /tmp/at10-r1.json -w '%{http_code}\n' $B/api/applications/$ID_C -H "Authorization: Bearer $TC"`; `docker compose down && docker compose up -d`; poll health until UP; `curl -s -o /tmp/at10-r2.json -w '%{http_code}\n' $B/api/applications/$ID_C -H "Authorization: Bearer $TC"`; `for f in /tmp/at10-r1.json /tmp/at10-r2.json; do diff <(jq -S '{id,postingText,questions,cards}' /tmp/at10-c.json) <(jq -S '{id,postingText,questions,cards}' $f); done`; `docker compose down`; `docker volume ls -q --filter name=cheotjaso_pgdata`
- Expected outcome: `ps` lists `backend running` and `db running`; `printenv` prints `postgres` then `openai`; the create prints `201`; both GETs print `200`; both diffs print nothing; the last command prints `cheotjaso_pgdata`
- Verification: Docker Compose CLI, curl, jq
- Owners: implementer backend-implementer; executor tester
- Evidence required: the `ps` and `printenv` output, the three status codes, the empty diffs, the time until the first UP

### Execution record
Candidate: —

| Scenario | Status | Observed result and evidence | Blocker |
| --- | --- | --- | --- |
| AT-01 | NOT_RUN | — | — |
| AT-02 | NOT_RUN | — | — |
| AT-03 | NOT_RUN | — | — |
| AT-04 | NOT_RUN | — | — |
| AT-05 | NOT_RUN | — | — |
| AT-06 | NOT_RUN | — | — |
| AT-07 | NOT_RUN | — | — |
| AT-08 | NOT_RUN | — | — |
| AT-09 | NOT_RUN | — | — |
| AT-10 | NOT_RUN | — | — |

## Team
| Role | Kind | Host agent | Notes |
| --- | --- | --- | --- |
| `main` | orchestrator | Main session | consent gate, `plan/`, `be/docs/team/`, shared files, integration, wave close, git, push |
| `backend-implementer` | writer | `backend-implementer` | `be/` slices and their tests |
| `tester` | executor | `tester` | acceptance scenarios on the frozen candidate; edits nothing |
| `reviewer` | reviewer | `reviewer` | plan review and final review; read-only, a new zero-context agent each round |

## Tasks
### Wave 1: team documents
- [x] N0 Team docs: copy `plan/specs/*.md`, `plan/fixtures/`, `docs/planning-brief.md`, `docs/proposal.md` and `docs/fe-handoff.md` into `be/docs/team/` (specs under `be/docs/team/specs/`) on the branch `docs/add-team-docs` (D4), merge, push, and ask the user to send the FE teammate the link `https://github.com/Devfest2026-AFKThon-Team19/Backend/tree/main/docs/team` (the repository is private; the teammate needs read access)
  - owner: main
  - after: —
  - writes: `be/docs/team/`
  - scenarios: —
  - refs: —
  - check: `test -s be/docs/team/fe-handoff.md && test -s be/docs/team/specs/api.md && test -s be/docs/team/specs/events.md`
  - evidence: test -s be/docs/team/{fe-handoff.md,specs/api.md,specs/events.md} → ok; branch docs/add-team-docs merged as 42f6665; pushed to origin/main; by main (anthropic/claude-opus-5-5)

### Wave 2: contract skeleton
- [!] N1 Contract skeleton: every request and response record of `plan/specs/api.md` (names, field names, `@Schema(requiredMode)` exactly as specified), `ApplicationStatus` with its Korean labels, `AnalysisData`, `AnalysisResult`, `ai/ApplicationAi` and every `Ai*` record of `plan/specs/events.md`, and `common/ApplicationNotFoundException`, `common/AiUnavailableException` (with `Reason` `TIMEOUT` / `UPSTREAM_ERROR` / `INVALID_OUTPUT`), `common/InvalidRequestException(field, message)`; no behavior
  - owner: backend-implementer
  - after: N0
  - writes: `be/src/main/java/com/lapis0875/api/application/*Request.java`, `be/src/main/java/com/lapis0875/api/application/*Response.java`, `be/src/main/java/com/lapis0875/api/application/ApplicationStatus.java`, `be/src/main/java/com/lapis0875/api/application/AnalysisData.java`, `be/src/main/java/com/lapis0875/api/application/AnalysisResult.java`, `be/src/main/java/com/lapis0875/api/ai/ApplicationAi.java`, `be/src/main/java/com/lapis0875/api/ai/Ai*.java`, `be/src/main/java/com/lapis0875/api/common/ApplicationNotFoundException.java`, `be/src/main/java/com/lapis0875/api/common/AiUnavailableException.java`, `be/src/main/java/com/lapis0875/api/common/InvalidRequestException.java`
  - scenarios: AT-01, AT-04, AT-07
  - refs: REST controllers and validation, springdoc annotations
  - check: `cd be && ./gradlew test`
  - blocked: stopped by the user for handover to Antigravity; work preserved unmerged on feat/add-contract-records @ f7ae571 (pushed). Observed before stop: compileJava ok, ./gradlew test 7/7 pass, record components of all 12 DTOs match plan/specs/api.md. Unblock: review @Schema(requiredMode)/validation annotations against api.md and validation.md, then run the wave-close steps and merge

### Wave 3: platform, persistence and deterministic logic; AI clients; deployment files
- [ ] N2 Platform and domain logic: guest endpoint and `AuthService.guest()`, `SecurityConfig` (guest permitAll, CORS from `app.cors.allowed-origins`), the 400/404/502 handlers and `ProblemDetailSchema.reason`, `application.yml` (`app.ai.*` block of `plan/specs/events.md`, `app.cors.allowed-origins`, `server.port: ${PORT:8080}`), the test task's `environment("AI_PROVIDER", "fake")` in `build.gradle.kts`; `Application` entity and repository, `ApplicationMapper`, `DdayCalculator`, `CharCounter`, `NumberGuard`, `AnalysisAssembler`, `DraftAssembler` with the signatures in `## Contracts`; `GuestAuthTest` and unit tests for every class above (cases in `plan/specs/events.md` and `shared-values.md`)
  - owner: backend-implementer
  - after: N1
  - writes: `be/src/main/java/com/lapis0875/api/auth/AuthController.java`, `be/src/main/java/com/lapis0875/api/auth/AuthService.java`, `be/src/main/java/com/lapis0875/api/security/SecurityConfig.java`, `be/src/main/java/com/lapis0875/api/common/GlobalExceptionHandler.java`, `be/src/main/java/com/lapis0875/api/common/ProblemDetailSchema.java`, `be/src/main/java/com/lapis0875/api/application/Application.java`, `be/src/main/java/com/lapis0875/api/application/ApplicationRepository.java`, `be/src/main/java/com/lapis0875/api/application/ApplicationMapper.java`, `be/src/main/java/com/lapis0875/api/application/DdayCalculator.java`, `be/src/main/java/com/lapis0875/api/application/CharCounter.java`, `be/src/main/java/com/lapis0875/api/application/NumberGuard.java`, `be/src/main/java/com/lapis0875/api/application/AnalysisAssembler.java`, `be/src/main/java/com/lapis0875/api/application/DraftAssembler.java`, `be/src/main/resources/application.yml`, `be/build.gradle.kts`, `be/src/test/java/com/lapis0875/api/GuestAuthTest.java`, `be/src/test/java/com/lapis0875/api/application/`
  - scenarios: AT-01, AT-02, AT-03, AT-04, AT-05, AT-07, AT-08
  - refs: REST controllers and validation, ProblemDetail error handling, CORS, Repositories and query methods, LOB / long text columns, Testing (@SpringBootTest, slices), Externalized config and profiles
  - check: `cd be && ./gradlew test`
- [ ] N3 AI clients: `OpenAiApplicationAi` (Responses API per `plan/specs/events.md`: request body, strict schemas in `OpenAiSchemas`, reply parsing, timeouts, failure mapping, a package-private constructor taking a `RestClient.Builder` for tests), `OpenAiPrompts`, `FakeApplicationAi`; tests: `MockRestServiceServer` checks the `Authorization` header, `text.format.type` `json_schema` with `strict` true, `store` false, maps a completed reply, and maps 500, `status` `incomplete`, a refusal and broken JSON to `AiUnavailableException` with the right reason; the fake's outputs and `__AI_FAIL__`; an empty API key fails construction
  - owner: backend-implementer
  - after: N1
  - writes: `be/src/main/java/com/lapis0875/api/ai/OpenAi*.java`, `be/src/main/java/com/lapis0875/api/ai/FakeApplicationAi.java`, `be/src/test/java/com/lapis0875/api/ai/`
  - scenarios: AT-01, AT-04, AT-10
  - refs: RestClient and MockRestServiceServer, OpenAI Responses API and Structured Outputs, Testing (@SpringBootTest, slices)
  - check: `cd wt/N3 && ./gradlew test` (the worktree of D4)

- [ ] N5 Deployment: multi-stage `Dockerfile` (`eclipse-temurin:21-jdk` → `./gradlew bootJar -x test`; `eclipse-temurin:21-jre`), `.dockerignore`, `compose.yaml` (top-level `name: cheotjaso`; services `backend` and `db`; `db` = `postgres:17` with the named volume `pgdata` and a healthcheck; `backend` depends on `db` healthy, sets `SPRING_PROFILES_ACTIVE=postgres`, `DB_URL`, `DB_USER`, `DB_PASSWORD` (from `POSTGRES_PASSWORD`), `AI_PROVIDER=openai`, passes `OPENAI_*`, `JWT_*` and `CORS_ALLOWED_ORIGINS` only through `env_file: .env` (no `${…:-default}` for them in `compose.yaml`, so the `application.yml` defaults apply when unset), publishes `${BE_PORT:-8080}:8080`, `restart: unless-stopped`), `.env.example` (`OPENAI_API_KEY`, `OPENAI_MODEL`, `OPENAI_REASONING_EFFORT`, `JWT_SECRET`, `JWT_EXPIRES_IN_SECONDS=604800`, `CORS_ALLOWED_ORIGINS`, `BE_PORT`, `POSTGRES_PASSWORD`; no `SPRING_PROFILES_ACTIVE`, no `DB_*`), a Deploy section in `README.md` and `README.ko.md` (home server steps, `docker compose up -d`, health check, update and backup commands), `POST /api/auth/guest` added to `docs/auth-contract.md`; optional keys in `.env.example` stay commented out so the `application.yml` defaults apply
  - owner: backend-implementer
  - after: N1
  - writes: `be/Dockerfile`, `be/.dockerignore`, `be/compose.yaml`, `be/.env.example`, `be/README.md`, `be/README.ko.md`, `be/docs/auth-contract.md`
  - scenarios: AT-10
  - refs: Externalized config and profiles, DataSource (PostgreSQL profile), Actuator health, Compose file
  - check: `cd wt/N5 && docker compose --env-file .env.example config -q && docker build -q -t cheotjaso-be:check .` (the worktree of D4)

### Wave 4: service and endpoints
- [ ] N4 Service and controller: `ApplicationService` (AI calls outside DB transactions; answers saved before the draft call; one shorten retry per `plan/specs/events.md`; ownership by `ownerEmail`; status rules of `plan/specs/state.md`; list order of `shared-values.md`), `ApplicationController` (the five `/api/applications` endpoints with `@ApiResponse` for every error status and `ProblemDetailSchema`), `ApplicationFlowTest` (MockMvc, fake AI: one test per endpoint asserting status and JSON field names, plus 400/401/404/502 cases and `answers: []`)
  - owner: backend-implementer
  - after: N2, N3
  - writes: `be/src/main/java/com/lapis0875/api/application/ApplicationService.java`, `be/src/main/java/com/lapis0875/api/application/ApplicationController.java`, `be/src/test/java/com/lapis0875/api/ApplicationFlowTest.java`
  - scenarios: AT-01, AT-02, AT-03, AT-04, AT-05, AT-06, AT-07, AT-08, AT-09
  - refs: REST controllers and validation, Transactions, springdoc annotations, Testing (@SpringBootTest, slices)
  - check: `cd be && ./gradlew test`

### Wave 5: final test gate
- [ ] G2 Final test gate: every scenario on the frozen candidate. A FAIL found before the feature freeze (17:09) goes to a fix wave on the same owner, then the failed scenarios run again; a failure of AT-01 or AT-04 only on the time (25.0 s or more, every other expected outcome met), or a 502 with `reason` `TIMEOUT`, is fixed by the latency change of `plan/specs/events.md`
  - owner: tester
  - after: N4, N5
  - writes: —
  - scenarios: all
  - gate: test

### Wave 6: review
- [ ] G3 Review gate: request, contracts, `be/` diff from 392d9db, scenario evidence
  - owner: reviewer
  - after: G2
  - writes: —
  - scenarios: —
  - gate: review

## Verification
- BE: `cd be && ./gradlew test`
- Compose: `cd be && docker compose --env-file .env.example config -q && docker build -q -t cheotjaso-be:check .`
- Smoke: AT-10 is the deployment smoke (the Compose stack from `docker compose up -d`); AT-01 and AT-04 are the robot's first two steps through the API
- Specs: the orchestrator recomputes each `plan/specs/` file's sha256 and compares it with `## Contracts` before the plan review hand-off, before approval and at every wave start; a difference during run is a contract change (user confirmation, `## Changes`, new hash, `be/docs/team/specs/` updated and pushed, FE teammate told)
- Wave close (no writer active), per work node on its branch: compare `git status --porcelain` with `writes`; run the node's `check`; for N1–N5 start `AI_PROVIDER=fake ./gradlew bootRun` in that checkout (the fake only to boot without a key), wait for `/actuator/health` `UP`, save `curl -s localhost:8080/v3/api-docs` to `plan/openapi.json`, stop it, and check the paths and DTO names of every Must done so far against `plan/specs/api.md`; commit `<type>(<ID>): <요약>`; merge `main` into the branch if it moved and re-run the check; merge into `main` with `--no-ff`; after the wave's last merge run `./gradlew test` on `main`, copy `plan/openapi.json` to `be/docs/team/openapi.json` (commit `chore(<ID>): openapi.json 갱신`), and push `main`
- Gates: the candidate is `be@<main short SHA>` with a clean tree; `be/.env` is prepared by the orchestrator before G2
- Team step outside the plan (not a scenario): once the FE teammate deploys, the team runs the robot's three steps of `plan/specs/screens.md` on the public URL on desktop and checks one 390 px screenshot

Results (filled during run):
- none yet

## Risks and open questions
- The FE lives outside this plan, so the end-to-end robot flow is checked only by the team step in `## Verification` — recommended: N0 runs first so FE-A can push the skeleton and FE-B/FE-C can build on MSW from minute 20; `be/docs/team/openapi.json` is pushed at every wave close and holds the `/api/applications` endpoints from N4's close on.
- `OPENAI_API_KEY` must be in `be/.env` before G2 (about 16:40) — recommended: the user writes it into `be/.env` themselves (the file is git-ignored); the orchestrator never reads or prints it.
- AI output varies between runs, so AT-01, AT-04 and AT-07 can fail on extraction details (limits, the `RESULT` question, the `120` sentence) — recommended: a failure goes to a fix wave on `OpenAiPrompts` (N3's owner) and the scenario is re-run; expected outcomes are not loosened.
- Wave 3 has two writers in one repository (`be/` and the worktree `wt/N3`), so neither compiles while writing (agentic-dev-team) — recommended: accept; compile errors come back at wave close as a fix on the same branch.
- The home server needs a public HTTPS URL for the robot; the user sets up the domain and reverse proxy (D9). Same-origin hosting (FE and `/api` behind one proxy) avoids CORS and proxy timeouts; otherwise set `CORS_ALLOWED_ORIGINS` to the FE origin.

## Plan review
Note: the `reviewer` agent declined the plan review (its contract requires a git diff target), so plan review rounds use a fresh read-only `architect` agent that did not write the plan.

- Round 1 — reviewer: architect (anthropic/claude-fable-5-2, effort high) — mode: independent — digest: e7025859896d — verdict: REVISE
  - F1 [B2] AT-01/AT-04 required < 25.0 s while N5 (after G1) assumed G1 could record ≥ 25 s, and the latency change did not reach the `bootRun` of G2 — status: fixed (G1 now records a latency-only FAIL that N5 fixes without a separate fix wave; N5 also writes the `application.yml` default; `be/.env` sets no `OPENAI_REASONING_EFFORT`)
  - Notes applied: timestamps truncated to seconds (`shared-values.md`); `max_output_tokens` 8192; `be/.env` ownership; common shell setup applies to AT-10; Jackson 2 import rule; AT-06 `< 1.0` s; AT-10 volume check with project `name: cheotjaso`; N3 check runs in `wt/N3`; duplicate-id index rule; `sourceLabel` trimming; FE handoff lists every FE-read spec; N0 asks the user to send the link; N5 also updates `README.ko.md` and `docs/auth-contract.md`
- Round 2 — reviewer: architect (anthropic/claude-fable-5-2, effort high) — mode: independent — digest: a8e9fa103074 — verdict: PASS
  - Non-blocking notes applied after round 2: AT-06 prints its time; a `TIMEOUT` 502 counts as a latency failure at G1; Compose passes `OPENAI_*`, `JWT_*`, `CORS_ALLOWED_ORIGINS` only through `env_file`; `POSTGRES_PASSWORD` is hex; duplicate-id order rule; N0 uses a branch per D4; the smoke line names AT-10

- Round 3 — reviewer: architect (anthropic/claude-fable-5-2, effort high) — mode: independent — digest: f73f8e1ab78e — verdict: PASS
  - Non-blocking notes kept for run: scenarios blocked by a latency FAIL of AT-01/AT-04 at G1 are recorded BLOCKED (`latency`) and run at G2; N5 leaves optional `.env.example` keys commented out so `application.yml` defaults apply; README tells the operator to create `.env` first

- Round 4 — reviewer: architect (anthropic/claude-fable-5-2, effort high) — mode: independent — digest: e40eacbb4070 — verdict: PASS
  - Scope: the approval-form changes (D5, D8, D9, D13, Won't, Risks, `screens.md` intro) and the three-developer split in `docs/fe-handoff.md`; handoff notes (enum alias fallback, `ORIGIN_LABEL`) applied to the handoff, which is outside the digest

## Changes
- C1 (2026-12-05 15:45, user: `제출 마감은 18시야. 우리 구현은 17:30까지 끝났야 해.`): B changed from 3 h to 2 h 08 min (end 17:30, freeze 17:09). To keep all four Musts, the DAG was compressed: N5 (deployment files) moved to wave 3 beside N2 and N3 in the worktree `wt/N5`, without `application.yml` and `OpenAiPrompts` (both written by wave-3 nodes); the skeleton gate G1 was dropped, so G2 runs every scenario right after N4 and N5 and FAILs before the freeze go to fix waves; the latency change of `plan/specs/events.md` became a G2 fix. No Must, contract field or expected outcome changed. If G2 still fails at 17:09, the remaining Must is cut only with the user's confirmation.
- C2 (2026-12-05 15:50, user: `현재 구현진도를 저장해. Antigravity로 구현해야 해.`, `구현 중단하라고. Antigravity에서 이어서 할거야.`): implementation stops in this session and continues in Google Antigravity. N1 was stopped and preserved unmerged on `feat/add-contract-records` @ f7ae571 (pushed); N1 is `[!]`. The team switch to `gemini-dev-team` is done by the Antigravity session; resume steps are in `plan/RESUME.md`.
