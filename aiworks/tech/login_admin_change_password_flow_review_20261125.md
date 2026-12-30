# [HR] 관리자 비밀번호 변경 흐름 리뷰 — `DefaultLoginUserInfoGqlService.initPassword` 부터

- 작성일: 2026-11-25 · 대상 Issue #122 (m100) · 브랜치 `local/task122`
- 범위: 개발자 추가분(미커밋 24개 파일 + 신규 파일 5개) 반영 후 **비밀번호 변경 전체 흐름** 코드 리뷰 + 실기동 검증
- 대상 서버: `now-admin-mvc-server` (포트 8021, H2 인메모리)

---

## 1. 전체 흐름 (호출 순서)

```
[WebUI] admin.login.userinfo.js  changePassword() / initPassword()
   └ innerJS.encryptPKI(pw + ',' + ts)  →  variables{oid, newPassword}
   └ GraphQL: mutation initPasswordLoginUserInfo { loginUserInfo { initPassword(oid,newPassword) } }
        │
        ▼
[Controller] LoginUserInfoMutationGqlController.initPassword(oid, newPassword)      ← now-login-graphql-service-default-controller
   └ actorOid = loggedInfoService.loginUser().getOid()        (updateUser 용)
   └ ⚠ AOP: GqlSchemaMappingAspect → accessChecker.check(actor, "GQL:LoginUserInfoMutation.initPassword")
        │
        ▼
[Service] DefaultLoginUserInfoGqlService.initPassword(oid, newPassword, updateUser)  ← now-login-graphql-service-default
   ├ inputType = configLoginInterService.get("password.init.method", "random")     (시드: random)
   │
   ├─[A] 입력 분기 : isNotEmpty(newPassword) || inputType == "input"
   │     ├ cryptoUtilService.decryptWebPki(compOid, newPassword) → CharArrayTime
   │     ├ newPasswordArray = cat.data.clone();  cat.clear();
   │     ├ passwordService.initPassword(oid, newPasswordArray, updateUser, true)   ← 정책 검증 ON
   │     └ inputType = "input"
   │
   ├─[B] 생성 분기 : 그 외
   │     ├ passwordGenCmAction.perform(CmDataMap{type, oid})
   │     │    └ DefaultPasswordGenCmAction: "fixed" → "fixed-"+userId / 그 외 → cryptoService.getRandomAlphaNum(20)
   │     └ passwordService.initPassword(oid, newPasswordArray, updateUser, false)  ← 정책 검증 OFF
   │
   └ 후처리: changePwAfterAction.perform(InterActionParam(inputType, CmDataMap{password, oid}))
        └ 관리자 서버 빈 "adminChangePwAfterAction" = ConsoleInterAction (로그만. 메일 미구현)
   finally: ClrUtil.clear(newPasswordArray); ClrUtil.clear(resultPasswordArray);
        │
        ▼
[Password] DefaultPasswordInterService.initPassword(oid, pw, updateUser, isValidCheck)   ← now-inter/common-impl
   ├ isValidCheck=true → checkValidate(pw) → DefaultPasswordValidator (설정 기반 정책)
   │    password.min.length=10 / max=30 / lower.case.count=1 / number.count=1 / special.characters.count=1 / non.repeatable.count=3
   ├ salt 생성 (password.use.salt) → encodePassword(pw.clone(), salt, params)
   └ loginUserInterService.changePassword(oid, encPw, salt, updateUser)
        │
        ▼
[Persist] DefaultLoginUserInfoService.changePassword → edit(DTO) → AbstractCmService.edit → repository.edit
   └ 갱신: pass_word, password_salt, pass_changed_time, update_time, update_user
   └ (lockedYn / passFailCount 는 미갱신)
```

## 2. 실기동 검증 결과 (관리자 서버 8021 · 개발자 변경분 반영 후)

