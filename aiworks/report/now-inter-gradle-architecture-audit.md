# Gradle 멀티프로젝트 아키텍처 및 리팩토링 진단 리포트

## 1. Executive Summary

`now-inter`는 공통 서비스 계약·구현, Spring Security 및 로그인/파일 웹 어댑터를 제공하는 6개 Gradle 라이브러리다. JDK 25·Gradle Wrapper 9.1.0·Spring Boot 4.1.2 BOM을 사용하며 부트 앱은 통합 관리 서버가 조립한다(`settings.gradle:55–60`, `build.gradle:25–30,81–87,314–319`, `gradle/wrapper/gradle-wrapper.properties:3`, `now-mvc-server/now-admin-mvc-server/build.gradle:165–169`).

**건강도: 개선 필요.** 공통 계약의 전이 의존 폭이 넓고, 인증 정책이 HTTP·Spring Security·공통 인증 구현 사이에 분산되어 있다. 우선순위는 **① 인증 실패 횟수의 원자성 [SAFE-01] ② 인증 입력의 문자열화와 수명 축소 [SAFE-02] ③ 로그인 수용 한도와 세션 생성의 단일 경계 [MOD-02]**다.

기준 HEAD `b9c4b6b67`. 등록된 166개 모듈의 빌드 스크립트 및 소비자 소스를 대조하고 기존 Graphify 질의를 탐색에 사용했다. 루트 `now-inter/GLOSSARY.md`와 전용 DBML은 없다. `docs/specs/now-inter/GLOSSARY.md:30–66,411–491`, `now-inter/AGENTS.md` 및 관련 Login·Share DBML을 기준으로 업무 소유 경계를 확인했다. 빌드·테스트·GenTest와 배포 환경 검증은 하지 않았다.

## 2. 서브모듈 토폴로지 및 의존성 매트릭스

`CM:`은 `:now-cm:now-cm-` 접두사를, `Corp/CT/HR/Login/AM/Share/FLM`은 각각 `:now-<도메인>:now-<도메인>-` 접두사를 뜻한다. 라인은 `now-inter/<모듈>/build.gradle`이며 A=`api`, I=`implementation`.

| 모듈명 | 책임 요약 | 주요 의존 모듈 | 주요 이슈 |
| --- | --- | --- | --- |
| `common` | 인증·계정·설정·감사 등 공통 계약 및 DTO | A CM:cmm/action/data/cache/crypto/validator, Corp/CT/HR/AM/Login cmm, Share inter (35–48) | 소비 범위에 비해 12개 프로젝트 재노출 |
| `common-impl` | 타 도메인 조율 및 인증·암호 정책 기본 구현 | A common, Corp/CT/HR/Login/AM inter; I CM:cache/passwd/validator/service/sns (38–50) | 인증 상태 갱신 및 세션 규칙 집중 |
| `web-common` | 기록된 생산 소스 없는 웹 계약 아티팩트 | A CM:data, common (36–37) | 웹 계약처럼 보이나 되내보내기만 함 |
| `web-common-impl` | 로그인·SNS·로그·파일·Ajax 어댑터 | A common/web-common, Login/AM/FLM inter; I CM:sns/webmvc/webmvc-upload/service (36–46) | 서로 무관한 인증·파일 기능의 조립 단위 |
| `security-impl` | 필터 체인·인증 Provider·세션/오류 핸들러 | A CM:passwd/crypto/service/webmvc, common/web-common (32–38) | 로그인 정책 일부를 HTTP 경로와 별도 구현 |
| `web-admin-impl` | 관리자 로그인·비밀번호 화면 액션 | A common/web-common, Corp/AM inter; I CM:webmvc/service (36–43) | 관리자 전용과 공통 인증 조율의 분리 필요 |

```text
common-impl --A--> common
web-common --A--> common
web-common-impl, security-impl, web-admin-impl --A--> common, web-common
통합 관리자 서버 --I--> common-impl, web-common, web-common-impl, security-impl, web-admin-impl
```

