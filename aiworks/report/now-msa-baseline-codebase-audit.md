# now-msa 기준 코드베이스 종합 감사 리포트

> **대상:** `now-msa` 저장소 전체 (165개 Gradle 모듈, Java 2,190파일 / 테스트 321파일)
> **작성일:** 2026-12-01 · **기준 커밋:** `994f1e3325861c135dd7e4220b995ae92cc459ee`
> **목적:** "AI 개발 시 가이드와 모범 구현으로 사용하는 기준 코드베이스" suitability 평가
> **문서 정책:** 본 문서는 한국어로 작성한다 (`AGENTS.md` §6).
> **변경 이력:** 최초 작성 (2026-12-01). 조사·분석·평가 결과만 기술하며 **소스·설정·문서 수정은 수행하지 않았다**.

---

## 1. Executive Summary

- **한 줄 요약:** `now-msa`는 **모듈러 모노리스**이며, 계층 분리(`cmm`/`service`/`persistence`/`inter`/`graphql`/`webmvc`)의 방향은 일관되고 `now-cms` 영역은 실제로 높은 완성도를 보여준다. 그러나 **보안 통제가 "있어 보이는" 구조가 많으나 실제로는 비활성**이며, 문서가 "핵심 서사"로 제시한 REST 어댑터 교체 축은 **구현되어 있어도 동작 불가**하다. AI가 이 저장소를 그대로 따라 만들면 ① 권한이 클라이언트 파라미터로 위조되고 ② 인가가 fail-open이며 ③ GraphQL로 비밀번호 해시·솔트가 노출되고 ④ 빌드 명령이 소스를 덮어쓰며 ⑤ 문서 3분의1이 실제 코드를 가리키지 않게 된다.

### 1.1 종합 판정

| 질문 | 판정 |
| --- | --- |
| ① 기능을 안정적으로 개발·검증·운영하기에 적절한가? | **조건부 가능, 운영 준비는 미달.** CI 부재·생성기 격리 부재·운영 프로파일 부재·관측성 부재로 "안정적 운영"의 전제조건을 충족하지 못한다. |
| ② AI가 이 저장소를 참고하여 좋은 설계와 안전한 구현을 일관되게 재현할 수 있는가? | **현재 상태로는 부적합 → "개선 후 재평가".** 문서 진입점 오류·패턴 다중화·"보안 통제가 있어 보이지만 무력화"된 구조가 재현 위험을 만든다. |

### 1.2 영역별 점수 (0~4)

| 영역 | 점수 | 한 줄 근거 |
| --- | --- | --- |
| A. 아키텍처 및 설계 | 2 | 계층 분리는 일관하나 단일 JVM 모듈러 모노리스, 원격 어댑터 미구현, `now-inter/common` 역방향 의존 |
| B. 코드 품질 및 기술 부채 | 2 | `now-cms`는 양호, `now-flm`·`now-am`은 중복·TODO·관례 위반 |
| **C. 보안 및 잠재적 취약점** | **0** | **비밀번호 해시 GraphQL 노출, 인가 fail-open + oid 불일치, 관리자 권한 위조, 2FA 스텁, 감사 로그 미기록** |
| D. 테스트 충분성 | 1 | 165모듈 중 127개 무테스트, HTTP/GraphQL 레벨 0건, HEAD에서 기존 테스트 6개 실패 |
| E. 성능 및 확장성 | 2 | N+1 방어 양호, 무제한 `list`, GraphQL 복잡도 제한 없음, 캐시 키 테넌트 미구분 |
| F. 문서–구현 일치 | 1 | 최상위 규칙 경로 2건 오류, REST 표준 4종 부재, GLOSSARY 경로 11/12 부재 |
| G. 유지보수성 및 컨벤션 | 2 | 일관성 높으나 `var` 9건·네이밍 54건 위반, 강제 메커니즘(CI) 부재 |
| H. 데이터 무결성 및 장애 대응 | 2 | CMS는 락·제약·baseline 보유, `@Version` 전 저장소 부재, 8개 도메인 미점검 |
| I. 빌드·배포·운영 재현성 | 1 | CI 0개, 생성기 Gradle 미격리, 운영 프로파일·배포 경로·actuator 부재 |
| **J. AI 개발용 기준 코드베이스 적합성** | **1** | `now-cms`만 권고. 문서 진입점 오류와 무력화된 보안 구조가 재현 위험을 만든다 |

> 점수 0은 "목적 달성을 막는 중대한 결함이 확인됨"을 뜻한다. C 영역은 비밀번호 해시 노출이 **실제 계정 데이터에 대한 직접 노출**로 성립하므로 0점을 부여했다. 평균으로 상쇄하지 않는다.

### 1.3 우선 해결할 위험 (P0)

| # | 발견 ID | 제목 | 심각도 |
| --- | --- | --- | --- |
| 1 | **D-29** | GraphQL로 비밀번호 해시·솔트 노출 | Critical |
| 2 | **D-01 / D-30** | 인가 fail-open + 클라이언트 oid 불일치로 검사 자체가 무효 | High |
| 3 | **D-02 / D-31 / D-33** | 관리자 권한이 클라이언트 파라미터로 결정, 보상 장치(2FA·IP 필터) 모두 비활성 | High |
| 4 | **D-32** | `SearchParam` 컬럼명 사용자 제어 → 해시 추출 오라클 | High |
| 5 | **D-03** | 루트 `build`/`test`가 소스 생성 테스트 실행 | Critical |
| 6 | **D-04 / D-33 / D-41** | 평문 자격증명·정적 키 커밋 이력, `http://` 저장소 | Critical / High |

### 1.4 유지해야 할 핵심 강점

1. `ScopedValue` 기반 테넌트 컨텍스트 (`now-cm/now-cm-cmm/.../CmScopedHelper.java:7`) — ThreadLocal 누수가 구조적으로 불가
2. `now-cms`의 GraphQL 입력 위조 방지 (`now-cms/now-cms-graphql-service-default-controller/.../CmsContentGraphQlInput.java:39-57`) — 서버 소유값 강제 + 소유권 정합성 검사
3. **파일 경로 traversal 다중 방어** — `now-cm/now-cm-webmvc-upload/.../AbstractFileDownController.java:133-165`(toRealPath+startsWith+isRegularFile), `now-ncf/now-ncf-parser/.../ZipArchiveDocumentProcessor.java:150-172`(zip-slip 명시 거부)
4. **SQL 인젝션 구조적 방어** — 전 조회 파라미터 바인딩, `dbquery/*.xml`에 `${}` 치환 0건
5. **상수시간 해시 비교** (`now-cm/now-cm-passwd/.../AbstractPasswordEncoder.java:231-236` `MessageDigest.isEqual`), 비밀 char[] 수명주기 관리 (`ClrUtil.clear`)
6. 계정 잠금 (`now-inter/common-impl/.../DefaultAuthInterService.java:181-206`), 세션 고정 방지 (`now-inter/security-impl/.../AbstractSecurityConfig.java:655-660`), `MaxQueryDepthInstrumentation(12)`
7. `CmsContentSchemaBaselineTest` — DBML↔DDL 갭을 테스트로 고정한 드문 사례
8. **Gradle 순환 의존 0건** (110+ 모듈 전수 DFS 검증), GraphQL↔Entity 컴파일타임 분리 (`GqlService<D extends CmmDTO.DTO>`), 도메인 `inter`의 기술 중립성

---

## 2. 평가 범위와 검증 수준

| 항목 | 값 |
| --- | --- |
| 기준 커밋 | `994f1e3325861c135dd7e4220b995ae92cc459ee` |
| 작업 트리 상태 | `?? aiworks/prompt/code-inspection.md` (미추적 1건, 본 조사 이전부터 존재 — **보존**) |
| 소스 수정 | **없음**. 소스 생성·의존성 변경·브랜치 생성·커밋·push·merge·Issue 등록/종료 전부 미수행 |
| 조사 모듈 | `now-cm`(31), `now-inter`(6), 9개 도메인(각 10~14), `now-mvc-server`(2), `now-ncf`(9), `now-ai`(1) |
| 코드 규모 | Java main 2,190파일 / 테스트 321파일 / Gradle 모듈 165개 |
| **실행 확인** | `:now-am:now-am-inter-default:test` → **9개 중 6개 실패**. `diff`(common.graphqls). `javap` + Hibernate 7.4.13 소스·바이트코드. `graphify query`. `grep`/`sed`/`find` 다수 |
| **미실행** | 루트 `test`/`build`(생성기가 소스를 덮어씀), `:now-cm:now-cm-gen:test`(쓰기 작업), 서버 기동(외부 DB·키 의존), 커버리지 측정, CVE 데이터베이스 대조 |
| 사용 도구 | `graphify`(보조 탐색), Hibernate 7.4.13 소스/바이트코드 직접 확인, `git log`/`git show`, `find`/`grep`/`diff`/`sed` |
| 제외 범위 | `now-cm-webui` JS 3,000여 개, `now-ncf` 파서 상세, `now-cm-crypto-bc` 구현부, `bin/`·`build/` 산출물, `now-cm-gen/source/**` 템플릿 산출물 전체(문서화 수준 검토) |

**표본 선택 근거.** 최고 위험 축(인가·권한·테넌트·생성기·빌드·REST 계약·비밀)은 전수 또는 핵심 파일 직독 + 레인 간 교차검증으로 확인했다. 파생 모듈은 대표 1개씩 추적했다. **모든 파일을 정독한 것은 아니다.**

**검사 방법 구분.** 아래 표에서 "정적 확인"은 코드·설정·호출 경로만으로 판정한 항목, "실행 확인"은 안전한 검증으로 실제 동작을 확인한 항목이다.

---

## 3. 주요 발견 상세

> 심각도와 확신도를 독립적으로 기록한다.
> 심각도: Critical(광범위한 침해·데이터 손실·격리 붕괴) / High(중요 기능·보안·무결성·운영 안정성 훼손) / Medium(특정 조건 결함·누적 부채) / Low(제한적 일관성·가독성·개발 편의).
> 확인 상태: 실행 확인 / 정적 확인 / 추가 검증 필요.

### D-01 — GraphQL/URL 인가가 fail-open: 미등록 경로는 통과

- **영역 / 심각도 / 확인 상태**: C / **High** / **실행 확인**
- **관련 파일·심볼·줄 번호**: `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java:47-51`
- **기대 동작 또는 적용 기준**: AM 리소스로 등록되지 않은 GraphQL operation은 **거부**되어야 한다 (보안 기본값 fail-closed).
- **확인한 실제 동작**: `check()`는 `getByResUrl(clientOid, requestPath)` 결과가 null이면 무조건 `return true` ("등록 되어 있지 않으면 통과"). GraphQL 경로는 `now-cm/now-cm-graphql-controller/.../GqlSchemaMappingAspect.java:113`이 `GQL:{typeName}.{field}` 형식으로 생성하는데, **시드 데이터 전체에 `GQL:` prefix 리소스가 0건**이다 (`grep -rn "GQL:" --include=*.sql` → 0). 따라서 GraphQL 인가는 사실상 **로그인 확인만** 동작하고 권한 확인은 없다.
- **발생 조건과 영향**: 모든 로그인 사용자가 임의 GraphQL Query/Mutation 호출 가능.
- **반대 근거·보상 장치 검토 결과**: `GqlSchemaMappingAspect`가 존재하고 `CmAccessChecker` 계약을 따른다 → **아키텍처 의도는 존재**. 단 fail-open 기본값이 이를 무력화한다. `a623090e2` 커밋(2026-06-21)에서 "리소스 없으면 통과"로 의도적으로 변경됨 — 즉 **의도된 선택이나 보안 기본값으로는 부적절**. 또한 `GqlSchemaMappingAspect`의 Bean 등록은 `now-mvc-server/now-admin-mvc-server/.../SecurityConfig.java:114-119` **한 곳뿐**이므로, 다른 서버에서 GraphQL 컨트롤러를 켜면 인가 계층이 아예 연결되지 않는다.
- **AI 기준 코드로 사용할 때의 확산 영향**: "인가 체크가 있다"로 오인하여 모든 신규 GraphQL API에 동일 패턴이 복제된다. 신규 operation은 **자동 허용**된다.
- **최소 개선안**: `resource == null` → `false`(deny). 단 이것만 하면 기존 미등록 operation이 전부 막히므로, 등록 데이터 선행 작업과 신규 경로 감사 로그가 함께 필요하다.
- **개선 완료를 판단할 검증 방법**: ① 미등록 operation 거부 테스트 ② `GQL:` 리소스 시드 데이터로 보호 대상 operation 등록 ③ 미등록 operation 목록 출력 리포트.

### D-02 — 관리자 권한이 클라이언트 파라미터로 결정

- **영역 / 심각도 / 확인 상태**: C / **High** / **정적 확인** (런타임 데이터셋 확인 필요)
- **관련 파일·심볼·줄 번호**:
  1. `now-inter/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java:153-157` — `isAdmin()` = 요청 파라미터 `isa_dm` 값이 `"Y"`인가로 결정
  2. `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultUserInfoInterService.java:21-30` — `role = isAdmin ? "ADMIN" : "USER"` → `roleList=["ADMIN"]`
  3. `now-inter/security-impl/.../SecurityAuthenticationProvider.java:111-113` — `roleList` → `SimpleGrantedAuthority("ROLE_ADMIN")`
  4. `now-inter/security-impl/.../AbstractSecurityConfig.java:281-291, 529` — `hasAnyRole("ADMIN")`로 `/`, `/adm/**`, `/graphql`, `/gpiq` 제어
  5. `now-cm/now-cm-webui/src/main/resources/templates/admin/loginForm.html:33`, `templates/cm/loginForm.html:32` — `isa_dm=Y` hidden input
- **기대 동작 또는 적용 기준**: 관리자 여부는 **서버 측 권한 데이터**로 결정되어야 한다.
- **확인한 실제 동작**: `isa_dm=Y`는 폼의 hidden input으로 **클라이언트가 자유롭게 조작 가능**하다. 서버 측에서 이 값을 검증하는 코드가 없다 — `DefaultAuthInterService.authenticate()`는 `AuthCheck.Request.isAdmin`을 **조회 없이 무시**한다. DB에 실제 역할 체계(`now_am_role`, `now_am_perm`)가 존재하고 `DefaultHttpLoginSuccessService.java:193`이 `amModelInterService.listRoles(userOid)`로 이를 조회하지만, **결과를 `userInfo`에 반영하지 않고 로그만 남긴다**. 즉 DB 역할 체계와 런타임 권한이 완전히 분리되어 있다.
- **발생 조건과 영향**: 비관리자 계정으로 `/mng/login/process`에 `isa_dm=Y`를 붙여 로그인 → `ROLE_ADMIN` 획득 시도. `checkAuth`가 동일 비밀번호를 사용하므로 **관리자 권한 획득 가능성**이 남는다.
- **반대 근거·보상 장치 검토 결과**: 보상 장치 2개가 **모두 비활성**이다. 2FA: `SecurityAuthenticationProvider.java:96` 설정 조회가 주석 처리되어 항상 `false`. IP 필터: `:139` `isAccess = true` 하드코딩, 실제 호출 주석 처리. 관리자/일반 계정이 `now_login_user_info` **동일 테이블**을 사용하므로 서버 측 "관리자 여부" 판정 로직이 존재하지 않는다.
- **AI 기준 코드로 사용할 때의 확산 영향**: "로그인 폼이 role을 정한다"는 패턴이 그대로 복제된다. `CmUserInfo.role`을 신뢰하는 다른 코드가 생기면 전부 확대된다.
- **최소 개선안**: `roleList`를 `amModelInterService.listRoles(userOid)` 결과로 **대입**하고, `isAdmin` 파라미터는 UI 분기용으로만 사용(권한 판정에서 제거). `ROLE_ADMIN` 부여는 DB 역할 기반으로만 한다.
- **개선 완료를 판단할 검증 방법**: ① 일반 계정에 `isa_dm=Y`로 로그인 → `/adm/**` 403 테스트 ② DB에 `SYS_ADMIN` 역할이 있는 계정만 `ROLE_ADMIN` 획득 테스트 ③ 2FA/IP 필터 설정 코드 복원 후 정책 테스트.

