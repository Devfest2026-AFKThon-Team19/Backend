# 상태 전이

Readers: BE, FE. `Application.status`.

```mermaid
stateDiagram-v2
  [*] --> ANALYZED : POST /api/applications
  ANALYZED --> DRAFTED : POST /api/applications/{id}/drafts
  DRAFTED --> DRAFTED : POST .../drafts (regenerate)
  ANALYZED --> SUBMITTED : PATCH status SUBMITTED
  DRAFTED --> SUBMITTED : PATCH status SUBMITTED
  SUBMITTED --> SUBMITTED : POST .../drafts (status kept)
  SUBMITTED --> DRAFTED : PATCH status DRAFTED (drafts exist)
  SUBMITTED --> ANALYZED : PATCH status ANALYZED (no drafts)
```

| From | To | Request | Who | Otherwise |
| --- | --- | --- | --- | --- |
| — | `ANALYZED` | `POST /api/applications` | owner (creator) | — |
| `ANALYZED`, `DRAFTED` | `DRAFTED` | `POST /api/applications/{id}/drafts` | owner | another user: 404 |
| `SUBMITTED` | `SUBMITTED` (drafts replaced) | `POST /api/applications/{id}/drafts` | owner | 404 |
| any | `SUBMITTED` | `PATCH .../status` `{"status":"SUBMITTED"}` | owner | 404 |
| any | `DRAFTED` | `PATCH .../status` `{"status":"DRAFTED"}` | owner, only when drafts exist | no drafts: 400 `errors[field=status]` |
| any | `ANALYZED` | `PATCH .../status` `{"status":"ANALYZED"}` | owner, only when no drafts exist | drafts exist: 400 `errors[field=status]` |

- Setting the status an application already has (when allowed) returns 200 unchanged except `updatedAt`.
- The UI only offers `제출 완료로 표시` (→ `SUBMITTED`).
