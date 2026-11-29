# Recommendation

> 개인화 추천 후보 탐색, 랭킹, 현재 추천 목록/이력을 다루는 핵심 바운디드 컨텍스트입니다.

## Owning packages

- `src/main/java/com/techfork/recommendation`

## 표준 용어

| 용어 | 코드상 표현 | 정의 |
|---|---|---|
| 추천 대상 사용자 | `User user` | 추천을 생성할 활성 사용자 |
| 추천 후보군 | `MmrCandidate` | 사용자 프로필 벡터로 검색한 기술 게시글 후보 |
| 추천 게시글 | `RecommendedPost` | 현재 사용자에게 노출할 추천 결과 |
| 추천 목록 | `RecommendationSet` (표준, 1차 반영 완료), 저장 단위: `RecommendedPost` | 사용자별 현재 추천 게시글 묶음 |
| 추천 이력 | `RecommendationHistory` | 과거 추천 결과를 보관한 기록 |
| 유사도 점수 | `similarityScore` | 사용자 프로필과 게시글 후보 간 관련성 점수 |
| MMR 점수 | `mmrScore` | 관련성과 다양성을 함께 고려한 추천 선택 점수 |
| 추천 순위 | `rankOrder`, `rank` | 사용자에게 보여줄 추천 순서 |
| 추천 생성 시각 | `recommendedAt` | 추천이 생성된 시각 |
| 추천 클릭 | `isClicked`, `clickedAt`, `markAsClicked` | 추천 이력에서 클릭 여부를 기록하는 개념 |
| 읽은 게시글 제외 | `createExcludeFilter(readPostIds)` | 이미 읽은 기술 게시글을 추천 후보에서 제외하는 정책 |
| 시간 감쇠 | `TimeDecayStrategy` | 발행일에 따라 후보 점수에 가중치를 부여하는 전략 |
| 일일 추천 생성 | `RecommendationScheduler` | 매일 07:00 KST 활성 사용자 대상으로 추천 생성 |
| 추천 재생성 | `regenerateRecommendations` | 사용자가 요청하거나 프로필 갱신 후 추천을 다시 생성하는 행위 |
| 프로필 생성 이벤트 수신 | `PersonalizedProfileGeneratedEventListener` | 개인화 프로필 생성 완료 이벤트를 받아 추천 생성을 시작하는 경계 |
| 이벤트 스냅샷 추천 생성 | `generateRecommendationsForUser(user, profileVector, keyKeywords)` | ES refresh 가시성에 의존하지 않고 이벤트 payload 기반으로 추천을 생성하는 경로 |

## 용어 정합성 결정

- 표준 용어는 **`RecommendationSet`** 으로 확정한다.
- `RecommendedPost`는 저장 단위이고, 비즈니스 개념은 “사용자별 현재 추천 목록”이며 코드에서는 `RecommendationSet`으로 표현한다.
- `RecommendationHistory.markAsClicked`로 메서드명 정리를 마쳤다.

## 내부 glossary

| 내부 용어 | 코드상 표현 | 설명 |
|---|---|---|
| 현재 추천 저장 단위 | `RecommendedPost` | 현재 사용자에게 노출 중인 추천 한 건 |
| 현재 추천 목록 개념 | `RecommendationSet` | 사용자의 현재 추천 목록 전체를 가리키는 표준 개념. 불변식은 "애그리거트 / 불변식" 절에 정의한다 |
| 추천 목록 교체 | `RecommendationSetReplacer` | 기존 추천 이력화, 삭제, 신규 저장을 한 트랜잭션에서 수행하는 흐름 |
| 추천 이력 레코드 | `RecommendationHistory` | 교체된 과거 추천을 보관하는 레코드 |
| 후보 모델 | `MmrCandidate` | 추천 후보 탐색 후 MMR 입력으로 쓰이는 모델 |
| 랭킹 결과 | `MmrResult` | MMR 계산 후 선택된 순위 결과 |
| 추천 제외 정책 | `createExcludeFilter(readPostIds)` | 이미 읽은 게시글을 추천에서 빼는 정책 |
| 프로필 생성 이벤트 리스너 | `PersonalizedProfileGeneratedEventListener` | Personalization Profile 이벤트를 `AFTER_COMMIT`에서 받아 추천 생성을 트리거한다 |

## 혼동 금지

- `추천 게시글`은 현재 노출 중인 결과 한 건이고, `추천 목록`은 사용자 기준 전체 묶음이다.
- `유사도 점수`와 `MMR 점수`는 다르다. 전자는 관련성, 후자는 다양성까지 반영한 선택 점수다.
- 추천의 `keyKeywords` 활용은 Search의 `SearchQuery`와 같은 것이 아니다. 하나는 프로필 파생 키워드, 다른 하나는 사용자의 직접 입력이다.
- Recommendation은 `PersonalizationProfileDocument`와 `PersonalizedProfileGeneratedEvent` payload를 소비하지만, 개인화 프로필 생성/저장 모델을 소유하지 않는다.
- 프로필 생성 직후 자동 추천은 `PersonalizedProfileGeneratedEvent` 이후 후처리이며, 프로필 저장 트랜잭션 결과와 분리한다.

## 금지 표현 / 권장 표현

