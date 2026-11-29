# Post / Content

> TechFork의 핵심 콘텐츠인 기술 게시글과 그 요약/키워드/검색 projection을 다루는 바운디드 컨텍스트입니다.

## Owning packages

- `src/main/java/com/techfork/post`

## 표준 용어

| 용어 | 코드상 표현 | 정의 |
|---|---|---|
| 기술 게시글 | `Post` | TechFork가 다루는 핵심 콘텐츠. 외부 기술 블로그 RSS 피드 아이템에서 생성된다. |
| 제목 | `title` | 기술 게시글 제목. 검색/임베딩의 주요 대상 |
| 원문 본문 | `fullContent` | RSS에서 가져온 HTML/마크다운 포함 본문 |
| 정제 본문 | `plainContent` | HTML/마크다운을 제거한 검색/요약용 텍스트 |
| 요약 | `summary` | LLM이 생성한 상세 요약 |
| 짧은 요약 | `shortSummary` | 목록/카드 UI에 적합한 축약 요약 |
| 게시글 키워드 | `PostKeyword` | LLM 요약 과정에서 추출된 기술 게시글 대표 키워드 |
| 발행일 | `publishedAt` | 외부 기술 블로그에서 게시글이 발행된 시각 |
| 수집일 | `crawledAt` | TechFork가 해당 기술 게시글을 수집한 시각 |
| 임베딩 완료일 | `embeddedAt` | 기술 게시글이 임베딩되어 Elasticsearch에 색인된 시각 |
| 조회수 | `viewCount` | 사용자가 처음 읽은 경우 증가하는 popularity 지표 |
| 조회수 증가 경로 | `PostViewCountCommandService.incrementViewCount()` | production에서 조회수를 증가시키는 canonical command 경로 |
| 검색 문서 | `PostDocument` | Elasticsearch `posts` 인덱스에 저장되는 기술 게시글 projection |
| 콘텐츠 청크 | `ContentChunk` | 긴 본문을 임베딩 검색용으로 분할한 단위 |
| 출처명 | `Post.company`, `TechBlog.companyName` | 기술 게시글이 어느 기술 블로그/회사에서 왔는지 표시하기 위한 이름 |
| 정렬 기준 | `EPostSortType` | `LATEST` 최신순, `POPULAR` 인기순 |

## 경계 메모

- 도메인/기획 문서에서는 `Post`를 **기술 게시글**로 부른다.
- `PostDocument`, `ContentChunk`는 aggregate가 아니라 **검색/추천용 projection**이다.
- `Post.company`는 Source 컨텍스트의 출처명을 복사한 조회용 스냅샷이다.
- Activity 컨텍스트가 게시글/키워드를 읽을 때의 현재 진입점은 `PostLookupService`, `PostKeywordLookupService`다. 다만 이것은 published query 라기보다 repository 직접 의존을 막는 임시 application seam 에 가깝다.
- Search 는 후보 탐색에 `PostDocument` 를 사용하고, `viewCount` 같은 응답 metadata 는 별도 query composition 으로 읽는다.
- `Post.create(RssFeedItem, TechBlog)`는 현재 Source 컨텍스트가 정제한 **monolith 내부 handoff DTO** 를 받는 생성 경계로 유지한다.
- `RssFeedItem` 직접 참조를 없애는 별도 published language, command object, 이벤트 handoff 는 후속 리팩토링 후보로 남긴다.
- `PostViewCountCommandService.incrementViewCount()`는 DB 값을 원자적으로 증가시키지만, 이미 로드된 managed `Post`의 `viewCount`를 같은 트랜잭션 안에서 최신 상태로 동기화하지는 않는다.
- `EDifficultyLevel`은 실제 사용처가 없어 제거되었다. 필요해지면 정책과 함께 재도입한다.

## 내부 glossary

| 내부 용어 | 코드상 표현 | 설명 |
|---|---|---|
| 게시글 루트 | `Post` | RDB 기준 핵심 aggregate root |
| 게시글 키워드 컬렉션 | `PostKeyword` | `Post`에 종속된 키워드 컬렉션 |
| 검색 projection | `PostDocument` | Elasticsearch에 저장되는 게시글 읽기 모델 |
| 청크 projection | `ContentChunk` | 긴 본문을 분할한 임베딩 검색 단위 |
| 임베딩 완료 시각 | `embeddedAt` | 검색/추천용 색인 준비 완료 시각 |
| 인기 지표 | `viewCount` | 조회수 기반 popularity 지표 |
| 조회수 증가 command | `PostViewCountCommandService.incrementViewCount` | 조회수 증가를 DB atomic update로 위임하는 application command |

## 혼동 금지

- `기술 게시글`과 `검색 문서(PostDocument)`를 같은 것으로 취급하지 않는다.
- `출처명`은 `TechBlog`의 진실 원천을 복사한 값이지, Post 컨텍스트 자체의 독립 모델이 아니다.
- `게시글 키워드(PostKeyword)`와 `핵심 키워드(KeyKeyword)`는 다르다.

## 금지 표현 / 권장 표현

| 금지/비권장 표현 | 권장 표현 | 이유 |
|---|---|---|
| 포스트 | 기술 게시글 | 제품/도메인 의미를 더 분명하게 드러낸다 |
| 문서 | 검색 문서 / 게시글 projection | `Post` aggregate와 `PostDocument`를 구분해야 한다 |
| 회사명 | 출처명 | Post에서는 출처 표시를 위한 스냅샷 값이라는 점을 드러내야 한다 |
| 키워드 | 게시글 키워드 | `keyKeywords`와 혼동하지 않기 위해 |

