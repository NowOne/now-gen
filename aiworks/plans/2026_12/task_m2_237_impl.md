---
provider: github
project: NowOne/now-msa
issue: 237
milestone: m2
version: 1
mode: BATCH
risk: HIGH
status: IMPL_PLAN_APPROVED
---

# #237 구현계획 v1 — 인증 라이브러리와 안전한 가입·연결

## 1. 계약·승인 경계

- 수행계획 [v1](task_m2_237.md) 및 범위 확대 보완 [v2](task_m2_237_v2.md)를 기준으로 한다.
- v1·계정 연결 유지안·now-login 최소 확대 및 본 구현계획/v2는 사용자 승인됨. 최신 근거는 `모든 승인. 마지막까지 진행해.`다.
- HIGH / Full / BATCH, 5단계. 수행계획 v2 front matter의 허용 범위·파일/커밋 상한과 강제 중단 규칙을 적용한다.
- Stage 1~5의 수정·검증·보고·로컬 단계 커밋이 사전 승인되었다. 검증 통과·단계 커밋 후 다음 단계로 진행하며 최종 결과·통합·원격 작업·Issue 종료는 별도다.
- 모든 쓰기는 `D:\now_works\wt\task237\now-msa`의 `local/task237`에 한정한다. 원본·다른 Worktree는 수정하지 않는다.

## 2. 설계 결정

### D1. OIDC 검증·초기화

- Nimbus 11.37.2를 유지한다. 모든 ID Token은 단일 검증 진입점을 거쳐야 하며 비서명·암호화 등 미지원 형태는 거부한다.
- 허용 알고리즘은 공급자 메타데이터와 신뢰 설정의 교집합이다. 기본 허용은 RS256, 명시적으로 설정한 ES256/PS256만 추가 허용한다. 토큰 헤더가 허용 목록을 결정하지 않는다. HMAC/none은 허용하지 않는다.
- issuer/audience/서명/exp/필수 nonce 및 비어 있지 않은 sub를 검증한 결과만 프로필 생성에 사용한다. 메타데이터·JWKS 누락을 성공으로 처리하지 않는다.
- 기존 public 생성자와 protected 확장 메서드의 시그니처를 유지한다. 부모 생성자의 가상 `init()` 호출을 없애고 설정 완료 후 최초 인증 요청에서 지연 초기화한다. 초기화·메타데이터 교체는 동기화된 불변 스냅샷으로 게시한다.
- 생성자에서 discovery 장애가 발생하던 동작은 최초 인증 요청 실패로 바뀐다. 오류를 숨기지 않고 SNS 문맥으로 반환한다.
- `SnsAuthOptions` 불변 값으로 제한 시간·허용 알고리즘을 지정하는 오버로드를 추가하되 기존 생성자는 기본값으로 위임한다.

### D2. Microsoft tenant

- tenant 치환을 네트워크 접근 전에 확정한다. tenant GUID/도메인 지정 시 discovery issuer와 검증 issuer를 대조한다.
- `common/organizations/consumers`는 구체적 검증 tenant 하나를 설정해야 인증을 완료할 수 있다. 미설정이면 명시적 설정 오류로 거부한다. 기본 common이 임의 tenant를 자동 수용하지 않는다.
- GUID 형식 tid와 토큰 iss의 정확한 관계, discovery issuer와 선택된 JWK의 issuer(템플릿 치환 포함), 서명을 모두 검증한다. URL 정규식 통과만으로 인증하지 않는다.
- consumers는 Microsoft 개인 계정 tenant로 제한하고 organizations는 개인 계정 tenant를 거부한다. 공통 authority를 쓰더라도 설정된 단일 tenant와 정확히 일치해야 한다.
- token의 iss/jku/x5u에서 임의 원격 URL을 가져오지 않는다. 메타데이터/키 조회 주소는 신뢰 설정에서만 얻는다. 사용자 정의 issuer는 신뢰 설정의 정확한 issuer와 비교한다.
- 기존 `(site, hash(subject))`의 namespace가 tenant를 포함하지 않아 다중 tenant 키 충돌을 안전하게 해결할 수 없으므로 이번 변경에서 다중 tenant를 활성화하지 않는다.

