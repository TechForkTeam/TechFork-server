# User Account

> 사용자 계정, 온보딩, 관심사, 계정 프로필을 다루는 개념적 바운디드 컨텍스트입니다.  
> 현재 구현은 `useraccount`로 분리되어 있으며, `Personalization Profile`과 물리적으로도 구분됩니다.

## Owning packages

- `src/main/java/com/techfork/useraccount`

## 표준 용어

| 용어 | 코드상 표현 | 정의 |
|---|---|---|
| 사용자 | `User` | 서비스를 사용하는 주체 |
| 소셜 사용자 | `createSocialUser`, `SocialType` | Kakao/Apple 등 외부 인증 제공자로부터 생성된 사용자 |
| 소셜 타입 | `SocialType` | `KAKAO`, `APPLE` |
| 회원 상태 | `UserStatus` | `PENDING`, `ACTIVE`, `WITHDRAWN` |
| 대기 사용자 | `PENDING` | 온보딩 미완료 상태 |
| 활성 사용자 | `ACTIVE` | 온보딩 완료 상태 |
| 탈퇴 사용자 | `WITHDRAWN` | 탈퇴 완료 상태. 개인정보는 null 처리된다. |
| 온보딩 | `completeOnboarding` | 닉네임, 이메일, 설명, 관심사를 저장하고 사용자를 활성화하는 절차 |
| 관심 카테고리 | `EInterestCategory`, `UserInterestCategory` | 사용자가 선택한 기술 분야 |
| 관심 키워드 | `EInterestKeyword`, `UserInterestKeyword` | 카테고리에 속한 구체 기술 키워드 |
| 계정 프로필 | `nickName`, `description`, `profileImage` | 사용자에게 보이는 기본 프로필 정보 |

## 내부 glossary

| 내부 용어 | 코드상 표현 | 설명 |
|---|---|---|
| 사용자 루트 | `User` | 계정/상태/기본 프로필/관심사를 소유하는 aggregate root |
| 온보딩 완료 커맨드 | `UserCommandService.completeOnboarding` | 계정 정보 저장 + 관심사 저장 + 활성화 후 `OnboardingCompletedEvent`를 발행하는 흐름 |
| 관심사 교체 커맨드 | `InterestCommandService.updateUserInterests` | 관심사 전체를 갈아끼운 뒤 `UserInterestsChangedEvent`를 발행하는 흐름 |
| 계정 프로필 수정 | `UserCommandService.updateAccountProfile` | 닉네임/자기소개 수정 흐름 |
| 탈퇴 처리 | `User.withdraw()` | 개인정보 익명화와 상태 변경을 수행하고 `UserWithdrawnEvent`를 발행하는 흐름 |
| 사용자 계정 이벤트 | `OnboardingCompletedEvent`, `UserInterestsChangedEvent`, `UserWithdrawnEvent` | User Account 상태 변화 이후 다른 컨텍스트 후처리를 연결하는 application event |

## 혼동 금지

- `계정 프로필`은 UI에서 보이는 사용자 정보이고, `개인화 프로필`은 검색/추천 입력 모델이다.
- `관심사`는 User Account가 소유하는 입력 데이터다. 다만 그 데이터는 Personalization Profile 생성의 재료로도 사용된다.
- User Account는 Personalization Profile/Auth 후처리 서비스를 직접 호출하지 않고 application event를 발행한다.
- Auth / Security가 다루는 `UserPrincipal`은 User Account aggregate 그 자체가 아니다.

## 금지 표현 / 권장 표현

| 금지/비권장 표현 | 권장 표현 | 이유 |
|---|---|---|
| 프로필 | 계정 프로필 | 개인화 프로필과 구분해야 한다 |
| 유저 정보 | 사용자 계정 정보 | 계정/인증/개인화 의미를 분리하기 위해 |
| 온보딩 프로필 | 온보딩 / 계정 프로필 | 온보딩 절차와 프로필 개념을 분리하기 위해 |
| 관심사 프로필 | 관심사 | 입력 데이터와 파생 모델을 섞지 않기 위해 |

## 애그리거트 / 불변식

### 요약

- **애그리거트 루트**: `User`
- **내부 엔티티 / 값 객체 / Projection**: `UserInterestCategory`, `UserInterestKeyword`
- **트랜잭션 내 보장 불변식**: `socialType + socialId` 조합은 유일해야 한다. 상태 전이는 `PENDING → ACTIVE → WITHDRAWN → PENDING(재활성화)` 경로만 허용된다. 관심 키워드는 반드시 선택된 관심 카테고리에 속해야 한다. 관심사 교체는 `replaceInterests()`로 단일 트랜잭션 내 불변식 검증과 함께 처리된다.
- **현재 코드 평가**: `User`가 루트다. 계정/온보딩/관심사 불변식을 소유한다. 관심사 교체의 불변식 검증은 `replaceInterests()`가 `User` 안에서 수행한다.