### D-03 — 루트 `build`/`test`가 소스 생성 테스트를 실행

- **영역 / 심각도 / 확인 상태**: I / **Critical** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-cm/now-cm-gen/build.gradle` — `test` 격리 설정 **없음**
  - `build.gradle:55-57` — `subprojects { apply plugin: 'java-library' }`가 전 서브프로젝트에 적용
  - `settings.gradle:51` — `:now-cm:now-cm-gen` include
  - `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/AbstractSourceGenTest.java:8-11` — `getBasePath()` = `/Users/nowone/nowworks` **절대경로 하드코딩**
  - `now-cm/now-cm-gen/src/main/java/com/nowone/cm/gen/source/SourceInfo.java:279-297` — `save()`의 쓰기 지점
- **기대 동작 또는 적용 기준**: `docs/manual/source-generation-workflow.md:64` "검증 명령은 소스를 변경하지 않아야 한다". `AGENTS.md` §11은 `./gradlew build`·`./gradlew test`를 지시한다.
- **확인한 실제 동작**: `now-cm-gen`에 `test { exclude ... }`/`onlyIf`/`enabled=false` 규칙이 **전혀 없다**. 따라서 루트 `./gradlew test`가 GenTest를 실행한다. 출력 경로는 `basePath + "/" + savePath` = `.../now-msa/<프로젝트>/...`로 **현재 저장소 자신**을 가리킨다. Worktree 환경에서는 **원본 저장소에 기록**된다.
- **발생 조건과 영향**: 루트 `test`/`build` 실행 시 저장소 소스가 생성·오염된다. CI를 이 저장소 그대로 구성하면 **빌드 단계가 소스를 덮어쓴다**.
- **반대 근거·보상 장치 검토 결과**: `AGENTS.md` §11과 `source-generation-workflow.md` §7.1이 **정면 충돌**한다. 문서 규칙에만 의존하고 코드 강제는 없다.
- **AI 기준 코드로 사용할 때의 확산 영향**: AI가 `AGENTS.md §11`을 따라 `./gradlew test`를 실행하면 **저장소 소스 대량 재생성/오염**. 가장 먼저 발생하는 사고 유형.
- **최소 개선안**: ① `now-cm/now-cm-gen/build.gradle`에 `tasks.named('test') { exclude '**/*GenTest*' }` 또는 `enabled=false` ② `getBasePath()`를 시스템 속성/환경변수 기반 상대경로로 ③ `AGENTS.md §11`에 금지 명시.
- **개선 완료를 판단할 검증 방법**: 루트 `./gradlew test` 실행 후 `git status`가 깨끗함을 확인하는 CI 체크.

### D-04 — 평문 자격증명·정적 키가 git 커밋 이력에 존재

- **영역 / 심각도 / 확인 상태**: C/I / **Critical** / **정적 확인** (값 미출력)
- **관련 파일·심볼·줄 번호**:
  - `gradle.properties:2-4` — 사내 Nexus URL(http), 사용자명, **비밀번호 평문**. `git ls-files`로 추적 확인. 사용처 `build.gradle:286-287`
  - `now-mvc-server/now-admin-mvc-server/src/main/resources/application.yml:77-78` — `custapp.yeksthash`(정적 암호키)·`custapp.bdskisv`(IV/시드) 평문. 동일 패턴 `now-corp/now-corp-webmvc-server/src/main/resources/application.yml:56-57`
  - `now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/key/impl/DefaultStaticKey.java:38-44` — **소스 내 32바이트 정적 키 배열**(클래스 주석이 "컴파일 산출물에서 키 추출 가능"이라 명시)
  - `now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/PortableKeyEncryptorTest.java:33-50` — 동일 키값 테스트 하드코딩
- **기대 동작 또는 적용 기준**: 비밀값은 저장소에 커밋되지 않고 외부에서 주입되어야 한다.
- **확인한 실제 동작**: 커밋 이력에 남으므로 **회전 없이는 무효화 불가**. `build.gradle:290` `allowInsecureProtocol=true`로 HTTP 평문 전송. 저장소의 정적 키 → `now_share_server_key`의 서버 개인키, `custapp.yeksthash`로 파생되는 정적 암호키까지 **저장소 접근자만으로 복호화 가능** → DB 유출 시 데이터베이스 컬럼 암호화 무력화.
- **발생 조건과 영향**: 빌드·배포 계정 노출, 데이터 암호화 키 노출.
- **반대 근거·보상 장치 검토 결과**: Jasypt 모듈(`now-cm/now-cm-crypto-jasypt`)은 존재하나 운영 설정에서 미사용. 외부 KMS/Vault 연동 없음.
- **AI 기준 코드로 사용할 때의 확산 영향**: "설정값은 yml에 평문" 관행이 템플릿·신규 모듈 전반에 전파된다.
- **최소 개선안**: 자격증명 외부화(환경변수/시크릿 저장소), **Nexus 비밀번호 즉시 회전**, 정적 키 외부화, 커밋 이력 정리(선택), 테스트 키 material 제거.
- **개선 완료를 판단할 검증 방법**: `git log -p` 검색으로 잔존 없음 확인, CI 비밀 스캔 게이트.

### D-05 — 핵심 계층 전부 무테스트

- **영역 / 심각도 / 확인 상태**: D / **High** / **정적 확인**
- **관련 범위**: 165모듈 중 **127개(77%) 테스트 0개**
  - `now-cm` 31개 중 17개: `now-cm-service`, `now-cm-repository`, `now-cm-token`, `now-cm-graphql-service`, `now-cm-webmvc`, `now-cm-webmvc-upload`, `now-cm-webui`, `now-cm-multi-tenant`, `now-cm-event`, `now-cm-event-spring`, `now-cm-restclient-service`, `now-cm-http-service`, `now-cm-web`, `now-cm-validator`, `now-cm-webmvc-boot`, `now-cm-security-cert-bc`, `now-cm-sns`
  - `now-inter` **6개 전부** (`common`, `common-impl`, `web-common`, `web-common-impl`, `security-impl`, `web-admin-impl`)
  - 모든 도메인의 `-persistence-jpa` (CMS만 12개 보유), `-graphql-service-default-controller` (cms·am만 보유), `-service-default` 다수
- **기대 동작 또는 적용 기준**: 계약 계층과 공통 모듈은 변경 영향이 넓으므로 최소한의 회귀 테스트가 존재해야 한다.
- **확인한 실제 동작**:
  - `@WebMvcTest`/`@WebGraphQlTest`/`@GraphQlTest` **전무**. `spring-security-test`·`spring-graphql-test`는 `now-mvc-server/now-admin-mvc-server/build.gradle:217,219`에 **선언만** 있고 미사용
  - `now-cm/now-cm-crypto-bc/src/test/.../PortableKeyEncryptorTest.java`가 `if (Arrays.equals(...)) println("Same!") else println("Defferent!")` — **어떤 결과든 통과**
  - `now-cm/now-cm-token-jwt/.../JwtTokenGeneratorTest.java` — assert 0개
  - **HEAD에서 기존 테스트가 이미 실패 중** (D-12 참조)
- **발생 조건과 영향**: 암호·JWT·테넌트 컨텍스트처럼 실패 시 사고가 큰 영역이 무검증. AI가 "테스트가 있다"는 근거로 이 모듈을 안전한 구현으로 오인.
- **AI 기준 코드로 사용할 때의 확산 영향**: 안전한 구현으로 오인 → 테스트 없는 신규 모듈이 동일한 형태로 추가됨.
- **최소 개선안**: `now-inter`·`now-cm` 계약 계층 스모크 테스트, 암호/JWT 테스트를 실제 assertion으로 교체, CI `test` 게이트.
- **개선 완료를 판단할 검증 방법**: `./gradlew test` 전체 통과(생성기 제외)를 CI 게이트로.

### D-06 — REST 영속성 표준이 문서에만 존재

- **영역 / 심각도 / 확인 상태**: A/J / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `docs/manual/architecture.md:730-918` — `AbstractRestMvcRepository`, `AbstractMvcRepositoryRestController`, `CorpCompanyRestRepository`, `CorpCompanyRestRepositoryController` 4종의 **약 200줄 코드 예시**
  - `docs/manual/architecture.md:509,518,559` — `AbstractMvcService`
  - `docs/architecture/module-structure.md:38` — `persistence-rest`·`persistence-rest-controller`를 **"필수 모듈"**로 명시
  - 실제 기반: `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractRestRepository.java:5`, `.../controller/AbstractRepositoryRestController.java:23`
- **기대 동작 또는 적용 기준**: `architecture.md:116` "DI만 바꾸면 JPA↔REST 교체 가능".
- **확인한 실제 동작**: 문서가 제시한 4종 클래스 **전부 부재**. `settings.gradle`에 `*-persistence-rest` include **0건**. `extends AbstractRestRepository` 검색 결과 추상클래스 2개뿐이며 **도메인 적용 사례 0건**. `now-cm-restclient-service`와 `now-cm-client`는 **어떤 라이브 모듈에도 의존되지 않음**(dead code).
- **발생 조건과 영향**: 시나리오 (c) "JPA 구현을 REST로 교체"가 **문서만으로 수행 불가**. → D-22가 이 결함을 결정적으로 강화.
- **AI 기준 코드로 사용할 때의 확산 영향**: AI는 없는 클래스를 생성하거나 저절로 계약을 만들어 어긋난다.
- **최소 개선안**: `architecture.md §4`를 실제 코드명으로 정정하거나 "계획(미구현)" 섹션으로 분리. `module-structure.md` 필수 모듈 목록에서 실제 미구현 2종 제거.
- **개선 완료를 판단할 검증 방법**: 문서의 클래스명 전수가 `find`로 존재 확인되는 스크립트를 CI에 추가.

### D-07 — 도메인 간 구현 모듈 의존

- **영역 / 심각도 / 확인 상태**: A / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-cms/now-cms-webmvc-server/build.gradle:69-70` — `now-flm:now-flm-service-default` + `now-flm:now-flm-persistence-jpa`를 구현체까지 의존
  - `now-cms/now-cms-service-default/build.gradle:43` — `testImplementation project(":now-cms:now-cms-persistence-jpa")` (서비스 구현체가 영속성 **구현체** 참조)
  - `now-am/now-am-persistence-jpa/build.gradle:40` — `implementation project(":now-hr:now-hr-persistence-jpa")` (잔존 의존, 소스에서 `com.nowone.hr` 참조 0건)
- **기대 동작 또는 적용 기준**: `architecture.md` §3.3 "inter Layer" — 도메인 간은 `inter` 계약만으로 접근.
- **확인한 실제 동작**: CMS 서버가 FLM **영속성 구현체까지** 조립 → CMS 배포가 FLM DB 스키마에 종속, 실패 격리 불가. `now-cms-service-default`의 test 역참조는 다른 8개 도메인에는 없는 **cms만의 ad-hoc 규칙**.
- **AI 기준 코드로 사용할 때의 확산 영향**: CMS를 신규 도메인 구현 참고 시 이 결합이 그대로 복제된다.
- **최소 개선안**: `FlmFileInterService` 조회 API를 확장해 inter 계약만으로 FLM 파일 소유권 검증이 가능하게 하고, CMS 서버에서 flm 구현 의존을 제거한다.

### D-08 — `now-flm`이 "신규 도메인 예시"로 문서화되었으나 기준 예제로 부적합

- **영역 / 심각도 / 확인 상태**: B/J / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `docs/architecture/module-structure.md:79-95` — §3.5.1 첫 예시로 `flm` 제시
  - `now-flm/now-flm-inter/src/main/java/com/nowone/flm/service/FlmFileInterService.java:10` — `package com.nowone.flm.service;` (inter 모듈인데 `service` 패키지 — 다른 7개 도메인은 `com.nowone.{d}.inter`)
  - `now-flm/now-flm-service-default/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java:205` — `// TODO 에러 처리 필요`
  - 테스트 2개만: `FlmBlockJsonCodecTest`, `FlmCanonicalIrPipelineIntegrationTest`
- **확인한 실제 동작**: **가장 위험한 모듈이 "최신 예시"로 제시되어 있다.**
- **AI 기준 코드로 사용할 때의 확산 영향**: AI가 flm을 베이스로 새 도메인을 만들면 무테스트·관례 위반·미완성 예외처리가 복제된다.
- **최소 개선안**: `module-structure.md`에서 flm을 "참고용"이 아닌 "특수 도메인"으로 명시하거나, CMS를 §3.5 첫 예시로 교체.

### D-09 — 규칙 위반 잔존 및 규칙-문서 간 모순

- **영역 / 심각도 / 확인 상태**: B/G / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-flm/now-flm-service-default/src/main/java/com/nowone/flm/service/ncf/DefaultFlmRechunkStore.java:18,47,53` — `AGENTS.md` §5 "서비스 계층에서 `TransactionTemplate` 직접 사용 금지" 위반 (main 소스 1건)
  - `AGENTS.md` §5.2 `var` 금지 위반 **main 9건** (now-ncf 7건, now-admin-ai-server 2건)
  - `AGENTS.md` §5.6 생성자 주입 네이밍 위반 **54건** (`protected final XxxRepository repository;`)
  - `docs/manual/architecture.md:521` — **`AGENTS.md` §5.6의 반대 패턴을 정답 예시로 제시**
  - 인터페이스 메서드 javadoc 누락 **113/406(27.8%)**
- **확인한 실제 동작**: 핵심은 규칙 위반이 아니라 **문서 간 모순**이다. `architecture.md:521`이 `AGENTS.md §5.6`의 반대 패턴을 정답 예시로 제시하므로, AI가 어느 쪽을 따를지 문서만으로 결정할 수 없다.
- **AI 기준 코드로 사용할 때의 확산 영향**: AI는 `architecture.md`의 구체적 코드 예시를 더 권위 있는 것으로 보고 따라붙인다 → 네이밍 규칙이 54곳에서 깨진 상태로 정착.
- **최소 개선안**: `architecture.md:521` 정정, `var` 9건 제거, 네이밍 54건 일괄 정정.

### D-10 — 기본 프로파일이 `test` + H2 인메모리 + `ddl-auto: create`

- **영역 / 심각도 / 확인 상태**: C/I / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-mvc-server/now-admin-mvc-server/src/main/resources/application.yml:16` — `spring.profiles.active: test`
  - 같은 파일 `:117` — `jdbc:h2:mem:nowone_db` / `:134` — `ddl-auto: create` / `:155-161` — H2 콘솔 `enabled: true` + `web-allow-others: true` + `path: /h2`
  - 동일 패턴이 `now-{am,cms,corp,ct,flm,hr,login,share,sync}-webmvc-server` 9곳 + `now-cm/now-cm-gen/project_template/.../application.yml`
  - `now-inter/security-impl/.../AbstractSecurityConfig.java:264-267` — `isActiveProfileTest()`가 프로파일 **이름 문자열**에 "test"/"local" 포함 여부로 판정
  - 같은 파일 `:309-311` — test 프로파일 `getPermitAllUrls`에 `/graphql`, `/graphiql`, **`/h2`** 포함 / `:334` — CSRF 무시 목록에 `/h2/**`