### D3. OAuth 프로필·호환

- 공통 HTTP 상태/JSON 오류 처리 후 공급자별 raw JSON에서 필수 식별자를 추출한다. OIDC UserInfo 응답 파서를 일반 OAuth 프로필에 사용하지 않는다.
- Google OAuth: `https://openidconnect.googleapis.com/v1/userinfo`의 문자열 sub.
- Naver: 성공 resultcode 및 `response.id`; Kakao: 최상위 id; GitHub/Facebook/LinkedIn 레거시: 각 계약의 id. 숫자는 정밀도 손실·소수/부울/객체 허용 없이 안정적인 문자열로 변환한다.
- 이름·이메일·중첩 프로필은 선택값이다. 누락을 `"null"`이나 가짜 ID로 대체하지 않는다. 이메일을 내부 회원 연결 키로 사용하지 않는다.
- GitHub User-Agent를 명시한다. Facebook fields는 id/name/email을 요청하되 이메일 권한이 없으면 null을 허용한다. 신규 scope 권한 획득·API 버전 자동 상향은 하지 않는다.
- LinkedIn site `"LinkedIn"`과 레거시 id를 보존한다. `/v2/userinfo`로 몰래 바꾸지 않는다. 오래된 앱 권한으로 인한 실제 미지원은 보고한다.
- 새 JSON 변환 훅을 사용하되 기존 `convertToUserInfo(Tokens, UserInfo)`는 유효한 기존 sub 기반 응답의 기본 브리지에서 계속 호출해 외부 override를 무시하지 않는다. built-in 공급자만 raw JSON 훅으로 명시 변환한다.
- `isIdToken()` 등 미사용 확장 훅은 설명/사용 중단 표시만 하고 삭제하지 않는다. 등록소의 마지막 등록 우선과 모든 기존 site 문자열을 유지한다.

### D4. 통신·키 캐시·결과

- 기본 connect 3000ms/read 5000ms, 양수 설정만 허용. discovery·코드 교환·프로필·JWKS 전 경계에 적용한다. 코드 교환 자동 재시도는 없다.
- 메타데이터 스냅샷별 검증기/RemoteJWKSet을 재사용하고 설정/issuer/JWKS/알고리즘 변경 시 교체한다. Nimbus의 유한 TTL·미지 kid 재조회로 키 회전을 수용한다. 캐시는 서비스 인스턴스 안에 제한한다.
- SnsUserInfo의 네 생성자를 유지한다. null Map/null 원소 정책을 유지하면서 JSON Map/List 트리를 재귀 복사하고 읽기 전용으로 노출한다. JSON 외 가변 객체·순환 입력은 명시적 오류로 거부하며 지원 범위를 문서화한다.
- 두 프로토콜의 callback prefix에 끝 슬래시를 보완하는 동일 규칙을 적용한다.
- SNS_FAILED/SNS_NONCE_INVALID 등 기존 오류 코드를 재사용하고 cause를 1회 보존한다. 공급자 오류 원문·전체 인증 URL·토큰/코드/state/nonce를 로그나 외부 메시지에 전재하지 않는다.

### D5. 흐름 상태의 작은 Interface

- 기존 HttpParamService의 범용 get/remove 의미는 바꾸지 않는다.
- `SnsAuthRequestStore` Interface는 시작 시 저장과 콜백 시 검증·원자 소비만 제공한다. `SessionSnsAuthRequestStore` Adapter가 state/provider/clientId/nonce/시작 사용자/생성·만료 시각을 담은 불변 컨텍스트를 소유한다.
- state는 충분한 무작위값으로 생성한다. 만료는 기본 10분. 하나의 세션 안에서 state별로 저장하며 최대 10개로 제한하고 만료부터 정리한다. 임의 URL·토큰은 저장하지 않는다.
- 소비 시 비어 있지 않은 state·provider·clientId·시작 사용자(로그인 후 연결이면 동일 사용자)와 만료를 검사한다. 성공한 원자 consume 이후에만 코드 교환한다.
- 잘못된 state로 다른 흐름을 삭제하지 않는다. 기존 callback의 finally 전체 Map 삭제는 제거하여 병렬/새 흐름을 지우지 않게 한다.
- 보장은 단일 JVM·동일 로컬 세션에 한정된다. 분산/PersistHttpParamService 조립은 명시적으로 미지원 오류를 내며 session-only로 조용히 전환하지 않는다. 신규 분산 저장소/운영 변경은 이번 범위에 없다.

