---
type: Requirements
title: "로그인 도메인 요구"
description: "로그인 도메인의 제품 범위와 인증 및 세션 기능, 이관 시점의 수락 조건을 정리한다."
tags: [요구사항, 로그인, 도메인]
---
# 로그인 · 도메인 요구

[요구 색인](README.md) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

`now-login` · 이관 시점의 범위와 검증 조건이다. 설계안·보류·과거 판정은 현행 구현의 증거로 사용하지 않는다.

## 제품 범위

### 포함 범위 (In-Scope)

- **로그인 사용자 정보 관리**
  - LoginUserInfo CRUD, 비밀번호 변경/연기, 잠금/잠금해제, 비밀번호 초기화, LOGIN_ID 기준 단건 조회
  - GraphQL `loginUserInfo` Query/Mutation, REST Controller, RSocket
  - LoginUserInfoEntity ↔ `LoginUserInfo.DTO` 매핑 (JPA Adapter)
  - `getByLoginId`, `plusLoggedCount`, `lock`, `unlock`, `changePassword`, `delayChangePassword`, `getOid`

- **로그인 접속 상태 관리**
  - LoginInUser CRUD, `listValid`, `changeNextExpiredTime`, `expire`
  - `loggedCount` 동기화(같은 트랜잭션 또는 조건부 update)
  - 표준 `expiredCause` enum 강제 (`USER_LOGOUT`, `ADMIN_TERMINATED`, `DUPLICATE_LOGIN_POLICY`, `IDLE_TIMEOUT`, `MAX_LIFETIME_EXPIRED`, `SECURITY_POLICY`, `SYSTEM_CLEANUP`)

- **로그인 정책 (LoginConfig)**
  - LoginConfig CRUD, `LOGIN_CONFIG_MAP` 캐시 적재/조회
  - 추가/수정/삭제 시 `LoginConfig.Event` 발행
  - cache reload는 인스턴스별 single-flight, TTL 5분 fallback

- **로그인 이력 (LoginHistory)**
  - 모든 로그인 시도 audit 기록(성공/실패, 사용자/IP/세션/메시지/인증방식)
  - append-only, soft-fail 저장 정책

- **외부 연동 매핑 (LoginAlk)**
  - `(alkType, alkSite, alkId)` 유니크
  - upsert 동작: 기존 매핑이 있으면 oid 유지하며 edit
  - `getByAlk`, `registerAlk`

- **부수 캐시/인증 코드**
  - `LoginDbCache`, `LoginCache` (groupId/cacheName 키 string cache)
  - `LoginAuthCode` (1회성 인증 코드 캐시, GraphQL CRUD 노출)

- **InterService facade**
  - LoginUserInterService, LoginInfoInterService, LoginHistoryInterService, LoginConfigInterService
  - 도메인 간 호출의 단일 진입점

- **GraphQL/REST Adapter**
  - 통합 schema(`graphqlall`) 기반 Query/Mutation 노출
  - REST Adapter: repository를 단독 서버로 분리할 때 사용

### 제외 범위 (Out-of-Scope)

- 토큰 발급/저장/회수 (별도 토큰 도메인)
- refresh token 발급/저장/회수
- 세션 생성/소멸 책임 전체(세션 만료/재발급/저장 정책)
- 2FA 수단 자체(OTP, SMS, email, push)의 발송/검증
- OAuth provider(Kakao/Naver/Google) 응답 검증(외부 연동 계층 책임)
- 부스 사용자(`bds_*`) 도메인과의 통합
- 사용자 등록 시 tenant 생성/관리(tenant 도메인 책임)
- `LoginDbCache`/`LoginCache`/`LoginAuthCode` 외의 범용 cache 추상화

### 향후 확장 기능 (Future Enhancements)

- 별도 `LoginAuthState` 모델 분리(실패 횟수/잠금 갱신 빈도 분리가 필요할 때)
- 2FA challenge 모델 + `PENDING_2FA` challenge reference 보관
- outbox publisher 고도화 및 보안관제 시스템 연동
- `LoginInUser` 만료 이벤트(`LOGIN_ACCESS_EXPIRED`/`LOGIN_ACCESS_TERMINATED`) 발행 정례화
- SNS/SSO 매핑 보존 기간 및 소유권 이전 워크플로
- 통합 schema(`graphqlall`) 일원화를 위한 도메인 graphql 자동 동기화 task
- 운영 audit hard-fail 대상 API 매트릭스 자동 검증

## 기능 요구사항

> 시스템이 반드시 제공해야 하는 기능을 정의합니다.
>
> 요구사항 ID는 프로젝트 전체에서 고유하게 관리합니다.

### 기능 요구사항 목록

