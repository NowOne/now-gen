# now-msa 평가 진행 현황

---

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 평가 회차 | 2026-12-02 |
| 평가 지시서 버전 | v3.1 |
| 평가 목적 | 프로젝트 품질 및 AI 기준 코드베이스 적합성 |
| 평가 시작일 | 2026-12-02 |
| 최종 갱신일 | 2026-12-02 |
| 저장소 경로 | `C:\dev\works\now-msa` |
| 기준 브랜치 | `devel` |
| 기준 커밋 | `7aa7e4ebdb4d3c21efdd7a4b4f318d9572c0b9a3` |
| Stage 02 검증 커밋 | `ef23da5e5ee357f74dd2afdd50b27d3b98798499` (`local/devel`, 2026-12-02) — 기준 커밋 대비 차이는 평가 보고서 파일 2건 추가뿐, 소스·설정 완전 동일 |
| 작업 트리 상태 | 클린 (미커밋 변경 0건, 단일 Worktree) — 비고: 2026-12-02 Stage 04 종료 검증에서 평가 범위 밖 파일 `aiworks/agents/evaluation/project-eval.md`의 외부 미커밋 변경 감지(보존 중, 평가 기준 소스와 무관) |
| 전체 평가 상태 | **PARTIAL** — 공통 단계(01·02·04·05·06)·부분 종합(07) COMPLETED, **개별 프로젝트 상세(03~06) 미수행** |

### 1.1 평가 규칙

- 평가 가이드: `../../README.md`
- 공통 평가 규칙: `../../00-evaluation-common.md`

모든 평가는 해당 문서와 프로젝트에 적용되는 AGENTS.md를 따른다.

### 1.2 평가 범위

- 평가 대상: 전체 저장소 (`all`)
- 평가 제외 대상: `now-cm-gen/source/{bds-test,project_template,now-corp-mvc,now-share-mvc}` 등 settings.gradle 미포함 템플릿·샘플 소스
- 실행 검증 승인 범위: 없음 (Stage 01은 정적 조사만 수행; 빌드·테스트 미실행)
- 보고서 저장 승인 범위: `aiworks/agents/evaluation/reports/2026-12-02/` 하위 전체
- 추가 제한 사항: GenTest·`./gradlew build`·전체 `test` 실행 금지 (`docs/manual/source-generation-workflow.md` 기준)

---

## 2. 공통 평가 진행 현황

| Stage | 평가 내용 | 상태 | 결과 파일 |
|---|---|---|---|
| 01 | 프로젝트 구조 조사 | COMPLETED | `01-project-discovery.md` |
| 02 | 아키텍처 및 공통 기반 | COMPLETED | `02-architecture-foundation.md` |
| 04 | 공통 보안 및 무결성 | COMPLETED | `shared/04-security-integrity.md` |
| 05 | 공통 테스트·빌드·운영 | COMPLETED | `shared/05-test-operation.md` |
| 06 | 공통 AI 기준 적합성 | COMPLETED | `shared/06-ai-reference.md` |
| 07 | 종합 평가 | COMPLETED (부분 종합) | `07-final-evaluation.md` |

결과 파일 경로는 평가 예정 경로를 포함할 수 있다.

파일이 실제로 생성되지 않은 경우 평가 완료로 처리하지 않는다.

---

## 3. 프로젝트 목록

Stage 01 완료 후 실제 Gradle 프로젝트 목록을 작성한다.

전체 122개 Gradle 프로젝트는 도메인 단위로 아래와 같이 구성된다.
모듈 단위 전체 목록·유형·경로는 `01-project-discovery.md` §9.3을 기준으로 한다.