- **확인한 실제 동작**: 기본 프로파일이 `test`이므로 **프로파일 오버라이드를 빠뜨리면 H2 콘솔이 permitAll + CSRF 무시 + 원격 허용 상태로 공개 노출**된다. H2 콘솔을 통한 임의 JDBC/SQL 실행은 서버 계정 권한의 코드 실행으로 이어질 수 있다. 운영 프로파일(`prod`) 블록은 **주석 처리** 상태여서 활성화 절차가 없다. `isActiveProfileTest()`가 이름 문자열 기반 판정이라, 운영에서 프로파일 이름만 잘못 잡아도 test 분기(permitAll 확대·CORS 활성화·CSRF Cookie 저장소)로 전이된다.
- **AI 기준 코드로 사용할 때의 확산 영향**: "서버 띄우자" → H2 + 자동 DDL로 시작. 데이터 비영속, Graphiql·H2 콘솔 공개. 그대로 운영에 올리면 치명적.
- **최소 개선안**: ① 기본 `active`를 `prod`로, 프로파일별 `application-{profile}.yml` 분리 ② H2 콘솔을 `test` 프로파일 하위로 이동 ③ 운영 시 `ddl-auto: validate` ④ `isActiveProfileTest()`를 프로파일 이름이 아닌 명시적 플래그로 대체.
- **개선 완료를 판단할 검증 방법**: 프로파일별 기동 후 `/h2`·`/gpiq` 응답 404 확인, `ddl-auto` 값 검증.

### D-11 — 생성 템플릿의 재현 가능한 결함

- **영역 / 심각도 / 확인 상태**: B/J / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호** (`now-cm/now-cm-gen/src/main/resources/template/`):
  - `jpa_entity.txt:35-43` — **`@Version` 부재**. 저장소 전체 `@Version` grep 0건 → 낙관적락 체계 없음
  - `now-cm/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/.../JPAEntityGenerator.java:69-71` — non-String 컬럼에 `nullable`/`length` 미지정 → JPA 기본 `nullable=true`. **DBML `not null` INT/BIGINT가 재생성 시 nullable 하락**
  - `dto.txt:143,157,180,221` — `implements Serializable`인데 `serialVersionUID` 없음
  - `dto.txt:99-134` — DTO/Input에 `equals/hashCode` 없음 (`Id` 클래스만 존재)
  - `jpa_entity.txt:36` — JPA 엔티티에 `@Setter` 공개
  - `jpa_entity.txt:41` — `@Table`에 인덱스/유니크 제약 표현 수단 없음
  - `sql.txt:47,54` — 범용 템플릿이 `cmUser` 하드코딩
  - `now-cm/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/.../AbstractGraphQlSchemeGenerator.java:69-83` — 출력 경로 `now-cm/now-cm-webmvc-boot/src/main/resources/graphqlall` (**해당 디렉터리 부재**)
- **확인한 실제 동작**: `now-cm/now-cm-gen/src/main/java/com/nowone/cm/gen/source/SourceInfo.java:289-292`는 기존 파일을 **덮어쓰지 않고 조용히 return**한다. → "생성 성공처럼 보이지만 아무 변화 없음". 그런데 `docs/manual/source-generation-workflow.md:98`은 **"기존 파일 전체를 덮어쓴다"**고 기술한다 → **현재 코드와 반대**(`59422893e`에서 skip으로 변경됨). AI가 이 문서를 믿으면 과잉 precautions을 거쳐 실제로는 silent no-op을 만나 생성 안 된 상태를 오인한다.
- **추가**: `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/dto/DtoToGenInfo.java:12` — `Class<?> cls = null;` → `:16` `cls.getDeclaredFields()` **NPE**. 이 테스트는 루트 `test`를 깨뜨린다.
- **AI 기준 코드로 사용할 때의 확산 영향**: 템플릿 출력은 **모든 신규 엔티티에 복사된다**. non-String nullable 하락과 인덱스 누락은 **모든 생성 테이블에** 적용된다.
- **최소 개선안**: ① 템플릿에 `nullable`/`length` 반영 ② `@Version` 도입 여부 결정(DBML version 컬럼 없음 → 클라이언트 낙관적락 설계 필요) ③ `serialVersionUID`·`equals/hashCode` 추가 ④ `source-generation-workflow.md §7.2`를 실제 동작(skip)으로 정정 ⑤ `DtoToGenInfo` NPE 수정.
- **개선 완료를 판단할 검증 방법**: 템플릿 재생성 결과를 `CmsContentSchemaBaselineTest`와 대조하는 drift 테스트.

### D-12 — HEAD에서 기존 테스트 6건 실패

- **영역 / 심각도 / 확인 상태**: C/D / **High** / **실행 확인**
- **실행 명령**: `./gradlew :now-am:now-am-inter-default:test --offline --tests "com.nowone.am.inter.impl.DefaultAmAccessCheckerTest"`
- **실행 결과**: `9 tests completed, 6 failed`. FAIL: `check_shouldDeny_whenResourceIsMissing`, `check_shouldDeny_whenResourcePermsAreEmpty`, `check_shouldDeny_whenUserPermsAreEmpty`, `check_shouldDeny_whenPermissionListsDoNotIntersect`, `check_shouldAllow_whenPermissionListsIntersect`, `check_shouldAllow_whenResourceHasNoPermHash`
- **관련 파일·심볼·줄 번호**: 테스트 `now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java:62-69` (deny 기대) vs 구현 `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java:47-51` (allow)
- **확인한 실제 동작**: 테스트는 `resource == null` → **deny**를 기대하나 구현은 **allow**한다. `a623090e2` 커밋에서 fail-open으로 의도 변경되고 테스트는 미갱신되었다. 이는 단순 테스트 staleness가 아니라 **보안 정책 변경이 코드에만 반영**되었음을 증명한다.
- **AI 기준 코드로 사용할 때의 확산 영향**: AI가 테스트를 읽으면 "deny가 맞다"는 의도를, 구현을 읽으면 "allow가 맞다"는 판단을 학습한다. **기준 코드가 스스로 모순**한다.
- **최소 개선안**: 정책 결정(deny 권장) → 구현·테스트·`docs/reference/now-am/public-menu.md`를 한 방향으로 정합.
- **개선 완료를 판단할 검증 방법**: 모듈 테스트 그린 + `GqlSchemaMappingAspect` 연동 테스트 추가.

### D-13 — GraphQL 리소스 제한이 깊이만 있고 복잡도·배치 제한 없음

- **영역 / 심각도 / 확인 상태**: C/E / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/GraphQlConfig.java:31` — `new MaxQueryDepthInstrumentation(12)` 단 1개. `MaxQueryComplexityInstrumentation`·배치 리미트 없음
  - `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchInput.java:53` — `size` **상한 부재**
  - `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java:450` — `PageRequest.of(page, param.getSize(), sort)`로 그대로 전달
  - 같은 파일 `:466-479` — `list` 는 `needPage=false`면 `findAll(spec, sort)` **무제한 전체 조회**
  - `now-cm/now-cm-graphql-controller/.../AbstractBaseQueryGqlController.java:90-93` — GraphQL `list` 필드 진입점
- **발생 조건과 영향**: `size=1000000` 또는 `needPage=false` 요청으로 자원 고갈. `isAll` 입력도 존재(`SearchInput.java:56`).
- **보상 장치 검토 결과**: `open-in-view: false`(`application.yml:126`), `CmPayloadSizeLimitFilter`(기본 5MB), `CmGraphQlCryptoInterceptor`.
- **최소 개선안**: `SearchInput.Param.size` 상한(예 500) 강제, `list` 필드의 서버 상한 적용, 복잡도 인스트루멘테이션 추가.
- **개선 완료를 판단할 검증 방법**: 상한 초과 요청 거부 테스트.

### D-14 — 캐시 키에 테넌트 구분자 누락

- **영역 / 심각도 / 확인 상태**: C/E / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java:125` — `cacheId = HrConst.CacheKey.USER_ID_PREFIX + userId` (회사 구분자 없음)
  - `docs/db/dbml/hr.dbml` — `now_hr_user.user_id`에 DB 유니크 제약 없음
  - **대비(정상 패턴)**: `now-am/now-am-inter-default/.../DefaultAmModelInterService.java:100` — `compOid + ":" + ...` 접두어 사용
- **확인한 실제 동작**: L1 Caffeine가 JVM 전역이므로 동일 `user_id`를 쓰는 두 회사가 서로의 캐시를 읽는다. `AGENTS.md` §5.2의 캐시 키 규칙이 **am·share에만 실제로 적용**되고 hr은 반례가 된다.
- **AI 기준 코드로 사용할 때의 확산 영향**: AI가 기준을 결정하지 못하고, hr 패턴을 복제하면 크로스테넌트 캐시 오염이 발생한다.
- **최소 개선안**: hr에도 `compOid` 적용, `now_hr_user.user_id` 유니크 제약 추가 여부 결정.

### D-15 — 최상위 규칙 파일의 리소스 경로 2건 오류

- **영역 / 심각도 / 확인 상태**: F/J / **Medium-High** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `AGENTS.md` §7 — `now-cm/now-cm-webmvc-boot/src/main/resources/graphqlall` **부재**(`ls` → `messages`만). 실 위치는 `now-{domain}/now-{domain}-webmvc-server/src/main/resources/graphqlall` + `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall`
  - `AGENTS.md` §7 — `now-cm/now-cm-webui/src/main/resources/META-INF/resources/nowjs/2.0.0/base` **부재**. 실 위치 `.../META-INF/resources/webjars/nowjs/2.0.0/base`
  - `GLOSSARY-MAP.md:100,139` — 동일 오류를 재인용 (**두 문서가 서로를 인용하며 같은 오류를 재생산**)
  - `GLOSSARY-MAP.md:26-37` — 안내한 12개 도메인 GLOSSARY 경로 중 **11개 부재**. 실 위치는 `docs/specs/{domain}/GLOSSARY.md`. 읽기 순서 §4 전체가 무효
  - `now-cms/GLOSSARY.md`(1307줄) vs `docs/specs/now-cms/GLOSSARY.md`(634줄) — **2벌 존재, 내용 상이**
- **AI 기준 코드로 사용할 때의 확산 영향**: **AI의 첫 진입점 문서가 틀린 경로를 안내** → WebUI·GraphQL 작업 시작부터 경로 오인. "문서를 먼저 읽고 시작하라"는 프로젝트 규칙의 신뢰도를 훼손.
- **최소 개선안**: `AGENTS.md §7`·`GLOSSARY-MAP.md` 경로 정정, `now-cms` GLOSSARY 정본 지정, `docs/manual/README.md` 신규로 매뉴얼 인덱스 제공.

### D-16 — 공통 GraphQL SDL이 5벌 존재하며 이미 드리프트

- **영역 / 심각도 / 확인 상태**: F/J / **Medium** / **실행 확인(diff)**
- **관련 파일·심볼·줄 번호**:
  - `now-{corp,ct,hr,login,share}-webmvc-server/src/main/resources/graphqlall/common.graphqls` (각 60줄)
  - `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/common.graphqls` (72줄)
  - **diff 결과**: 5개 도메인 사본에 `isAll`/`isOrigin`/`isOr` 필드와 `StringMap`/`LongMap` 타입이 없음
  - `now-corp/now-corp-graphql-service/src/main/resources/graphql/` — 날짜 붙은 백업 파일 20여 개(`mvc.CorpGroup.graphqls.20250817_102541` 등). 실제 로딩 경로(`classpath:graphqlall/**/`)와 달라 **실행되지 않는 사본**
- **확인한 실제 동작**: `isAll`은 `SearchInput.Param`에 존재하므로(`SearchInput.java:56`) 도메인 서버 사본 기준으로는 **파라미터가 바인딩되지 않아 조회 결과가 누수될 수 있다**.
- **AI 기준 코드로 사용할 때의 확산 영향**: 임의의 사본을 "정본"으로 인식해 수정 → 다른 서버에서 무효.
- **최소 개선안**: 정본 1곳 지정(조립 서버), 5개 도메인 사본 제거 또는 자동 동기화, 백업 파일 정리.

### D-17 — DBML ↔ 엔티티 불일치가 8개 도메인에서 미점검

