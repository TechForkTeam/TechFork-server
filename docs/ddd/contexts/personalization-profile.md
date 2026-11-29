# Personalization Profile

> 활동 데이터와 관심사를 바탕으로 개인화 프로필을 생성하고, 검색/추천 입력 모델을 제공하는 핵심 바운디드 컨텍스트입니다.
> 현재 구현은 `personalization` 최상위 패키지로 분리되어 있으며, `User Account`와 물리적으로도 구분됩니다.

## Owning packages

- `src/main/java/com/techfork/personalization`
- read model / projection: `src/main/java/com/techfork/personalization/infrastructure`

## 표준 용어

| 용어 | 코드상 표현 | 정의 |
|---|---|---|
| 개인화 프로필 | `PersonalizationProfileDocument` | 사용자 활동 데이터를 LLM으로 요약하고 임베딩한 검색/추천용 projection |
| 프로필 텍스트 | `profileText` | 검색 리랭킹과 추천에 사용할 사용자 관심사 설명문 |
| 프로필 벡터 | `profileVector` | `profileText`를 임베딩한 벡터 |
| 핵심 키워드 | `keyKeywords` | LLM이 사용자 활동에서 추출한 3~5개 대표 관심 키워드 |
| 활동 데이터 | `UserActivityData` | 관심사, 최근 읽은 기술 게시글, 북마크한 기술 게시글, 검색 기록을 합친 사용자 분석 입력 |
| 프로필 재생성 | `generatePersonalizationProfile`, `generatePersonalizationProfileSync` | 활동 변화 후 개인화 프로필을 다시 만드는 행위 |
| 프로필 생성 완료 이벤트 | `PersonalizedProfileGeneratedEvent` | 개인화 프로필 projection 저장 성공 후 Recommendation 후처리에 넘기는 이벤트 |

## 내부 glossary

| 내부 용어 | 코드상 표현 | 설명 |
|---|---|---|
| 프로필 생성 유스케이스 | `PersonalizationProfileService` | 개인화 프로필 생성 orchestration과 생성 완료 이벤트 발행을 맡는 application service |
| 활동 데이터 수집기 | `UserActivityCollector` | User Account, Activity, Post 신호를 모아 `UserActivityData`를 구성한다 |
| 프로필 분석기 | `PersonalizationProfileAnalyzer` | LLM 응답에서 profileText와 keyKeywords를 추출한다 |
| 프로필 생성기 | `PersonalizedProfileGenerator` | 활동 수집, LLM 분석, 임베딩, projection 저장을 조합한다 |
| 프로필 재생성 스케줄러 | `PersonalizationProfileScheduler` | 활성 사용자 개인화 프로필을 주기적으로 다시 생성하는 스케줄러 |
| 프로필 projection | `PersonalizationProfileDocument` | Elasticsearch에 저장되어 Search/Recommendation이 읽는 read model |
| 개인화 입력 키워드 | `keyKeywords` | 추천 BM25와 검색 개인화에 활용되는 키워드 |
| User Account 이벤트 리스너 | `PersonalizationProfileEventListener` | User Account 이벤트를 `AFTER_COMMIT`에서 받아 개인화 프로필 생성을 요청하는 리스너 |
| 프로필 생성 완료 이벤트 | `PersonalizedProfileGeneratedEvent` | `userId`, `profileVector`, `keyKeywords` 스냅샷을 담아 Recommendation으로 전달한다 |

## 혼동 금지

- `개인화 프로필`은 UI용 내 프로필이 아니다.
- `PersonalizationProfileDocument`는 Aggregate가 아니라 Elasticsearch projection/read model이다.
- 온보딩 완료/관심사 변경에 따른 프로필 생성은 사용자 상태 변경 트랜잭션 커밋 이후 실행된다.
- 추천 생성은 개인화 프로필 저장 성공 후 `PersonalizedProfileGeneratedEvent`를 통해 Recommendation 컨텍스트가 처리한다.
- Search/Recommendation은 `PersonalizationProfileDocument`를 읽지만, 개인화 프로필을 소유하지 않는다.
- `핵심 키워드`는 추천/검색용 프로필 파생 키워드이고, `게시글 키워드(PostKeyword)`나 `검색어(SearchQuery)`와 다르다.