| 금지/비권장 표현 | 권장 표현 | 이유 |
|---|---|---|
| 추천 리스트 | 추천 목록 / RecommendationSet | 현재 추천 묶음의 표준 용어를 고정하기 위해 |
| 추천 점수 | 유사도 점수 / MMR 점수 | 점수 종류를 구분해야 한다 |
| 추천 포스트 | 추천 게시글 | Post 컨텍스트 표준 용어와 맞춘다 |
| 클릭 추천 | 추천 클릭 | 추천 결과 상호작용이라는 의미를 더 자연스럽게 드러낸다 |

## 애그리거트 / 불변식

### 요약

- **애그리거트 루트**: **표준: `RecommendationSet`** (1차 반영 완료, 저장 단위는 `RecommendedPost`)
- **내부 엔티티 / 값 객체 / Projection**: `RecommendedPost`, `RecommendationHistory`
- **트랜잭션 내 보장 불변식**: 아래 "`RecommendationSet` 불변식"에 정의한다.
- **현재 코드 평가**: `RecommendationSet`이 목록 단위 불변식을 검증하고 `RecommendationSetReplacer`가 교체 흐름을 캡슐화한다. `RecommendedPost` 테이블은 저장 단위로 유지한다 (남은 작업은 [`README.md`](../README.md)의 문서-코드 동기화 상태 참조).

### `RecommendationSet` / `RecommendationHistory`

용어 결정은 위 "용어 정합성 결정"을 따른다. `RecommendedPost` 테이블과 JPA 연관관계는 저장 단위로 유지한다.

- `RecommendationSet`은 특정 사용자의 현재 추천 게시글 목록 전체를 나타내는 개념적 루트다.
- `RecommendationSet`(`recommendation/domain`)은 `userId`와 `postId`로만 목록을 표현하며 `User`/`Post` JPA 엔티티를 공개 계약에 노출하지 않는다.
- 추천 재생성 시 기존 추천을 `RecommendationHistory`로 이동하고 새 목록을 저장하는 교체 흐름은 `RecommendationSetReplacer`(`recommendation/application/generation`)가 담당한다. 영속화에 필요한 엔티티 참조는 이 클래스 안에만 두며, ID/projection 기반 계약으로의 전환은 #453에서 다룬다.

**`RecommendationSet` 불변식**

- 같은 post는 목록에 한 번만 포함된다 (`RecommendationSet.of`에서 검증).
- `rankOrder`는 1..N 연속이어야 한다 (중간 빈 값 없음, `RecommendationSet.of`에서 검증).
- 새 추천 목록 저장 전 기존 추천은 모두 `RecommendationHistory`로 이동해야 한다 (원자적 교체, `RecommendationSetReplacer`가 같은 트랜잭션 안에서 수행).
- 한 사용자의 현재 추천 목록 크기는 `RecommendationProperties.mmrFinalSize`(현재 30개)를 초과하지 않는다 (`RecommendationSet.of`에서 검증).
- 같은 `userId + rankOrder` 조합은 유일해야 한다. 현재 DB에는 `(user_id, post_id)` unique만 있고 이 제약은 없으므로 후속 과제로 남긴다 (DB 마이그레이션 필요).

## 값 객체 후보

> 각 Aggregate 리팩터링 시점에 추출 여부를 판단한다. 추출 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| Aggregate | 필드 | VO 후보명 | 추출 이유 |
|---|---|---|---|
| `RecommendedPost` | `rankOrder` | `RankOrder` | 1..N 연속 불변식을 생성 시점에 검증하는 VO로 표현할 수 있다. |

## 도메인 이벤트

> 우선순위 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| 우선순위 | 이벤트 후보 | 영문 클래스명 | 발생 지점 | 주요 구독자 / 후속 처리 | 이유 |
|---|---|---|---|---|---|
| P0 | 추천이 생성됨 | `RecommendationsGenerated` | `LlmRecommendationService.generateRecommendationsForUser` | Notification, Analytics | 사용자에게 보여줄 현재 추천 목록이 바뀌는 핵심 이벤트다. |
| P1 | 추천 게시글이 클릭됨 | `RecommendationClicked` | `RecommendationHistory.markAsClicked` 후보 | 추천 분석 | 추천 품질 평가와 모델 개선에 중요하지만 현재 호출 흐름은 약하다. |
| P2 | 추천이 이력화됨 | `RecommendationsArchived` | 기존 `RecommendedPost` → `RecommendationHistory` | 추천 분석 | 추천 품질 분석과 장기 히스토리 분석에 유용하다. |

## 주요 근거 파일

- `src/main/java/com/techfork/recommendation/application/generation/LlmRecommendationService.java`
- `src/main/java/com/techfork/recommendation/application/generation/RecommendationSetReplacer.java`
- `src/main/java/com/techfork/recommendation/application/ranking/MmrService.java`
- `src/main/java/com/techfork/recommendation/domain/RecommendationSet.java`
- `src/main/java/com/techfork/recommendation/domain/RecommendedPost.java`
- `src/main/java/com/techfork/recommendation/domain/RecommendationHistory.java`
- `src/main/java/com/techfork/recommendation/application/scheduler/RecommendationScheduler.java`
- `src/main/java/com/techfork/recommendation/application/listener/PersonalizedProfileGeneratedEventListener.java`