- **영역 / 심각도 / 확인 상태**: F/H / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsContentSchemaBaselineTest.java:29-40` — **스스로** DBML 갭 1건(`item_status` DBML `not null` vs `now-cm/now-cm-data-jpa/.../AbstractEntity.java:26-28`에 `nullable=false` 부재 → DDL이 NULL 허용)을 "범위 밖"으로 기록. 동일 클래스가 **CMS 1개 도메인에만 존재**
  - `docs/db/dbml/corp.dbml:80` — `group_id` nullable vs `now-corp/now-corp-persistence-jpa-entity/.../CorpGroupEntity.java:43-46` `@NotNull` + `nullable=true` **동시 지정**(모순)
  - `docs/db/dbml/corp.dbml:79` — `group_type VARCHAR(50)` vs 엔티티 `@Size(max=20)`
  - `docs/db/dbml/corp.dbml:100-102` — `(parent_oid, sort_order)` 유니크 인덱스가 엔티티에 없음
  - `now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/entity/AbstractTreeEntity.java:45-46` — `node_depth` `Integer` vs DBML `BIGINT`
  - `now-login/now-login-persistence-jpa-entity/.../LoginUserInfoEntity.java:50-53` — `user_id` `@Size(max=200)` vs 컬럼 50
  - `now-corp/now-corp-persistence-jpa-entity-schema/.../CorpGroupEntity.java:31-33` — `schema = "public_schema"` **누락**(같은 디렉터리의 Company/Schema는 보유) → 동일 FQCN 중복 클래스 위험
  - `docs/db/dbml-gen-baseline.json` — 61테이블 vs 현재 62, `now_cms_board`·`now_cms_cnt_board` 미반영, 폐기된 `now_cms_cnt_head` 잔존
- **확인한 실제 동작**: 드리프트 자동검출 수단이 없다. `dbml-sync.mjs`는 "DBML↔GenTest 선언"만 비교하고 `Entity.java` 참조 0건 → **코드↔DBML 드리프트 자동탐지 불가**.
- **AI 기준 코드로 사용할 때의 확산 영향**: `@Size`/`@Column` 불일치를 사소로 보고 동일 패턴을 확대한다.
- **최소 개선안**: `CmsContentSchemaBaselineTest` 패턴을 `now-cm-data-jpa` 공통 모듈로 승격해 9개 도메인 적용, baseline 재생성.

### D-18 — 컨벤션 강제 메커니즘 부재

- **영역 / 심각도 / 확인 상태**: G/I / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**: `.github/`에 `ISSUE_TEMPLATE`만 존재, **`.github/workflows/` 디렉터리 자체 부재**. `.gitlab-ci.yml`·`Jenkinsfile`·`docker-compose.yml`·`Dockerfile` **전무**. `build.gradle:62-70` — spotless+palantirJavaFormat 적용(플러그인 기본 동작으로 `build`에서 포맷 게이트는 작동하나 **PR 자동 게이트 없음**)
- **확인한 실제 동작**: AI가 만든 PR이 "빌드 안 되지만 로컬에서 안 돌려봄" 상태로 병합 가능하다. 생성 산출물이 포맷을 위반할 수 있어 **생성 직후 `build`가 `spotlessCheck`에서 실패**하는 함정(`.gitignore`의 생성기 타임스탬프 백업 삭제 규칙이 포맷/생성 산출물 커밋 이력을 시사).
- **최소 개선안**: `.github/workflows`에 `spotlessCheck` + `test`(생성기 제외) + 의존성 취약점 스캔.
- **개선 완료를 판단할 검증 방법**: PR이 미통과 시 차단되는지 확인.

### D-19 — 낙관적 락(`@Version`) 저장소 전무

- **영역 / 심각도 / 확인 상태**: H / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**: `grep -rn "@Version" --include=*.java` → **0건**. 엔티티·DBML 모두 version 컬럼 없음
- **부분 보상**: `now-cms/now-cms-persistence-jpa/.../CmsContentJPARepository.java:33-35` — `@Lock(PESSIMISTIC_WRITE)` + `CmsContentRepositoryLockTest`. CMS는 리비전 불변 설계로 충돌을 도메인 규칙으로 처리(`now-cms/now-cms-graphql-service-default-controller/.../CmsContentGraphQlInput.java:19-21` `draftRevOid` 충돌 검사에만 사용)
- **확인한 실제 동작**: CMS 밖 도메인에 동시성 제어 수단이 없다. `@Lock` 사용은 CMS 1건뿐.
- **AI 기준 코드로 사용할 때의 확산 영향**: 동시 수정 충돌 처리를 AI가自行 설계하게 유도. CMS의 `draftRevOid` 규칙은 도메인 특화라 복제 불가.
- **최소 개선안**: `@Version` 도입 여부 결정 (DBML 변경 → 별도 승인 절차 필요).

### D-20 — 운영 프로파일·배포 경로·관측성 부재

- **영역 / 심각도 / 확인 상태**: I / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**: actuator/micrometer/tracing/prometheus **모든 gradle·yml에서 0건** → 헬스체크·메트릭·트레이싱 전무. 배포 스크립트·Dockerfile 전무. `now-mvc-server/now-admin-ai-server/src/main/resources/application.yml:11,28` — `http://localhost:9000`/`8080` 하드코딩 기본값. 운영 프로파일 파일 부재
- **보상 장치 검토 결과**: `LogDataService` 기반 로그, MDC requestId/sessionId(`now-cm/now-cm-webmvc/.../CmRequestContextFilter.java:43-44`), `SessionInformationExpiredStrategy`
- **최소 개선안**: actuator 의존 + health/readiness 노출, 운영 프로파일 분리, 배포 정의서 작성.

### D-21 — 도메인 서버 9개는 기능 없는 껍데기

- **영역 / 심각도 / 확인 상태**: A/I / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-corp/now-corp-webmvc-server/build.gradle:45` — `//implementation 'org.springframework.boot:spring-boot-starter-graphql'`, `:70-71` — graphql 의존도 주석 처리. `security-impl` 의존 **0건**(9개 전부)
  - 실제 엔드포인트 수: corp/hr/login/am/ct/share/sync/flm **각 0개**, cms만 2개(`now-cms/now-cms-webmvc-server/.../CmsPreviewTokenValidateController.java`)
  - 9개 모두 `server.port: 9201` **동일**, `application-display-name: "nowone SSO Web Server"`도 동일, 패키지·메인 클래스도 모두 `com.nowone.NowWebmvcServerApplication` → **동시 기동 불가, 서비스 식별 불가**
  - `spring.application.name`이 **어느 yml에도 없음**(grep 0건)
  - `now-mvc-server/now-admin-ai-server`도 **8021**로 admin 서버와 **포트 충돌**
  - `now-sync/now-sync-inter`, `now-sync/now-sync-inter-default` — **Java 소스 0개**(빈 모듈인데 `settings.gradle`에 포함)
  - `now-cms/now-cms-inter-default` — **어떤 런타임 서버에도 포함되지 않음**(grep `now-cms-inter` → 자기 참조 2건만) → CMS의 공개 계약이 배포되지 않음
- **확인한 실제 동작**: **실제 구동 가능한 단일 앱은 `now-admin-mvc-server` 하나**(11개 도메인 인프로세스 조립). 멀티모듈 구조지만 **독립 배포·장애 격리가 가능한 MSA는 아니다**.
- **AI 기준 코드로 사용할 때의 확산 영향**: AI가 `now-corp-webmvc-server`를 "도메인 독립 서버"로 오인 → 독립 배포 가능한 아키텍처로 잘못 학습. `architecture.md`의 "MSA" 표현이 이를 뒷받침한다.
- **최소 개선안**: ① 9개 껍데기 서버의 의도(scaffolds/폐기) 확정 ② 확정 전 문서에서 "MSA 독립 배포 가능" 표현 정정 ③ 포트 중복 해소 ④ `now-cms-inter-default` 조립 추가(또는 CMS inter 제거).

### D-22 — REST 어댑터의 클라/서버 계약 불일치: 문서의 핵심 서사가 실제로는 동작 불가

- **영역 / 심각도 / 확인 상태**: A/J / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - 클라 `now-cm/now-cm-restclient-service/.../AbstractRestClient.java:267-270` — `count(CmmDTO.Request<SearchParam>)`
  - 서버 `now-cm/now-cm-restclient-service/.../controller/AbstractRepositoryRestController.java:97-99` — `count(CmmDTO.Request<SearchInput.Param>)`
  - `getFirst`/`list`/`listWithPage`도 동일(`AbstractCmRestClient.java:50,71,75` ↔ 서버 `:79,85,91`)
  - `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchParam.java` — **setter 0개**, `getParams()` 부재, 전 필드 `final` → **Jackson 역직렬화 불가**
  - `now-cm/now-cm-cmm/.../CmmDTO.java:207-216` `toException()` — `errorCode` enum을 버림
  - 클라 `AbstractRestClient.java:76-83` `RSOCKET_ERROR` vs 서버 `AbstractRestController.java:31-40` `REST_ERROR` — 같은 실패에 서로 다른 코드 (RSocket은 이 저장소에서 미사용 — 잔존 명명)
  - 로컬 `now-cm/now-cm-service/.../abst/AbstractCmService.java:45-110`(`@Transactional`) vs 클라 `AbstractCmRestClient.java:58-61` — 원격은 트랜잭션 경계가 서버 프로세스로 이동
  - 정렬 해석 `AbstractJPAAdapter.java:405-433` `toSort` — JPA 어댑터 내부에만 존재
- **기대 동작 또는 적용 기준**: `architecture.md:116` "DI만 바꾸면 JPA↔REST 교체 가능".
- **확인한 실제 동작**: 클라가 `SearchParam`을, 서버가 `SearchInput.Param`을 받는다. `SearchParam`은 Jackson 역직렬화 자체가 불가능하므로 **이 REST 경로는 한 번도 실행된 적이 없다**. 게다가 에러 enum 손실, 트랜잭션 경계 이동, 정렬 해석 상실이 겹친다.
- **AI 기준 코드로 사용할 때의 확산 영향**: ① "`persistence-rest`를 추가해 DI로 교체" → 존재하지 않는 모듈 + **구현해도 조용히 실패** ② "`inter-default`를 원격 API로 교체" → 직렬화 계약부터 재설계 필요.
- **최소 개선안**: ① `SearchParam` 직렬화 계약 확정(불변 객체이므로 `@JsonCreator` 또는 `SearchInput.Param` 단일 사용) ② 클라/서버를 `SearchInput.Param`으로 통일 ③ `errorCode` enum 보존 ④ `RSOCKET_ERROR`→`REST_ERROR` 명명 정정 ⑤ 트랜잭션 경계 차이를 계약에 명시.
- **개선 완료를 판단할 검증 방법**: **실제 HTTP 왕복 통합 테스트 1개.** 현재는 이것이 없기에 어떤 변경도 검증 불가.

### D-23 — `now-inter/common`이 도메인 비종속이 아님 (계층 역전)

- **영역 / 심각도 / 확인 상태**: A/G / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-inter/common/build.gradle:42-48` — **6개 도메인의 cmm 계약 + share inter 계약**에 의존(`now-corp-cmm`, `now-ct-cmm`, `now-hr-cmm`, `now-am-cmm`, `now-login-cmm`, `now-share-inter`)
  - 같은 파일 `:33` — `implementation "org.springframework:spring-context"` → **계약 모듈이 Spring에 의존**
  - `now-inter/common-impl/build.gradle:46-50` — 5개 도메인 inter 계약에 의존 → **도메인 inter 계약이 "common" 구현의 하위 provider로 역전**
  - `now-inter/common/.../abst/AbstractPasswordInterService.java:4-7` — 계약 모듈 안에 구현 로직(`CryptoService`, `Validator` 참조)
  - 개념 중복: `now-inter/common/.../inter/AuthCodeInterService.java:9`(`common.dto.AuthCode`) vs `now-share/now-share-inter/.../ShareAuthCodeInterService.java:5`(`ShareAuthCode.DTO`) → `now-inter/common-impl/.../DefaultAuthCodeInterService.java:16,29`가 share에 위임
- **확인한 실제 동작**: `now-inter/common`은 "공통 계약"이 아니라 **도메인 inter를 다시 감싼 facade**다.
- **AI 기준 코드로 사용할 때의 확산 영향**: "`now-inter/common`에 공통 계약을 추가하고 재사용" → 모든 도메인의 rebuild 트리거 + 계층 역전 고정.
- **최소 개선안**: `now-inter/common`을 진짜 도메인 비종속으로 축소(도메인 DTO 참조 제거), 도메인별 inter로 개념 이관.

### D-24 — `now-cm-webui`가 75개 도메인 화면을 "공통" 모듈에 흡수

- **영역 / 심각도 / 확인 상태**: A/B/J / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-cm/now-cm-webui/src/main/resources/templates/admin/` — **75개 파일**(`adminAm*`·`adminCms*`·`adminCorp*`·`adminHr*`·`adminFlm*`·`adminShare*`·`adminCt*`·`adminSync*`·`adminLogin*`)
  - `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/pagejs/` — 도메인별 9개 디렉터리
  - `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/info/` — 도메인별 9개 디렉터리
  - `now-cm/now-cm-webui/build.gradle` — **어떤 도메인 모듈 의존성도 없음**(grep `project(` → 0)
  - 같은 파일 `:186-192` — minify 제외 목록이 **구 파일명 기준**(`**/corp/corp.gql.query.js`) → 실제 파일은 `corp.company.gql.query.js`라 **제외가 무효화**
  - `now-corp/now-corp-webmvc`, `now-hr/now-hr-webmvc` 등 — **소스 디렉터리 자체가 없음**(flm만 4개 액션 클래스 보유)
- **확인한 실제 동작**: 도메인 단위 배포하려면 화면을 공통 모듈에서 잘라내야 한다.
- **AI 기준 코드로 사용할 때의 확산 영향**: ① "도메인 화면은 도메인 모듈에 추가" → **그 위치가 존재하지 않음** ② "`now-cm`에 공통 로직 추가" → 공통이 이미 도메인 특정 코드로 오염.
- **최소 개선안**: UI 자산을 도메인 모듈로 이전(점진), `now-cm-webui`는 순수 공통 위젯만 보유, minify 제외 목록 갱신.

### D-25 — `now-cms-inter-default`가 어떤 런타임 서버에도 미포함

- **영역 / 심각도 / 확인 상태**: A / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**: `grep -rn "now-cms-inter" --include=build.gradle` → `now-cms-inter-default/build.gradle:35`, `now-cms-inter/build.gradle:7` **2건뿐**. `now-mvc-server/now-admin-mvc-server/build.gradle`에 CMS 의존은 `now-cms-service-default`·`now-cms-persistence-jpa`·`now-cms-graphql-service-default`·`-default-controller`·`now-cms-webmvc` **5개뿐**
- **확인한 실제 동작**: CMS의 **공개 계약(InterService)이 실제로는 배포되지 않는다.** 다른 8개 도메인은 모두 `*-inter-default`을 admin 서버에 포함한다.
- **영향**: `architecture.md` §3.3 "inter Layer — 다른 도메인 간 유일한 창구" 원칙이 **CMS에서만 깨진다**.
- **최소 개선안**: `now-admin-mvc-server/build.gradle`에 `now-cms-inter-default` 추가(또는 CMS inter 계약이 불필요하면 제거하고 문서 정정).

### D-26 — GraphQL 스키마의 3중 중복과 실제 사고 이력

- **영역 / 심각도 / 확인 상태**: F/J / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - ① 서버 SDL `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.content.graphqls`
  - ② JS 쿼리 `now-cm/now-cm-webui/.../base/info/cms/*.gql.query.js`
  - ③ UI 설정 `now-cm/now-cm-webui/.../base/info/cms/*.ui.info.js`
  - **사고 이력(코드에 남아 있음)**: `now-mvc-server/now-admin-mvc-server/build.gradle:228-242` — "실제로 #74~#82에서 도메인 operation이 추가되었으나 엔티티별 사본은 갱신되지 않아 **62개 operation이 GraphQL 런타임에 노출되지 않았다**". 주석은 단일 파일 SSOT를 권하나 **실제로는 cms만 12개 파일로 분리** → 주석과 reality 불일치
- **AI 기준 코드로 사용할 때의 확산 영향**: "엔티티별 파일로 관리" → **62 operation 유실 사고 재발**.
- **최소 개선안**: SDL 단일 SSOT 확정, JS 쿼리 문자열의 SDL 파생 도입(빌드 시 검증), 사고 이력을 문서화 정식으로 이동.

### D-27 — ModelMapper 빈이 웹 계층에 정의되고 JPA 계층이 주입

- **영역 / 심각도 / 확인 상태**: A/B / **Low** / **정적 확인**
- **관련 파일·심볼·줄 번호**: `now-cm/now-cm-data-jpa/.../AbstractJPAAdapter.java:102-124` — `modelMapper.map(...)` 자동 매핑. 빈 정의는 `now-cm/now-cm-webmvc-boot/.../AbstractCommonBeanConfig.java:58-60` — **웹 부트스트랩 계층**에 있고 persistence-jpa가 이를 주입. `docs/manual/architecture.md:711`은 "명시적 변환"을 원칙으로 적으나 실제 기본값은 자동 매핑. `now-am/now-am-persistence-jpa/.../AmPermJPAdapterRepository.java:27-54` — ModelMapper 10개 이상 인자 주입
- **최소 개선안**: ModelMapper 빈을 `now-cm-data-jpa`로 이동.