### D6. 연결 소유자 보호

- `LoginUserInterService.registerAlkIfAbsent`와 `LoginAlkService.addIfAbsent`를 추가한다. 교체 구현체의 default 메서드는 명시적 미지원으로 fail-closed하며 기존 upsert에 위임하지 않는다.
- 구현은 필수 키/owner 확인 → SearchParam 기존 조회 → 동일 owner면 무수정 반환 / 다른 owner면 충돌 → 미존재는 새 OID로 기존 upsert 우회 insert.
- DefaultSnsInterService는 신규 계약만 사용한다. 로그인 상태의 콜백은 존재 여부뿐 아니라 소유자를 확인하고 다른 사용자의 연결이면 거부한다.
- unique 경합은 flush/최외곽 commit에서 발생할 수 있다. 같은 트랜잭션에서 예외를 잡아 성공으로 바꾸지 않는다. 원래 연결을 보존하고 가입 전체 실패로 처리한다.
- 순차 동일-owner 요청만 멱등 성공을 보장한다. 동시 insert 패자는 롤백·오류가 허용되며 자동 재시도하지 않는다.
- 원격 저장소의 분산 트랜잭션 보장은 추가하지 않는다. 현재 admin의 HR/Login JPA 조립에 대해 격리 롤백을 검증한다.

### D7. Apple·활성 공급자·UI

- Result 액션의 GET/POST는 공통 검증 처리로 모은다. Apple POST만 해당 경로에 허용하고 잘못된 provider/method 조합은 거부한다.
- CSRF 예외는 실행부의 **POST `/cm/sns/result/apple`**에만 적용한다. 다른 POST·다른 경로의 CSRF 보호를 넓게 끄지 않는다.
- 세션이 전달되지 않으면 state 검증 실패로 거부한다. 쿠키를 약하게 바꾸거나 state 검증을 생략해 우회하지 않는다.
- SameSite=None/Secure·HTTPS 등 실제 조립/브라우저 조건은 운영 매뉴얼과 별도 외부 검증으로 남긴다. 전역 쿠키 설정은 이번 변경에서 바꾸지 않는다.
- 활성 등록/UI는 현행 Google 1종을 유지한다. 모든 공급자 fixture 지원과 실제 활성화를 구분한다. 신규 화면/스타일/JS 번들·메시지 키 변경은 없다.

## 3. 허용 파일 목록

각 접두어 아래에 열거한 파일만 수정/신설한다. 목록 밖 파일이 필요하면 이유를 보고하고 재승인받는다. 같은 파일의 후속 단계 재수정은 해당 단계 목적에 한정한다.

| 접두어 | 파일 및 목적 |
|---|---|
| `now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/` | `OauthSnsAuthService.java`, `SnsUserInfo.java`, 신규 `SnsAuthOptions.java` |
| 위 `abst/` | `AbstractSnsAuthService.java`, `AbstractOIDCSnsAuthService.java`, `AbstractOauthSnsAuthService.java` |
| 위 `impl/` | `GoogleOIDCSnsAuthService.java`, `GoogleOauthSnsAuthService.java`, `KakaoOIDCSnsAuthService.java`, `KakaoOauthSnsAuthService.java`, `NaverOauthSnsAuthService.java`, `AppleOIDCSnsAuthService.java`, `MsOIDCSnsAuthService.java`, `FacebookOauthSnsAuthService.java`, `GithubOauthSnsAuthService.java`, `LinkedInOauthSnsAuthService.java` |
| `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/service/` | 신규 `SnsAuthRequestStore.java`, `impl/SessionSnsAuthRequestStore.java`(컨텍스트는 Interface의 불변 중첩 타입) |
| `now-inter/web-common-impl/src/main/java/com/nowone/web/http/action/impl/` | `DefaultSnsAuthHttpAction.java`, `DefaultSnsResultHttpAction.java` |
| `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/` | `DefaultSnsInterService.java` |
| `now-login/now-login-inter/src/main/java/com/nowone/login/inter/` | `LoginUserInterService.java` |
| `now-login/now-login-inter-default/src/main/java/com/nowone/login/inter/impl/` | `DefaultLoginUserInterService.java` |
| `now-login/now-login-service/src/main/java/com/nowone/login/service/` | `LoginAlkService.java` |
| `now-login/now-login-service-default/src/main/java/com/nowone/login/service/impl/` | `DefaultLoginAlkService.java` |
| `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/` | `SnsConfig.java`(store 조립), `SecurityConfig.java`(좁은 POST CSRF matcher) |
| `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/config/` | `AbstractSecurityConfig.java`(문자열 경로가 아닌 method-aware matcher 확장 훅만 추가, 기본 기존 보호 유지) |