| # | 시나리오 | 결과 | 근거 |
|---|---|---|---|
| 1 | 빌드 | **PASS** | `:now-inter:common-impl:compileJava` `:now-login:now-login-graphql-service-default:compileJava` `:now-admin-mvc-server:compileJava` → BUILD SUCCESSFUL |
| 2 | 서버 기동 | **PASS** | 빈 충족(`LoginBeanConfig`) — BeanCreationException 없음 |
| 3 | **비밀번호 변경 실패** (정책 위반 `abcdefghij`) | **PASS** | `.changepw-error-text` = "(비밀번호)는 숫자는 반드시 1개 이상 포함 되어야 합니다." · 입력창 유지 |
| 4 | **비밀번호 변경 성공** (`PwTest!2026`) | **PASS** | 입력창 자동 닫힘 · 에러 표시 없음 · `passChangedTime` 갱신(1795570373755) |
| 5 | **비번 초기화** (confirm + 무입력) | **PASS (해소)** | `passChangedTime` 1794619990667 → 1795570383708 갱신 · 에러 없음 — **Stage 5 에서 보고한 breakage 가 개발자 분기 구조 변경으로 해소됨** |
| 6 | 후처리 액션 | **PASS** | 로그 `ConsoleInterAction - type:input, data size:2` / `type:random, data size:2` |
| 7 | 개발자 UI 변경 | **PASS** | 에러 박스가 입력창 아래로 이동 + 아이콘 + `aria-live="polite"` — 기존 셀렉터(`changepw-error-msg` / `changepw-error-text`)와 호환 |

> 즉, **개발자 분기 구조(입력=검증 ON / 서버생성=검증 OFF)** 로 Stage 5 의 "임시 비밀번호가 정책 미달로 실패" 문제가 해소되었습니다.

### 2.1 F1 검증 (개발자 구현분, 2026-11-25)

개발자가 `DefaultLoginUserInfoGqlService.initPassword` 입력 분기 진입 직전에 다음 가드를 추가했다.

```java
if(StringCheck.isNotEmpty(newPassword) || "input".equals(inputType)) {
    // input 모드인데 비밀번호가 없으면 명확한 business 예외
    if(StringCheck.isEmpty(newPassword)) {
        throw new CmException("password", ValidatorErrorCode.VALIDATOR_VALUE_IS_NULL, new String[]{"password"});
    }
    ...
```

| # | 시나리오 | 결과 | 근거 |
|---|---|---|---|
| F1-1 | `password.init.method=input` + `newPassword` **미전달** | **PASS** | GraphQL 오류 `VALIDATOR_VALUE_IS_NULL` · 메시지 **"(비밀번호)는 값이 없습니다."** — 암호화 계층 실패가 아니라 명확한 business 예외 |
| F1-2 | 동일 상태에서 UI "비번 초기화"(무입력) | **PASS** | confirm 확인 → 일반 알림으로 "(비밀번호)는 값이 없습니다." 노출(입력창 에러 박스는 비밀번호 변경 다이얼로그 전용이므로 미사용) |
| F1-3 | `input` 모드 + 비밀번호 전달("비밀번호 변경") | **PASS** | 창 자동 닫힘 · 에러 없음 · `passChangedTime` 갱신 |
| F1-4 | 설정 복원(`random`) 후 TTL 만료 확인 | **PASS** | 02:06:06 에 캐시 갱신으로 정상 동작 재개 (`passChangedTime` 갱신) |
| F1-5 | 복원 후 회귀: "비밀번호 변경" / "비번 초기화" | **PASS** | 둘 다 성공 · 알림 없음 · `passChangedTime` 갱신 |

> 테스트 방법: `loginConfig.edit` mutation 으로 `password.init.method` 를 `input` 으로 변경 → `initPassword` mutation 호출 → 복원.
> 설정값은 `cmObjectCache` 에 캐시되며 TTL 이 300초(`expireAfterWrite`)이므로 반영까지 최대 5분이 소요된다. 캐시 무효화 이벤트 리스너는 없다(`LoginConfig.Event` 발행만).
> F1-1 실행 중 kimbs(`useroid0003`)·bandisso(`sysuseroid`) 의 비밀번호가 테스트값으로 변경되었으나, H2 인메모리 DB 이므로 서버 재기동 시 시드값으로 복구된다.


## 3. 리뷰 발견 사항

