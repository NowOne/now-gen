# Gradle 멀티프로젝트 아키텍처 및 리팩토링 진단 리포트

> **대상:** `now-cm` (공통 라이브러리 33개 서브모듈)
> **작성일:** 2026-11-28 · **기준 브랜치:** `local/devel` · **HEAD:** `b9c4b6b67`
> **문서 정책:** 본 문서는 한국어로 작성한다 (`AGENTS.md` §6).

---

## 1. Executive Summary

- **한 줄 요약:** `now-cm`는 `now-msa` 저장소가 명시적으로 include한 166개 모듈 중 33개(≈20%)를 차지하며, JDK 25 · Gradle Wrapper 9.1.0 · Spring Boot 4.1.2 기반에서 **암호화·토큰·검증·캐시·리포지토리 계약·JPA 어댑터·GraphQL·WebMvc 프레임워크·코드 생성기·WebUI 정적 자원**을 각각 분리한 공통 라이브러리 집합이다(`settings.gradle:21–53`, `gradle/wrapper/gradle-wrapper.properties:3`, `build.gradle:25–30`, `now-cm/AGENTS.md:3`).
- **코드 규모:** Java main 파일 455개 / 39,154 LOC, test 파일 130개 / 14,168 LOC (`now-cm-gen`의 `project_template`·`source` 예제 내 Java 49개는 빌드 대상이 아니므로 제외). 가장 큰 모듈은 `now-cm-cmm`(77파일/7,925 LOC), `now-cm-crypto`(48/5,948), `now-cm-gen`(77/4,728), `now-cm-webmvc`(45/4,030) 순이다.
- **핵심 건강도: 개선 필요.** 모듈 간 순환 참조는 없고 `api`/`implementation` 오용도 국소적이다. 그러나 세 가지가 즉시 위험을 만든다. (1) **테스트 태스크가 소스 파일을 기록한다** — `now-cm-gen`의 83개 "GenTest"는 단위 테스트가 아니라 `@Test`가 붙은 코드 생성기이며, `test` 실행 시 절대경로에 Java/SQL/GraphQL/JS를 쓴다. (2) **다중테넌트 연결 스키마 리셋 실패 시 커넥션 풀로 반환되어 테넌트 간 스키마가 새어 나갈 수 있다.** (3) **모든 모듈이 의존하는 `now-cm-cmm`에 하드코딩 AES 기본 키가 있다.**

### 우선순위 Top 3 (구조적 문제)

1. **[SAFE-01] `now-cm-gen`의 `test` 태스크가 저장소 밖 소스를 생성한다** — `AGENTS.md` §5 "일반 빌드·테스트 명령이 소스 생성 실행을 허용하는 것은 아니다"를 정면으로 위반한다. `now-cm-gen`의 test 8,777 LOC은 `now-cm` 전체 test LOC(14,168)의 62%인데 **단언이 0개**다. (Critical / S)
2. **[SAFE-02] 다중테넌트 커넥션 스키마 리셋 실패를 무시하고 풀에 반환한다** — `SchemaMultiTenantConnectionProvider.releaseConnection`이 `setSchema(defaultSchema)` 실패를 삼킨 뒤 `connection.close()`를 호출하는데, 풀 커넥션의 `close()`는 폐기가 아니라 반환이다. (Critical / M)
3. **[SAFE-03] `now-cm-cmm`의 하드코딩 AES 기본 키와 KDF 없는 v2 키 유도** — 전 모듈이 의존하는 공통 모듈에 소스 코드에 박힌 암호 키가 있고, v2 포맷이 구버전보다 암호학적으로 약하다. (Critical / M)

**조사 기준.** `settings.gradle`, 루트 `build.gradle`, `gradle/libs.versions.toml`(없음), `now-cm` 33개 `build.gradle`, `now-cm` 전체 main/test Java 소스, `docs/manual/architecture.md`·`docs/architecture/module-structure.md`, `git log -100 --no-merges`를 정적 읽기 전용으로 조사했다. **소스·설정·빌드 스크립트는 어떤 것도 수정하지 않았다.** 표의 수치는 Gradle 평가 결과가 아니라 **선언된 정적 그래프**이며, 전이 *컴파일* 클래스패스 모듈 수와는 다르다. 기존 `aiworks/report/now-share-gradle-architecture-audit.md`와 동일한 기준을 적용했다.

---

## 2. 서브모듈 토폴로지 및 의존성 매트릭스

`now-cm-` 접두사는 생략했다. `A` = `api`, `I` = `implementation`, `C` = `compileOnly`. 프로젝트 의존만 표시했고 외부 라이브러리는 생략했다.

| 모듈명 | 책임 요약 | 주요 의존 모듈 | 주요 이슈 |
| --- | --- | --- | --- |
| `cmm` | DTO·상수·예외·트리·컨텍스트·유틸·**암호화**·**검증** | (없음, 루트 only) | **God Module.** 21개 모듈이 `api`로 의존. 암호화(`secure`)·검증(`validator`)을 자기 영역 밖 모듈과 중복 보유. 하드코딩 키 포함 |
| `data` | 검색 파라미터(`SearchParam`)·정보 DTO·데이터 추상화 | A: `cmm` | `repository`·`service`가 `api`로 재노출하는 전이 허브 |
| `data-jpa` | JPA 어댑터·Criteria 지원·Spring Data 저장소 | A: `data`, `repository` | `AbstractJPAAdapter` 694줄에 CRUD+검색+조인계획 집중 |
| `repository` | 저장소 **계약**(SPI) 3개 | A: `data` | 명명 규칙(`docs/architecture/module-structure.md`)상 `persistence`여야 함 |
| `service` | 서비스 **계약** + 추상 서비스 4개 | A: `data`, `repository` | 계약 모듈이 추상 구현·`@Transactional` 보유 |
| `restclient-service` | RestClient 저장소 구현 + **서버측 REST 컨트롤러** | A: `data`, `repository`, `service` | 클라이언트 모듈에 서버 컨트롤러(`controller/Abstract*RestController`)가 함께 위치 |
| `http-service` | HTTP 서비스 계약 + `web.cm.http.action.abst` | A: `cmm`, `event`, `action` | `action` 모듈과 **동일 책임의 병렬 추상화 2벌** |
| `action` | 액션 실행/등록 추상화 | A: `cmm` | `http-service`의 `action.abst`와 역할 중복 |
| `event` / `event-spring` | 이벤트 계약 / Spring 발행 구현 | (event) A: `event` | `event`는 `event-spring` 선행 조건 없음, `event-spring` 16줄 |
| `web` | 웹 서비스 계약·구현 | A: `crypto` | `web.cm.*`와 `web.mvc.cm.*` **패키지 루트 혼재** |
| `webmvc` | WebMvc 프레임워크(필터 6·액션 9·HTTP 서비스 14·어드바이스) | A: `service`, `web`, `http-service` | 45파일/4,030 LOC·**테스트 0**. 서비스 계약이 `HttpServletRequest`를 받음 |
| `webmvc-boot` | Boot 자동설정·프로퍼티·예외 처리 | A: `cache`, `webmvc` | `bootJar` 비활성 + `jar` 활성화의 이중 Packaging |
| `webmvc-security` | (빈 모듈) | A: `cmm`, `passwd`, `crypto`, `webmvc` | **Java 소스 0개.** `api` 4개 선언만 잔존 |
| `webmvc-upload` | 파일 업로드·다운로드 | A: `cmm`, `action` | 경로Traversal 방어 존재, 일반 첨부 확장자 allowlist 부재 |
| `crypto` | 암호화 계약·키·라이선스 | A: `cmm` | `AbstractBaseCryptoService` 899줄. `cmm.secure`와 기능 중복 |
| `crypto-bc` / `crypto-jasypt` | BouncyCastle / Jasypt 구현 | A: `cmm`, `crypto` | `cmm.secure`와 3중 암호화 스택 |
| `token` / `token-jwt` | 토큰 상수 / JWT 생성기 | A: `cmm`, `crypto`, `token` | `token`은 **소스 1개**인데 `api` 2개 선언, cmm·crypto 미사용 |
| `passwd` | 비밀번호 인코더 | A: `cmm`, `crypto` | `cmm.secure`와 부분 중복 |
| `security-cert-bc` | 인증서 처리 | A: `cmm`, `crypto` | 파일 1개, 테스트 0 |
| `cache` | Caffeine·단일-flight·분산 캐시 | A: `cmm`, caffeine | **`cmm` 미사용** — 불필요한 `api` 노출 |
| `validator` | 문자열·비밀번호 검증 규칙 15종 | A: `cmm` | **`cmm.validator`와 병존**, `cmm` 미사용 |
| `sns` | OAuth/OIDC 소셜 로그인 12종 | A: `cmm` | 패키지 오타 `com.nowone.com.sns.service.impl` |
| `graphql` | GraphQL 스키마·암호화 필터·예외 | A: `cmm`, `crypto` | — |
| `graphql-service` | GraphQL 서비스 계약 | A: `cmm`, `data`, `service` | `service`를 `api`로 노출 → `repository`→`data`→`cmm` 전이 |
| `graphql-controller` | GraphQL 진입점 | A: `cmm`, `data`, `graphql`, `graphql-service` | 4개 `api` 중 `cmm`·`data` 사용 확인 필요 |
| `client` | 외부 API 클라이언트 | A: `cmm`, `crypto-bc`, `token-jwt`, `web-http-client` | 4개 `api` 허브. `RequestParam` 445줄 |
| `web-http-client` | `java.net.http` 래퍼 | A: `slf4j-api` | **`api`로 slf4j 재노출** — 나머지 모듈은 `compileOnly` 사용 |
| `multi-tenant` | 스키마 기반 테넌트 커넥션 제공자 | A: `cmm` | 스키마 리셋 실패 시 풀 반환 → **[SAFE-02]** |
| `gen` | 도메인 소스·프로젝트 코드 생성기(템플릿 44종) | A: `cmm`, `data` | **`test`가 소스를 기록** → **[SAFE-01]** |
| `webui` | Thymeleaf·JS 정적 자원 + Closure 압축 | (없음) | 압축 산출물 8개를 **Git에 커밋** |

### 의존성 방향

화살표는 소비자 → 의존 대상이다. `now-cm` 내부 간선만 표시한다.

```text
webmvc-boot ──A──> webmvc, cache
webmvc-security ─A──> webmvc, cmm, passwd, crypto
webmvc-upload ─A──> action, cmm
webmvc ─────────A──> service, web, http-service
http-service ──A──> action, event, cmm
service ──────A──> repository, data
restclient-service A──> service, repository, data
graphql-controller A──> graphql-service, graphql, data, cmm
graphql-service ─A──> service, data, cmm
data-jpa ─────A──> repository, data
repository ───A──> data
action ──────A──> cmm
event-spring ─A──> event
web ─────────A──> crypto
client ──────A──> crypto-bc, token-jwt, web-http-client, cmm
token-jwt ───A──> token, crypto, cmm
crypto-bc ───A──> crypto, cmm
crypto-jasypt A──> crypto, cmm
security-cert-bc A──> crypto, cmm
passwd ──────A──> crypto, cmm
token ───────A──> crypto, cmm
gen ─────────A──> data, cmm
data ────────A──> cmm
cache, crypto, graphql, sns, validator, multi-tenant, http-service ──A──> cmm
```

- **최장 체인 (5간선):** `webmvc-boot → webmvc → service → repository → data → cmm`. `now-cm-webmvc`는 `api`로 `service`를 노출하므로(`now-cm/now-cm-webmvc/build.gradle:31`), **22개 하위 모듈**(`now-am`·`now-cms`·`now-corp`·`now-ct`·`now-flm`·`now-hr`·`now-login`·`now-share`·`now-sync`의 `*-webmvc`/`*-webmvc-server` 18개 + `now-inter` 3개 + `now-mvc-server` 1개)이 `now-cm-cmm`까지 전이로 도달한다.
- **God Module:** `now-cm-cmm`은 21개 모듈이 `api`로 직접 선언하고(`now-cm/*/build.gradle` — action:27, cache:29, client:28, crypto:28, crypto-bc:28, crypto-jasypt:29, data:28, gen:32, graphql:32, graphql-controller:28, graphql-service:26, http-service:28, multi-tenant:32, passwd:27, security-cert-bc:28, sns:28, token:28, token-jwt:28, validator:26, webmvc-security:39, webmvc-upload:30), `cmm`이 모든 체인의 말단이다. **빈도 자체가 문제는 아니고, `cmm` 안에 암호화·검증까지 들어 있어 경계가 넓어진 것이 문제다** (→ [ARCH-01]).
- **순환 참조:** `now-cm` 내부의 `project(':now-cm:...')` 비테스트 간선을 따라 순환은 발견되지 않았다. `now-cm-graphql-service → now-cm-service → now-cm-repository → now-cm-data → now-cm-cmm`도 단방향이다.
- **주의:** `now-cm-gen/project_template/**`와 `now-cm-gen/source/**`는 `settings.gradle`에 include되어 있지 않으며 자체 `settings.gradle`를 가진다(`now-cm/now-cm-gen/source/now-corp-mvc/settings.gradle`, `now-cm/now-cm-gen/project_template/now-project/settings.gradle`). 이 파일들의 `build.gradle`은 현재 빌드에 참여하지 않는 **예제·참조물**이다.

### 변경 핫스팟 및 동시 변경 모듈 분석

`git log -100 --no-merges`로 `now-cm/**` 경로가 변경된 커밋을 집계했다. 파일은 커밋당 한 번, 모듈 쌍은 같은 커밋에서 두 경로가 모두 변경된 경우 한 번 집계했다.

| 변경 집중 파일 | 커밋 수 |
| --- | ---: |
| `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/dist/js/nowjs.locales.min.js` | 12 |
| `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/dist/js/nowjs.infos.min.js` | 12 |
| `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/dist/js/nowjs.infos.min.js.map` | 12 |
| `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/dist/js/nowjs.locales.min.js.map` | 12 |
| `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/base/pagejs/cms/admin.cms.contenttaxon.js` | 9 |
| `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/base/pagejs/share/admin.share.config.js` | 8 |
| `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/dist/js/nowjs.ui.min.js(.map)` | 6 |
| `now-cm/now-cm-webui/.../webjars/nowjs/2.0.0/base/locales/cms_message_ko.js` | 5 |

| 동시 변경 모듈 쌍 | 동시 변경 |
| --- | ---: |
| `gen` ↔ `webui` | 3 |
| `graphql` ↔ `webui` | 2 |
| `gen` ↔ `graphql` | 2 |
| `cmm` ↔ `webui` | 2 |
| `data` ↔ `graphql` | 1 |
| `webmvc` ↔ `webui` | 1 |
| `action` ↔ `webui` | 1 |
| `graphql` ↔ `webmvc-boot` | 1 |