내부 8·외부 송신 38·수신 10간선, `now-inter`를 포함하는 정적 생산 프로젝트 순환은 없다. 내부 최장 2간선, 외부 포함 5간선(`web-common-impl → CM:webmvc → CM:service → CM:repository → CM:data → CM:cmm`). `common`은 모노레포 10곳이 직접 참조하고 생산 경로로 다른 15곳에서 도달한다. `now-share/now-share-service-default/build.gradle:38`과 `now-login/now-login-graphql-service-default/build.gradle:35`은 `implementation`, `now-cms/now-cms-service-default/build.gradle:36`, `now-flm/now-flm-service-default/build.gradle:37`, `now-sync/now-sync-service-default/build.gradle:36`은 `api`로 가져온다. `common`에 구현이 집중된 God Module은 아니지만, 계약 하나를 가져오면 여러 도메인에 대한 컴파일 지식도 따라오는 계약 허브다.

**Git 이력:** `git log -50 --no-merges --name-only -- now-inter` 50개, 2026-07-24 `f00ad70de` ~ 2026-11-27 `a3d42b017`. 이름 변경 이전 경로는 별도 집계했고, 커밋당 파일·모듈 쌍은 한 번만 셌다.

| 변경 집중 파일 | 커밋 수 |
| --- | ---: |
| `now-inter/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java` | 12 |
| `now-inter/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultHttpLoginSuccessService.java` | 11 |
| `now-inter/web-common-impl/src/main/java/com/nowone/web/http/action/impl/DefaultLoginHttpAction.java` | 10 |
| `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java` | 9 |
| `now-inter/web-admin-impl/src/main/java/com/nowone/web/admin/http/action/impl/DefaultAdminChangePwHttpAction.java` | 8 |

동시 변경 상위: `common-impl/web-common-impl` 12회(Jaccard 0.28), `web-admin-impl/web-common-impl` 11회(0.29), `common/common-impl` 10회(0.45), `security-impl/web-common-impl` 9회(0.23). 파일 업로드와 인증이 같은 웹 구현 모듈의 독립 핫스팟이라는 점은 분리 후보를 보여주지만 커밋 수만으로 분리를 결정하지 않는다.

## 3. 영역별 상세 진단 및 리팩토링 후보

