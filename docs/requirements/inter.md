---
type: Requirements
title: "연동 도메인 요구"
description: "연동 도메인의 제품 범위와 외부 연계 기능, 이관 시점의 수락 조건을 정리한다."
tags: [요구사항, 연동, 도메인]
---
# 연동 · 도메인 요구

[요구 색인](README.md) · [구현 패턴](../design/patterns.md) · [검증](../review/checks.md)

`now-inter` · 이관 시점의 범위와 검증 조건이다. 설계안·보류·과거 판정은 현행 구현의 증거로 사용하지 않는다.

## 제품 범위

### 포함 범위 (In-Scope)

이번 릴리스에서 `now-inter`가 제공하는 기능/시스템:

- **인터페이스 계약 (12종)**
  - 인증/로그인: LoginInterService / AuthInterService / AuthCodeInterService / TwoFactorInterService / PasswordInterService
  - 사용자/회사/클라이언트: UserInfoInterService / ClientCheckInterService
  - 정책/스키마: ConfigInterService / ConfigLoginInterService / SchemaInterService
  - 보안/유틸: CryptoUtilInterService / RollbackEventInterService
- **데이터 전송 객체 (11종 컨테이너)**
  - 인증/로그인: `Login` / `LoginCheck` / `AuthCheck` / `Logout` / `AuthCode` / `ClientCheck`
  - 캐시 컨테이너: `CorpModel` / `ShareModel`
  - 감사: `AuditLog`
  - Ajax/GraphQL: `AjaxDTO` / `AjaxGqlDTO`
- **추상 골격 (8종)**
  - 도메인 표준: AbstractConfigInterService / AbstractConfigLoginInterService / AbstractPasswordInterService
  - 캐시 표준: AbstractSolidCache<T>
  - Web/보안 표준: `AbstractSecurityConfig` / AbstractAjaxGqlController<D, ID> / AbstractAdminTemplateController / AbstractAdminHttpActionController
- **기본 구현 서비스 (17종)** — `${bean.<name>.service:default<Name capitalized>Service}` 빈 이름 규칙
  - 인증: DefaultLoginInterService / DefaultAuthInterService / DefaultAuthCodeInterService
  - 정책: DefaultConfigInterService / DefaultConfigLoginInterService / DefaultSchemaInterService
  - 사용자/클라이언트: DefaultUserInfoInterService / DefaultClientCheckInterService
  - 비밀번호: DefaultPasswordInterService / DefaultPasswordValidator
  - 보안/유틸: DefaultCryptoUtilInterService / DefaultRollbackEventInterService / DefaultKeyPairInterService / ServerKeyPairInterService / AlwaysTrueTwoFactorInterService
  - 부수: DefaultSnsInterService / DefaultLogDataInterService / ResourceMenuNodeInterService
- **2-level SolidCache (5종)**
  - 범용: DefaultSolidCache<T> (group/clazz/cacheTime 주입)
  - 도메인별: HrUserSolidCache / CtClientSolidCache / CorpCompanySolidCache / StringSolidCache
- **Spring Security 컴포넌트 (16종)**
  - 골격: `AbstractSecurityConfig`
  - 인증 흐름: SecurityAuthenticationProvider / `SecurityUserDetails` / SecurityAuthenticationSuccessHandler / SecurityAuthenticationFailureHandler / `SecurityAuthenticationException`
  - 인가/세션: `SecurityAuthenticationEntryPoint` / SecurityAccessDeniedHandler / SecurityLogoutSuccessHandler / `SecuritySessionInformationExpiredStrategy`
  - 디테일: `SecurityWebAuthenticationDetails` / `SecurityWebAuthenticationDetailsSource`
  - 인코더/로깅: `SecurityPasswordEncoder` / SecurityLoggedInfoService / SecurityHttpLoggedInfoService / SecurityLogService
- **Web 액션/컨트롤러**
  - GraphQL/Ajax 표준: AbstractAjaxGqlController<D, ID> + DefaultRestActionController / DefaultHtmlActionController / DefaultSnsHtmlActionController
  - Http 액션: `DefaultLoginHttpAction` / `DefaultSnsAuthHttpAction` / `DefaultSnsResultHttpAction` / `DefaultChangePwHttpAction`
  - 어드민 매핑: AbstractAdminTemplateController (GET/POST `/adm/**`) + AbstractAdminHttpActionController (`/mng/login`, `/adm/change/pw`)
  - 어드민 액션: `DefaultAdminLoginHttpAction` / `DefaultAdminChangePwHttpAction` / `DefaultAdminTemplateHtmlHttpAction`
  - 부수 HTTP 서비스: PersistHttpParamService / DefaultFileUploadService / DefaultHttpModelService / DefaultHttpLoggedInfoService / DefaultHttpLoginSuccessService / DefaultHttpLoginFailService / DefaultAdminHttpModelService

### 제외 범위 (Out-of-Scope)

이번 릴리스에서 `now-inter`가 직접 제공하지 않는 기능:

- **JPA Entity / `@Entity` 클래스** — 영속 모델은 각 도메인(`now-hr`, `now-corp`, `now-ct`, `now-login`)이 소유. `now-inter`는 DTO만 보유.
- **도메인 비즈니스 로직** — 사용자 인사 로직, 회사 정책 자체, 클라이언트 grant 검증의 비즈니스 룰 등.
- **GraphQL/REST 어댑터의 운영 구현체** — 실제 GraphQL Query/Mutation 정의는 `now-cm/now-cm-webmvc-boot`의 통합 schema(`graphqlall/`)에서 담당. `now-inter`는 `dto/AjaxGqlDTO` 컨테이너만 제공.
- **DB 마이그레이션** — `now-inter`는 영속 모델을 가지지 않으므로 Flyway/Liquibase 마이그레이션 없음.
- **외부 IdP 직접 연동** — OAuth2/OIDC IdP와의 handshake 코드는 각 도메인이 담당. `now-inter`는 `ClientCheck` DTO와 ClientCheckInterService 계약만 제공.
- **UI/프론트엔드** — Thymeleaf 템플릿, JS 라이브러리, REST API 클라이언트 SDK는 범위 밖.
- **`web-common` 인터페이스-only 모듈의 src 디렉터리** — AGENTS.md에 선언만 되어 있고 실제 소스 없음. 향후 별도 작업으로 분리 예정.
- **`Login.Info.get(name)` 버그 수정** — `if (dataMap != null) return null;` 조건 반전 의심. 후속 작업.
- **LoginInterService.validateUser 구현** — 현재 `TODO` 상태.
- **SecurityAuthenticationFailureHandler.loginHistory/addAuditLog 활성화** — 현재 주석 처리.

### 향후 확장 기능 (Future Enhancements)

- **WebCommon 인터페이스-only 모듈 분리** — 현재 `web-common`은 AGENTS.md에 선언만 있고 `src/` 미존재. 향후 인터페이스-only 모듈로 분리하여 도메인이 자체 구현을 더 명확하게 제공할 수 있도록 한다.
- **`web-common-impl`의 인터페이스 추출** — 현재 `DefaultLoginHttpAction` 등은 인터페이스 없이 직접 클래스. 향후 `LoginHttpAction` 인터페이스를 도입하여 도메인이 액션을 교체할 수 있게 한다.
- **`Login.Info.get(name)` 버그 수정** — `if (dataMap != null) return null;`이 반전 조건으로 추정. 의도는 `dataMap == null`이어야 함. 후속 작업에서 검토.
- **SecurityAuthenticationFailureHandler.loginHistory/addAuditLog 활성화** — 현재 두 메서드는 주석 처리. 운영 환경 활성화를 위한 트랜잭션 경계/예외 안전성 검토.
- **LoginInterService.validateUser 구현** — 현재 `TODO` 상태. 미구현.
- **AbstractSolidCache 정리 인터페이스 확장** — 현재 `cleanUp()`은 no-op. 캐시 통계/모니터링을 위한 cleanup 정책 마련.
- **국제화(i18n) 키 표준화** — `AuditLog.Event` ↔ i18n 메시지 키(`audit.event.user.auth` 등) 매핑 표준화.
- **GraphQL 스키마 자동 생성** — `dto/*` 컨테이너에서 GraphQL type 정의 자동 생성 (스키마 drift 방지).

## 기능 요구사항

### 기능 요구사항 목록

