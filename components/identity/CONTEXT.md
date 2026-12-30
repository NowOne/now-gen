# now-login CONTEXT

> 배포 예시에는 과거의 독립 서버 구성이 포함되어 있다. 현재 프로젝트와 실행 경로는 [모듈 안내](../../docs/now-gen/ref/now-login.md)와 [관리자 서버 구성](../../docs/now-gen/architecture.md)을 기준으로 확인한다.

## 1. 도메인 목적

`now-login`은 사용자 로그인 검증과 로그인한 사용자 정보 관리를 담당한다. 로그인 사용자 정보, 로그인 정책, 인증 상태, 저장소 접근, GraphQL API, WebMVC 연동 계층을 도메인 내부 모듈로 분리해 제공한다.

현재 범위에서 `now-login`은 토큰 발급 도메인이 아니다. `now-cm-token`, `now-cm-token-jwt` 등 `now-cm` 소속 클래스는 모든 도메인이 사용할 수 있는 유틸리티/편의 클래스이며, 실제 토큰 발급 정책과 발급 행위는 향후 별도 도메인에서 정의한다.

`LoginInUser.sessionId`는 외부 토큰/세션 계층이 발급한 식별자를 참조할 수 있는 값일 뿐, `now-login`이 세션 생명주기 전체를 소유한다는 의미가 아니다.

`now-login`은 로그인 검증과 인증 상태 갱신 후 `LOGIN_SUCCESS` 결과 또는 이벤트를 생성할 수 있다. 최종 토큰 발급, refresh token 발급/저장, session 생성은 `LOGIN_SUCCESS` 이후 별도 토큰/세션 계층에서 수행한다.

토큰/세션 발급 책임 경계는 `docs/now-gen/requirements/decisions.md`에 고정한다.

`LOGIN_SUCCESS` 이벤트를 발행할 경우 이벤트 payload에는 비밀번호, 비밀번호 hash, OTP, token, refresh token, secret, 상세 실패 reason 전체, 과도한 개인정보를 포함하지 않는다. 이벤트는 후속 처리를 시작하기 위한 신호이며 보안 정보를 전달하는 통로가 아니다.

`LOGIN_SUCCESS` 이벤트 payload의 허용 필드는 최소화한다. 기본 허용 후보는 `eventId`, `tenantId`, `loginUserId`, `loginid`, `occurredAt`, `authMethod`, `clientInfoSummary`, `result`, `correlationId`다. `clientInfoSummary`는 원본 IP/user-agent 전체가 아니라 정책에 맞게 최소화 또는 마스킹된 값으로 둔다.

`LOGIN_SUCCESS` 이벤트는 outbox 패턴으로 발행한다. 로그인 성공 상태 갱신, `LoginInUser` 생성, `loggedCount + 1`, outbox event 저장을 하나의 DB 트랜잭션으로 처리한다. 실제 이벤트 발행은 트랜잭션 commit 이후 outbox publisher가 비동기로 수행한다. 같은 `loginAttemptId` 또는 멱등키에 대해 outbox event도 중복 생성되지 않도록 unique 제약을 둔다.

로그인 실패 이벤트를 발행하는 경우 외부 연동용 이벤트에는 상세 reason을 포함하지 않는다. 상세 reason은 내부 audit/error log에만 남긴다. 외부 연동용 실패 이벤트에는 `result = LOGIN_FAILED`, `reasonCategory = GENERIC_FAILURE` 또는 `POLICY_BLOCKED` 수준의 최소 분류만 허용한다.

로그인 실패 이벤트는 모든 실패마다 실시간 발행하지 않는다. 초기 기본 정책은 내부 audit 저장과 내부 error/security log 기록이다. 보안관제 연동, 임계치 초과 알림 등 명확한 요구가 생긴 경우에만 실패 이벤트 발행을 선택적으로 켠다.

이 문서는 `now-login` 도메인을 이해하기 위한 초안이며, 현재 소스 구조와 그릴링 세션에서 확인된 아키텍처 의도를 기준으로 작성한다.

## 2. 읽기 전제

`now-login` 작업 전에는 다음 순서로 문서를 읽는다.

```text
1. AGENTS.md
2. GLOSSARY-MAP.md
3. aiworks/tech/project_macro_overview_20260626.md
4. platform/GLOSSARY.md                 # 작성 예정: 공통 기술 기반
5. adapters/integration/GLOSSARY.md              # 작성 예정: 공통 InterService/facade 규칙
6. components/identity/GLOSSARY.md
7. 필요 시 components/authorization/GLOSSARY.md         # 권한/역할 연동 시
8. 필요 시 solutions/admin/GLOSSARY.md # 서버 조합/배포 변경 시
```

문서가 아직 없으면 소스와 Gradle 의존성을 기준으로 판단하고, 불명확한 설계 의도는 문서화 필요 항목으로 남긴다.

## 3. 핵심 용어

| 용어 | 의미 |
| --- | --- |
| 로그인 도메인 | 사용자 로그인과 인증에 필요한 도메인 기능 묶음 |
| LoginUserInfo | 로그인 사용자 정보의 중심 DTO/도메인 데이터 |
| LoginInUser | 실제 인증 세션이 아니라 `now-login` 내부의 로그인 접속 상태다. 중복 로그인 제어, 디바이스별 유효 접속 조회, 만료 표시, 로그인 카운트 보정에 사용한다. |
| Service | 로그인 도메인의 비즈니스 서비스 계약 |
| Persistence | 로그인 데이터 저장소 접근 추상화 |
| JPA Adapter | 모놀리식 또는 같은 프로세스 내 DB 접근용 repository adapter |
| REST Adapter | repository를 별도 서버로 분리했을 때 원격 repository를 REST로 호출하는 adapter |
| InterService | 실제 응용 단계에서 여러 도메인을 묶어 facade처럼 사용하는 공통 interface/service |
| GraphQL 통합 schema | `now-login-graphql/src/main/resources/graphqlall/login`의 로그인 계약 |
| tenant별 로그인 정책 | tenant schema에 저장되는 tenant 단위 전역 로그인 정책 |
| 공통 infra 로그인 정보 | 로그인 성공 전 tenant 식별에 필요한 `loginid -> tenant` 매핑과 기본 로그인 사용자 정보 |
| LOGIN_ID | 로그인 시작 단계에서 사용자를 식별하는 고유값이다. `user_id`는 LOGIN_ID로 인정하며, 고유값이어야 한다. |
| 인증 상태 | 실패 횟수, 잠금 상태 등 tenant schema에 저장되는 로그인 상태 정보 |
| config cache | tenant별 로그인 정책을 짧게 보관하는 cache. 이벤트 무효화와 TTL fallback을 함께 사용한다. |
| lockedYn | `Y`이면 계정 잠김, `N`이면 잠금 해제 상태를 의미한다. |
| lockedTime | 계정이 잠긴 시각이다. 잠금 만료 시각이 아니다. |
| twoFactorYn | 사용자 계정의 2FA 활성화 설정이다. 로그인 시도별 2FA 진행 상태가 아니다. |

