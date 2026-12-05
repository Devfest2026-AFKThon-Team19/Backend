# 첫자소 FE 핸드오프 (FE 3명)

FE 담당 3명이 함께 보는 문서다. BE는 팀장 혼자 로컬에서 AI 에이전트로 구현하고, 홈 서버에 Docker Compose로 배포한다. FE는 이 문서와 `specs/` 계약을 보고 BE와 독립적으로 만든다. **계약(`specs/`)이 이 문서보다 우선한다.**

## 1. 첫 20분
1. **FE-A**가 `Devfest2026-AFKThon-Team19/Frontend` 저장소(현재 비어 있음)에 boilerplate를 올린다.
   ```bash
   git clone https://github.com/Lapis0875/hackathon-fe-vite.git Frontend && cd Frontend
   git remote set-url origin https://github.com/Devfest2026-AFKThon-Team19/Frontend.git
   git branch -M main && git push -u origin main
   ```
2. **FE-A**가 골격을 `main`에 올린다(3절 "FE-A 먼저"). B와 C는 그동안 `specs/screens.md`, `specs/api.md`, `specs/seed.md`를 읽는다.
3. 세 사람 모두 `pnpm install`, `pnpm dev:mock`으로 MSW 목 위에서 개발을 시작한다.

## 2. 계약 파일 (Backend 저장소 `docs/team/`)
| 파일 | 내용 |
|---|---|
| `specs/screens.md` | 경로, 버튼 라벨, placeholder, 데모 경로(= 심사 로봇 3단계). **라벨과 placeholder 문구를 그대로 쓴다** |
| `specs/api.md` | 엔드포인트 6개, DTO 필드 전체 |
| `specs/seed.md` | 예시 공고와 메모, 응답 예시, MSW 규칙 |
| `specs/auth.md` | 게스트 토큰 발급, 401 처리 |
| `specs/errors.md` | 에러 본문과 화면 표시 방식 |
| `specs/shared-values.md` | D-day, 상태 라벨, enum 라벨, 글자 수 세는 법 |
| `specs/state.md` | 상태 전이 |
| `specs/validation.md` | 입력 검증 규칙(서버가 기준이라 FE는 미리 검증하지 않음) |
| `specs/events.md` | AI 대기 시간과 실패 동작 |
| `specs/erd.md` | 저장 데이터 구조(참고용) |
| `openapi.json` | BE `/v3/api-docs` 최신본. 웨이브가 끝날 때마다 갱신된다. `/api/applications` 엔드포인트는 BE 서비스 단계가 끝나는 약 16:40부터 들어간다 |

## 3. 3명 분할
파일 하나는 한 사람만 고친다. 다른 사람 파일을 바꿔야 하면 그 담당자에게 요청한다.

| 담당 | 화면·기능 | 소유 파일 | Must |
|---|---|---|---|
| **FE-A** 골격·API·시작 화면·배포 | 라우터, 공통 헤더(`지원 현황` 링크), API 계층(게스트 토큰, 401 재시도, 훅 5개), MSW 전체, 시작 화면 `/`, FE 배포와 로봇 리허설 | `src/routes.tsx`, `src/main.tsx`, `src/api/**`, `src/mocks/**`, `src/lib/labels.ts`, `src/lib/example.ts`, `src/components/AppHeader.tsx`, `src/pages/StartPage.tsx`, `openapi.json`, `vite.config.ts`, `.env*`, 배포 설정 | M1 시작 |
| **FE-B** 코칭 화면 | `/applications/:id`: 헤더(회사·직무·D-day·마감일), `자소서 문항`, `요구 역량과 내 경험`, `경험 카드`, `코칭 질문` 입력칸, `초안 보기` 버튼. 버튼 아래에 C의 `DraftSection`을 렌더링한다 | `src/pages/CoachingPage.tsx`, `src/features/coaching/**` | M1 결과, M2 요청 |
| **FE-C** 초안 예시·지원 현황 | `초안 예시` 섹션(수정 가능한 textarea, 글자 수 카운터, 출처 칩, ⚠, 빈칸, 코멘트), `/applications` 목록과 `제출 완료로 표시` | `src/features/drafts/**`, `src/lib/charCount.ts`(+테스트), `src/pages/ApplicationsPage.tsx`, `src/features/applications/**` | M2 결과, M3 |