| ID | 기능 영역 | 요구사항 | 우선순위 | 상태 |
|---|---|---|---|---|
| FR-001 | 인증/로그인 | LoginInterService.login(Login.Request) 호출 시 `Login.Response(valid, exceedDuplicate, duplicateMethod, info, expiredList)`를 반환한다 | Must | Draft |
| FR-002 | 인증/로그인 | LoginInfoInterService.listValid(userOid, loginDevice)로 유효 세션 목록 조회 시 expiredYn='N' + nextExpiredTime/maxExpiredTime > now 인 행만 반환한다 | Must | Draft |
| FR-003 | 인증/로그인 | 동일 사용자 유효 세션이 `maxDuplicateCount` 초과 시 `processDuplicateLogout`이 가장 오래된 세션을 expire 하거나 `processDuplicateException`이 예외를 발생시킨다 | Must | Draft |
| FR-004 | 인증/로그인 | `LoginCheck.Response.nextExpiredTime`/`maxExpiredTime`을 -1L 기본값으로 하여 호출자가 idle/max 만료 시점을 알 수 있다 | Must | Draft |
| FR-005 | 인증 | AuthInterService.authenticate(AuthCheck.Request)가 `authMethod=IDPW`/`ALK`/`SNS`/`LOGOUT`별로 검증을 분기하고 `AuthCheck.Response(valid, authMethod, userOid, compOid, userId, twoFactorYn, loginStatus, passFailCount, maxFailCount, passChangedTime, lastLoginTime, preLoginTime, exceedDuplicate, params, exception)`를 반환한다 | Must | Draft |
| FR-006 | 인증 | `AuthCheck.Request.authCheckOnly=true`이면 ID/PW 일치 여부만 검증(부분 인증)하고, false이면 전 단계 로그인 가능 상태 검증까지 수행한다 | Must | Draft |
| FR-007 | 인증 | `AuthCheck.Request.clear()` 호출 시 `passBytes`/`trsPassword`/`password`/`userId`를 null 로 wipe하여 메모리 누수 방지 | Must | Draft |
| FR-008 | 2FA | TwoFactorInterService.checkValue(CmmDTO.Holder) 호출 시 인증 코드 일치 여부를 boolean으로 반환한다. `getAuthValue(...)`로 유효 2FA 코드 발급 | Should | Draft |
| FR-009 | 2FA | AlwaysTrueTwoFactorInterService는 모든 검증을 통과시켜 개발/test profile에서 사용 가능 | Should | Draft |
| FR-010 | 비밀번호 | PasswordInterService.newPassword(int length) 호출 시 random alpha-num 비밀번호를 `char[]`로 반환한다 | Must | Draft |
| FR-011 | 비밀번호 | PasswordInterService.isPasswordChange(long passwordChangeTime)이 `(now - changedTime) > period * MILLIS_PER_DAY`이면 true 반환 | Must | Draft |
| FR-012 | 비밀번호 | `password.use.salt=true`이면 salt를 생성(길이 `password.salt.length`, 기본 32)하여 hash에 혼합, false이면 salt 미사용 | Must | Draft |
| FR-013 | 비밀번호 | PasswordInterService.changePassword(oid, oldPw, newPw)/`delayChangePassword(oid)`/`initPassword(...)`/`checkPassword(oid, char[])`/`checkPassword(info, CharSequence)` 시그니처를 제공한다 | Must | Draft |
| FR-014 | 비밀번호 | DefaultPasswordValidator가 `passwordValidator.check(ValidParam)`을 호출하여 비밀번호 복잡도(영문/숫자/특수문자 조합) 검증 | Must | Draft |
| FR-015 | 클라이언트 | ClientCheckInterService.checkAndInfo(req)로 client_id/client_secret/redirect_uri/IP 검증을 분리된 시그니처로 수행, 응답 `valid`/`CtClient.DTO client`/`uriMap` 반환 | Must | Draft |
| FR-016 | 클라이언트 | ClientCheckInterService.validUser(req)로 사용자가 client에 속해 있는지 확인 (`checkUser=true`일 때만) | Should | Draft |
| FR-017 | 인증 코드 | AuthCodeInterService.newAuthCode(req)가 `maxExpiredTime`까지 유효한 1회성 인증 코드를 발급하고 `AuthCode.Response(oid, compOid, userOid, userId, clientOid, clientId, sid, queryString, customInfo, expiredTime, expired, params, exception)` 반환 | Must | Draft |
| FR-018 | 인증 코드 | AuthCodeInterService.checkAndInfo(req)가 유효성 검증 + 정보 회신, 만료 시 `exception` 세팅 | Must | Draft |
| FR-019 | 인증 코드 | AuthCodeInterService.expire(req)로 강제 만료 처리 | Should | Draft |
| FR-020 | 사용자 | UserInfoInterService.add(HrUser.DTO)/`get(oid[,isAdmin])`/`getById(userId[,isAdmin])`/`toMap(CmUserInfo)` 시그니처 제공. `isAdmin=true`이면 관리자 권한 스냅샷 포함 | Must | Draft |
| FR-021 | 정책 | ConfigInterService.getString|Int|Long|Double|Boolean|ArrayString|ListString|Map 시그니처를 통해 타입 안전 조회 | Must | Draft |
| FR-022 | 정책 | ConfigLoginInterService가 ConfigInterService와 동일 시그니처를 `compOid` 없이 `key`만으로 제공 | Must | Draft |
| FR-023 | 정책 | `getMap(key)`은 JSON 문자열을 `Map<String,String>`으로 파싱하고, 실패 시 defaultValue 반환 | Must | Draft |
| FR-024 | 스키마 | SchemaInterService.get(compOid, defaultValue)로 멀티테넌트 DB schema명 조회, 기본값은 `CmConst.DEFAULT_SCHEMA="public"` | Must | Draft |
| FR-025 | 캐시 | HrUserSolidCache/CtClientSolidCache/CorpCompanySolidCache/StringSolidCache가 L1(로컬 in-memory, 60s, max 1000) + L2(분산, 300s) 캐시 동작 | Must | Draft |
| FR-026 | 캐시 | LocalDistSolidCache<T> 패턴으로 L1(`DefaultCmCache`) + L2(DefaultSolidCache<T>) 합성, 캐시 그룹(`HR_USER`/`CT_CLIENT`/`CORP_COMPANY`/`CMM_STR_SOLID_CACHE`) 단위 evict 가능 | Must | Draft |
| FR-027 | 캐시 | DefaultSolidCache<T>가 group/clazz/cacheTime을 생성자 인자로 받는 범용 구현 제공 | Should | Draft |
| FR-028 | 감사 | `AuditLog.Event`의 60여 종 상수로 보안/인증/암호화/클라이언트 이벤트를 표준화 | Must | Draft |
| FR-029 | 감사 | `AuditLog.DTO(requestId, eventType, success, userOid, userId, clientOid, clientId, accessIp, serverIp, eventTime, entityData, eventNote, nameMsgId, msgId, msgArgs)` 필드로 audit 표준화 | Must | Draft |
| FR-030 | Ajax/GraphQL | AbstractAjaxGqlController<D, ID>.add(Param)/edit(Param)/remove(ID)/get(ID)/list(Param)/listWithPage(Param)/processError(...) 표준 액션 제공 | Must | Draft |
| FR-031 | Ajax/GraphQL | `AjaxGqlDTO.Result(data)` 생성자 4종(빈 Map/단건/Map 전체/리스트/페이지) + `getData(key)/setData(key, value)` 접근자 | Must | Draft |
| FR-032 | Ajax/GraphQL | `AjaxGqlDTO.ErrorResult`가 `CmException`을 GraphQL `errors[]`(extensions: success/error/msgArgs/message/dataMap)로 변환 | Must | Draft |
| FR-033 | 보안 | `AbstractSecurityConfig`가 CSRF(CookieCsrfTokenRepository.withHttpOnlyFalse()), CORS(test/local profile), authorize(`/`, `/adm/**`, `/graphql`, `/gpiq`), formLogin(adminLoginUrl/user_id/pw), exceptionHandling, logout(URL matcher/invalidateHttpSession=true), sessionManagement(`changeSessionId()`/`maximumSessions=1`/`expiredSessionStrategy`)를 baseline으로 구성 | Must | Draft |
| FR-034 | 보안 | SecurityAuthenticationFailureHandler.onAuthenticationFailure가 `CmErrorCode.USER_PASSWORD_INCORRECT/ACCOUNT_IS_SLEEPER/ACCOUNT_IS_LOCKED/IP_NOT_ALLOWED`별로 분기하여 i18n 메시지 + redirectUrl 생성 | Must | Draft |
| FR-035 | 보안 | SecurityAuthenticationSuccessHandler.onAuthenticationSuccess가 AJAX/폼 분기 + CSRF 토큰 재발급 + changePw 강제 흐름 + 세션 REDIRECT_URL 소비 | Must | Draft |
| FR-036 | 보안 | SecurityAuthenticationProvider가 `SecurityUserDetails` 발급, `SecurityAuthenticationException`(errorId/msgId/userId/compOid)으로 도메인 예외 표준화 | Must | Draft |
| FR-037 | 보안 | `SecuritySessionInformationExpiredStrategy`가 동일 사용자 중복 로그인으로 인한 세션 만료 시 `?error=LOGOUT_BY_FORCED_EXPIRED` redirect 처리 | Must | Draft |
| FR-038 | 암호화 | CryptoUtilInterService.decryptWebPki(compOid, encData)로 브라우저 Web PKI 암호문을 복호화하고 `CharArrayTime`(메모리 노출 시간 추적) 반환 | Should | Draft |
| FR-039 | 암호화 | KeyPairInterService/ServerKeyPairInterService로 비대칭 키 페어 관리, `AuditLog.Event.SERVER_KEY_ADD/ENABLED/EXPIRED/SEND` 연동 | Should | Draft |
| FR-040 | 부수 | RollbackEventInterService.publish(ShareHistory.DTO)로 업무 데이터 복원 요청 전달 | Should | Draft |
| FR-041 | 부수 | DefaultSnsInterService.newSnsUser(userOid, SnsUserInfo)로 SNS 신규 사용자 자동 생성 + `LoginAlk` 매핑 | Should | Draft |
| FR-042 | 부수 | ResourceMenuNodeInterService.getList(params)로 AmModelInterService.listMenus(compOid, userOid) 호출, `isFlat=true`로 평탄 리스트 반환 | Should | Draft |
| FR-043 | 부수 | DefaultHttpLoginSuccessService/DefaultHttpLoginFailService/DefaultHttpLoggedInfoService/PersistHttpParamService/DefaultFileUploadService/DefaultHttpModelService 부수 HTTP 후킹 | Should | Draft |
| FR-044 | 부수 | DefaultAdminHttpModelService/`DefaultAdminLoginHttpAction`/`DefaultAdminChangePwHttpAction`/`DefaultAdminTemplateHtmlHttpAction` 어드민 부수 컴포넌트 | Should | Draft |
| FR-045 | 메뉴 | ResourceMenuNodeInterService.isFlat()이 true를 반환해 MenuNodeService 인터페이스의 평탄 리스트 동작 | Should | Draft |