## 4. 도메인 경계

`now-login`은 로그인과 인증 흐름에 필요한 내부 도메인 기능을 소유한다.

### 포함한다

- 로그인 사용자 정보 DTO와 관련 요청/응답 모델
- 로그인 아이디 규칙과 전역 유일성 정책
- 로그인 검증 절차
- 로그인 정책: 계정 잠금, 실패 횟수, 접속 가능 시간, 2FA 필요 여부 판단
- 로그인 인증 상태 저장
- 로그인 사용자 정보 service 계약과 기본 구현
- 로그인 사용자 정보 repository 추상화
- JPA 기반 repository adapter
- REST 기반 repository adapter
- GraphQL service/controller 계층
- WebMVC 연동 계층
- 로그인 도메인 단독 실행 또는 repository 서버 분리를 위한 서버 모듈

### 포함하지 않는다

- 여러 도메인을 조합하는 facade 책임
- 타 도메인의 내부 Service 직접 참조
- 역할/권한 도메인의 정책 소유
- 전체 GraphQL schema의 최종 소유권
- 토큰 발급 정책과 실제 토큰 발급 행위
- 2FA 인증 수단 자체의 발송/검증 구현

여러 도메인을 조합해야 하는 facade 성격의 interface와 구현체는 `now-inter`에 둔다. `now-login`은 2FA 필요 여부와 인증 상태는 판단할 수 있지만, OTP/SMS/email/push 같은 2FA 인증 수단 자체는 향후 별도 도메인 또는 공통 모듈로 분리한다.

2FA가 필요한 경우 `now-login`은 로그인 결과를 `PENDING_2FA` 같은 중간 상태로 반환할 수 있고, 2FA 진행 상태 또는 challenge 참조를 인증 상태에 저장할 수 있다. 단, OTP 생성, SMS/email/push 발송, OTP 검증, recovery code 관리는 `now-login` 범위 밖이다.

`twoFactorYn`은 사용자 계정의 2FA 활성화 설정이다. 로그인 시도별 상태는 `PASSWORD_VERIFIED`, `PENDING_2FA`, `LOGIN_SUCCESS` 같은 로그인 결과 또는 인증 상태로 별도 표현한다. `twoFactorYn = Y`이고 tenant 정책상 2FA가 필요한 경우, 비밀번호 검증 성공 후 바로 `LOGIN_SUCCESS`가 아니라 `PENDING_2FA`를 반환한다. 2FA challenge 식별자나 만료 시간은 `twoFactorYn`에 넣지 않는다. 초기에는 별도 모델이 없으면 응답 payload의 challenge reference 또는 향후 `LoginAuthState` 확장으로 처리한다.

2FA가 필요한 로그인에서는 비밀번호 검증 성공 후에도 최종 로그인 성공으로 보지 않는다. 이 단계에서는 `PENDING_2FA` audit을 남기고, 별도 2FA 검증이 완료된 후에만 `LOGIN_SUCCESS`로 본다. 토큰 또는 세션 발급도 최종 `LOGIN_SUCCESS` 이후에만 가능하다.

2FA가 필요한 경우 `lastLoginTime`, `preLoginTime`, `loggedCount` 증가, `LoginInUser` 생성, `LOGIN_SUCCESS` 이벤트 발행은 모두 2FA 검증 완료 이후에만 수행한다. 비밀번호 검증 성공 시점에는 `passwordFailedAttemptCount`만 초기화하고 `PENDING_2FA` audit을 남긴다. 2FA를 완료하지 않거나 challenge가 만료되면 최종 로그인 성공으로 보지 않으며 세션 또는 로그인 접속 상태도 만들지 않는다.

로그인 결과의 표준 내부 상태는 최소한 다음을 사용한다.

- `LOGIN_FAILED`: 로그인 실패. 외부에는 일반 로그인 실패로 응답한다.
- `PASSWORD_VERIFIED`: 비밀번호 검증은 통과했지만 아직 최종 로그인 성공은 아니다.
- `PENDING_2FA`: 2FA 검증 대기 상태다.
- `LOGIN_SUCCESS`: 최종 로그인 성공이다.

내부 상태와 reason code를 외부 응답에 그대로 노출할지는 API별로 제한한다.

GraphQL/Web 응답에서는 `LOGIN_FAILED`의 세부 reason code를 기본적으로 숨긴다. `PASSWORD_MISMATCH`, `LOGIN_ID_NOT_FOUND`, `TENANT_NOT_FOUND`, `ACCOUNT_LOCKED` 등은 외부에는 일반 로그인 실패로 응답한다. 반면 `PENDING_2FA`처럼 사용자가 다음 행동을 해야 하는 상태는 제한적으로 노출할 수 있다.

`ACCOUNT_LOCKED`도 기본 정책은 외부에 숨긴다. 운영 또는 UX 요구가 있는 경우 tenant login config의 선택 정책으로 제한된 잠금 안내를 노출할 수 있다.