| Gradle 경로 (도메인) | 프로젝트 수 | 프로젝트 유형 | 논리적 도메인 | 보고서 경로 |
|---|---|---|---|---|
| `:now-cm:*` | 32 | 공통 기반·프레임워크 / 공통 유틸리티 / 소스 생성기(`now-cm-gen`) / WebUI(`now-cm-webui`) / 테넌트 인프라(`now-cm-multi-tenant`) | 공통 기반 | `projects/now-cm/` (예정) |
| `:now-inter:*` | 6 | 공통 계약 + 인증/인가 구현 | 공통 inter | `projects/now-inter/` (예정) |
| `:now-am:*` | 11 | 도메인 계약/업무/Persistence/GraphQL/WebMVC | am (역할·권한) | `projects/now-am/` (예정) |
| `:now-cms:*` | 11 | 동일 패턴 | cms (콘텐츠 관리) | `projects/now-cms/` (예정) |
| `:now-corp:*` | 13 | 동일 패턴 + `persistence-jpa-entity(-schema)` | corp (회사·테넌트) | `projects/now-corp/` (예정) |
| `:now-ct:*` | 13 | 동일 패턴 + entity/schema | ct (회사별 클라이언트) | `projects/now-ct/` (예정) |
| `:now-hr:*` | 11 | 동일 패턴 | hr (사용자·조직) | `projects/now-hr/` (예정) |
| `:now-login:*` | 13 | 동일 패턴 + entity/schema | login | `projects/now-login/` (예정) |
| `:now-share:*` | 11 | 동일 패턴 | share (공유 정보) | `projects/now-share/` (예정) |
| `:now-mvc-server:now-admin-mvc-server` | 1 | 실행 서버 (유일한 배포 단위) | 실행 서버 | `projects/now-mvc-server/` (예정) |

프로젝트 이름만으로 실제 Gradle 프로젝트를 추정하지 않는다.

---

## 4. 프로젝트별 평가 진행 현황

논리적 도메인 단위로 표기한다. 각 도메인을 구성하는 Gradle 프로젝트별 상태는 해당 보고서에서 구분 관리한다.

| 논리적 도메인 | 03 품질 | 04 보안 | 05 테스트·운영 | 06 AI 적합성 | 종합 상태 |
|---|---|---|---|---|---|
| now-cm (공통 기반) | PENDING | PENDING | PENDING | PENDING | PENDING |
| now-inter (공통 inter) | PENDING | PENDING | PENDING | PENDING | PENDING |
| now-am | PENDING | PENDING | PENDING | PENDING | PENDING |
| now-cms | PENDING | PENDING | PENDING | PENDING | PENDING |
| now-corp | PENDING | PENDING | PENDING | PENDING | PENDING |
| now-ct | PENDING | PENDING | PENDING | PENDING | PENDING |
| now-hr | PENDING | PENDING | PENDING | PENDING | PENDING |
| now-login | PENDING | PENDING | PENDING | PENDING | PENDING |
| now-share | PENDING | PENDING | PENDING | PENDING | PENDING |
| now-admin-mvc-server (실행 서버) | PENDING | PENDING | PENDING | PENDING | PENDING |

### 4.1 평가 진행 상태

| 상태 | 의미 |
|---|---|
| PENDING | 평가 대기 |
| IN_PROGRESS | 평가 진행 중 |
| COMPLETED | 해당 범위 평가 완료 |
| PARTIAL | 일부 범위만 평가 완료 |
| HOLD | 환경 또는 근거 부족으로 평가 보류 |
| STALE | 관련 구현 변경으로 재평가 필요 |
| N/A | 평가 대상에 해당하지 않음 |

평가 완료는 결함이 없음을 의미하지 않는다.

---

## 5. 주요 발견 현황