**우선순위 기준 (MoSCoW)**

- **Must:** 반드시 구현해야 하는 기능 (FR-001 ~ FR-007, FR-010 ~ FR-013, FR-015, FR-017, FR-018, FR-020 ~ FR-026, FR-028 ~ FR-037)
- **Should:** 중요하지만 필수는 아닌 기능 (FR-008, FR-009, FR-014, FR-016, FR-019, FR-027, FR-038 ~ FR-045)
- **Could:** 여건에 따라 구현할 기능 — 본 PRD 범위에는 없음 (이미 구현된 기능 외 추가 확장)
- **Won't:** 이번 범위에서 구현하지 않을 기능 — §4.2 Out-of-Scope 참조

### 기능별 상세 요구사항

#### FR-001: LoginInterService.login 표준 로그인 흐름

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-001 |
| **기능명** | 도메인 표준 로그인 흐름 |
| **설명** | LoginInterService.login(Login.Request) 호출 시 `processDuplicateLogout` 또는 `processDuplicateException`을 통해 중복 로그인을 처리하고 `LoginInUser`를 등록한다 |
| **목적** | 모든 도메인이 동일한 중복 로그인 정책(`LOGOUT`/`ERROR`)을 공유 |
| **우선순위** | Must |
| **관련 사용자** | Domain Developer |
| **관련 Use Case** | UC-001 |
| **선행 조건** | LoginInterService/AuthInterService/LoginInfoInterService 빈 사용 가능. `LoginInUser` 등록을 위한 now-login 도메인 의존 |
| **입력** | `Login.Request(exceedDuplicate, duplicateMethod, loginDevice, info: Info)` |
| **출력** | `Login.Response(valid, exceedDuplicate, duplicateMethod, info, expiredList)` |
| **처리 규칙** | `duplicateMethod="LOGOUT"`이면 `processDuplicateLogout(userOid, loginDevice)`로 가장 오래된 세션을 expire. `expiredList`에 oid 추가. 그 후 `LoginInUser` 등록 |
| **예외 처리** | `duplicateMethod="ERROR"`이면 `processDuplicateException`이 `CmErrorCode.LOGIN_DUP_COUNT_EXCEEDED` 예외 발생 |
| **관련 요구사항** | FR-002, FR-003, FR-005, FR-006 |

**상세 동작**

1. `Login.Request.info`에서 `userOid`/`userId`/`compOid`/`clientOid`/`clientId`/`authMethod`/`dataMap`을 읽는다.
2. `request.getDuplicateMethod()`가 `"LOGOUT"`이면 `processDuplicateLogout(loginInfo.getUserOid(), request.getLoginDevice())` 호출.
3. `processDuplicateLogout`이 `loginInfoInterService.listValid(userOid, loginDevice)`로 유효 세션 목록을 가져온다.
4. `validCount >= (allowCount=5 - 1)`이면 `delCount = validCount - allowCount + 1`만큼 가장 오래된 세션을 `loginInfoInterService.expire(oid, "LOGIN_DUP_COUNT_EXCEEDED", dto.getUpdateUser())`로 expire.
5. `expiredList`를 `Login.Response.expiredList`에 채워 반환한다.
6. `LoginInUser.DTO.builder().userOid/compOid/clientOid/authMethod(...)`로 신규 세션을 등록한다.

**비즈니스 규칙 (Business Rules)**

- **BR-001-01:** 동일 사용자 유효 세션이 5개 미만이면 추가 expire 없이 신규 세션 등록.
- **BR-001-02:** 만료 기준은 `LoginInUser`의 `insertTime` ASC 정렬.
- **BR-001-03:** `duplicateMethod="LOGOUT"`이면 만료된 세션 목록을 `expiredList`로 응답에 포함.
- **BR-001-04:** `loginDevice="WEB"`이면 WEB 디바이스만, `"MOBILE"`이면 MOBILE만 검사. `null`이면 전체 검사.

**인수 기준 (Acceptance Criteria)**

- [ ] AC-001: 4개 세션이 유효한 상태에서 5번째 로그인 시도 → 5번째 세션 등록 성공, expiredList 비어 있음.
- [ ] AC-002: 5개 세션이 유효한 상태에서 6번째 로그인 시도 (`duplicateMethod="LOGOUT"`) → 가장 오래된 세션 1개 expire, expiredList에 1개 oid 포함.
- [ ] AC-003: 5개 세션이 유효한 상태에서 6번째 로그인 시도 (`duplicateMethod="ERROR"`) → `CmErrorCode.LOGIN_DUP_COUNT_EXCEEDED` 예외 발생.
- [ ] AC-004: `loginDevice="WEB"`으로 6번째 시도 → WEB 세션만 검사, MOBILE 세션은 영향 없음.
- [ ] AC-005: `Login.Response.info`에 입력 `Info`가 그대로 반영됨.

#### FR-005: AuthInterService.authenticate 표준 인증

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-005 |
| **기능명** | 도메인 표준 인증 |
| **설명** | `AuthCheck.Request.authMethod`별로 검증을 분기하고 `AuthCheck.Response` 반환 |
| **목적** | ID/PW, ALK, SNS, LOGOUT 인증을 단일 진입점으로 표준화 |
| **우선순위** | Must |
| **관련 사용자** | Domain Developer / End User |
| **관련 Use Case** | UC-001 |
| **선행 조건** | `AuthCheck.Request`에 userId/password/remoteIp 등이 채워져 있어야 함 |
| **입력** | `AuthCheck.Request(authMethod, authCheckOnly, userId, password, trsPassword, passBytes, alkType, alkSite, alkId, remoteIp, checkIp, isAdmin, maxDuplicateCount, maxFailCount, lockPeriod, params)` |
| **출력** | `AuthCheck.Response(valid, authMethod, userOid, compOid, userId, twoFactorYn, loginStatus, passFailCount, maxFailCount, passChangedTime, lastLoginTime, preLoginTime, exceedDuplicate, params, exception)` |
| **처리 규칙** | `authMethod=IDPW`이면 `userId`/`passBytes` 검증. `ALK`이면 `alkType`/`alkSite`/`alkId`로 `LoginAlk` 조회 후 매핑된 userOid 검증. `authCheckOnly=true`이면 ID/PW 일치 여부만 검증 |
| **예외 처리** | 검증 실패 시 `valid=false`, `exception=CmErrorCode.USER_PASSWORD_INCORRECT` 등. 5회(`maxFailCount=5`) 누적 시 `LoginUserInfo.lockedYn=Y` |
| **관련 요구사항** | FR-006, FR-007, FR-010 ~ FR-014 |

**상세 동작**

1. `AuthCheck.Request.clear()`를 호출하지 않은 경우 `passBytes`/`trsPassword`/`password`/`userId` 메모리 wipe 보장 (요청 종료 시 또는 도메인 구현 측 책임).
2. `authMethod`별로 분기:
   - `IDPW`: `userId`/`passBytes` 검증 → `LoginUserInfo` 조회 → `checkPassword(oid, passBytes)` 검증 → `AuthCheck.Response(valid, userOid, compOid, userId, twoFactorYn, loginStatus, passFailCount, lastLoginTime, preLoginTime, exception)` 반환.
   - `ALK`: `alkType`/`alkSite`/`alkId`로 `LoginAlk` 조회 → 매핑된 `userOid` → `LoginUserInfo` 조회 → `AuthCheck.Response`.
   - `SNS`: DefaultSnsInterService.getUserOid(SnsUserInfo) → UserInfoInterService.get(userOid).
3. `authCheckOnly=true`이면 ID/PW 일치 여부만 검증하고 `valid`만 반환 (2FA 같은 다음 단계로 넘기기 위함).

**비즈니스 규칙 (Business Rules)**

- **BR-005-01:** `authMethod`가 null이면 `CmConst.AuthMethod.IDPW` 기본값 적용.
- **BR-005-02:** `maxFailCount` 기본값 5, `lockPeriod` 기본값 0 (즉시 해제 안 함), `maxDuplicateCount` 기본값 0.
- **BR-005-03:** 검증 실패 시 `passFailCount` 누적, `passFailCount >= maxFailCount`이면 `LoginUserInfo.lockedYn=Y`, `lockPeriod` 초 후 해제.
- **BR-005-04:** 검증 성공 시 `passFailCount=0` 리셋, `lastLoginTime=now` 갱신, `preLoginTime=oldLastLoginTime`.
- **BR-005-05:** `loginStatus="CHANGE_PW"`이면 비밀번호 변경 강제 흐름 트리거.