- **핵심 발견:** `now-cm-webui`가 `now-cm` 변경의 **37회 중 12회(32%)**를 차지하며, 상위 6개 핫스팟 파일은 **모두 압축 산출물(`dist/js/*.min.js`)** 이다. 즉 가장 자주 바뀌는 파일은 사람이 편집하는 소스가 아니라 **빌드 산출물**이다. `git ls-files`로 확인한 추적 산출물은 8개(`nowjs.base/infos/locales/ui.min.js` 및 대응 `.map`)다.
- `now-cm-webui`는 Java 소스가 0개인데 `settings.gradle:53`으로 include되고 `now-cm`에서 가장 큰 변경 표면을 가진다. 이 모듈은 **빌드 산출물 보관소**로 전락했다(→ [BUILD-04]).
- `gen ↔ webui` 동시 변경 3회는 코드 생성기가 생성한 GraphQL/HTML/JS 산출물이 `webui`에 반영되는 흐름이다. 즉 `now-cm-gen`의 생성 결과와 `now-cm-webui`의 산출물이 **Git에 함께 커밋**되어 두 저장소가 사실상 하나의 변경 단위를 이룬다(→ [TEST-02]).

---

## 3. 영역별 상세 진단 및 리팩토링 후보

### 3.1 Gradle 빌드 & 의존성 위생

### [BUILD-01] `now-cm-cmm`의 God Module화 — 공통 계층이 암호화·검증까지 흡수
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-cm/now-cm-cmm/build.gradle` (프로젝트 의존 0, 외부 라이브러리 5), `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/secure/StaticCryptoService.java:51`, `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/validator/CmValidator.java`, `now-cm/now-cm-crypto/build.gradle:28`, `now-cm/now-cm-validator/build.gradle:26`
- **현재 문제점:** `now-cm-cmm`은 `docs/manual/architecture.md`상 "DTO, Constants, Custom Exceptions, VO"를 담은 **무의존 순수 POJO 모듈**이어야 한다. 실제로는 Spring/JPA import는 0건으로 순수성은 지켜지지만, **`secure/StaticCryptoService`(579줄, AES-CBC/GCM 구현체)와 `validator/`(3개 클래스)가 들어 있다.** `now-cm-cmm`을 `api`로 의존하는 21개 모듈은 결과적으로 이 암호화·검증 구현까지 클래스패스에 받는다. 게다가 `now-cm-crypto`(48파일/5,948 LOC, `AbstractBaseCryptoService` 899줄)와 `now-cm-validator`(16파일, `com.nowone.cm.validate` 15개 규칙 클래스)라는 **별도 모듈이 이미 존재**한다. 즉 암호화는 `cmm.secure` ↔ `crypto.service` 두 벌, 검증은 `cmm.validator` ↔ `validate` 두 벌이 **중복**이며, `cmm`은 21개 모듈이 의존하는 최하위 허브이므로 중복이 전리에 퍼진다.
- **리팩토링 방향:**
  1. `com.nowone.cm.secure.*`(4파일) → `now-cm-crypto`의 `com.nowone.cm.crypto.service.impl` 하위로 이동. `StaticCryptoService`는 `AbstractCryptoService` 계층의 구현으로 재편해 `now-cm-crypto`의 계약(`CryptoService`)을 구현하게 한다.
  2. `com.nowone.cm.validator.*`(3파일) → `now-cm-validator`의 `com.nowone.cm.validate` 하위로 이동하고 `Validator`/`ValidParam` 계약과 합친다.
  3. `now-cm-cmm`은 `constant`, `context`, `dto`, `exception`, `tree`, `util`, `data.id`만 남긴다. 그 결과 `now-cm-cmm`의 의존자 21개 중 `now-cm-cache`·`now-cm-token`은 의존 자체가 사라진다(→ [BUILD-02]). `now-cm-validator`는 `com.nowone.cm.exception.CmException`을 쓰므로 `cmm` 의존을 유지한다(`now-cm/now-cm-validator/src/main/java/com/nowone/cm/validate/abst/AbstractValidator.java:12`).
- **기대 효과 & 주의사항:** `cmm`이 진짜 "무의존 POJO 모듈"이 되면 도메인 모듈이 `cmm`을 통해 암호화 구현을 받는 부작용이 사라진다. **주의:** `StaticCryptoService`는 `SecureString`(cmm)·`CmErrorCode`/`CmException`(cmm)에 의존하므로 이동 시 `cmm → crypto` 방향의 역전이 아니라 `crypto → cmm` 방향이 되어야 한다(현재 `crypto`가 `api cmm`이므로 순환 없음). `SecureString`이 암호화 타입을 참조하면 `cmm → crypto`가 생겨 **순환이 발생**하므로, `SecureString`의 암호화 의존을 인터페이스로 뒤집거나 `SecureString`을 `crypto`로 옮겨야 한다.

### [BUILD-02] 사용하지 않는 `api` 의존 3건 — 전이 노출의 원천 제거
- **심각도 / 난이도:** Medium / S
- **근거 위치:** `now-cm/now-cm-cache/build.gradle:29`, `now-cm/now-cm-token/build.gradle:28-29`, `now-cm/now-cm-webmvc-security/build.gradle:39-42`
- **현재 문제점:** `api`는 **소비자 컴파일 클래스패스와 전이 노출**에 모두 영향을 준다.
  - `now-cm-cache`는 `api project(':now-cm:now-cm-cmm')`를 선언하지만, 소스의 `com.nowone` import는 `com.nowone.cm.cache.*` 8개뿐이고 cmm 타입은 **하나도 쓰지 않는다**(`now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/abst/AbstractCaffeineCache.java` 등). cmm은 불필요한 전이 노출이다.
  - `now-cm-token`은 `api cmm` + `api crypto`를 선언하지만 소스가 1개(`com/nowone/cm/token/constant/`)이고 `com.nowone` import가 **0건**이다. 두 `api` 모두 미사용이다.
  - `now-cm-webmvc-security`는 `api`를 4개(cmm·passwd·crypto·webmvc) 선언하지만 **`src/main/java`에 Java 파일이 0개**다. 소스가 없는데 `api` 4개는 하위 모듈의 전이 노출을 그대로 통과시킨다.
  - 참고로 `now-cm-cache`·`now-cm-validator`·`now-cm-crypto` 외에는 `cmm` 사용이 확인된다.
- **리팩토링 방향:**
  ```groovy
  // now-cm/now-cm-cache/build.gradle
  dependencies {
      compileOnly "org.slf4j:slf4j-api:${slf4jVersion}"
      api "com.github.ben-manes.caffeine:caffeine:${caffeineVersion}"
      // api project(':now-cm:now-cm-cmm')  ← 제거 (소스에서 미사용)
  }
  ```
  `now-cm-token`은 `api` 2개를 제거하고, `now-cm-webmvc-security`는 **빈 모듈 자체를 `settings.gradle`에서 제외**하거나(→ [ARCH-04]) 실제 구현을 채운다. `now-cm-cmm`을 `implementation`으로 바꿔야 하는지 판단하려면 각 모듈의 **public API 시그니처에 cmm 타입이 노출되는지**를 추가로 확인해야 한다. 본 조사에서는 `now-cm-cache`·`now-cm-token`만 "미사용"이 확정되었다.
- **기대 효과 & 주의사항:** 즉시 컴파일 오류가 나면 그 모듈은 실제로 cmm 타입을 공개 API에 노출하고 있었다는 뜻이므로, 그 경우 `api`를 유지하고 "공개 API에 cmm이 드러나는 설계"를 별도 이슈로 다룬다. 제거 후에는 하위 도메인 모듈의 클래스패스에서 `now-cm-cmm`이 사라질 수 있어 **전이 의존 가정**을 깨는 변화다.

### [BUILD-03] 버전 카탈로그 부재 + 미사용 버전 변수 32개 + `buildSrc` 부재
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `gradle/libs.versions.toml` **없음** (확인), `build.gradle:125–269` (`ext{}` 105개 버전 변수), `build.gradle:32–53` (`allprojects`), `build.gradle:55–321` (`subprojects`), `build.gradle:144`·`:148` (`commonsIoVersion` 중복 정의), `buildSrc/`·`build-logic/` **둘 다 없음** (확인)
- **현재 문제점:**
  - **버전 카탈로그가 없다.** 모든 버전이 루트 `build.gradle`의 거대한 `ext{}` 블록에 문자열 변수로 흩어져 있어 IDE 자동완성·정적 검증·호환성 매트릭스 부여가 불가능하다. `now-cm`의 33개 모듈이 `${xxxVersion}` 문자열 보간으로 의존성을 선언한다.
  - **105개 버전 변수 중 32개가 어디에서도 참조되지 않는다:** `contextPropagationVersion`, `embeddedRedisVersion`, `graphqlBootVersion`, `graphqlJavaToolsVersion`, `guavaVersion`, `h2Version`, `hazelcastSpringVersion`, `jasyptSpringBootStarterVersion`, `javaOtpVersion`, `jaxbVersion`, `jtaVersion`, `lettuceVersion`, `lmaxDisruptorVersion`, `log4jdbcVersion`, `logbackVersion`, `magicJCrypto3Version`, `magicJCryptoVersion`, `mariadbJdbcVersion`, `myBatisPagehelperVersion`, `mysqlConnectorVersion`, `nimbusdsOauth2Version`, `opensaml2Version`, `oracleI18nVersion`, `oracleJdbcVersion`, `oshiVersion`, `rsocketVersion`, `servletApiVersion`, `shedlockSpringVersion`, `springBatchVersion`, `springDataR2dbcVersion`, `springSecurityVersion`, `zxingVersion`. (사용 확인 기준: 모든 `build.gradle`에서 `${name}` 또는 `$name` 형태 참조 검색. `languageVersion`은 `JavaLanguageVersion.of(25)` DSL로 쓰이므로 제외.)
  - **`commonsIoVersion`이 두 번 정의된다** (`build.gradle:144` = `'2.15.1'`, `build.gradle:148` = `'2.15.1'`). 값이 같아 지금은 무해하지만, 값이 갈리면 어느 쪽이 쓰이는지 모호해진다.
  - **버전 핀과 BOM 병존:** `build.gradle:128`의 `springVersion = '7.0.10'`은 `now-cm-webmvc:26-27`, `now-cm-webmvc-boot`, `now-cm-http-service:26`, `now-cm-multi-tenant:27`, `now-cm-service:31-32`, `now-cm-restclient-service:27`, `now-cm-event-spring:26` 등이 `implementation "org.springframework:spring-context:${springVersion}"` 형태로 직접 핀한다. Boot BOM(`build.gradle:314–318`)이 관리하는 Spring Framework 버전과 이 핀이 일치하는지는 **빌드 평가 없이 단정할 수 없다.** `hibernateVersion = '7.4.1.Final'`도 `now-cm-multi-tenant/build.gradle:26`에서 BOM을 우회해 직접 핀한다.
  - **`buildSrc`/`build-logic`이 없다.** 모든 공통 설정이 루트 `subprojects` 블록에 인라인으로 있다.
- **리팩토링 방향:**
  1. `gradle/libs.versions.toml`으로 이전. `now-cm`가 실제로 쓰는 버전만 이관하고 **미사용 32개는 이관하지 않는다.** `libs.versions.toml`의 `plugin`/`library` 섹션은 IDE가 자동 검증한다.
  2. `ext{}` 105개 블록을 **점진적으로** 카탈로그로 대체한다. 한 번에 옮기면 33개 모듈 × 전 도메인의 빌드 스크립트가 동시에 바뀌므로 위험하다. 1단계에서는 `ext`를 유지하되 미사용 32개를 **삭제**하는 것만 한다(→ [BUILD-01]과 함께 Phase 1).
  3. `buildSrc`를 도입해 33개 모듈의 중복 빌드 로직을 컨벤션 플러그인으로 이동한다(→ [BUILD-04]).
- **기대 효과 & 주의사항:** 카탈로그 이전은 `build.gradle` 33개 + 도메인 전체의 대량 변경이라 **Phase 3**에 배치해야 한다. 미사용 변수 32개 삭제는 참조가 없음을 확인했으므로 **Phase 1**에서 안전하다. `springVersion` 핀을 BOM에 맡기면 런타임에 실제로 로드되는 Spring Framework 버전이 바뀔 수 있으므로, BOM이 관리하는 정확한 버전을 **빌드 평가(`dependencies` 보고서)** 로 확인한 뒤에만 전환한다.

### [BUILD-04] 33개 모듈에 중복된 `jar{}`·`publishing{}` 블록 — 컨벤션 플러그인 부재
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-cm/*/build.gradle` 33개 전부, 예: `now-cm/now-cm-action/build.gradle:7–25`, `now-cm/now-cm-cmm/build.gradle:7–24`, `now-cm/now-cm-webui/build.gradle:9–26`
- **현재 문제점:** **33개 모듈 100%가** 아래 두 블록을 그대로 복사하고 있다.
  ```groovy
  jar { archiveBaseName = artifactId; version = version }
  publishing { publications { mavenJava(MavenPublication) {
      groupId = group; artifactId = project.artifactId; version = project.version
      from components.java } } }
  ```
  정규화해 비교하면 **30개 파일이 완전히 동일한 `publishing` 블록**을 갖고, 나머지 3개(`now-cm-repository`, `now-cm-restclient-service`, `now-cm-service`)는 `repositories { mavenLocal() }`가 추가될 뿐 본문은 동일하다. `now-cm-gen`의 템플릿·예제 파일까지 합치면 저장소 전체에서 47개가 같은 블록이다. `artifactId`는 `ext{ artifactId = '...' }`로 모듈마다 다시 선언되어 `jar`·`publishing` 양쪽에서 참조된다. 이 반복은 아티팩트 좌표(그룹·아티팩트명) 변경 시 **33개 파일 동시 수정**을 강요하고, `now-cm-webmvc-boot`처럼 `bootJar { enabled = false }` + `jar { enabled = true }`를 별도로 켜야 하는 예외도 각자 처리한다(`now-cm/now-cm-webmvc-boot/build.gradle:17–26`).
- **리팩토링 방향:** `buildSrc/src/main/groovy/now-conventions.gradle`에 공통 로직을 두고 각 모듈 `build.gradle`를 5줄로 축소한다.
  ```groovy
  // buildSrc/src/main/groovy/now-library.gradle
  plugins { id 'java-library'; id 'maven-publish'; id 'io.spring.dependency-management' }
  group = 'com.nowone'; version = '1.0.0-SNAPSHOT'
  jar { archiveBaseName = project.name; version = version }
  publishing { publications { mavenJava(MavenPublication) { from components.java } } }
  ```
  ```groovy
  // now-cm/now-cm-action/build.gradle (이후)
  plugins { id 'now-library' }
  dependencies { api project(':now-cm:now-cm-cmm') }
  ```
  `jar { archiveBaseName = artifactId }` → `archiveBaseName = project.name`으로 바꿀 수 있는지는 **아티팩트 ID가 모듈 경로와 일치하는지**를 전수 확인해야 한다. 현재 `now-cm-webmvc-boot`는 `artifactId = 'now-cm-webmvc-boot'`로 프로젝트 이름과 같고, 전 모듈이 `now-cm-<name>` 형식이므로 대체 가능할 가능성이 높지만 **`now-cm-gen`의 `ext.bdsDataVersion`처럼 모듈별 추가 `ext`가 있을 수 있어** 개별 확인이 필요하다.