| # | 등급 | 항목 | 내용 | 권고 |
|---|---|---|---|---|
| F1 | 중 | **`input` 모드 + 비밀번호 미전달** | 분기 조건이 `isNotEmpty(newPassword) \|\| "input".equals(inputType)` 이므로, `password.init.method='input'` 인데 비밀번호가 없으면 `decryptWebPki(compOid, null)` → 암호화 계층에서 null 처리 없이 실패(사용자에게 의미 없는 일반 오류) | 분기 전에 명시적 business 예외(`CmException`) 로 "비밀번호를 입력해야 합니다" 반환 → **✅ 개발자 구현·검증 완료(§2.1)** |
| F2 | 중 | **GraphQL 권한 미등록** | `GQL:LoginUserInfoMutation.initPassword` 리소스가 AM 시드에 없음 → `DefaultAmAccessChecker.check` 의 "**등록 되어 있지 않으면 통과**" 규칙으로, 관리자 서버에 로그인한 사용자가 GraphQL을 직접 호출해 **임의 사용자의 비밀번호를 변경 가능**. 유일한 방어선은 화면(메뉴) 접근 제어 | 권한 리소스 등록 + 화면 접근 외 경로 차단 검토 |
| F3 | 중 | **임시 비밀번호 전달 경로 미구현** | `changePwAfterAction` 가 `ConsoleInterAction`(로그 전용) → 발급된 임시 비밀번호가 사용자에게 전달되지 않음. `ConsoleInterAction` 는 평문 비밀번호를 담은 CmDataMap 을 받지만 **내용을 로그에 남기지 않아**(size만 출력) 유출은 없음 | 메일 발송 액션 구현 (Stage 4 보고서 §5 후속 항목과 동일) |
| F4 | 중 | **`password.init.method.fixed.value` 설정 미사용** | 시드에 `config0025='_'` 로 존재하나 `DefaultPasswordGenCmAction` 은 `"fixed-" + userId` 하드코딩 → 설정과 불일치. "fixed" 는 예측 가능한 비밀번호라 보안상 위험(기본값은 'random' 이라 현재는 미노출) | 설정값 사용 + fixed 모드는 정책 검증 적용 또는 폐기 검토 |
| F5 | 하 | **도메인 서비스가 관리자 서버 빈 이름 하드코딩** | `now-login-graphql-service-default` 의 `@Qualifier("adminChangePwAfterAction")` — 로그인 도메인 서비스가 관리자 서버 전용 빈 이름에 의존. 현재 이 모듈을 쓰는 서버는 `now-admin-mvc-server` 하나라 동작은 하나, 다른 서버에서 재사용/단위 테스트 시 컨텍스트 기동 실패 | 기본 구현 빈을 `now-inter` 에 두고 `@ConditionalOnMissingBean` / 선택적 Qualifier 로 분리 |
| F6 | 하 | **`DefaultPasswordGenCmAction` 가 `@Service` 미부여** | `LoginBeanConfig` 에서만 `new` 로 등록 → 다른 컨텍스트에서 사용 불가 | `now-inter/common-impl` 에 `@Service` + 조건부 등록 |
| F7 | 하 | **`lockedYn` / `passFailCount` 미초기화** | 비밀번호 변경·초기화 후 잠금 상태와 실패 횟수가 남아, 잠긴 계정을 초기화해도 로그인이 계속 불가할 수 있음 | 초기화 정책 결정 필요 |
| F8 | 하 | **평문 비밀번호 배열 참조 수명** | `resultPasswordArray`(평문)는 `finally` 에서 clear 되지만 `changePwAfterAction` 의 CmDataMap 에 동일 배열 참조가 남음. 현재 동기 호출이라 문제없으나, 향후 비동기(메일 큐) 구현 시 clear 후 사용 위험 | 비동기화 시 문자열 복제 후 전달 |
| F9 | 정보 | **`ssx.default.client.oid` 키 변경** | `nowone.default.client.oid` → `default.client.oid` 로 변경 — `DefaultSnsResultHttpAction` 과 동일한 키로 통일된 개선. 저장소 내 정의가 없어 기본값 `client0001` 동일 → 현재 영향 없음. 외부 배포 설정에 기존 키만 지정되어 있으면 폴백 차이 발생 가능 | 배포 환경 설정 확인 |
| F10 | 정보 | **`DbUserInfoInterService.toMap` / `CmUserInfo.toMap()` 구현 추가** | null 반환 → 실제 매핑으로 변경. `roleList` 는 얕은 복사(`new ArrayList`) — 원본 리스트와 공유되므로 "불변 복사"로 보기는 어려움 | 필요시 `List.copyOf` 등 깊은 복사 고려 |