### FE-A 먼저 (0:00–0:20, `main`에 push)
B와 C가 막히지 않도록 아래를 먼저 올린다. 처음에는 빈 컴포넌트와 손으로 쓴 타입이어도 된다.
- `src/routes.tsx`: `/` → `StartPage`, `/applications/:id` → `CoachingPage`, `/applications` → `ApplicationsPage`. 세 화면은 `ProtectedRoute` 밖에 둔다. `/login`, `/signup`은 남기되 어디에서도 링크하지 않는다.
- 빈 `CoachingPage.tsx`와 `ApplicationsPage.tsx`를 만들고 바로 B·C에게 넘긴다. 소유자는 B·C다.
- `src/api/types.ts`: `api.md`의 DTO 이름 그대로 타입 별칭을 둔다. `openapi.json`이 오기 전에는 손으로 쓰고, 온 뒤에는 `components['schemas'][...]` 재수출로 바꾼다. 이름이 같아서 B·C 코드는 바뀌지 않는다. 생성된 스키마에 별도 enum 타입이 없으면(`ApplicationStatus` 등) `ApplicationResponse['status']`처럼 필드 타입으로 별칭을 만든다.
- `src/api/applications.ts`: 아래 훅 시그니처를 고정한다(처음엔 MSW로 동작).
- `src/lib/labels.ts`: `shared-values.md`의 enum 라벨(`CATEGORY_LABEL`, `SOURCE_TYPE_LABEL`, `VERIFY_NOTE_LABEL`, `ORIGIN_LABEL`)
- `src/mocks/handlers.ts`: `seed.md` "MSW" 절의 동작 전부

### 팀 내부 계약 (이름 고정)
```ts
// src/api/applications.ts (FE-A)
useCreateApplication(): UseMutationResult<ApplicationResponse, ProblemDetail, ApplicationCreateRequest>
useApplication(id: number): UseQueryResult<ApplicationResponse, ProblemDetail>   // queryKey ['application', id]
useCreateDrafts(id: number): UseMutationResult<ApplicationResponse, ProblemDetail, DraftCreateRequest> // 성공 시 ['application', id] 캐시 갱신
useApplications(): UseQueryResult<ApplicationSummaryResponse[], ProblemDetail>   // queryKey ['applications']
useUpdateStatus(): UseMutationResult<ApplicationResponse, ProblemDetail, { id: number; status: ApplicationStatus }> // ['applications'] 무효화, ['application', id] 갱신

// src/features/drafts/DraftSection.tsx (FE-C), FE-B가 `초안 보기` 버튼 아래에 렌더링
export function DraftSection(props: { questions: QuestionResponse[]; drafts: DraftResponse[] }): JSX.Element | null  // drafts가 []이면 null

// src/lib/charCount.ts (FE-C), shared-values.md 알고리즘
export function countWithSpaces(text: string): number
export function countWithoutSpaces(text: string): number
```

## 4. API 연결 규칙 (FE-A 구현, B·C는 훅만 사용)
- **인증:** 토큰이 없으면 `POST /api/auth/guest`를 호출해 `localStorage["accessToken"]`에 저장한다. 401을 받으면 토큰을 지우고 게스트 토큰을 다시 발급해 한 번 재시도한다. boilerplate `client.ts`의 `/login` 이동은 지운다.
- **타입 생성:** `docs/team/openapi.json`을 FE 루트 `openapi.json`으로 복사하고 `pnpm gen:api:local`을 실행한다. `src/api/schema.d.ts`는 직접 고치지 않는다.
- **null:** null일 수 있는 필드는 생성된 타입에서 `field?:`로 나오지만 실제 값은 `null`이다. 둘 다 "없음"으로 처리한다.
- **AI 대기:** `POST /api/applications`와 `.../drafts`는 최대 25초 걸린다. 진행 문구(`screens.md`)를 띄우고 버튼을 비활성화한다. 요청 타임아웃은 60초 이상으로 둔다.
- **에러:** `problemMessage()`로 표시한다. 502는 `detail`을 버튼 아래에 보여 준다.