- **기대 효과 & 주의사항:** 33개 파일 × ~20줄 = 660줄이 사라진다. **주의:** `publishing`의 `groupId`/`artifactId`/`version`이 현재는 `project.artifactId`(=`ext.artifactId`)를 참조하므로, 컨벤션으로 바꾸면 `project.name` 기반이 되어 **Nexus에 게시되는 좌표가 바뀔 수 있다.** 배포 파이프라인(`build.gradle:274–292`의 `nowoneNexus` 저장소)과 `version` 관리(`allprojects`의 `1.0.0-SNAPSHOT`)를 함께 확인한 뒤 진행한다.

### [BUILD-05] `now-cm-web-http-client`가 `slf4j-api`를 `api`로 재노출 — 전이 의존성 오염
- **심각도 / 난이도:** Low / S
- **근거 위치:** `now-cm/now-cm-web-http-client/build.gradle:25` (`api "org.slf4j:slf4j-api:${slf4jVersion}"`), 대조: `now-cm/now-cm-cache/build.gradle:26`, `now-cm/now-cm-crypto/build.gradle:26`, `now-cm/now-cm-token/build.gradle:26` 등 **나머지 모든 모듈은 `compileOnly`**
- **현재 문제점:** 루트 `subprojects`가 이미 `compileOnly "org.slf4j:slf4j-api:${slf4jVersion}"`를 전 모듈에 주입한다(`build.gradle:299`). `now-cm-web-http-client`만 `api`로 다시 선언해, 이 모듈을 소비하는 `now-cm-client`(→ `now-cm-crypto-bc`의 test) 경로에 slf4j가 **컴파일 클래스패스로 강제 노출**된다. 혼재의 근원은 "로깅 API는 항상 제공되어야 한다"는 잘못된 관례다. 슬프4지는 구현 세부사항이지 API 계약이 아니다.
- **리팩토링 방향:** `api "org.slf4j:slf4j-api:${slf4jVersion}"` → `compileOnly "org.slf4j:slf4j-api:${slf4jVersion}"`로 변경하고, `implementation`은 `subprojects` 공통 주입에 맡긴다. SLF4J 바인딩은 런타임에 `spring-boot-starter-logging`이 제공하므로 런타임에는 영향이 없다.
- **기대 효과 & 주의사항:** 트랜지티브 클래스패스에서 slf4j가 빠져, 라이브러리 소비자가 "로깅 구현이 없다"는 컴파일 오류를 만날 수 있다. 그러나 이 저장소의 소비자는 모두 Spring Boot 서버 모듈이므로 현실적으로 해당하지 않는다. **검증:** 변경 후 `./gradlew :now-cm:now-cm-client:build :now-cm:now-cm-crypto-bc:build`로 컴파일을 확인한다.

### [BUILD-06] `now-cm-webui` 압축 산출물이 Git에 커밋되고, `.map` 출력이 Gradle에 선언되지 않음
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-cm/now-cm-webui/build.gradle:72–107`(ProcessBuilder 실행), `:117–132`(`minifyJsBase`의 inputs/outputs), `:84–87`(`--create_source_map`), `:247–264`(`processResources`/`sourcesJar` 의존), 추적 산출물: `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/dist/js/nowjs.{base,infos,locales,ui}.min.js` 및 `.map` 8개
- **현재 문제점:**
  1. **빌드 산출물 8개가 Git에 추적된다.** `git ls-files`로 확인했다. 이 파일들은 `now-cm`에서 가장 자주 변경되는 파일이다(각 12커밋, §2). 사람이 편집하는 소스가 아니라 **압축 결과물**이 저장소의 가장 뜨거운 파일이 된 상태다. 압축 결과는 `base/**/*.js` 원본에서 결정적으로 파생되므로 저장소에 함께 두는 것은 중복이며, `.map`은 원본을 그대로 노출하므로 **소스맵 공개**가 된다.
  2. **Gradle up-to-date 판정이 불완전하다.** `minifyJsBase`는 `inputs.files(allJsFiles)`와 `outputs.file(outputJs)`만 선언하지만(`:117–132`), Closure Compiler는 동시에 `.map`을 만든다(`:84–87`). `.map`은 `outputs`에 없어 **변경 감지 대상이 아니다.** 결과적으로 `.min.js`는 최신이고 `.map`은 과거인 상태가 유지될 수 있다. 또 `minifyJsInfos`·`minifyJsUI`는 `fileTree`를 `inputs`로 선언하면서 `exclude` 목록을 중복 하드코딩하고 있어(`:196–211`, `:224–239`), 원본 파일이 추가되면 `fileTree` 재평가로만 감지된다.
  3. **Gradle 네이티브가 아닌 수동 프로세스 실행.** `ProcessBuilder`로 `java`를 직접 띄워(`:96–105`) Gradle의 worker 격리·캐싱·진단 기능을 모두 우회한다. 실패 시에도 `GradleException`만 던진다(`:106–108`).
- **리팩토링 방향:**
  1. **Phase 1:** `.map`을 `outputs`에 추가해 up-to-date 판정을 바로잡는다.
     ```groovy
     outputs.file(outputJs)
     outputs.file("${outputJs}.map")   // ← 추가
     ```
  2. **Phase 2:** 산출물을 `.gitignore`로 옮기고 빌드 시 생성한다. 단, `docs/architecture/webui.md`가 번들 참조를 요구한다면 **개발 편의상 배포 산출물 위치만 별도 보관**하는 절차를 함께 정의한다. `.map`은 배포 대상에서 제외(프로덕션 sourcemap 비노출).
  3. **Phase 3:** Closure 실행을 Gradle `Exec`-기반 태스크 또는 `com.github.node-gradle` 계열로 옮기고, `javaexec`/`Exec`의 표준 입력출력 캡처와 실패 진단을 활용한다.
- **기대 효과 & 주의사항:** Git 히스토리에서 대형 바이너리 유사 산출물이 제거되어 리포지토리가 가벼워지고 리뷰 diff가 읽기 쉬워진다. **주의:** `.map` 제거는 운영 장애 진단 절차에 영향을 준다. 배포 산출물에서 `.map`을 빼는 것과 저장소에서 `.map`을 빼는 것은 별개 결정이다.

### [BUILD-07] 명명 규칙(`module-structure.md`)과 `now-cm` 실제 구조의 불일치
- **심각도 / 난이도:** Medium / L
- **근거 위치:** `docs/architecture/module-structure.md:1`의 표(허용 모듈명: `cmm`/`service`/`persistence`/`persistence-jpa`/`persistence-rest`/`graphql-service`/`webmvc`/`webserver` …), 실제: `now-cm/now-cm-repository/build.gradle`, `now-cm/now-cm-data/build.gradle`, `now-cm/now-cm-data-jpa/build.gradle`, `now-cm/now-cm-restclient-service/build.gradle`, `now-cm/now-cm-webmvc-boot/build.gradle`
- **현재 문제점:** 문서는 `now-{domain}-[모듈명]` 규칙과 14개 허용 모듈명을 명시한다. `now-cm`의 실제 이름은 **`repository`(=`persistence`), `data`(=`persistence`), `data-jpa`(=`persistence-jpa`), `restclient-service`(=`persistence-rest`), `webmvc-boot`(=`webserver`)** 로 대응된다. 특히 `now-cm-data`와 `now-cm-data-jpa`는 도메인 모듈들이 **`persistence` / `persistence-jpa`로 부르는 것과 다른 이름**이라, `docs/manual/persistence-jpa-guide.md`를 따라 도메인 모듈을 만들 때 어느 이름을 쓸지 매번 판단이 필요하고, `now-cm-repository`의 `CmRepository`/`CmTreeRepository`/`CmSolidCacheRepository` 계약과 `now-cm-data`의 `SearchParam`이 **이름과 역할이 엇갈린다**(repository는 SPI 계약, data는 검색 파라미터 + 데이터 추상화).
- **리팩토링 방향:** 두 갈래를 먼저 결정한다. (A) **문서를 현 구조에 맞춘다** — `now-cm`은 공통 라이브러리이므로 도메인 규칙의 예외로 `module-structure.md`에 §을 신설해 `data`/`data-jpa`/`repository`/`restclient-service`/`webmvc-boot`를 명시한다. (B) **구조를 문서에 맞춘다** — 이름 변경은 33개 모듈 + `now-cm-webmvc` 소비 22개 모듈의 `project(...)` 경로까지 바뀌는 대규모 변경이다.
- **기대 효과 & 주의사항:** (A)는 **문서 1개 수정으로 끝나고 리스크가 거의 없다.** 신규 도메인 모듈을 만드는 사람이 "이름을 어떻게 지을까"를 매번 추측하지 않게 하는 것이 목적이다. (B)는 인위적으로 막다른 길을 만든다 — `now-cm-data`의 실제 책임은 "검색 파라미터 + 저장소 무관 데이터 모델"이므로 `persistence`라는 이름은 **오해를 유발**한다. (A)를 권장한다.

---

### 3.2 모듈 경계 및 아키텍처 응집도

### [ARCH-01] `now-cm` 내부에 **두 벌의 암호화 스택**과 **두 벌의 검증 스택**이 공존
- **심각도 / 난이도:** High / L
- **근거 위치:**
  - 암호화: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/secure/{StaticCryptoService,SecureString,TransferCrypto}.java` + `secure/impl/DefaultTransferCrypto.java` ↔ `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/abst/{AbstractCryptoService,AbstractBaseCryptoService}.java`(899줄) + `now-cm-crypto-bc` + `now-cm-crypto-jasypt`
  - 검증: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/validator/{CmValidator,ValidTarget}.java` + `validator/impl/CmCompositeValidator.java` ↔ `now-cm/now-cm-validator/src/main/java/com/nowone/cm/validate/{Validator,ValidParam}.java` + `abst/AbstractValidator` + `impl/` 13개 규칙 클래스
  - 패키지: `com.nowone.cm.secure` vs `com.nowone.cm.crypto` / `com.nowone.cm.validator` vs `com.nowone.cm.validate` — **둘 다 한 글자 차이로 혼동된다.**
- **현재 문제점:** `cmm`은 "DTO/Constant/Exception/VO" 모듈이어야 하는데(→ [BUILD-07]) 암호화와 검증이라는 **횡단 관심사**를 품고 있다. 그 결과 (1) `cmm`을 `api`로 의존하는 21개 모듈이 암호화 구현까지 받는다, (2) `cmm.secure.StaticCryptoService`(579줄, 독립 AES 구현)와 `crypto.service.abst.AbstractBaseCryptoService`(899줄, 새 크립토 스택)가 **같은 일을 두 가지 방식으로** 한다, (3) `cmm.validator.CmValidator`와 `validate.Validator`가 **이름 한 글자 차이**로 공존해 호출자가 잘못 고르기 쉽다.
- **리팩토링 방향:** 검증 스택은 상대적으로 단순하다. `com.nowone.cm.validator.*` 3개 파일을 `now-cm-validator`로 옮겨 `Validator`/`ValidParam` 계약 아래에 통합하고 `cmm`에서 제거한다. 암호화 스택은 중복이 더 깊다. **`cmm.secure`를 `now-cm-crypto` 안으로 이관**하고, `StaticCryptoService`는 `CryptoService` 계약의 구현으로 재편한다. 이때 [SAFE-03]의 하드코딩 키·KDF 결함도 함께 고쳐야 한다(→ [SAFE-03]).
- **기대 효과 & 주의사항:** `cmm`이 문서화된 역할로 돌아가 `now-cm-cmm`을 의존하는 모든 모듈의 클래스패스가 정리된다. **주의:** `SecureString`이 암호화 타입을 참조하면 `cmm → crypto` 역전이 생겨 **모듈 순환**이 발생한다(→ [BUILD-01] 주의사항). `TransferCrypto`/`DefaultTransferCrypto`의 소비자를 먼저 조사해야 한다.

### [ARCH-02] `now-cm`이 **세 개의 패키지 루트**(`cm` / `web.cm` / `web.mvc.cm`)를 동시에 사용
- **심각도 / 난이도:** Medium / L
- **근거 위치:**
  - `com.nowone.cm.*`: `cmm`(9개 하위 패키지), `crypto`, `cache`, `action`, `data`, `sns`, `token`, `validate`, `multi-tenant`, `graphql`, `client`, `web.http.client`, `event`, `persistence`, `service`
  - `com.nowone.web.cm.*`: `now-cm/now-cm-web/src/main/java/com/nowone/web/cm/{http,service,service/abst,service/impl}`
  - `com.nowone.web.mvc.cm.*`: `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/{advice,ctx,filter,http,service,util}` + `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config` + `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload`
  - `com.nowone.web.cm.http.action.abst`: `now-cm/now-cm-http-service/src/main/java/com/nowone/web/cm/http/action/abst`
- **현재 문제점:** "cm(공통 모듈)"이라는 하나의 개념이 **세 개의 루트 패키지**로 나뉘어 있다. 동일 JVM에 `com.nowone.cm.service`와 `com.nowone.web.cm.service`와 `com.nowone.web.mvc.cm.service`가 **모두 존재**한다. `now-cm-service`의 `com.nowone.cm.service`, `now-cm-web`의 `com.nowone.web.cm.service`, `now-cm-webmvc`의 `com.nowone.web.mvc.cm.service` — 이름만 보면 무엇의 서비스인지 구분되지 않는다. 이 때문에 `now-cm-webmvc`가 `api`로 `now-cm-web`(`web.cm.service`)과 `now-cm-http-service`(`web.cm.http.action.abst`)를 **동시에** 끌어들이면서, `now-cm-action`(`com.nowone.cm.action.abst`)까지 세 벌의 "액션" 추상화가 공존한다.
- **리팩토링 방향:** `now-cm`의 패키지를 `com.nowone.cm.*` 하나로 통일한다. (1) `now-cm-web`의 `com.nowone.web.cm.*` → `com.nowone.cm.web.*`, (2) `now-cm-http-service`의 `com.nowone.web.cm.http.action.abst` → `com.nowone.cm.http.action.abst` **또는** `now-cm-action`으로 통합, (3) `now-cm-webmvc`·`now-cm-webmvc-boot`·`now-cm-webmvc-upload`의 `com.nowone.web.mvc.cm.*` → `com.nowone.cm.webmvc.*`. 단, `com.nowone.web.mvc.spring.config`(`now-cm-webmvc-boot`)는 Boot 자동설정 네이밍 규칙상 그대로 두는 편이 Spring Boot 4의 `@AutoConfiguration` 패키지 관례와 맞는다.
- **기대 효과 & 주의사항:** 패키지 이동만으로 논리 구조는 바뀌지 않지만 **IDE 탐색·grep·리팩토링·리뷰 비용**이 크게 줄어든다. **주의:** 이 작업은 공개 패키지명이 바뀌므로 **외부 소비자(다른 저장소)에 게시된 JAR와의 바이너리 호환성이 깨진다.** `now-cm`은 `publishing`으로 Nexus에 게시되므로(`build.gradle:274–292`) **major 버전 bump**이 필요하다. `now-cm-webmvc`의 `api` 의존으로 인해 **22개 하위 모듈**이 함께 recompile된다.

### [ARCH-03] `now-cm-webmvc`의 **서비스 계약이 `HttpServletRequest`를 받는다** — 계층 경계 침범
- **심각도 / 난이도:** High / L
- **근거 위치:** `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/service/HttpParamService.java:17–183`, `.../http/service/TemplateHttpService.java:18–32`, `.../http/service/abst/AbstractTemplateHttpService.java:183–184,366–427`, `.../http/service/abst/AbstractHttpParamService.java`(301줄)
- **현재 문제점:** `now-cm-webmvc`는 45파일/4,030 LOC으로 `now-cm`에서 세 번째로 큰 모듈이고, **22개 하위 모듈이 `implementation`으로 의존**한다. 그런데 그 안의 `HttpParamService` 인터페이스는 **다수 메서드에서 `HttpServletRequest`를 인자로 받고**, `TemplateHttpService`는 `HttpServletRequest`/`HttpServletResponse`/`Model`을 다룬다. 구현 추상 클래스 `AbstractTemplateHttpService`는 **HTTP 상태 코드 설정과 HTTP 흐름 제어까지** 담당한다(`:366–427`). 즉 "service"라는 이름의 계층이 **웹 어댑터와 HTTP 프로토콜 처리를 겸하고** 있다. 이 구조는 `now-cm-webmvc`가 `api project(':now-cm:now-cm-service')`(`:31`)와 `api project(':now-cm:now-cm-http-service')`(`:33`)를 통해 **서로 다른 두 서비스 계층을 한 모듈에 끌어들인** 결과다. 그 결과 실무 서비스 계약(`com.nowone.cm.service.*`)과 HTTP 서비스 계약(`com.nowone.web.mvc.cm.http.service.*`)이 같은 모듈에 나란히 있다.
- **리팩토링 방향:**
  1. `HttpParamService`·`TemplateHttpService`의 시그니처에서 `HttpServletRequest`/`HttpServletResponse`/`Model`을 제거하고, **바인딩된 값 객체**(`HttpParamData` 등)나 `Map<String,Object>`로 교체한다. 컨트롤러 추상 클래스(`com.nowone.web.cm.controller.abst.AbstractHttpActionController` 등)가 바인딩을 담당한다.
  2. 모듈을 `now-cm-webmvc`(프레임워크·필터·어드바이스)과 `now-cm-http-service`(HTTP 서비스 계약) 두 축으로 정리한다. 이미 `now-cm-http-service`가 존재하므로 **그쪽으로 계약·구현을 이관**하는 것이 자연스럽다.
  3. `now-cm-webmvc`의 `api project(':now-cm:now-cm-service')`(`:31`)는 `implementation`으로 낮춘다(전 선행 용출 해제).
- **기대 효과 & 주의사항:** 서비스 계층이 순수해져 **단위 테스트가 가능해진다**(현재 `now-cm-webmvc`는 테스트 0개, → [TEST-01]). **주의:** `HttpServletRequest` 제거는 **시그니처 변경 = 바이너리 비호환**이다. 도메인 모듈 17개 + `now-inter` 3개 + `now-mvc-server` 1개가 영향을 받으므로, Phase 3 과제로 배치하고 **이전·동시 제공(overload 유지 후 deprecate)** 전략을 쓴다.

### [ARCH-04] 소스가 없는 모듈 2개가 `settings.gradle`에 include되어 전이 노출을 통과시킨다
- **심각도 / 난이도:** Medium / S
- **근거 위치:** `settings.gradle:51`(`:now-cm:now-cm-webmvc-security`), `settings.gradle:53`(`:now-cm:now-cm-webui`), `now-cm/now-cm-webmvc-security/build.gradle:36–42`, `now-cm/now-cm-webui/build.gradle`
- **현재 문제점:**
  - `now-cm-webmvc-security`는 `api` 4개(cmm·passwd·crypto·webmvc)와 Boot starter 2개를 선언하지만 **`src/main/java`에 Java 파일이 0개**다. `now-mvc-server/now-admin-mvc-server/build.gradle`가 `implementation project(':now-cm:now-cm-webmvc-security')`로 참조하고 있어, 관리자 서버가 **아무것도 제공하지 않는 모듈**에 의존한다. 또한 이 모듈의 `api` 4개는 `now-cm-cmm`·`now-cm-passwd`·`now-cm-crypto`를 **관리자 서버에 전이 노출**시킨다.
  - `now-cm-webui`도 Java 소스 0개지만 리소스(Thymeleaf 템플릿, JS/CSS, webjars)를 제공하므로 **의도된 모드**다. 다만 `build.gradle`에 `sourceSets` 재정의(`:9–15`)가 있어 루트 `subprojects`의 기본 설정을 부분 덮어쓴다.
- **리팩토링 방향:**
  1. `now-cm-webmvc-security`는 **두 갈래로 정리**한다. (a) 실제 보안 설정 구현을 채운다 — Spring Security 7 필터 체인·`PasswordEncoder` 빈 등록·인증 실패 처리. 이 모듈은 `now-inter/security-impl`(`api project(':now-cm:now-cm-service')`)과 역할이 겹치는 것으로 보이며, **`now-inter/security-impl`과의 중복을 먼저 정리**해야 한다. (b) 구현이 다른 곳으로 갔다면 **모듈을 삭제**하고 `settings.gradle:51`과 `now-admin-mvc-server`의 참조를 제거한다.
  2. `now-cm-webui`는 유지하되 `sourceSets` 재정의가 실제로 필요한지(리소스 기본값이 이미 `src/main/resources`) 확인 후 제거한다.
- **기대 효과 & 주의사항:** 참조 제거는 `now-mvc-server/now-admin-mvc-server`의 컴파일에 영향이 준다. **`now-mvc-server`는 최종 조립 지점이므로 변경 시 전체 서버 기동 검증이 필요하다**(`./gradlew :now-mvc-server:now-admin-mvc-server:build` + 기동 확인).

### [ARCH-05] `now-cm-restclient-service`에 **서버 측 REST 컨트롤러**가 들어 있다
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/controller/{AbstractRestController,AbstractRepositoryRestController,AbstractSolidCacheRepositoryRestController,AbstractTreeRepositoryRestController,AbstractCmRestController}.java`, `now-cm/now-cm-restclient-service/build.gradle:29–31`
- **현재 문제점:** 모듈 이름과 의도는 **클라이언트**(다른 서비스의 REST API를 호출) 쪽이다. 그런데 `controller/` 패키지 5개 클래스는 **서버가 제공하는 REST 엔드포인트 추상화**다(`AbstractRepositoryRestController` 등). 동시에 이 모듈은 `api project(':now-cm:now-cm-repository')`(`:30`)에 의존하는데, `now-cm-repository`는 **저장소 계약(SPI)** 모듈이다. 즉 **HTTP 클라이언트가 영속성 저장소 계약을 의존**해, 아키텍처 문서의 "관심사 분리(SoC)"(`docs/manual/architecture.md`의 도메인 계층 규칙)와 어긋난다. `now-cm-restclient-service`는 `now-cm` 내부에서 **어떤 모듈도 의존하지 않는 고립 모드**이며(§2 그래프에서 진입 간선 없음), `now-msa` 전체에서도 소비자가 없다.
- **리팩토링 방향:**
  1. `controller/` 5개 클래스를 **서버 측 모듈**(`now-cm-webmvc` 또는 `now-cm-http-service`)로 이동한다. `AbstractRestController`는 HTTP 응답 모델에, `AbstractRepositoryRestController`는 저장소 계약에 의존하므로 각각 분리 대상이 다르다.
  2. `api project(':now-cm:now-cm-repository')`(`:30`)를 제거하고, 클라이언트 계층이 영속성 계약을 몰라야 한다. `AbstractRestRepository`가 저장소 계약을 **구현**하는 구조라면, 그 구현체도 서버 측으로 옮긴다.
  3. 이동 후 `now-cm-restclient-service`는 HTTP 클라이언트 전용으로 좁히고, 소비자가 없다면 `settings.gradle`에서 제외할지 검토한다.