## 4. 결론

- 개발자 추가분은 **비밀번호 변경 흐름을 설정 기반(input/random/fixed) + 액션 후처리 구조로 재설계**하였고, 컴파일·기동·E2E 모두 정상 동작합니다.
- Stage 5 에서 보고한 **"비번 초기화 임시 비밀번호 실패"(isValidCheck=true)** 문제는 **개발자 변경으로 해소**되었습니다(생성 분기 검증 OFF).
- 다만 **F1(input 모드 미입력)**, **F2(GraphQL 권한 미등록)**, **F3(임시 비밀번호 전달 경로)** 는 운영 반영 전에 결정이 필요합니다.
- 위 리뷰는 **분석 결과**이며 소스 수정은 하지 않았습니다. 필요한 경우 F1~F8 범위로 별도 Stage 를 정의해 반영할 수 있습니다.

---

## 5. 개발자 수정분 재검증 (2026-11-26)

> 대상: 개발자가 2026-11-25~26 에 추가·수정한 코드 (커밋 `df5bfd1f7` + 미커밋 23개 파일).
> 변경 성격: **관리자 비밀번호 변경 시 로그인 상태(CHANGE_PW) 전환 + 다음 로그인 시 비밀번호 변경 강제** 흐름 구현.

### 5.1 변경 내용 요약 (개발자)

| 영역 | 내용 |
|---|---|
| `DefaultLoginUserInfoService` | `initPassword()` 신설 — 비밀번호 설정과 함께 **`loginStatus = CHANGE_PW`** 로 전환. `changePassword()`(본인 변경) 는 `loginStatus = ACTIVE` 로 복귀. `changeLoginStatus()` 신설 |
| `DefaultPasswordInterService` | `initPassword` → `loginUserInterService.initPassword()` 호출로 변경. `isPasswordChange(userOid, passChangedTime)` 오버로드 신설. `markPasswordChangeRequired()` 신설 |
| `DefaultAuthInterService` / `AuthCheck.Response` | 로그인 시 `isChangePw` 산출·전달 |
| `DefaultLoginHttpAction` | `isChangePw` 이면 세션에 `CmParam.CHANGE_PW` 설정 |
| `SecurityAuthenticationProvider` | 비밀번호 변경 판정을 직접 계산 → `authResponse.isChangePw()` 로 일원화 (2개 메서드 제거) |
| `LoginStatusType` (신규) | 로그인 상태 enum (현재 **미사용**) |

### 5.2 컴파일 검증

| 대상 | 결과 | 근거 |
|---|---|---|
| 핵심 모듈 6종 (`now-login-service-default`·`now-login-inter-default`·`now-inter:common-impl`·`now-inter:security-impl`·`now-inter:web-common-impl`·`now-admin-mvc-server`) | **PASS** | BUILD SUCCESSFUL |
| 프로젝트 전체 `compileJava` | **부분 실패 (기존 문제)** | 8개 `*-webmvc-server` 모듈에서 `cannot access DataFetcherExceptionResolverAdapter`. **개발자 변경과 무관** — 기준 커밋 `13f9df202` 임시 워크트리에서 동일 실패 재현 확인. 원인: `now-cm-graphql/build.gradle` 이 `spring-graphql` 을 `implementation`(비-전달)으로 선언 → consumer 컴파일 클래스패스 부재 (N4) |

### 5.3 E2E 검증 (관리자 서버 8021, 개발자 변경분 반영)