### `User` / User Account

- User Account 컨텍스트의 핵심 루트.
- `UserInterestCategory`, `UserInterestKeyword`를 소유한다.
- 관심 키워드는 반드시 선택한 관심 카테고리에 속해야 한다.

**상태 전이 규칙**

```
createSocialUser() → PENDING
     ↓ completeOnboarding (updateUser)
   ACTIVE
     ↓ withdraw()
 WITHDRAWN
     ↓ reactivate()
   PENDING
```

- `WITHDRAWN` 상태 사용자는 개인정보가 null 처리된다 (`nickName`, `email`, `profileImage`, `description`).
- `ACTIVE` 상태가 아닌 사용자는 개인화 프로필 생성, 추천, 검색 결과 조회 시 차단된다.

**최근 정리된 도메인 메서드**

- `replaceInterests(List<UserInterestSelection> interests)` — 관심사 교체 시 "키워드는 선택된 카테고리에 속해야 한다"는 불변식을 `User` aggregate 내부에서 검증하고 단일 트랜잭션으로 처리한다.
- `UserInterestSelection`은 application input DTO가 아니라 도메인 값 객체로, 선택된 카테고리와 키워드 목록을 `User` aggregate에 전달하는 published 내부 언어 역할을 한다.

## 값 객체 후보

> 각 Aggregate 리팩터링 시점에 추출 여부를 판단한다. 추출 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| Aggregate | 필드 | VO 후보명 | 추출 이유 |
|---|---|---|---|
| `User` | `socialType + socialId` 조합 | `SocialIdentity` | 두 필드가 항상 함께 쓰이고, 조합 유일성이 불변식이다. VO로 묶으면 `equals`/유일성 검증이 명확해진다. |
| `User` | `nickName`, `email`, `profileImage`, `description` | `AccountProfile` | 계정 프로필 수정(`updateProfile()`)과 탈퇴 시 null 처리(`withdraw()`)가 같은 필드 묶음에 적용된다. |

## 도메인 이벤트

> 우선순위 기준은 [`cross-cutting.md`](../cross-cutting.md)를 따른다.

| 우선순위 | 이벤트 후보 | 영문 클래스명 | 발생 지점 | 주요 구독자 / 후속 처리 | 이유 |
|---|---|---|---|---|---|
| P0 | 온보딩이 완료됨 | `OnboardingCompletedEvent` | `UserCommandService.completeOnboarding` | 개인화 프로필 생성, 인증 캐시 무효화 | 사용자 상태가 ACTIVE가 되고 관심사가 저장되어 개인화 프로필 생성이 가능해진다. 현재 `AFTER_COMMIT` 리스너로 처리한다. |
| P0 | 사용자 관심사가 변경됨 | `UserInterestsChangedEvent` | `InterestCommandService.updateUserInterests` | 개인화 프로필 재생성 | 관심사 변경과 개인화 프로필 재생성을 분리했다. 현재 `AFTER_COMMIT` 리스너로 처리한다. |
| P2 | 사용자가 재활성화됨 | `UserReactivatedEvent` | `UserAuthAccountService.reactivateIfWithdrawn` | 인증 캐시 무효화 | 탈퇴 사용자가 다시 로그인하면 `PENDING`으로 돌아가므로 인증 캐시를 비워야 한다. `AFTER_COMMIT` 리스너로 처리한다. |
| P2 | 사용자가 탈퇴함 | `UserWithdrawnEvent` | `UserCommandService.withdrawUser` / `User.withdraw` | 인증 캐시 제거, 개인정보 정리, 알림 토큰 정리 | 개인정보 정리, 토큰 무효화, 알림 토큰 비활성화와 연결된다. 인증 캐시 제거는 보안 민감 후처리라 `BEFORE_COMMIT + AFTER_COMMIT`으로 처리한다. |

- 도입 상태: `OnboardingCompletedEvent`, `UserInterestsChangedEvent`, `UserWithdrawnEvent`, `UserReactivatedEvent`는 도입이 완료되었다. Personalization Profile과 Auth / Security 후처리는 이 이벤트로 분리되어 있다.

## 주요 근거 파일

- `src/main/java/com/techfork/useraccount/domain/User.java`
- `src/main/java/com/techfork/useraccount/domain/enums/UserStatus.java`
- `src/main/java/com/techfork/useraccount/domain/enums/EInterestCategory.java`
- `src/main/java/com/techfork/useraccount/domain/enums/EInterestKeyword.java`
- `src/main/java/com/techfork/useraccount/application/command/UserCommandService.java`
- `src/main/java/com/techfork/useraccount/application/command/InterestCommandService.java`
- `src/main/java/com/techfork/useraccount/application/event/`
- `src/main/java/com/techfork/useraccount/presentation/OnboardingController.java`
- `src/main/java/com/techfork/useraccount/presentation/UserController.java`