테스트는 다음 모듈의 `src/test/java/` 아래 지정 패키지/클래스에 한정한다.

| 모듈 | 신규/수정 테스트 |
|---|---|
| now-cm-sns | `com.nowone.cm.sns.service.abst.{OidcTokenValidationTest,HttpTransportContractTest,JwkCacheRotationTest}`, `com.nowone.cm.sns.service.impl.{OauthProviderProfileTest,MicrosoftOidcInitializationTest}`, `com.nowone.cm.sns.service.{SnsUserInfoImmutabilityTest,SnsServiceFactoryAndCallbackTest}`, `com.nowone.cm.sns.support.SnsTestServer` |
| now-cm-webmvc | `com.nowone.web.mvc.cm.http.service.impl.SessionSnsAuthRequestStoreTest` |
| web-common-impl | `com.nowone.web.http.action.impl.{DefaultSnsAuthHttpActionTest,DefaultSnsResultHttpActionTest}` |
| common-impl | `com.nowone.common.service.impl.DefaultSnsInterServiceTest` |
| now-login-inter-default | `com.nowone.login.inter.impl.DefaultLoginUserInterServiceTest` |
| now-login-service-default | `com.nowone.login.service.impl.DefaultLoginAlkServiceTest` |
| now-admin-mvc-server | `com.nowone.web.mvc.spring.config.{SnsCallbackSecurityTest,SnsSignupTransactionTest}` — 본 서버 전체 기존 test는 실행하지 않는다 |

테스트 키·JSON은 코드에서 생성한다. 새 파일 fixture가 필요하면 위 테스트 클래스의 내부 문자열을 우선한다.

기타 허용:

- `now-cm/now-cm-sns/build.gradle`: 로그 캡처용 testImplementation logback-classic만 필요 시 추가.
- `now-inter/web-common-impl/build.gradle`: testImplementation spring-test·Servlet API 및 필요 시 testRuntimeOnly logback-classic만 추가.
- `now-inter/common-impl/build.gradle`, `now-login/now-login-service-default/build.gradle`, `now-login/now-login-inter-default/build.gradle`: 테스트 로깅 runtime만 필요 시 추가.
- 기존 BOM/프로젝트 버전을 사용한다. 루트 버전 변경·제품 의존성 추가는 없다. admin은 H2·starter-test·security-test가 이미 있어 재사용한다.
- `docs/manual/security/sns-login.md` 신규: 지원 범위·설정·초기화 변경·호환·미지원 분산 조립·실공급자 점검표. 문서 작성은 오케스트레이터가 소유한다.
- 본 계획 계열·TODO·단계별/최종 보고·ignored WSM 및 HTML 없는 Graphify 산출물. 다른 태스크 문서는 변경하지 않는다.

## 4. 단계별 실행·검증·커밋

각 단계는 테스트 우선 결함 확인 → 최소 수정 → 해당 검사 통과 → 리뷰 → 보고/커밋 → 사전 승인 근거로 다음 착수 순서다. 의도된 TDD red는 개발 중 결함 재현 증거로 구분하며, 실제 단계 검증 실패는 즉시 중단한다. Java는 `var` 금지·명시 타입·생성자 주입명 규칙·인터페이스/테스트 설명·Palantir 포맷을 적용한다.