### [BUILD-01] 공통 계약의 과도한 전이 노출과 빈 Web 계약 모듈
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-inter/common/build.gradle:31–48`, `now-inter/common-impl/build.gradle:38–50`, `now-inter/web-common/build.gradle:31–39`, `now-inter/web-common-impl/build.gradle:33–46`, `now-inter/common/src/main/java/com/nowone/common/inter/RollbackEventInterService.java:3–12`, `now-share/now-share-service-default/build.gradle:38–41`.
- **현재 문제점:** 12개 `api` 선언은 `RollbackEventInterService` 하나를 쓰는 소비자에게도 Corp/CT/HR/AM/Login DTO와 공통 기술을 노출한다. 이 롤백 인터페이스가 현재 Share DTO를 서명에 쓰므로 Share 계약 노출을 전부 기계적으로 내릴 수는 없다. `web-common`에는 추적 생산 소스가 없고 `common` 및 CM:data를 재노출하며, Spring MVC와 servlet 의존성도 선언한다. 일부 소비자는 `common`과 `web-common`을 모두 직접 가져온다.
- **리팩토링 방향:** 현재 사용처를 기준으로 인증/계정, 설정, 감사 계약의 작은 패키지를 먼저 정의한다. 서비스 소비자는 필요한 계약을 직접 쓰도록 이행하고, 기존 `common`은 호환 아티팩트로 과도기 유지한다. `web-common`은 발행 소비 여부 확인 후 직접 선언으로 치환하거나 실제 계약을 가져갈 때만 유지한다.
- **기대 효과 & 주의사항:** 파일·감사·인증 변경의 클래스패스 파급을 줄인다. 공개 DTO/생성자 타입과 Maven POM의 `compile` 범위를 먼저 고정하고, 런타임 조립은 별도 검증한다.

### [BUILD-02] 플러그인·출판·버전 정책이 루트 주입에 의존
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `build.gradle:25–39,55–87,103–123,125–148,274–319`, `settings.gradle:10–15`, `now-inter/web-common/build.gradle:9–27,31–39`, `now-inter/common-impl/build.gradle:31–50`, `now-inter/security-impl/build.gradle:26–38`.
- **현재 문제점:** 공통 Java·출판·BOM·테스트 설정이 `subprojects`에서 적용되고, 라이브러리 스크립트는 출판 블록을 반복한다. 한쪽은 `${springVersion}`을 명시하고 다른 쪽은 Boot BOM으로 starter를 해석한다. 버전 관리 방식이 섞여 있다는 근거는 있으나 실제 resolve 버전 차이나 CVE는 확인하지 않았다. `mavenLocal()` 우선 해석 및 출판 HTTP 허용도 모듈에서 보이지 않는다.
- **리팩토링 방향:** 라이브러리와 Maven 발행 convention을 `build-logic`으로 옮긴다. BOM을 기준으로 실제 의존 버전을 비교하고, 라이브러리의 명시 버전이 필요한 항목만 예외로 유지한다. 현재 없는 `gradle/libs.versions.toml` 도입은 버전 소유권을 정한 뒤 결정한다. `web-common` 직접 Spring 의존은 미사용 후보로, `security-impl`의 starter는 실제 필터 소스가 사용하므로 구분한다.
- **기대 효과 & 주의사항:** 동일 좌표의 CI/개발자 로컬 해석 차이를 줄이고, 출판 JAR/POM과 툴체인/JUnit JVM 옵션을 보존할 수 있다. 실제 Nexus HTTPS 설정과 소비자 클래스패스에서 제거를 검증한다.

### [MOD-01] 로그인 조율이 HTTP 액션과 Spring Security Provider에서 중복
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-inter/web-common-impl/src/main/java/com/nowone/web/http/action/impl/DefaultLoginHttpAction.java:161–228,246–259`, `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java:224–319,322–345`, `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/config/AbstractSecurityConfig.java:599–695`, `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java:29,81–96`.
- **현재 문제점:** 두 어댑터가 사용자 키 처리, 회사/스키마 확인, 인증 입력 작성, 로그인 후 처리를 각자 조합한다. Provider는 2차 인증과 authority 토큰까지 만들고 HTTP는 액션 응답을 조립한다. 695줄 보안 구성은 필터·세션 정책을 별도로 구성한다. 공통 인증 판정과 진입점별 세션 정책의 경계가 불분명해 동일 인증 변경의 검증 경로가 여러 곳이다.
- **리팩토링 방향:** 계정 조회·업무 인증 결과와 부수효과를 요청 모델이 없는 공통 조율 인터페이스로 모은다. 요청 파싱·세션/redirect·Spring principal은 어댑터에 남기고, 2차 인증 및 세션 정책 차이는 명시적 옵션과 결과 타입으로 표현한다.
- **기대 효과 & 주의사항:** 의미가 동일한 인증 정책은 한 곳에서 고친다. 현재의 채널별 2차 인증·세션 정책과 에러 매핑을 먼저 기록하며, 합성 인증 데이터로 기존 정책이 바뀌지 않는지 검증한다.