**인수 기준 (Acceptance Criteria)**

- [ ] AC-005: 정상 ID/PW → `valid=true`, `passFailCount=0`, `lastLoginTime=now`.
- [ ] AC-006: 잘못된 PW 5회 → 5번째에 `CmErrorCode.USER_PASSWORD_INCORRECT`, `lockedYn=Y`.
- [ ] AC-007: `authCheckOnly=true`로 정상 ID/PW → `valid=true` (로그인 완료 X).
- [ ] AC-008: `authMethod=ALK`로 매핑된 userOid → `valid=true`.
- [ ] AC-009: 검증 성공 후 `Request.clear()` 호출 시 `passBytes`/`trsPassword`/`password`/`userId`가 null.

#### FR-021: ConfigInterService 타입 안전 조회

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-021 |
| **기능명** | 회사별 설정 타입 안전 조회 |
| **설명** | ConfigInterService의 `get[String/Int/Long/Double/Boolean/ArrayString/ListString/Map]` 시그니처를 통해 타입 변환된 값을 반환 |
| **목적** | 도메인이 별도 캐스팅 없이 정책값을 사용 |
| **우선순위** | Must |
| **관련 사용자** | Domain Developer / Domain Owner (정책 변경 시) |
| **관련 Use Case** | UC-002 |
| **선행 조건** | ShareModelInterService.getConfig(compOid)가 캐시 적재 후 동작 |
| **입력** | `(compOid, key[, defaultValue][, delim])` |
| **출력** | 타입 변환된 값 (String/Integer/Long/Double/Boolean/String[]/List<String>/Map<String,String>) |
| **처리 규칙** | AbstractConfigInterService가 `TypeCastUtil`로 변환. `getMap`은 `JsonUtil.toStringMap` JSON 파싱. 실패 시 defaultValue |
| **예외 처리** | JSON Map 변환 실패 시 defaultValue 반환 (예외 던지지 않음) |
| **관련 요구사항** | FR-022, FR-023 |

**상세 동작**

1. 도메인이 ConfigInterService.getInt("corpcompany0001", "password.change.period", 90) 호출.
2. DefaultConfigInterService.get(compOid, key, defaultValue)가 `shareModelService.getConfig(compOid)`로 회사별 configMap 조회.
3. configMap이 비어 있으면 defaultValue 반환.
4. `configMap.get(key)`로 값 조회, null이면 defaultValue 반환.
5. AbstractConfigInterService.getInt가 `TypeCastUtil.getInt(value, defaultValue)`로 Integer 변환.

**비즈니스 규칙 (Business Rules)**

- **BR-021-01:** `getArrayString`/`getListString`의 기본 delim은 `","`.
- **BR-021-02:** `getMap`은 JSON 문자열을 `Map<String,String>`으로 파싱. 실패 시 defaultValue 반환.
- **BR-021-03:** 모든 타입 변환에서 null 값은 defaultValue로 처리.

**인수 기준 (Acceptance Criteria)**

- [ ] AC-010: `getString`으로 존재하는 key → 값 반환. 존재하지 않는 key → defaultValue 반환.
- [ ] AC-011: `getInt`로 `"90"` 문자열 → 90 Integer 반환.
- [ ] AC-012: `getBoolean`으로 `"true"` → true, `"Y"` → true, 그 외 → false.
- [ ] AC-013: `getArrayString`으로 `"a,b,c"` → `["a", "b", "c"]`, delim `"|"`로 `"a|b|c"` → `["a", "b", "c"]`.
- [ ] AC-014: `getMap`으로 `'{"k1":"v1","k2":"v2"}'` → `{"k1":"v1","k2":"v2"}`. 잘못된 JSON → defaultValue.

#### FR-033: `AbstractSecurityConfig` Spring Security baseline

| 항목 | 내용 |
|---|---|
| **요구사항 ID** | FR-033 |
| **기능명** | Spring Security URL/CSRF/CORS/세션 정책 baseline |
| **설명** | `AbstractSecurityConfig`가 모든 도메인의 boot 서버에서 상속되어 일관된 보안 정책을 적용 |
| **목적** | 도메인별 CSRF/CORS/세션 표류 방지 |
| **우선순위** | Must |
| **관련 사용자** | Platform Architect / Security Reviewer / Domain Developer |
| **관련 Use Case** | UC-004 |
| **선행 조건** | 도메인 boot 서버가 `AbstractSecurityConfig`를 상속 + URL 주입 |
| **입력** | `adminLoginUrl`/`adminLoginSuccessUrl`/`adminLoginProcessUrl`/`adminLogoutUrl`/`changePasswordUrl`/`serverName`/`activeProfiles` |
| **출력** | `SecurityFilterChain` 빈 |
| **처리 규칙** | CSRF/CORS/세션/URL 정책 baseline 적용. 운영 vs 테스트 profile 분기 |
| **예외 처리** | profile이 `test` 또는 `local`을 포함하면 CORS 활성 + `/graphql`/`/h2` permitAll. 운영이면 비활성 |
| **관련 요구사항** | FR-034, FR-035, FR-036, FR-037 |

**상세 동작**

1. `AbstractSecurityConfig.filterChain(HttpSecurity)`가 `configure(http)` 호출.
2. `configureHttpSecurity`에서 CORS (test/local only) → CSRF(`ignoringRequestMatchers(getCsrfIgnoringUrls())`) → `authorizeHttpRequests` (roles URLs / permitAll URLs) → `headers.frameOptions(sameOrigin)` 순서로 빌드.
3. `configureHttpSecurityFilter`에서 `ssoCheckFilter()`가 있으면 BasicAuthenticationFilter 앞에 추가.
4. `formLogin`에서 `loginProcessingUrl`/`usernameParameter("user_id")`/`passwordParameter("pw")` + `authenticationDetailsSource`/`failureHandler`/`successHandler` 등록.
5. `exceptionHandling`에서 `accessDeniedPage("/error/denied")` + `authenticationEntryPoint`/`accessDeniedHandler` 등록.
6. `logout`에서 `logoutRequestMatcher` (PathPatternRequestMatcher) + `logoutSuccessHandler` + `invalidateHttpSession=true` 등록.
7. `sessionManagement`에서 `sessionFixation.changeSessionId()` + `maximumSessions(1)` + `expiredUrl` + `expiredSessionStrategy` 등록.

**비즈니스 규칙 (Business Rules)**

- **BR-033-01:** 기본 roles은 `["USER", "ADMIN"]`.
- **BR-033-02:** `getIgnoringUrlArray`는 `/resources/**`, `/favicon.ico`, `/icon/**`, `/base/**`, `/css/**`, `/js/**`, `/webjars/**`, `/img/**`, `/lib/**`, `/vendor/**`, `/server/alive`, `/error`, `/error/**`, `/error.html`, `/error.jsp`.
- **BR-033-03:** `getRolesUrls`는 `/`, `/adm/**`, `/graphql`, `/gpiq`. test/local에서는 `/graphql` permitAll.
- **BR-033-04:** `getExpiredUrl`은 `{adminLoginUrl}?error=LOGOUT_BY_FORCED_EXPIRED`.
- **BR-033-05:** `getCorsAllowedOrigins`은 test/local에서 `http://localhost:{9092,9090,8081,8080}`. 운영은 null.
- **BR-033-06:** CORS `allowedHeaders`는 `Authorization`/`Content-Type`/`Access-Control-Allow-Origin`/`Access-Control-Allow-Credentials`/`X-Requested-With`/`X-AUTH-TOKEN`/`X-CSRF-TOKEN`.
- **BR-033-07:** `maxAge=1800L`.

**인수 기준 (Acceptance Criteria)**

- [ ] AC-015: 운영 profile → CORS 비활성. test profile → CORS 활성, localhost:8080~9092 origin 허용.
- [ ] AC-016: CSRF 토큰 발급 후 `/adm/**` POST 시 토큰 일치해야 200, 불일치 시 403.
- [ ] AC-017: 동일 사용자 두 번째 로그인 → 첫 번째 세션 만료 + `?error=LOGOUT_BY_FORCED_EXPIRED` redirect.
- [ ] AC-018: 로그인 후 세션 ID가 `changeSessionId()`로 변경됨.
- [ ] AC-019: `X-AUTH-TOKEN`/`X-CSRF-TOKEN` 헤더가 CORS 응답에 노출됨.

## 데이터 요구사항

### 주요 데이터 객체