| # | 시나리오 | 결과 | 근거 |
|---|---|---|---|
| V1 | 관리자 로그인 (test/12345) | **PASS** | 로그인 성공, 리팩토링된 인증 경로 정상 |
| V2 | 관리자 "비밀번호 변경" (bandisso, 비밀번호 지정) | **PASS** | 창 자동 닫힘 · `passChangedTime` 갱신 · **`loginStatus` ACTIVE → CHANGE_PW** |
| V3 | 관리자 "비번 초기화" (kimbs, 무입력) | **PASS** | 임시 비밀번호 발급 · `passChangedTime` 갱신 · **`loginStatus` → CHANGE_PW** |
| V4 | **CHANGE_PW 상태 사용자 로그인** (bandisso/PwTest!2026) | **PASS** | 로그인 성공 → **자동으로 `/adm/change/pw`(Change Password 화면) 리다이렉트** |
| V5 | 사용자 본인 비밀번호 변경 (PwTest!2026 → UserPw!2026) | **PASS** | 저장 후 `/adm` 진입 · **`loginStatus` CHANGE_PW → ACTIVE** |
| V6 | 재로그인 (bandisso/UserPw!2026) | **PASS** | `/adm` 직행 (change/pw 리다이렉트 없음) |
| V7 | 콘솔 | **PASS** | 신규 오류 0건 (기존 `ShareSolidCacheJPAdapterRepository` 잡음만) |

> 시드 데이터의 `login_status` 는 `ACTIVE`(47), `INIT`(2) 뿐 → `LoginConst.Status.valueOf()` 안전.

### 5.4 재검증에서 확인한 추가 사항

| # | 등급 | 항목 | 내용 |
|---|---|---|---|
| N1 | 중 | `markPasswordChangeRequired()` **호출처 없음** | `PasswordInterService` 에 선언·구현만 있고 호출자가 없음. `changeLoginStatus()` 도 이 경로에서만 호출 → 로그인 상태 변경은 현재 `initPassword` 내부 직접 대입으로만 동작 |
| N2 | 중 | `LoginStatusType` 신규 enum **미사용 + 상수 중복** | `now-cm-cmm/constant/LoginStatusType`(INIT/CHANGE_PW/ACTIVE/REJECT/OUT) 이 신규 추가되었으나 참조 0건. `LoginConst.Status` 와 **동일 개념 중복 정의** → 로그인 상태 상수의 SSOT가 둘로 갈림 |
| N3 | 하 | `LoginUserInfo.DTO.getStatus()` 의 값 검증 부재 | `LoginConst.Status.valueOf(loginStatus)` → **모르는 상태값이면 IllegalArgumentException** 이 로그인 경로에서 발생. 시드 값은 안전하나 운영 데이터 방어 필요 |
| N4 | 하 | 8개 `*-webmvc-server` 모듈 컴파일 실패 (기존 문제) | `now-cm-graphql` 의 `spring-graphql` 의존을 `api` 로 변경 필요 (개발자 변경 아님) |
| N5 | 하 | 관리자가 **최종 비밀번호를 지정**해도 CHANGE_PW 로 전환 | V2 확인 결과. "관리자가 지정한 비밀번호를 그대로 사용" 하는 정책이라면 `initPassword` 와 `changePassword` 를 분리 호출하도록 조정 필요 — 정책 확인 요망 |
| N6 | 정보 | 임시 비밀번호 전달 경로 미구현 (F3 미해소) | `ConsoleInterAction` 로그 전용 → 임시 비밀번호가 사용자에게 전달되지 않음. 다만 상태 전환 + 로그인 시 강제 변경 화면으로 연결되어 **사용자가 자체 비밀번호를 설정**하도록 강제되므로 기능 흐름은 성립 |
| N7 | 정보 | `SecurityAuthenticationProvider` 판정 일원화 | `isPasswordChange` 2개 메서드 제거 → `AuthCheck.Response.isChangePw()` 로 이동. 판정 로직 자체는 `DefaultPasswordInterService.isPasswordChange(userOid, passChangedTime)` 이 담당 (기간 초과 또는 상태 CHANGE_PW) |

### 5.5 결론

- 개발자 변경분은 **관리자 비밀번호 변경 → 사용자 상태 CHANGE_PW 전환 → 다음 로그인 시 비밀번호 변경 강제** 흐름을 완성하였고, E2E 전 항목이 통과합니다.
- 남은 사항: **N1**(미사용 API 정리 또는 연결), **N2**(상태 상수 중복 해소), **N3**(상태값 방어), **N5**(관리자 지정 비밀번호 정책 확인), **F2**(GraphQL 권한 미등록), **F3**(임시 비밀번호 전달).
- 본 재검증은 **분석·검증만** 수행했고 소스 수정은 하지 않았습니다.
