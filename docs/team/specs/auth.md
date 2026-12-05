# 인증·권한 규칙

Readers: BE, FE.

Authentication is the boilerplate's JWT (HS256, claims `sub` = user id, `email`). The FE keeps the token in `localStorage["accessToken"]` and sends `Authorization: Bearer <jwt>`. No roles, no refresh token.

## Guest start (M1)
- `POST /api/auth/guest`, public, no body. `AuthService.guest()` saves `new User("guest-" + UUID.randomUUID() + "@guest.local", passwordEncoder.encode(UUID.randomUUID().toString()))` and returns 201 `TokenResponse.bearer(jwtProvider.issue(user), jwtProvider.expiresInSeconds())`. The random password hash means a guest can never log in with a password.
- `SecurityConfig`: add `"/api/auth/guest"` to the existing `requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login")` line.
- Token lifetime: the yml default stays 86400 (the boilerplate's `AuthFlowTest` asserts it); the deployment sets `JWT_EXPIRES_IN_SECONDS=604800`.
- `User`, `JwtProvider`, `TokenResponse` are not changed.

## FE behavior
- No token in `localStorage`: call `POST /api/auth/guest` and store `accessToken` before the first `/api/applications` call.
- Any 401: clear the token, issue a new guest token, retry the request once; a second 401 shows `problemMessage()`. This replaces the boilerplate's redirect to `/login` for the screens of `screens.md`; those screens are not behind `ProtectedRoute`.

## Rules per endpoint
| Endpoint | Caller | Rows it reads or changes | Another user's row |
| --- | --- | --- | --- |
| `POST /api/auth/guest` | anyone | creates one `User` | — |
| `POST /api/auth/signup`, `POST /api/auth/login`, `GET /api/me` | unchanged | unchanged | — |
| `POST /api/applications` | logged in (guest or signed-up) | a new `Application` whose `ownerEmail` is the caller's email | — |
| `GET /api/applications/{id}` | logged in | the caller's application `id` | 404, the same body as a missing id; nothing revealed |
| `POST /api/applications/{id}/drafts` | logged in | the caller's application | 404; nothing changes |
| `GET /api/applications` | logged in | the caller's applications only | never listed |
| `PATCH /api/applications/{id}/status` | logged in | the caller's application | 404; nothing changes |

- The BE takes the caller from `@AuthenticationPrincipal AuthenticatedUser` and compares `ownerEmail == principal.email()`; never from a request field.

## CORS
`app.cors.allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173}` (comma-separated) is injected into `SecurityConfig` and set with `setAllowedOriginPatterns(...)`, so patterns such as `https://*.vercel.app` work. Methods and headers stay as in the boilerplate. A same-origin deployment (FE and `/api` behind one reverse proxy) needs no CORS entry.