### [MOD-02] 세션 수용 정책이 조회·종료·생성 여러 호출로 분산
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLoginInterService.java:109–164,208–256`, `now-login/now-login-inter-default/src/main/java/com/nowone/login/inter/impl/DefaultLoginInfoInterService.java:24–52`, `now-login/now-login-service-default/src/main/java/com/nowone/login/service/impl/DefaultLoginInUserService.java:97–112`.
- **현재 문제점:** `LOGOUT`과 예외 방식이 따로 조회하고 한도를 `5`로 각각 지정한다. 예외 방식은 `validCount >= allowCount - 1`에서 막고, 종료 방식은 그 경계에서 삭제할 건수가 0이므로 수용 가능 조건이 동일하지 않다. `login()`은 한도 확인 후 별도 서비스 호출로 세션을 저장하며, 기존 세션 만료와 함께 원자성·멱등성 보장이 없다. `logout()`은 세션이 없을 때 null 검사도 없다.
- **리팩토링 방향:** 한도 값·정책을 하나의 업무 타입으로 정의하고, Login 소유 모듈의 단일 세션 수용 작업으로 한도 검사·만료·등록을 구성한다. 계정/기기 단위 동시 처리 정책과 이미 소멸한 세션의 로그아웃 응답을 명시한다.
- **기대 효과 & 주의사항:** 같은 한도에서 `LOGOUT`/예외 정책이 의도대로 구분되고 실패 후 부분 변경을 줄인다. 세션 카운터와 기존 만료 흐름은 `now-login` 보고서의 [SAFE-02]와 함께 검증한다.

### [SAFE-01] 인증 실패 횟수가 조회 스냅샷으로 계산됨
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java:158–223,238–268,294–305`, `now-login/now-login-inter-default/src/main/java/com/nowone/login/inter/impl/DefaultLoginUserInterService.java:54–62`.
- **현재 문제점:** 기존 실패 횟수를 DTO에서 읽고 `+1`을 계산한 뒤 일반 계정 수정으로 저장한다. 이후 생성하는 잠금 오류가 정상적으로 전달되더라도, 동시 요청은 동일한 이전값을 바탕으로 갱신할 수 있다. 성공 경로도 별도로 실패 횟수를 0으로 만든다. inter 쓰기 한 건의 트랜잭션은 조회·판정·갱신 전체를 직렬화하지 않는다.
- **리팩토링 방향:** Login 저장 경계에서 실패 기록과 임계치 도달 잠금을 하나의 조건부 상태 전환으로 구현하고 결과를 반환한다. 성공 시 카운터 초기화와 실패 전환이 겹치는 경우의 순서를 정책으로 지정한다.
- **기대 효과 & 주의사항:** 같은 계정의 동시 요청에서 실패 기록이 유실될 가능성을 줄인다. 단위 테스트는 예외 계약, DB 테스트는 원자성·잠금 임계치·동시 성공/실패를 검증한다. 운영에서 한도가 무력화됐다는 관측은 없다.

### [SAFE-02] 인증 요청 문자열 표현과 자격 증명 버퍼 관리가 넓음
- **심각도 / 난이도:** High / S
- **근거 위치:** `now-inter/common/src/main/java/com/nowone/common/dto/AuthCheck.java:26–55,87–95`, `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java:68–92,285–305`, `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java:235–255,339–345`, `now-inter/web-common-impl/src/main/java/com/nowone/web/http/action/impl/DefaultLoginHttpAction.java:179–211`.
- **현재 문제점:** `AuthCheck.Request`의 `@ToString`은 `password`, `trsPassword`, `passBytes`를 제외하지 않는다. 배열 정리는 구현되어 있지만 Provider의 평문 입력 경로에서 만든 별도 배열은 `decMap`을 정리하는 `finally`의 대상이 아니다. 공통 인증 서비스에 도달하면 `request.clear()`가 동작하나 그 전 실패 경로의 배열 수명은 같은 방식으로 보장되지 않는다. 문자열 참조를 null로 만드는 것은 평문 내용 지우기와 다르다.
- **리팩토링 방향:** 문자열 표현은 비민감 식별자 허용 목록을 사용하고, 인증 입력은 한 명확한 소유자가 `finally`로 정리하는 임시 표현으로 좁힌다. 요청 객체 복제나 부수효과에 자격 증명이 복사되지 않게 한다.
- **기대 효과 & 주의사항:** 로그 및 예외 객체가 참조하는 인증 재료를 줄인다. 실제 평문 로그가 생성된 것은 확인하지 않았으며, 입력/복호화/검증 사이 오류에서도 합성 버퍼의 정리를 확인한다.