| ID | 기능 영역 | 요구사항 | 우선순위 | 상태 |
|---|---|---|---|---|
| FR-001 | LoginUserInfo | 사용자 등록/조회/수정/삭제 및 GraphQL/REST/RSocket 3채널 노출 | Must | Draft |
| FR-002 | LoginUserInfo | `add` 시 `lockedYn=N`, `loginStatus=INIT`(미지정 시), 시간 필드 0, `loggedCount=0`, `passFailCount=0` 자동 설정. 비밀번호 미입력 시 random 비밀번호 + salt 자동 생성 | Must | Draft |
| FR-003 | LoginUserInfo | `getByLoginId(loginId)` 제공. LOGIN_ID 전역 유일은 공통 infra DB의 unique index로 보장 | Must | Draft |
| FR-004 | LoginUserInfo | `lock(oid, updateUser)` / `unlock(oid, updateUser)` 제공. unlock은 `passFailCount=0` 함께 초기화 | Must | Draft |
| FR-005 | LoginUserInfo | `changePassword(oid, password, salt, updateUser)`는 hash metadata 포함 저장, `delayChangePassword(oid, delayDay)`는 `now + delayDay * MILLIS_PER_DAY` | Must | Draft |
| FR-006 | LoginInUser | `listValid(userOid, loginDevice)`는 `expiredYn=N`, `nextExpiredTime>now`, `maxExpiredTime>now`, `insertTime` ASC 정렬 | Must | Draft |
| FR-007 | LoginInUser | `expire(oid, expiredCause, updateUser)`는 `expiredYn=Y`, `itemStatus=DISABLED`, `expiredCause`(표준 enum만), `expiredTime=now` 설정. 멱등 보장(조건부 update) | Must | Draft |
| FR-008 | LoginInUser | `changeNextExpiredTime(oid, nextExpiredTime)`은 `nextExpiredTime` 갱신 + `lastConnTime=now`. `maxExpiredTime`은 넘길 수 없음 | Must | Draft |
| FR-009 | LoginConfig | `add`/`edit`/`remove` 시 `LoginConfig.Event(ADD|EDIT|REMOVE)` 발행. Event payload에 before/after DTO 포함 | Must | Draft |
| FR-010 | LoginConfig | LoginConfigInterService.getConfig()는 `LOGIN_CONFIG_MAP` 캐시 키로 `Map<configId, configValue>` 반환. 미적재 시 DB lazy load 후 캐시 적재 | Must | Draft |
| FR-011 | LoginConfig | cache invalidation은 at-least-once 이벤트 + TTL 5분 fallback, 인스턴스별 single-flight reload | Must | Draft |
| FR-012 | LoginHistory | 모든 로그인 시도(성공/실패) audit append. `successYn`, `userType`, `authType`, `message`, `userId`, `loginIp`, `sessionId` 포함 | Must | Draft |
| FR-013 | LoginAlk | `(alkType, alkSite, alkId)` 유니크. upsert: 기존 매핑이 있으면 `oid` 유지하고 edit | Must | Draft |
| FR-014 | LoginAlk | `getByAlk(alkType, alkSite, alkId)` 단건 조회 | Must | Draft |
| FR-015 | LoginUserInfo | `plusLoggedCount(oid, count)`은 `loggedCount + count` 단일 update로 처리(`count + loggedCount < 0`이면 0으로 클램프), `@Modifying(clearAutomatically=true)` | Must | Draft |
| FR-016 | Cross | `LOGIN_SUCCESS` 이벤트는 outbox 패턴으로 발행. 동일 `loginAttemptId`에 unique 제약으로 멱등성 보장. payload는 최소 필드만 | Must | Draft |
| FR-017 | Cross | 외부 응답에서 `LOGIN_FAILED`의 세부 reason code(`PASSWORD_MISMATCH`, `LOGIN_ID_NOT_FOUND`, `TENANT_NOT_FOUND`, `ACCOUNT_LOCKED` 등) 기본 숨김. `PENDING_2FA`는 제한적으로 노출 가능 | Must | Draft |
| FR-018 | Cross | 외부 응답에 비밀번호, 비밀번호 hash, OTP, token, refresh token, secret, 상세 실패 reason 전체, 과도한 개인정보 미포함 | Must | Draft |
| FR-019 | Cross | LOGIN_ID가 tenant 식별 실패 또는 공통 infra 장애 시 fail-closed, 외부에는 일반 로그인 실패로 응답, 내부 audit/log에만 reason 기록 | Must | Draft |
| FR-020 | LoginAuthState | 초기에는 `LoginUserInfo`에 인증 상태 보관. 분리가 필요해지면 `LoginAuthState`로 추출(5가지 분리 기준 적용) | Should | Draft |
| FR-021 | GraphQL | 통합 schema(`graphqlall`)가 source of truth, 도메인 `graphql/` 신규 추가 금지 | Must | Draft |
| FR-022 | Persistence | JPA Adapter(모놀리식) / REST Adapter(repository 분리) 두 경로 모두 지원. 모놀리식에서는 REST Adapter 사용 금지 | Must | Draft |
| FR-023 | InterService | LoginUserInterService, LoginInfoInterService, LoginHistoryInterService, LoginConfigInterService 4종 facade 제공. facade는 service 내부로 내려가지 않음 | Must | Draft |
| FR-024 | 부수 cache | `LoginDbCache`, `LoginCache`, `LoginAuthCode` GraphQL CRUD 노출 | Should | Draft |
| FR-025 | Cross | tenant 식별은 LOGIN_ID로 먼저 수행. tenant별 login config의 2FA 요구 정책 조회 실패 시 fail-closed | Must | Draft |
| FR-026 | Cross | `LoginInUser` 만료 시 `LOGIN_ACCESS_EXPIRED`/`LOGIN_ACCESS_TERMINATED` outbox 이벤트를 최초 전환 시 1건만 발행. payload는 `eventId`, `tenantId`, `loginUserId`, `loginInUserId`, `sessionId` reference, `expiredCause`, `occurredAt`, `correlationId`만 포함 | Must | Draft |
| FR-027 | Cross | 동일 `loginAttemptId` 또는 `(userOid, deviceId, loginAttemptId)` DB unique 제약으로 멱등키 최종 보장 | Must | Draft |
| FR-028 | Cross | 로그인 성공 시 `lastLoginTime`/`preLoginTime`/`loggedCount` 증가/`LoginInUser` 생성/`LOGIN_SUCCESS` 이벤트 발행을 단일 트랜잭션으로 처리 | Must | Draft |
| FR-029 | Cross | 비밀번호 검증 성공 시 2FA 완료 여부와 관계없이 `passwordFailedAttemptCount`는 즉시 초기화. 2FA 실패는 `mfaFailedAttemptCount`로 별도 관리 | Should | Draft |
| FR-030 | Cross | SNS/SSO 로그인은 비밀번호 로그인과 동일한 `LOGIN_SUCCESS` 완료 파이프라인을 사용. 비밀번호 실패 횟수는 증가시키지 않고 연동 인증 실패는 별도 reason/audit으로 기록 | Should | Draft |

**우선순위 기준 (MoSCoW)**

- **Must:** 반드시 구현해야 하는 기능
- **Should:** 중요하지만 필수는 아닌 기능
- **Could:** 여건에 따라 구현할 수 있는 기능
- **Won't:** 이번 범위에서 구현하지 않는 기능

### 기능별 상세 요구사항

#### FR-001: LoginUserInfo CRUD + 멀티 채널 노출

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-001 |
| **기능명** | LoginUserInfo 기본 CRUD |
| **설명** | LoginUserInfo 도메인 객체의 등록/조회/수정/삭제를 GraphQL Query/Mutation, REST Controller, RSocket로 노출 |
| **목적** | 다른 도메인이 사용자 계정 정보를 일관된 인터페이스로 접근 |
| **우선순위** | Must |
| **관련 사용자** | Domain Service, Tenant Admin |
| **관련 Use Case** | UC-001, UC-003 |
| **선행 조건** | - |
| **입력** | `LoginUserInfoInput` GraphQL Input / REST Request Body / RSocket Request |
| **출력** | `LoginUserInfo` type (GraphQL) / JSON / RSocket Response |
| **처리 규칙** | GraphQL `loginUserInfo` 네임스페이스에서 `get/list/listWithPage/count/countAll/add/edit/remove/unlock/initPassword` 제공. REST Controller는 동일 인터페이스. RSocket은 `Request{ dto, params }` |
| **예외 처리** | DB 미존재 시 `CmException(CmErrorCode.DATA_NOT_FOUND)` |
| **관련 요구사항** | FR-002~FR-005, FR-015 |

**상세 동작**

1. `add(input)` → DefaultLoginUserInfoService.add(dto) → 기본값 자동 설정 → `repository.add(dto)`
2. `edit(input)` → `repository.edit(dto)` (필드 단위 patch)
3. `remove(oid)` → `repository.remove(oid)`
4. `unlock(oid)` → `lockedYn=N`, `passFailCount=0`
5. `initPassword(oid, newPassword?)` → 새 비밀번호 hash + salt 저장

**비즈니스 규칙 (Business Rules)**