## 애그리거트 / 불변식

### 요약

- **애그리거트 루트**: `Post`
- **내부 엔티티 / 값 객체 / Projection**: `PostKeyword`, `PostDocument`, `ContentChunk`
- **트랜잭션 내 보장 불변식**: URL은 유일해야 한다. 요약/짧은 요약은 `updateSummaries()`로만 교체된다. 키워드는 `clearKeywords() + addKeyword()` 조합으로만 교체된다. 임베딩 완료 시각은 `markAsEmbedded(LocalDateTime)`으로만 기록된다. 조회수 증가는 `PostViewCountCommandService`/`PostRepository`의 SQL atomic UPDATE 경로로만 처리한다.
- **현재 코드 평가**: `Post`가 핵심 애그리거트 루트다. `PostKeyword`는 `Post` 내부 컬렉션으로 보는 것이 자연스럽다. 조회수 증가는 aggregate 필드 증가가 아니라 command/repository 경로를 canonical write path로 본다 (아래 `Post` 절 참조).

### `Post`

- Post / Content 컨텍스트의 핵심 루트.
- 팀 용어로는 **기술 게시글**로 설명한다.
- `PostKeyword`는 독립 루트라기보다 `Post`의 키워드 컬렉션이다.
- `PostDocument`, `ContentChunk`는 Elasticsearch 검색/추천용 projection이지 RDB 애그리거트 루트가 아니다.

**`viewCount` 동시성 정책**

기존 `viewCount++` 연산은 JPA dirty checking 기반 비원자적 업데이트라 동시 요청 시 Lost Update가 발생한다.

- **결정**: SQL atomic UPDATE 방식 적용
  ```java
  @Modifying
  @Query("UPDATE Post p SET p.viewCount = p.viewCount + 1 WHERE p.id = :id")
  int incrementViewCount(@Param("id") Long id);
  ```
- `@Version` 낙관적 락은 재시도 비용이 발생하고 조회수 같은 통계성 필드에는 부적합하므로 채택하지 않는다.
- production 경로에서는 `Post.incrementViewCount()` 같은 엔티티 필드 증가를 사용하지 않고 `PostViewCountCommandService`/`PostRepository` 경로를 canonical write path로 둔다.
- 사용자별 중복 카운트 방지는 `activity/readpost`의 `first_read_posts(user_id, post_id)` 유니크 제약으로 처리한다.
- `ReadPostCommandService`는 `ReadPostFirstReadPolicy.markFirstRead()`가 성공한 경우에만 조회수를 증가시킨다.
- `markFirstRead()`는 duplicate key만 "이미 읽음"으로 번역하고, 조회수 증가가 실패하면 `ReadPostErrorCode.READ_POST_VIEW_COUNT_INCREMENT_FAILED`를 던져 `first_read_posts` 마킹과 `read_posts` 저장이 함께 롤백되도록 한다.

**누락된 도메인 메서드**

- `markAsEmbedded(LocalDateTime embeddedAt)` — 임베딩 완료 시각을 기록하는 명시적 메서드가 없다. 현재 `PostEmbeddingWriter`에서 직접 setter 방식으로 처리될 위험이 있다.

## 값 객체 후보

> 각 Aggregate 리팩터링 시점에 추출 여부를 판단한다. 추출 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| Aggregate | 필드 | VO 후보명 | 추출 이유 |
|---|---|---|---|
| `Post` | `summary`, `shortSummary` | `PostSummary` | `updateSummaries()` 단일 메서드로만 교체되는 두 필드를 VO로 묶으면 불변식이 명확해진다. |

## 도메인 이벤트

> 우선순위 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| 우선순위 | 이벤트 후보 | 영문 클래스명 | 발생 지점 | 주요 구독자 / 후속 처리 | 이유 |
|---|---|---|---|---|---|
| P0 | 신규 기술 게시글이 저장됨 | `TechnicalPostSaved` | `PostBatchWriter` | Summary/Embedding pipeline | 수집과 요약/색인을 이벤트로 분리하면 크롤링 파이프라인 결합도를 줄일 수 있다. |
| P0 | 기술 게시글 요약이 생성됨 | `TechnicalPostSummarized` | `PostSummaryProcessor`, `PostSummaryWriter` | Embedding/Indexing pipeline | 요약 완료 후 임베딩 생성이 가능해지는 핵심 상태 전이다. |
| P0 | 기술 게시글이 색인됨 | `TechnicalPostIndexed` | `PostEmbeddingWriter` | Search, Recommendation | 검색/추천 가능한 콘텐츠가 되었음을 나타내는 핵심 이벤트다. |

- 도입 상태: `TechnicalPostIndexed`는 1차 도입의 다음 후보다. 남은 핵심 이벤트는 검색/추천 콘텐츠 준비 완료를 명시하는 데 집중한다.

## 주요 근거 파일

- `src/main/java/com/techfork/post/domain/Post.java`
- `src/main/java/com/techfork/post/domain/PostKeyword.java`
- `src/main/java/com/techfork/post/application/command/PostViewCountCommandService.java`
- `src/main/java/com/techfork/post/infrastructure/PostRepository.java`
- `src/main/java/com/techfork/post/domain/projection/PostDocument.java`
- `src/main/java/com/techfork/post/domain/projection/ContentChunk.java`
- `src/main/java/com/techfork/post/application/batch/PostSummaryProcessor.java`
- `src/main/java/com/techfork/post/application/batch/PostEmbeddingProcessor.java`
