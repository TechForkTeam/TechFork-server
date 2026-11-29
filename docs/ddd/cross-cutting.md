# TechFork 교차 컨텍스트 설계

> 여러 바운디드 컨텍스트에 걸쳐 적용되는 용어 규칙, 참조 정책, 이벤트 규약, projection 정책을 정리한 문서입니다.
> 컨텍스트별 애그리거트, 불변식, 도메인 이벤트는 `contexts/<context>.md`에서 확인합니다.
> 관련 문서: [도메인 전략 설계](domain-strategy.md) | [컨텍스트 문서 인덱스](README.md)

---

## 1. 사용 원칙

- **기준 단위는 패키지가 아니라 바운디드 컨텍스트다.** 다만 각 문서에 현재 owning package를 함께 적어 코드 탐색 경로를 명확히 한다.
- **유비쿼터스 언어 문서는 도메인 전략과 왕복한다.** 새 용어가 나오면 먼저 이 문서를 고치고, 경계가 바뀌면 `domain-strategy.md`를 함께 조정한다.
- **전략 문서에서는 `User Account`와 `Personalization Profile`을 별도 컨텍스트로 본다.** 현재 구현도 `useraccount`와 `personalization` 최상위 패키지로 물리 분리되어 있다.
- 레거시 코드명(`ScrabPost`, `searchWord`)은 허용하되, 문서/PR/API에서는 표준 용어를 우선 사용한다.

---

## 2. 교차 컨텍스트 용어

### 2.1 검색어, 핵심 키워드, 게시글 키워드 구분

| 표준 용어 | 현재 코드상 표현 | 의미 | 기준 문서 |
|---|---|---|---|
| 검색어 / SearchQuery | `query` (legacy alias: `searchWord`) | 사용자가 직접 입력한 검색 문자열 | [`search.md`](./contexts/search.md), [`activity.md`](./contexts/activity.md) |
| 핵심 키워드 / KeyKeyword | `keyKeywords` | 개인화 프로필에서 추출한 대표 관심 키워드 | [`personalization-profile.md`](./contexts/personalization-profile.md) |
| 게시글 키워드 / PostKeyword | `PostKeyword.keyword` | 기술 게시글 요약 과정에서 추출된 대표 키워드 | [`post-content.md`](./contexts/post-content.md) |

### 2.2 프로필 용어 구분

| 표준 용어 | 현재 코드상 표현 | 의미 |
|---|---|---|
| 계정 프로필 | `User.nickName`, `User.description`, `User.profileImage` | 사용자에게 보이는 기본 프로필 정보 |
| 개인화 프로필 | `PersonalizationProfileDocument.profileText`, `profileVector` | 검색 리랭킹/추천용 활동 기반 프로필 |

규칙:

- 문서/PR/API에서 **“프로필” 단독 표현은 지양**한다.
- UI/설정 화면은 `계정 프로필 수정`, 추천/검색 준비 상태는 `개인화 프로필 생성/재생성`으로 쓴다.
- `PersonalizationProfileDocument`는 `personalization` 컨텍스트의 Elasticsearch read model/projection이다.

---

## 3. 값 객체 추출 기준

현재 코드는 대부분 primitive 필드로 처리하고 있다. 향후 리팩터링 시 VO로 추출하면 불변식 검증과 의미 명확성이 높아지는 후보는 각 `contexts/<context>.md`의 "값 객체 후보" 절에 정리한다. 지금 당장 만들 필요는 없으며, 각 Aggregate 리팩터링 시점에 판단한다.

> 주의: VO 추출은 "불변식 검증 책임이 어디에 있어야 하는가"를 기준으로 판단한다. 단순히 필드를 묶기 위한 추출은 오히려 복잡도를 높인다.

---

## 4. 도메인 이벤트 우선순위 기준

도입된 이벤트와 향후 이벤트화할 후보는 각 `contexts/<context>.md`의 "도메인 이벤트" 절에 우선순위와 함께 정리한다.

우선순위 기준:

- **P0**: 핵심 파이프라인 결합을 줄이거나 기능 정합성에 직접 영향이 큰 이벤트
- **P1**: 개인화 품질, 분석, 사용자 경험 개선에 중요한 이벤트
- **P2**: 운영/감사/확장성 측면에서 유용한 이벤트
- **P3**: 현재 기능에는 낮은 우선순위이지만 장기적으로 고려할 수 있는 이벤트

---

## 5. Cross-Aggregate 참조 정책

### 5.1 결정

현재 코드는 JPA `@ManyToOne`으로 다른 Aggregate의 Entity를 직접 참조하고 있다 (예: `Post → TechBlog`, `Bookmark → User, Post`, `RecommendedPost → User, Post`).

**결정: 현재 모놀리스 구조에서는 JPA 직접 참조를 유지한다. 단, 서비스 레이어에서 다른 Aggregate를 변경하는 코드는 금지한다.**