| 데이터 객체 | 설명 | 주요 속성 |
|---|---|---|
| `Login.Info` / `Login.Request` / `Login.Response` | 로그인 요청·응답 컨테이너. `Request`는 `Info info` + `exceedDuplicate`/`duplicateMethod`/`loginDevice`. `Response`는 `valid`/`exceedDuplicate`/`duplicateMethod`/`info`/`expiredList` | userOid, userId, compOid, clientOid, clientId, authMethod, dataMap |
| `AuthCheck.Request` / `Response` | 인증 요청·응답 컨테이너. `Request`는 인증 메소드/자격 증명/IP. `Response`는 valid/userOid/compOid/userId/twoFactorYn/loginStatus/passFailCount/maxFailCount/passChangedTime/lastLoginTime/preLoginTime/exceedDuplicate/params/exception | authMethod, authCheckOnly, userId, password, trsPassword, passBytes, alkType, alkSite, alkId, remoteIp, checkIp, isAdmin, maxDuplicateCount, maxFailCount, lockPeriod, params |
| `LoginCheck.Request` / `Response` | SID 기준 로그인 상태 검사 컨테이너 | sid, remoteIp, checkIp, nextAge, params → valid, sid, loginIp, exception, nextExpiredTime, maxExpiredTime |
| `Logout.Request` / `Response` | 로그아웃 요청·응답 컨테이너 | sid, remoteIp, checkIp, params → valid, sid, loginIp |
| `ClientCheck.Request` / `Response` | OAuth2-style grant 검증 컨테이너 | clientOid, clientId, clientSecret, grantType, userOid, remoteIp, redirectUri, checkIp, checkUser, checkUri, params → valid, CtClient.DTO client, Map<String,String> uriMap |
| `AuthCode.Request` / `Response` | 1회성 인증 코드 컨테이너 | oid, compOid, userOid, userId, clientOid, clientId, sid, queryString, customInfo, maxExpiredTime, expiredTime, expired, params, exception |
| `CorpModel.DTO` / `Input` | 회사 + 회사별 configMap 캐시 컨테이너 (Serializable) | CorpCompany.DTO company, Map<String,String> configMap |
| `ShareModel.DTO` / `Input` | 공유 코드 캐시 컨테이너 (Serializable) | Map<String, List<ShareCode.DTO>> codeListMap |
| `AuditLog.DTO` | 감사 이벤트 단일 행 | requestId, eventType, success, userOid, userId, clientOid, clientId, accessIp, serverIp, eventTime, entityData, eventNote, nameMsgId, msgId, msgArgs |
| `AjaxDTO.Params` / `Result` | 옛 Ajax 호출 규약 컨테이너 | action, entityName, input, searchParam, params / item, list |
| `AjaxGqlDTO.Param` / `Result` / `ErrorResult` | GraphQL 호출 규약 컨테이너 | operationName, query, variables / data Map / errors[] + extensions |

### 데이터 처리 요구사항

- **DR-001:** `Login.Info`는 불변(`@Getter` + `@Builder(toBuilder=true)`). 가변 변형은 `Login.InfoInput` + `toDTO()` 패턴. 동일 패턴이 모든 인증/로그인/클라이언트/인증 코드 DTO에 적용.
- **DR-002:** `AuthCheck.Request.passBytes`/`trsPassword`/`password`는 `clear()` 호출로 wipe. 메모리 누수 방지.
- **DR-003:** `AuditLog.DTO`는 `Serializable`로 구현되어 분산 환경/캐시 직렬화 가능.
- **DR-004:** `CorpModel.DTO`/`ShareModel.DTO`는 `Serializable`로 구현되어 L1+L2 캐시에서 deep copy 가능한 형태로 적재.
- **DR-005:** `Login.Response.expiredList`는 중복 로그인으로 만료된 `LoginInUser.oid` 목록. 호출자가 후속 알림/audit에 활용.
- **DR-006:** `AuthCheck.Response.params`는 `Map<String,String>`으로 부가 정보 전달 (예: 2FA 토큰, lock 시간 등).
- **DR-007:** `AjaxGqlDTO.ErrorResult.errors[]`는 `[{message, extensions: {success, error, msgArgs, message, dataMap}}]` 형태로 GraphQL 스펙 호환.

### 데이터 무결성 및 일관성

- **중복 처리:** LoginInterService는 `LoginInUser` 등록 전 `processDuplicateLogout`/`processDuplicateException`으로 중복 세션 정리. 정합성 보장.
- **트랜잭션 경계:** DefaultLoginInterService.login은 `LoginInUser` 등록을 트랜잭션 경계 내에서 수행 (now-login 도메인 구현 책임). `passFailCount` 갱신과 인증 검증은 동일 트랜잭션.
- **동시성 처리:** LoginInUserService.listValid가 `expiredYn='N' AND nextExpiredTime > now AND maxExpiredTime > now` 조건으로 동시 활성 세션만 조회.
- **캐시 일관성:** L1(60s, max 1000) + L2(300s) 2-level로 stale window 축소. 캐시 그룹 단위 evict로 명시적 무효화.
- **감사 로그 무결성:** `AuditLog.Event` 상수는 *추가만* 허용. 기존 값 변경 금지 (ADR 기록 필요).

### 데이터 보존 및 삭제 정책

- **`LoginInUser` 보존 정책:** 만료된 세션은 `expiredYn=Y`, `expiredTime`, `expiredCause`로 남김 (물리 삭제 X). 보존 기간은 도메인 정책.
- **감사 로그 보존:** `AuditLog.DTO`는 append-only. 보존 기간은 운영 정책 (예: 1년). `AuditLog.Event.AUDIT_LOG_REMOVED`/`AUDIT_LOG_WARN` 상수로 보존 임계치 이벤트 표준화.
- **캐시 만료:** L1(60s), L2(300s) 자동 만료. 명시적 evict는 도메인 책임.
- **개인정보 처리:** 비밀번호(`passBytes`/`password`)는 `char[]`/`byte[]`로 받고 즉시 wipe. `AuthCheck.Request.clear()`로 명시적 메모리 해제.

## 인터페이스 및 연동 요구사항

### 외부 시스템 연동

| ID | 연동 시스템 | 목적 | 연동 방식 |
|---|---|---|---|
| IR-001 | `now-cm` (공통 추상/유틸) | `CmConst`/`CmException`/`CmmDTO`/CryptoService/`SearchParam`/`JsonUtil`/`DateUtil`/`TypeCastUtil`/`ClrUtil` 등 | 직접 import (의존 OK) |
| IR-002 | `now-share` (공유 코드/모델/이벤트/분산 캐시) | ShareModelInterService(회사별 config), ShareSolidCacheInterService(L2 분산 캐시), `ShareHistory.DTO`(롤백 이벤트), `ShareCode.DTO`(공유 코드) | 직접 import |
| IR-003 | `now-login` (로그인 도메인) | LoginUserInterService/LoginInfoInterService/`LoginInUser.DTO`/`LoginUserInfo.DTO`/`LoginAlk.DTO` | 인터페이스/DTO만 참조. DefaultLoginInterService만 영속 facade 호출 |
| IR-004 | `now-hr` (사용자 인사 정보) | `HrUser.DTO` (캐시 적재 대상) | DTO만 참조 |
| IR-005 | `now-corp` (회사 정보) | `CorpCompany.DTO`/`CorpCompany.Input` (캐시 적재 대상) | DTO만 참조 |
| IR-006 | `now-ct` (클라이언트 정보) | `CtClient.DTO`/`CtClient.Input` (검증 결과 응답) | DTO만 참조 |
| IR-007 | `now-am` (권한/메뉴) | AmModelInterService.listMenus (메뉴 트리) | 인터페이스만 참조 |
| IR-008 | Spring Security 6.x | `HttpSecurity`/`SecurityFilterChain`/AuthenticationProvider 등 표준 API | 표준 API 사용 |
| IR-009 | 외부 SNS IdP (Google/Kakao/Naver 등) | SNS 로그인 (OAuth2/OIDC 표준 handshake) | DefaultSnsInterService.hashCode로 `alkId` 매핑 |
| IR-010 | GraphQL gateway (now-cm-webmvc-boot) | 통합 GraphQL 스키마 (`graphqlall/`)의 일부로 노출 | DTO 매핑 |

### API 요구사항

- **API-001:** LoginInterService.login/`isLogin`/`logout` — 도메인 내부 호출용 Java API. 외부 노출은 GraphQL gateway 경유.
- **API-002:** AuthInterService.authenticate — 도메인 내부 호출용. `AuthCheck.Request/Response` 입력/출력.
- **API-003:** UserInfoInterService.get/getById/add/toMap — 도메인 내부 호출용. `CmUserInfo` 입력/출력.
- **API-004:** ConfigInterService.get/getInt/getLong/getBoolean/getMap/... — 도메인 내부 호출용. 타입 안전 조회.
- **API-005:** PasswordInterService.newPassword/isPasswordChange/changePassword/checkPassword/... — 도메인 내부 호출용. `char[]` 입력.
- **API-006:** ClientCheckInterService.checkAndInfo/validUser — OAuth2 grant 흐름 내부 호출.
- **API-007:** AuthCodeInterService.newAuthCode/checkAndInfo/expire — 1회성 인증 코드 발급/검증/만료.
- **API-008:** TwoFactorInterService.checkValue/getAuthValue — 2FA 코드 검증/발급.
- **API-009:** CryptoUtilInterService.decryptWebPki — Web PKI 복호화.
- **API-010:** RollbackEventInterService.publish — 기본 구현의 롤백 지원 대상은 `HrUser`다.
- **API-011:** AbstractAjaxGqlController 표준 액션 (`add/edit/remove/list/get/listWithPage`) — 도메인 컨트롤러 상속.
- **API-012:** AbstractAdminTemplateController.getHtml/postHtml + AbstractAdminHttpActionController.adminLoginGet/adminChangePassword — 어드민 매핑.

