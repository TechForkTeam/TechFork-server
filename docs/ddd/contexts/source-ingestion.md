# Source / Ingestion

> 외부 기술 블로그 RSS를 수집하고, 신규 기술 게시글 후보를 내부 모델로 변환하는 바운디드 컨텍스트입니다.

## Owning packages

- `src/main/java/com/techfork/domain/source`

## 표준 용어

| 용어 | 코드상 표현 | 정의 |
|---|---|---|
| 기술 블로그 | `TechBlog` | 수집 대상이 되는 회사/조직의 기술 블로그 소스. `companyName`, `blogUrl`, `rssUrl`, `logoUrl`, `lastCrawledAt`을 가진다. |
| RSS 피드 | `rssUrl`, `RssFeedReader` | 기술 블로그에서 게시글 목록을 가져오는 외부 피드 |
| 피드 아이템 | `RssFeedItem` | RSS 엔트리를 내부 기술 게시글 후보로 변환한 DTO. 제목, URL, 본문, 정제 본문, 발행일, 회사명, 썸네일 등을 가진다. |
| 크롤링 | `CrawlingService`, `rssCrawlingJob` | 모든 기술 블로그의 RSS를 수집해 신규 기술 게시글을 저장하는 작업 |
| 신규 기술 게시글 판별 | `findExistingUrls`, URL dedup | 이미 저장된 URL은 제외하고 신규 URL만 기술 게시글로 저장하는 정책 |
| 크롤링 잡 | `rssCrawlingJob` | `fetchAndSaveRssStep → extractSummaryStep → embedAndIndexStep` 순서의 전체 파이프라인 |
| 요약·임베딩 잡 | `summaryAndEmbeddingJob` | 이미 저장된 기술 게시글에 대해 요약/임베딩만 수행하는 별도 배치 |
| 크롤링 실패 알림 | `WebhookNotificationService` | 크롤링 실패 시 외부 채널로 운영 알림을 전송하는 개념 |

## 경계 메모

- `TechBlog`는 **RSS 소스/출처 루트**다.
- `Post.company`는 Source 컨텍스트의 진실 원천이 아니라, `TechBlog.companyName`의 **비정규화 스냅샷**이다.
- 장기적으로 `Source → Post`는 동기 직접 호출보다 `TechnicalPostDiscovered` 이벤트로 느슨하게 연결하는 것이 목표다.

## 내부 glossary

| 내부 용어 | 코드상 표현 | 설명 |
|---|---|---|
| 마지막 크롤링 시각 | `lastCrawledAt` | 특정 기술 블로그가 마지막으로 성공 수집된 시각 |
| RSS 리더 | `RssFeedReader` | 외부 RSS를 읽어 `RssFeedItem` 목록으로 바꾸는 reader |
| 수집 step | `fetchAndSaveRssStep` | RSS 읽기와 신규 게시글 저장을 담당하는 배치 step |
| 실패 listener | `RssCrawlingJobListener` 계열 | 크롤링 실패 후 운영 알림/로그를 처리하는 후처리 지점 |

## 혼동 금지

- `기술 블로그`는 **콘텐츠 제공 출처**이고, `기술 게시글`은 **수집 결과 콘텐츠**다.
- `피드 아이템`은 Source 컨텍스트 내부 후보 모델이지, Post 컨텍스트의 aggregate가 아니다.
- `companyName`은 출처 표시명이지 독립 `Company` aggregate를 뜻하지 않는다.

## 금지 표현 / 권장 표현

| 금지/비권장 표현 | 권장 표현 | 이유 |
|---|---|---|
| 블로그 글 | 기술 게시글 / 피드 아이템 | Source에서는 수집 전 후보와 수집 후 콘텐츠를 구분해야 한다 |
| 회사 | 기술 블로그 / 출처명 | 현재 모델의 루트는 `Company`가 아니라 `TechBlog`다 |
| 크롤링된 Post | 신규 기술 게시글 후보 / 저장된 기술 게시글 | Source와 Post 컨텍스트 경계를 흐리지 않기 위해 |

## 애그리거트 / 불변식

### 요약

- **애그리거트 루트**: `TechBlog`
- **내부 엔티티 / 값 객체 / Projection**: `RssFeedItem`은 DTO/ACL 결과
- **트랜잭션 내 보장 불변식**: `blogUrl`과 `rssUrl`은 유일해야 한다. `lastCrawledAt`은 `markCrawled(LocalDateTime)`으로만 갱신된다. 기술 블로그는 RSS 수집 대상의 기준이다.
- **현재 코드 평가**: `TechBlog`가 Source 컨텍스트의 루트로 적절하다. **`markCrawled(LocalDateTime)` 도메인 메서드 누락** — 현재 Anemic Model 위험.

### `TechBlog`

- Source / Ingestion 컨텍스트의 루트.
- RSS 수집 대상의 기준이다.
- `companyName`은 기술 블로그의 표시명/출처명으로 사용된다.
- `Post.company`에 이 값을 복사해 두는 것은 조회/정렬/검색 편의를 위한 비정규화 스냅샷으로 본다.

**누락된 도메인 메서드**

- `markCrawled(LocalDateTime crawledAt)` — RSS 수집 완료 후 `lastCrawledAt`을 갱신하는 메서드가 없다. 현재 직접 필드 조작이 가능한 상태로 Anemic Model 위험이 있다. `CrawlingService`에서 호출하도록 추가 필요.

## 값 객체 후보

> 각 Aggregate 리팩터링 시점에 추출 여부를 판단한다. 추출 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| Aggregate | 필드 | VO 후보명 | 추출 이유 |
|---|---|---|---|
| `TechBlog` | `blogUrl`, `rssUrl` | `BlogUrl`, `RssUrl` | URL 형식 검증, 유일성 보장을 Aggregate 생성 시점에 VO 생성자로 위임할 수 있다. |

## 도메인 이벤트

> 우선순위 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| 우선순위 | 이벤트 후보 | 영문 클래스명 | 발생 지점 | 주요 구독자 / 후속 처리 | 이유 |
|---|---|---|---|---|---|
| P2 | RSS 크롤링이 요청됨 | `RssCrawlingRequested` | `CrawlingService.executeCrawling` | 운영 모니터링 | 운영 추적과 중복 실행 분석에 유용하다. |
| P2 | RSS 피드 수집에 실패함 | `RssFeedFetchFailed` | `RssFeedReader.fetchFeedSafely`, listener | 운영 알림, 운영 모니터링 | 운영 알림/장애 대응 이벤트다. |
| P3 | 기술 블로그가 등록됨 | `TechBlogRegistered` | `TechBlog.create` | 크롤링 스케줄 갱신 | 현재 초기 데이터 중심이라 낮은 우선순위지만 관리 기능이 생기면 중요해진다. |

## 주요 근거 파일

- `src/main/java/com/techfork/domain/source/entity/TechBlog.java`
- `src/main/java/com/techfork/domain/source/dto/RssFeedItem.java`
- `src/main/java/com/techfork/domain/source/batch/RssFeedReader.java`
- `src/main/java/com/techfork/domain/source/config/RssCrawlingJobConfig.java`
- `src/main/java/com/techfork/domain/source/service/CrawlingService.java`
