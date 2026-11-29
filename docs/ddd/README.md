# TechFork DDD 문서

> 바운디드 컨텍스트별 문서 인덱스와 문서-코드 동기화 상태를 정리합니다.
> 전략 설계는 [`domain-strategy.md`](./domain-strategy.md), 컨텍스트 간 공통 규칙은 [`cross-cutting.md`](./cross-cutting.md)를 따릅니다.

---

## 1. 컨텍스트 인덱스

| 컨텍스트 | 문서 | 루트 애그리거트 | Owning package (`src/main/java/com/techfork/`) |
|---|---|---|---|
| Source / Ingestion | [`source-ingestion.md`](./contexts/source-ingestion.md) | `TechBlog` | `domain/source` |
| Post / Content | [`post-content.md`](./contexts/post-content.md) | `Post` | `post` |
| User Account | [`user-account.md`](./contexts/user-account.md) | `User` | `useraccount` |
| Personalization Profile | [`personalization-profile.md`](./contexts/personalization-profile.md) | 없음 (projection) | `personalization` |
| Activity | [`activity.md`](./contexts/activity.md) | `ReadPost`, `Bookmark`, `SearchHistory` | `activity` |
| Search | [`search.md`](./contexts/search.md) | 없음 (query/read model) | `domain/search` |
| Recommendation | [`recommendation.md`](./contexts/recommendation.md) | `RecommendationSet` | `recommendation` |
| Auth / Security | [`auth-security.md`](./contexts/auth-security.md) | 없음 (보안 seam) | `auth` |
| Notification | [`notification.md`](./contexts/notification.md) | `NotificationToken` | `domain/notification` |
| Admin / Ops | [`admin-ops.md`](./contexts/admin-ops.md) | 없음 | `domain/admin` |

## 2. 작성 원칙

- 컨텍스트 문서는 표준 용어, 내부 glossary, 혼동 금지, 금지/권장 표현, 애그리거트·불변식, 도메인 이벤트, 주요 근거 파일 순으로 쓴다.
- 표준 용어는 팀이 문서와 리뷰에서 쓰는 말이고, 내부 glossary는 코드에서 보게 되는 클래스와 필드 이름의 설명이다.
- 불변식과 이벤트의 정의는 컨텍스트 문서 한 곳에만 쓴다. 이 README는 링크와 상태만 가진다.
- 용어 규칙과 교차 컨텍스트 정책은 [`cross-cutting.md`](./cross-cutting.md)에 쓴다.

## 3. 문서-코드 동기화 상태

| 결정사항 | 기준 문서 | 상태 | 남은 작업 |
|---|---|---|---|
| `ScrabPost → Bookmark`, `searchWord → query` 통일 | [`activity.md`](./contexts/activity.md), [`search.md`](./contexts/search.md) | 반영 | legacy JSON alias 정리 여부 결정 |
| Activity slice DDD 계층 정리 | [`activity.md`](./contexts/activity.md) | 반영 | aggregate/value object 강화, ID reference 후속 검토 |
| `RecommendationSet` 표준 용어 | [`recommendation.md`](./contexts/recommendation.md) | 1차 반영 | `userId + rankOrder` unique 제약, ID/projection 기반 계약(#453), JDBC batch 저장(#462) |
| `TechBlog.markCrawled()` 추가 | [`source-ingestion.md`](./contexts/source-ingestion.md) | 미반영 | 도메인 메서드 추가 + 호출부 연결 |
| `User.replaceInterests()` 추가 | [`user-account.md`](./contexts/user-account.md) | 반영 | 없음 |
| `Post.viewCount` SQL atomic UPDATE, `ReadPost` 최초 읽기 dedupe | [`post-content.md`](./contexts/post-content.md), [`activity.md`](./contexts/activity.md) | 반영 | `first_read_at` 의미 정교화가 필요하면 별도 검토 |
| `Personalization Profile` 최상위 컨텍스트 승격, 생성 완료 이벤트로 추천 트리거 분리 | [`personalization-profile.md`](./contexts/personalization-profile.md), [`recommendation.md`](./contexts/recommendation.md) | 반영 | outbox/retry 필요성 후속 검토 |