## 5. Gradle 멀티모듈 레이어 구조

### 5.1 레이어별 책임

[로그인 모듈 안내](../../docs/now-gen/ref/now-login.md)에 하위 프로젝트별 책임과 코드, 테스트 위치를 정리한다. [관리자 서버](../../docs/now-gen/architecture.md)는 기본 JPA 엔티티를 사용하고 별도 스키마용 엔티티를 제외한다.

### 5.2 의존 방향 원칙

컴파일할 때는 GraphQL, 업무 구현과 저장 어댑터가 모두 같은 계약을 참조한다. 관리자는 `now-login-starter`를 런타임에 추가한다.

```text
now-login-graphql         → now-login-api
now-login-application     → now-login-api
now-login-persistence-jpa → now-login-api
```

도메인 내부 `Service`는 타 도메인의 내부 `Service`를 직접 참조하지 않는다. 여러 도메인을 묶는 응용 단계의 facade는 `now-inter`에 둔다.

## 6. now-inter 사용 원칙

`now-inter`는 GraphQL service 및 실제 응용 단계에서 사용하는 공통 interface와 구현체를 모아두는 프로젝트다. 여러 도메인의 `InterService`를 다시 묶어 facade로 사용할 수 있다.

`now-login`에서의 원칙은 다음과 같다.

1. `now-inter`는 여러 도메인을 조합하는 응용 facade 계층으로 사용한다.
2. `now-inter`에서는 다른 도메인의 `InterService`만 참조할 수 있다.
3. 도메인 내부 `Service` 계층에서는 `now-inter`를 참조하지 않는다.
4. 도메인 내부 `Service`가 타 도메인 내부 `Service`를 직접 참조하는 것도 금지한다.
5. GraphQL service 구현에서 응용 facade가 필요할 경우 `now-inter:login-support` 참조는 허용하되, 이 의존성이 도메인 service 내부로 내려가지 않도록 한다.

`now-login-graphql`은 [로그인 전용 연동 계약](../../platform/security/login-support/build.gradle)을 통해 필요한 설정과 사용자 정보를 요청한다. `now-login-application`은 이 모듈을 참조하지 않는다.

## 7. Persistence 전략

현재 구현은 JPA 어댑터다. REST 어댑터는 별도 서버가 필요할 때의 설계 예시다.

### 7.1 JPA Adapter

JPA adapter는 모놀리식 구성 또는 같은 서버 프로세스에서 DB에 직접 접근할 때 사용한다.

```text
now-login-application
→ now-login-api의 저장소 인터페이스 호출
→ Spring이 주입한 now-login-persistence-jpa 구현
→ DB
```

### 7.2 REST Adapter

> 다음은 저장소를 별도 서버로 분리할 경우의 설계 예시다. 현재 Gradle 등록 목록에는 로그인 REST 어댑터와 전용 서버가 없다.

REST adapter는 각 도메인의 repository를 단독 서버로 실행하고, service가 해당 repository를 REST 방식으로 호출해야 할 때 사용한다.

예를 들어 로그인 정보 repository만 별도 서버로 분리하고 싶을 때, service는 공통 서버에 남고 repository 호출만 REST adapter를 통해 원격 서버로 위임한다.

```text
공통 서버의 now-login-application
→ now-login-persistence-rest
→ HTTP REST
→ repository 단독 서버의 now-login-persistence-rest-controller
→ now-login-persistence-jpa
→ DB
```

### 7.3 모놀리식에서의 REST Adapter 사용 금지

모놀리식 구성에서는 REST adapter를 사용하지 않는다. 모놀리식 구성은 JPA adapter를 통해 직접 repository에 접근한다.

서버 조합 문서에서는 다음을 명확히 구분해야 한다.

- 모놀리식 서버: service + JPA adapter 사용
- repository 분리 서버: service 서버는 REST adapter 사용, repository 서버는 REST controller + JPA adapter 사용

## 8. GraphQL 스키마 관리

[로그인 스키마](graphql/src/main/resources/graphqlall/login)는 `now-login-graphql`에서 관리한다. [관리자 실행 설정](../../docs/now-gen/web.md)은 선택한 업무 JAR들의 `graphqlall` 아래에서 공통 타입과 각 업무의 필드를 읽는다.

1. 스키마 변경 시 [필드별 컨트롤러](../../docs/now-gen/ref/login.md), 서비스 구현, 입력과 응답을 함께 확인한다.
2. 실행 앱과 테스트가 같은 원본을 참조하도록 한다. 앱별 사본이나 별도 `graphql/` 디렉터리를 만들지 않는다.

## 9. 로그인 판정과 데이터 책임

### 9.1 데이터 저장 책임

`now-login`의 로그인 데이터는 공통 infra와 tenant schema로 나뉜다.

| 위치 | 책임 |
| --- | --- |
| 공통 infra DB | `loginid -> tenant` 매핑, 기본 로그인 사용자 정보 |
| tenant schema | tenant별 login config, 로그인 인증 상태 |

`loginid`는 전역 유일 키로 강제한다. 최종 보장은 공통 infra DB의 `loginid` 단일 컬럼 unique index가 담당한다. 로그인 아이디 생성 규칙은 `now-login`이 소유하며, 생성/변경은 `now-login-api`를 통해서만 수행한다.

`loginid` 전역 유일성과 공통 infra DB의 tenant 해석 책임은 `docs/now-gen/requirements/decisions.md`에 고정한다.

tenant는 로그인 요청의 `loginid`로 먼저 식별한다. tenant 식별 실패 또는 공통 infra 장애는 fail-closed로 처리해 로그인을 거부한다. 외부 응답은 tenant 없음, 사용자 없음, infra 장애를 구분하지 않고 일반 로그인 실패로 숨기며, 내부 audit/error log에는 상세 reason code를 남긴다.

### 9.2 로그인 판정 순서

로그인 판정 순서는 다음을 기준으로 한다.

