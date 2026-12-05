# 화면 명세

Readers: FE (builds it), BE (demo path). The FE is built by three teammates (slices in `docs/fe-handoff.md`) in `Devfest2026-AFKThon-Team19/Frontend` from `hackathon-fe-vite`; this file is binding for labels and routes, layout is the FE's call.

The judging robot reads only `placeholder` of inputs, clicks only `a` and `button` (or `[role=button]`), sees the first 60 interactive elements, scrolls only down, cannot use `select`, contenteditable, new tabs, popups or file uploads. Every rule below follows from that.

## Screens and endpoints
| Screen | Route | Auth | Endpoints | Must |
| --- | --- | --- | --- | --- |
| 시작 | `/` | guest token issued on demand (`auth.md`) | `POST /api/auth/guest`, `POST /api/applications` | M1 |
| 코칭 | `/applications/:id` | same | `GET /api/applications/{id}` (M1), `POST /api/applications/{id}/drafts` (M2) | M1, M2 |
| 지원 현황 | `/applications` | same | `GET /api/applications`, `PATCH /api/applications/{id}/status` | M3 |
| Signup, Login (existing) | `/signup`, `/login` | public | existing | — (kept, not linked) |

## Elements the scenarios and the robot name
| Screen | Element | Label or placeholder | Behavior | Must |
| --- | --- | --- | --- | --- |
| all | link (top) | `지원 현황` | goes to `/applications` | M3 |
| 시작 | button (first in the page body) | `예시로 체험하기` | fills both textareas with the example texts of `seed.md`, then does what `분석하기` does | M1 |
| 시작 | textarea | placeholder `채용 공고 전문을 붙여넣으세요` | sent as `postingText` | M1 |
| 시작 | textarea | placeholder `경험 메모를 붙여넣으세요 (이력서·포트폴리오 내용, 정리 안 해도 괜찮아요)` | sent as `memoText` | M1 |
| 시작 | text input | placeholder `마감일 (선택, 예: 2026-12-19)` | sent as `deadline` only when not empty; not validated in the browser | M1 |
| 시작 | button | `분석하기` | gets a guest token if none, `POST /api/applications`; while waiting shows `공고와 경험을 분석하고 있어요 (최대 30초)` and disables both buttons; on 201 goes to `/applications/{id}`; on error shows `problemMessage()` under the button | M1 |
| 코칭 | header | company · position (`회사명 미정` when null), `ddayLabel`, deadline as `2026년 12월 19일` | | M1 |
| 코칭 | section `자소서 문항` | each question's `text`, then `500자 이내 (공백 포함)` / `(공백 제외)` / `글자 수 제한 없음`; `기본 문항` badge for `origin` `DEFAULT` | | M1 |
| 코칭 | section `요구 역량과 내 경험` | each requirement with `필수`/`우대` and the titles of `matchedCardIds`, or `연결된 경험 없음` | | M1 |
| 코칭 | section `경험 카드` | per card: title, then `상황`, `역할`, `행동`, `결과` with the value or `비어 있음 · 아래 질문에 답해 주세요` | | M1 |
| 코칭 | section `코칭 질문`, one textarea per coaching question, in response order | placeholder `{fieldLabel}: {question}` (e.g. `결과: 캠퍼스마켓 경험에서 결과을(를) 구체적으로 알려 주세요.`); value = stored `answer` | | M1, M2 |
| 코칭 | button (right after the last coaching textarea) | `초안 보기` | `POST .../drafts` with one `answers[]` entry per non-empty textarea; waiting text `초안 예시를 만들고 있어요 (최대 30초)`; on 200 renders the section below; on error `problemMessage()` under the button | M2 |
| 코칭 | section `초안 예시` (below the button) | note `초안은 예시예요. 내 경험과 말로 고쳐 쓰세요.`; per draft: question text, textarea (placeholder `초안 예시`) holding `text`, counter `482/500자 (공백 포함)` recomputed on edit (`shared-values.md`), red when over; sentence list with chips `경험 카드: {sourceLabel}` / `내 답변` / `출처 없음` and `⚠ 출처에 없는 숫자` when `verifyNote` is `NUMBER_NOT_IN_SOURCE`; `채울 빈칸: …` from `blanks`; `coachingComments` as a list | | M2 |
| 지원 현황 | list row | link with company · position (to `/applications/{id}`), `ddayLabel`, `statusLabel` | in response order | M3 |
| 지원 현황 | button per row | `제출 완료로 표시` | `PATCH .../status` `{"status":"SUBMITTED"}`; hidden when already `SUBMITTED`; the row updates without a reload | M3 |
| 지원 현황 | empty state | `아직 분석한 공고가 없어요` and link `공고 분석하러 가기` (to `/`) | | M3 |

- Layout must not break at 390 px width (the robot takes one mobile screenshot); single column on mobile.
- No `console.error` during the demo path; no dummy or lorem text anywhere. Example data is labeled `[예시]` inside its own text (`seed.md`).

## Demo path (also the robot's three steps)
1. Open `/`, click `예시로 체험하기`. Within 30 s `/applications/{id}` shows `D-n` (n = days to 2026-12-19, KST), two questions with `500자 이내 (공백 포함)` and `700자 이내 (공백 포함)`, requirements with matched cards, and coaching questions. (M1)
2. In the first textarea whose placeholder starts with `결과:`, type `출시 후 한 달 동안 가입자 120명`; click `초안 보기`. Within 30 s the `초안 예시` section shows one draft per question with counters, source chips, and a sentence containing `120`. (M2)
3. Click `지원 현황`. The application is listed with its `D-n` and `초안 완료`. (M3)

Robot submission text (team fills the URL): the three steps above, verbatim, without the M tags.
