# 공유 값 규약

Readers: BE, FE.

| Value | BE | JSON | FE |
| --- | --- | --- | --- |
| `Application.id`, `User.id` | `Long` | number | `number` |
| Nested ids | `String` | `q{n}`, `r{n}`, `c{n}`, `cq{n}`, n from 1, fixed after creation | used as React keys and in `answers[].coachingQuestionId` |
| `createdAt`, `updatedAt` | `Instant`, truncated to whole seconds when set (`Instant.now().truncatedTo(ChronoUnit.SECONDS)`), so a value read back from H2 or PostgreSQL equals the one returned on write | ISO-8601 UTC with `Z`, e.g. `2026-12-05T03:10:00Z` | not shown |
| `deadline` | `LocalDate` | `YYYY-MM-DD` | shown as `2026년 12월 19일` next to `ddayLabel` |
| `daysLeft` | `ChronoUnit.DAYS.between(LocalDate.now(ZoneId.of("Asia/Seoul")), deadline)` | number or null | not recomputed on the client |
| `ddayLabel` | null deadline → `마감일 미정`; 0 → `D-DAY`; n > 0 → `D-n`; n < 0 → `D+|n|` | string | shown as received |
| Order of `GET /api/applications` | `deadline` ascending, null deadlines last; ties by `id` descending | array order is display order | no client-side sort |
| Character counts | `CharCounter`: NFC-normalize, `\r\n` → `\n`; with spaces = code points (space and newline count 1 each); without spaces = code points that are neither `Character.isWhitespace` nor `Character.isSpaceChar`. `[빈칸: …]` is counted as written | numbers | an edited draft is recounted on the client with the same algorithm (`text.normalize('NFC')`, iterate code points, `/\s/u` plus NBSP) |
| Text | stored as sent | string | shown as received; newlines preserved |

## Enums
| Enum | Literal | Korean label | Set by |
| --- | --- | --- | --- |
| `ApplicationStatus` | `ANALYZED` | `분석 완료` | BE on create |
| | `DRAFTED` | `초안 완료` | BE on draft; PATCH (`state.md`) |
| | `SUBMITTED` | `제출 완료` | PATCH |
| `category` | `REQUIRED` / `PREFERRED` | `필수` / `우대` | BE (AI value; anything else → `REQUIRED`) |
| `field` | `SITUATION` / `ROLE` / `ACTION` / `RESULT` | `상황` / `역할` / `행동` / `결과` | BE |
| `sourceType` | `CARD` / `ANSWER` / `NONE` | `경험 카드` / `내 답변` / `출처 없음` | BE |
| `verifyNote` | `NO_SOURCE` / `NUMBER_NOT_IN_SOURCE` | `출처 없음` / `출처에 없는 숫자` | BE |
| `origin` | `POSTING` / `DEFAULT` | — / `기본 문항` | BE |

The BE sends `statusLabel` and `fieldLabel`; the other labels are FE constants from this table.