이유:
- 현재 단일 JVM·단일 DB 모놀리스에서 ID 참조로 전환하면 N+1 문제와 코드 복잡도가 늘어난다.
- 물리적 분리(MSA, 별도 DB)가 결정되기 전까지 ID 참조 전환은 비용 대비 효과가 낮다.
- Activity 바운디드 컨텍스트 내부에서는 다른 컨텍스트 조회를 `UserLookupService`, `PostLookupService`, `PostKeywordLookupService`, `BookmarkLookupService` 같은 application 서비스로 통일한다.
- hexagonal architecture(포트/어댑터) 적용은 이 DDD 정리와 application 경계 정리가 끝난 뒤 후속 단계에서 검토한다.

### 5.2 허용 규칙

| 허용 | 금지 |
|---|---|
| 다른 Aggregate의 Root를 `@ManyToOne`으로 참조하여 읽기 | 서비스 레이어에서 다른 Aggregate의 상태를 직접 변경 |
| 조회/검색 결과 조합 시 cross-aggregate 읽기 | 한 트랜잭션에서 두 Aggregate Root를 동시에 변경 |
| Projection(read model)에서 여러 컨텍스트 데이터 조합 | Aggregate 내부 엔티티(자식)를 다른 Aggregate에서 직접 참조 |

### 5.3 예외 케이스

- `PersonalizationProfileService`는 현재 Personalization Profile 쪽 생성 책임을 맡는 Application Service다. `User`, `Activity`, `Recommendation` 등 여러 컨텍스트를 조합하지만, 각 Aggregate의 상태 변경은 해당 Aggregate의 도메인 메서드를 통해서만 수행해야 한다.
- 향후 컨텍스트 분리가 필요해지면 그 시점에 직접 참조를 ID 참조로 전환하고 ACL 또는 Anti-Corruption Layer를 도입한다.

### 5.4 #382 현재 phase 유지 계약

이번 phase 에서는 cross-context 결합을 모두 제거하지 않고, **유지할 seam** 과 **후속 분리 seam** 을 명시적으로 구분한다.

| Seam | 이번 phase 결정 | 현재 공개 계약 / 설명 | 후속 분리 후보 |
|---|---|---|---|
| Activity → Post lookup | 유지 | `PostLookupService`, `PostKeywordLookupService` 를 Activity 의 **임시 application seam / repository-access choke-point** 로 유지한다. Activity 는 Post repository 직접 의존 대신 이 seam 을 통해 게시글/키워드를 읽지만, 아직 `Post` aggregate shape 를 그대로 노출한다. | 경량 조회 포트, DTO 기반 published query |
| Search → Post | 유지 | Search 는 `PostDocument` 를 검색 후보 projection 으로 소비한다. `PostRepository` 사용은 후보 탐색이 아니라 `viewCount` 같은 metadata 조합으로 한정한다. | metadata 용 별도 read model / query port |
| Recommendation → Post | 유지 | Recommendation 은 후보 탐색에는 `PostDocument` projection 을 사용하고, 저장 시점에만 `Post` reference 를 확보한다. 후보 탐색 seam 과 저장 seam 을 분리해서 해석한다. | 추천 저장용 최소 식별 공유, 이벤트 기반 추천 재생성 |
| Source → Post 생성 | 유지 | `RssFeedItem` 은 Source 가 외부 RSS 를 정제해 만든 **현재 monolith 내부 handoff DTO** 로 보고, `Post.create(RssFeedItem, TechBlog)` 경계를 유지한다. 아직 published language 로 분리된 상태는 아니다. | Post 소유 command/published language, `TechnicalPostDiscovered` 이벤트 handoff |
| Auth / Security → User Account 인증 프로필 | 유지 | Auth / Security 는 `UserPrincipal`과 인증 캐시를 위해 User Account 의 최소 인증 프로필(`id`, `role`, `status`, `email`)만 사용한다. User Account 상태 전이는 User Account 가 소유하고, Auth / Security 는 이벤트 기반 캐시 무효화로 후처리한다. | 최소 인증 프로필 published query, ACL, 별도 auth-read model |

명시적 제외:

- 이번 phase 에서는 이벤트 도입, `ManyToOne -> id reference` 전환, hexagonal port/adaptor 전환을 수행하지 않는다.
- 목표는 구조 대수술이 아니라 **현재 의존의 의도와 한계를 문서/코드/테스트로 고정하는 것**이다.

---

## 6. Domain Event 발행/구독 규약

### 6.1 이벤트 네이밍 컨벤션

| 규칙 | 예시 |
|---|---|
| PascalCase + 과거시제 동사구 + `Event` 접미사 | `UserInterestsChangedEvent`, `TechnicalPostIndexedEvent` |
| 주어(Aggregate) + 동사(상태 변화) | `PersonalizedProfileGeneratedEvent`, `RecommendationsCreatedEvent` |
| 한글 설명은 이벤트 표 주석으로만 사용, 코드명은 영문 | 컨텍스트 문서의 도메인 이벤트 표에 적힌 한글 이름은 설명용, 실제 클래스명은 영문 |

### 6.2 발행/구독 기술 규약 (Spring)