- **BR-001:** 신규 사용자 추가 시 `lockedYn=N` 고정. 비밀번호 미입력 시 random 비밀번호 + salt 자동 생성.
- **BR-002:** `loggedCount`, `passFailCount`는 별도 update 메서드(`plusLoggedCount`)로만 갱신하여 동시성 보존.
- **BR-003:** `unlock`은 `passFailCount=0`을 함께 초기화.

**인수 기준 (Acceptance Criteria)**

- [ ] **AC-001:** GraphQL `add(input)` 호출 시 `oid`가 응답에 포함되고 DB에 1행 추가됨
- [ ] **AC-002:** `unlock(oid)` 호출 후 `lockedYn=N`/`passFailCount=0`/`lockedTime=0`이 됨
- [ ] **AC-003:** REST Controller에 `/loginUserInfo` 하위 표준 endpoint가 노출되고 응답이 `CmResponse` 포맷
- [ ] **AC-004:** `edit` 시 일부 필드만 전달해도 미전달 필드는 보존됨(부분 patch)
- [ ] **AC-005:** `add` 시 `userId`가 중복이면 unique violation 에러가 명확하게 반환됨

#### FR-007: LoginInUser expire (멱등)

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-007 |
| **기능명** | LoginInUser 접속 상태 만료 |
| **설명** | LoginInUser를 `expiredYn=Y`로 전환하고 `loggedCount - 1`, outbox 이벤트를 최초 1회만 발행 |
| **목적** | idle/max lifetime/중복 로그인/관리자 종료/시스템 정리 등 다양한 만료 원인을 표준화 |
| **우선순위** | Must |
| **관련 사용자** | System Operator, Domain Service |
| **관련 Use Case** | UC-005, UC-007 |
| **선행 조건** | 만료시킬 `oid`가 존재 |
| **입력** | `oid`, `expiredCause`(표준 enum), `updateUser` |
| **출력** | 변경된 `oid` |
| **처리 규칙** | `oid = ? AND expiredYn = N` 조건부 update. update 0건이면 이미 만료된 것으로 간주(에러 아님) |
| **예외 처리** | `expiredCause`가 표준 enum 외 값이면 `SYSTEM_CLEANUP`으로 매핑하거나 거부 |
| **관련 요구사항** | FR-008, FR-026, FR-027 |

**상세 동작**

1. JPA `updateLoggedCount(oid, -1)` 동시 실행 또는 동일 transaction
2. `expiredYn=Y`, `itemStatus=DISABLED`, `expiredTime=now`, `expiredCause`
3. outbox에 `LOGIN_ACCESS_EXPIRED` 이벤트 1건 저장(최초 전환 시만)

**비즈니스 규칙 (Business Rules)**

- **BR-010:** `expiredCause`는 다음 enum만 허용: `USER_LOGOUT`, `ADMIN_TERMINATED`, `DUPLICATE_LOGIN_POLICY`, `IDLE_TIMEOUT`, `MAX_LIFETIME_EXPIRED`, `SECURITY_POLICY`, `SYSTEM_CLEANUP`.
- **BR-011:** 만료 대상 선정은 `startTime` ASC 우선, 동률은 `oid`/insertTime. `lastConnTime`은 idle timeout 판정용으로만 사용.
- **BR-012:** `loggedCount`는 음수가 될 수 없으며 유효 `LoginInUser` 개수와 보정 가능해야 함.

**인수 기준 (Acceptance Criteria)**

- [ ] **AC-010:** `expire` 호출 시 `expiredYn=Y`가 되고 `loggedCount`가 1 감소
- [ ] **AC-011:** 이미 만료된 LoginInUser에 재요청 시 멱등 응답(에러 없음, 카운트 감소 없음, outbox 이벤트 중복 발행 없음)
- [ ] **AC-012:** `expiredCause`가 표준 enum 외 값이면 거부 또는 안전한 매핑
- [ ] **AC-013:** 만료 전환과 outbox 이벤트 저장이 단일 transaction

#### FR-010: LoginConfig cache + event invalidation

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-010/FR-011 |
| **기능명** | tenant login config cache |
| **설명** | tenant별 login config를 `LOGIN_CONFIG_MAP` 캐시 키로 적재하고 변경 이벤트 수신 시 invalidate + TTL 5분 fallback |
| **목적** | 정책 조회 latency 단축 + 변경 즉시 반영 + 이벤트 유실 시 정합성 회복 |
| **우선순위** | Must |
| **관련 사용자** | System Operator, Tenant Admin |
| **관련 Use Case** | UC-004 |
| **선행 조건** | `now-inter:common`의 `CmCache` 빈 존재 |
| **입력** | 없음(자동) |
| **출력** | `Map<String, String>` (configId → configValue) |
| **처리 규칙** | cache miss 시 `getConfigMap()` 실행, instance 단위 single-flight, ttl 5분 |
| **예외 처리** | cache/DB 조회 실패 시 보수적 기본값 fallback (단, 2FA 정책은 fail-closed) |
| **관련 요구사항** | FR-009, FR-011 |

**상세 동작**

1. LoginConfigInterService.getConfig() 호출
2. cache miss → `getConfigMap()` 실행
3. `LoginConfig` 테이블에서 `itemStatus=ENABLED` 행 조회 → `configId → configValue` Map 생성
4. `LOGIN_CONFIG_MAP` 키로 cache 적재 (TTL 5분)
5. 다음 호출부터 cache hit 반환

**비즈니스 규칙 (Business Rules)**

- **BR-020:** cache key는 tenant 단위, 인스턴스별로 관리(클러스터 분산 lock 없음)
- **BR-021:** 이벤트 invalidate는 at-least-once. 중복 이벤트는 idempotent invalidate로 처리.
- **BR-022:** cache 재로딩은 instance 단위 single-flight로 처리.

**인수 기준 (Acceptance Criteria)**

- [ ] **AC-020:** 첫 호출 시 DB 조회 후 cache 적재, 두 번째 호출부터 cache hit
- [ ] **AC-021:** `LoginConfig.edit` 후 이벤트 발행 → 다음 호출에서 cache invalidate → lazy reload
- [ ] **AC-022:** 이벤트 유실 시 TTL 5분 후 자동 reload
- [ ] **AC-023:** cache/DB 조회 실패 시 `2FA` 정책은 fail-closed, 나머지는 보수적 기본값

#### FR-016: LOGIN_SUCCESS outbox 이벤트

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-016, FR-026, FR-027, FR-028 |
| **기능명** | outbox 이벤트 발행 (성공/접속 만료) |
| **설명** | 로그인 성공/접속 만료 이벤트를 outbox 패턴으로 발행. 동일 `loginAttemptId`에 unique 제약으로 멱등성 보장 |
| **목적** | 후속 도메인(토큰/세션/세션 무효화)이 안전하게 연동 |
| **우선순위** | Must |
| **관련 사용자** | Domain Service |
| **관련 Use Case** | UC-001, UC-005 |
| **선행 조건** | 로그인 성공 또는 LoginInUser 만료 전환 성공 |
| **입력** | loginAttemptId, tenantId, loginUserId, loginid, occurredAt, authMethod, clientInfoSummary, result, correlationId 등 최소 필드 |
| **출력** | outbox 테이블에 1행 저장 |
| **처리 규칙** | 트랜잭션 commit 후 publisher가 비동기 dispatch. 동일 `loginAttemptId` unique로 중복 방지 |
| **예외 처리** | outbox 저장 실패는 login 판정 결과에 영향 없음(soft-fail) 또는 hard-fail(정책) |
| **관련 요구사항** | FR-027, FR-028 |