### D-28 — AI 서버의 커넥트 타임아웃 무제한

- **영역 / 심각도 / 확인 상태**: E/I / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-mvc-server/now-admin-ai-server/src/main/java/com/nowone/ai/stt/SttClient.java:33-38` — `factory.setReadTimeout(...)` 설정, **`factory.setConnectTimeout(...)` 주석 처리**
  - `now-mvc-server/now-admin-ai-server/src/main/java/com/nowone/ai/spring/config/AppConfig.java:27-31` — `ttsRestClient`는 **타임아웃 미설정** + `baseUrl("http://localhost:9001")` 하드코딩이 `application.yml:28`(`stopapi.base-url`)과 **불일치**
  - 재시도·서킷브레이커 **0건**(전체 grep: resilience4j/CircuitBreaker 없음)
- **확인한 실제 동작**: 연결 대상이 응답하지 않으면 커넥트가 무한정 대기 → 스레드·커넥션 고갈.
- **AI 기준 코드로 사용할 때의 확산 영향**: AI가 이 서버를 HTTP 클라이언트 참고 예제로 쓰면 **타임아웃 미설정 패턴**이 전파된다.
- **최소 개선안**: 양쪽 모두 connect/read timeout 설정, baseUrl 설정 일원화, 최소 재시도(지수 백오프) 도입.

### D-29 — GraphQL로 비밀번호 해시와 솔트 노출 [신규]

- **영역 / 심각도 / 확인 상태**: C / **Critical** / **정적 확인(엔드투엔 4단계 추적)**
- **관련 파일·심볼·줄 번호**:
  1. 스키마 `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/login/login.userinfo.graphqls:9-10, 35-36` — `password: String`, `passwordSalt: String`
  2. DTO `now-login/now-login-cmm/src/main/java/com/nowone/login/cmm/dto/LoginUserInfo.java:101,103,167,169`
  3. 해시가 채워지는 지점 `now-login/now-login-persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginUserInfoJPAdapterRepository.java:152-153` — `convertToDTO`가 `password`·`passwordSalt`를 그대로 채움
  4. 쿼리 진입점 `now-login/now-login-graphql-service-default-controller/.../LoginUserInfoQueryGqlController.java:31-35` → `AbstractBaseQueryGqlController.get/list`
- **기대 동작 또는 적용 기준**: 비밀값 필드는 API 응답에 포함되지 않아야 한다.
- **확인한 실제 동작**: `query { loginUserInfo { list { userId password passwordSalt } } }` → SHA-512 해시 + 솔트가 그대로 응답된다.
- **발생 조건과 영향**: 계정 해시 덤프 → 오프라인 크래킹(단일 라운드 SHA-512라 D-05 계열과 결합 시 심각). `/graphql`는 prod에서 `ROLE_ADMIN` 필요하나 **D-02로 무력화 가능** → 일반 계정 → 관리자 → 해시 덤프 경로가 완성된다.
- **반대 근거·보상 장치 검토 결과**: ① `GqlSchemaMappingAspect`의 필드 인가는 **무의미**(D-01/D-30) ② test 프로파일에서는 `/graphql` permitAll. **비밀 필드 마스킹·제외 계층이 존재하지 않는다.**
- **AI 기준 코드로 사용할 때의 확산 영향**: "엔티티 DTO를 GraphQL에 그대로 노출"이 `AbstractBaseQueryGqlController` **공통 패턴**이며, 비밀 필드 제외는 **스키마 수동 편집**이라 새 필드 추가 시 즉시 회귀한다. AI는 이 패턴을 모든 도메인에 재사용한다.
- **최소 개선안**: ① `LoginUserInfo.DTO`에서 `password`/`passwordSalt` **제거**(암호화 전 필요하면 내부 전용 DTO 분리) ② 스키마에서 필드 삭제 ③ 생성기 단계에서 `password`/`secret`/`token` 계열 필드를 SDL에서 자동 제외하는 규칙 도입.
- **개선 완료를 판단할 검증 방법**: ① `password` 필드가 SDL·DTO에 존재하지 않음 테스트 ② 전 도메인 SDL 대상 비밀 필드명 스캔 테스트.

### D-30 — URL/메뉴 인가 검사가 클라이언트 oid 불일치로 무효 [신규]

- **영역 / 심각도 / 확인 상태**: C / **High** / **정적 확인(수치 실측)**
- **관련 파일·심볼·줄 번호**:
  - `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java:32` — `@Value("${ssx.default.client.oid:client0001}")`
  - `grep -rn "ssx.default.client.oid" --include=*.yml` → **설정 0건** → 기본값 `client0001` 사용
  - `now-mvc-server/now-admin-mvc-server/src/main/resources/sql/h2/init-am-data.sql:44+` — `now_am_resource.client_oid` **70건 전부 `client001`**, `now_am_perm.client_oid` 5건 `client0001`
  - 같은 파일 `:142` — UPDATE가 `res_menu_0060`~`res_menu_0073`(cms 메뉴 1곳)만 `client0001`로 변경
- **확인한 실제 동작**: `getByResUrl("client0001", "/adm/corp-group")`는 **어떤 행도 못 찾음** → `resource == null` → **fail-open으로 통과**. 즉 D-01의 fail-open은 "설정 누락"이 아니라 **oid 값 어긋남으로 검사가 처음부터 조회 실패**인 이중 결함이며, URL 권한 검사는 사실상 **항상 허용**이다.
- **발생 조건과 영향**: 모든 URL/메뉴 접근 검사.
- **반대 근거·보상 장치 검토 결과**: `now-inter/web-admin-impl/.../DefaultAdminTemplateHtmlHttpAction.java:56-63`가 accessChecker를 호출하지만 결과가 항상 true. URL 레벨 `hasAnyRole("ADMIN")`만 실질 방어선이다(D-02로 무력화 가능).
- **AI 기준 코드로 사용할 때의 확산 영향**: "리소스 테이블 기반 권한" 모델을 학습한 AI는 oid 정합성 검증을 고민하지 않고 동일하게 복제한다.
- **최소 개선안**: ① 시드 `client_oid`를 `client0001`로 통일(또는 설정을 명시) ② `check()`가 조회 0건 시 **fail-closed + 감사 로그** ③ oid 정합성 회귀 테스트.
- **개선 완료를 판단할 검증 방법**: ① `now_am_resource.client_oid` 전량 `client0001` ② 보호 URL별 권한 거부/허용 매트릭스 테스트.

### D-31 — 2FA가 스텁 + 강제 비활성 + OTP 평문 로그 [신규]

- **영역 / 심각도 / 확인 상태**: C / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/AlwaysTrueTwoFactorInterService.java:12-21` — `@Service("alwaysTrueTwoFactorInterService")`, `checkValue()`가 **무조건 `return true`**, `:18`에서 **2FA 값을 평문 로그**
  - `now-inter/security-impl/.../SecurityAuthenticationProvider.java:93-100` — `isTowFactorCheck()`가 설정 조회 없이 항상 `false` → **2FA 요구 조건 자체가 없음**
  - `now-login/now-login-persistence-jpa-entity/.../LoginUserInfoEntity.java` — `two_factor_yn` 컬럼은 참조되지 않음
  - 같은 파일 `:16` — `TWO_FACTOR_VALUE`를 `char[]`로 캐스팅하나 provider는 `String`으로 넣음 → `ClassCastException` 경로 존재
- **확인한 실제 동작**: 클라이언트가 `tf_bol=Y`를 보내면 `checkTwoFactor()` → `twoFactorService.checkValue()` → **어떤 값이든 통과**. 2FA 값이 로그에 평문으로 남는다.
- **반대 근거·보상 장치 검토 결과**: 없음.
- **AI 기준 코드로 사용할 때의 확산 영향**: **"2FA가 있다"는 오해를 유발**하는 스텁이 정식 `@Service`로 등록되어 있다. 다른 모듈이 동일 인터페이스를 쓰며 보안 기능 보유로 오인. 평문 OTP 로그는 비밀값 로그 금지 원칙 위반.
- **최소 개선안**: ① 스텁 `@Service` 제거 또는 `@Profile("test")` 한정 ② `isTowFactorCheck` 설정 조회 구현 ③ `two_factor_yn` honored ④ OTP 로그 제거(마스킹).
- **개선 완료를 판단할 검증 방법**: ① 2FA 활성 계정 → 코드 요구 테스트 ② 잘못된 OTP 거부 테스트 ③ 로그에 OTP 값 미출현 검증.

### D-32 — `SearchParam` 컬럼명이 사용자 제어 → 해시 추출 오라클 [신규]

- **영역 / 심각도 / 확인 상태**: C/E / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/common.graphqls:50-62` — `input SearchParam { columnList:[SearchColumn] ... }`
  - `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchInput.java:212-228` → `SearchColumn(column, keyword, opType)`
  - `now-cm/now-cm-data-jpa/.../AbstractJPAAdapter.java:376-390` — `resolvePath` → `root.get(column)` (**임의 엔티티 속성 지정 가능**)
  - 같은 파일 `:405-433` — `toSort`도 동일하게 사용자 제어 컬럼을 사용
- **확인한 실제 동작**: `searchParam:{columnList:[{column:"password", opType:LIKE, keyword:"4b92%"}]}` → `pass_word` 컬럼에 LIKE 조건 적용 → 결과 존재/개수로 **해시 사전 탐색**. D-29보다 은밀.
- **반대 근거·보상 장치 검토 결과**: 값은 파라미터 바인딩 → **SQL 인젝션 아님**. JPA 속성명 검증에 걸린다. 문제는 "민감 컬럼을 필터·정렬 대상으로 쓸 수 있게 된다"는 점이다.
- **AI 기준 코드로 사용할 때의 확산 영향**: `SearchParam` 입력 스키마가 **전 도메인 공통**이므로, AI가 새 엔티티에 민감 필드를 추가해도 노출 범위를 자동으로 못 막는다.
- **최소 개선안**: ① `SearchColumn` 컬럼명 **화이트리스트**(엔티티별 노출 가능 컬럼 목록) ② `password`/`salt`/`secret` 계열 전면 차단 ③ 정렬도 동일 목록 적용.
- **개선 완료를 판단할 검증 방법**: ① `column:"password"` 요청 거부 테스트 ② 전 도메인 민감 컬럼 차단 테스트.

### D-33 — 관리자 IP 허용목록 검사 비활성 [신규]

- **영역 / 심각도 / 확인 상태**: C / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**: `now-inter/security-impl/.../SecurityAuthenticationProvider.java:126-145` — `boolean isAccess = true; // cmIpFilterJPAService.isAccess(...)` **주석 처리**, `defaultValue` 로직도 미사용
- **확인한 실제 동작**: 관리자 로그인 시 IP 판정이 **항상 true** → 내부망 Only 전제가 코드에서 보장되지 않는다. IP 필터 **기능 자체는 존재**(`share-ipfilter` 메뉴)하나 로그인 경로에 연결되지 않았다.
- **AI 기준 코드로 사용할 때의 확산 영향**: 주석 처리된 검사 블록은 그대로 복제되기 쉽다. "관리자 엔드포인트 = 사설망" 전제를 코드에서 보장하지 않는다.
- **최소 개선안**: IP 필터 서비스 배선 + 관리자 엔드포인트 IP 제한 정책 명확화.
- **개선 완료를 판단할 검증 방법**: 비허용 IP의 관리자 로그인 거부 테스트.

### D-34 — 로그인 성공/실패 감사 로그 미기록 [신규]

- **영역 / 심각도 / 확인 상태**: C / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**: `now-inter/security-impl/.../SecurityAuthenticationFailureHandler.java:129-130` — `// loginHistory(request, response, exception);` `// addAuditLog(request, response, exception);` **둘 다 주석 처리**
- **확인한 실제 동작**: Spring Security 로그인 경로에서 `LogDataService.LOGIN_HISTORY`·`AuditLogEvent.USER_AUTH`가 기록되지 않는다 → **brute-force 탐지·포렌식 근거 부재**. (`DefaultHttpLoginSuccessService`는 기록하지만 다른 경로)
- **최소 개선안**: 로그인 성공·실패 핸들러에서 감사 로그 기록 복원, 실패 횟수 집계.
- **개선 완료를 판단할 검증 방법**: 로그인 실패 시 `LOGIN_HISTORY` 행 생성 테스트.

### D-35 — 사용자 열거 [신규]

- **영역 / 심각도 / 확인 상태**: C / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-inter/common-impl/.../DefaultAuthInterService.java:39-42` — `USER_NOT_FOUND` 별도 코드
  - 같은 파일 `:170-232` — 잠금·잘못된 비밀번호 구분
  - `now-inter/security-impl/.../SecurityAuthenticationProvider.java:262` — `getCompOidByUser()`가 **비밀번호 검증 이전**에 `validateUser()` 호출 → 존재/잠금/휴면 상태를 먼저 드러냄
  - `now-inter/security-impl/.../SecurityAuthenticationFailureHandler.java:145-225` — 서로 다른 `errorId`를 리다이렉트 URL에 노출
- **보상 장치 검토 결과**: `ErrorMsgService.isSimple()` 설정으로 일반화 가능하나 **기본값 런타임 확인 필요**.
- **최소 개선안**: 존재/잠금/휴면/비밀번호오류를 **동일 응답**으로 통일.
- **개선 완료를 판단할 검증 방법**: 존재하지 않는 ID와 존재하는 ID의 **응답 바이트 동일성** 테스트.

### D-36 — 로그아웃 open redirect [신규]

- **영역 / 심각도 / 확인 상태**: C / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**: `now-inter/security-impl/.../SecurityLogoutSuccessHandler.java:65-68` — `request.getParameter(CmParam.REDIRECT_URL)` → `getRedirectStrategy().sendRedirect(request, response, redirectUrl)` **외부 도메인 검증 없음**
- **보상 장치 검토 결과**: 로그인 성공 핸들러(`SecurityAuthenticationSuccessHandler.java:111-117`)는 **세션 속성만** 사용 → 안전한 편. 두 경로의 처리 불일치가 문제.
- **최소 개선안**: 리다이렉트 대상을 상대경로로 제한 또는 허용 호스트 화이트리스트.
- **개선 완료를 판단할 검증 방법**: 외부 URL 파라미터가 무시되는 테스트.

### D-37 — 저장형 XSS: 관리자 메뉴 HTML 비이스케이프 [신규]

- **영역 / 심각도 / 확인 상태**: C / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/impl/AdminLTEPathNodeService.java:57, 66-69` — `path`·`title`·`icon`을 **원문으로 HTML 문자열에 삽입**(`href=\"" + cNode.getPath() + "\"`, `"<span class=\"title\" >" + cNode.getTitle() + "</span>"`)
  - `now-cm/now-cm-webui/src/main/resources/templates/fragments/adminlayout.html:132` — `th:utext="${navMenu}"`