```text
1. loginid 형식 검증
2. 공통 infra에서 loginid로 tenant + 기본 로그인 사용자 정보 조회
3. infra 조회 실패 또는 사용자 없음이면 외부에는 일반 로그인 실패 응답
4. tenant schema 선택
5. tenant별 login config cache 조회/lazy load
6. tenant별 인증 상태 조회
7. 사전 정책 확인: 잠금 상태, 접속 가능 시간, 로그인 허용 여부
8. 비밀번호 검증
9. 실패 횟수 증가 또는 성공 시 초기화
10. 2FA 필요 여부 판단
11. 로그인 결과 저장 및 audit 처리
```

실패 횟수는 비밀번호 검증 단계까지 도달한 실패에만 증가시킨다. 대표적으로 `PASSWORD_MISMATCH`는 실패 횟수를 증가시키지만, `LOGIN_ID_NOT_FOUND`, `TENANT_NOT_FOUND`, `INFRA_UNAVAILABLE`, `ACCOUNT_LOCKED`, `LOGIN_TIME_NOT_ALLOWED`, `LOGIN_DISABLED_BY_POLICY`는 실패 횟수를 증가시키지 않는다. 단, audit에는 모두 남긴다.

존재하지 않는 LOGIN_ID 실패와 존재하는 LOGIN_ID의 비밀번호 실패는 외부 응답에서 동일한 일반 로그인 실패로 보이게 한다. 존재하지 않는 LOGIN_ID도 dummy password verification 또는 일정한 지연 전략을 적용해 타이밍 차이를 줄인다. 실패 횟수 증가는 대상 계정이 식별되고 비밀번호 검증 단계까지 도달한 `PASSWORD_MISMATCH`에만 적용한다. 존재하지 않는 LOGIN_ID는 실패 횟수를 증가시키지 않고 audit/security log에 `LOGIN_ID_NOT_FOUND`로만 남긴다.

2FA 실패 횟수는 비밀번호 실패 횟수와 분리해 별도 카운터로 관리한다. 기본 모델은 `passwordFailedAttemptCount`와 `mfaFailedAttemptCount`를 구분한다. 비밀번호 실패 초과는 계정 잠금으로 이어질 수 있고, 2FA 실패 초과는 해당 challenge 만료 또는 추가 인증 차단으로 처리한다. tenant 정책에 따라 2FA 실패 초과를 계정 잠금으로 확대할 수 있다.

비밀번호 검증에 성공하면 2FA 완료 여부와 관계없이 `passwordFailedAttemptCount`는 즉시 초기화한다. 2FA가 필요한 경우 이후 실패는 `mfaFailedAttemptCount`에 반영하고, 2FA 성공 시 `mfaFailedAttemptCount`를 초기화한다.

동시 로그인 시도에서 실패 횟수와 잠금 상태 갱신은 원자성을 보장해야 한다. 비밀번호 실패 시 `failedAttemptCount = failedAttemptCount + 1`과 threshold 도달 시 `lockedYn = Y`, `lockedTime = now` 설정은 하나의 transaction 또는 조건부 update로 처리한다. 인증 상태 모델을 분리할 경우 `LoginAuthState`에는 version 필드 또는 조건부 update 전략을 둔다.

초기 구현은 별도 `LoginAuthState`가 없으므로 `LoginUserInfo`에 대해 현재 잠금 상태, version 또는 카운트 조건을 포함한 DB 조건부 update 또는 optimistic lock을 사용한다. `passFailCount = passFailCount + 1`과 threshold 도달 시 `lockedYn = Y`, `lockedTime = now` 설정은 하나의 트랜잭션에서 처리한다. 조건부 update가 0건이면 최신 상태를 다시 읽고 로그인 정책을 재판정한다. 애플리케이션 레벨 `synchronized` 또는 분산 lock은 초기 기본 전략으로 사용하지 않는다.

계정 잠금 해제는 자동 만료를 기본으로 한다. `lockedTime`은 잠긴 시각이므로 tenant 로그인 정책의 잠금 유지 시간과 함께 잠금 만료 여부를 계산한다. 별도 배치 없이 로그인 시점에 lazy unlock할 수 있다. 관리자 수동 해제는 별도 운영 API로 제공하고, `now-am/security filter`에서 권한을 사전 검증하며 audit을 필수로 남긴다.

계정 잠금 유지 시간은 tenant별 로그인 정책의 `accountLockDurationSeconds` 값으로 가져온다. config 조회 실패 시에는 보수적 기본값을 사용하며, 초기 기본값은 30분이다. `lockedYn = Y`이고 `now < lockedTime + accountLockDuration`이면 잠금 상태다. `now >= lockedTime + accountLockDuration`이면 로그인 시점에 lazy unlock 후 일반 로그인 판정을 계속한다. 영구 잠금은 초기 범위에서 지원하지 않고, 필요 시 별도 `lockType` 또는 `lockReason` 모델을 추가한다.

`lockedTime + 잠금 유지 시간`이 지난 뒤 첫 로그인 시도는 잠금 만료로 간주한 뒤 일반 로그인 시도로 처리한다. 잠금 만료 시 이전 실패 횟수는 초기화하고 새 카운트로 시작한다. 따라서 잠금 만료 직후 비밀번호가 틀리면 `passwordFailedAttemptCount`를 새로 증가시키고, threshold에 다시 도달하면 계정을 다시 잠근다.

관리자 수동 잠금 해제 시에는 `passwordFailedAttemptCount`, `mfaFailedAttemptCount`, `lockedYn`, `lockedTime`을 모두 초기화한다. 필요 시 `lockReason`은 `null` 또는 `UNLOCKED_BY_ADMIN`으로 남긴다. 이 운영 행위는 `ADMIN_UNLOCK_ACCOUNT` audit으로 기록하고, 요청 관리자, 대상 로그인 사용자, tenant, 발생 시각, 사유/comment를 남긴다.

내부 reason code는 audit/error log에 남기되 GraphQL/Web 응답에는 노출하지 않는다. 예시는 다음과 같다.