**비즈니스 규칙 (Business Rules)**

- **BR-030:** payload에 비밀번호, 비밀번호 hash, OTP, token, refresh token, secret, 상세 실패 reason 전체, 과도한 개인정보 미포함
- **BR-031:** 외부 연동용 실패 이벤트는 `result=LOGIN_FAILED`, `reasonCategory=GENERIC_FAILURE` 또는 `POLICY_BLOCKED` 수준의 최소 분류만 허용
- **BR-032:** 로그인 성공/실패 audit는 soft-fail, 운영 관리 audit은 hard-fail 옵션(초기 soft-fail)
- **BR-033:** outbox 테이블에 `(loginAttemptId)` 또는 `(userOid, deviceId, loginAttemptId)` unique 제약

**인수 기준 (Acceptance Criteria)**

- [ ] **AC-030:** 로그인 성공 시 1건의 `LOGIN_SUCCESS` outbox 이벤트가 저장됨
- [ ] **AC-031:** 동일 `loginAttemptId`로 두 번 요청해도 outbox는 1건만 존재
- [ ] **AC-032:** payload에 비밀번호/hash/OTP/token이 포함되지 않음
- [ ] **AC-033:** LoginInUser 만료 시 `LOGIN_ACCESS_EXPIRED` 이벤트가 최초 1건만 저장

## 데이터 요구사항

> 상세 데이터 모델과 DB 스키마는 LOGIN DBML에서 정의합니다.

### 주요 데이터 객체

| 데이터 객체 | 설명 | 주요 속성 |
|---|---|---|
| `LoginUserInfo` | 로그인 사용자 계정 정보. 인증 상태(잠금/실패/2FA/카운트)를 함께 보관 | `oid`, `userId`, `password`, `passwordSalt`, `loginStatus`, `twoFactorYn`, `lockedYn`, `lockedTime`, `passFailCount`, `passFailTime`, `passChangedTime`, `lastLoginTime`, `preLoginTime`, `loggedCount`, `loginStartTime`, `loginEndTime` |
| `LoginInUser` | 유효 접속 상태. 외부 세션 reference만 보관 | `oid`, `userOid`, `clientOid`, `loginIp`, `authMethod`, `loginDevice`, `onceId`, `sessionId`, `deviceId`, `expiredYn`, `expiredTime`, `expiredCause`, `startTime`, `nextAge`, `nextExpiredTime`, `maxExpiredTime`, `lastConnTime` |
| `LoginHistory` | append-only audit | `oid`, `userOid`, `userId`, `userName`, `clientOid`, `clientId`, `loginIp`, `sessionId`, `successYn`, `userType`, `authType`, `message` |
| `LoginConfig` | tenant별 정책 key-value | `oid`, `configId`, `configGroup`, `configTitle`, `configValue` |
| `LoginAlk` | 외부 시스템 사용자 매핑 | `oid`, `alkType`, `alkSite`, `alkId`, `userOid`, `userId`, UK `(alkType, alkSite, alkId)` |

### 데이터 처리 요구사항

- **DR-001:** 신규 사용자 등록 시 `lockedYn=N`, 시간 필드 0, `loggedCount=0`, `passFailCount=0` 자동 설정(미지정 시)
- **DR-002:** `LoginUserInfo.getByLoginId`는 LOGIN_ID 동등 조회로 1건 반환
- **DR-003:** `LoginInUser.listValid`는 `expiredYn=N` AND `nextExpiredTime>now` AND `maxExpiredTime>now` AND `insertTime` ASC 정렬
- **DR-004:** `LoginInUser.expire`는 `oid = ? AND expiredYn = N` 조건부 update로 멱등 보장
- **DR-005:** `LoginAlk.add`는 `(alkType, alkSite, alkId)`로 기존 매핑 조회 후 있으면 edit, 없으면 add(upsert)
- **DR-006:** `LoginConfig` 변경 시 `LoginConfig.Event` 발행
- **DR-007:** `LoginHistory.add`는 append-only. 동일 사용자/세션/IP 다중 append 허용

### 데이터 무결성 및 일관성

- **무결성-001:** `LoginAlk` UK `(alkType, alkSite, alkId)`로 동일 외부 시스템 매핑 중복 방지
- **무결성-002:** `loginid` 전역 유일은 공통 infra DB의 단일 컬럼 unique index가 최종 보장
- **무결성-003:** `loggedCount`는 음수가 될 수 없으며(`updateLoggedCount`에서 `delta + count < 0`이면 0으로 클램프) 유효 `LoginInUser` 개수와 주기적/요청 시점 보정 가능
- **무결성-004:** `LoginInUser` 만료는 멱등. update 0건이면 이미 만료된 것으로 간주
- **일관성-001:** 로그인 성공 → `LoginInUser` 생성 + `loggedCount + 1` + audit + outbox 이벤트가 단일 transaction
- **일관성-002:** LoginInUser 만료 → `loggedCount - 1` + audit + outbox 이벤트가 단일 transaction
- **일관성-003:** 동일 `loginAttemptId`로 멱등키 unique 제약으로 outbox 중복 방지

### 데이터 보존 및 삭제 정책

- **보존-001:** `LoginHistory`는 append-only, soft delete 없음(보존 기간은 tenant 정책 또는 운영 정책에 따름)
- **보존-002:** `LoginUserInfo.OUT` 상태는 다른 테이블과의 연관관계 보존을 위해 행을 남김(물리 삭제 안 함)
- **보존-003:** `LoginAlk` 해제 시 매핑을 물리 삭제하지 않고 비활성화 또는 tombstone으로 보존(재연결 공격 방지). 보존 기간 동안 다른 사용자에게 재연결 불가
- **보존-004:** 비밀번호 hash는 컴포넌트/알고리즘 식별 metadata를 hash 문자열 prefix/metadata로 포함(별도 컬럼만으로 식별하는 방식은 drift 위험으로 우선하지 않음)
- **보존-005:** metadata 없는 legacy password hash는 tenant별 legacy encoder 설정으로 검증 후 lazy rehash

## 인터페이스 및 연동 요구사항

### 외부 시스템 연동