- **확인한 실제 동작**: 메뉴 등록(`now_am_resource.res_name`·`res_url`) → HTML 조립 → `utext` → **임의 HTML/스크립트 실행**. `path`는 `href` 속성값으로 들어가 `\"` 이스케이프도 없음 → **속성 인젝션 가능**.
- **보상 장치 검토 결과**: CSP는 `object-src 'none'`만(`now-cm/now-cm-webmvc/.../CmCspFilter.java:14-24`) → 인라인 스크립트 차단 없음. 메뉴 편집 권한이 필요한 제한적 경로.
- **AI 기준 코드로 사용할 때의 확산 영향**: "HTML 조립 후 `utext`" 패턴이 다른 관리자 화면에도 복제된다.
- **최소 개선안**: Thymeleaf `th:text`(이스케이프) 사용, 또는 값 삽입 시 HTML 이스케이프 적용.
- **개선 완료를 판단할 검증 방법**: 메뉴 제목에 `<script>` 주입 시 이스케이프되어 렌더링되는 테스트.

### D-38 — 썸네일 경로 traversal 검증 누락 [신규]

- **영역 / 심각도 / 확인 상태**: C / **Medium** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-cm/now-cm-webmvc-upload/.../AbstractFileDownController.java:243-250` — `uploadPath.resolve(thumbnailPath()).toAbsolutePath().normalize()` 후 **바로 서빙**
  - 같은 파일 `:133-165` `resolveExistingFile()` — `toRealPath()`+`startsWith(realRoot)`+`isRegularFile` 3중 검사 (정상 경로)
- **확인한 실제 동작**: `thumbnailPath`에 `../`가 포함되면 업로드 루트 밖 파일이 서빙된다. `thumbnailPath`는 업로드 시 서버가 생성(`FileUploadInfo.createThumbnail()`)되어 DB 저장되므로 직접 통제 가능성은 낮으나, **DB 값 변조·마이그레이션 경로**에서 위험하다.
- **AI 기준 코드로 사용할 때의 확산 영향**: 같은 파일 안에서 보호된 경로와 미보호 경로가 공존 → AI가 "이 컨트롤러는 traversal을 막는다"고 학습.
- **최소 개선안**: 썸네일 경로도 `resolveExistingFile` 경유.
- **개선 완료를 판단할 검증 방법**: `../` 포함 thumbnailPath 거부 테스트.

### D-39 — JWT: `alg` 토큰 주도 · 알고리즘 고정 없음 [신규]

- **영역 / 심각도 / 확인 상태**: C / **Medium** / **정적 확인(단, 현재 런타임 미사용)**
- **관련 파일·심볼·줄 번호**:
  - `now-cm/now-cm-token-jwt/.../DefaultJwtTokenGenerator.java:269-296` — `signAlg = dataMap.get(JWK_ALG)` → 헤더·페이로드 병합 값 사용
  - 같은 파일 `:96-108` — `getData()`가 페이로드로 헤더를 덮어씀 → **페이로드의 `alg`가 우선**
  - 같은 파일 `:284` — `(long) dataMap.get(JWT_EXP)` **무검사 캐스팅**
  - `now-cm/now-cm-crypto/.../abst/AbstractCryptoService.java:168-179` — `getSignAlgorithm()`는 `RS256`/`PS256` 외 전부 `SHA1withRSA`로 강등
- **확인한 실제 동작**: `JwtTokenGenerator` 구현을 참조하는 **운영 코드 없음**(`now-cm-client`가 `JwtKey` 파싱 유틸만 사용) → **즉시 악용 가능성 낮음**
- **보상 장치 검토 결과**: `CryptoEnum.SignType.valueOf()`이 알 수 없는 alg에 대해 예외 → 500. 검증 키는 호출자 지정 서버 공개키로 고정 → **HMAC 키혼동은 현재 구조상 불가**. `nbf`/`iss`/`aud` 검증 없음.
- **AI 기준 코드로 사용할 때의 확산 영향**: **"이 저장소의 JWT 구현"으로 참조·재사용하면 alg 고정 없는 검증기가 전파**된다. AI가 "프로젝트가 JWT를 쓰니 이 모듈을 쓰자"로 오인할 가능성.
- **최소 개선안**: ① `alg` 서버 고정(허용 알고리즘 화이트리스트) ② 헤더의 alg를 신뢰하지 않고 **서버 설정값**으로 검증 ③ `exp` 타입 검증 ④ 미사용이면 모듈 제거 또는 명시적 deprecated.
- **개선 완료를 판단할 검증 방법**: alg=none·HS256 토큰 거부 테스트.

### D-40 — 세션 쿠키 `Secure` 미설정, remember-me 무동작 [신규]

- **영역 / 심각도 / 확인 상태**: C / **Low** / **정적 확인**
- **관련 파일·심볼·줄 번호**: `now-mvc-server/now-admin-mvc-server/src/main/resources/application.yml:8-11` — `server.servlet.session.cookie.name`만 지정, **`secure`/`same-site` 없음**. `now-cm/now-cm-webui/src/main/resources/templates/cm/loginForm.html:52-54` — remember-me 체크박스 vs `now-inter/security-impl/.../AbstractSecurityConfig.java:599-673` — **`rememberMe()` 설정 없음**
- **확인한 실제 동작**: TLS 종료 지점 설정 부재 시 세션 쿠키가 평문으로 전송될 수 있다. 체크박스는 UI만 있고 서버 측 토큰 발급이 없어 "로그인 유지"가 동작하지 않는다(보안상으로는 오히려 양호).
- **최소 개선안**: `cookie.secure`·`same-site` 설정, remember-me UI 제거 또는 서버 구현.

### D-41 — `http://` 사내 저장소 + `allowInsecureProtocol=true` [신규]

- **영역 / 심각도 / 확인 상태**: I / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**: `gradle.properties:2` — `http://192.168.11.9:8888/repository` / `build.gradle:288-290` — `allowInsecureProtocol=true`, 자격증명 평문 전송
- **확인한 실제 동작**: `gradle publish` 시 아티팩트·자격증명이 **평문 HTTP**로 전송 → 네트워크 sniffing으로 계정 탈취, **아티팩트 변조(공급망 공격)**
- **보상 장치 검토 결과**: 사내망 한정이면 부분적으로 감소. Gradle checksum은 유효하나 MITM 시 서명/해시도 탈취 가능.
- **최소 개선안**: HTTPS 전환, `allowInsecureProtocol` 제거, `verification-metadata.xml` 도입.
- **개선 완료를 판단할 검증 방법**: 빌드가 MITM 방어 모드로 통과.

### D-42 — 생성 템플릿의 서버가 보안 설정 없이 GraphQL 노출 [신규]

- **영역 / 심각도 / 확인 상태**: C/J / **High** / **정적 확인**
- **관련 파일·심볼·줄 번호**:
  - `now-cm/now-cm-gen/source/now-corp-mvc/now-corp-webmvc-server/build.gradle:45` — `starter-graphql` **활성**, `:69` — `graphql-service-default-controller` **활성**
  - 같은 파일 — `spring-boot-starter-security` **의존성 없음**, `SecurityConfig`/`GqlSchemaMappingAspect` 빈 **없음**
  - `now-cm/now-cm-gen/source/now-share-mvc/now-share-webmvc-server/build.gradle:45,69` — 동일
- **확인한 실제 동작**: 이 템플릿으로 생성된 서버 → `/graphql` 노출 → **인가 계층 부재** → 도메인 데이터 전체 조회/수정 가능
- **보상 장치 검토 결과**: `GqlSchemaMappingAspect` 빈 등록은 `now-mvc-server/now-admin-mvc-server/.../SecurityConfig.java:114-119`에만 존재 → **다른 서버가 GraphQL 컨트롤러를 켜면 인가가 자동 연결되지 않는다**.
- **AI 기준 코드로 사용할 때의 확산 영향**: **소스 생성 템플릿이 "보안 설정 없는 상태"로 배포되는 패턴.** AI가 `now-cm-gen` 템플릿을 따라 새 서버를 만들면 인증·인가 계층이 통째로 빠진다.
- **최소 개선안**: 템플릿에 `security-impl` 의존 + `SecurityConfig` 스켈레톤(인증 필터 + aspect 빈) 포함.
- **개선 완료를 판단할 검증 방법**: 템플릿 생성 서버의 `/graphql` 미인증 요청 거부 테스트.

---

## 4. 문서–구현 대조표

| 기준 문서·규칙 | 실제 구현 근거 | 판정 | 영향 | 정비 방향 |
| --- | --- | --- | --- | --- |
| `AGENTS.md` §7 graphqlall 경로 | 디렉터리 부재 | **불일치** | GraphQL 작업 시작점 오인 | 경로 정정 |
| `AGENTS.md` §7 nowjs 경로 | `.../webjars/nowjs/2.0.0/base` | **불일치** | WebUI 작업 시작점 오인 | 경로 정정 |
| `GLOSSARY-MAP.md` 12개 경로 | 11개 부재, 실위치 `docs/specs/` | **불일치** | 도메인 온보딩 전부 무효 | 갱신 + 정본 지정 |
| `architecture.md` REST 어댑터 4종 | 4종 전부 부재 | **불일치** | 시나리오(c) 수행 불가 | 정정/계획 분리 |
| `architecture.md` §2 "MSA", §116 JPA↔REST 교체 | 단일 JVM 모듈러 모노리스, 원격 어댑터 미구현 | **불일치** | **가장 오독되기 쉬운 지점** | 표현 정정 |
| `architecture.md` `AbstractMvcService` / `remove(ID)` / `Long count` / `now-admin-mvc-msa-server` | 전부 부재 또는 시그니처 불일치 | **불일치** | 컴파일 오류·탐색 실패 | 정정 |
| `architecture.md` §3.3 inter Layer | CMS만 `inter-default` 미조립 (D-25) | **부분 일치** | CMS 공개 계약 미배포 | 조립 추가/정정 |
| `architecture.md` "명시적 변환" | 실제는 ModelMapper 자동 매핑 (D-27) | **불일치** | — | 정정 |
| `module-structure.md` 필수 모듈 14종 | `persistence-rest` 2종 미구현 | **부분 일치** | 없는 모듈 생성 유도 | 제거/표기 |
| `source-generation-workflow.md` §7.2 덮어쓴다 | `SourceInfo.java:289-292` skip | **불일치(반전)** | silent no-op 오독 | 현재 동작으로 정정 |
| `source-generation-workflow.md` §7.1 루트 test 금지 | Gradle 강제 없음 | **코드 미강제** | 소스 오염 | Gradle 격리 |
| `source-generation-workflow.md` §3 DBML=SSOT | 드리프트 검출 수단 없음, baseline 불최신 | **부분 일치** | 8개 도메인 미점검 | 공통 baseline 테스트 |
| `AGENTS.md` §5 TransactionTemplate 금지 | `DefaultFlmRechunkStore.java:47` 위반 | **불일치** | 규칙 예시 오염 | 위반 제거 |
| `AGENTS.md` §5.2 var 금지 | main 9건 | **불일치** | ncf/ai 미적용 | 제거 |
| `AGENTS.md` §5.6 네이밍 | 54건 위반, `architecture.md:521`이 반대 예시 | **불일치 + 문서 간 모순** | AI 판단 불가 | 문서 우선 정정 |
| `AGENTS.md` §5.3 인터페이스 javadoc | 113/406(27.8%) 누락 | **부분 일치** | 신규 인터페이스 스타일 편차 | 일괄 보완 |
| `AGENTS.md` §5.7 SearchParam 우선 | JPA 저장소 `find*By*` 20건 전부 `@Query` 명시 → 파생쿼리 해석 0건 | **일치** | — | 유지 |
| `AGENTS.md` §5 compOid=비격리 | JPQL/인덱스/유니크 잔존 0건, 예외 3도메인만 유지 | **일치** | — | 유지 |
| `multi-tenant.md` §4 4단계 격리 | resolver는 Hibernate 7.4 `AbstractCommonBuilder:49` → `resolveTenantIdentifier()`로 **호출됨** | **부분 일치** | 문서 과소 설명 | 흐름 정확화 |
| `multi-tenant.md` 6곳 yml 설정 | Boot 4 `HibernateProperties`는 `ddlAuto`/`naming`만 바인딩 → `spring.jpa.hibernate.multi_tenancy` **무시**. admin 서버만 `JpaConfig.java:45-52` `HibernatePropertiesCustomizer`로 **Java 코드로 정상 등록** | **부분 일치** | 도메인 서버 8곳 무효 | yml 정정/코드 이관 |
| `db-naming-guide.md` §141 인덱스 명명 | 실제 `idx_now_am_resource_list` (테이블 prefix) | **부분 일치** | 관례 혼재 | 규칙 정정 |
| `webui-architecture.md` §82 JS 파일명 | `now.lib.common.js` 등 | **불일치(stale)** | 공통 JS 대상 오인 | 갱신 |
| `am_public_menu_policy.md` | `now_am_resource.client_oid` = `client001` 전량, 검사기는 `client0001` 조회 (D-30) | **불일치** | **URL 인가 무효** | oid 통일 + 정책 문서 정정 |
| `am_public_menu_policy.md` §3 코드·SQL 3곳 | `DefaultAmEntityHashService.java:171-173`, `db.query.common.xml:683,700` 불일치 | **불일치** | 공개 메뉴 구현 오인 | 정정 |
| `docs/manual/gradle.md` | `:now-admin-mvc-server:dependencyInsight` — 실제 `:now-mvc-server:now-admin-mvc-server:...` | **불일치** | 명령 즉시 실패 | 경로 수정 |
| **비밀 필드 GraphQL 노출** | `login.userinfo.graphqls:9-10`에 `password`/`passwordSalt` | **문서 부재** | **해시 덤프** | SDL·DTO에서 제거 |
| **2FA 정책** | `AlwaysTrueTwoFactorInterService` + `isTowFactorCheck` 항상 false | **문서 부재** | **2FA 무력화** | 프로파일 한정 + 실구현 |
| `AGENTS.md` §11 build/test 지시 | `source-generation-workflow.md` §7.1과 충돌 | **문서 간 충돌** | AI 판단 불가 | §11에 금지 명시 |

---

## 5. 테스트 공백과 필요한 검증

