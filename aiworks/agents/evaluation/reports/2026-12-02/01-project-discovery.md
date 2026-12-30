# Stage 01. 프로젝트 구조 및 기준 조사 결과

| 항목 | 내용 |
|---|---|
| 평가 회차 | 2026-12-02 |
| 평가 단계 | 01 (프로젝트 구조 및 기준 조사) |
| 평가 대상 | 전체 저장소 (`all`) |
| 평가 일시 | 2026-12-02 |
| 기준 브랜치 | `devel` |
| 기준 커밋 | `7aa7e4ebdb4d3c21efdd7a4b4f318d9572c0b9a3` (2026-12-02 00:59:16 +0900, "CmContentWindow를 ui25d.content 에 추가") |
| 작업 트리 상태 | 클린 (미커밋 변경 0건, 단일 Worktree `C:/dev/works/now-msa`) |
| 검토 수준 | 전수 검색(문서 존재·Gradle 구성·의존성 선언) + 표본 상세 검토(대표 build.gradle·설정 파일). 빌드·테스트 미실행 |
| 평가 상태 | COMPLETED |

---

## 1. 단계 종합 결론

- now-msa는 **122개 Gradle 프로젝트**로 구성된 모놀리식 멀티모듈 저장소다. 유일한 실행·배포 단위는 `:now-mvc-server:now-admin-mvc-server`이며, 전 도메인 구현체를 조립하는 단일 Spring Boot 앱이다. 멀티프로젝트 구조를 독립 배포 MSA로 판단하지 않는다.
- 의존성 중심축 3개: ① 전 도메인이 `now-cm` 공통 기반(32개 모듈)에 의존, ② `:now-inter:common`이 전 도메인 `-cmm`에 의존하는 허브, ③ `now-admin-mvc-server`가 전 도메인 구현체를 조립.
- 프로젝트 규칙·매뉴얼 문서 체계는 상당히 정비되어 있으나, **문서와 실제 Gradle 구성의 불일치**(`now-ai` 잔존, `webserver`/`persistence-rest` "필수 모듈" 미존재, GLOSSARY 경로 불일치)와 **CI·빌드·배포 문서 부재**가 확인되었다. 이는 AI 기준 코드베이스 관점에서 문서 신뢰성 저하 요인이다.
- 상세 코드 품질·보안 평가는 후속 단계(02~06)로 넘긴다. 본 단계는 구조 조사 단계로 품질 점수를 부여하지 않는다.

## 2. 저장소 기본 정보

| 항목 | 결과 |
|---|---|
| 저장소 경로 | `C:/dev/works/now-msa` |
| 브랜치 | `devel` |
| 기준 커밋 | `7aa7e4ebdb4d3c21efdd7a4b4f318d9572c0b9a3` |
| 작업 트리 상태 | 클린 (미커밋 변경 0건) |
| JDK | toolchain 요구 25 (루트 `build.gradle:81-87`). 로컬 실행 java는 Temurin 21.0.4 (`JAVA_HOME=C:\dev\jdk\jdk21`), 별도 `C:\dev\jdk\jdk25` 존재하나 toolchain 실제 탐지·사용 여부는 미확인(빌드 미실행) |
| Gradle | Wrapper 9.1.0 (`gradle/wrapper/gradle-wrapper.properties:3`) |
| 주요 기술 스택 | Spring Boot 4.1.2 / Spring 7.0.10 / Spring Security 7.1.2 / Spring Data 4.1.2 / Hibernate 7.4.1 / spring-graphql 2.0.6 / graphql-java-tools 14.0.1 / Jackson 3.1.5 / H2(테스트) (`build.gradle:125-270`) |
| Version Catalog / Convention Plugin | 없음. 버전은 루트 `ext{}` 하드코딩, 공통 설정은 `subprojects{}` 처리 (`build.gradle:55-123, 125-270`) |

## 3. 문서 목록 (§9.2)