| ID | 연동 시스템 | 목적 | 연동 방식 |
|---|---|---|---|
| IR-001 | `now-cm` | 공통 DTO/유틸/password encoder/cache/repository·service 추상 | Gradle 모듈 의존 |
| IR-002 | `now-inter:common` | GraphQL/응용 단계에서 다른 도메인의 InterService facade 호출 | Gradle 모듈 의존 |
| IR-003 | `now-am` | 운영 관리 API/비밀번호 검증 권한 사전 검증 (`security filter`) | Runtime 호출 |
| IR-004 | now-mvc-server | 서버 조합 및 배포 단위 결정 | Gradle 모듈 의존 |
| IR-005 | 외부 토큰/세션 계층 (별도 도메인) | 토큰·세션 발급/폐기. now-login은 `LoginInUser.sessionId` reference만 보관 | InterService / GraphQL |
| IR-006 | 외부 OAuth Provider (Google/Kakao/Naver 등) | SNS/SSO 로그인 시 인증 결과 검증 | 별도 연동 계층, `LoginAlk`는 매핑만 담당 |
| IR-007 | config event channel | tenant login config 변경 이벤트 | at-least-once messaging |
| IR-008 | outbox publisher | LOGIN_SUCCESS / LOGIN_ACCESS_EXPIRED 이벤트 외부 dispatch | transactional outbox + async publisher |

### API 요구사항

- **API-001:** `LoginUserInfo` GraphQL Query/Mutation (`loginUserInfo.get/list/listWithPage/count/countAll/add/edit/remove/unlock/initPassword`)
- **API-002:** `LoginInUser` GraphQL Query/Mutation (`loginInUser.get/list/listWithPage/count/countAll/add/edit/remove`)
- **API-003:** `LoginHistory` GraphQL Query/Mutation (`loginHistory.get/list/listWithPage/count/countAll/add/edit/remove`)
- **API-004:** `LoginAlk` GraphQL Query/Mutation (`loginAlk.get/list/listWithPage/count/countAll/add/edit/remove`)
- **API-005:** `LoginDbCache` GraphQL 평탄 endpoint (`getLoginDbCache/listLoginDbCache/listWithPageLoginDbCache/countLoginDbCache/countAllLoginDbCache` + `addLoginDbCache/editLoginDbCache/removeLoginDbCache`)
- **API-006:** `LoginCache` GraphQL 평탄 endpoint (위와 동일 패턴)
- **API-007:** `LoginAuthCode` GraphQL 평탄 endpoint
- **API-008:** REST Controller endpoint (LoginUserInfoRestRepositoryController 등 repository 단독 서버용)
- **API-009:** RSocket Request/Response (`Request{ dto, params }`)
- **API-010:** InterService 4종 (LoginUserInterService, LoginInfoInterService, LoginHistoryInterService, LoginConfigInterService)

### 연동 처리 정책

- **정책-001:** 권한 확인은 `now-am` security filter에서 사전 검증. now-login은 권한을 재검증하지 않고 신뢰된 호출 가정
- **정책-002:** 요청/응답 데이터 검증: Bean Validation + GraphQL schema validation
- **정책-003:** 오류 처리: `CmException(CmErrorCode.*)` + GlobalErrorRestExceptionHandler + GlobalErrorExceptionHandler + GraphQlDataFetcherExceptionResolver
- **정책-004:** 중복 요청: `loginAttemptId` 멱등키 + DB unique 제약
- **정책-005:** 타임아웃/장애: GraphQL/REST 타임아웃 정책, config service 장애 시 보수적 기본값 또는 fail-closed
- **정책-006:** 데이터 일관성: 트랜잭션 + `@Modifying(clearAutomatically=true)` + 단일 tenant single-flight

## 비기능 요구사항

> 비기능 요구사항은 가능한 한 측정 가능한 기준으로 작성합니다.

### 성능 (Performance)

| ID | 요구사항 | 목표 | 측정 기준 |
|---|---|---|---|
| NFR-001 | 로그인 API 응답 시간 (P95) | 500ms 이하(외부 토큰 발급 제외) | 부하 테스트, hikari pool 20 |
| NFR-002 | LOGIN_CONFIG_MAP cache 적중률 | 95% 이상 | cache 모니터링 |
| NFR-003 | 동일 LOGIN_ID 실패/성공 응답 시간 차이 | 5% 이내 | 타이밍 비교 테스트 |
| NFR-004 | JPA batch insert/update | batch_size=20, order_inserts=true | application.yml |

### 확장성 (Scalability)

- **NFR-005:** 모놀리식 / repository 분리 서버 두 구성을 모두 지원하며 JPA Adapter와 REST Adapter가 profile/Bean 조건으로 분리됨
- **NFR-006:** GraphQL/REST/RSocket 3채널 동시 노출
- **NFR-007:** cache reload는 인스턴스별 single-flight. 클러스터 분산 lock은 초기 범위에 포함하지 않음

### 안정성 및 가용성 (Reliability & Availability)

- **NFR-008:** cache 이벤트 유실 시 TTL 5분 fallback으로 정합성 회복
- **NFR-009:** 일반 audit은 soft-fail, 운영 관리 audit은 soft-fail 기본 + hard-fail opt-in
- **NFR-010:** LoginInUser 만료는 멱등(update 0건이면 이미 만료된 것으로 간주)
- **NFR-011:** outbox 이벤트는 transaction commit 후 publisher가 비동기 dispatch

### 보안 (Security)

- **NFR-012:** 외부 응답에 reason code(`PASSWORD_MISMATCH`, `LOGIN_ID_NOT_FOUND`, `TENANT_NOT_FOUND`, `ACCOUNT_LOCKED` 등) 기본 숨김
- **NFR-013:** 외부 응답에 비밀번호, 비밀번호 hash, OTP, token, refresh token, secret, 과도한 개인정보 미포함
- **NFR-014:** `LOGIN_ID_AMBIGUOUS` 같은 데이터 정합성 오류는 “일시적으로 로그인할 수 없음”으로 매핑, audit/log에 reason 기록
- **NFR-015:** tenant 식별 실패 또는 공통 infra 장애 시 fail-closed
- **NFR-016:** 동일 LOGIN_ID 실패/성공 응답 타이밍 동등화(dummy password verification)
- **NFR-017:** 비밀번호 hash에 컴포넌트/알고리즘 식별 metadata 포함(legacy hash는 legacy encoder로 검증 후 lazy rehash)
- **NFR-018:** 외부 연동 매핑 해제 시 일정 보존 기간 동안 다른 사용자에게 재연결 불가

### 유지보수성 (Maintainability)

- **NFR-019:** cmm → service/persistence/inter → default → adapter → server 단방향 의존
- **NFR-020:** 도메인 내부 Service는 타 도메인의 내부 Service를 직접 참조하지 않음
- **NFR-021:** `now-inter` facade는 service 내부로 내려가지 않음
- **NFR-022:** `@DynamicUpdate`로 변경 컬럼만 update
- **NFR-023:** 모든 모듈에 JPA Entity/DTO/Service/Repository가 1:1 대응, 일관된 네이밍 컨벤션

### 관측 가능성 (Observability)

- **NFR-024:** 로그인 API/관리 API는 구조화 로그(`log4j2-spring.xml`)로 audit/error log 분리
- **NFR-025:** SQL slow query 500ms 이상 시 `LOG_QUERIES_SLOWER_THAN_MS` 로그
- **NFR-026:** GraphQL 응답 schema printer 활성화(`schema.printer.enabled: true`)
- **NFR-027:** `LOGIN_SUCCESS`/`LOGIN_ACCESS_EXPIRED` outbox dispatch 성공/실패 카운트
- **NFR-028:** config cache invalidate/reload 이벤트 카운트