- `LOGIN_ID_NOT_FOUND`
- `INFRA_UNAVAILABLE`
- `TENANT_NOT_FOUND`
- `PASSWORD_MISMATCH`
- `ACCOUNT_LOCKED`
- `CONFIG_FALLBACK_USED`

인증 판정 실패는 비즈니스 결과이므로 예외가 아니라 정상 응답 객체로 반환한다. 외부 응답에는 `result = LOGIN_FAILED`와 일반 로그인 실패 메시지만 포함하고 세부 reason code는 포함하지 않는다. 시스템 장애, DB 장애, config service 장애 중 fallback 불가 상황, 데이터 정합성 오류(`LOGIN_ID_AMBIGUOUS`)는 예외 파이프라인으로 보낸다. 단, 외부 응답에서는 보안상 상세 원인을 숨기고 일반 실패 또는 일시적 오류로 매핑한다. 내부 audit/error log에는 `reasonCode`, `correlationId`, `tenantId`, masked 또는 hashed `loginId`를 남긴다.

`LOGIN_ID_AMBIGUOUS` 같은 내부 데이터 정합성 오류는 외부에 일반 로그인 실패가 아니라 “일시적으로 로그인할 수 없음”으로 매핑한다. 사용자의 비밀번호 문제가 아니므로 반복 입력을 유도하지 않는다. HTTP, GraphQL, Web 표현은 채널별로 다를 수 있지만 사용자 메시지는 “잠시 후 다시 시도하거나 관리자에게 문의” 수준으로 제한한다. 내부에는 `LOGIN_ID_AMBIGUOUS`를 error severity로 기록하고 운영 알림 대상으로 둔다. 이 경우 실패 횟수는 증가시키지 않는다.

### 9.3 인증 상태 모델

현재는 `LoginUserInfo` 중심으로 저장한다. 실패 횟수, 잠금, 2FA 상태 등 인증 상태는 초기 범위에서 `LoginUserInfo`에 두되, 인증 상태 갱신 빈도와 동시성 요구가 커지면 별도 모델로 분리한다.

분리 기준은 다음과 같다.

1. 실패 횟수, 잠금 상태, 마지막 실패 시각이 독립적으로 자주 갱신된다.
2. 로그인 사용자 기본 정보보다 인증 상태 갱신 빈도가 훨씬 높다.
3. 2FA challenge/session 상태가 추가된다.
4. 로그인 시도 이력과 현재 인증 상태를 분리해야 한다.
5. 동시 로그인 시도에서 상태 update lock 또는 optimistic lock이 중요해진다.

분리 후보 모델은 `LoginAuthState`, `LoginAttemptHistory`다.

`LoginAttemptHistory`는 감사/audit 목적의 append-only 기록으로 본다. 현재 로그인 가능 여부 판단은 `LoginUserInfo` 또는 향후 `LoginAuthState` 같은 현재 상태 모델에서 수행한다. 로그인 판정 시 매번 전체 이력을 집계해 실패 횟수를 계산하지 않는다.

현재 상태는 빠른 조회와 갱신을 우선하고, 이력은 사후 추적과 보안 감사 목적을 우선한다. 따라서 이력 저장 실패 정책과 현재 상태 갱신 실패 정책은 서로 다를 수 있다.

`loggedCount`는 빠른 정책 판단을 위한 파생 상태로 보되, 변경 트랜잭션에서는 가능한 한 강하게 갱신한다. `LoginInUser` 생성 성공과 `loggedCount + 1`은 같은 응용 트랜잭션에서 처리한다. `LoginInUser` 만료 성공과 `loggedCount - 1`도 같은 응용 트랜잭션에서 처리한다. 다만 장애, 재시도, 동시성으로 drift가 생길 수 있으므로 `loggedCount`는 음수가 될 수 없고, 주기적 또는 요청 시점 보정 로직으로 유효 `LoginInUser` 개수와 맞출 수 있어야 한다. 중복 로그인 차단 같은 보안 정책에서는 가능하면 `loggedCount` 단독 판단이 아니라 유효 `LoginInUser` 조회 결과를 함께 사용한다.

로그인 성공 완료 요청에는 `loginAttemptId` 또는 `correlationId` 기반 멱등키를 둔다. 같은 멱등키로 이미 `LoginInUser`가 생성되어 있으면 새로 생성하지 않고 기존 결과를 반환한다. `loggedCount + 1`도 최초 생성 시 한 번만 수행한다. 2FA 완료 처리도 동일한 멱등키를 사용해 중복 완료 요청이 `LOGIN_SUCCESS` 이벤트와 `LoginInUser` 생성을 반복하지 않도록 한다. DB에는 멱등키 또는 `(userOid, deviceId, loginAttemptId)`에 unique 제약을 둬 최종 보장한다.

`LoginInUser` 만료는 멱등 작업으로 정의한다. `expiredYn = N`인 활성 접속 상태를 `Y`로 전환한 최초 요청만 성공적인 만료 전환으로 본다. `loggedCount - 1`, 만료 audit, 만료 이벤트는 최초 전환 시 한 번만 수행한다. 이미 만료된 `LoginInUser`에 대한 재요청은 성공 응답을 반환할 수 있지만 상태 변경과 카운트 감소를 반복하지 않는다. DB 조건부 update는 `oid = ? AND expiredYn = N` 조건으로 수행하고, update 0건이면 최신 상태를 조회해 이미 만료된 상태로 처리한다.

`LoginInUser` 접속 상태 경계와 토큰/세션 계층 분리 결정은 `docs/now-gen/requirements/decisions.md`에 고정한다.

`LoginInUser` 만료 시에도 outbox 이벤트를 발행한다. 단, 이벤트 의미는 토큰 또는 세션 폐기 명령이 아니라 `LOGIN_ACCESS_EXPIRED` 또는 `LOGIN_ACCESS_TERMINATED` 같은 `now-login` 접속 상태 변경 알림이다. 실제 토큰 폐기와 세션 무효화 책임은 토큰/세션 계층에 있다. `LoginInUser` 만료의 최초 전환 시에만 outbox event를 저장하고, 중복 expire 요청에서는 이벤트를 반복 생성하지 않는다. payload에는 `eventId`, `tenantId`, `loginUserId`, `loginInUserId`, `sessionId` reference, `expiredCause`, `occurredAt`, `correlationId` 정도만 포함하고 민감정보는 제외한다.