- **기대 효과 & 주의사항:** `now-msa` 내 소비자가 0개이므로 **영향 범위는 사실상 제한적**이며, 리팩토링 비용 대비 효과가 좋다. **주의:** 이 저장소 외부에 게시된 `now-cm-restclient-service`를 사용하는 소비자가 있을 수 있으므로, `publishing` 대상이므로 major 버전 bump 후 이관한다.

### [ARCH-06] `now-cm-sns`의 패키지 오타 `com.nowone.com.sns.service.impl`
- **심각도 / 난이도:** Low / S
- **근거 위치:** `now-cm/now-cm-sns/src/main/java/com/nowone/com/sns/service/impl/{AppleOIDCSnsAuthService,FacebookOauthSnsAuthService,GithubOauthSnsAuthService,GoogleOauthSnsAuthService,GoogleOIDCSnsAuthService,KakaoOauthSnsAuthService,KakaoOIDCSnsAuthService,LinkedInOauthSnsAuthService,MsOIDCSnsAuthService,NaverOauthSnsAuthService}.java` (10개 파일)
- **현재 문제점:** 같은 모듈의 다른 7개 클래스는 `com.nowone.cm.sns.service.*`에 있는데, **구현 10개만 `com.nowone.com.sns.service.impl`**(=`com` 오타)에 있다. `now-cm`의 다른 모든 패키지는 `com.nowone.cm.*` 또는 `com.nowone.web.*`이므로 `com.nowone.com`은 **오타임이 확실하다.** 또한 이 10개 구현은 `com.nowone.cm.sns.service.abst.AbstractOauthSnsAuthService`·`AbstractOIDCSnsAuthService`를 상속하므로, 추상 클래스가 있는 패키지와 구현 패키지가 **한 글자만 달라** IDE 자동완성에서 바로 구분되지 않는다.
- **리팩토링 방향:** `com.nowone.com.sns.service.impl` → `com.nowone.cm.sns.service.impl`로 10개 파일의 `package` 선언과 디렉터리 경로를 이동한다. `SnsServiceFactory`(`com.nowone.cm.sns.service`)가 이 구현들을 리플렉션 또는 직접 참조한다면 함께 갱신한다.
- **기대 효과 & 주의사항:** 공개 패키지명이 바뀌므로 **바이너리 비호환**이다. 다만 `now-cm-sns`를 의존하는 모듈이 `now-msa` 내부에 없고(`settings.gradle` 전체 grep 결과 외부 소비 없음), 게시 대상이므로 major bump 후 이관한다. **주의:** `SnsServiceFactory`가 리플렉션으로 클래스명을 문자열로 조립한다면(`Class.forName`) 컴파일은 통과해도 런타임에 깨진다. **반드시** 리플렉션 사용처를 먼저 grep 한다.

---

### 3.3 코드 품질, 동시성 및 보안/안정성 리스크

### [SAFE-01] `now-cm-gen`의 `test` 태스크가 저장소 밖 소스를 생성한다
- **심각도 / 난이도:** Critical / S
- **근거 위치:**
  - `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/AbstractSourceGenTest.java:8–10` — `getBasePath()`가 **`/Users/nowone/nowworks`**(macOS 절대경로)를 반환하고 `:23–25`에서 `savePath = "now-msa"`를 결합한다.
  - `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/share/mvc/ShareConfigGenTest.java:38–167` — `@Test` 25개가 `genDTO()`·`genJPAEntity()`·`genService()` … 를 호출한다. 동일 구조가 `am`·`cms`·`corp`·`ct`·`flm`·`hr`·`login`·`share`·`sync` **9개 도메인에 걸쳐 60개 이상** 존재한다(`now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/**`).
  - `now-cm/now-cm-gen/src/main/java/com/nowone/cm/gen/source/SourceGenerateService.java:66–77` — `generate(String)`이 `sourceInfo.save(result, path, fileName)`을 호출한다.
  - `now-cm/now-cm-gen/src/main/java/com/nowone/cm/gen/source/SourceInfo.java:251–260` — `getPath()`가 `basePath + path`로 경로를 만든다.
  - `now-cm/now-cm-gen/src/main/resources/template/` — 44개 템플릿(`dto.txt`, `jpa_entity.txt`, `service.txt`, `sql.txt`, `graphql.txt`, `html_grid_page.txt` 등).
  - **위반:** `AGENTS.md` §5 "일반 빌드·테스트 명령이 소스 생성 실행을 허용하는 것은 아니다", `docs/manual/source-generation-workflow.md`.
- **현재 문제점:**
  1. **`now-cm-gen`은 `now-cm`에서 test LOC이 가장 큰 모듈이다** (8,777 LOC / 83 파일, `now-cm` 전체 test 14,168 LOC의 **62%**). 그런데 이 파일들은 **단위 테스트가 아니다.** `assert`/`assertThat`이 0개이고, `@Test`가 붙은 **코드 생성기 실행 스크립트**다. 이 때문에 "now-cm은 테스트가 잘 되어 있다"는 인상이 잘못 형성된다. 실제 assertion 기반 테스트는 `now-cm-cache`(6)·`now-cm-crypto-bc`(9)·`now-cm-cmm`(9)·`now-cm-data`(4) 등에만 있다.
  2. **`./gradlew :now-cm:now-cm-gen:test`가 디스크에 파일을 쓴다.** `getBasePath()`가 반환하는 `/Users/nowone/nowworks`는 **macOS 절대경로**이고, 이 저장소는 Windows(`C:\dev\works\now-msa`)에서 개발된다. `new File("/Users/nowone/nowworks/now-msa/...")`는 Windows에서 **현재 드라이브 루트** `C:\Users\nowone\nowworks\now-msa\...`로 해석된다. 즉 Windows 개발자-PC의 `C:\Users\nowone\` 아래에 생성 산출물이 조용히 쏟아진다.
  3. **성공/실패 판정이 불가능하다.** `SourceGenerateService.generate`는 `System.out.println(result)`로 생성물을 표준출력에 찍기만 하고(`:74–76`), 검증 assertion이 없다. 따라서 `test` 태스크가 **성공하면 "모든 테스트 통과"로 보고되지만 실제로는 파일 기록 작업이 수행된 것**이다. 반대로 어떤 생성이 실패해도 assertion이 없으므로 CI는 녹색이다.
  4. **`getBasePath()`가 하드코딩되어 있어 재현성이 없다.** `// return "D:/now_works";`가 주석 처리되어 있다(`AbstractSourceGenTest.java:7–9`). developer's 로컬 경로에 의존하는 테스트는 어떤 CI에서도 의미 있는 검증이 되지 못한다.
- **리팩토링 방향:**
  1. **Phase 1 (즉시):** `now-cm-gen`의 `test` 태스크를 **비활성화**하고, 생성 실행을 **명시적 태스크로 분리**한다.
     ```groovy
     // now-cm/now-cm-gen/build.gradle
     tasks.named('test') { enabled = false }   // 생성기가 포함된 실행형 테스트
     tasks.register('genAll', JavaExec) { ... }  // 명시 호출 전용
     ```
     또는 `now-cm-gen/src/test/java/**`의 `@Test` 어노테이션을 제거하고 `src/testFixtures` 또는 `src/gen` 소셋으로 옮긴다. 그러면 `test` 태스크는 **순수하게 assertion 테스트만** 실행하고, 소스 생성은 `./gradlew :now-cm:now-cm-gen:genAll`로만 실행된다.
  2. **Phase 1:** `getBasePath()`를 시스템 속성/환경변수/Gradle 속성으로 주입받도록 바꾸고, **기본값을 저장소 루트의 `build/` 아래**(`build/gen-out/`)로 설정한다. 절대경로 하드코딩을 없앤다.
  3. **Phase 2:** 생성 결과를 **검증하는 assertion 테스트**를 추가한다. 예: "생성된 `jpa_entity.txt` 렌더링 결과가 DBML 컬럼 정의와 일치하는가"를 템플릿 단위로 검증한다. 템플릿 44개에 대해 렌더링 결과가 **비어 있지 않고** 결정적인지 확인하는 파라메트릭 테스트가 최소한의 안전망이다.