## 사용자 인터페이스 요구사항

> UI는 `now-login` 도메인 자체가 아니라 webmvc 템플릿(`template/grid/*.html`)에 노출되지만, 도메인 데이터 모델에 강하게 결합된다. 본 절은 템플릿 화면의 데이터 요구를 정리한다.

### 주요 화면

| 화면 ID | 화면명 | 주요 기능 | 데이터 |
|---|---|---|---|
| UI-001 | `gridLoginUserInfo.html` | 사용자 정보 그리드 | `LoginUserInfo` 컬럼 (userId, loginStatus, lockedYn, lastLoginTime 등) |
| UI-002 | `gridLoginInUser.html` | 유효 접속 그리드 | `LoginInUser` 컬럼 (userOid, clientOid, loginIp, expiredYn, startTime, nextExpiredTime, maxExpiredTime) |
| UI-003 | `gridLoginHistory.html` | 로그인 이력 그리드 | `LoginHistory` 컬럼 (userId, userName, loginIp, successYn, userType, authType, message, insertTime) |
| UI-004 | `gridLoginDbCache.html` | DB cache 그리드 | groupId, cacheName, cacheValue |
| UI-005 | `gridLoginCache.html` | 메모리 cache 그리드 | groupId, cacheName, cacheValue |
| UI-006 | `gridLoginAuthCode.html` | 인증 코드 그리드 | oid, sid, queryString, expired, maxExpiredTime |
| UI-007 | `gridLoginAlk.html` | 외부 연동 그리드 | alkType, alkSite, alkId, userOid |

### 사용자 경험 요구사항

- **UX-001:** 그리드는 GraphQL Query 기반 페이지네이션(`listWithPage`) 사용
- **UX-002:** 잠금/실패 카운터는 시각적으로 강조 표시
- **UX-003:** audit 이력 화면은 필터(기간, userId, successYn, authType) 지원
- **UX-004:** 정책 변경 화면은 변경 전/후 비교 표시

### 화면 설계 문서

- **WF-001:** wireframe은 `now-login-webmvc-server/src/main/resources/template/grid/*.html` 참조
- **UI-Design-001:** `*.ui.info.js` 컬럼 정의 참조
- **Query-001:** `*.gql.query.js` GraphQL query 정의 참조

## 시스템 동작 및 상태 요구사항

### 주요 처리 흐름

**로그인 판정 파이프라인**

1. loginid 형식 검증
2. 공통 infra에서 loginid → tenant + LoginUserInfo 조회
3. tenant 식별 실패/사용자 없음: 외부에는 일반 로그인 실패, 내부 audit/log에 reason 기록
4. tenant schema 선택
5. tenant login config cache 조회 또는 lazy load
6. tenant 인증 상태 조회 (`lockedYn`, `passFailCount`, `loginStartTime`/`loginEndTime`)
7. 사전 정책 확인: 잠금 상태, 접속 가능 시간, 로그인 허용 여부
8. 비밀번호 검증 (`passwordSalt` + 컴포넌트 metadata)
9. 실패 횟수 증가 또는 성공 시 `passFailCount` 초기화
10. 2FA 필요 여부 판단(`twoFactorYn=Y` + tenant 정책)
11. `PENDING_2FA` 또는 `LOGIN_SUCCESS` 반환
12. `LOGIN_SUCCESS` 시: `lastLoginTime`/`preLoginTime`/`loggedCount + 1`/`LoginInUser` 생성/`LoginHistory` append/outbox 이벤트 저장 (단일 transaction)

### 상태 정의

| 상태 | 설명 | 진입 조건 | 종료 조건 |
|---|---|---|---|
| INIT | 신규 사용자 초기 상태 | 사용자 등록 시 | ACTIVE/REJECT/OUT 등 |
| ACTIVE | 정상 활성 상태 | `LoginUserInfo.loginStatus = ACTIVE` | 정책 변경 또는 OUT |
| CHANGE_PW | 비밀번호 변경 필요 | `loginStatus = CHANGE_PW` | 변경 완료 |
| LOCKED | 계정 잠김 | `lockedYn = Y` AND `now < lockedTime + accountLockDuration` | 자동 만료 또는 admin unlock |
| PASSWORD_VERIFIED | 비밀번호 검증 통과, 2FA 미완료 | `twoFactorYn = Y` and 2FA 필요 | 2FA 성공 → LOGIN_SUCCESS, 2FA 실패/만료 |
| PENDING_2FA | 2FA 진행 대기 | `PASSWORD_VERIFIED` + 2FA challenge 발급 | 2FA 검증 완료 또는 만료 |
| LOGIN_SUCCESS | 최종 로그인 성공 | 모든 검증 통과 | 후속 토큰/세션 발급 시작 |
| LOGIN_FAILED | 로그인 실패 | 비밀번호 불일치, 잠금, tenant 없음 등 | 외부에 일반 실패로 응답 |
| IDLE_TIMEOUT | LoginInUser idle 만료 | `nextExpiredTime <= now` | LoginInUser expire + outbox |
| MAX_LIFETIME_EXPIRED | LoginInUser 절대 만료 | `maxExpiredTime <= now` | LoginInUser expire + outbox |
| DUPLICATE_LOGIN_POLICY | 중복 로그인 정책 만료 | tenant 정책상 동시 접속 초과 | LoginInUser expire + outbox |
| OUT | 회원 탈퇴 (행은 남김) | 회원 탈퇴 처리 | 영구(다른 테이블 FK 보존) |

### 상태 전이 규칙

- INIT → ACTIVE (활성화)
- ACTIVE → CHANGE_PW (비밀번호 변경 필요)
- ACTIVE → LOCKED (실패 threshold 도달)
- LOCKED → ACTIVE (자동 만료 또는 admin unlock)
- ACTIVE → OUT (탈퇴)
- PASSWORD_VERIFIED → PENDING_2FA (2FA challenge 발급)
- PENDING_2FA → LOGIN_SUCCESS (2FA 검증 성공)
- LOGIN_SUCCESS → IDLE_TIMEOUT / MAX_LIFETIME_EXPIRED / DUPLICATE_LOGIN_POLICY / ADMIN_TERMINATED / USER_LOGOUT / SECURITY_POLICY / SYSTEM_CLEANUP (LoginInUser expire)
- 허용되지 않는 전이(예: INIT → LOGIN_SUCCESS, ACTIVE → PASSWORD_VERIFIED 건너뜀)는 거부

### 예외 및 장애 처리