| Stage | 변경 범위와 완료 증거 |
|---|---|
| 1 OIDC 거부 조건 | OIDC 추상 클래스·공통 options·공개 Javadoc·OidcTokenValidationTest/SnsTestServer. 정상 RSA와 비서명/서명/alg/issuer/aud/exp/nonce/JWKS/sub 실패를 실제 Nimbus로 검증한다. 지연 초기화로 영향받는 기존 OIDC 공급자와 생성자 위임만 함께 조정한다 |
| 2 공급자 정합 | OAuth 추상 클래스·해당 built-in 변환·Google endpoint·Microsoft 단일 tenant 정책. 프로필 fixture·Microsoft 초기화/검증 fixture·공개 생성자/legacy hook 호환 검증. 공식 계약 미확인 항목을 별도로 표시한다 |
| 3 안정성·결과 | HTTP 제한 시간·JWKS reuse/rotation·결과 Map·callback·예외·로그. 나머지 sns 테스트로 지연·중복 요청 횟수·회전·중첩 불변성·로그 민감값 부재를 검증한다 |
| 4 안전한 소비자 | state store·두 액션·신규 now-login create-only·DefaultSnsInterService·조립 및 좁은 CSRF matcher. 모듈별 신규 테스트로 동시 consume 1회·잘못된 공급자/시작 사용자/만료·POST 처리·다른 owner 충돌·위임 경로를 검증한다 |
| 5 격리 통합·최종 | SnsCallbackSecurityTest와 SnsSignupTransactionTest, 운영 매뉴얼·최종 보고. H2의 별도 임시 DB/최소 컨텍스트에서 실제 JPA unique 경합·commit 실패·가입 롤백을 확인하고 전체 대상만 정착 검사한다. 실제 DB 대신 대역만 통과하면 롤백 입증으로 세지 않는다 |

커밋: `#237 Stage N: ...` 로컬 단계 체크포인트만 생성한다. Stage 1은 초기 계획/TODO를 함께 포함할 수 있다. Stage 2~5 착수와 커밋은 각 이전 완료 후 사전 승인 범위 안에서 수행한다. push·merge·Issue close는 포함하지 않는다.

## 5. 정확한 검증 경로

### 현재 실행한 것

- `java -version`: 종료 코드 0, Temurin 25.0.3.
- `.\gradlew.bat --version --offline --console=plain`: 종료 코드 0, Gradle 9.1.0.
- 아래 dry-run: 종료 코드 0, now-cm-gen 미포함. 실제 테스트/컴파일 실행 아님. native-access·Gradle 10 deprecation 경고 있음.

```powershell
.\gradlew.bat :now-cm:now-cm-sns:compileJava :now-cm:now-cm-sns:compileTestJava :now-cm:now-cm-sns:test :now-cm:now-cm-sns:spotlessCheck :now-inter:web-common-impl:compileTestJava :now-inter:common-impl:compileTestJava --offline --dry-run --console=plain
```

### 승인 후 실행할 것

초기 각 단계는 해당 테스트 클래스만 `--tests`로 선택한다. Step 1 예:

```powershell
.\gradlew.bat :now-cm:now-cm-sns:test --tests com.nowone.cm.sns.service.abst.OidcTokenValidationTest --offline --console=plain --rerun-tasks
.\gradlew.bat :now-cm:now-cm-sns:spotlessCheck --offline --console=plain
```

후속 단계는 §3의 해당 FQCN만 사용한다. 변경 모듈의 test/spotless 태스크를 실행하기 전 `--dry-run`으로 생성 테스트·서버 기동/DB 부작용 태스크 미포함을 확인한다. 캐시/의존성 부족으로 offline 실패 시 무관한 버전·설정을 바꾸지 않고 원인을 보고한다.

정착 검사(각 test에는 §3의 해당 클래스 FQCN을 모두 선택; 기존 광범위한 admin test 실행 금지):

```powershell
.\gradlew.bat :now-cm:now-cm-sns:test :now-cm:now-cm-sns:spotlessCheck --offline --console=plain --rerun-tasks
.\gradlew.bat :now-cm:now-cm-webmvc:spotlessCheck :now-inter:web-common-impl:spotlessCheck :now-inter:common-impl:spotlessCheck :now-login:now-login-inter:spotlessCheck :now-login:now-login-inter-default:spotlessCheck :now-login:now-login-service:spotlessCheck :now-login:now-login-service-default:spotlessCheck :now-inter:security-impl:spotlessCheck :now-mvc-server:now-admin-mvc-server:spotlessCheck --offline --console=plain
git diff --check
```