| 기능·위험 | 현재 검증 | 빠진 실패 시나리오 | 제안 검증 | 우선순위 |
| --- | --- | --- | --- | --- |
| **비밀번호 해시 노출** | 없 | `loginUserInfo { list { password passwordSalt } }` → 해시 반환 (D-29) | SDL·DTO에 `password`/`passwordSalt` 부재 테스트 + 전 도메인 비밀 필드 스캔 | **P0** |
| **GraphQL 인가** | mock AOP | 미등록 operation → 허용(D-01), oid 불일치로 검사 무효(D-30) | `@GraphQlTest` + 실제 체인, 보호 operation 매트릭스 | **P0** |
| **관리자 권한** | 없 | `isa_dm=Y`로 일반 계정 → `ROLE_ADMIN` (D-02) | 일반/관리 계정 로그인 후 `/adm/**` 접근 시험 | **P0** |
| **2FA** | 스텁 | 어떤 OTP든 통과(D-31), OTP 평문 로그 | 활성 계정 2FA 요구, 잘못된 OTP 거부, 로그 미출현 | **P0** |
| **민감 컬럼 필터** | 없 | `column:"password"` LIKE 오라클 (D-32) | 민감 컬럼 차단 테스트 | **P0** |
| **REST 어댑터 왕복** | **없음** | 클라 `SearchParam` vs 서버 `SearchInput.Param` 역직렬화 실패 (D-22) | 실제 HTTP 왕복 통합 테스트 1개 | **P0** |
| **암호 해시** | print-only | 단일 라운드 SHA-512 크래킹 (`AbstractPasswordEncoder.java:23`) | PBKDF2 배선 + 라운드트립 assertion | **P0** |
| **감사 로그** | 없 | 로그인 실패 시 `LOGIN_HISTORY` 미생성 (D-34) | 성공/실패 각 1건 행 생성 검증 | **P1** |
| **사용자 열거** | 없 | 존재/비존재 ID 응답 동일성 (D-35) | 응답 바이트 동일성 테스트 | **P1** |
| **open redirect** | 없 | `r_ul=https://evil` 리다이렉트 (D-36) | 외부 URL 무시 테스트 | **P1** |
| **저장형 XSS** | 없 | 메뉴 제목 `<script>` 주입 (D-37) | 이스케이프 렌더링 테스트 | **P1** |
| **경로 traversal** | 썸네일만 미보호 | `thumbnailPath=../` (D-38) | traversal 거부 테스트 | **P1** |
| **JWT alg** | print-only | alg=none·HS256 통과 (D-39) | 거부 테스트 | P2 |
| **테넌트 격리** | `now-cm-multi-tenant` 0 | 스키마 전환, 미존재 스키마, 커넥션 복원 | 3단위 회귀(스키마A→B→복원) | P2 |
| **영속 계층** | CMS만 12건 | 8개 도메인 JPA 쿼리·제약 | `CmsJpaTestSupport` 공통 승격 | P2 |
| **DBML↔DDL** | CMS 1건 | `item_status` nullable 등 8개 도메인 | 공통 baseline 테스트 | P2 |
| **동시성** | CMS 1건 | H2≠MariaDB 잠금 의미 | MariaDB Testcontainers | P2 |
| **외부 연동** | 웹훅 1건 | 타임아웃·부분실패·재시도 (D-28) | WireMock/MockWebServer | P2 |
| **생성 드리프트** | 없 | 재생성 결과 ≠ 현재 소스 | GenTest를 snapshot/diff 검증으로 전환 | P2 |

---

## 6. AI용 권장 구현과 사용 제한

### 6.1 변경 시나리오 3종 추적

**(a) 신규 엔티티 + 업무 기능 추가**

- **시작 문서**: `docs/manual/source-generation-workflow.md` §4 → `AGENTS.md` §5
- **예상 영향 파일**: `docs/db/dbml/{domain}.dbml` → `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/{dom}/mvc/{Domain}{Entity}GenTest.java` → `now-{d}-cmm/dto` → `now-{d}-persistence/*Repository` → `now-{d}-persistence-jpa/{Entity, *JPARepository, *JPAdapterRepository}` → `now-{d}-service{,-default}` → `graphql-service{,-default,-default-controller}` + `*.graphqls` → WebUI(`now-cm/now-cm-webui/.../base/info/<도메인>/*.js`, `templates/admin/*.html`) → 테스트
- **필요한 검증**: `:now-cm:now-cm-gen:compileTestJava` → 모듈 `compileJava` → 도메인 `test`
- **AI가 오해하기 쉬운 지점 (실제 경로 기준)**:
  1. `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/cms/mvc/CmsContentGenTest.java:38-56` — 클래스 1개에 `@Test`가 **7개**(`test_genDTO`/`test_genJPAEntity`/…). 문서 §4-4/§7.1의 "`--tests "<FQCN>"` 1회"를 따르면 **7개 파일이 동시 생성**되어 "엔티티당 수동 1회" 통제와 어긋남
  2. `.graphqls` 배치 위치 규칙 부재 — cms는 조립 서버(`now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/`), corp/hr/share는 도메인 모듈. AI는 50/50으로 추측
  3. `now-cms/now-cms-graphql-service-default-controller/.../CmsContentGraphQlInput.java` — GraphQL 입력 DTO가 컨트롤러 모듈에 별도 존재(§6 레이어 표에 미기재). SDL 수정 시 이 파일을 잊음
  4. **화면은 도메인 모듈이 아니라 `now-cm/now-cm-webui`에** 있음 (D-24). "도메인 모듈에 화면 추가"는 존재하지 않는 위치
  5. **비밀 필드를 SDL에 그대로 노출하는 관행** (D-29) — 신규 엔티티에 `password`류 필드를 넣으면 즉시 노출

**(b) 기존 업무 규칙 또는 데이터 필드 변경**

- **시작 문서**: `docs/manual/source-generation-workflow.md` §5 + §6 — **가장 명확한 문서**(GenTest 재실행 금지, 레이어 직접 수정 원칙이 분명)
- **예상 영향 파일**: DBML → `cmm/dto`(DTO·Input·Event) → `persistence-jpa/entity`(+`@Column`) → 어댑터 `convertToDTO`/`updateToEntity` → `graphql` SDL/컨트롤러 → UI info JS → 테스트
- **필요한 검증**: DBML↔코드 정합성(도메인별 수동 — `now-cms`만 `CmsContentSchemaBaselineTest` 보유), 도메인 `test`
- **AI가 오해하기 쉬운 지점**:
  1. `AGENTS.md` §11이 `./gradlew build`/`./gradlew test`를 지시 → `now-cm:now-cm-gen`이 `settings.gradle`에 포함되어 **루트 `test`가 GenTest를 실행**(D-03). 문서 §7.1과 정면 충돌
  2. `now-{corp,ct,hr,login,share}-webmvc-server/src/main/resources/graphqlall/common.graphqls`(60줄 사본)를 수정하면 실제 구동 서버(72줄 사본)에는 반영되지 않음 (D-16)
  3. `docs/db/dbml/{domain}.dbml` ↔ `now-{d}-persistence-jpa/entity` 간 타입 매핑 규칙이 문서에 없어 AI가 임의 결정

**(c) JPA 구현을 REST 구현으로 교체**

- **시작 문서**: `docs/manual/architecture.md` §4 "RestClient 어댑터 구현 표준" (723-918행)
- **결과**: 문서에 적힌 클래스(`AbstractRestMvcRepository`, `AbstractMvcRepositoryRestController`, `CorpCompanyRestRepository`, `CorpCompanyRestRepositoryController`)가 **전부 부재**. 실제 기반은 `now-cm/now-cm-restclient-service`의 `AbstractRestRepository`/`AbstractRepositoryRestController`이며 **도메인 적용 사례 0건**
- **가장 잘못될 지점**: `architecture.md:753-811`(클라이언트)·`823-890`(서버 컨트롤러) 코드 블록을 그대로 복사 → 컴파일 불가. 게다가 구현 계층 자체가 **클라/서버 계약 불일치**(D-22)로 즉시 실패
- **판정**: **이 시나리오는 현재 문서만으로는 수행 불가.** 생성기 경로는 `now-cm/now-cm-gen/src/main/java/com/nowone/cm/gen/source/generator/mvc/RepositoryRestControllerGenerator.java`에 있으나 어떤 문서도 이를 가리키지 않는다

### 6.2 실제 경로별 분류

| 실제 경로 | 분류 | 참고할 패턴 | 적용 조건·주의점 | 필요한 보완 |
| --- | --- | --- | --- | --- |
| `now-cms/**` 전체 | **기준 예제로 권장** | `CmsContentGraphQlInput`(입력 위조 방지), `CmsWebhookGuard`(순수 규칙), `CmsContentSchemaBaselineTest`, `CmsContentPubEventWorker`(명시적 회사 목록) | 유일하게 검증·인가·에러·트랜잭션·테스트를 모두 갖춘 도메인. `compOid` 비격리 원칙 준수 | 단, `now-cms-inter-default`는 미조립(D-25). CMS만 비밀 필드 미노출의 정본이 아님 |
| `now-cm/now-cm-data/**`(SearchParam·Criteria) | **기준 예제로 권장** | `JpaCriteriaSupport`(fail-fast 파서), `AbstractJPAAdapter`(fetch-join 페이징 금지, `SearchParam` 우선) | `size` 상한 부재(D-13), `isOrigin`이 **클라이언트 제어 가능**(`AbstractJPAAdapter.java:219`가 암호 원문 복호화를 켠다) — 민감 컬럼 노출 경로 확인 필요 | D-13 상한, D-32 화이트리스트, `isOrigin` 서버 소유화 |
| `now-cm/now-cm-graphql-controller/**` | **조건을 명시하면 사용 가능** | `GqlSchemaMappingAspect`(GraphQL 인가 AOP), `AbstractDataFetcherExceptionResolver`(HTML 인코딩 1회) | `GqlSchemaMappingAspect`는 **admin 서버에서만 Bean 등록**(D-01) → 다른 서버에선 무동작. `DefaultAmAccessChecker` fail-open + oid 불일치(D-30)와 결합 시 **무의미** | D-01/D-30 + Bean 등록 위치 통일 |
| `now-cm/now-cm-multi-tenant/**` | **조건을 명시하면 사용 가능** | `ScopedValue` 컨텍스트, `setSchema` 기반 스키마 전환(인젝션 없음), 전환 실패 fail-closed | resolver는 Hibernate 7.4에서 호출됨(`AbstractCommonBuilder:49`). 단 8개 도메인 서버의 yml 설정은 Boot 4에서 무효 → **admin 서버만 실제 동작** | yml 정정, 스키마명 화이트리스트, 복원 실패 시 폐기 |
| `now-cm/now-cm-passwd/**` | **개선 후 사용** | `PBKDF2PasswordEncoder`(salt 필수 명시, 600k 반복, char[] 소거), `MessageDigest.isEqual` 상수시간 비교 | 기본 `DefaultPasswordEncoder`는 **SHA-512 무salt**(`AbstractPasswordEncoder.java:23`)이고 `now-mvc-server/.../CryptoConfig.java:92`가 이를 기본 Bean으로 등록 → **PBKDF2는 구현만 있고 미배선** | 기본 인코더를 PBKDF2/Argon2로 교체 + `USER_PASSWD_ENCODER`/`ADMIN_PASSWD_ENCODER` 키 매핑 |
| `now-cm/now-cm-crypto/**` | **개선 후 사용** | `ClrUtil.clear` 비밀 수명주기, `CryptoService` 추상화 | `now-cm/now-cm-crypto/.../DefaultStaticKey.java:38-44`에 **소스 내 정적 키 하드코딩**(클래스 주석이 "컴파일 산출물에서 키 추출 가능"이라 명시) | 정적 키 외부화, Jasypt/Vault 연동 |
| `now-cm/now-cm-webmvc-upload/**` | **기준 예제로 권장**(부분) | `resolveExistingFile` 3중 검사(`AbstractFileDownController.java:133-165`), 업로드측 동일 패턴 | **썸네일 경로만 미보호**(D-38) — 같은 파일 안의 보호/미보호 공존 주의 | 썸네일도 `resolveExistingFile` 경유 |
| `now-cm/now-cm-gen/src/main/resources/template/**` | **기준 예제에서 제외** | (구조만 참고) | `@Version` 없음, non-String nullable 미반영, 인덱스/유니크/기본값 표현 불가, `serialVersionUID` 누락, 출력 경로 불일치 (D-11) | 템플릿 보완 후 재사용 |
| `now-cm/now-cm-gen/source/{now-corp-mvc,now-share-mvc,bds-test}` | **기준 예제에서 제외** | 없음 | 구(舊) 규칙(WebFlux/R2DBC/RSocket, `now-*-mvc-*` 명명). **보안 설정 없는 GraphQL 서버**(D-42). "새 도메인 생성 템플릿"으로 오인 위험 | 삭제/폐기 표기 |
| `now-cm/now-cm-restclient-service/**`·`now-cm-client/**` | **기준 예제에서 제외** | `AbstractRestClient`의 타임아웃 설정 패턴만 참고 | **클라/서버 계약 불일치로 동작 불가**(D-22). 두 모듈 모두 라이브 미의존(dead code) | 계약 재설정 + 왕복 통합 테스트 |
| `now-flm/**` | **기준 예제에서 제외** | `DefaultFlmRechunkStore`의 청크 페이징 패턴만 참고 | 테스트 2건, inter 패키지 관례 위반, `TODO 에러 처리 필요`, 서비스 계층 `TransactionTemplate` 위반 | 모듈 개편 |
| `now-am/**` (GraphQL 컨트롤러) | **기준 예제에서 제외** | `AmGraphQLAuthorizationTest`의 검증 방식만 참고 | 인가 fail-open + oid 불일치(D-01/D-30), `now-am-persistence-jpa` 테스트 0건 | D-01/D-30/D-12 |
| `now-login/**` | **기준 예제에서 제외** | `DefaultAuthInterService`의 계정 잠금 로직, `getByLoginId` 흐름만 참고 | **GraphQL SDL이 `password`/`passwordSalt` 노출**(D-29). 2FA 스텁(D-31) | D-29, D-31 |
| `now-hr`·`now-share`·`now-corp`·`now-ct`·`now-sync` | **개선 후 사용** | 각 도메인 `service`/`persistence` 계층 구조 | 영속 계층 테스트 0건, 캐시 키 규칙 불일치(D-14), `now-sync-inter` 빈 모듈 | 공통 테스트 인프라 |
| `now-cm/now-cm-webui/**` | **기준 예제에서 제외** | `gql.cm.js`의 `callGql()` 브리지, `cm.ui.crud.js` Grid 패턴만 참고 | **75개 도메인 화면이 공통 모듈에**(D-24). minify 제외 목록 구 파일명(무효). **HTML 문자열 조립 + `utext`**(D-37) | 도메인 모듈로 이전, `th:text` 사용 |

---

## 7. 개선 순서

### 7.1 기준 코드로 사용하기 전에 해결할 항목