- **기대 효과 & 주의사항:** `AGENTS.md` §5 위반이 해소되고, "테스트 통과"라는 신호가 실제 의미를 갖게 된다. **주의:** `now-cm-gen`의 생성 실행은 `docs/manual/source-generation-workflow.md`의 "엔티티당 수동 1회 생성" 규칙과 연결되어 있다. 태스크를 분리하면 **작업자가 "생성을 실행했는지"를 태스크 이름만으로 알 수 있게** 하는 것이 오히려 안전하다. 또한 **기존에 이미 생성된 소스와의 diff를 확인**해야 하므로, 분리 작업 자체는 `AGENTS.md` §3 승인 절차의 대상이다.

### [SAFE-02] 다중테넌트 커넥션 스키마 리셋 실패를 무시하고 커넥션 풀에 반환한다
- **심각도 / 난이도:** Critical / M
- **근거 위치:** `now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java`
  - `:43–62` `getConnection(String tenantIdentifier)` — `dataSource.getConnection()`으로 **풀에서 빌린** 커넥션에 `connection.setSchema(tenantIdentifier)`를 적용한다(`:51`).
  - `:65–84` `releaseConnection(...)` — `:72`에서 `connection.setSchema(defaultSchema)`로 되돌린 뒤, **`:74–76`에서 `SQLException`을 catch해 로그만 남기고 계속**하며, `finally`에서 `:79` `connection.close()`를 호출한다. 주석도 "오류는 무시하고 진행 (connection close 수행)"이다.
  - `:101–103` `supportsAggressiveRelease()` → `true` ("HikariCP 커넥션 반환 효율을 위해").
  - `:38–40` `releaseAnyConnection(Connection)` — 스키마를 **리셋하지 않고** `close()`만 호출한다.
  - `:138` 빈 catch — `SchemaMultiTenantConnectionProvider`의 빈 catch 1건(`catch (SQLException ignore) { /* 로그만 */ log.debug(...) }`).
- **현재 문제점:**
  1. **리셋 실패 시 커넥션이 "안전하게 폐기"되지 않는다.** 코드의 전제는 "스키마 복원에 실패하면 close()가 커넥션을 버려준다"는 것이지만, **HikariCP 등 풀의 `Connection.close()`는 커넥션을 폐기하는 것이 아니라 풀에 반환하는 동작**이다. HikariCP의 recycle 경로는 catalog·autoCommit·isolation·readOnly를 복원하지만 **schema는 복원하지 않는다.** 따라서 `setSchema(defaultSchema)`가 실패한 커넥션은 **테넌트 A의 스키마에 물린 상태로 풀에 반환**되고, 다음 사용자(테넌트 B)가 `dataSource.getConnection()`으로 빌리면 **A의 스키마에서 조회하게 된다.** `AGENTS.md` §5의 멀티테넌트 원칙("기본값은 단일 스키마", "테넌트 격리는 `now-cm-multi-tenant`이 투명하게 처리")에 어긋나는 **테넌트 간 데이터 노출**이다.
  2. **`supportsAggressiveRelease() == true`는 리셋 실패의 영향 반경�� 키운다.** Hibernate가 요청당·문장별로 커넥션을 해제하도록 지시받으므로, 스키마가 잘못된 커넥션이 풀에 돌아가는 빈도가 늘어난다.
  3. **`releaseAnyConnection`은 스키마를 리셋하지 않는다**(`:38–40`). `getAnyConnection()`(`:33–35`)으로 빌린 커넥션은 이전에 테넌트 스키마가 설정된 상태일 수 있고, 이 경로로 반환되면 리셋이 없다.
  4. **테넌트 식별자가 검증되지 않는다.** `getConnection`은 `tenantIdentifier`를 그대로 `setSchema`에 넘긴다(`:51`). `tenantIdentifier`의 유효성(존재하는 스키마인지, 현재 테넌트 소유인지) 검증이 이 모듈에 없다. 검증이 상위 `CurrentTenantIdentifierResolver`에 있다면 그 계약을 명시적으로 고정해야 하고, 없다면 격리가 입력값에 의존한다.
  5. `resolveDefaultSchema`(`:22–30`)가 **생성자에서 커넥션을 열어** 스키마를 조회한다. DataSource가 lazy 초기화라서 서버 기동 순서가 이 클래스의 생성 순서에 종속된다. 실패 시 `NO_SCHEMA`로 조용히 fallback한다(`:27–28`) — 이후 모든 테넌트 스키마 전환이 `NO_SCHEMA` 비교로 분기되어 **격리가 무력화**될 수 있다.
- **리팩토링 방향:**
  1. **리셋 실패 시 커넥션을 폐기한다.** `setSchema(defaultSchema)` 실패 시 `connection.close()`에 기대지 말고, **풀에 돌려주지 않는 방법**을 쓴다. HikariCP를 쓰는 경우 `connection.unwrap(Connection.class)`가 반환하는 proxy를 `evictConnection`/`softEvictConnection`으로 폐기하거나, 최소한 **리셋 실패를 `throw`로 승격**해 상위(Hibernate)이 커넥션을 버리도록 유도한다. HikariCP에 의존하지 않는 일반 `DataSource`라면, 리셋 실패 시 `close()`가 진짜 폐기인지 확인하고, 폐기가 아니면 **스키마 리셋을 반드시 성공시킬 때까지 재시도하거나 커넥션을 격리**한다.
     ```java
     } catch (SQLException e) {
         log.error("테넌트 스키마 복원 실패: {}", tenantIdentifier, e);
         throw new SQLException("테넌트 스키마 복원 실패 — 커넥션을 반환하지 않음", e); // 반환 금지
     } finally {
         // close 는 리셋 성공 시에만 수행
     }
     ```
  2. `releaseAnyConnection`에도 동일한 스키마 리셋을 적용한다(`:38–40`).
  3. `supportsAggressiveRelease()`의 `true`를 **검토**한다. 스키마 기반 테넌트에서는 요청 단위 커넥션 보유가 격리 가독성을 해친다. HikariCP가 커넥션을 반환할 때 스키마를 리셋하도록 `connectionInitSql`/`schema` 설정을 검토하거나, 커넥션 풀 대신 **테넌트별 풀**을 쓴다면 그 방향을 검토한다.
  4. `getConnection`에서 `tenantIdentifier`를 **화이트리스트/패턴 검증**하고, `NO_SCHEMA` fallback이 발생하면 **로그를 `warn`→`error`로 올리고** 무음 격리 해제를 막는다.
- **기대 효과 & 주의사항:** 테넌트 간 데이터 노출 가능성을 제거한다. **주의:** 이 모듈은 `AGENTS.md` §5상 "공통 인프라 계층(`now-cm-multi-tenant`)이 투명하게 처리"하는 영역이며, **검증은 단일 스키마 기준**이다. 즉 "스키마 전환"은 **검증 범위 밖**이라는 AGENTS.md 문구가 있지만, **그것이 곧 안전하다는 근거는 아니다** — 스키마 전환 코드가 만드는 크로스테넌트 노출은 단일 스키마 검증으로는 잡히지 않는다. 또한 `now-cm-multi-tenant`은 `hibernate-core`를 `implementation`(`build.gradle:26`)으로 직접 핀해(`hibernateVersion = '7.4.1.Final'`) Boot BOM을 우회한다(→ [BUILD-03]).

### [SAFE-03] `now-cm-cmm`의 하드코딩 AES 기본 키와 KDF 없는 키 유도 — v2 포맷이 구버전보다 약하다
- **심각도 / 난이도:** Critical / M
- **근거 위치:** `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/secure/StaticCryptoService.java`
  - `:65` — `private String defaultEncKey = "5zGRgV07gr_s58aMryGJkIDPLZKbW3hAdpWZZXxNuJI";` (**소스에 박힌 256-bit AES 키**)
  - `:94–106` `changeInit(String algo, String seed, int keyValidTime)` — `seed`가 `null`이거나 길이 5 이하이면 `defaultEncKey`을 **그대로 사용**한다.
  - `:230–239` `getCurrentEncKey(String)` — 키 = `SHA-256(encKey + timeBaseKey())`, 즉 **300초마다 키가 회전**한다.
  - `:493–536` `decryptLegacy` — `:503–504` `System.arraycopy(hashedKey, hashedKey.length - 16, keyIv, 0, 16)` → **IV가 키에서 파생된 고정값**이다. `:510–512` 첫 복호화 시도 실패를 **빈 catch로 삼킨다**(주석: "에러시 한단계 이전 키로 비교한다").
  - `:545–549` `deriveVersion2Key` — `MessageDigest.getInstance("SHA-256").digest(seed.getBytes(UTF_8))`. **KDF가 없다.** 주석 `:541–543`이 명시한다: "공유 seed를 SHA-256으로 해시하여 고정된 256-bit AES 키를 생성한다. **시간값은 키 생성에 사용하지 않으며**".
  - `:56` `VERSION_2_PREFIX = "v2."`, `:436–440`에서 v2 prefix가 없으면 legacy 경로로 분기.
  - `:56` — 모듈은 `now-cm-cmm`이며 21개 모듈이 `api`로 의존한다(→ [BUILD-01]).
- **현재 문제점:**
  1. **하드코딩 키.** 기본 `defaultEncKey`가 **소스 코드에 평문으로** 있다. `changeInit`이 seed 없이 호출되면(또는 seed가 5자 이하이면 — `:99`), **모든 모듈이 이 공개된 키로 암호화한다.** `now-cm-cmm`을 `api`로 의존하는 21개 모듈과 그 하위 도메인 전체가 영향을 받는다.
  2. **v2가 legacy보다 약하다 — 보안 강도의 역전.** legacy는 키를 **300초마다 회전**하고(`:199–202`, `:230–239`) v2는 **키가 고정**이다(`:545–549`). v2가 nonce를 무작위로 생성해(`:359–360`) replay는 막지만, **키가 회전하지 않는다는 것은 유출 시 영향 범위가 무제한**이라는 뜻이다. 반대로 legacy는 키가 회전하므로 유출되어도 그 300초 창만 위험하다. **즉 새 포맷이 구 포맷보다 약하다.**
  3. **KDF 부재.** `SHA-256(seed)`은 salt도 없고 iteration도 없다. 시드가 human-chosen passphrase면 오프라인 사전 공격에 그대로 취약하다. 표준 KDF(PBKDF2-HMAC-SHA256 / scrypt / Argon2id)를 쓰지 않는다.
  4. **legacy 경로의 정적 IV.** IV가 `SHA-256(키+시간)`의 마지막 16바이트로 **결정적으로 파생**된다(`:503–504`). CBC에서 IV가 메시지마다 다르면 안전하지만, 여기서는 키가 회전할 뿐 IV가 매 메시지마다 고유하지 않다 → **동일 키 구간 내에서 동일 평문 → 동일 암호문**이 재현된다(유일성/IND-CPA 위반).
  5. **legacy는 MAC이 없다.** CBC에 인증이 없고 `:510–512`의 빈 catch로 실패를 구분하지 못한다. 패딩 검증 실패와 키 불일치 실패가 구분되지 않아 **패딩 오라클**에 노출될 수 있다.
  6. **시큐어 소거가 illusory.** `protected void clear(byte[] value)`(`:175–185`)는 `value = null`로 **로컬 참조만** null 한다. 호출자의 배열 내용은 그대로 남는다. `ClrUtil.clear`를 쓰는 다른 경로와 동작이 다르다.
  7. **스레드 안전성.** `defaultEncKey`·`algo`·`keyValidTime`이 **비-final 인스턴스 필드**이고 `changeInit`이 이를 변경한다(`:65–74`, `:94–106`). Spring 싱글턴으로 공유될 경우 설정 변경과 암호화 호출이 racing한다.
- **리팩토링 방향:**
  1. **하드코딩 키 제거.** `defaultEncKey`을 제거하고, 키는 **반드시 외부에서 주입**받도록 만든다. 초기값이 필요하면 `SecureRandom`으로 **프로세스별 임의 키**를 생성하고 로그/설정으로 노출해 재현 가능하게 관리한다(키 로테이션을 고려). `changeInit`의 "seed가 5자 이하이면 기본 키 유지" 분기(`:99–101`)는 **키가 없을 때 조용히 약한 키로 대체하는 경로**이므로 제거한다.
  2. **KDF 도입.** `deriveVersion2Key`를 PBKDF2-HMAC-SHA256(최소 100,000회 이상, salt 포함) 또는 Argon2id로 교체한다. salt는 키 ID별로 저장·조회할 수 있어야 한다.
  3. **v2에 키 회전을 복원.** `issuedAt`은 이미 암호문 AAD로 인증된다(`:551–556`, `:368`). **키 버전 ID를 헤더에 포함**하고(`version(1) + keyId(4) + issuedAt(8) + nonce(12) + ciphertext`), 키를 `keyValidTime`마다 회전시키면 "키 유출 시 영향이 300초 창으로 제한"이라는 legacy의 장점을 v2로 이식할 수 있다. 헤더 포맷이 바뀌므로 `VERSION_2_HEADER_LENGTH`(`:58`)과 `decryptVersion2`(`:443–491`)의 최소 길이 검사를 함께 갱신한다.
  4. **legacy 경로 동결·폐기.** `:510–512`의 빈 catch를 없애고, legacy는 **읽기 전용 호환 모드**로 명시하고 신규 암호화는 v2만 사용한다. 정적 IV 문제는 v2에서 이미 해결되었으므로 legacy는 시간이 지나면 제거 대상으로 표시한다.
  5. **필드 final화.** `defaultEncKey`·`algo`·`keyValidTime`을 `final`로 만들고, `changeInit`은 **새 인스턴스를 반환하는 팩토리**(`withAlgorithm(...)`)로 대체해 공유 인스턴스의 mutable 상태를 제거한다.
  6. **모듈 이동.** [ARCH-01]과 함께 `com.nowone.cm.secure.*`를 `now-cm-crypto`로 이관해, `now-cm-cmm`이 암호화를 더는 싣지 않게 한다.
- **기대 효과 & 주의사항:** **주의 — 저장된 기존 암호문과의 호환성이 깨진다.** v2 키 유도 방식을 KDF로 바꾸면 **기존 v2 암호문이 전부 복호화 불가**가 된다. 키를 회전하려면 헤더에 keyId를 넣어야 해 **포맷 자체가 바뀐다.** 따라서 마이그레이션이 필요하다: (1) 현재 키/시드를 설정에서 주입하도록 바꾸되 **기존 키를 그대로 유지하는 "호환 모드"**를 한 번 배포하고, (2) 이후 점진적으로 v3 포맷을 도입해 `v3.` prefix를 추가하며, (3) `decryptTimeKeyWithBytes`(`:431–441`)에서 `v3.` → `v2.` → legacy 순으로 폴백하도록 확장한다. **하드코딩 키가 이미 공개된 이상 기존 v2 암호문은 "보호된 자산"으로 간주할 수 없다** — 시크릿 로테이션이 필요하며, 이 점은 배포 계획에 명시해야 한다.

