# ERD

Readers: BE (the schema), FE (what the data is). Field list only. Tables are created by Hibernate: `create-drop` on H2 (default profile, tests and local runs), `update` on PostgreSQL (`postgres` profile, the Docker Compose deployment of M4). No migrations during the event.

```mermaid
erDiagram
  USER ||--o{ APPLICATION : "owns (by email)"
  USER {
    Long id PK
    String email "unique; guests: guest-<uuid>@guest.local"
    String passwordHash
  }
  APPLICATION {
    Long id PK
    String ownerEmail "USER.email, from the JWT"
    String companyName "nullable"
    String positionTitle "nullable"
    LocalDate deadline "nullable"
    String status "ANALYZED | DRAFTED | SUBMITTED"
    int questionCount
    text postingText
    text memoText
    text analysisJson "AnalysisData"
    text draftsJson "nullable, List<DraftResponse>"
    Instant createdAt
    Instant updatedAt
  }
```

| Entity | Field | Type | Null | Constraint | Must |
| --- | --- | --- | --- | --- | --- |
| `User` (existing) | `id`, `email`, `passwordHash` | — | — | unchanged; a guest is a normal row (`auth.md`) | M1 |
| `Application` (new, table `applications`) | `id` | `Long` | no | primary key, `IDENTITY` | M1 |
| `Application` | `ownerEmail` | `String` | no | the caller's `AuthenticatedUser.email()`; never from the request. Email, not user id, so ids reused after an H2 restart never expose another guest's rows | M1 |
| `Application` | `companyName` | `String(200)` | yes | | M1 |
| `Application` | `positionTitle` | `String(200)` | yes | | M1 |
| `Application` | `deadline` | `LocalDate` | yes | | M1 |
| `Application` | `status` | `ApplicationStatus`, `@Enumerated(STRING)` | no | `ANALYZED` on create (M1); changed only as in `state.md` (M2, M3) | M1 stores, M2 and M3 change |
| `Application` | `questionCount` | `int` | no | number of questions | M1 |
| `Application` | `postingText`, `memoText` | `String`, `@Column(length = Length.LONG32)` | no | as sent | M1 |
| `Application` | `analysisJson` | `String`, `LONG32` | no | JSON of `AnalysisData(deadlineSourceText, questions, requirements, cards, coachingQuestions)`, reusing the nested `…Response` records of `api.md` | M1 stores, M2 changes `coachingQuestions[].answer` |
| `Application` | `draftsJson` | `String`, `LONG32` | yes | JSON of `List<DraftResponse>`; null before M2 | M2 |
| `Application` | `createdAt` | `Instant` | no | set by the server | M1 |
| `Application` | `updatedAt` | `Instant` | no | set on every change | M1–M3 |

- Repository: `findByIdAndOwnerEmail(Long, String)`, `findAllByOwnerEmail(String)`; the list order of `shared-values.md` is applied in the service.
- `LONG32` follows `be/docs/refs/hibernate/lob.md` (maps to `text` on PostgreSQL). JSON is read and written with the injected Jackson 3 `tools.jackson.databind.ObjectMapper`.