로그인 성공/접속 만료 이벤트 outbox 발행과 멱등성 보장 결정은 `docs/now-gen/requirements/decisions.md`에 고정한다.

`expiredCause`는 자유 문자열이 아니라 표준 enum으로 제한한다. 초기 값은 `USER_LOGOUT`, `ADMIN_TERMINATED`, `DUPLICATE_LOGIN_POLICY`, `IDLE_TIMEOUT`, `MAX_LIFETIME_EXPIRED`, `SECURITY_POLICY`, `SYSTEM_CLEANUP`으로 둔다. 외부 입력에서 임의 문자열을 그대로 저장하지 않고, 허용 enum 외 값은 거부하거나 `SYSTEM_CLEANUP` 같은 안전한 기본 분류로 매핑한다. 상세 설명이 필요하면 별도 comment/detail 필드 또는 audit log에 남기고, 이벤트 payload에는 표준 cause만 포함한다.

중복 로그인 초과 시 기본 동작은 tenant별 로그인 정책으로 선택 가능하게 하되, 초기 기본값은 기존 접속 만료 후 신규 로그인 허용이다. 만료 대상은 동일 `loginDevice` 범위에서 가장 오래된 유효 `LoginInUser`부터 선택한다. tenant 정책은 전체 동시 접속 수와 디바이스별 동시 접속 수를 분리해 가질 수 있다. 기존 접속을 만료시키는 경우 `expiredCause = DUPLICATE_LOGIN_POLICY`로 기록하고, 최초 만료 전환에 대해서만 `loggedCount - 1`과 outbox 이벤트를 발생시킨다. 신규 로그인 완료는 별도 멱등키로 처리하며 `loggedCount + 1`은 신규 `LoginInUser` 최초 생성 시 한 번만 수행한다.

중복 로그인 만료 대상의 기본 선정 기준은 `startTime`이다. `startTime`은 로그인 접속 상태가 시작된 시각이며, 중복 로그인 정책의 “가장 오래된 접속” 의미에 가장 가깝다. `startTime`이 없거나 0인 legacy 데이터는 `insertTime`으로 fallback한다. `lastConnTime`은 idle timeout 판단에는 사용하지만, 중복 로그인으로 밀어낼 접속 선정 기준에는 사용하지 않는다. 동일 시각이면 `oid` 또는 `insertTime`으로 deterministic tie-break를 둔다.

`nextExpiredTime`은 idle timeout 만료 시각이다. 사용자의 유효 활동이 확인될 때 `lastConnTime = now`, `nextExpiredTime = now + idleTimeout`으로 연장된다. `maxExpiredTime`은 absolute session/access lifetime 만료 시각이다. 활동이 있어도 이 시각을 넘으면 접속 상태는 만료된다. `nextAge`는 idle timeout 연장 간격 또는 정책값으로 사용하되, 최종 판정은 `nextExpiredTime`과 `maxExpiredTime`을 기준으로 한다. 유효 접속 조건은 `expiredYn = N`, `useYn = Y`, `nextExpiredTime > now`, `maxExpiredTime > now`이다. 만료 원인은 `nextExpiredTime <= now`이면 `IDLE_TIMEOUT`, `maxExpiredTime <= now`이면 `MAX_LIFETIME_EXPIRED`로 기록한다.

idle timeout 연장은 토큰/세션 계층 또는 WebMVC/security filter가 인증된 요청을 검증한 뒤, 필요할 때 `now-login`에 접속 상태 touch를 요청하는 방식으로 처리한다. `now-login`은 전달받은 `loginInUserId` 또는 `sessionId` reference의 접속 상태를 갱신할 뿐, 토큰 자체를 검증하지 않는다. touch 요청은 trusted internal endpoint 또는 InterService 경로로만 허용한다. 연장 시에도 `maxExpiredTime`은 넘을 수 없고, 이미 만료된 접속 상태는 재활성화하지 않는다. touch 중복 호출은 멱등적으로 처리하며, 같은 시간 창에서는 불필요한 DB write를 줄일 수 있다.

`LoginAlk` 기반 SNS/연동 로그인은 비밀번호 로그인과 같은 `LOGIN_SUCCESS` 완료 파이프라인을 사용한다. `LoginAlk`는 외부 연동 식별자(`alkType`, `alkSite`, `alkId`)를 내부 로그인 사용자로 해석하는 매핑 역할만 한다. 외부 연동 인증 자체의 성공/실패 검증은 해당 연동/인증 계층에서 수행하고, `now-login`은 신뢰된 결과를 받아 내부 사용자와 로그인 정책을 판정한다. 최종 성공 시에는 비밀번호 로그인과 동일하게 중복 로그인 정책, `LoginInUser` 생성, `loggedCount + 1`, audit, `LOGIN_SUCCESS` outbox 이벤트, 멱등키 처리를 적용한다. 단, 비밀번호 실패 횟수는 증가시키지 않고, 연동 인증 실패는 별도 reason/audit으로 남긴다.

외부 연동 계정(`alkType + alkSite + alkId`)은 해제 후 즉시 다른 사용자에게 재연결할 수 없다. 해제 시 매핑을 물리 삭제하지 않고 비활성화 또는 tombstone으로 보존한다. 일정 보존 기간 동안은 같은 외부 연동 식별자를 다른 사용자에게 연결할 수 없다. 같은 내부 사용자가 여러 외부 계정을 연결하는 것은 허용하되, 동일 provider/site에서 여러 계정을 허용할지는 tenant 정책으로 둔다. 재연결 또는 소유권 이전이 필요한 경우 관리자 또는 보안 검증 절차와 audit을 필수로 한다.