### 연동 처리 정책

- **인증 및 권한 확인:** `AbstractSecurityConfig`가 모든 요청에 대해 인증/인가 확인. 미인증 시 `AuthenticationEntryPoint` → 로그인 URL redirect. 권한 부족 시 AccessDeniedHandler → `/error/denied`.
- **요청 및 응답 데이터 검증:** `AuthCheck.Request.clear()`/`AuthCheck.isAlk()`/`isIdPw()`로 입력 검증. `AjaxGqlDTO.ErrorResult.processError(Exception, request)`로 예외 검증.
- **오류 처리 및 재시도:** L2 분산 캐시 장애 시 L1만으로 동작 (자동 fallback). SNS IdP 장애 시 `AuthMethod=IDPW` fallback (도메인 구현 책임).
- **중복 요청 처리:** LoginInterService.processDuplicateLogout/processDuplicateException이 동일 사용자 중복 세션 정리.
- **타임아웃 및 장애 대응:** `LoginCheck.Response.nextExpiredTime`/`maxExpiredTime`으로 idle/max 만료 검사. 만료 시 `expiredCause` 기록.
- **데이터 일관성 유지:** 캐시 그룹 단위 evict + `passFailCount` 단일 JPQL update (`@Modifying(clearAutomatically=true)`) 패턴.

## 비기능 요구사항

### 성능 (Performance)

| ID | 요구사항 | 목표 | 측정 기준 |
|---|---|---|---|
| NFR-001 | 캐시 hit 시 응답 시간 | 1ms 이하 | 마이크로벤치마크 (L1 hit) |
| NFR-002 | L1 캐시 TTL | 60s (기본) | `cacheTime` 설정 |
| NFR-003 | L2 캐시 TTL | 300s (기본) | `solidCacheTime` 설정 |
| NFR-004 | L1 캐시 max size | 1,000 항목 | `maxSize` 설정 |
| NFR-005 | 캐시 미스 → DB 조회 | 10ms 이하 (단건) | DB 단일 row 조회 |
| NFR-006 | 동시 인증 처리 | 1,000 RPS | boot 서버 부하 테스트 |
| NFR-007 | 비밀번호 검증 | 5ms 이하 | PBKDF2/BCrypt 단일 호출 |

### 확장성 (Scalability)

- **NFR-008:** 인터페이스 추가 시 기존 도메인에 *deprecation 단계 없이* 추가 가능. `Input`/`DTO` 더블 구조로 가변/불변 변형 흡수.
- **NFR-009:** 신규 도메인이 `now-inter:common`만 의존하면 인증/세션/캐시/GraphQL 컨트롤러를 표준 골격으로 즉시 사용 가능.
- **NFR-010:** DefaultSolidCache<T>로 임의 타입 캐시 적재 가능. 도메인 고유 캐시 추가 시 DefaultSolidCache<T> 상속 또는 AbstractSolidCache<T> 직접 구현.
- **NFR-011:** `AuditLog.Event`에 신규 이벤트 추가 시 기존 도메인 audit 로그 호환성 유지 (추가만 허용).

### 안정성 및 가용성 (Reliability & Availability)

- **NFR-012:** `AbstractSecurityConfig`가 운영 도메인 boot 서버에 무중단 배포되어도 회귀 없음 (정책 baseline).
- **NFR-013:** LoginInterService.processDuplicateLogout/`processDuplicateException`이 일관된 `LoginInUser` 상태 보장.
- **NFR-014:** L2 분산 캐시(Redis 등) 장애 시 L1만으로 동작. AbstractSolidCache.put 호출이 L2 실패 시에도 throw 없이 L1만 적재.
- **NFR-015:** 모든 SecurityAuthenticationFailureHandler 분기는 도메인 예외를 graceful하게 redirect URL로 변환. 무한 redirect / white page 방지.
- **NFR-016:** `CharArrayTime` (password wipe) + `AuthCheck.Request.clear()`로 메모리 누수 방지. GC 압박 최소화.

### 보안 (Security)

- **NFR-017:** 인증은 LoginInterService/AuthInterService/TwoFactorInterService/PasswordInterService로만. 우회 경로 없음.
- **NFR-018:** 데이터 암호화는 CryptoUtilInterService.decryptWebPki + KeyPairInterService/ServerKeyPairInterService로 표준화. 도메인이 자체 암호화 구현 금지.
- **NFR-019:** 접근 제어는 `AbstractSecurityConfig`가 baseline. 도메인이 추가 URL 정책은 `addRolesUrls()`/`addPermitAllUrls()`/`addCsrfIgnoringUrls()`/`addIgnoringUrlArray()` 오버라이드.
- **NFR-020:** 모든 보안/인증 이벤트는 `AuditLog.Event` 상수 + SecurityLogService.addAuditEvent/addLoginHistory로 기록. `USER_AUTH`/`USER_LOCK`/`CSRF_TOKEN_VERIFY`/`SYM_ENCRYPT`/`PKI_DECRYPT`/`CLIENT_CHANGE_SECRET` 등 60여 종.
- **NFR-021:** `Authorization`/`Content-Type`/`X-AUTH-TOKEN`/`X-CSRF-TOKEN` 헤더 표준.
- **NFR-022:** CORS는 test/local profile에서만 활성. 운영 비활성.
- **NFR-023:** CSRF CookieCsrfTokenRepository.withHttpOnlyFalse() + `getCsrfIgnoringUrls` 패턴.

### 유지보수성 (Maintainability)

- **NFR-024:** 인터페이스(`*InterService`)와 구현체(`Default*InterService`) 분리. Abstract 골격(`Abstract*`)이 boilerplate 흡수.
- **NFR-025:** 모든 인터페이스가 Mockito 등으로 mock 가능. DefaultSolidCache<T>는 group/clazz/cacheTime 주입으로 stub 가능.
- **NFR-026:** 모듈 간 의존성은 `now-inter:common` → `now-inter:common-impl` → `now-inter:security-impl`/`web-common-impl`/`web-admin-impl` 단방향. 순환 금지.
- **NFR-027:** 모든 빈 이름은 `${bean.<간단명>.service:default<간단명 capitalized>Service}` 규칙. 자동 override 가능.

### 관측 가능성 (Observability)

- **NFR-028:** `CmConst.MDC_KEY`/`MDC_REQUEST_ID`/`MDC_SESSION_ID`/`MDC_REMOTE_IP`/`MDC_COMP_OID`/`MDC_USER_OID`/`MDC_USER_ID`/`MDC_CLIENT_OID`/`MDC_CLIENT_ID`/`MDC_SERVER_NAME`/`MDC_REQUEST_URL`/`MDC_REQUEST_METHOD`/`MDC_SERVER_IP` 표준 MDC enrich.
- **NFR-029:** `AuditLog.DTO`의 모든 필드가 audit 로그 검색 가능.
- **NFR-030:** SecurityAuthenticationFailureHandler.logger.error로 모든 실패 이벤트 SLF4J 기록.
- **NFR-031:** SecurityLogService.addAuditEvent/addLoginHistory로 audit 이벤트 + 로그인 이력 append.

## 사용자 인터페이스 요구사항

> `now-inter`는 백엔드 라이브러리/프레임워크 계층으로, 직접적인 UI를 제공하지 않는다. 본 섹션은 *부수적인 어드민 매핑과 HTTP 액션*에 한정하여 작성한다.

### 주요 매핑

| 매핑 ID | 매핑명 | 주요 기능 |
|---|---|---|
| UI-001 | `${url.admin.tpl.url:/adm/**}` (GET/POST) | AbstractAdminTemplateController.getHtml/postHtml — 어드민 템플릿 HTML 매핑 |
| UI-002 | `${url.admin.login:/mng/login}` (GET) | AbstractAdminHttpActionController.adminLoginGet — 어드민 로그인 페이지 |
| UI-003 | `${url.admin.change.password:/adm/change/pw}` (GET/POST) | AbstractAdminHttpActionController.adminChangePassword — 어드민 비밀번호 변경 |

### 매핑 경험 요구사항

- **어드민 로그인 흐름:** `/mng/login` → 폼 POST `user_id`/`pw` → 인증 → 성공 시 `${adminLoginSuccessUrl}` 또는 `${changePasswordUrl}`, 실패 시 `${adminLoginUrl}?error={errorId}&error_msg={msg}`.
- **AJAX 로그인 응답:** JSON `CmmResponse.DTO<true|false, result|errorId, errorMsg>` 형태로 CSRF 토큰 + changePw 플래그 포함.
- **변경된 UX 보장:** `changePw=true`이면 폼/JSON 모두 비밀번호 변경 페이지로 강제 이동.

## 시스템 동작 및 상태 요구사항

### 주요 처리 흐름

#### 처리 흐름 1: 표준 폼 로그인 (UC-004)