## 금지 표현 / 권장 표현

| 금지/비권장 표현 | 권장 표현 | 이유 |
|---|---|---|
| 프로필 | 개인화 프로필 | 계정 프로필과 구분해야 한다 |
| 사용자 프로필 문서 | 개인화 프로필 / `PersonalizationProfileDocument` | projection 성격을 분명히 하기 위해 |
| 개인화 프로필 Aggregate | 개인화 프로필 projection/read model | 현재 모델은 독립 write aggregate가 아니기 때문 |
| 검색용 프로필 | 개인화 프로필 | Search 한정 모델로 오해하지 않기 위해 |
| 관심사 프로필 | 활동 데이터 / 개인화 프로필 | 입력 데이터와 생성 결과를 구분해야 한다 |

## 애그리거트 / 불변식

### 요약

- **애그리거트 루트**: 명시적 쓰기 애그리거트 없음
- **내부 엔티티 / 값 객체 / Projection**: `PersonalizationProfileDocument`, `UserActivityData`
- **트랜잭션 내 보장 불변식**: 같은 `userId` 기준 현재 개인화 프로필 projection은 하나만 유지된다. 프로필 텍스트, 벡터, 핵심 키워드는 함께 재생성된다.
- **현재 코드 평가**: Personalization Profile은 aggregate보다 read model / application service 중심 컨텍스트다. 현재 `PersonalizationProfileService`가 생성 책임을 가진다.

### `PersonalizationProfileDocument` / Personalization Profile

- Personalization Profile 컨텍스트의 핵심 projection/read model.
- 활동 데이터, 관심사, 게시글 신호를 바탕으로 검색/추천용 개인화 프로필을 생성한다.
- 현재는 독립 write aggregate보다 `PersonalizationProfileService`가 생성하는 파생 모델에 가깝다.
- `OnboardingCompletedEvent`, `UserInterestsChangedEvent` 기반 프로필 생성 트리거는 1차 분리되었다.
- `PersonalizedProfileGeneratedEvent`로 프로필 생성과 추천 생성 트리거가 분리되었다.

## 값 객체 후보

> 각 Aggregate 리팩터링 시점에 추출 여부를 판단한다. 추출 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| Aggregate | 필드 | VO 후보명 | 추출 이유 |
|---|---|---|---|
| `PersonalizationProfileDocument` | `profileVector` (float[]) | `EmbeddingVector` | 벡터 차원 수 검증, 유사도 계산 메서드를 VO에 위치시킬 수 있다. |

## 도메인 이벤트

> 우선순위 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| 우선순위 | 이벤트 후보 | 영문 클래스명 | 발생 지점 | 주요 구독자 / 후속 처리 | 이유 |
|---|---|---|---|---|---|
| P0 | 개인화 프로필이 생성됨 | `PersonalizedProfileGeneratedEvent` | `PersonalizationProfileService.generatePersonalizationProfileSync` | 추천 생성, 개인화 검색 준비 완료 | 프로필 projection 저장 성공 후 발행된다. Recommendation 리스너가 `AFTER_COMMIT`에서 이벤트 스냅샷 기반 추천 생성을 수행한다. |

- 도입 상태: `PersonalizedProfileGeneratedEvent`는 도입이 완료되었다. Recommendation 생성 후처리는 이 이벤트로 분리되어 있다.

## 주요 근거 파일

- `src/main/java/com/techfork/personalization/application/PersonalizationProfileService.java`
- `src/main/java/com/techfork/personalization/application/activity/UserActivityCollector.java`
- `src/main/java/com/techfork/personalization/application/generation/PersonalizationProfileAnalyzer.java`
- `src/main/java/com/techfork/personalization/application/generation/PersonalizedProfileGenerator.java`
- `src/main/java/com/techfork/personalization/application/event/PersonalizedProfileGeneratedEvent.java`
- `src/main/java/com/techfork/personalization/application/PersonalizationProfileEventListener.java`
- `src/main/java/com/techfork/personalization/infrastructure/PersonalizationProfileDocument.java`
- `src/main/java/com/techfork/personalization/scheduler/PersonalizationProfileScheduler.java`