| 상황 | 기대 동작 |
|---|---|
| 잘못된 LOGIN_ID | `LOGIN_FAILED` 외부 응답, 내부 audit/log에 `LOGIN_ID_NOT_FOUND` reason, dummy password verification으로 타이밍 동등화 |
| 잘못된 비밀번호 | `LOGIN_FAILED` 외부 응답, `passFailCount + 1`, threshold 도달 시 `lockedYn=Y`, `lockedTime=now` |
| 존재하지 않는 LOGIN_ID에 대한 `passFailCount` 증가 | 증가시키지 않음(audit만 남김) |
| tenant 식별 실패 | fail-closed, 외부에는 일반 로그인 실패, 내부에 `TENANT_NOT_FOUND` reason |
| 공통 infra 장애 | fail-closed, 외부에는 일반 로그인 실패, 내부에 `INFRA_UNAVAILABLE` reason |
| config service 장애 | 보수적 기본값 fallback(2FA는 fail-closed) |
| DB 연결 실패 | 예외 파이프라인, 외부에 일시적 오류, audit/log에 상세 |
| 동시 로그인 시도로 인한 row 갱신 충돌 | 조건부 update 0건이면 최신 상태 재조회 후 재판정 |
| 동일 loginAttemptId로 중복 요청 | 멱등, LoginInUser/outbox 중복 생성 없음 |
| LoginInUser 만료 재요청 | 멱등, expire/outbox 중복 발행 없음 |
| GraphQL/REST 도메인 오류 | GlobalErrorExceptionHandler 또는 GlobalErrorRestExceptionHandler로 일관된 에러 응답 |

## 제약 사항 및 의존성

### 기술적 제약

- **제약-001:** JDK 25, Spring Boot 4.0+, Spring Data JPA, Spring GraphQL
- **제약-002:** GraphQL schema는 통합 `graphqlall`이 source of truth. 도메인 `graphql/` 신규 추가 금지
- **제약-003:** 모놀리식 / repository 분리 두 구성을 동시에 지원. 모놀리식에서는 REST Adapter 사용 금지
- **제약-004:** 도메인 내부 Service는 타 도메인의 내부 Service를 직접 참조하지 않음
- **제약-005:** now-login-graphql-service-default의 `now-inter:common` 의존은 GraphQL/응용 단계에만 머무름
- **제약-006:** Spring Security의 권한 검증은 `now-am` security filter 책임이며 now-login은 신뢰

### 외부 의존성

| 의존 대상 | 설명 | 영향 |
|---|---|---|
| `now-cm` | 공통 DTO/유틸/password encoder/cache/repository·service 추상 | 없으면 도메인 빌드 불가 |
| `now-inter:common` | GraphQL/응용 단계에서 다른 도메인의 InterService facade 호출 | GraphQL service가 facade로 사용 |
| `now-am` security filter | 운영 관리 API/비밀번호 검증 권한 사전 검증 | 미적용 시 권한 없는 호출이 now-login에 도달 |
| 외부 토큰/세션 도메인 | 토큰/세션 발급/폐기. 별도 진행 중 | `LoginInUser` 변경 후속 처리 |
| 외부 OAuth Provider | SNS/SSO 인증 결과 검증 | 미연동 시 SNS 로그인 사용 불가 |
| config event channel | tenant login config 변경 이벤트 | 미연동 시 cache가 stale 유지(TTL 5분까지) |
| outbox publisher | LOGIN_SUCCESS/LOGIN_ACCESS_EXPIRED dispatch | 미구현 시 로그인 성공 신호가 외부 도메인에 전달되지 않음 |
| 운영 DB DDL | `now_login_*` 테이블 생성 | JPA `ddl-auto=create`에 의존하지 않으려면 마이그레이션 필요 |

### 전제 조건 (Assumptions)

- **전제-001:** `now-am` security filter는 `now-login` 호출 전에 admin/operator 권한을 사전 검증한다
- **전제-002:** 외부 토큰/세션 도메인은 `LoginInUser`의 outbox 이벤트를 받아 후속 처리를 시작한다
- **전제-003:** `now-cm`의 `CmCache`/`PasswordEncoderFactory`/CmService/CmRepository/AbstractJPAAdapter/AbstractEntity가 안정화되어 있다
- **전제-004:** 공통 infra DB는 `loginid` 전역 유일 unique index를 보장한다
- **전제-005:** 통합 GraphQL schema는 `now-cm/now-cm-webmvc-boot/src/main/resources/graphqlall`이 source of truth이다
- **전제-006:** 운영 DB는 Oracle/MySQL/MSSQL/MariaDB 중 하나로 결정되며 dbquery xml이 분기되어 있다

## 요구사항 우선순위 및 릴리스 계획

### MVP 범위

최초 릴리스에 반드시 포함되어야 하는 기능입니다.

- [ ] FR-001 (LoginUserInfo CRUD + 3채널 노출)
- [ ] FR-002 (add 시 기본값 자동 설정)
- [ ] FR-003 (getByLoginId + LOGIN_ID 전역 유일)
- [ ] FR-004 (lock/unlock)
- [ ] FR-005 (changePassword/delayChangePassword)
- [ ] FR-006 (listValid)
- [ ] FR-007 (expire 멱등)
- [ ] FR-008 (changeNextExpiredTime)
- [ ] FR-009 (LoginConfig Event 발행)
- [ ] FR-010 (LOGIN_CONFIG_MAP cache 적재)
- [ ] FR-011 (cache invalidation + TTL fallback)
- [ ] FR-012 (LoginHistory audit)
- [ ] FR-013 (LoginAlk upsert + UK)
- [ ] FR-014 (getByAlk)
- [ ] FR-015 (plusLoggedCount)
- [ ] FR-016 (LOGIN_SUCCESS outbox)
- [ ] FR-017 (외부 응답 reason code 숨김)
- [ ] FR-018 (민감정보 payload 미포함)
- [ ] FR-019 (tenant 식별 fail-closed)
- [ ] FR-021 (통합 GraphQL schema)
- [ ] FR-022 (JPA/REST Adapter 두 경로)
- [ ] FR-023 (InterService 4종)
- [ ] FR-025 (2FA 정책 fail-closed)
- [ ] FR-026 (LOGIN_ACCESS_EXPIRED outbox)
- [ ] FR-027 (loginAttemptId unique)
- [ ] FR-028 (성공 시 단일 transaction)

### 릴리스별 기능

| Release | 주요 기능 | 목표 |
|---|---|---|
| MVP (m100) | FR-001 ~ FR-019, FR-021 ~ FR-028 (Must) | 비밀번호 로그인 판정 + LOGIN_ID 유일성 + 정책 cache + audit 기반 |
| v1.0 (m200) | FR-020, FR-024, FR-029, FR-030 (Should) | LoginAuthState 분리 검토, 부수 cache, 2FA 분리 카운터, SNS/SSO 로그인 |
| v1.1 (m300) | NFR-007, NFR-027, NFR-028 (관측성 강화) | outbox dispatch 모니터링, config cache 이벤트 카운트 |
| v2.0 (m400) | 별도 `LoginAuthState` 분리, 2FA challenge 모델 | 인증 상태 모델 분리로 동시성·audit 강화 |

## 검증 및 인수 기준

### 요구사항 검증 방법