| 문서 | 존재 | 주요 내용 | 확인 상태 |
|---|---|---|---|
| `AGENTS.md` (루트) | O | 승인 게이트, Task Tiering, Hyper-Waterfall, Git/Worktree, 문서 정책, 도메인 표 | 상세 확인 |
| `now-cm/AGENTS.md` | O | 3줄 수준의 역할 기술 | 확인 |
| `now-inter/AGENTS.md` | O | 존재 확인, 본문 세부는 Stage 02에서 반영 예정 | 부분 확인 |
| 그 외 하위 AGENTS.md | X | 없음 (위 3개가 전부) | 전수 검색 |
| `docs/manual/architecture.md` (1,374줄) | O | Core/Contract → Impl → Persistence → GraphQL → Entry 계층, Interface-First·Strict Layering·inter 3원칙 | 상세 확인 |
| `docs/architecture/module-structure.md` (185줄) | O | 모듈 접미사 표준(cmm/service/service-default/inter/inter-default/persistence/persistence-jpa/graphql-*/webmvc/webserver) | 상세 확인 — 실제 구성과 불일치 있음(§8 F-01-002) |
| `docs/manual/source-generation-workflow.md` (104줄) | O | DBML=데이터 SSOT, GenTest 수동 1회, `test`/`build` 일상 실행 금지, `compileTestJava` 권장 | 상세 확인 |
| `docs/architecture/multi-tenant.md` (325줄) | O | 기본 단일 스키마, 테넌트=스키마 전환, `comp_oid` 금지(corp/ct/login 예외) | 상세 확인 |
| `docs/architecture/webui.md` (549줄) | O | 4계층(templates/pagejs/ui/info), `nowjs/2.0.0/base` | 상세 확인 |
| `docs/manual/persistence-jpa-guide.md` (1,331줄) | O | `AbstractJPAAdapter`/`SearchParam` 표준 | 상세 확인 |
| `docs/db/naming.md` (339줄) | O | DB 명명 규칙 | 확인 |
| 기타 manual | O | am_public_menu_policy, webui_custom/flow/screen_build_guide, knowledge-foundation-typedb-guide | 존재 확인 |
| `GLOSSARY-MAP.md` (루트) | O | 도메인별 GLOSSARY 위치·읽기 순서 | 상세 확인 — 지시 경로와 실제 불일치(F-01-002) |
| 도메인별 GLOSSARY.md | 부분 | 실제: `docs/specs/{am,cms,corp,hr,inter,login,share}/GLOSSARY.md` + `now-cms/GLOSSARY.md`. GLOSSARY-MAP이 지시하는 `now-{domain}/GLOSSARY.md` 다수 부재 | 전수 검색 |
| `docs/db/dbml/*.dbml` | O | 9파일, 테이블 62개 (am 10, cms 13, corp 3, ct 3, flm 11, hr 5, login 5, share 9, sync 3) + `dbml-gen-baseline.json` | 확인 |
| ADR (`docs/adr/`) | O | 13건 (hr 7건, login 6건, 도메인별 번호 중복 존재) | 존재 확인 |
| `aiworks/agents/` 운영 문서 | O | domain.md, issue-tracker.md, issue-template.md, triage-labels.md, evaluation/* | 존재 확인 |
| 빌드·배포 문서 | X | 전용 문서 없음. 빌드 명령은 `AGENTS.md §11`뿐. 루트 `README.md`는 1줄 | 확인 (F-01-003) |
| Git/Worktree 가이드 | O | `AGENTS.md §8` 내장 (브랜치 표, `../wt/task{issue}/now-msa`) | 상세 확인 |
| CI 설정 | X | `.github/workflows` 부재 (ISSUE_TEMPLATE만 존재) | 확인 (F-01-003) |

## 4. 전체 Gradle 프로젝트 목록 (§9.3)

총 122개. 도메인별 반복 패턴: `now-X-{cmm,service,service-default,inter,inter-default,persistence,persistence-jpa,graphql-service,graphql-service-default,graphql-service-default-controller,webmvc}` (+ corp/ct/login만 `persistence-jpa-entity`, `persistence-jpa-entity-schema`).

| Gradle 경로 (도메인) | 실제 경로 | 프로젝트 수 | 유형 | 주요 책임 | 소속 도메인 |
|---|---|---|---|---|---|
| `:now-cm:*` (cmm, action, validator, passwd, crypto, crypto-bc, crypto-jasypt, cache, security-cert-bc, web-http-client, token, token-jwt, client, sns, data, data-jpa, event, event-spring, graphql, graphql-service, graphql-controller, restclient-service, repository, service, multi-tenant, http-service, web, webmvc, webmvc-upload, webmvc-boot, gen, webui) | `now-cm/*` | 32 | 공통 기반·프레임워크 / 공통 유틸리티 / 소스 생성기(`gen`) / WebUI(`webui`) / 테넌트 인프라(`multi-tenant`) | 전 도메인 공통 라이브러리 | 공통 기반 |
| `:now-inter:*` (common, common-impl, web-common, web-common-impl, security-impl, web-admin-impl) | `now-inter/*` | 6 | 공통 계약 + 인증·인가 구현 | cross-domain inter 계약, Spring Security 기반 인증/인가, 관리자 웹 inter | 공통 inter |
| `:now-am:*` | `now-am/*` | 11 | 도메인 계약/업무/Persistence/GraphQL/WebMVC | 역할·퍼미션 | am |
| `:now-cms:*` | `now-cms/*` | 11 | 동일 패턴 | 콘텐츠 관리 | cms |
| `:now-corp:*` (+entity/schema) | `now-corp/*` | 13 | 동일 패턴 + entity | 회사·법인 정보 (테넌트) | corp |
| `:now-ct:*` (+entity/schema) | `now-ct/*` | 13 | 동일 패턴 + entity | 회사별 클라이언트 (테넌트) | ct |
| `:now-hr:*` | `now-hr/*` | 11 | 동일 패턴 | 사용자·조직 그룹 | hr |
| `:now-login:*` (+entity/schema) | `now-login/*` | 13 | 동일 패턴 + entity | 로그인 | login |
| `:now-share:*` | `now-share/*` | 11 | 동일 패턴 | 공유 정보 | share |
| `:now-mvc-server:now-admin-mvc-server` | `now-mvc-server/now-admin-mvc-server` | 1 | 실행 서버 | 전 도메인 조립 단일 Spring Boot 앱 (유일 배포 단위) | 실행 서버 |

settings.gradle 미포함(빌드 대상 외): `now-cm/now-cm-gen/source/{bds-test,now-corp-mvc,now-share-mvc,project_template}/*`.

구조적 상위 프로젝트(aggregator-only)는 없으며 루트 `build.gradle`이 공통 설정을 담당한다.

## 5. 프로젝트 의존성 (§9.4)

중심축 3개:

| 프로젝트(축) | 직접 의존 | 소비 프로젝트 |
|---|---|---|
| `now-cm-cmm` | (없음) | 거의 모든 모듈 (도메인 `-cmm` 포함) |
| `now-cm-data` | cmm | data-jpa, repository, service, graphql-service, gen, webmvc |
| `now-cm-repository` | data | data-jpa, service, restclient-service, 도메인 -persistence |
| `now-cm-service` | data, repository | graphql-service, webmvc, restclient-service, 도메인 -service |
| `now-cm-data-jpa` | data, repository | 도메인 -persistence-jpa, *-entity |
| `now-cm-graphql-controller` | cmm, data, graphql, graphql-service | 도메인 -graphql-service-default-controller |
| `now-cm-webmvc` | http-service, service, web | 도메인 -webmvc, security-impl, web-*-impl |
| `now-cm-webmvc-boot` | cache, webmvc | now-admin-mvc-server |
| `now-cm-multi-tenant` | cmm | now-admin-mvc-server |
| `now-cm-gen` | cmm, data | 직접 소비 없음 (개발 도구) |
| `now-cm-webui` | (없음, 리소스 전용) | now-admin-mvc-server |
| `:now-inter:common` | `now-cm:{action,cache,cmm,crypto,data,validator}` + `now-{am,corp,ct,hr,login}-cmm` + `now-share-inter` | 전 도메인 inter·구현 (허브) |
| `:now-inter:security-impl` | `now-cm:{crypto,passwd,service,webmvc}` + common, web-common | 서버 SecurityConfig |
| `:now-inter:web-common-impl` | `now-cm:{service,sns,webmvc,webmvc-upload}` + web-common + am/login-inter | 서버 공통 웹 |
| `now-admin-mvc-server` | 전 도메인 구현체 + `now-inter` 5개 + `now-cm` 핵심 (`build.gradle:76-152`) | 최종 조립 |

도메인 특이사항:

- `corp`/`ct`/`login`만 `persistence-jpa-entity(-schema)` 보유 (`settings.gradle:72-73,110-111,124-125`).
- `am`은 `hr`, `share`에 의존; `hr`·`am`·`cms`·`share`는 `now-share-inter`/`now-inter:common` 교차 의존.
- `now-login-graphql-service-default` → `now-inter:common` → 전 도메인 `-cmm` 경로 존재 → **순환 의존 위험 지점** (실제 컴파일 성립 여부는 Stage 02 확인 대상).

## 6. 논리적 도메인 (§9.5)

| 도메인 | 구성 프로젝트 수 | 주요 책임 |
|---|---|---|
| 공통 기반 (now-cm) | 32 | 공통 라이브러리, WebMVC/GraphQL/REST client, 캐시·암호화·이벤트·테넌트, WebUI 리소스, 소스 생성기 |
| 공통 inter (now-inter) | 6 | 도메인 간 공개 계약 + 인증/인가 구현 |
| am | 11 | 역할·퍼미션 |
| cms | 11 | 콘텐츠 관리 |
| corp | 13 | 회사·법인 정보 (테넌트) |
| ct | 13 | 회사별 클라이언트 (테넌트) |
| hr | 11 | 사용자·조직 그룹 |
| login | 13 | 로그인 |
| share | 11 | 공유 정보 |
| 실행 서버 (now-mvc-server) | 1 | 전 도메인 조립·배포 |

## 7. 실행 애플리케이션 (§9.6)

| 실행 프로젝트 | 포함 도메인 | 실행 방식 | 배포 단위 |
|---|---|---|---|
| `:now-mvc-server:now-admin-mvc-server` (main: `com.nowone.NowAdminMvcServerApplication`) | 전 도메인 + now-inter + now-cm | `bootJar` 활성, `java -jar` | 단일 실행 jar (유일 배포 단위, 모놀리식 조립 서버) |

비실행 참고: `now-cm-webmvc-boot`는 `bootJar { enabled = false }` 라이브러리, `now-inter:security-impl`은 boot 플러그인만 적용(bootJar 산출 위험 — Stage 05 확인 대상), `now-cm-gen/source/*-server`는 settings 미포함 템플릿.

## 8. 주요 발견 (Stage 01 조사 수준)

이 단계는 상세 품질 평가가 아니므로, 구조 조사에서 확인된 기준 관련 발견만 기록한다.

### [F-01-001] Gradle 저장소 자격증명 평문 커밋

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | C (보안) — Stage 04로 전달 |
| 발견 유형 | 잠재 결함/검증 공백 |
| 원인 프로젝트 | 저장소 루트 |
| 영향 프로젝트 | 전체 (빌드 인프라) |
| 심각도 | Medium (잠재 — 사내 Nexus, 외부 공개 여부 미확인) |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R0 |
| 개선 우선순위 | P1 |

- 근거: `gradle.properties:2-4`에 Nexus URL/계정/비밀번호 평문 커밋.
- 기대: 자격증명은 로컬/시크릿 관리로 분리.
- 실제: 저장소에 평문으로 존재하며 기준 커밋부터 추적 가능.
- 반대 근거/보완: 저장소가 비공개 내부일 가능성. 외부 노출 여부는 미확인.
- 완료 검증: `gradle.properties`에서 자격증명 제거. 히스토리 정책은 작업지시자 결정 사항.

### [F-01-002] 도메인 문서와 실제 Gradle 구성 불일치

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | F (문서와 구현 일치), N (기술 지속 가능성) |
| 발견 유형 | 프로젝트 문서 부정확 |
| 원인 프로젝트 | 프로젝트 문서 (`AGENTS.md §7`, `GLOSSARY-MAP.md`, `docs/architecture/module-structure.md`) |
| 영향 프로젝트 | 문서를 기준으로 작업하는 모든 AI·개발자 |
| 심각도 | Medium |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R3 — AI가 문서를 따라 신규 도메인·모듈을 잘못된 구조로 생성할 수 있음 |
| 개선 우선순위 | P1 |

- 근거:
  - `AGENTS.md §7`·`GLOSSARY-MAP.md:47,50`에 `now-ai` 도메인 기술 — 실제 디렉터리·Gradle 프로젝트 부재 (전수 확인).
  - `module-structure.md:24,28,35`가 `webserver`, `persistence-rest(-controller)`를 필수 모듈로 서술 — 실제 include 0개 (`settings.gradle:21-155` 전수 대조).
  - `GLOSSARY-MAP.md:22-55`가 `now-{domain}/GLOSSARY.md` 경로 지시 — 실제는 `docs/specs/{domain}/GLOSSARY.md` 중심 (예외: `now-cms/GLOSSARY.md`).
- 기대: 문서는 실제 Gradle 구성과 일치해야 한다 (Stage 01 지시서 §4: "문서에 적힌 프로젝트 목록과 실제 Gradle 구성을 비교한다").
- 최소 개선안: `AGENTS.md §7`에서 `now-ai` 삭제 또는 상태 명시, `module-structure.md`의 필수 모듈 표를 실제 구성에 맞게 수정, `GLOSSARY-MAP.md` 경로 정정.
- 완료 검증: 문서에 기술된 프로젝트·모듈·경로가 실제 저장소와 전수 일치.

### [F-01-003] CI·빌드·배포 문서 부재

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | D (테스트), I (빌드·배포·운영) |
| 발견 유형 | 검증 공백 |
| 원인 프로젝트 | 저장소 전체 |
| 영향 프로젝트 | 전체 |
| 심각도 | Medium (검증 공백 — 확인된 결함 아님) |
| 확신도 | 높음 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R0 |
| 개선 우선순위 | P2 |

- 근거: `.github/workflows` 부재, Dockerfile/Jenkinsfile/k8s 미검출, 빌드·배포 전용 문서 부재 (`README.md` 1줄, `AGENTS.md §11` 명령만 존재).
- 영향: 빌드·테스트·품질 검증(compileTestJava, spotless)이 로컬 수행에 의존하며 객관적·지속적 검증 근거가 없다.
- 최소 개선안: 무부작용 검증 태스크 중심의 최소 CI(compileTestJava 등)와 빌드·배포 절차 문서 추가.
- 완료 검증: CI 설정 존재 + 빌드·배포 문서 존재.

### [F-01-004] flm/sync — DBML·GraphQL 스키마는 존재하나 구현 모듈 부재

| 항목 | 내용 |
|---|---|
| 관련 평가 영역 | F (문서와 구현 일치) |
| 발견 유형 | 검증 공백 (구현 예정 여부 미확인) |
| 원인 프로젝트 | flm/sync (미구현 도메인) |
| 영향 프로젝트 | 데이터 SSOT(`docs/db/dbml`)·GraphQL 스키마 SSOT(`graphqlall/`) 신뢰성 |
| 심각도 | Low (현재 미사용 상태 기준) |
| 확신도 | 높음 (부재 자체) / 구현 의도는 미확인 |
| 확인 상태 | 정적 확인 |
| AI 복제 위험도 | R2 — AI가 스키마만 보고 구현을 생성하려다 문서 규칙과 충돌 가능 |
| 개선 우선순위 | P3 |

- 근거: `docs/db/dbml/flm.dbml`(11테이블), `sync.dbml`(3테이블), `graphqlall/flm/*`, `graphqlall/sync/*` 존재 — 해당 Gradle 모듈 부재.
- 최소 개선안: 미구현 도메인의 상태(예정/보류/폐기)를 문서에 명시.
- 완료 검증: 상태 기록 존재.

## 9. 주요 시스템 경계

| 경계 | 진입 프로젝트 | 대표 경로 |
|---|---|---|
| GraphQL HTTP | now-admin-mvc-server | `/graphql`, GraphiQL `/gpiq` (`application.yml:42-50`), 스키마 SSOT `src/main/resources/graphqlall/` (root.schema + 10도메인, 59파일) |
| GraphQL 컨트롤러 | 도메인 `*-graphql-service-default-controller` + `now-cm-graphql-controller` | — |
| REST | `now-cm-webmvc-upload`(파일 업·다운), `now-inter-web-common-impl`(공통 액션) 등 | `DefaultFileUploadController`, `DefaultFileDownController`, `DefaultRestActionController` |
| WebUI | `now-cm-webui` + 서버 templates | `templates/{admin,ui,ui25d,fragments,...}`, `nowjs/2.0.0/base/{pagejs,info,ui,ui25d,gql,js}` |
| 인증·인가 | `now-inter:security-impl` + 서버 | `AbstractSecurityConfig.java`, `SecurityConfig.java` |
| 테넌트 | `now-cm-multi-tenant` + 설정 | `SchemaCurrentTenantIdentifierResolver`, `SchemaMultiTenantConnectionProvider`, `application.yml:129-131` (`multi_tenancy: SCHEMA`) |
| 데이터 접근 | 도메인 `-persistence(-jpa)` + `now-cm-{repository,data,data-jpa}` | `AbstractJPAAdapter`, `SearchParam` |
| 이벤트 | `now-cm-event(-spring)` + 도메인 리스너 | `now-{am,cms}/.../event/*EventListener.java` |
| 배치/비동기 | 확인된 스케줄러 없음 | `@Scheduled`/`SchedulerLock` 검색 0건 |
| 소스 생성 | `now-cm-gen` | `SourceGenMain.java`, `SourceGenerator.java`, GenTest 81개 |

## 10. 후속 평가 대상 (§9.7)

| 프로젝트 또는 도메인 | 평가 우선순위 | 중점 영역 | 선정 이유 |
|---|---|---|---|
| `now-cm` (data/data-jpa/repository/service/webmvc/multi-tenant 중심) | 높음 | 공통 계층 결합도·추상화·테넌트 경계 | 전 도메인 의존 단일 기반, 결함 파급 최대 |
| `now-inter:common` | 높음 | 순환 의존·계약 비대화 | 전 도메인 `-cmm` 의존 허브 |
| `now-admin-mvc-server` | 높음 | 조립·설정·보안·GraphQL 스키마 SSOT | 유일 실행/배포 단위 |
| `now-login`, `now-hr` | 중간 | 도메인 규칙/이벤트/테넌트 | ADR 13건 집중, 교차 의존 다수 |
| `now-cms`, `now-share`, `now-am` | 중간 | 도메인 규칙·이벤트 리스너 | 최근 변경·이슈 밀집 |
| `now-cm-gen` | 중간 | 생성기 안전성 | 소스 덮어쓰기 부작용 |
| `now-cm-webui` | 중간 | UI 리소스 계층·번들 | 빌드 부수효과 |

## 11. 검증 환경 및 제한 (§9.8)

| 검증 대상 | 실행 가능 여부 | 제한 및 주의사항 |
|---|---|---|
| toolchain JDK 25 | 미확인 | 로컬 기본 java 21, `C:\dev\jdk\jdk25` 존재. `org.gradle.java.home` 미설정. 빌드 미실행 |
| Gradle Wrapper 9.1.0 | 가능 | `settings.gradle` 생성 주석의 7.4.2는 오래된 문구 |
| 전체 `build`/`test` | 금지 (일상 검증) | `now-cm-gen` test가 소스 덮어쓰기 가능 (`source-generation-workflow.md:60-67`) |
| GenTest 81개 | 컴파일만 권장 | `:now-cm:now-cm-gen:compileTestJava`. 실행은 승인된 엔티티 `--tests FQCN` 1회만 |
| 외부 DB | 불필요 | 기본 프로필 `test`→`test-db` H2 in-memory (`jdbc:h2:mem:nowone_db`, `ddl-auto: create`, init SQL 7종) |
| 운영 프로필 | 미존재 | `local`/`prod` 주석 처리, 설정 파일·시크릿 저장소에 없음 |
| CI | 없음 | `.github/workflows` 부재 |

## 12. 추가 검증 필요 사항 (후속 전달)

- `now-login → now-inter:common → 전 도메인 -cmm` 순환 의존 실제 성립 여부 (Stage 02).
- `now-inter:security-impl` bootJar 산출 여부 (Stage 05).
- toolchain 25 실제 탐지·사용 여부 (승인 시 무부작용 태스크로 확인).
- flm/sync 구현 예정 여부 — 작업지시자 확인 필요.
- 런타임 외부 연동(Redis/SMTP/SSO) 실구성 여부 — 저장소 설정에 미기재.

## 13. 실행 기록

- 조사: 읽기 전용 정적 분석(파일·Gradle 설정·문서 전수 대조). Graphify(`graphify-out/`)는 존재 확인만 하고 보조로만 참고, 최종 근거는 실제 파일 경로 기준.
- 빌드·테스트: 미실행 (Stage 01 원칙; 승인 범위 없음).
- 발견 ID: F-01-001 ~ F-01-004 신규 발급. 기존 발견 없음(신규 회차).
- 소스·설정·기존 문서 변경: 없음 (평가 결과 파일만 생성).

## 14. 후속 평가 전달 정보

- 완료한 평가 범위: 전체 저장소 구조 조사 (Stage 01 COMPLETED)
- 평가 대상 프로젝트: 122개 Gradle 프로젝트 / 10개 논리적 단위
- 신규 발견: F-01-001 (보안 → Stage 04 상세화), F-01-002 (문서 일치 → Stage 02·03 참조), F-01-003 (검증 공백 → Stage 05 상세화), F-01-004 (P3)
- Stage 02는 본 보고서 §4~§11을 재사용하고 구조 조사를 반복하지 않는다.
- Stage 02 확인 대상: `now-inter:common` 순환 의존, 공통 계층(data/repository/service) 결합도, `multi-tenant` 경계, `now-inter/AGENTS.md` 본문.