| 항목 | 발견 ID | 기대 효과 | 영향 범위 | 선행 조건 | 완료 검증 방법 |
| --- | --- | --- | --- | --- | --- |
| 비밀번호 해시 GraphQL 노출 제거 | D-29 | 계정 해시 덤프 차단 | login 도메인 + 전 도메인 SDL 관행 | DTO·SDL 함께 수정 | SDL·DTO에 `password`/`passwordSalt` 부재 테스트 + 전 도메인 스캔 |
| 인가 fail-open + oid 통일 | D-01, D-30 | URL·GraphQL 권한 검사 실효화 | AM 전체 + GraphQL 전부 | deny/allow 정책 결정 + 시드 oid 통일 + `GQL:` 리소스 등록 | 보호 URL/operation 매트릭스 테스트 |
| 관리자 권한 서버 데이터화 | D-02 | `isa_dm` 조작 무력화 | 로그인·GraphQL 인가 | `listRoles`를 `roleList`에 반영 | 일반 계정 `isa_dm=Y` → 403 |
| 2FA 실구현 + 스텁 격리 | D-31 | 2FA 존재가 무의미하지 않게 | 로그인 전 계층 | `isTowFactorCheck` 설정 조회, `two_factor_yn` honored | 활성 계정 2FA 요구 + 잘못된 OTP 거부 |
| Gradle 레벨 생성기 격리 | D-03 | `./gradlew test`가 안전 | CI 도입의 전제 | 없음 | 루트 test 후 `git status` 깨끗함을 CI 체크로 |
| 자격증명·정적 키 회전/외부화 | D-04, D-33, D-41 | 커밋 이력 노출 리스크 제거 | 빌드·배포·암호 | Nexus 관리자 협조 | 비밀 스캔 게이트 + `git log -p` 잔존 없음 |
| 민감 컬럼 화이트리스트 | D-32 | 해시 추출 오라클 차단 | 전 도메인 조회 API | 노출 가능 컬럼 목록 정의 | `column:"password"` 거부 테스트 |
| 기본 프로파일 `test` 해제 | D-10 | H2·Graphiql 노출 방지 | 10개 서버 | 운영 프로파일 정의 | 프로파일별 `/h2`·`/gpiq` 404 |
| 생성 템플릿 서버에 보안 배선 | D-42 | 신규 서버가 무인증 GraphQL로 생성되지 않음 | 신규 도메인 | `SecurityConfig` 스켈레톤 작성 | 템플릿 생성 서버 `/graphql` 미인증 거부 |
| 문서 최상위 경로 정정 | D-15, D-16 | AI 진입점 신뢰 회복 | 전 도메인 | 정본 SDL 1곳 지정 | 문서-코드 참조 검사 CI |
| REST 계약 통일 또는 문서 전면 정리 | D-06, D-22 | 시나리오 (c) 오독 방지 | MSA 전환 판단 | 설계 결정 | 문서 클래스명 전수 `find` + (구현 시) HTTP 왕복 테스트 |

### 7.2 기준 코드의 신뢰성을 높일 항목

| 항목 | 발견 ID | 기대 효과 | 영향 범위 | 선행 조건 | 완료 검증 방법 |
| --- | --- | --- | --- | --- | --- |
| `now-cm`·`now-inter` 계약 계층 테스트 | D-05 | 공통 모듈이 안전한 참조 구현으로 기능 | AI 전 도메인 | 없음 | 모듈별 최소 스모크 테스트 |
| 암호/JWT 테스트 실체화 + PBKDF2 배선 | D-05, D-39 | 보안 모듈 검증 가능, alg 고정 | 로그인 전 계층 | `CryptoConfig` 배선 | 라운드트립·만료·alg=none 거부 assertion |
| 로그인 감사 로그 복원 | D-34 | brute-force 탐지·포렌식 근거 | 로그인 | 로그 집계 추가 | 성공/실패 각 1건 행 생성 검증 |
| 사용자 열거 방어 | D-35 | 계정 존재 판별 차단 | 로그인 | 응답 통일 | 존재/비존재 ID 응답 바이트 동일성 테스트 |
| open redirect 방지 | D-36 | 피싱 리다이렉트 차단 | 로그아웃 | 상대경로 제한 | 외부 URL 무시 테스트 |
| 저장형 XSS 방지 | D-37 | 메뉴 주입 차단 | 관리자 UI | `th:text` 전환 | 이스케이프 렌더링 테스트 |
| 썸네일 traversal 방지 | D-38 | 업로드 루트 밖 파일 서빙 차단 | 파일 다운로드 | `resolveExistingFile` 경유 | `../` 거부 테스트 |
| 관리자 IP 필터 배선 | D-33 | 내부망 Only 전제 코드 보장 | 관리자 로그인 | IP 필터 서비스 연결 | 비허용 IP 로그인 거부 테스트 |
| DBML↔DDL baseline 공통화 | D-17 | 8개 도메인 드리프트 탐지 | 전 도메인 DB | `now-cm-data-jpa` 공통화 | 도메인별 baseline 테스트 통과 |
| 템플릿 결함 보완 + 매뉴얼 §7.2 정정 | D-11 | 생성본 신뢰도 | 신규 엔티티 전부 | 생성기 변경 | 재생성 결과 baseline 대조 통과 |
| `now-flm` 기준 예제 제외 | D-08 | 최신 잘못된 예시 제거 | AI 신규 도메인 | 없음 | `module-structure.md` 갱신 |
| 규칙-문서 모순 해소 | D-09, D-27 | AI 규칙 해석 일관 | 전 모듈 | `architecture.md:521` 정정 | 위반 건수 0 |
| **"권한은 요청 파라미터로 결정 금지" 규칙 신설** | D-02, D-30 | 동일 패턴 재발 방지 | 전 도메인 + 신규 | 없음 | AGENTS.md 명문화 + 정적 검사 |
| **"비밀 필드는 SDL에서 제외" 규칙 신설** | D-29, D-32 | 재발 방지 | 전 도메인 | 없음 | 생성기 단계 강제 |
| CI 게이트 도입 | D-18 | 자동 검증 확보 | 전 저장소 | D-03 선행 | PR이 spotless+test 미통과 시 차단 |
| CMS inter 조립 정합 | D-25 | CMS 공개 계약 배포 | CMS + 호출 도메인 | 계약 필요성 확인 | admin 서버 컨텍스트 로드 테스트 |
| `now-inter/common` 도메인 비종속화 | D-23 | 계층 역전 해제 | 전 도메인 | 개념 이관 계획 | common이 도메인 cmm에 미의존 |
| UI 자산 도메인 이전 | D-24 | 도메인 소유권 확립 | WebUI 전부 | 점진 이전 계획 | `now-cm-webui`에 도메인 화면 0건 |
| 캐시 키 테넌트 규칙 통일 | D-14 | 크로스테넌트 캐시 오염 방지 | am/hr/share | `now_hr_user.user_id` 유니크 결정 | 동일 userId 2개 회사 시나리오 |
| GraphQL 리소스 제한 강화 | D-13 | 자원 고갈 방지 | GraphQL 전체 | `size` 상한 결정 | 상한 초과 거부 테스트 |
| HTTP 클라이언트 타임아웃 정비 | D-28 | 커넥트 고갈 방지 | AI 서버 | baseUrl 일원화 | 타임아웃 미설정 0건 |

### 7.3 장기적으로 개선할 항목

| 항목 | 발견 ID | 기대 효과 | 영향 범위 | 선행 조건 | 완료 검증 방법 |
| --- | --- | --- | --- | --- | --- |
| `@Version` 도입 | D-19 | 낙관적락 기반 동시성 제어 | 전 도메인 DB | DBML 변경 → 별도 승인 | 동시 수정 충돌 테스트 |
| 도메인 서버 9개 정리 | D-21 | 배포 단위 명확화 | 배포 topology | scaffolds/폐기 의도 확정 | 실제 구동 앱 수와 문서 일치 |
| 관측성(actuator·micrometer) | D-20 | 운영 감지 가능 | 전 서버 | 프로파일 분리 | health/readiness 노출 확인 |
| GraphQL SDL 단일 SSOT + JS 쿼리 파생 | D-26 | 62 operation 유실 재발 방지 | GraphQL 전체 | SSOT 선정 | SDL↔JS 필드 대조 자동 검증 |
| `dbml-sync.mjs` 엔티티 비교 모드 | D-17 | DBML→코드 회귀 자동 감지 | 생성 체계 | 비교 로직 구현 | drift 시 CI 실패 |
| 매뉴얼 인덱스(`docs/manual/README.md`) | D-15 | 컨텍스트 효율 | AI 탐색 비용 | 없음 | 매뉴얼 진입점 표 존재 |
| ModelMapper 빈 계층 이동 | D-27 | JPA 단독 재사용 | now-cm-data-jpa | 없음 | 빈 정의가 영속 계층에 존재 |
| 의존성 정리(jasypt·opensaml2·graphql-java-tools) | D-39 비고 | 유지보수·공급망 위험 감소 | 빌드 | 버전 검토 | 의존성 스캔 통과 |

---

## 8. 실행 기록과 남은 확인

### 8.1 실행한 명령

| 명령 | 대상 | 결과 |
| --- | --- | --- |
| `git log --oneline -3` / `git status --porcelain` / `git rev-parse HEAD` | 기준 커밋·트리 상태 | `994f1e3325861c135dd7e4220b995ae92cc459ee`, 미추적 1건(`aiworks/prompt/code-inspection.md`) 보존 |
| `./gradlew :now-am:now-am-inter-default:test --offline --tests "com.nowone.am.inter.impl.DefaultAmAccessCheckerTest"` | AM 인가 단위 테스트 | **BUILD FAILED — 9 tests completed, 6 failed** (코드 결함, D-01/D-12) |
| `graphify query "인증 인가 흐름 로그인 세션 처리"` | 그래프 보조 탐색 | 정상 실행(201 노드). 결론은 소스로 재확인 |
| `javap` + Hibernate 7.4.13 소스/바이트코드 추출 | 멀티테넌트 resolver 호출 경로 | `AbstractCommonBuilder:49` → `resolveTenantIdentifier()` **호출 확인**. "미호출" 주장은 **불입증으로 판정** |
| `diff` (common.graphqls 2종) | SDL 사본 드리프트 | 5개 도메인 사본이 `isAll`/`isOrigin`/`isOr` 누락 (D-16) |
| `grep`/`sed` — `login.userinfo.graphqls` · `LoginUserInfoJPAdapterRepository` · `LoginUserInfo.java` | D-29 해시 노출 4단계 | **엔드투엔 확인** |
| `grep -o "'client[0-9]*'" init-am-data.sql` (리소스/퍼미션 분리 집계) | D-30 oid 불일치 | resource **70건 `client001`**, perm 5건 `client0001` → 검사 무효 |
| `sed` — `AlwaysTrueTwoFactorInterService` · `DefaultStaticKey` · `AdminLTEPathNodeService` · `adminlayout.html` · `AbstractFileDownController` · `SecurityLogoutSuccessHandler` · `SecurityAuthenticationFailureHandler` · `AbstractGlobalRestExceptionHandler` · `DefaultJwtTokenGenerator` · `SttClient` · `AppConfig` | D-31~D-41 | 전 항목 **직접 확인** |
| `grep -c "public void set" SearchParam.java` | 역직렬화 가능성 | **0개** + `getParams` 부재 → Jackson 역직렬화 불가 (D-22) |
| `grep`/`find`/`ls` 다수 | REST 계약, inter 의존, webui 흡수, sync 빈 모듈, cms-inter 미조립 | D-22~D-25 근거 확보 |

### 8.2 미실행한 항목과 사유

| 항목 | 사유 |
| --- | --- |
| `./gradlew test` / `build` (전체) | `:now-cm:now-cm-gen:test`가 소스를 실제 경로에 생성·덮어씀 → **금지** (D-03의 부작용을 재현할 위험) |
| `:now-cm:now-cm-gen:test --tests <FQCN>` | 생성·쓰기 작업. 승인 범위 밖. 도구는 존재하나 실행 금지 |
| 서버 기동(`bootRun`) | 외부 DB·키 pair·운영 프로필 의존. H2 인메모리라도 멀티테넌트/DDL 부작용을 트리거 |
| DB 무결성·동시성 실측 | 운영 DB 접근 금지. H2 결과는 MariaDB와 다름 |
| 커버리지 측정 | 미수행 → **수치 제시하지 않음** |
| CVE 데이터베이스 대조 | 공식 권고 미접근 → **CVE 식별자 미인용**. 유지보수 상태만 지적 |

### 8.3 추가 승인 또는 정보가 필요한 항목

1. **D-01 / D-30 정책 결정** — fail-open 유지 vs deny 전환. deny 시 미등록 GraphQL operation이 일시 차단되므로 시드 등록 선행 필요. `client_oid` 통일 방향(`client0001` vs `client001`) 결정
2. **D-02 설계 결정** — 관리자 판정 기준(AM 역할 DB / 별도 admin 플래그 / 별도 사용자군)
3. **D-29 설계 결정** — `password`/`passwordSalt`를 SDL에서 제거할지, 마스킹 DTO를 신설할지
4. **D-31 설계 결정** — 2FA 구현 범위 및 프로파일 분리 방식
5. **D-04 / D-33 / D-41 Nexus 회전** — 사내 인프라 관리자 승인, 정적 키 로테이션 대상 식별
6. **D-10 운영 프로파일** — 실제 운영 DB·계정·키 필요
7. **D-19 `@Version`** — DBML 변경 → 별도 승인 절차 (Task Tiering MEDIUM 이상)
8. **D-21 도메인 서버 9개** — scaffolds 유지/폐기 의도 확정
9. **D-22 REST 계약** — `SearchParam` 직렬화 방식 확정 후에만 구현 논의
10. **D-23 `now-inter/common` 정리** — 개념 이관 범위 결정

### 8.4 조사하지 못한 부분 (최종 결론에 반영)

- `now-cm-webui` JS 3,000여 개, `now-ncf` 파서 상세, `now-cm-crypto-bc` 구현부 — **미정독**. 해당 영역의 결함 가능성은 남아 있다
- 다중 서버 동시 기동·장애 격리·수평 확장 — **배포 정의가 저장소에 없어 검증 불가**
- 실제 운영 DB 스키마의 DBML 일치 여부 — **접근 금지로 미검증**. D-17은 코드 측 불일치만 확인
- `now_am_resource`의 실제 `GQL:` 행 존재 여부, `ssx.default.client.oid` 운영 값 — **런타임 미확인**. D-30은 **시드 데이터 기준**으로 확정이며, 운영 데이터에 `GQL:` 행이 등록되어 있다면 D-01의 영향은 완화된다(단 fail-open 기본값은 잔존)
- `now-cm-gen` 템플릿 44개 전수 — D-11은 대표 8개만 정독
- 멀티테넌트 커넥션 풀 스키마 오염 — `hikari.schema` 미설정을 **정적 확인**했으나 런타임 재현 미실시
- `now-cm-webui` minify 제외 목록 무효화(D-24)의 실제 번들 영향 — 빌드 미실행으로 미확인
- JWT 모듈의 실제 사용처 — **운영 참조 0건**으로 확인했으나, 배포된 별도 아티팩트에서의 사용 가능성은 미확인

---

## 9. 결론 요약

`now-msa`는 **구조적 뼈대는 건전한 모듈러 모노리스**이며, `now-cms` 영역은 검증·인가·에러·트랜잭션·테스트를 갖춘 좋은 참조 구현을 제공한다. 그러나 **보안 통제의 배선 공백이 넓고**, **문서가 구현보다 앞서 있어** AI가 그대로 따라 하면 위험한 패턴이 전파된다.

**따라서 현재 판정은 "개선 후 재평가"다.** 7.1의 11개 항목이 해결되면 기준 코드베이스로 사용해도 무방한 구조가 될 수 있으나, **그 전까지는 `now-cms`만 권고 예제로 명시적으로 제한**하고 나머지 도메인·공통 모듈·생성 템플릿은 "기준 예제에서 제외"로 안내해야 한다. 또한 `AGENTS.md` §5에 **"권한은 요청 파라미터로 결정 금지"**, **"비밀 필드는 SDL에서 제외"** 두 규칙을 신설하여 재발을 구조적으로 막아야 한다.