## 5. 실제 BE로 붙이기
- **로컬, 키 없이:** Backend 저장소를 clone하고(Java 21 필요) `AI_PROVIDER=fake ./gradlew bootRun`을 실행한다. FE는 `pnpm dev`(`/api` → 8080 프록시)로 띄운다. fake는 결정적 가짜 AI라 화면 연결 확인에만 쓴다.
- **배포된 BE:** 팀장이 홈 서버에 올린 뒤 URL을 공유한다(약 16:45). 실제 AI 결과는 이때 확인한다.

## 6. 심사 로봇 규칙 (어기면 A 점수 손실)
- 모든 `input`과 `textarea`에 placeholder를 넣는다. 로봇은 label을 읽지 못한다.
- 누르는 요소는 `button`과 `a`만 쓴다. `div` onClick, `select`, contenteditable, 새 탭, 팝업, 파일 업로드는 쓰지 않는다.
- 핵심 버튼을 DOM 앞쪽에 둔다(인터랙티브 요소 앞 60개만 보인다). 시작 화면에서는 `예시로 체험하기`가 헤더 링크 바로 다음이다.
- 결과는 누른 버튼 아래나 새 화면 위쪽에 나온다. 로봇은 아래로만 스크롤한다.
- 390px 폭에서 레이아웃이 깨지지 않아야 하고, 콘솔 에러는 0개.
- 더미 문구(lorem 등)를 쓰지 않는다. 예시 데이터에는 `[예시]` 표시가 이미 있다.

## 7. 일정 (오늘 15:22 시작, 구현 마감 17:30, 제출 마감 18:00)
| 시각 | FE-A | FE-B | FE-C |
|---|---|---|---|
| 15:30–15:50 | 저장소, 골격, 훅·타입·라벨 시그니처 push | 계약 읽기 | 계약 읽기 |
| 15:50–16:40 | MSW 전체, `StartPage`, 게스트 토큰·401 처리 | 코칭 화면 (MSW) | `DraftSection`, `charCount`, 지원 현황 (MSW) |
| 16:40–17:00 | `openapi.json`으로 타입 생성, fake BE 또는 배포 BE 연동 | 실제 API 연동 확인 | 실제 API 연동 확인 |
| 17:00–17:09 | FE 배포 | 버그 수정 | 버그 수정 |
| 17:09 | 기능 동결: 새 기능 금지 | | |
| 17:09–17:30 | 로봇 3단계 리허설, 390px 캡처 | 버그 수정 | 버그 수정 |
| 17:30–18:00 | 발표 대본 최종본, 제출 | 기획서 `【】` 칸 채우기 지원 | 기획서 `【】` 칸 채우기 |

## 8. 브랜치와 병합
- 각자 `feat/<이름>` 브랜치에서 작업하고 PR로 `main`에 병합한다. 병합 전에 `pnpm typecheck && pnpm lint && pnpm test && pnpm build`를 통과시킨다.
- 소유 파일이 겹치지 않으므로 충돌은 `src/routes.tsx` 정도다. 이 파일은 FE-A만 고친다.

## 9. 배포 (FE-A)
**권장: 같은 도메인.** 홈 서버 리버스 프록시에서 FE 정적 파일(`pnpm build`의 `dist/`)과 `/api/*` → BE를 한 도메인으로 묶는다. 이렇게 하면 CORS가 필요 없고 긴 요청이 끊기지 않는다.

**다른 도메인(예: Vercel):**
1. `src/api/client.ts`의 `baseUrl: window.location.origin`을 `import.meta.env.VITE_API_BASE_URL ?? window.location.origin`으로 바꾸고, `VITE_API_BASE_URL`에 BE 공개 URL을 넣는다.
2. BE `.env`의 `CORS_ALLOWED_ORIGINS`에 FE origin을 넣어 달라고 팀장에게 요청한다.
3. Vercel rewrite는 25초 요청이 끊길 수 있어 쓰지 않는다.

**배포 뒤 확인:** 공개 URL에서 `specs/screens.md` 데모 경로 3단계를 따라 하고, 390px 화면을 캡처한다.

## 10. 계약 변경
필드나 라벨이 계약과 다르게 필요하면 직접 바꾸지 말고 팀장(BE)에게 요청한다. 계약 변경은 `docs/team/specs/`와 BE에 함께 반영한다.
