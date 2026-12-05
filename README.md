# hackathon-be-spring

**English** | [한국어](README.ko.md)

Spring Boot REST API boilerplate for hackathons. Signup, login, and "who am I" work the moment you clone it, so the team starts on features, not on auth.

Companion frontend: [hackathon-fe-vite](https://github.com/Lapis0875/hackathon-fe-vite). The two share one API contract: [`docs/auth-contract.md`](docs/auth-contract.md).

## What's included

| Area | Choice |
| --- | --- |
| Runtime | Spring Boot 4.1, Java 21, Gradle (Kotlin DSL), package `com.lapis0875.api` |
| Auth | Spring Security (stateless), JWT HS256 via jjwt, BCrypt through `PasswordEncoder` |
| Data | Spring Data JPA; H2 in-memory by default, `postgres` profile for PostgreSQL |
| API docs | springdoc OpenAPI: `/v3/api-docs`, `/swagger-ui.html` (the frontend generates its TypeScript types from this) |
| Errors | RFC 9457 `application/problem+json` for every 4xx/5xx; validation 400 adds `errors[{field,message}]` |
| Tests | One `@SpringBootTest` + MockMvc flow test covering the whole auth contract |

Deliberately left out: refresh tokens, roles, email verification, CI, Lombok.

## Run

Requires Java 21. Gradle comes with the wrapper.

```bash
./gradlew bootRun   # http://localhost:8080 (H2 in-memory; data resets on restart)
./gradlew test      # src/test/java/com/lapis0875/api/AuthFlowTest.java
```

Quick check:

```bash
curl -s -X POST localhost:8080/api/auth/signup -H 'Content-Type: application/json' -d '{"email":"a@b.com","password":"secret123"}'
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' -d '{"email":"a@b.com","password":"secret123"}' | sed 's/.*"accessToken":"\([^"]*\)".*/\1/')
curl -s localhost:8080/api/me -H "Authorization: Bearer $TOKEN"
```

With local PostgreSQL (without Docker):

```bash
cp .env.example .env          # fill in OPENAI_API_KEY and JWT_SECRET
set -a; source .env; set +a
SPRING_PROFILES_ACTIVE=postgres DB_URL=jdbc:postgresql://localhost:5432/cheotjaso DB_USER=cheotjaso DB_PASSWORD="$POSTGRES_PASSWORD" ./gradlew bootRun
```

## Deploy

Docker Compose (`compose.yaml`, project name `cheotjaso`) runs the Spring Boot backend (`backend`) and PostgreSQL 17 (`db`) together with persistent storage (`cheotjaso_pgdata`).

### Home server steps (e.g., Proxmox VE VM/LXC)

1. Install Docker Engine and Docker Compose v2 on the server, then clone this repository.
2. **Create `.env` from `.env.example` first** before running Docker Compose:

   ```bash
   cp .env.example .env
   ```

   Edit `.env` and set the required values:
   - `OPENAI_API_KEY`: OpenAI API key for the Responses API.
   - `JWT_SECRET`: random secret of at least 32 bytes (e.g., `openssl rand -base64 48`).
   - `POSTGRES_PASSWORD`: strong password for PostgreSQL (e.g., `openssl rand -hex 16`).
   - `JWT_EXPIRES_IN_SECONDS=604800`: already set to 7 days in `.env.example`.

   Leave optional keys (`OPENAI_MODEL`, `OPENAI_REASONING_EFFORT`, `CORS_ALLOWED_ORIGINS`, `BE_PORT`) commented out unless you need to override the `application.yml` / Compose defaults. `compose.yaml` automatically configures `SPRING_PROFILES_ACTIVE=postgres`, `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `AI_PROVIDER=openai`.

   Domain, HTTPS, and reverse proxy are configured on the host. If the frontend and `/api` are served behind the same origin reverse proxy, `CORS_ALLOWED_ORIGINS` is not needed; otherwise uncomment and set it to the frontend origin(s).

3. **Start the stack**:

   ```bash
   docker compose up -d --build   # first run or after code updates
   # subsequent restarts without code changes:
   docker compose up -d
   ```

4. **Check health**:

   ```bash
   docker compose ps
   curl -s http://localhost:8080/actuator/health
   # Expected: {"status":"UP"}
   ```

### Update

```bash
git pull origin main
docker compose up -d --build
curl -s http://localhost:8080/actuator/health
```

`docker compose down` keeps the named volume `cheotjaso_pgdata`. Do not pass `-v` unless you intentionally want to delete the database data.

### Backup & restore (PostgreSQL)

Create a SQL dump:

```bash
docker compose exec -T db pg_dump -U cheotjaso -d cheotjaso > backup-$(date +%Y%m%d-%H%M%S).sql
```

Restore from a SQL dump:

```bash
cat backup-YYYYMMDD-HHMMSS.sql | docker compose exec -T db psql -U cheotjaso -d cheotjaso
```

## Endpoints

| Method | Path | Auth | Responses |
| --- | --- | --- | --- |
| POST | `/api/auth/guest` | public | 201 `{accessToken,tokenType,expiresIn}` |
| POST | `/api/auth/signup` | public | 201 `{id,email}` · 400 · 409 |
| POST | `/api/auth/login` | public | 200 `{accessToken,tokenType,expiresIn}` · 401 |
| GET | `/api/me` | Bearer | 200 `{id,email}` · 401 |
| GET | `/v3/api-docs`, `/swagger-ui.html`, `/actuator/health` | public | |

Every other path requires `Authorization: Bearer <jwt>`. CORS allows `http://localhost:5173` (the Vite dev server).

## Environment variables

| Variable | Default | Notes |
| --- | --- | --- |
| `OPENAI_API_KEY` | empty (required for `openai`) | Passed to `backend` via `.env`; startup fails if empty when `AI_PROVIDER=openai` |
| `OPENAI_MODEL` | `gpt-6-luna` | Optional override in `.env` |
| `OPENAI_REASONING_EFFORT` | `low` | Optional override in `.env` (`none`, `low`, `medium`, `high`, `xhigh`, `max`) |
| `JWT_SECRET` | DEV ONLY value in `application.yml` | ≥ 32 bytes. Replace in `.env` before any deployment |
| `JWT_EXPIRES_IN_SECONDS` | `86400` (`604800` in `.env.example`) | Token lifetime in seconds |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Optional comma-separated origin patterns (e.g., `https://*.vercel.app`) |
| `POSTGRES_PASSWORD` | required in Compose | Used by `compose.yaml` for both `db` and `backend` (`DB_PASSWORD`) |
| `BE_PORT` | `8080` | Optional host port mapped to container port `8080` in `compose.yaml` |
| `SPRING_PROFILES_ACTIVE` / `DB_URL` / `DB_USER` / `DB_PASSWORD` / `AI_PROVIDER` | set by `compose.yaml` | Set automatically for Docker Compose (`postgres` + `openai`); omit from `.env` |

## Project layout

```
src/main/java/com/lapis0875/api/
├── ApiApplication.java
├── auth/      AuthController, AuthService, SignupRequest, LoginRequest, TokenResponse, UserResponse
├── user/      User (entity: id, email, passwordHash), UserRepository, MeController
├── security/  SecurityConfig, JwtProvider, JwtAuthFilter, AuthenticatedUser
└── common/    GlobalExceptionHandler, EmailAlreadyRegisteredException, OpenApiConfig, ProblemDetailSchema
src/main/resources/application.yml   default (H2) and postgres profiles
src/test/java/com/lapis0875/api/AuthFlowTest.java
docs/auth-contract.md                shared FE/BE contract
```

## Reference pack

`docs/refs/` holds Context7 snapshots of the official docs, grouped as:

- **Core stack**: Spring Boot 4.1, Spring Framework 7, Spring Security 7, Spring Data JPA, Hibernate 7, springdoc, jjwt, HikariCP, JUnit, Gradle
- **Relational databases**: PostgreSQL (types, indexes, upsert/COPY, pgjdbc), MySQL, MariaDB, SQL Server, Oracle, H2, Spring Data JDBC, Flyway, Liquibase, jOOQ, MyBatis, Querydsl, Testcontainers
- **File and image data**: multipart upload, streaming downloads, AWS S3 SDK v2 (presign, Transfer Manager), Spring Cloud AWS, MinIO, Apache Tika, Thumbnailator, TwelveMonkeys ImageIO, Hibernate LOBs
- **CSV and spreadsheets**: Commons CSV, OpenCSV, FastCSV, Spring Batch CSV import, Apache POI

Start from [`docs/refs/INDEX.md`](docs/refs/INDEX.md): each topic lists its docs version, the project version (or "not a dependency yet"), and the pinned Context7 ID. Entries marked "not a dependency yet" document options you can add when a feature needs them.

Refresh or extend: edit `docs/refs/manifest.json`, then run `node scripts/fetch-refs.mjs` (`--force` to refetch, `--only <text>` to filter). Requires Node ≥ 22.13 and `npx ctx7 login` (or `CONTEXT7_API_KEY`); each entry costs one Context7 API call. The app itself does not need Node.

## Extending

Add a domain (example: `post`):

1. `post/Post.java` — `@Entity`; copy the shape of `user/User.java`.
2. `post/PostRepository.java` — `extends JpaRepository<Post, Long>`.
3. `post/PostController.java` — `@RestController @RequestMapping("/api/posts")`; request/response types as records named `…Request` / `…Response` (those names become the frontend's generated types).
   The current user arrives as `@AuthenticationPrincipal AuthenticatedUser me` (see `user/MeController.java`).
4. Public route? Add it to `PUBLIC_PATHS` in `security/SecurityConfig.java`.
5. New error? Add an exception under `common/` and one `@ExceptionHandler` in `GlobalExceptionHandler`.
6. Tables are created by Hibernate (`ddl-auto`) on both H2 and Postgres; no migrations needed during a hackathon.

Rename the package: find-and-replace `com.lapis0875.api`, then move `src/main/java/com/lapis0875/api`.

## License

MIT