1. 사용자가 `${adminLoginProcessUrl}`로 POST (`user_id`/`pw`/`_csrf`).
2. `SecurityWebAuthenticationDetailsSource`가 `loginDevice`/`userType`/`remoteIp` 추출.
3. SecurityAuthenticationProvider.authenticate가 AuthInterService.authenticate(AuthCheck.Request) 호출.
4. `AuthCheck.Response(valid, userOid, ...)` 반환.
5. 성공 시 `SecurityUserDetails` 발급 → SecurityAuthenticationSuccessHandler.onAuthenticationSuccess.
6. AJAX 분기 → JSON 응답 + CSRF 토큰 + changePw 플래그. 폼 분기 → `redirectUrl` 이동.
7. 실패 시 `SecurityAuthenticationException` → SecurityAuthenticationFailureHandler.onAuthenticationFailure가 `CmErrorCode`별로 분기.
8. `USER_PASSWORD_INCORRECT` → `redirectUrl = {loginUrl}?error=USER_PASSWORD_INCORRECT&error_msg={fail_count 포함 메시지}`.
9. `USER_ACCOUNT_IS_LOCKED` → `redirectUrl = {errorUrl}?error=USER_ACCOUNT_IS_LOCKED&u_t={userType}`.
10. `IP_NOT_ALLOWED` → `redirectUrl = {errorUrl}?error=ACCESS_DENIED`.

#### 처리 흐름 2: 캐시 hit / miss (UC-003)

1. 도메인이 UserInfoInterService.get(oid) 호출.
2. DefaultUserInfoInterService가 HrUserSolidCache.get(oid) 호출.
3. L1 hit → `HrUser.DTO` 즉시 반환 (1ms 이하).
4. L1 miss → L2 (DefaultSolidCache.get) 호출.
5. L2 hit → L1에 적재 + 반환.
6. L1 + L2 miss → LoginUserInterService.getUserInfo(oid) (now-login 도메인) → DB 조회 → L1 + L2 적재 → 반환.

#### 처리 흐름 3: 중복 로그인 처리 (UC-001, FR-003)

1. 도메인이 LoginInterService.login(Login.Request) 호출.
2. DefaultLoginInterService.login이 `Login.Request.duplicateMethod` 분기.
3. `LOGOUT` → `processDuplicateLogout(userOid, loginDevice)`.
4. `loginInfoInterService.listValid(userOid, loginDevice)`로 유효 세션 조회.
5. `validCount >= (allowCount=5 - 1)`이면 `delCount = validCount - allowCount + 1`만큼 가장 오래된 세션 expire.
6. `LoginInUser.DTO.builder()`로 신규 세션 등록.
7. `Login.Response(valid=true, exceedDuplicate, duplicateMethod, info, expiredList)` 반환.

### 상태 정의

| 상태 | 설명 | 진입 조건 | 종료 조건 |
|---|---|---|---|
| READY | 로그인 시도 전 | 사용자가 폼 POST 전 | 폼 POST 전송 |
| AUTHENTICATING | 인증 진행 중 | SecurityAuthenticationProvider.authenticate 호출 | 응답 반환 |
| AUTHENTICATED | 인증 성공 | `valid=true` | SecurityAuthenticationSuccessHandler.onAuthenticationSuccess 완료 |
| LOCKED | 계정 잠금 | `passFailCount >= maxFailCount` | `lockPeriod` 경과 또는 관리자 unlock |
| FAILED | 인증 실패 | `valid=false` | SecurityAuthenticationFailureHandler.onAuthenticationFailure 완료 |
| EXPIRED | 세션 만료 | `nextExpiredTime < now` 또는 `maxExpiredTime < now` | `processDuplicateLogout` 또는 `expire` |
| LOGGED_OUT | 로그아웃 | LoginInterService.logout 호출 | `expiredCause="LOGOUT"` 기록 |

### 상태 전이 규칙

- READY → AUTHENTICATING (폼 POST)
- AUTHENTICATING → AUTHENTICATED (valid=true)
- AUTHENTICATING → FAILED (valid=false, attempt += 1)
- FAILED → LOCKED (passFailCount >= maxFailCount)
- LOCKED → AUTHENTICATING (lockPeriod 경과 후 unlock)
- AUTHENTICATED → EXPIRED (nextExpiredTime < now OR maxExpiredTime < now)
- AUTHENTICATED → LOGGED_OUT (사용자 logout 요청)
- LOCKED → AUTHENTICATING (관리자 unlock 후 시도)
- EXPIRED → READY (재로그인 시도)
- LOGGED_OUT → READY (재로그인 시도)

### 예외 및 장애 처리

| 상황 | 기대 동작 |
|---|---|
| 잘못된 ID/PW | `CmErrorCode.USER_PASSWORD_INCORRECT`, `passFailCount += 1`. 5회 누적 시 `USER_LOCK` audit + `lockedYn=Y` |
| 계정 잠금 | `CmErrorCode.USER_ACCOUNT_IS_LOCKED`, `redirectUrl = {errorUrl}?error=USER_ACCOUNT_IS_LOCKED&u_t={userType}` |
| 휴면 계정 | `CmErrorCode.USER_ACCOUNT_IS_SLEEPER`, `redirectUrl = {errorUrl}?error=USER_ACCOUNT_IS_SLEEPER&u_t={userType}` |
| IP 차단 | `CmErrorCode.IP_NOT_ALLOWED`, `redirectUrl = {errorUrl}?error=ACCESS_DENIED` |
| 2FA 실패 | TwoFactorInterService.checkValue가 false 반환 → 인증 흐름 중단 |
| 외부 시스템 장애 | L2 분산 캐시 장애 → L1만 동작. SNS IdP 장애 → `AuthMethod=IDPW` fallback |
| 처리 중 오류 | SecurityAuthenticationFailureHandler.logger.error 기록 + `redirectUrl` fallback |
| 중복 로그인 | `duplicateMethod="LOGOUT"`이면 가장 오래된 세션 expire 후 진행, `"ERROR"`이면 예외 발생 |

## 제약 사항 및 의존성

### 기술적 제약

- Java JDK 25 LTS, Spring Boot 4.0+, Spring Security 6.x, Gradle Multi-module.
- Jakarta Servlet API 사용 (Spring Security 6.x).
- Lombok (`@Getter`, `@Builder`, `@Singular`, `@ToString`, `@AllArgsConstructor`, `@NoArgsConstructor`, `@Setter`)으로 DTO 작성 간소화.
- `now-inter`는 JPA Entity / 도메인 비즈니스 로직 / MVC 모듈 직접 의존 / 타 도메인의 `Service`/`Repository` 직접 import 금지 (AGENTS.md 정책).
- `-impl` 접미 모듈은 비-impl 모듈에 의존 (역방향 금지).
- 인터페이스 + DTO는 `com.nowone.{common, web}.inter`/`dto` 패키지 컨벤션.

### 외부 의존성

| 의존 대상 | 설명 | 영향 |
|---|---|---|
| `now-cm` | 공통 상수/유틸/예외/암호화/메뉴/DTO | 없으면 모든 인터페이스 컴파일 실패 |
| `now-share` | ShareModelInterService/ShareSolidCacheInterService/`ShareHistory.DTO`/`ShareCode.DTO` | 없으면 L2 캐시/롤백 이벤트 미동작 |
| `now-login` | LoginUserInterService/LoginInfoInterService/`LoginInUser.DTO`/`LoginUserInfo.DTO`/`LoginAlk.DTO` | DefaultLoginInterService 미동작. 도메인이 자체 구현 제공 가능 |
| `now-hr` | `HrUser.DTO` | 사용자 인사 정보 캐시 미동작 |
| `now-corp` | `CorpCompany.DTO`/`CorpCompany.Input` | 회사 정보 캐시 미동작 |
| `now-ct` | `CtClient.DTO`/`CtClient.Input` | 클라이언트 검증 결과 응답 미동작 |
| `now-am` | AmModelInterService.listMenus | ResourceMenuNodeInterService 미동작 |
| now-cm-webmvc-boot | 통합 GraphQL 스키마 (`graphqlall/`) | GraphQL 어댑터 동작 |
| Spring Security 6.x | `HttpSecurity`/`SecurityFilterChain`/AuthenticationProvider 등 | `AbstractSecurityConfig` 미동작 |
| 외부 SNS IdP | OAuth2/OIDC 표준 handshake | DefaultSnsInterService.newSnsUser 미동작 |

### 전제 조건 (Assumptions)

- 모든 도메인이 `compOid`를 1차 파티션 키로 사용하는 멀티테넌트 구조를 따른다.
- now-cm-webmvc-boot의 통합 GraphQL 스키마(`graphqlall/`)가 단일 진실 공급원(SoT)이다.
- `now-share`의 분산 캐시(Redis 등)가 운영 환경에 배포되어 있다.
- 모든 도메인이 동일한 Spring Security 정책(`AbstractSecurityConfig`)을 따른다.
- `now-login` 도메인이 `LoginInUser`/`LoginUserInfo`/`LoginAlk` 영속 모델을 소유한다.
- L1 캐시로 `now-cm.cache.impl.DefaultCmCache`(Caffeine-스타일)가 사용된다.

## 요구사항 우선순위 및 릴리스 계획

### MVP 범위

최초 릴리스에 반드시 포함되어야 하는 기능 (Phase 1 ~ 4):