### [SAFE-04] `CmCookieService`의 편의 오버로드가 `HttpOnly=false`, `Secure=false` 기본값을 갖는다
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/service/impl/CmCookieService.java`
  - `:167–168` `newCookie(String name, String value)` → `newCookie(name, value, getDefaultMaxAge())`
  - `:189–190` `newCookie(name, value, maxAge)` → **`newCookie(name, value, maxAge, false)`** — 4번째 인자는 `isHttpOnly`이므로 **`HttpOnly=false`**
  - `:226–227` `newCookie(name, value, maxAge, isHttpOnly, domain)` → **`newCookie(name, value, maxAge, isHttpOnly, false, domain)`** — 5번째 인자는 `isSecure`이므로 **`Secure=false`**
  - `:253–275` 전체 시그니처가 있는 최종 `newCookie(...)`가 `:273` `c.setHttpOnly(isHttpOnly)`, `:274` `c.setSecure(isSecure)`, `:275` `c.setAttribute("SameSite", defaultSameSite)`를 적용한다.
  - `:414–415` `addCookies(response, cookieMap, maxAge)` → `isHttpOnly=false`, `:436–438` `addCookies(response, cookieMap, maxAge, domain)` → `isHttpOnly=false, isSecure=false`.
  - `:45–47` 생성자 `this(defaultDomain, defaultMaxAge, defaultPath, defaultSameSite, true, true)` — 즉 **생성자 기본값은 `isHttpOnly=true, isSecure=true`**인데, 편의 오버로드들이 이를 **명시적으로 `false`로 덮어쓴다.**
  - `:606–608`, `:661–663` `removeCookie` — `setPath`/`setMaxAge(0)`만 하고 **`setSecure`·`setHttpOnly`·`SameSite`를 설정하지 않는다.**
- **현재 문제점:** **안전한 기본값이 편의 API에서 무력화된다.** `CmCookieService`는 `now-cm-webmvc`에 있고, 그 모듈은 **22개 하위 모듈**(도메인 webmvc 18개 + `now-inter` 3개 + `now-mvc-server` 1개)이 의존한다. 즉 이 기본값 결함이 전 서버에 전파된다. 구체적으로:
  1. `newCookie(name, value)` / `newCookie(name, value, maxAge)` 호출부는 **세션 쿠키가 JS로 읽히고(CSRF·XSS로 탈취 가능) 평문 HTTP로 전송되는** 쿠키를 받는다. 생성자 기본값 `true/true`가 있어도 `:190`·`:227`에서 명시적으로 `false`가 넘어간다.
  2. `removeCookie`(`:606`, `:661`)가 `Secure`·`HttpOnly`·`SameSite`를 복원하지 않으므로, **원본 쿠키가 `Secure`로 발급됐는데도 삭제 쿠키는 `Secure` 없이** 발급된다. 브라우저는 쿠키를 "이름+domain+path"로 식별하므로 삭제 자체는 통지만, 중간에 **`Secure` 플래그가 빠진 동일 이름 쿠키가 평문으로 전송될 여지**가 생긴다.
  3. `SameSite`은 `c.setAttribute("SameSite", ...)`(`:275`)로 설정된다. 이는 Servlet 6의 `Cookie.setAttribute` API이며, 컨테이너/브라우저에 따라 `SameSite=None` + `Secure` 조합이 강제되는 규칙(Chromium의 Secure-required 규칙)을 만족하지 못할 수 있다.
- **리팩토링 방향:**
  1. **편의 오버로드를 안전한 기본값으로 바꾼다.** `isHttpOnly`/`isSecure`의 기본값을 `true`로 두고, "비보안 쿠키"가 꼭 필요한 경우에만 명시적으로 `false`를 넘기게 한다.
     ```java
     public Cookie newCookie(String name, String value, int maxAge) {
         return newCookie(name, value, maxAge, true, true, null);   // ← false, false 로 변경
     }
     ```
  2. **5인자 오버로드의 모호함을 제거한다.** `newCookie(name, value, maxAge, isHttpOnly, domain)`와 `newCookie(name, value, maxAge, isHttpOnly, isSecure, domain)`가 **인자 순이 다르고 타입이 같아** 호출자가 실수하기 쉽다. `isSecure`을 `domain` 앞으로 옮기거나, 파라미터 객체(`CookieOptions`)를 도입한다.
  3. `removeCookie`가 `removeCookie`가 발급한 쿠키의 **모든 속성**(path·domain·secure·httpOnly·sameSite)을 동일하게 복원하도록 수정한다.
  4. `SameSite=None`을 쓰려면 `Secure=true`가 반드시 accompany되도록 **생성 시점에 검증**한다(설정 오류로 조용히 약해지는 것을 방지).
- **기대 효과 & 주의사항:** **주의 — `Secure=false`를 유지해야 하는 로컬 HTTP 개발 환경**이 있을 수 있다. 따라서 "전역 기본값 변경"이 아니라 **명시적 opt-out 방식**으로 바꿔야 하며, 개발 프로파일에서 `secure=false`를 설정 파일로 켤 수 있게 한다. 또 이미 `Secure=false` 쿠키로 로그인 세션을 유지 중인 배포가 있다면 **기존 세션 무효화**가 발생할 수 있어 배포 순서를 고려한다.

### [SAFE-05] `now-cm-client`의 넓은 예외 포착과 `printStackTrace`
- **심각도 / 난이도:** Medium / S
- **근거 위치:** `now-cm/now-cm-client/src/main/java/com/nowone/cm/client/AbstractClientApiManager.java:86–88`, `:268–269`, `:299–300` (`catch (Exception ...)`), `now-cm/now-cm-client/src/main/java/com/nowone/cm/client/ClientHttpApi.java:237–242`(`clientToHeader` — Basic 인증 헤더 문자열 생성), `:263–305`
- **현재 문제점:** `catch (Exception)` 포착 후 오류 로깅만 하고 **호출자에게 실패를 알리지 않는** 경로가 3곳 있다. `AbstractClientApiManager`은 **외부 API 호출의 단일 진입점**이라 실패가 조용히 삼켜지면 상위 호출자는 "성공한 빈 결과"로 진행한다. `printStackTrace` 1건이 `now-cm` 전체에서 유일하게 `now-cm-client`에 있으며(`catch(Exception)` 3건 기준), 이는 **`now-cm` 전체에서 유일하게 `printStackTrace`를 쓰는 모드**다. Basic 인증 헤더를 만드는 경로(`:237–242`)가 있어 실패 로그에 인증 정보가 남지 않는지 확인이 필요하다.
- **리팩토링 방향:** `catch (Exception)`을 `catch (IOException | HttpTimeoutException | InterruptedException)` 등 **구체적 예외**로 좁히고, 원본 예외를 **원인 예외로 보존**한 도메인 예외로 변환해 상위로 전파한다. `InterruptedException`은 `Thread.currentThread().interrupt()`를 복원한다. `printStackTrace`를 제거하고 로거로 대체한다(로그 레벨 명시).
- **기대 효과 & 주의사항:** 실패가 관측 가능한 경로로 바뀌므로 **기존 "조용한 실패"에 의존한 호출부 동작이 달라질 수 있다.** 호출 지점을 먼저 확인한다.

### [SAFE-06] `now-cm` 전체의 넓은 예외 포착 56건과 빈 catch
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-cm` 전체 main 소스의 `catch (Exception|Throwable|RuntimeException)` 계수: `now-cm-crypto` 13, `now-cm-cache` 13, `now-cm-webmvc` 9, `now-cm-sns` 9, `now-cm-cmm` 6, `now-cm-crypto-bc` 4, `now-cm-web` 3, `now-cm-client` 3(+`printStackTrace` 1), `now-cm-gen` 2, `now-cm-webmvc-upload` 1, `now-cm-token-jwt` 1, `now-cm-multi-tenant` 1, `now-cm-graphql-controller` 1, `now-cm-security-cert-bc` 1, `now-cm-restclient-service` 1. 빈 catch: `now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java:138`(→ [SAFE-02]), `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/secure/StaticCryptoService.java:510–512`(→ [SAFE-03])
- **현재 문제점:** 넓은 예외 포착이 **암호화·캐시라는 인프라 핵심 영역에 집중**되어 있다(각 13건). 이 두 영역의 `catch (Exception)`은 복구 불가능한 오류(키 손상, 캐시 백엔드 장애)를 성공처럼 통과시키는 경로가 된다. 빈 catch 2건은 모두 **보안/정확성에 직결**된다.
- **리팩토링 방향:** 모듈별로 좁히되 **일괄 치환하지 않는다.** `now-cm-crypto`·`now-cm-cache`의 13건씩을 각 `catch` 블록을 읽고 "구체 예외 + 명시적 전파"로 바꾼다. **우선순위:** [SAFE-02]·[SAFE-03]의 빈 catch 2건이 먼저이고, 그다음 `now-cm-cache`의 13건(캐시 조회는 실패해도 degrade 가능한지 판단)이 뒤다.
- **기대 효과 & 주의사항:** `now-cm-cache`는 "캐시 실패 → 원본 조회" degrade가 의도된 설계일 수 있다. 그 경우 `catch (Exception)`이 **설계 의도**이므로 유지하되 **로그 레벨과 메트릭**을 반드시 남긴다. 기계적 좁히기는 캐시 장애 시 동작을 바꿀 수 있다.

### [SAFE-07] `now-cm-crypto`의 `AbstractBaseCryptoService` 899줄 — 계약·구현·키 관리·라이선스의 결합
- **심각도 / 난이도:** Medium / L
- **근거 위치:** `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/abst/AbstractBaseCryptoService.java`(899줄), `.../service/abst/AbstractCryptoService.java`(432줄), `.../key/impl/FixedSecretInitKeyService.java`(459줄), `.../license/LicenseData.java`(484줄), `.../constant/CryptoEnum.java`(314줄)
- **현재 문제점:** `now-cm-crypto`는 48파일/5,948 LOC로 `now-cm`에서 두 번째로 큰 모듈이고, `now-cm-client`·`now-cm-passwd`·`now-cm-token-jwt`·`now-cm-graphql`·`now-cm-web`이 `api`로 의존한다. `AbstractBaseCryptoService` 하나가 **암호화 알고리즘 선택·키 파생·메시지 포맷·라이선스 검증**을 모두 담고 있다. `FixedSecretInitKeyService`의 이름 자체가 **고정 시드 기반 키 관리**임을 드러내며, 이는 [SAFE-03]의 하드코딩 키 문제와 같은 계열의 위험을 안고 있다. `now-cm-crypto`의 **테스트는 2개뿐**(`EnumTest`, `PasswordHashTest`)이고, 큰 서비스 클래스는 `now-cm-crypto-bc`의 9개 테스트를 통해서만 간접 검증된다(→ [TEST-01]).
- **리팩토링 방향:** `AbstractBaseCryptoService`를 **메시지 포맷(`MessageCryptoService`) · 키 파생(`KeyDerivationService`) · 라이선스(`LicenseVerifier`)** 세 축으로 분리한다. `FixedSecretInitKeyService`를 "개발·테스트용 고정 시드 구현"으로 명시하고 **프로덕션에서 고정 시드 경로를 금지**하는 가드를 둔다(예: 프로파일 검증 또는 `@Profile("!prod")`).
- **기대 효과 & 주의사항:** **주의 — `now-cm-crypto`는 게시 대상 라이브러리**이므로 공개 API 변경은 major bump가 필요하다. 분리 자체는 공개 API를 *추가*하는 방향(기존 계약 유지 + 새 추상화 도입)으로 설계하면 호환성 문제를 피할 수 있다.

### [SAFE-08] `now-cm-webmvc-upload` — 경로 방어는 있으나 일반 첨부 파일의 확장자·크기 제한 부재
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java:60–70`(경로 정규화 후 루트 내부 확인), `:123–131`, `:156–163`(UUID 기반 저장명), `.../AbstractFileDownController.java:142–156`(다운로드 경로 검증), `.../FileUploadInfo.java:272`, `:326`(이미지 콘텐츠 타입 확인·픽셀 상한)
- **현재 문제점:** **Path Traversal 방어는 잘 되어 있다.** 정규화 후 루트 내부인지 검사하고, 저장 파일명은 UUID 기반이라 원본 파일명이 경로에 들어가지 않는다. 다운로드 측도 경로를 검증한다. 그러나 **일반 첨부파일에 대한 확장자 화이트리스트와 총 업로드 크기 제한이 확인되지 않는다.** 이미지 계열만 콘텐츠 타입·픽셀 상한을 적용하고(`FileUploadInfo:272,326`), 비이미지 첨부는 제한이 없다. `now-cm-webmvc-upload`는 `now-inter/web-common-impl`과 `now-mvc-server/now-admin-mvc-server`가 `implementation`으로 의존한다(→ `now-mvc-server`가 최종 조립 지점).
- **리팩토링 방향:** 업로드 진입점에 **예외 기반 확장자 allowlist**와 **스트리밍 기반 총 크기 제한**(multipart 최대 크기 설정을 무시하지 말고 서비스 계층에서 강제)을 추가한다. 파일명 메타데이터는 DB에 보관할 때 **경로 조립에 절대 사용하지 않는다**(현재 UUID 저장은 이 요구를 충족).
- **기대 효과 & 주의사항:** **주의 — 확장자 allowlist 도입은 기존 업로드 흐름을 차단할 수 있다.** 허용 확장자 목록을 도메인별로 분리(도큐먼트·이미지·미디어)하고, 운영 중인 첨부 유형을 먼저 조사한다.

### [SAFE-09] `now-cm-webmvc-security`의 Security 기본값 부재 (소스 0건 모듈)
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-cm/now-cm-webmvc-security/build.gradle:36–42`, `settings.gradle:51`, `now-mvc-server/now-admin-mvc-server/build.gradle`의 `implementation project(':now-cm:now-cm-webmvc-security')`, `now-inter/security-impl/build.gradle`
- **현재 문제점:** `now-cm-webmvc-security`는 `spring-boot-starter-security`를 선언하지만 **소스가 없다**(→ [ARCH-04]). 실제 Security 구현은 `now-inter/security-impl`에 있다(`now-inter/security-impl/build.gradle`가 `api project(':now-cm:now-cm-webmvc')`와 `api project(':now-cm:now-cm-service')`를 의존). 즉 **모듈 이름은 `webmvc-security`인데 구현은 `now-inter/security-impl`에 있고, `now-cm-webmvc-security`는 빈 껍데기**다. `now-admin-mvc-server`가 빈 모듈에 의존하고 있으며, 그 빈 모듈의 `api` 4개가 `now-cm-cmm`·`passwd`·`crypto`를 관리자 서버에 전이 노출한다. `SecurityAuthenticationProvider`(`now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java`)가 최근 100커밋 중 2회 변경된 핫스팟이기도 하다.
- **리팩토링 방향:** (1) `now-cm-webmvc-security`에 **공통 Security 자동설정**(`@AutoConfiguration` + `@ConditionalOnMissingBean`)을 구현해, 모든 서버가 동일한 `PasswordEncoder`·CSRF·세션 고정화 방어·`AuthenticationProvider` 기본 구성을 공유하게 한다. (2) `now-inter/security-impl`의 도메인 특화 인증은 그대로 두고, **공통 자동설정 vs 도메인 구현**을 분리한다. (3) 공통 자동설정에는 **안전한 기본값**(CSRF 활성화, `HttpOnly`·`Secure` 쿠키, `STATELESS`/세션 고정화 방지 등)을 명시한다.
- **기대 효과 & 주의사항:** **주의 — Security 기본값을 바꾸면 기존 로그인 흐름에 영향이 있다.** `AGENTS.md`상 인증·인가는 **최소 `HIGH` 위험도** 분류이며 승인 게이트가 필수다. 구현 전에 `now-inter/security-impl`의 현재 설정을 정확히 기록해 회귀 기준으로 삼는다.

