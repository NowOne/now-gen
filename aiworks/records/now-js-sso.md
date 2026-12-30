# 관리자 SNS 로그인 검증

2026-12-30에 `db7b19fe7`을 기준으로 [관리자 서버의 Google OIDC 설정](../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SnsConfig.java)과 [로그인 요구](../../docs/now-gen/requirements/login.md)의 FR-030을 점검했다. **Google 공개 설정과 키 조회는 성공했고, 계정 로그인과 토큰 교환은 격리된 로컬 제공자로 확인했다.** 등록된 외부 테스트 앱과 계정이 없어 Google에서 실제 사용자가 동의하고 인증 코드를 발급받는 단계는 미검증이다.

## 관찰 결과

| 검사 | 실제 입력과 결과 |
|---|---|
| 외부 연결 | Google [OIDC 설정](https://accounts.google.com/.well-known/openid-configuration)과 [JWKS](https://www.googleapis.com/oauth2/v3/certs)를 TLS로 조회했다. 확인 시점의 RS256 공개 키는 2개였다. 키 개수는 바뀔 수 있다. |
| 인가 시작 | [GoogleSsoDiscoveryTest](../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/GoogleSsoDiscoveryTest.java)에서 H2 관리자 서버가 실제 Google 설정을 읽고 `/cm/sns/auth/google`에 HTTP 302로 응답했다. 인가 주소, scope, callback, state, nonce와 비밀값 미포함을 확인했다. 테스트 클라이언트는 외부 리디렉션을 따라가지 않는다. |
| 취소 | 유효한 state에 `error=access_denied`만 보내자 500이 발생했다. [콜백](../../now-inter/web-common-impl/src/main/java/com/nowone/web/http/action/impl/DefaultSnsResultHttpAction.java)을 수정해 현재 요청을 한 번만 소비하고 400을 반환한다. 계정 연결·접속·성공 이력 수는 그대로였다. [콜백 보안 시험](../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/SnsCallbackSecurityTest.java)은 이전 state가 현재 요청을 취소하지 못하며 code가 함께 와도 교환하지 않음을 확인한다. |
| 서명 토큰 | 별도 루프백 포트의 로컬 제공자에서 일회용 RSA 키로 토큰을 발급했다. Google 연동 구현이 로컬 discovery·토큰·JWKS를 사용한다. nonce가 다른 토큰은 처음에 500으로 거절됐다. [OIDC 토큰 검증](../../now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/abst/AbstractOIDCSnsAuthService.java)에서 서명·클레임 거절을 400으로 구분했다. 잘못된 nonce에 400이 반환되고 접속과 성공 이력이 늘지 않음을 단위 시험과 쿠키를 유지하는 HTTP 시험에서 확인했다. 유효한 토큰은 사전에 연결한 H2 계정으로 접속 1건과 회사별 ALK 성공 이력 1건을 남겼다. |
| 회사 | 처음에는 HR 조회 결과의 회사 값이 비어 성공 이력의 COMP_OID 제약을 위반했다. 회사가 없을 때 인증한 로그인 계정의 회사로 채웠다. [회사 불일치 시험](../../now-inter/web-common-impl/src/test/java/com/nowone/web/http/action/impl/DefaultLoginHistoryTest.java)은 두 값이 다르면 발급된 접속을 종료하고 세션과 이력을 남기지 않음을 확인한다. |
| 세션과 권한 | 최초에는 로그인 직후 `/adm`이 다시 로그인 화면으로 연결됐다. [관리자 후처리](../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/LoginBeanConfig.java)에서 공통 세션 교체 후 폼 인증과 같은 [역할 변환](../../now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java)을 적용했다. 다시 SNS 로그인을 시작하면 인증된 세션을 재사용한다. SNS 역할은 USER이고 관리자 전용 `/adm`은 `/error/denied`로 이동해 403을 반환한다. 접속 만료 후에는 다시 `/mng/login`으로 연결된다. |

## 별도 환경에서 확인할 사항

이 시험은 단일 H2의 회사 값과 세션 경계를 확인했다. 회사별 물리 스키마를 분리한 환경에서는 SNS 콜백이 HR 사용자를 조회하기 전에 해당 회사 스키마가 선택되는지 추가 확인해야 한다. 일반 로그인과 달리 콜백에서 HR 조회 전 스키마를 명시적으로 설정하지 않아 사용자 조회에 실패할 수 있다.

## 회귀 결과

OpenJDK 25.0.2와 Gradle 9.1.0에서 관련 테스트 19개 클래스 248건이 통과했다. 실패·오류·건너뜀은 모두 0건이다. SNS 라이브러리 146건, 연동 서비스 13건, HTTP 액션과 로그인 이력 24건, 보안 오류 응답 4건, 관리자 서버 61건을 JUnit XML로 확인했다. 관리자 서버 범위에는 클라이언트 선택, 회사별 로그인, 로그인 실패 후 정리, AM 인가와 외부 사용자 가입 트랜잭션이 포함된다. 세 Java 변경 모듈에서 Spotless 검사를 통과했다.

## 재실행

JDK 25와 관리자 서버 빌드 의존성이 있는 환경의 저장소 루트에서 실행한다. 아래 설정값은 테스트용이며 실제 서비스의 비밀값을 넣지 않는다. Gradle의 `--offline`은 의존성 조회에 적용된다. 첫 번째 시험은 Google 공개 설정에 접근한다.

```sh
NOWJS_GOOGLE_DISCOVERY=true SNS_GOOGLE_CLIENT_ID=fixture-client \
SNS_GOOGLE_CLIENT_SECRET=fixture-secret SNS_OPENID_ISSUER=https://fixture.example.test \
./gradlew --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --rerun \
  --tests '*GoogleSsoDiscoveryTest' -x :now-cm:now-cm-webui:minifyJS
```

외부 통신 없이 로컬 제공자의 로그인만 확인하려면 다음 명령을 사용한다.

```sh
./gradlew --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --rerun \
  --tests '*GoogleSsoDiscoveryTest.exchangesSignedTokenWithLocalProvider' -x :now-cm:now-cm-webui:minifyJS
```

실제 Google 로그인에는 서비스의 등록된 테스트 앱, 브라우저로 돌아올 수 있는 등록된 `/cm/sns/result/google` 주소와 테스트 계정이 필요하다. 앱의 `sns.google.client.id`, `sns.google.client.secret`과 서버의 공개 기준 주소 `sns.openid.issuer`는 격리 서버에만 설정한다. 인증 코드, 토큰, 쿠키와 앱 비밀을 기록에 남기지 않는다.