- [ ] FR-001 / FR-002 / FR-003 / FR-004 / FR-005 / FR-006 / FR-007 (인증/로그인 표준 흐름)
- [ ] FR-010 / FR-011 / FR-012 / FR-013 / FR-014 (비밀번호 표준)
- [ ] FR-015 / FR-016 (클라이언트 검증)
- [ ] FR-017 / FR-018 / FR-019 (인증 코드)
- [ ] FR-020 (사용자 정보)
- [ ] FR-021 / FR-022 / FR-023 (회사별/로그인 정책)
- [ ] FR-024 (스키마 조회)
- [ ] FR-025 / FR-026 / FR-027 (2-level 캐시)
- [ ] FR-028 / FR-029 (감사 로그 표준)
- [ ] FR-030 / FR-031 / FR-032 (Ajax/GraphQL 표준)
- [ ] FR-033 / FR-034 / FR-035 / FR-036 / FR-037 (Spring Security 표준)

### 릴리스별 기능

| Release | 주요 기능 | 목표 |
|---|---|---|
| **MVP (Phase 1~2)** | 인터페이스 + DTO + Abstract 골격 + Default 구현체 17종 + SolidCache 5종 | 계약 표준화 + 기본 동작 검증 |
| **v1.0 (Phase 3)** | `AbstractSecurityConfig` + 16 Security 컴포넌트 | Spring Security 정책 baseline 적용 |
| **v1.1 (Phase 4)** | AbstractAjaxGqlController + Http 액션 4종 + 어드민 매핑 | GraphQL/Ajax 표준 골격 + 어드민 UX 통일 |
| **v1.2 (Phase 5)** | 부수 인터페이스 보강 (KeyPair/SNS/MenuNode/RollbackEvent) | 부수 기능 표준화 |
| **v2.0 (Phase 6)** | 도메인 마이그레이션 (login/hr/corp/ct가 인터페이스 사용) | 직접 Service import 0건 + 신규 도메인 TTM 단축 |

## 검증 및 인수 기준

### 요구사항 검증 방법

| 검증 유형 | 목적 |
|---|---|
| **Unit Test** | 개별 인터페이스/Abstract 골격/캐시/보안 컴포넌트의 단위 동작 검증 |
| **Integration Test** | LoginInterService + AuthInterService + `now-login` 도메인 통합 흐름 검증 |
| **API Test** | GraphQL endpoint (`/graphql`) + REST API endpoint (`/adm/**`) 검증 |
| **Performance Test** | 캐시 hit rate / 응답 시간 / 동시 RPS 측정 (NFR-001 ~ NFR-007) |
| **Security Test** | CSRF/CORS/세션/잠금 audit 로그 검증 (NFR-017 ~ NFR-023) |
| **Acceptance Test** | 도메인 PM의 시나리오 기반 인수 검증 (UC-001 ~ UC-005) |
| **Architecture Test** | ArchUnit으로 `*InterService` 외 도메인 Service 직접 import 0건 검증 |

### 요구사항 추적성 (Traceability)

| 요구사항 ID | 관련 Use Case | 인수 기준 | 테스트 ID |
|---|---|---|---|
| FR-001 | UC-001 | AC-001 ~ AC-005 | TC-001 |
| FR-002 | UC-001 | AC-002 | TC-002 |
| FR-003 | UC-001 | AC-002, AC-003 | TC-003 |
| FR-005 | UC-001 | AC-005 ~ AC-009 | TC-005 |
| FR-010 | UC-001 | - | TC-010 |
| FR-015 | - | - | TC-015 |
| FR-017 | - | - | TC-017 |
| FR-020 | UC-002 | - | TC-020 |
| FR-021 | UC-002 | AC-010 ~ AC-014 | TC-021 |
| FR-025 | UC-003 | - | TC-025 |
| FR-033 | UC-004 | AC-015 ~ AC-019 | TC-033 |
| FR-034 | UC-004 | - | TC-034 |
| FR-035 | UC-004 | - | TC-035 |
| NFR-001 | - | 캐시 hit 1ms 이하 | PT-001 |
| NFR-006 | - | 동시 1,000 RPS | PT-002 |
| NFR-017 | - | 인증 우회 경로 0건 | ST-001 |
| NFR-020 | - | audit 로그 누락 0건 | ST-002 |

### 완료 기준 (Definition of Done)

- [ ] 모든 Must 요구사항(FR-001 ~ FR-007, FR-010 ~ FR-013, FR-015, FR-017, FR-018, FR-020 ~ FR-026, FR-028 ~ FR-037) 구현 완료
- [ ] 모든 필수 인수 기준(AC-001 ~ AC-019) 충족
- [ ] 모든 Should 요구사항 구현 완료 (또는 명시적 defer 합의)
- [ ] Unit Test + Integration Test + Security Test 통과
- [ ] 캐시 hit rate 95% 이상 (NFR-001)
- [ ] 동시 1,000 RPS 부하 테스트 통과 (NFR-006)
- [ ] ArchUnit 아키텍처 테스트 통과 (도메인 Service 직접 import 0건)
- [ ] audit 로그 누락 0건 검증 (NFR-020)
- [ ] 치명적 결함 0건
- [ ] 관련 문서 (01-Overview, 02-PRD, 03-Architecture, 04-Database-Design) 최신화
- [ ] 릴리스 승인 완료

## 미결 사항 및 주요 결정

### 미결 사항 (Open Questions)

| ID | 내용 | 담당자 | 상태 |
|---|---|---|---|
| Q-001 | `web-common` 인터페이스-only 모듈의 src 디렉터리 분리 시점 | 플랫폼 아키텍트 | Open |
| Q-002 | `Login.Info.get(name)`의 버그(`dataMap != null` → null 반환) 수정 시점 | now-inter Developer | Open |
| Q-003 | SecurityAuthenticationFailureHandler.loginHistory/addAuditLog 운영 환경 활성화 트랜잭션 경계 | 보안 + 플랫폼 팀 | Open |
| Q-004 | LoginInterService.validateUser 미구현 — 기능 명세 확정 필요 | now-inter Developer | Open |
| Q-005 | AlwaysTrueTwoFactorInterService의 `@Profile("!prod")` 가드 적용 시점 | 보안 팀 | Open |
| Q-006 | ResourceMenuNodeInterService의 `@Component` 등록 또는 호출 측 수동 인스턴스화 가이드 확정 | now-am / now-inter 협업 | Open |
| Q-007 | AbstractSolidCache.cleanUp() no-op 정책 해제 (캐시 통계/모니터링 도입 여부) | 플랫폼 팀 | Open |
| Q-008 | `AuditLog.Event` ↔ i18n 메시지 키(`audit.event.user.auth` 등) 매핑 표준화 | i18n 팀 + now-inter | Open |
| Q-009 | GraphQL 스키마 자동 생성 도구 도입 (`dto/*` → `graphqlall/`) | now-cm + now-inter | Open |

### 주요 결정 사항 (Decisions)

| ID | 결정 내용 | 결정일 | 관련 문서 |
|---|---|---|---|
| D-001 | `now-inter`는 JPA Entity / 도메인 비즈니스 로직 / 타 도메인의 Service/Repository 직접 import 금지 (AGENTS.md 정책) | 2025-01 (AGENTS.md 최초 작성) | now-inter/AGENTS.md |
| D-002 | 12개 `Inter*Service` 인터페이스는 `${bean.<name>.service:default<Name capitalized>Service}` 빈 이름 규칙 | 2025-Q1 | now-inter/common-impl/*Service.java |
| D-003 | 2-level 캐시 표준: L1(`now-cm.cache.impl.DefaultCmCache`, 60s, max 1000) + L2(`now-share.ShareSolidCacheInterService`, 300s) | 2025-Q2 | HrUserSolidCache.java, CtClientSolidCache.java, CorpCompanySolidCache.java, StringSolidCache.java |
| D-004 | `AbstractSecurityConfig`의 운영 vs 테스트 profile 분기 (CORS, CSRF, roles URLs) | 2025-Q3 | AbstractSecurityConfig.java |
| D-005 | AbstractAjaxGqlController<D, ID> 표준 골격으로 GraphQL/Ajax 5종 액션 + 에러 처리 표준화 | 2025-Q4 | AbstractAjaxGqlController.java |
| D-006 | 비밀번호 `char[]` + `clear()` + `AuthCheck.Request.clear()` 메모리 누수 방지 | 2025-Q1 | AuthCheck.java, PasswordInterService.java |
| D-007 | `AuditLog.Event`의 60여 종 상수로 보안/인증 이벤트 표준화 | 2025-Q2 | AuditLog.java |
| D-008 | DTO `Request`/`RequestInput` + `Response`/`ResponseInput` 더블 구조 (불변 + 가변 + `toDTO()`) | 2025-Q1 | Login.java, AuthCheck.java, AuthCode.java, Logout.java, ClientCheck.java |
| D-009 | LocalDistSolidCache<T> 패턴으로 L1 + L2 캐시 합성 | 2025-Q2 | now-cm.cache.impl.LocalDistSolidCache |
| D-010 | AbstractConfigInterService/AbstractConfigLoginInterService/AbstractPasswordInterService Abstract 골격으로 타입 변환/정책 boilerplate 흡수 | 2025-Q1 | AbstractConfig*.java, AbstractPasswordInterService.java |