## 10. 로그인 정책 config/cache

로그인 정책은 tenant별 전역 정책이다. config는 tenant schema에 묶이며, `now-inter/config service`를 통해 가져온다.

tenant login config cache의 이벤트 invalidate, TTL fallback, 인스턴스별 single-flight 전략은 `docs/now-gen/requirements/decisions.md`에 고정한다.

### 10.1 cache 전략

```text
tenant별 single-flight + 해당 tenant login config 전체 로딩
이벤트 즉시 무효화 + TTL 5분 fallback
lazy reload: cache invalidate 후 다음 로그인 요청에서 재로딩
```

원칙은 다음과 같다.

1. config cache key는 tenant 단위다.
2. config 변경 이벤트를 받으면 해당 cache를 전체 invalidate한다.
3. 이벤트 전달은 at-least-once면 충분하다. 중복 이벤트는 cache 전체 invalidate로 처리한다.
4. 이벤트 유실 시 TTL 5분으로 최종 정합성을 회복한다.
5. 이벤트 유실 시 최대 5분까지 낡은 정책을 허용한다.
6. cache reload는 인스턴스별 single-flight로 처리한다. 클러스터 전체 분산 lock은 초기 범위에 포함하지 않는다.
7. config service 장애 시 초기에는 단순 에러 로그만 남긴다.

### 10.2 config 조회 실패

config 조회 실패 시에는 `now-login-api`가 가진 보수적 기본값을 적용한다. 이는 config 장애 시 fail-open이 아니라 제한적인 정책으로 동작하기 위한 fallback이다.

config fallback은 항목별로 구분한다. 잠금 threshold, 잠금 유지 시간, 로그인 허용 시간 같은 정책값은 보수적 기본값으로 fallback 가능하다. 비밀번호 hash 검증에 필요한 컴포넌트 식별은 저장된 hash metadata를 우선 사용하므로 tenant config 장애만으로 실패시키지 않는다. 단, 저장된 hash metadata로도 검증 컴포넌트를 결정할 수 없으면 fallback 불가로 보고 외부에는 일반 로그인 실패 또는 일시적 오류로 숨긴다. 2FA 요구 정책을 가져오지 못하면 보안상 fail-closed로 처리하고 외부에는 “일시적으로 로그인할 수 없음”으로 매핑한다.

## 11. audit 정책

audit은 로그인 및 운영 관리 행위 추적의 기본 저장소다.

| 상황 | audit 저장 실패 처리 |
| --- | --- |
| 일반 로그인 성공/실패 audit | soft-fail. 에러 로그만 남기고 유실 허용 |
| 관리자 운영 관리 audit | 정책에 따라 hard-fail 가능. 예: 관리자 계정 잠금 해제 audit 저장 실패 시 API 실패 |

운영 관리 audit의 hard/soft-fail 여부는 soft-fail 설정으로 관리한다. 기본은 soft-fail이며, 보안상 반드시 추적되어야 하는 운영 관리 API는 hard-fail로 설정할 수 있다.

일반 로그인 성공/실패 이력 저장 실패는 로그인 판정 결과를 바꾸지 않는다. 비밀번호 검증, 실패 횟수 증가, 잠금 전환 같은 인증 상태 갱신은 hard requirement이며 이것이 실패하면 로그인 판정 자체를 실패 또는 재시도 가능 오류로 처리한다. 반면 `LoginHistory` append 실패는 error/security log를 남기고 사용자 로그인 판정 결과는 그대로 진행한다. 관리자 운영 행위 audit은 별도 정책에 따라 hard-fail 가능하며, 초기 hard-fail 후보는 계정 잠금 해제와 관리자 `user_id` 변경이다.

## 12. 권한 경계

운영 관리 API와 비밀번호 검증 권한은 `now-am/security filter`에서 사전에 검증한다. `now-login-api`는 신뢰된 호출만 들어온다고 가정한다.

따라서 `now-login`은 권한 없는 호출 방지를 직접 책임지지 않는다. 대신 다음을 책임진다.

1. 로그인 정책 적용
2. 로그인 시도와 결과 저장
3. audit 기록
4. 내부 reason code 기록
5. 인증 상태 저장

public endpoint와 internal/admin endpoint의 진입 경계는 서버 조합 또는 security config에서 명확히 분리한다. `now-login`은 권한 정책을 소유하지 않지만, 운영 관리 audit에는 요청 주체와 대상 행위를 남길 수 있어야 한다.

권한 검증 책임 경계는 `docs/now-gen/requirements/decisions.md`에 고정한다.

## 13. 주요 코드 패턴

현재 소스 기준으로 `LoginUserInfo`가 중심 도메인 객체 역할을 한다.

| 계층 | 대표 패턴 |
| --- | --- |
| DTO | `com.nowone.login.cmm.dto.LoginUserInfo` |
| Repository 추상 | `LoginUserInfoRepository` |
| JPA adapter | `LoginUserInfoJPAdapterRepository`, `LoginUserInfoEntity`, `LoginUserInfoJPARepository` |
| REST adapter | `LoginUserInfoRestRepository` |
| REST controller | `LoginUserInfoRestRepositoryController` |
| Service | `LoginUserInfoService`, `DefaultLoginUserInfoService` |
| GraphQL service | `LoginUserInfoGqlService`, `DefaultLoginUserInfoGqlService` |
| GraphQL controller | `LoginUserInfoQueryGqlController` |

## 14. 타 도메인/공통 모듈 의존성

`now-login`은 다음 공통 모듈과 강하게 연동된다.

| 모듈 | 용도 |
| --- | --- |
| `now-cm` | 공통 DTO/유틸, repository/service 추상화, password, cache, GraphQL, WebMVC, REST client 기반 |
| `now-inter:login-support` | 응용 단계에서 공통 `InterService` facade 사용 |
| `now-am` | 운영 관리 API와 비밀번호 검증 권한을 security filter에서 사전 검증 |
| `now-mvc-server` | 실제 서버 조합과 배포 단위 결정 |