---

### 3.4 테스트 및 유지보수성

### [TEST-01] 16개 모듈에 테스트가 없고, 핵심 프레임워크 모듈의 테스트는 0개
- **심각도 / 난이도:** High / M
- **근거 위치:** `now-cm` 33개 모듈 중 `src/test`가 **있는** 것은 17개, **없는** 것은 16개다. 특히:

| 테스트 없음 | 규모 | 비고 |
| --- | --- | --- |
| `now-cm-webmvc` | 45파일 / 4,030 LOC | 필터 6·액션 9·HTTP 서비스 14를 담는 **프레임워크 핵심** |
| `now-cm-webmvc-upload` | 13파일 / 1,109 LOC | 파일 업로드 — 경계 조건 많음 |
| `now-cm-sns` | 17파일 / 1,241 LOC | OAuth/OIDC 12종 — 외부 연동 |
| `now-cm-service` | 15파일 / 927 LOC | 서비스 계약 + 추상 구현 |
| `now-cm-repository` | 3파일 / 221 LOC | 저장소 계약 SPI |
| `now-cm-restclient-service` | 10파일 / 658 LOC | REST 어댑터 |
| `now-cm-validator` | 16파일 / 830 LOC | 검증 규칙 15종 (git 변경 15회 = 핫스팟) |
| `now-cm-multi-tenant` | 2파일 / 197 LOC | **테넌트 격리** (→ [SAFE-02]) |
| `now-cm-webmvc-boot` | 10파일 / 455 LOC | Boot 자동설정 |
| `now-cm-web` | 7파일 / 401 LOC | — |
| `now-cm-token` / `now-cm-event` / `now-cm-event-spring` / `now-cm-action` / `now-cm-http-service` / `now-cm-webmvc-security` | 소량 | `webmvc-security`는 소스 자체가 0 |

- **현재 문제점:** 테스트가 **있는** 모듈은 그나마 잘 설계되어 있다 — `now-cm-cache` 6개(단일-flight·Caffeine·로컬/분산 캐시), `now-cm-crypto-bc` 9개(키 서비스·라이선스·메시지 암호화·CBC→GCM 전환), `now-cm-cmm` 9개(`SecureString`·`StaticCryptoService`·`Tree`·`ClrUtil`·`MaskingUtil`), `now-cm-data` 4개(`SearchParam`·`SearchUtil`). **문제는 이 "좋은 부분"이 계약이 아니라 구현 옆에 붙어 있다는 것**이다. `now-cm-webmvc`의 필터 6개(`CmAccessUrlHttpFilter`·`CmCryptoHttpFilter`·`CmCspFilter`·`CmPayloadSizeLimitFilter`·`CmRequestContextFilter`·`AbstractWebmvcFilter`)와 액션 실행기 6개는 **HTTP 보안과 디스패치 로직의 핵심**인데 테스트가 0개다. `now-cm-multi-tenant`의 **테넌트 격리 로직이 테스트 0개인 상태**로 [SAFE-02] 같은 결함을 아무도 발견하지 못한 배경이 된다. `now-cm-validator`는 git 변경 15회로 `now-cm`에서 3번째 핫스팟인데 테스트가 없다.
- **리팩토링 방향:** **계약 테스트 우선.** `now-cm-service`·`now-cm-repository`·`now-cm-http-service`의 **인터페이스 계약**에 대한 테스트를 각 구현 모듈이 공유하도록 한다(예: `AbstractCmService` 계약 테스트를 `now-cm-service`에 두고, JPA 구현은 `now-cm-data-jpa`가 상속 실행). 이렇게 하면 `now-cm-data-jpa`·`now-cm-restclient-service`가 **같은 계약을 같은 방식으로 검증**받는다. `now-cm-webmvc`는 필터 6개에 대해 `MockHttpServletRequest`/`MockHttpServletResponse` 기반 단위 테스트를 추가한다. `now-cm-multi-tenant`은 `DataSource`를 스텁으로 대체해 "테넌트 A → 스키마 A / 테넌트 B → 스키마 B"를 검증하는 테스트를 **먼저** 추가한다(→ [SAFE-02]의 회귀 방지).
- **기대 효과 & 주의사항:** `MockHttpServletRequest`는 `spring-test`가 필요하므로 `testImplementation`으로 추가해야 한다(루트 `subprojects`는 junit·mockito·assertj만 제공, `build.gradle:305–310`). **주의:** 테스트를 추가하면 `now-cm-webmvc`가 `spring-test`에 의존하게 되므로 **`spring-test`를 `api`가 아닌 `testImplementation`**으로 둔다.

### [TEST-02] `now-cm-gen`의 test 8,777 LOC이 **단위 테스트가 아니다** — assertion 0개의 위장 테스트
- **심각도 / 난이도:** Critical / M
- **근거 위치:** `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/` — `AbstractSourceGenTest`(60줄), `AbstractProjectGenTest`, 도메인별 `Abstract*GenTest` 9개, `*GenTest` 60개 이상. 예: `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/share/mvc/ShareConfigGenTest.java:38–167`
- **현재 문제점:** [SAFE-01]의 파일 쓰기 부작용과 짝을 이루는 **가시성 문제**다. `now-cm-gen`은 `now-cm`에서 test LOC 1위(8,777)인데 **실질 assertion은 0개**다. `SourceGenerateService.generate`(`SourceGenerateService.java:66–77`)는 `System.out.println(result)`로 결과를 찍기만 하고 검증하지 않는다. 결과적으로:
  1. **"테스트 통과"가 아무것도 보장하지 않는다.** 템플릿 44개(`now-cm/now-cm-gen/src/main/resources/template/`) 중 깨진 것이 있어도 CI는 녹색이다. `src/main/resources/template/`에 `tree_*` 계열 14개와 비-tree 계열 30개가 있는데, 이들은 **서로 다른 생성 경로**라 한쪽만 고장 나도 undetected다.
  2. **커버리지 도구를 돌리면 왜곡된 숫자가 나온다.** `now-cm-gen`의 커버리지가 가장 높게 보이는데 실효 커버리지는 0이다. 다른 모듈의 커버리지 목표를 이 모듈 때문에 낮추게 될 수 있다.
  3. **생성물과 수동 작성 코드의 구분이 사라진다.** `now-cm-gen`은 생성기가 만들고 `now-share`·`now-corp` 등이 손으로 수정하는 코드가 **동일한 `project(...)` 그래프 안에** 있어, "이 파일이 생성물인가 수동인가"를 구분할 수단이 없다.
- **리팩토링 방향:** (1) [SAFE-01]의 태스크 분리로 **실행형 테스트를 `test` 태스크에서 분리**한다. (2) 생성 결과를 **파일 시스템이 아닌 메모리**(문자열)로 받아 검증하는 **순수 단위 테스트**를 추가한다. 템플릿 × 엔티티 조합에 대해 "필수 섹션이 존재하고, 플레이스홀더(`[prefix]` 등)가 치환됐고, 빈 필드가 없다"를 assertion한다. (3) 생성 산출물에 **`// GENERATED BY now-cm-gen — DO NOT EDIT` 헤더**를 주입해 수동 수정과 구분한다.
- **기대 효과 & 주의사항:** **주의 — 생성 헤더 주입은 44개 템플릿 전부에 반영되어야 하고, 이미 생성된 파일과 대조해야 한다.** 기존 파일에 헤더가 없으면 "생성물인데 헤더 없음"으로 정리 스크립트가 필요해질 수 있다.

### [TEST-03] `now-cm-crypto`의 핵심 클래스가 직접 테스트되지 않고 하위 모듈에 의존
- **심각도 / 난이도:** Medium / M
- **근거 위치:** `now-cm/now-cm-crypto/src/test/java/com/nowone/cm/crypto/{EnumTest,PasswordHashTest}.java` (2개), `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/service/abst/AbstractBaseCryptoService.java`(899줄)·`AbstractCryptoService.java`(432줄)·`key/impl/FixedSecretInitKeyService.java`(459줄)·`license/LicenseData.java`(484줄), `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/` (9개)
- **현재 문제점:** `now-cm-crypto`는 5,948 LOC의 **두 번째로 큰 모듈**인데 자체 테스트는 `EnumTest`(상수 테스트)와 `PasswordHashTest` **둘뿐**이다. `AbstractBaseCryptoService`·`AbstractCryptoService`·`FixedSecretInitKeyService`·`LicenseData`에 대한 테스트는 `now-cm-crypto-bc`(구현 모듈)의 9개 테스트가 대신한다. 즉 **계약 모듈의 테스트가 구현 모듈에 종속**되어 있어, `now-cm-crypto-bc`를 변경하지 않고 `now-cm-crypto`의 계약을 깨뜨리는 변경은 **검출되지 않는다.** `now-cm-crypto`는 `now-cm-client`·`now-cm-passwd`·`now-cm-token-jwt`·`now-cm-graphql`·`now-cm-web`가 `api`로 의존하는 **상위 계약 모듈**이다.
- **리팩토링 방향:** `AbstractBaseCryptoService`의 **알고리즘에 독립적인 계약**(메시지 포맷의 왕복, 키 회전, 만료 검사, 잘못된 태그 거부)을 `now-cm-crypto` 안에 **계약 테스트 슈퍼클래스**로 두고, `now-cm-crypto-bc`가 이를 상속 실행하게 한다. 그러면 구현이 바뀌어도 계약은 항상 검증된다. 이는 [TEST-01]의 "계약 테스트를 계약 모듈에 둔다" 원칙과 같은 방향이다.
- **기대 효과 & 주의사항:** **주의 — `now-cm-crypto-bc`의 기존 9개 테스트와 중복**될 수 있다. 중복을 제거하지 말고 **슈퍼클래스로 승격**해 계약을 한 번만 정의한다. [SAFE-03]의 키 유도 변경이 들어오면 이 계약 테스트가 **마이그레이션의 회귀 방어선**이 된다.

---

## 4. 단계별 리팩토링 로드맵 (우선순위 실행 계획)

### Phase 1 — Quick Wins (낮은 리스크, 높은 효과)

| # | 작업 | 관련 이슈 | 위험도 | 검증 |
| --- | --- | --- | --- | --- |
| 1 | `now-cm-gen`의 `test` 태스크에서 생성 실행을 **분리**(생성은 명시적 태스크로) | [SAFE-01][TEST-02] | Critical | `./gradlew :now-cm:now-cm-gen:test` 가 파일을 쓰지 않는지 확인. 생성기는 `genAll` 태그로만 실행 |
| 2 | `AbstractSourceGenTest.getBasePath()`의 **절대경로 하드코딩 제거**, `build/` 하위 기본값 | [SAFE-01] | High | Windows/macOS 양쪽에서 `test`가 저장소를 오염시키지 않음 |
| 3 | 다중테넌트 **스키마 리셋 실패 시 커넥션 반환 금지** + `releaseAnyConnection`에도 리셋 적용 + `supportsAggressiveRelease` 재검토 | [SAFE-02] | Critical | `now-cm-multi-tenant` 단위 테스트 추가, 테넌트 A→B 전환 시나리오 검증 |
| 4 | `StaticCryptoService`의 **하드코딩 키 제거**(외부 주입 강제) + 필드 `final`화 | [SAFE-03] | Critical | 기존 암호문 복호 회귀 테스트(호환 모드), 키 부재 시 기동 실패하는지 확인 |
| 5 | `CmCookieService` 편의 오버로드의 기본값을 **`HttpOnly=true`, `Secure=true`** 로 변경 + `removeCookie` 속성 일치 | [SAFE-04] | High | 개발 프로파일 `secure=false` opt-out 경로 확보, 로그인·세션 E2E |
| 6 | **미사용 버전 변수 32개 삭제** + `commonsIoVersion` 중복 정의 제거 | [BUILD-03] | Low | `./gradlew build` 통과, 선언 참조 0건 재확인 |
| 7 | **불필요한 `api` 3건 제거**(`cache`→cmm, `token`→cmm·crypto) | [BUILD-02] | Medium | 관련 모듈 컴파일 통과, 하위 도메인 재컴파일 통과 |
| 8 | `now-cm-web-http-client`의 `api slf4j` → `compileOnly` | [BUILD-05] | Low | `:now-cm:now-cm-client:build`, `:now-cm:now-cm-crypto-bc:build` |
| 9 | `now-cm-webui` minify 태스크의 **`outputs`에 `.map` 추가** | [BUILD-06] | Low | minify 재실행 후 `.js`/`.map` 타임스탬프 동시 갱신 확인 |
| 10 | `now-cm-sns` 패키지 오타 `com.nowone.com.*` → `com.nowone.cm.*` 수정 | [ARCH-06] | Low | `SnsServiceFactory`의 리플렉션 사용처 grep 후 수정, 컴파일 통과 |

### Phase 2 — Structural Refactoring (모듈 경계 재정비)

| # | 작업 | 관련 이슈 | 위험도 | 검증 |
| --- | --- | --- | --- | --- |
| 11 | **`buildSrc` 도입** — 공통 `jar{}`/`publishing{}`/toolchain/spotless를 컨벤션 플러그인으로 이동, `now-cm` 33개 `build.gradle` 축소 | [BUILD-04] | Medium | `./gradlew build` 통과 + **Nexus 게시 좌표(`artifactId`)가 변하지 않음**을 확인 |
| 12 | `now-cm-cmm`에서 **`com.nowone.cm.validator.*` 제거 → `now-cm-validator` 통합** | [ARCH-01] | Medium | `cmm` 의존자 21개 재컴파일, 검증 규칙 동작 동일 확인 |
| 13 | `now-cm-cmm`에서 **`com.nowone.cm.secure.*` 이관 → `now-cm-crypto`** (계약 재편 + [SAFE-03] KDF/키회전 도입) | [ARCH-01][SAFE-03][SAFE-07] | High | `SecureString` ↔ crypto **순환 여부 확인 필수**. 기존 암호문 **마이그레이션 계획** 수립 후 구현 |
| 14 | **`now-cm-webmvc-security` 정리** — 구현 채우기(공통 Security 자동설정) 또는 모듈 삭제 + `settings.gradle`/`now-admin-mvc-server` 참조 제거 | [ARCH-04][SAFE-09] | High | `now-inter/security-impl`과의 중복 먼저 정리. 관리자 서버 기동 검증 |
| 15 | **`now-cm-restclient-service`의 `controller/` 5개 서버 측 클래스 이동** + `api now-cm-repository` 제거 | [ARCH-05] | Medium | `now-msa` 내 소비자가 0개임을 재확인, 게시 대상이므로 major bump |
| 16 | **계약 테스트 도입** — `now-cm-service`·`now-cm-repository`·`now-cm-crypto`에 계약 테스트 슈퍼클래스, 구현 모듈이 상속 실행 | [TEST-01][TEST-03] | Medium | `now-cm-data-jpa`·`now-cm-restclient-service`·`now-cm-crypto-bc`가 동일 계약을 실행 |
| 17 | **`now-cm-webmvc` 필터 6개 단위 테스트** 추가 (`MockHttpServletRequest`) | [TEST-01] | Medium | `spring-test`를 `testImplementation`으로만 추가 |
| 18 | `now-cm-webui` **압축 산출물 8개를 Git에서 제외** + `.map` 비배포 | [BUILD-06] | Medium | 배포 산출물 포함 절차 정의, `.gitignore` 반영 |
| 19 | `module-structure.md`에 **`now-cm` 예외 규칙 명문화** (이름 변경이 아니라 문서 정합성) | [BUILD-07] | Low | 문서 1개 수정 |