```java
// 발행: ApplicationEventPublisher.publishEvent()는 같은 트랜잭션 내 동기 호출
// 커밋 이후에만 실행해야 하는 후처리는 @TransactionalEventListener(phase = AFTER_COMMIT)와 함께 사용
// 커밋 전에 반드시 성공해야 하는 보안 민감 후처리는 BEFORE_COMMIT 예외를 둘 수 있음

// 발행 지점 예시 (서비스 레이어)
applicationEventPublisher.publishEvent(new PersonalizedProfileGeneratedEvent(userId, profileVector, keyKeywords));

// 구독 지점 예시 (비동기 처리)
@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
@Async("domainEventExecutor")
public void handleProfileGenerated(PersonalizedProfileGeneratedEvent event) { ... }
```

핵심 규칙:
- **기본 후처리 리스너는 `@TransactionalEventListener(phase = AFTER_COMMIT)`을 사용한다.**
  이유: 트랜잭션 롤백 시 외부 후처리가 실행되지 않도록 보장해야 한다.
- **보안 민감 후처리는 `BEFORE_COMMIT` 예외를 둘 수 있다.**
  예: `UserWithdrawnEvent`의 인증 캐시 무효화는 실패 시 탈퇴 트랜잭션을 롤백해야 하므로 `BEFORE_COMMIT`에서 한 번 실행하고, 커밋 직전 재적재 race를 줄이기 위해 `AFTER_COMMIT`에서 한 번 더 실행한다.
- **비동기 리스너에는 반드시 `@Async`와 전용 `Executor`를 지정한다.**
  이유: `@Async` 없이 `AFTER_COMMIT` 단독 사용 시 같은 스레드에서 동기 실행된다.
- **이벤트 발행은 Aggregate 메서드 내부가 아닌 Application Service에서 수행한다.**
  이유: Spring의 `ApplicationEventPublisher`는 인프라 의존성이므로 도메인 레이어에 주입하지 않는다.

### 6.3 Spring Batch 내 이벤트 발행 정책

Spring Batch는 chunk 단위 트랜잭션으로 동작하므로 `@TransactionalEventListener(AFTER_COMMIT)`이 chunk commit마다 실행된다.

**결정: 배치 내 이벤트는 chunk 단위가 아닌 Step 완료 후 발행한다.**

```java
// StepExecutionListener.afterStep()에서 이벤트 발행
// → chunk 처리 중 부분 실패가 있어도 최종 완료된 범위로만 이벤트 발행 가능
@Override
public ExitStatus afterStep(StepExecution stepExecution) {
    if (stepExecution.getExitStatus().equals(ExitStatus.COMPLETED)) {
        applicationEventPublisher.publishEvent(new TechnicalPostIndexedEvent(...));
    }
    return stepExecution.getExitStatus();
}
```

이유:
- chunk 단위 이벤트 발행은 부분 실패 시 후속 처리가 중복 실행될 수 있다.
- Step 완료 후 단건 이벤트 발행이 멱등성 보장에 유리하다.

**skip count가 있는 경우 주의사항**

`ExitStatus.COMPLETED`여도 skip policy에 의해 일부 item이 건너뛰어진 경우 `stepExecution.getSkipCount() > 0`일 수 있다.
skip이 허용 범위 내라면 COMPLETED로 끝나는 배치 특성상, 이 경우에도 이벤트를 발행할지 여부를 결정해야 한다.

**현재 정책**: skip count 여부와 무관하게 `COMPLETED` 상태이면 이벤트를 발행한다.
이유: 색인 누락된 item은 `summaryAndEmbeddingJob` 재색인 잡이 복구하며, 이벤트 발행 억제보다 후속 재처리가 더 안전하다.
skip count 임계값 초과 시 Step을 `FAILED`로 끝내는 skip limit 설정으로 이상 상황을 조기에 차단하는 것을 권장한다.

### 6.4 Elasticsearch Projection 일관성 정책

`PostDocument`, `PersonalizationProfileDocument`는 검색/추천을 위한 read model projection이다. 특히 `PersonalizationProfileDocument`는 Personalization Profile 컨텍스트가 생성하지만 Aggregate가 아니며, Search/Recommendation은 이를 읽는 소비자일 뿐 소유하지 않는다.

**현재 정책: 동기 즉시 갱신 (RDB 저장과 같은 트랜잭션 외부에서 ES 저장 직접 호출)**

| 시나리오 | 처리 방법 |
|---|---|
| 정상: RDB 저장 성공, ES 저장 성공 | 완료 |
| 이상: RDB 저장 성공, ES 저장 실패 | 배치 재색인 잡(`summaryAndEmbeddingJob`)으로 복구 |
| 이상: RDB 롤백 후 ES 저장 시도 | `@TransactionalEventListener(AFTER_COMMIT)` 패턴으로 방지 |

향후 ES 저장 실패율이 높아지면 `TechnicalPostIndexed` 이벤트 기반 비동기 색인 + 재시도 큐 도입을 검토한다.