기존 다른 파일의 포맷 baseline 실패가 있으면 분리 보고하며 전면 spotlessApply를 실행하지 않는다. 수정 파일은 Palantir로만 정리한다. stage별 로그는 `C:\Users\nowone\AppData\Local\Temp\opencode\sns-task237\stageN\`에 보존하고 XML/HTML의 실제 테스트 건수·실패·skip을 직접 확인한다.

검증 책임: 구현 담당은 관련 실제 테스트·로그, 오케스트레이터는 각 writer 변경범위·XML·로그·승인 및 정착 검증, Oracle은 인증·경쟁 설계의 읽기 리뷰. 모든 writer 정착 후 최종 검사를 1회 수행하고 관련 소스가 안 바뀐 증거는 재사용한다.

Graphify: 구현 승인 후 원본 `graphify-out`의 graph.json/GRAPH_REPORT.md/manifest.json/cache를 **읽기 전용 snapshot으로 Worktree에만 복사**하고 `.graphify_root`는 Worktree로 지정한다. 임시 chunk·HTML·wiki는 복사하지 않는다. 동일 기준성·도구 호환을 확인한 뒤 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`를 수행한다. 원본 그래프는 수정하지 않는다. snapshot이 현 소스와 맞지 않거나 update 실패 시 기록하고 대규모 재빌드를 임의 실행하지 않는다. 산출물은 기존 ignore/승인 정책대로 처리한다.

## 6. 근거·한계·외부 수락

- 공급자 공식 자료는 2026-12-09 읽기 조사. 실제 앱·토큰·운영 DB는 사용하지 않았다.
- Google userinfo/discovery: https://developers.google.com/identity/openid-connect/openid-connect
- Kakao 식별자·검증/선택 동의: https://developers.kakao.com/docs/ko/kakaologin/utilize
- Apple 실제 공개 discovery는 RS256과 form_post 지원을 명시: https://appleid.apple.com/.well-known/openid-configuration . client_secret 생성 알고리즘과 ID Token 검증 알고리즘을 혼동하지 않는다.
- Microsoft issuer/tid/JWK issuer 검증: https://learn.microsoft.com/en-us/entra/identity-platform/access-tokens#validate-the-issuer (ID Token 검증에도 적용됨을 본문 명시).
- LinkedIn 레거시/신규 식별자: https://learn.microsoft.com/en-us/linkedin/shared/integrations/people/profile-api 및 https://learn.microsoft.com/en-us/linkedin/consumer/integrations/self-serve/sign-in-with-linkedin-v2
- SDK 근거: 로컬 Gradle 캐시 `com.nimbusds/oauth2-oidc-sdk/11.37.2`와 `nimbus-jose-jwt/10.9` source jar. validator/timeout/RemoteJWKSet 캐시 계약을 읽기 확인했다.
- 미확인: Facebook v12 사용 수명·앱 권한, GitHub 현재 /user 전체 응답 원문(공식 문서 추출 실패), Apple 최초 동의 name 처리 세부, LinkedIn id와 OIDC sub 동일성. 임의 정책 변경 없이 fixture/호환 범위를 명시하고 실제 공급자별 수락은 별도로 받는다.
- H2는 운영 DB 방언·원격트랜잭션·실서비스 부하를 증명하지 않는다. HTTPS Apple 실로그인은 별도 앱 설정과 브라우저 환경 필요. 다중 tenant·분산/Persist state 지원은 이번 구현 완료 주장에 포함하지 않는다.
- 격리 테스트를 위해 추가 생산 파일·버전·DB 스키마 변경이 필요하면 중단·재승인한다.

## 7. 이번 승인 요청

1. 사용자 `모든 승인. 마지막까지 진행해.`로 수행계획 v2·본 구현계획 및 Stage 1~5 수정·검증·보고·로컬 단계 커밋 승인.
2. 최종 결과 승인·통합·원격 작업·Issue 종료는 별도다. 범위 밖 변경·검증 실패·새 미결 결정은 자동 승인하지 않는다.