| 검증 유형 | 목적 |
|---|---|
| Unit Test | Service/Repository 단위 동작 검증 (DefaultLoginUserInfoService.add 기본값, DefaultLoginInUserService.listValid 조건, DefaultLoginAlkService.add upsert 등) |
| Integration Test | JPA Adapter ↔ DB, REST Adapter ↔ repository controller, GraphQL Query/Mutation ↔ 통합 schema 검증 |
| API Test | GraphQL/REST endpoint 응답 스키마 일치, InterService facade 시그니처 일치 |
| Performance Test | P95 응답 시간, LOGIN_CONFIG_MAP cache 적중률, 동일 LOGIN_ID 타이밍 동등성 |
| Security Test | 외부 응답에 reason code/민감정보 미노출, fail-closed 동작, LOGIN_ID_AMBIGUOUS 매핑 |
| Acceptance Test | UC-001~UC-007 end-to-end 시나리오 |

### 요구사항 추적성 (Traceability)

| 요구사항 ID | 관련 Use Case | 인수 기준 | 테스트 ID |
|---|---|---|---|
| FR-001 | UC-001, UC-003 | AC-001, AC-003 | TC-001 |
| FR-002 | UC-001 | AC-001, AC-005 | TC-002 |
| FR-004 | UC-003 | AC-002 | TC-003 |
| FR-006 | UC-005, UC-007 | AC-010 | TC-004 |
| FR-007 | UC-005, UC-007 | AC-010, AC-011, AC-012, AC-013 | TC-005 |
| FR-010 | UC-004 | AC-020, AC-021, AC-022, AC-023 | TC-006 |
| FR-011 | UC-004 | AC-021, AC-022 | TC-007 |
| FR-016 | UC-001, UC-005 | AC-030, AC-031, AC-032, AC-033 | TC-008 |
| FR-017 | UC-001, UC-002 | (reason code 미노출) | TC-009 |
| FR-019 | UC-001, UC-002 | (fail-closed) | TC-010 |
| FR-022 | - | (모놀리식/분리 구성 동작) | TC-011 |
| FR-023 | - | (InterService 시그니처) | TC-012 |
| NFR-001 | - | (P95 500ms) | PT-001 |
| NFR-002 | - | (cache 적중률 95%) | PT-002 |
| NFR-003 | - | (타이밍 차이 5%) | ST-001 |
| NFR-012 | - | (reason code 미노출) | ST-002 |
| NFR-018 | - | (재연결 차단) | ST-003 |

### 완료 기준 (Definition of Done)

- [ ] 모든 Must 요구사항 구현 완료 (FR-001~FR-019, FR-021~FR-028)
- [ ] 모든 필수 인수 기준 충족 (AC-001~AC-005, AC-010~AC-013, AC-020~AC-023, AC-030~AC-033)
- [ ] 주요 테스트 통과(Unit + Integration + API)
- [ ] 성능 및 보안 기준 충족(NFR-001, NFR-002, NFR-012, NFR-018)
- [ ] 치명적 결함 해결(외부 응답 reason code 노출, fail-open 동작 등)
- [ ] 관련 문서 최신화(Overview/Architecture/Database/GLOSSARY, ADR)
- [ ] 릴리스 승인 완료

## 미결 사항 및 주요 결정

### 미결 사항 (Open Questions)

| ID | 내용 | 담당자 | 상태 |
|---|---|---|---|
| Q-001 | 운영 DB에 `now_login_*` 테이블의 명시적 DDL 마이그레이션 도구(Flyway/Liquibase 등) 도입 여부 | Tech Lead | Open |
| Q-002 | 2FA challenge 별도 모델(`LoginAuthCode` 재사용 vs 별도) | Architect | Open |
| Q-003 | 도메인 내부 `graphql/` 디렉터리 자동 동기화/삭제 task | Architect | Open |
| Q-004 | 운영 audit hard-fail 대상 API 매트릭스 | Security Engineer | Open |
| Q-005 | `LoginDbCache`/`LoginCache`/`LoginAuthCode`의 향후 방향(통합/분리) | Architect | Open |
| Q-006 | SNS/SSO 매핑 보존 기간 및 ownership transfer 워크플로 정책 | Security Engineer | Open |
| Q-007 | 비밀번호 hash 컴포넌트 마이그레이션 시점(tenant별 lazy rehash vs 일괄) | Security Engineer | Open |
| Q-008 | `LOGIN_ID_AMBIGUOUS` 등 정합성 오류의 외부 응답 코드 매핑 | Architect | Open |
| Q-009 | 이중 JPA 엔티티 디렉터리(now-login-persistence-jpa-entity vs `...-entity-schema`)의 정리 | Architect | Open |

### 주요 결정 사항 (Decisions)

| ID | 결정 내용 | 결정일 | 관련 문서 |
|---|---|---|---|
| D-001 | `now-login`은 토큰/세션 발급 책임을 갖지 않는다. 토큰/세션은 별도 도메인. `LoginInUser.sessionId`는 reference만 보관 | 2026-10-19 (CONTEXT 기준) | ADR 0002 |
| D-002 | `LoginInUser`는 외부 세션/토큰이 아니라 now-login 내부의 “유효 접속 상태”이다 | 2026-10-19 | ADR 0006 |
| D-003 | `LOGIN_ID`는 전역 유일이며 공통 infra DB의 단일 컬럼 unique index가 최종 보장 | 2026-10-19 | ADR 0003 |
| D-004 | tenant login config cache는 tenant별 single-flight + 이벤트 즉시 무효화 + TTL 5분 fallback | 2026-10-19 | ADR 0004 |
| D-005 | 로그인 성공/접속 만료 이벤트는 outbox 패턴으로 발행. 동일 `loginAttemptId` unique 제약으로 멱등성 보장 | 2026-10-19 | ADR 0007 |
| D-006 | `now-login`은 `now-am` security filter의 권한 사전 검증을 신뢰하며 권한 없는 호출 방지를 직접 책임지지 않는다 | 2026-10-19 | ADR 0001 |
| D-007 | `expiredCause` 표준 enum 7종 강제: `USER_LOGOUT`, `ADMIN_TERMINATED`, `DUPLICATE_LOGIN_POLICY`, `IDLE_TIMEOUT`, `MAX_LIFETIME_EXPIRED`, `SECURITY_POLICY`, `SYSTEM_CLEANUP` | 2026-10-19 | (CONTEXT §9) |
| D-008 | 외부 응답에서 `LOGIN_FAILED`의 세부 reason code는 기본 숨김. `PENDING_2FA`는 제한적으로 노출 가능 | 2026-10-19 | (CONTEXT §9) |
| D-009 | 비밀번호 hash는 컴포넌트 식별 metadata를 hash 문자열 prefix에 포함 저장, lazy rehash | 2026-10-19 | (CONTEXT §15) |
| D-010 | 통합 GraphQL schema(`graphqlall`)가 source of truth이며 도메인 `graphql/`는 잠재적 삭제 대상 | 2026-10-19 | (CONTEXT §8) |
