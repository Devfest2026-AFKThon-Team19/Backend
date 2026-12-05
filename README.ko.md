# hackathon-be-spring

[English](README.md) | **한국어**

해커톤용 Spring Boot REST API 보일러플레이트. 클론 직후 회원가입·로그인·내 정보 조회가 동작하므로 팀은 인증이 아니라 기능부터 만들 수 있습니다.

짝이 되는 프론트엔드: [hackathon-fe-vite](https://github.com/Lapis0875/hackathon-fe-vite). 두 저장소는 하나의 API 계약 [`docs/auth-contract.md`](docs/auth-contract.md)를 공유합니다.

## 포함된 것

| 영역 | 선택 |
| --- | --- |
| 런타임 | Spring Boot 4.1, Java 21, Gradle(Kotlin DSL), 패키지 `com.lapis0875.api` |
| 인증 | Spring Security(stateless), jjwt 기반 JWT HS256, `PasswordEncoder`를 통한 BCrypt |
| 데이터 | Spring Data JPA. 기본은 H2 인메모리, `postgres` 프로파일로 PostgreSQL |
| API 문서 | springdoc OpenAPI: `/v3/api-docs`, `/swagger-ui.html` (프론트엔드가 여기서 TypeScript 타입을 생성) |
| 에러 | 모든 4xx/5xx는 RFC 9457 `application/problem+json`. 검증 400은 `errors[{field,message}]` 추가 |
| 테스트 | 인증 계약 전체를 도는 `@SpringBootTest` + MockMvc 플로우 테스트 1개 |

의도적으로 뺀 것: 리프레시 토큰, 권한(roles), 이메일 인증, CI, Lombok.

## 실행

Java 21 필요. Gradle은 래퍼로 포함.

```bash
./gradlew bootRun   # http://localhost:8080 (H2 인메모리, 재시작 시 데이터 초기화)
./gradlew test      # src/test/java/com/lapis0875/api/AuthFlowTest.java
```

빠른 확인:

```bash
curl -s -X POST localhost:8080/api/auth/signup -H 'Content-Type: application/json' -d '{"email":"a@b.com","password":"secret123"}'
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"email":"a@b.com","password":"secret123"}' | sed 's/.*"accessToken":"\([^"]*\)".*/\1/')
curl -s localhost:8080/api/me -H "Authorization: Bearer $TOKEN"
```

로컬 PostgreSQL 직접 실행(Docker 미사용):

```bash
cp .env.example .env          # OPENAI_API_KEY, JWT_SECRET 값 입력
set -a; source .env; set +a
SPRING_PROFILES_ACTIVE=postgres DB_URL=jdbc:postgresql://localhost:5432/cheotjaso DB_USER=cheotjaso DB_PASSWORD="$POSTGRES_PASSWORD" ./gradlew bootRun
```

## 배포

Docker Compose(`compose.yaml`, 프로젝트 이름 `cheotjaso`)로 Spring Boot 백엔드(`backend`)와 PostgreSQL 17(`db`, 영속 볼륨 `cheotjaso_pgdata`)을 함께 실행합니다.

### 홈서버 배포 절차 (예: Proxmox VE VM/LXC)

1. 서버에 Docker Engine과 Docker Compose v2를 설치하고 이 저장소를 클론합니다.
2. Docker Compose를 실행하기 전에 **먼저 `.env.example`을 복사해 `.env`를 생성**합니다.

   ```bash
   cp .env.example .env
   ```

   `.env` 파일을 열어 필수 값을 채웁니다.
   - `OPENAI_API_KEY`: OpenAI Responses API 키
   - `JWT_SECRET`: 32바이트 이상 랜덤 시크릿 (예: `openssl rand -base64 48`)
   - `POSTGRES_PASSWORD`: PostgreSQL 비밀번호 (예: `openssl rand -hex 16`)
   - `JWT_EXPIRES_IN_SECONDS=604800`: `.env.example`에 7일로 기본 설정됨

   선택 항목(`OPENAI_MODEL`, `OPENAI_REASONING_EFFORT`, `CORS_ALLOWED_ORIGINS`, `BE_PORT`)은 `application.yml`·`compose.yaml` 기본값을 그대로 쓸 경우 주석 처리 상태를 유지합니다. `SPRING_PROFILES_ACTIVE=postgres`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, `AI_PROVIDER=openai`는 `compose.yaml`이 자동으로 주입합니다.

   도메인·HTTPS·리버스 프록시는 호스트에서 구성합니다. 프론트엔드와 `/api`를 같은 오리진 리버스 프록시 뒤에 두면 `CORS_ALLOWED_ORIGINS`는 설정하지 않아도 되며, 분리된 오리진이면 `.env`에 프론트엔드 오리진을 지정합니다.

3. **스택 시작**:

   ```bash
   docker compose up -d --build   # 최초 실행 또는 코드 변경 반영 시
   # 코드 변경 없이 재기동할 때:
   docker compose up -d
   ```

4. **헬스 체크**:

   ```bash
   docker compose ps
   curl -s http://localhost:8080/actuator/health
   # 정상 응답: {"status":"UP"}
   ```

### 업데이트

```bash
git pull origin main
docker compose up -d --build
curl -s http://localhost:8080/actuator/health
```

`docker compose down`은 네임드 볼륨 `cheotjaso_pgdata`를 보존합니다. DB 데이터를 삭제하려는 의도가 아니면 `-v` 옵션을 붙이지 마세요.

### PostgreSQL 백업 및 복구

SQL 덤프 백업:

```bash
docker compose exec -T db pg_dump -U cheotjaso -d cheotjaso > backup-$(date +%Y%m%d-%H%M%S).sql
```

SQL 덤프 복구:

```bash
cat backup-YYYYMMDD-HHMMSS.sql | docker compose exec -T db psql -U cheotjaso -d cheotjaso
```

## 엔드포인트

| Method | Path | 인증 | 응답 |
| --- | --- | --- | --- |
| POST | `/api/auth/guest` | 공개 | 201 `{accessToken,tokenType,expiresIn}` |
| POST | `/api/auth/signup` | 공개 | 201 `{id,email}` · 400 · 409 |
| POST | `/api/auth/login` | 공개 | 200 `{accessToken,tokenType,expiresIn}` · 401 |
| GET | `/api/me` | Bearer | 200 `{id,email}` · 401 |
| GET | `/v3/api-docs`, `/swagger-ui.html`, `/actuator/health` | 공개 | |

그 외 모든 경로는 `Authorization: Bearer <jwt>` 필수. CORS는 `http://localhost:5173`(Vite 개발 서버) 허용.

## 환경 변수

| 변수 | 기본값 | 설명 |
| --- | --- | --- |
| `OPENAI_API_KEY` | 비어 있음 (`openai` 시 필수) | `.env`로 `backend`에 전달. `AI_PROVIDER=openai`일 때 비어 있으면 기동 실패 |
| `OPENAI_MODEL` | `gpt-6-luna` | `.env` 선택 오버라이드 |
| `OPENAI_REASONING_EFFORT` | `low` | `.env` 선택 오버라이드 (`none`, `low`, `medium`, `high`, `xhigh`, `max`) |
| `JWT_SECRET` | `application.yml`의 DEV ONLY 값 | 32바이트 이상. 배포 전 `.env`에서 반드시 교체 |
| `JWT_EXPIRES_IN_SECONDS` | `86400` (`.env.example`은 `604800`) | 토큰 만료(초) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | 선택. 쉼표 구분 오리진 패턴 (예: `https://*.vercel.app`) |
| `POSTGRES_PASSWORD` | Compose 실행 시 필수 | `compose.yaml`이 `db`와 `backend`(`DB_PASSWORD`)에 함께 주입 |
| `BE_PORT` | `8080` | 선택. `compose.yaml`에서 컨테이너 `8080`에 매핑할 호스트 포트 |
| `SPRING_PROFILES_ACTIVE` / `DB_URL` / `DB_USER` / `DB_PASSWORD` / `AI_PROVIDER` | `compose.yaml`에서 지정 | Docker Compose가 `postgres`·`openai`로 자동 설정. `.env`에 넣지 않음 |

## 프로젝트 구성

```
src/main/java/com/lapis0875/api/
├── ApiApplication.java
├── auth/      AuthController, AuthService, SignupRequest, LoginRequest, TokenResponse, UserResponse
├── user/      User(엔티티: id, email, passwordHash), UserRepository, MeController
├── security/  SecurityConfig, JwtProvider, JwtAuthFilter, AuthenticatedUser
└── common/    GlobalExceptionHandler, EmailAlreadyRegisteredException, OpenApiConfig, ProblemDetailSchema
src/main/resources/application.yml   default(H2)·postgres 프로파일
src/test/java/com/lapis0875/api/AuthFlowTest.java
docs/auth-contract.md                FE/BE 공유 계약
```

## 참조 팩

`docs/refs/`에 Context7에서 받아 둔 공식 문서 스냅샷이 있습니다. 구성은 다음과 같습니다.

- **핵심 스택**: Spring Boot 4.1, Spring Framework 7, Spring Security 7, Spring Data JPA, Hibernate 7, springdoc, jjwt, HikariCP, JUnit, Gradle
- **관계형 DB**: PostgreSQL(타입, 인덱스, upsert/COPY, pgjdbc), MySQL, MariaDB, SQL Server, Oracle, H2, Spring Data JDBC, Flyway, Liquibase, jOOQ, MyBatis, Querydsl, Testcontainers
- **파일·이미지 데이터**: multipart 업로드, 스트리밍 다운로드, AWS S3 SDK v2(presign, Transfer Manager), Spring Cloud AWS, MinIO, Apache Tika, Thumbnailator, TwelveMonkeys ImageIO, Hibernate LOB
- **CSV·스프레드시트**: Commons CSV, OpenCSV, FastCSV, Spring Batch CSV 적재, Apache POI

[`docs/refs/INDEX.md`](docs/refs/INDEX.md)에서 시작하세요. 주제별 문서 버전, 프로젝트 버전(또는 "아직 의존성 아님"), 고정된 Context7 ID가 정리되어 있습니다. "아직 의존성 아님" 항목은 기능에 필요할 때 추가할 수 있는 선택지입니다.

갱신·추가: `docs/refs/manifest.json`을 수정한 뒤 `node scripts/fetch-refs.mjs` 실행(`--force` 재수집, `--only <text>` 필터). Node 22.13 이상과 `npx ctx7 login`(또는 `CONTEXT7_API_KEY`)이 필요하고, 항목 하나당 Context7 API 호출 1회를 씁니다. 앱 실행에는 Node가 필요 없습니다.

## 확장하기

새 도메인 추가(예: `post`):

1. `post/Post.java` — `@Entity`. `user/User.java` 형태를 따라 작성.
2. `post/PostRepository.java` — `extends JpaRepository<Post, Long>`.
3. `post/PostController.java` — `@RestController @RequestMapping("/api/posts")`. 요청/응답은 `…Request` / `…Response`로 끝나는 record로 (이 이름이 프론트엔드 생성 타입 이름이 됩니다).
   로그인 사용자는 `@AuthenticationPrincipal AuthenticatedUser me` 파라미터로 받습니다(`user/MeController.java` 참고).
4. 공개 경로가 필요하면 `security/SecurityConfig.java`의 `PUBLIC_PATHS`에 추가.
5. 새 에러는 `common/`에 예외 클래스 추가 후 `GlobalExceptionHandler`에 `@ExceptionHandler` 한 개 추가.
6. 테이블은 H2·Postgres 모두 Hibernate가 자동 생성(`ddl-auto`)하므로 해커톤 중 마이그레이션 불필요.

패키지 이름 변경: `com.lapis0875.api`를 전체 찾아바꾸기 한 뒤 `src/main/java/com/lapis0875/api` 디렉터리를 옮기면 됩니다.

## 라이선스

MIT