### [SAFE-03] 로그인 성공의 접속·감사 기록 실패가 호출자에게 구분되지 않음
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-inter/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultHttpLoginSuccessService.java:62–97,100–151,181–209`, `now-inter/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java:25–63,67–89,110–138`.
- **현재 문제점:** 접속 이력과 감사 로그는 별도 호출이며 예외가 나면 로그로 남기고 계속한다. 가용성을 위한 의도라면 맞을 수 있으나 누락을 따로 관측하거나 재처리하는 계약이 이 클래스에 없다. 접속 이력에는 세션 식별자와 사용자 정보가 함께 들어간다. 파일 어댑터에서는 제거/다운로드 반환이 중첩 DTO가 항상 존재한다고 가정하고, 파일·첨부의 해시 필드를 각각 두 번 지정한다. 확인한 어댑터에서 JPA N+1이나 열린 자원의 누수는 확정하지 않았다.
- **리팩토링 방향:** 감사 실패는 별도 상태·지표 또는 내구성 있는 전달로 식별하고, 접속 로그에 세션 원본이 필요한지 검토해 식별 범위를 제한한다. 파일 어댑터는 조회 없음/현재 아이템 없음의 응답 계약을 통일한다.
- **기대 효과 & 주의사항:** 운영상 누락을 로그인 실패와 구분해 처리한다. 환경별 감사 보존 요구와 누락시 로그인 지속 정책을 명시하고, 파일 저장 실패의 실제 보상 책임은 FLM과 확인한다.

### [TEST-01] 실제 인증 조립과 실패 계약을 보호하는 자체 테스트 없음
- **심각도 / 난이도:** High / M
- **근거 위치:** `build.gradle:103–123,295–309`, `now-inter/security-impl/build.gradle:26–38`, `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/config/AbstractSecurityConfig.java:654–695`, `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java:23–30,294–305`, `docs/manual/source-generation-workflow.md:60–67`.
- **현재 문제점:** 6개 모듈에 추적 `src/test`가 없지만, `DefaultAuthInterService`의 로그인·비밀번호 계약은 생성자 주입이어서 순수 테스트를 붙일 수 있다. 다만 필터 체인·세션·이력의 실제 wiring은 통합 서버에서 확인해야 한다. 루트 JUnit 기본 설정만으로 검증 공백이 해결되지 않는다.
- **리팩토링 방향:** 공통 구현의 상태 전환·에러 매핑은 단위 테스트, 실제 계정 잠금 및 세션 원자성은 Login 저장소 계약 테스트, 인증·세션·후처리는 통합 관리자 구성 테스트로 배치한다.
- **기대 효과 & 주의사항:** 권한/인증 정책의 변경 범위를 좁히고 서버가 필요한 검증을 구분한다. 운영 계정 데이터는 사용하지 않고 GenTest는 검증 실행에서 제외한다.

## 4. 단계별 리팩토링 로드맵 (우선순위 실행 계획)

- **Phase 1 (Quick Wins - 낮은 리스크, 높은 효과):** 민감 필드 문자열화 제거, 오류 경로 버퍼 정리, 한도·감사 실패의 기존 행동을 테스트로 고정한다. `web-common`의 생산 소스 부재와 발행 소비자를 검증한다.
- **Phase 2 (Structural Refactoring - 모듈 경계 재정비):** Login과 실패 카운터·세션 수용의 원자성 경계를 정한 뒤 공통 계약과 Gradle convention을 분리한다. 기존 API·필터 정책·Maven 범위의 동등성을 확인한다.
- **Phase 3 (Deep Architecture Improvement - 장기 과제):** 인증 조율을 공통 유스케이스로 모으고, 웹·보안 어댑터는 전송과 세션에 집중한다. 감사 전달 및 파일 어댑터의 실패 정책을 독립적으로 검증한다.

## 5. 다음 단계 제안

1. **계정 잠금 정합성 RFC:** 실패 갱신/성공 초기화 상태 전이 → Login 저장소 원자성 → 동시 요청 검증.
2. **인증 입력 수명 계획:** 필드 마스킹 → 임시 버퍼 소유권 지정 → 합성 입력 실패 경로 테스트.
3. **세션 수용 RFC:** 한도 경계와 두 모드 정리 → 저장·카운터 원자성 → 중복 요청·부분 실패 검증.