| 발견 ID | 원인 프로젝트 | 제목 | 심각도 | 복제 위험도 | 우선순위 | 상태 | 보고서 |
|---|---|---|---|---|---|---|---|
| F-01-001 | 저장소 루트 (`gradle.properties`) | Gradle 저장소 자격증명 평문 커밋 | Medium (잠재) | R0 | P1 | OPEN | `01-project-discovery.md` |
| F-01-002 | 프로젝트 문서 | 도메인 문서와 실제 Gradle 구성 불일치 (`now-ai` 잔존, `webserver`/`persistence-rest` 필수 모듈 미존재, GLOSSARY 경로 불일치) | Medium | R3 | P1 | OPEN | `01-project-discovery.md` |
| F-01-003 | 저장소 전체 | CI·빌드·배포 문서 부재 | Medium (검증 공백) | R0 | P2 | OPEN | `01-project-discovery.md` |
| F-01-004 | flm / sync | DBML·GraphQL 스키마는 존재하나 구현 모듈 부재 (데이터 SSOT와 구현 불일치) | Low (미사용 상태) | R2 | P3 | OPEN | `01-project-discovery.md` |
| F-02-001 | now-inter:common(-impl) | 공통 계약 허브가 5도메인 -cmm/-inter를 api 재수출하고 도메인 전용 구현 포함 (자체 AGENTS.md 안티패턴 부분 위반) | Medium | R3 | P2 | OPEN | `02-architecture-foundation.md` |
| F-02-002 | now-cms-service-default, now-cms-inter, now-cm-restclient-service, 도메인 -webmvc 8개 | 죽은 의존·죽은 자산 다수 (미사용 api 의존, 소비자 0 계약, 빈 모듈, 죽은 빌드 구성) | Low~Medium | R2 | P2 | OPEN | `02-architecture-foundation.md` |
| F-02-003 | login/share/corp/ct -graphql-service | 구 GraphQL 스키마 사본 54개 잔존·내용 발산 (로드 안 됨, AI 오 편집 위험) | Medium | R3 | P2 | OPEN | `02-architecture-foundation.md` |
| F-02-004 | now-admin-mvc-server | 조립 수작업 집중·자동구성 부재, Javadoc ${bean.*} 교체 약속 미구현 | Medium | R3 | P2 | OPEN | `02-architecture-foundation.md` |
| F-02-005 | now-admin-mvc-server (JpaConfig·yml) | 멀티테넌트 스키마 전환 경로 미완결 (yml 오기 죽은 설정, 빈 schemaMap, 전환 액션 주석) | Medium (잠재) | R2 | P2 | OPEN | `02-architecture-foundation.md` |
| F-02-006 | am/hr/share/cms -cmm DTO·Input | 비예외 도메인 compOid DTO 잔재 (엔티티·DBML 제거 후 드리프트, cms 뮤테이션 실사용) | Medium (잠재) | R3 | P1 | OPEN | `02-architecture-foundation.md` |
| F-02-007 | 저장소 루트 build.gradle | 버전 관리 구조 리스크 (Catalog 부재, 유령 버전 ≥7, BOM 혼용, milestone 저장소 상시, wrapper 체크섬 없음) | Medium | R2 | P2 | OPEN | `02-architecture-foundation.md` |
| F-02-008 | graphqlall/, dbml-gen-baseline.json, -entity-schema 3쌍 | 공개 계약·데이터 모델 버전 관리 부재 (SDL deprecated 0, baseline 폐기 선언, 고아 스키마 모듈) | Medium | R2 | P2 | OPEN | `02-architecture-foundation.md` |
| F-02-009 | now-cm-gen, source-generation-workflow.md | GenTest 안전장치 부재 (81개 무가드, 절대경로 하드코딩, 매뉴얼-코드 불일치) | Medium | R3 | P2 | OPEN | `02-architecture-foundation.md` |
| F-04-001 | now-admin-mvc-server(CryptoConfig), now-cm-passwd | 비밀번호 저장이 단일 SHA-512+salt 접두, PBKDF2는 미배선 | High | R3 | P1 | OPEN | `shared/04-security-integrity.md` |
| F-04-002 | now-am, now-cm-graphql-controller | GraphQL 필드 인가 fail-open (미등록 경로 허용, QueryMapping 등 Aspect 미적용) | Medium | R3 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-003 | now-inter:security-impl, 서버 | HTTP 인가가 anyRequest().permitAll() 위임 기반 + /cm 검사 누락·URL 필터 사문화 | High | R3 | P1 | OPEN | `shared/04-security-integrity.md` |
| F-04-004 | 전환 액션, DataLoader, JpaConfig | 스키마 전환 활성화 시 테넌트 격리 붕괴 경로 3종 (소속 무검증, 컨텍스트 유실, 화이트리스트 부재) | High (잠재) | R2 | P1 | OPEN | `shared/04-security-integrity.md` |
| F-04-005 | security-impl, now-am | 권한·계정 상태 갱신 결함 (UserDetails 플래그 하드코딩, 권한 캐시 무효화 키 불일치) | Medium | R2 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-006 | now-inter:security-impl | 로그아웃 오픈 리다이렉트 (r_ul 무검증) | Medium | R2 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-007 | 서버 yml, now-cm-crypto | 정적 암호키·시드 저장소 커밋, 회전 부재, Jasypt 미사용 | Medium (잠재) | R3 | P1 | OPEN | `shared/04-security-integrity.md` |
| F-04-008 | now-cm-webmvc-boot, now-cm-graphql | 오류 메시지 원문 노출(e.getMessage) + 로그 마스킹 부재 | Medium | R3 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-009 | now-cm-webmvc-upload | 업로드 확장자·MIME·크기 검증 부재 + inline 서빙 (현재 스텁, 실배선 시 즉시 위험) | Medium (잠재) | R2 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-010 | web-common-impl, now-cm-webui | 메뉴 무이스케이프 렌더링+th:utext 저장형 XSS 경로, DOMPurify 우회 흔적 3곳 | Medium (잠재) | R2 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-011 | 서버 application.yml·SecurityConfig | 운영 프로필 부재 — 개방형 보안 구성(test 하드코딩, H2 console·graphiql 활성)이 저장소 기본값 | High (잠재) | R2 | P1 | OPEN | `shared/04-security-integrity.md` |
| F-04-012 | now-cm-graphql-controller, data-jpa | GraphQL·검색 자원 제한 부족 (깊이 12만, isAll/size 무제한, 컬럼 화이트리스트 부재) | Medium | R3 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-013 | now-hr 엔티티 | hr DB unique 제약·DBML 정합 부재 + 앱 사전 검증 부재 (이중 공백) | Medium | R3 | P1 | OPEN | `shared/04-security-integrity.md` |
| F-04-014 | now-hr, 공통 컨트롤러 | 감사 추적 결함 (HrUser 물리 삭제, insert_user 미기록) | Medium | R3 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-015 | now-login | 접속 카운트 비원자·expire 무가드·listValid 필터 의도 반전 + ADR-0007 미구현 | Medium | R2 | P1 | OPEN | `shared/04-security-integrity.md` |
| F-04-016 | now-hr 이벤트 리스너 | AFTER_COMMIT+@Async 감사 이력 무보상 유실 허용 (예외 핸들러 미등록) | Medium | R3 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-017 | 저장소 루트 빌드 구성 | 공급망 잔여 (mavenLocal 우선, 의존성 검증 부재, 자격증명 템플릿 전파 — F-01-001 상세화) | Medium | R2 | P2 | OPEN | `shared/04-security-integrity.md` |
| F-04-018 | 서버 JpaConfig | 기동 시 커넥션 누수 (ds.getConnection 무 close) | Low | R2 | P3 | OPEN | `shared/04-security-integrity.md` |
| F-05-001 | 루트 build.gradle, CI 부재 | 테스트 실행 통제·회귀 안전망 부재 (루트 test가 GenTest 1,542개 포함 실행, 태그·필터 전무) | Medium | R3 | P1 | OPEN | `shared/05-test-operation.md` |
| F-05-002 | 테스트 스위트 전체 | 핵심 축 검증 공백 (인증·인가 HTTP 0건, 테넌트 0건, @DataJpaTest/@WebMvcTest 0, 무테스트 핵심 모듈) | High | R3 | P1 | OPEN | `shared/05-test-operation.md` |
| F-05-003 | now-am·now-hr 테스트 | 결함을 은폐하는 테스트 (캐시 키 불일치 복제, 빈 본문, 이름 불일치, 약단언) | Medium | R3 | P1 | OPEN | `shared/05-test-operation.md` |
| F-05-004 | am·login·ct·hr 엔티티 | 인덱스 공백 (am/login/ct 0건, hr 1건 vs cms 31건, role_subject·full_path 무인덱스) | Medium | R3 | P2 | OPEN | `shared/05-test-operation.md` |
| F-05-005 | cache·AsyncConfig·스케줄러 | 다중 인스턴스 확장 전제 부재 (캐시 불일치 자체 명시, 키 오타 5곳, ShedLock·spring-session 부재) | Medium | R2 | P2 | OPEN | `shared/05-test-operation.md` |
| F-05-006 | now-admin-mvc-server | 운영 관측·헬스체크 부재 (/server/alive 매핑 없음, actuator/micrometer 0건, 롤오버 상한 미적용) | Medium | R2 | P2 | OPEN | `shared/05-test-operation.md` |
| F-05-007 | application.yml, 저장소 전체 | 마이그레이션 부재 — 배포 기본값이 데이터 소실 등급 (ddl-auto create, Flyway/Liquibase 0건) | High (잠재) | R2 | P1 | OPEN | `shared/05-test-operation.md` |
| F-05-008 | now-inter:security-impl | bootJar 재현성 미검증 (boot 플러그인+main 없음, 루트 build 성공 여부 미확인) | Low~Medium | R1 | P2 | OPEN | `shared/05-test-operation.md` |
| F-05-009 | now-admin-mvc-server(SnsConfig) | Google OAuth client secret 저장소 커밋 (@Value 기본값 하드코딩) | High (잠재) | R3 | P1 | OPEN | `shared/05-test-operation.md` |
| F-05-010 | now-cm-client·now-cm-gen 테스트 | 활성 절대경로 테스트 3건 + OS 편중 문서 (gradlew.bat 편중 71개) | Medium | R2 | P2 | OPEN | `shared/05-test-operation.md` |
| F-05-011 | 저장소 루트 빌드 구성 | 신규 환경 온보딩 재현성 부재 (JDK 25 자동 프로비저닝 없음, 빌드 성능 설정 전무, 설치 문서 없음) | Medium | R2 | P2 | OPEN | `shared/05-test-operation.md` |
| F-05-012 | Git 운영 실태, issue-tracker.md | Worktree 잔여물·upstream 설정·hook 부재·이슈 소스 3중의 문서-실제 불일치 | Medium | R2 | P2 | OPEN | `shared/05-test-operation.md` |
| F-05-013 | .opencode, aiworks/coding-agent | AI 지침 SSOT 중복 드리프트 (스킬 2벌, 허위 모듈 규정 memory, opencode.json 비어 있음) | Medium | R3 | P2 | OPEN | `shared/05-test-operation.md` |
| F-06-001 | now-cm-gen 템플릿 | 생성 템플릿 생성자 주입 네이밍 위반 (repository/jpaRepository) — 규칙 6 위반이 신규 도메인 생성물 전체로 확산, 산출물 214/901 위반 | Medium | **R4** | P1 | OPEN | `shared/06-ai-reference.md` |
| F-06-002 | GLOSSARY-MAP.md, AGENTS.md §2 | AI 진입 문서 경로 붕괴 (지시 11개 중 10개 깨짐, 실제 docs/specs/* 미안내, cms GLOSSARY 2원화 충돌) | High | R3 | P1 | OPEN | `shared/06-ai-reference.md` |
| F-06-003 | now-cm-cache, persistence-jpa-guide, -inter 계약 | 기준 모호성 (캐시 3패턴 가이드 부재, DTO 변환 문서-현실 괴리, 인터페이스 javadoc 부분 준수 70.9%) | Medium | R3 | P2 | OPEN | `shared/06-ai-reference.md` |
| F-06-004 | .opencode/commands/todaygit.md | /todaygit 명령이 승인 게이트와 정면 충돌 (squash 강제 + 무승인 local/devel merge 지시) | High | R3 | P1 | OPEN | `shared/06-ai-reference.md` |
| F-06-005 | 저장소 전체 (빌드·인프라) | 자동 검증 전무 — 15개 위반 유형 자동 검출 0/부분 3/불가 12 (hook·CI·정적분석·ArchUnit 전무) | High (검증 공백) | R3 | P1 | OPEN | `shared/06-ai-reference.md` |
| F-06-006 | .scratch state, docs 4종 | 상태·문서 규칙 준수 실태 (상태-승인 모순 6건, 비정형 front matter 4건, 명명 위반 39건, tier 필드 부재) | Medium | R2 | P2 | OPEN | `shared/06-ai-reference.md` |
| F-06-007 | references/batch-mode.md | Batch 강제 중단 7조건의 기계적 감지 부재 (정책 서술만, #130은 자율 준수 실증) | Medium | R2 | P2 | OPEN | `shared/06-ai-reference.md` |

상세 발견 근거는 각 평가 보고서에서 관리한다.

동일한 발견을 중복 등록하지 않는다.

### 5.1 발견 해결 상태

| 상태 | 의미 |
|---|---|
| OPEN | 문제가 유지됨 |
| RESOLVED | 개선 완료 조건을 충족함 |
| PARTIAL | 일부 개선되었으나 위험이 남아 있음 |
| ACCEPTED | 명시적인 위험 수용이 이루어짐 |
| RECHECK | 추가 검증 필요함 |

평가 진행 상태와 발견 해결 상태는 독립적으로 관리한다.

### 5.2 발견 ID 관리

| Stage | 마지막 발급 번호 |
|---|---|
| 01 | 004 |
| 02 | 009 |
| 03 | 000 |
| 04 | 018 |
| 05 | 013 |
| 06 | 007 |
| 07 | 000 |

발견 ID 형식:

```text
F-<평가단계>-<일련번호>
```

새로운 발견을 등록할 때 기존 발견과 중복되는지 확인한다.

마지막 발급 번호는 정식 발견 ID가 확정된 경우에만 갱신한다.

---

## 6. 평가 범위 및 제한

### 6.1 확인된 평가 범위

- 전체 저장소: Stage 01 구조 조사 완료 (122개 Gradle 프로젝트, 10개 논리적 도메인/단위)
- 공통 기반: `now-cm` 32개, `now-inter` 6개 — 구조·의존성 파악 완료, 상세 평가는 Stage 02+
- 논리적 도메인: am/cms/corp/ct/hr/login/share — 구조 파악 완료, 상세 평가 대기
- 개별 Gradle 프로젝트: 구조·의존성 파악 완료, 상세 평가 대기
- 실행 서버: `now-admin-mvc-server` (유일 배포 단위, 모놀리식 조립 서버)
- WebUI: `now-cm-webui` + 서버 `templates/`, `nowjs/2.0.0/base`
- 소스 생성기: `now-cm-gen` (GenTest 81개 파일, 덮어쓰기 부작용 위험 확인)
- 테스트 환경: 기본 프로필 `test` → H2 in-memory (`jdbc:h2:mem:nowone_db`), 외부 DB 불필요

### 6.2 미확인 사항

| 대상 | 미확인 내용 | 이유 | 필요한 검증 |
|---|---|---|---|
| JDK toolchain | toolchain 25가 로컬 `C:\dev\jdk\jdk25`를 실제 탐지·사용하는지 | 빌드 미실행 | 승인된 최소 빌드(`projects` 등 무부작용 태스크) 실행 |
| 의존성 순환 | `now-login-graphql-service-default → now-inter:common → 전 도메인 -cmm` 경로의 순환 여부 | 정적 구조만 확인 | Stage 02에서 컴파일·의존성 그래프 확인 |
| 런타임 외부 연동 | Redis/SMTP/SSO 등 실제 연결 구성 여부 | 저장소 설정에 미기재(H2만) | Stage 05에서 운영 프로필 확인 |
| `now-inter/AGENTS.md` | 본문 세부 내용 | Stage 01에서 존재만 확인 | Stage 02에서 반영 |
| flm/sync 의도 | DBML·GraphQL 스키마만 존재하는 도메인의 구현 예정 여부 | 문서 미기재 | 작업지시자 확인 필요 |

Stage 02 확인 결과 (2026-12-02):

- 의존성 순환 → **해소**: 184개 build.gradle 전수 파싱 결과 순환 0건. `now-login-graphql-service-default → now-inter:common → now-login-cmm`은 단방향 체인. 실질 리스크는 허브 결함(F-02-001)으로 재분류.
- `now-inter/AGENTS.md` → **확인 완료** (42줄, 안티패턴 일부 위반 — F-02-001).
- 런타임 외부 연동 → **정적 확인 완료**: 런타임 application.yml에 Redis/SMTP/SSO 설정 0건, 활성 프로필은 `test`(H2 메모리)뿐. 운영 프로필은 저장소에 없음(외부 배포 구성 여부는 여전히 미확인 — Stage 05).
- JDK toolchain·빌드 실증은 여전히 미확인 (무부작용 태스크 승인 시 Stage 05).

### 6.3 실행 제한

| 대상 | 제한 내용 | 사유 |
|---|---|---|
| `./gradlew build` / 전체 `test` | 일상 검증 실행 금지 | `now-cm-gen` test가 소스를 덮어쓸 수 있음 (`source-generation-workflow.md:60-67`) |
| GenTest | `--tests FQCN` 승인된 엔티티 1회만. 전체·와일드카드 금지 | `SourceInfo.save()` 기존 파일 백업 후 전체 덮어쓰기 |

> Stage 02 재확인(F-02-009): 현행 `SourceInfo.save()`는 기존 파일 존재 시 저장하지 않고 return한다(`SourceInfo.java:280-298`, git `59422893e`). 덮어쓰기 위험은 `ProjectGenerateService` 경로(gen `source/` 샘플 대상)에 존재. 전체 test 금지 권장은 유지하되 사유 서술의 문서 정정이 필요하다.
| 소스·설정·기존 문서 | 변경 금지 | 평가 작업 제한 (EVAL-00 §2) |

### 6.4 추가 승인 필요 사항

| 요청 사항 | 대상 | 필요 이유 | 승인 상태 |
|---|---|---|---|
| 실행 검증(빌드·테스트) 범위 승인 | 무부작용 Gradle 태스크(`projects`, `dependencies`) | toolchain·의존성 그래프 실증 | **작업지시자 결정(2026-12-02, Stage 05): 정적 평가만 수행 — 빌드 실행 미승인, toolchain·의존성 해석은 미확인으로 기록** |
| 미사용 도메인(flm/sync) 처리 방침 | flm/sync DBML·GraphQL | 평가 제외 여부 확정 | 미확인 |

---

## 7. 후속 평가 작업

| 순서 | 평가 대상 | 평가 단계 | 선행 조건 | 상태 |
|---|---|---|---|---|
| 1 | 전체 저장소·공통 기반 (`now-cm`, `now-inter`) | 02 | Stage 01 완료 (충족) | COMPLETED |
| 2 | 공통 보안 경계 (인증·인가·테넌트·자격증명) | 04 | 01, 02 (충족) | COMPLETED |
| 3 | 공통 테스트·빌드·운영 환경 | 05 | 01 (02, 04 참고 — 충족) | PENDING |
| 4 | `now-cm`, `now-inter`, `now-admin-mvc-server` 개별 상세 평가 | 03~06 | 02 | PENDING |
| 5 | 도메인별 상세 평가 (권장 순서: login/hr → share/am → corp/ct) | 03~06 | 02 | PENDING |
| 6 | 종합 평가 (부분 종합) | 07 | 현재 회차 결과 축적 | **COMPLETED (부분 — 개별 도메인 평가 후 갱신 필요)** |

현재 평가 결과를 기준으로 다음 작업을 정리한다.

평가 범위를 자동으로 확장하지 않는다.

---

## 8. 평가 이력

| 일시 | 평가 대상 | 수행 단계 | 주요 결과 | 기준 커밋 | 보고서 |
|---|---|---|---|---|---|
| 2026-12-02 | 전체 저장소 | 01 | Gradle 122개 프로젝트·10개 논리 도메인 확인, 유일 배포 단위 `now-admin-mvc-server`, 발견 4건(F-01-001~004) | `7aa7e4eb` | `01-project-discovery.md` |
| 2026-12-02 | 전체 저장소·공통 기반 | 02 | 순환 의존 0건(Stage 01 오탐 해소), DIP·계층 분리 성립 확인, A/L/N 3점, 발견 9건(F-02-001~009, P1 1건·P2 8건) + F-01-002 추가 사례 6건 | `ef23da5e` (소스는 `7aa7e4eb`와 동일) | `02-architecture-foundation.md` |
| 2026-12-02 | 공통 보안 경계 (shared) | 04 | C=2/H=3, 확정 결함: 단일 SHA-512(PBKDF2 미배선), anyRequest().permitAll(), fail-open 필드 인가, 테넌트 전환 3경로, 운영 프로필 부재 등 발견 18건(F-04-001~018, P1 7건). F-02-005 서술 정정, F-02-006 혐의 해소 | `ef23da5e` | `shared/04-security-integrity.md` |
| 2026-12-02 | 공통 테스트·빌드·운영 (shared) | 05 | D=2/E=2/I=1/M=2, GenTest가 @Test의 57.8%(단언 없음), 인증·테넌트 테스트 0건, 인덱스 공백, 배포 기본값 데이터 소실, OAuth secret 커밋 등 발견 13건(F-05-001~013, P1 5건). 빌드 미실행(작업지시자 결정: 정적 평가만). F-04-008 서술 정정(log4j2) | `ef23da5e` | `shared/05-test-operation.md` |
| 2026-12-02 | 공통 AI 기준 적합성 (shared) | 06 | J=2/O=1, var·SearchParam 100% 준수·cms 기준 사례 vs 진입 경로 붕괴(10/11)·템플릿 네이밍 R4 확산·todaygit 게이트 충돌·자동 검출 0/15 등 발견 7건(F-06-001~007, P1 4건). 종합 판정: 조건부 적합. state 파일 수 정정(23→21) | `ef23da5e` | `shared/06-ai-reference.md` |
| 2026-12-02 | 전체 저장소 (부분 종합) | 07 | 발견 51건·P1 19건 통합, A~O 15영역 점수 확정(A3/L3/N3·C2/H3·D2/E2/I1/M2·J2/O1·B3/F2/G2/H3/K1), 122개 프로젝트 전수 판정표(미평가 판단 보류 구분), 개선 계획 3단계(1단계 7건). 최종 판정: 품질 보완 필요·운영 전 개선 필요·AI 조건부 적합. P1 집계 정정(20→19) | `ef23da5e` | `07-final-evaluation.md` |

평가 결과를 생성하거나 갱신한 경우 해당 이력을 기록한다.

기존 평가 이력을 임의로 삭제하지 않는다.

---

## 9. 재평가 관리

### 9.1 변경된 평가 근거

| 대상 프로젝트 | 변경 내용 | 영향받는 보고서 | 관련 발견 ID | 재평가 필요 |
|---|---|---|---|---|

(신규 회차 — 해당 없음)

### 9.2 재평가 결과

| 발견 ID | 이전 상태 | 현재 상태 | 재검증 근거 | 재평가 일시 |
|---|---|---|---|---|
| F-02-005 | OPEN | OPEN (서술 정정) | 회사 전환 액션의 세션 기록(`SESS_SCHEMA`/`SESS_COMPOID`)은 **활성 코드**이며 주석 처리는 현재 요청 컨텍스트 갱신 1줄뿐(`DefaultChangeCompanyRestHttpAction.java:50-77` 오케스트레이터 직접 확인). Stage 02의 "전환 액션 주석 처리" 서술 정정. 보안 상세는 F-04-004로 확장 | 2026-12-02 (Stage 04) |
| F-02-006 | OPEN | OPEN (혐의 해소·잔존 유지) | cms compOid는 **격리(where) 조건이 아님**이 코드·테스트로 확정(`CmsContentGuard.java:139-151`, `CmsSearchParamQueryTest.java:70-90`). "행 단위 분리 위반" 혐의 종결. 다만 비예외 도메인 DTO·Input의 compOid 잔재 자체는 유지 → Stage 03의 드리프트 정리 과제로 잔존 | 2026-12-02 (Stage 04) |
| F-04-008 | OPEN | OPEN (서술 정정) | Stage 04의 "logback 부재 → Spring Boot 기본 콘솔" 서술 정정 — `log4j2-spring.xml`이 존재함(MDC 패턴 + Console + RollingFile, 오케스트레이터 직접 확인). **민감값 마스킹 부재·총량 상한 미적용은 F-04-008으로 그대로 유지** | 2026-12-02 (Stage 05) |

기준 커밋이 변경되었거나 관련 구현이 변경된 경우 기존 평가 결과의 유효성을 확인한다.

관련 근거가 변경된 보고서는 STALE 상태로 관리할 수 있다.

---

## 10. 다음 작업

| 항목 | 내용 |
|---|---|
| 다음 평가 대상 | 개별 프로젝트·논리 도메인 상세 평가 (03~06) — 권장 순서: ① now-cm·now-inter·now-admin-mvc-server → ② login·hr → ③ share·am → ④ corp·ct (cms는 상세 근거 축적 상태 — 재확인만) |
| 사용할 평가 문서 | `03-project-quality.md` 시작, 도메인별 04~06 순차 |
| 참조할 기존 보고서 | `07-final-evaluation.md` §5·§6(프로젝트별 HOLD 영역 = 상세 평가 대상), §11 개선 계획 |
| 필요한 선행 작업 | 없음. 단, 평가 전 작업지시자 확인 사항 존재: flm/sync 존치 의도, 고아 모듈·빈 webmvc 존치, 시크릿 회전 정책, 다중 스키마 활성화 일정 |
| 실행 제한 | 빌드·테스트 미실행 유지(별도 승인 시 무부작용 빌드 1회 — F-05-008 해소 권장) |
| 종합 평가 상태 | 07 부분 종합 COMPLETED — 개별 도메인 평가 완료 후 07 갱신(재종합) 필요. 본 회차의 유효 범위는 각 보고서 명시대로 정적 확인 기준 |

### 10.1 후속 평가 요청

```text
현재 평가 회차의 README.md를 확인하라.

00-evaluation-common.md와 지정된 평가 문서를 기준으로
다음 평가 대상을 평가하라.

기존 평가 결과와 발견 ID를 재사용하라.

평가 결과와 진행 현황을 갱신하고 종료하라.

소스 및 설정은 변경하지 마라.
```

---

## 11. 관리 원칙

이 문서는 현재 평가 회차의 진행 현황을 관리하기 위한 기준 문서다.

상세 평가 근거는 각 단계별 평가 결과 파일에서 관리한다.

공통 평가 결과와 기존 발견을 반복하여 작성하지 않는다.

다른 AI 모델이나 개발자가 이 문서를 기준으로 평가 작업을 이어갈 수 있어야 한다.

현재 평가 단계가 완료되더라도 다음 단계는 사용자의 요청 없이 자동으로 시작하지 않는다.