### Phase 3 — Deep Architecture Improvement (장기 과제)

| # | 작업 | 관련 이슈 | 위험도 | 검증 |
| --- | --- | --- | --- | --- |
| 20 | **`com.nowone.cm.*` 단일 패키지 루트 통일** (`web.cm.*` → `cm.web.*`, `web.mvc.cm.*` → `cm.webmvc.*`) | [ARCH-02] | High | 공개 패키지명 변경 = **major bump 필수**. `now-cm-webmvc` 소비 22개 모듈 동시 recompile |
| 21 | **`now-cm-webmvc`의 서비스 계약에서 `HttpServletRequest`/`Response`/`Model` 제거** — HTTP 바인딩을 컨트롤러로 이동 | [ARCH-03] | High | 바이너리 비호환 → **이전·동시 제공 후 deprecate**. `now-cm-webmvc` 테스트 0 → 테스트 가능성 확보 |
| 22 | **`gradle/libs.versions.toml` 도입** — `ext{}` 105개를 카탈로그로 이전 | [BUILD-03] | Medium | 33개 + 도메인 전체 대량 변경. `springVersion`/`hibernateVersion` 핀은 **BOM 관리 버전 확인 후** 전환 |
| 23 | **`now-cm-crypto` 분해** — `AbstractBaseCryptoService` 899줄을 메시지 포맷·키 파생·라이선스로 분리 + 고정 시드 경로 prod 금지 | [SAFE-07] | High | 기존 계약 유지 + 추상화 **추가** 방식으로 설계해 호환성 회피 |
| 24 | **`now-cm-webmvc-upload`에 확장자 allowlist + 총 크기 제한** | [SAFE-08] | Medium | 운영 중 첨부 유형 조사 후 단계적 도입 |
| 25 | **`AbstractJPAAdapter`(694줄) 분해** — CRUD / 검색 / 조인계획 분리, `SearchParam` 단일 경로 유지 | [TEST-01] | High | `docs/manual/persistence-jpa-guide.md` §4 준수. 성능 회귀 기준선 필요 |
| 26 | **`now-cm-cache`·`now-cm-crypto`의 넓은 `catch (Exception)` 26건 축소** | [SAFE-06] | Medium | 캐시 degrade가 의도된 경로는 로그·메트릭과 함께 유지 |

---

## 5. 다음 단계 제안

상세 리팩토링 실행 계획(RFC/작업 분할)을 바로 세울 후보 3가지를 추천한다.

### 추천 1 — [SAFE-01]+[TEST-02] `now-cm-gen` 테스트/생성 실행 분리 (최우선)

- **추천 이유:** 세 가지 최고 심각도 중 **유일하게 "빌드가 실제 동작을 바꾸는"** 이슈다. `AGENTS.md` §5가 명시적으로 금지한 행위가 `./gradlew test`로 daily하게 실행되고 있다. 다른 어떤 리팩토링보다 먼저 막아야 한다.
- **작업 분할:**
  1. **Issue 생성 + 브랜치** (`local/task{N}`), `aiworks/todos/yyyy_mm/todo_{yyyymmdd}.md` 기록.
  2. **수행계획서 작성** (`aiworks/plans/yyyy_mm/task_m{ms}_{issue}.md`) — 위험도 `MEDIUM`이지만 AGENTS.md §3.2에 따라 **최초 승인 필수**.
  3. **Stage 1:** `now-cm-gen/build.gradle`에 `tasks.named('test') { enabled = false }` + `genAll` 태그 신설. `getBasePath()`를 속성 기반으로 전환(기본값 `build/gen-out`).
  4. **Stage 2:** `@Test`가 붙은 생성 실행 클래스들을 `src/test` → 별도 소셋/Fixtures로 이동. `test` 태스크가 assertion 테스트만 실행하는지 확인.
  5. **Stage 3:** 템플릿 렌더링 순수 단위 테스트 추가(44개 템플릿 대상).
  6. **최종 보고서** + 승인.
- **검증 명령:** `./gradlew :now-cm:now-cm-gen:test` 실행 전후로 `git status --porcelain`이 비어 있는지 확인. 저장소 밖 경로(`C:\Users\nowone\`)에 산출물이 생성되지 않는지 확인.
- **리스크:** 낮음. 생성기 실행 경로만 바뀌며 생성 로직 자체는 손대지 않는다. 다만 **기존에 생성된 소스와의 diff 검토**가 필요하다.

### 추천 2 — [SAFE-02] 다중테넌트 커넥션 격리 강화 + 회귀 테스트

- **추천 이유:** **테넌트 간 데이터 노출 가능성**이라는 점이 다른 모든 이슈보다 높다. `AGENTS.md` §5상 인증·인가·격리는 최소 `HIGH` 위험도이고, 현재는 **테스트 0개**여서 어떤 변경도 안전하게 검증할 수 없다.
- **작업 분할:**
  1. **Issue 생성 + 브랜치**, `aiworks/todos` 기록, 위험도 `HIGH` 기록.
  2. **수행계획서 + 구현계획서 분리 작성** (Full Task 절차, `AGENTS.md` §3의 Task Tiering `HIGH` 경로). **설계 검토 게이트 필수.**
  3. **Stage 1 (선행):** `now-cm-multi-tenant`에 스텁 `DataSource` 기반 회귀 테스트 추가 — "테넌트 A로 커넥션 획득 → 스키마 리셋 실패 주입 → 커넥션이 풀에 반환되지 않음"을 검증. **테스트가 먼저 failing 상태가 되어야** 수정 대상이 확정된다.
  4. **Stage 2:** `releaseConnection`의 리셋 실패 시 커넥션 반환 금지 + `releaseAnyConnection`에도 리셋 적용.
  5. **Stage 3:** `supportsAggressiveRelease()` 재검토 및 `tenantIdentifier` 검증 가드.
  6. **최종 보고서** + 승인 → 통합.
- **검증 명령:** `./gradlew :now-cm:now-cm-multi-tenant:test` + 커넥션 풀 상태 단언(`HikariPoolMXBean.getActiveConnections()`).
- **리스크:** 중간. `now-cm-multi-tenant`은 `hibernate-core`를 직접 핀하고 있어 Hibernate의 커넥션 해제 전략과 맞물린다. **설계 검토 없이 구현에 들어가지 말 것.**

### 추천 3 — [BUILD-04]+[BUILD-03] `buildSrc` 컨벤션 플러그인 + 버전 카탈로그 (구조 개선의 접점)

- **추천 이유:** **[BUILD-04]는 33개 `build.gradle`을 660줄 줄이는 저위험·고효과 작업**이고, 동시에 **[BUILD-02]의 불필요한 `api` 제거와 [BUILD-07]의 문서 정합성** 같은 Phase 1 작업을 **동일한 접점**에서 처리할 수 있다. 여기에 버전 카탈로그([BUILD-03])를 얹으면 이후 Phase 2·3의 모든 빌드 변경이 훨씬 싸진다.
- **작업 분할:**
  1. **Issue 생성 + 브랜치**, `aiworks/todos` 기록.
  2. **수행계획서 작성** — 위험도 `MEDIUM`. **Phase A/Phase B로 분리**하고 각 Phase마다 별도 승인 요청.
  3. **Phase A:** `buildSrc/src/main/groovy/now-library.gradle` 신설 → `now-cm` 33개 중 **5개에서 먼저** 적용해 패턴을 검증 → 전량 적용. **게이트:** `artifactId`가 `project.name`과 동일한지 전수 확인 후에만 치환.
  4. **Phase B:** `gradle/libs.versions.toml` 신설 → `now-cm` 모듈만 카탈로그 참조로 전환 → 도메인 모듈 전환. **게이트:** `springVersion`/`hibernateVersion` 핀을 BOM으로 옮길 때는 **BOM이 관리하는 정확한 버전을 빌드 평가로 확인**한 뒤에만.
  5. **Phase C:** [BUILD-02]의 `api` 3건 제거, [BUILD-05]의 slf4j `api`→`compileOnly`을 같은 변경 세트로 편입.
  6. **최종 보고서** + 승인.
- **검증 명령:** `./gradlew build` 전체 통과, `./gradlew :now-cm:now-cm-action:publishToMavenLocal`로 **게시 좌표(`groupId:artifactId:version`)가 변경 전과 동일한지** 비교.
- **리스크:** 낮음~중간. 단, **컨벤션 플러그인은 빌드 전체에 영향**을 주므로 `now-cm` 33개를 한 번에 바꾸지 말고 **5개 → 15개 → 33개**로 단계적으로 확대하며 각 단계에서 `build`를 통과시킨다.

---

## 부록 A. 조사 방법 및 한계

- **읽기 전용 원칙 준수.** 소스 코드·설정 파일·빌드 스크립트는 **수정하지 않았다.** 이 보고서의 작성 외에 저장소 내 어떤 파일도 변경하지 않았다.
- **사용한 근거:** `settings.gradle`, 루트 `build.gradle`, `gradle/wrapper/gradle-wrapper.properties`, `now-cm` 33개 `build.gradle`, `now-cm` 전체 main/test Java 소스(455 + 130파일), `docs/manual/architecture.md`, `docs/architecture/module-structure.md`, `now-cm/AGENTS.md`, `AGENTS.md`, `git log -100 --no-merges`.
- **한계 (명시):**
  1. **Gradle 빌드를 실행하지 않았다.** 따라서 본 보고서의 의존성 그래프는 **선언된 정적 그래프**이며, 플러그인이 추가하는 실제 런타임 클래스패스, `dependencyManagement`가 적용한 버전, `ext`의 실제 평가 결과는 포함하지 않는다.
  2. **테스트를 실행하지 않았다.** 테스트 파일의 존재와 규모만 집계했다. assertion의 유효성은 평가하지 않았다([TEST-02]에서 0개로 판단한 것은 코드 읽기에 따른 것이지 실행 결과가 아니다).
  3. **`now-cm-gen`의 생성 실행을 수행하지 않았다.** 따라서 어떤 파일이 생성되는지는 템플릿·코드 경로로부터 추론했다. [SAFE-01]의 실제 오염은 이 저장소의 Windows 환경에서 재현·검증해야 한다.
  4. **모듈 간 "실제 사용" 판정은 import 수준에서만 했다.** 리플렉션·서비스로더·주석 처리된 참조는 반영되지 않았다. [BUILD-02]의 `api` 제거 전에 각 모듈의 공개 API 시그니처를 별도로 확인해야 한다.
  5. **`now-cm-gen/project_template/**`와 `now-cm-gen/source/**`는 현재 빌드에 포함되지 않는 예제·참조물**이다. 이 파일들의 존재를 "중복 템플릿"의 근거로만 사용했고, 현재 빌드 그래프에는 포함하지 않았다.
  6. `springVersion = '7.0.10'`과 Boot BOM이 관리하는 Spring Framework 버전의 **일치 여부는 빌드 평가 없이 단정하지 않았다.** 확인 필요 항목으로만 기록했다.

## 부록 B. 이슈 색인

| ID | 제목 | 심각도 | 난이도 | 영역 |
| --- | --- | --- | --- | --- |
| [BUILD-01] | `now-cm-cmm`의 God Module화 | High | M | Build |
| [BUILD-02] | 사용하지 않는 `api` 의존 3건 | Medium | S | Build |
| [BUILD-03] | 버전 카탈로그 부재 + 미사용 변수 32개 | Medium | M | Build |
| [BUILD-04] | 33개 모듈 중복 `jar{}`·`publishing{}` | Medium | M | Build |
| [BUILD-05] | `web-http-client`의 `api slf4j` 재노출 | Low | S | Build |
| [BUILD-06] | webui 압축 산출물 Git 커밋 + `.map` 미선언 | Medium | M | Build |
| [BUILD-07] | 명명 규칙과 실제 구조 불일치 | Medium | L | Build |
| [ARCH-01] | 암호화 2벌 · 검증 2벌 중복 | High | L | Boundary |
| [ARCH-02] | 세 개의 패키지 루트 (`cm`/`web.cm`/`web.mvc.cm`) | Medium | L | Boundary |
| [ARCH-03] | `now-cm-webmvc` 서비스 계약의 `HttpServletRequest` 침범 | High | L | Boundary |
| [ARCH-04] | 소스 0개 모듈 2개 | Medium | S | Boundary |
| [ARCH-05] | `restclient-service`에 서버 측 컨트롤러 | Medium | M | Boundary |
| [ARCH-06] | `now-cm-sns` 패키지 오타 `com.nowone.com` | Low | S | Boundary |
| [SAFE-01] | `now-cm-gen`의 `test`가 소스를 기록 | **Critical** | S | Quality |
| [SAFE-02] | 테넌트 스키마 리셋 실패 시 풀 반환 | **Critical** | M | Quality |
| [SAFE-03] | 하드코딩 AES 키 + KDF 부재 | **Critical** | M | Quality |
| [SAFE-04] | 쿠키 편의 오버로드의 `HttpOnly/Secure=false` 기본값 | High | M | Quality |
| [SAFE-05] | `now-cm-client` 넓은 예외 포착 + `printStackTrace` | Medium | S | Quality |
| [SAFE-06] | 넓은 예외 포착 56건 / 빈 catch | Medium | M | Quality |
| [SAFE-07] | `AbstractBaseCryptoService` 899줄 결합 | Medium | L | Quality |
| [SAFE-08] | 업로드 확장자·크기 제한 부재 | Medium | M | Quality |
| [SAFE-09] | `now-cm-webmvc-security` 기본값 부재 (소스 0) | Medium | M | Quality |
| [TEST-01] | 16개 모듈 테스트 없음 (webmvc·multi-tenant 포함) | High | M | Test |
| [TEST-02] | test 8,777 LOC이 위장 테스트 (assertion 0) | **Critical** | M | Test |
| [TEST-03] | `now-cm-crypto` 계약이 구현 모듈에 종속 | Medium | M | Test |