## 15. 보안/권한 고려사항

로그인 도메인은 인증 흐름의 중심이므로 다음 원칙을 따른다.

1. 비밀번호 처리, 암호화, 토큰, 인증서 등 보안 세부 구현은 가능한 `now-cm` 공통 모듈의 유틸리티와 편의 클래스를 사용한다.
2. 권한/역할 판단은 `now-am/security filter`가 사전 검증한다.
3. 로그인 service 내부에서 여러 도메인을 직접 조합하지 않는다. 조합이 필요하면 `now-inter` facade를 사용한다.
4. `now-login`은 로그인 정책과 인증 상태를 소유하지만 토큰 발급 정책은 현재 범위 밖이다.
5. 공통 infra 장애 또는 tenant 식별 실패는 fail-closed로 처리한다.

비밀번호 해시 컴포넌트 책임 경계는 다음과 같다.

- `now-cm`은 여러 비밀번호 해시/검증 컴포넌트를 제공한다.
- `now-login`은 로그인 정책 또는 tenant 정책에 따라 사용할 해시 컴포넌트를 선택한다.
- `now-login`은 입력 비밀번호와 저장된 비밀번호 해시의 검증 흐름, 실패 횟수, 잠금, audit 처리를 소유한다.
- 해시 알고리즘의 구현 세부는 `now-cm` 컴포넌트에 둔다.

해시 컴포넌트 선택 기준은 tenant별 login config에 포함한다. 초기 기본값은 전역 기본 컴포넌트 하나로 두고, tenant별 override는 선택 기능으로 둔다.

tenant별 해시 컴포넌트가 변경되었을 때 기존 비밀번호 해시는 로그인 성공 시점에 lazy rehash한다. 저장된 hash metadata 또는 prefix로 기존 컴포넌트를 식별해 검증하고, 로그인 성공 후 tenant login config의 현재 컴포넌트와 다르면 현재 컴포넌트로 새 hash를 생성해 저장한다. 실패한 로그인에서는 재해시하지 않는다. 기존 hash를 검증할 수 없으면 외부에는 일반 로그인 실패로 처리한다.

저장된 비밀번호 hash에는 컴포넌트 또는 알고리즘 식별 metadata를 반드시 포함한다. 기본 방식은 hash 문자열 prefix/metadata 포함이며, 별도 컬럼만으로 식별하는 방식은 drift 위험이 있으므로 우선하지 않는다.

metadata 없는 legacy password hash는 tenant별 legacy password encoder 설정으로 검증한다. tenant config에 legacy encoder가 명시되어 있으면 해당 컴포넌트로 검증하고, 성공 시 현재 표준 encoder metadata를 포함한 hash로 lazy rehash한다. tenant config를 가져올 수 없거나 legacy encoder가 지정되지 않아 검증 컴포넌트를 결정할 수 없으면 fallback 불가로 처리한다. 외부 응답은 일반 로그인 실패 또는 일시적 오류로 제한하고, 내부 reason은 `PASSWORD_HASH_ENCODER_UNRESOLVED`로 남긴다. legacy hash 검증 실패는 일반 `PASSWORD_MISMATCH`로 처리하며, 실패한 로그인에서는 재해시하지 않는다.

## 16. 테스트와 검증 관점

`now-login` 변경 시 최소한 다음 관점으로 검증한다.

1. service 계약과 default 구현의 동작 일치
2. JPA adapter 사용 시 repository 동작
3. REST adapter 사용 시 원격 repository 호출 경로
4. GraphQL controller가 `graphqlall` schema와 일치하는지
5. WebMVC/server 조합에서 의도한 adapter만 활성화되는지
6. `now-inter` 의존성이 도메인 내부 service로 내려가지 않았는지
7. `loginid` 전역 유일성이 infra DB unique index로 보장되는지
8. tenant별 config cache가 이벤트 invalidate와 TTL fallback을 따르는지
9. config 조회 실패 시 보수적 기본값이 적용되는지
10. 일반 audit soft-fail과 운영 관리 audit hard-fail 설정이 구분되는지

## 17. 아직 결정 또는 문서화가 필요한 질문

## 17. 첫 구현 마일스톤 범위

첫 구현 마일스톤은 “비밀번호 로그인 판정 파이프라인 + LOGIN_ID 유일성 기반”까지로 자른다.

### 포함한다

1. 통합 LOGIN_ID 매핑 테이블과 unique 제약 설계
2. `user_id` 가입 시 중복 예약/활성화 규칙
3. 로그인 입력값에서 단일 사용자 식별
4. 존재하지 않는 LOGIN_ID와 비밀번호 불일치 외부 응답/타이밍 동등화
5. 실패 횟수 증가와 잠금 전환 원자성
6. `lockedYn`, `lockedTime`, 잠금 유지 시간 정책
7. 인증 실패 정상 응답과 시스템/정합성 오류 예외 파이프라인 분리

### 제외한다

1. 2FA 실제 challenge 모델
2. outbox publisher 구현
3. `LoginInUser` 전체 만료 이벤트 구현
4. SNS/ALK 로그인 확장
5. config cache 이벤트 invalidate 고도화

제외 항목과 연결될 seam은 인터페이스와 DTO에 최소한으로 남긴다.

## 18. 아직 결정 또는 문서화가 필요한 질문

1. 모놀리식 서버와 repository 분리 서버에서 JPA/REST adapter를 선택하는 Spring profile 또는 Bean 조건을 어디에 명시할 것인가?
2. 저장소를 별도 서버로 분리할 때는 현재 [관리자 서버 구성](../../docs/now-gen/architecture.md)과 달라지는 배포 단위를 명시한다.
3. 스키마 변경 시 8절에 따라 동일 원본으로 관리자 앱과 테스트를 확인한다.
4. `now-inter` facade에서 허용되는 타 도메인 `InterService` 참조 목록과 금지 규칙을 별도 문서화해야 한다.
5. 운영 관리 audit hard-fail 대상 API 목록은 별도 정책으로 정리해야 한다.
