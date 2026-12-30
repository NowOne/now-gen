# 구현 계획서 - 기존 manual 문서 최신화 — #67 (구현)

본 문서는 `task_m100_67.md` (수행 계획서)에 정의된 작업을 2단계로 구체화한 **구현 계획서**입니다.

## 0. 매핑

| 수행 계획서 | 본 구현 계획서 |
|---|---|
| §1 기본 정보 | 동일 |
| §2 작업 목표 | §1 단계별 목표 |
| §3 작업 범위 | §2 단계별 작업 단위 |
| §3.4 수락 기준 | §4 단계별 완료 기준 |
| §5 구현 단계 개요 | §3 단계별 상세 절차 |
| §6 검증 계획 | §5 단계별 검증 |
| §7 리스크 | §6 단계별 리스크 |

## 1. 단계별 목표

| 단계 | 핵심 목표 | 산출물 | 비고 |
|---|---|---|---|
| Stage 1 | 아키텍처/구조 관련 상위 문서 3종을 최신 코드리얼에 맞춰 갱신 | `docs/manual/architecture.md`, `module-structure.md`, `db-naming-guide.md` | 도메인 구조/모듈 표/HttpClient/GraphQL 예외/4대 원칙 |
| Stage 2 | 영속성/WebUI/도메인 운영 문서 5종을 최신화 | `docs/manual/persistence-jpa-guide.md`, `webui-architecture.md`, `webui_custom_guide.md`, `webui_flow_guide.md`, `am_public_menu_policy.md` | Wunderbaum/dataTables 3.1.4/AdminLTE 4.9.1/getButtonConfig/multi-tenant entity 분리 |
| 최종 | 보고서 작성 + todo 갱신 | `aiworks/report/2026_10/task_m100_67_report.md` | `git status` 미커밋 0건 |

## 2. 단계별 작업 단위

### Stage 1 — 상위 구조 문서 3종

대상: `docs/manual/architecture.md`, `module-structure.md`, `db-naming-guide.md`

#### 1-A. `module-structure.md`

| 변경 위치 | 작업 내용 | 출처/근거 |
|---|---|---|
| §1 모듈 표 | "**공통**" 행에 `now-{domain}-cmm` 설명 유지, 표에 변화 없음. (별도 추가 없음) | 변경 없음 |
| §1 모듈 표 | "**영속성 (Persistence)**" 그룹 하위에 `persistence-jpa-entity`, `persistence-jpa-entity-schema` 모듈 분류를 추가 (multi-tenant 도메인용) | `now-corp`, `now-login` 디렉터리 |
| §2 도메인 확장 규칙 | 템플릿에 `-persistence-jpa-entity`, `-persistence-jpa-entity-schema` 추가 | 동일 |
| §3 적용 예시 (`share` 도메인) | 동일하게 모듈 추가 | 동일 |
| (신규) §3.5 추가 도메인 예시 | `flm`, `ncf`, `sync`, `ai` 4개 도메인 모듈 구조를 간략히 추가 | git log |
| 끝 | "문서 이력" 표 추가 (1.0 / 2026-06-01 admin → 2.0 / 2026-10-16 AI / 내용 요약) | AGENTS.md |

#### 1-B. `architecture.md`

| 변경 위치 | 작업 내용 |
|---|---|
| §"🛠️ Technology Stack" | (변경 없음) JDK 25, Spring Boot 4.0+ 그대로. 단, "Persistence" 항목에 `java.net.http.HttpClient` 표준 HTTP 클라이언트 명시 한 줄 추가 |
| §"📂 멀티 모듈 프로젝트 구조" | `module-structure.md` 링크 그대로 유지 |
| §"📂 모듈별 상세 설명" → "1. 공통 및 인터페이스 계층" | (변경 없음) |
| §"4. 데이터 영속성 구현 계층  Adapters" | `now-{domain}-persistence-jpa` 설명 아래에 "multi-tenant 도메인의 경우 `-persistence-jpa-entity`, `-persistence-jpa-entity-schema` 모듈이 추가되어 entity/스키마를 분리한다" 1줄 추가 |
| §"4. 데이터 영속성 구현 계층  Adapters" | `persistence-rest` 설명의 "Spring Boot 4.0 `RestClient`" 뒤에 "**HTTP 호출은 `now-cm-web-http-client`의 `HttpUrlConnService`가 내부적으로 `java.net.http.HttpClient`(JDK 11+ 표준)를 사용한다**" 추가 (Task #66 결과 반영) |
| (신규) §"📂 도메인 목록" | 현재 도메인 표(`am`/`cm`/`cms`/`corp`/`ct`/`hr`/`inter`/`login`/`share`)에 `flm`/`ncf`/`sync`/`ai`/`flm-server`/`mvc-server` 추가. `now-inter`는 6개 서브모듈(`common`/`common-impl`/`security-impl`/`web-admin-impl`/`web-common`/`web-common-impl`)로 재기재 |
| (신규) §"🛰️ 원격 리포지토리 연동 전략" 보강 | HTTP 호출이 `java.net.http.HttpClient` 기반임을 명시 |
| §"🕸️ GraphQL 서비스 계층 설계" | §3 `AbstractGqlService` 코드 예시 다음에 "**GraphQL 예외는 `com.nowone.cm.graphql.exception.CmGraphQLException`으로 일원화하며, `AbstractDataFetcherExceptionResolver`를 통해 표준 에러 응답을 생성한다**" 1-2줄 추가 |
| §"🕸️ GraphQL 서비스 계층 설계" | §4 도메인 GraphQL 구현체 코드 다음에 GraphQL 상수 패턴(`CmConst.Gql.*`) 언급 1줄 |
| §"6. 실행 및 웹 계층" | "now-{domain}-webserver" 설명에 "`now-mvc-server` 프로젝트는 모든 도메인을 조립한 단일 진입점이며, 현재 `now-admin-mvc-server`(전체), `now-admin-mvc-msa-server`(MSA 전용), `now-admin-ai-server`(AI 전용) 3개 서버 모듈로 분리되어 있다" 추가 |
| §"📂 프로젝트 모듈 및 패키지 구조 (Project Structure)" | 예시 도메인을 `corp`로 유지하되, §"now-corp-persistence-jpa-entity" / §"now-corp-persistence-jpa-entity-schema" 트리 노드 추가 (해당 모듈이 존재하는 도메인에만) |
| (신규) §"🗂️ now-inter 6 서브모듈 구조" | 트리 다이어그램 추가 |
| 끝 | "문서 이력" 표 추가 (1.0 / 2026-06-24 admin → 2.0 / 2026-10-16 AI / 내용 요약) |

#### 1-C. `db-naming-guide.md`

| 변경 위치 | 작업 내용 |
|---|---|
| §3 도메인 표 | `am`/`cm`/`cms`/`corp`/`ct`/`hr`/`inter`/`login`/`share` 표에 `flm`/`ncf`/`sync`/`ai` 행 추가 (`flm`=File Manager, `ncf`=Next Content Flow, `sync`=Sync, `ai`=AI) |
| §3 예시 표 | (필요 시) `now_flm_file` / `now_sync_connector` 등 신규 예시 1-2건 추가 |
| §17 "문서 변경 이력" | 1.1 / 2026-10-16 AI / 신규 도메인 4종(film/ncf/sync/ai) 추가 |

### Stage 2 — 운영/도메인 문서 5종

대상: `docs/manual/persistence-jpa-guide.md`, `webui-architecture.md`, `webui_custom_guide.md`, `webui_flow_guide.md`, `am_public_menu_policy.md`

#### 2-A. `persistence-jpa-guide.md`

| 변경 위치 | 작업 내용 |
|---|---|
| §1 아키텍처 개요 | "Adapter 패턴" 설명에 multi-tenant entity/schema 분리 모듈(`-persistence-jpa-entity`, `-persistence-jpa-entity-schema`) 패턴 1-2줄 추가 |
| §2 핵심 컴포넌트 | "AbstractJPAAdapter" 설명에 "현재 프레임워크는 JPA 어댑터가 단일 모듈에 머무르거나, multi-tenant 도메인에서는 entity를 별도 모듈(`-persistence-jpa-entity` / `-persistence-jpa-entity-schema`)로 분리한다" 명시 |
| §4 어댑터 구현 표준 절차 | (변경 없음) |
| §5 제공 API 요약 | (변경 없음) |
| 끝 | "문서 이력" 표 추가 (1.0 / 2026-10-14 admin → 1.1 / 2026-10-16 AI / multi-tenant entity/schema 분리 패턴 추가) |

#### 2-B. `webui-architecture.md`

| 변경 위치 | 작업 내용 |
|---|---|
| §2.1 `adminlayout.html` 역할 | 라이브러리 목록에서 `jsTree` → `Wunderbaum (mar10)`로 변경, `DataTables 1.x` → `DataTables 3.1.4`로 명시, `AdminLTE 2.x` → `AdminLTE 4.9.1`로 명시 |
| §2.2 헤더 기능 | "테마 선택"에 `theme-dark` 추가 (dark theme 신규) |
| §3.3 `cmTree.html` | "jsTree 렌더링 영역" → "Wunderbaum 렌더링 영역"으로 변경, `CmJsTree` → `CmWunderbaum` 등 클래스명 갱신 (실제 코드 `cm.tree.js`에 `mar10.Wunderbaum` 사용 확인됨) |
| §4.4 클래스 계층 | "CmTree → CmJsTree"를 "CmTree → CmWunderbaum"으로 갱신, jsTree 관련 설명을 Wunderbaum으로 치환 |
| §4.5 클래스 역할 | "CmJsTree" 절을 "CmWunderbaum"으로 변경, 사용 라이브러리 명시 |
| 끝 | "문서 이력" 표 추가 (1.0 / 2026-06-01 admin → 1.1 / 2026-10-16 AI / Wunderbaum + dataTables 3.1.4 + AdminLTE 4.9.1 반영) |

#### 2-C. `webui_custom_guide.md`

| 변경 위치 | 작업 내용 |
|---|---|
| §3.1 자주 쓰는 override 지점 표 | `getExtGqlQuery(type)` 행 아래에 "**`getButtonConfig(item)`**" 행을 추가 — "Tree 버튼 설정을 동적으로 만들 때 사용" |
| §5 `itemsInfo` 실무 작성 포인트 | (변경 없음) |
| §6 실제 화면 디버깅 포인트 | (변경 없음) |
| 끝 | "문서 이력" 표 추가 (1.0 / 2026-06-01 admin → 1.1 / 2026-10-16 AI / getButtonConfig override 추가) |

#### 2-D. `webui_flow_guide.md`

| 변경 위치 | 작업 내용 |
|---|---|
| §1.1 템플릿/JS 매핑 | (변경 없음) |
| §2.1 Grid 기본 설정 | DataTables 버전 1.x → 3.1.4 명시, `cm.datatables.js`는 3.1.4 기반임을 명시 |
| §2.2 Tree 기본 설정 | "jsTree 설정 생성" → "Wunderbaum 설정 생성", `cm.jstree.js` → `cm.tree.js` (실제 파일명), `mar10.Wunderbaum` 라이브러리 사용 명시 |
| §2.2 Tree 기본 설정 | "JstreeInfo / JstreeInfoSelect / JstreeInfoMultiSelect / JstreeInfoSimple / JstreeInfoMultiSelectMenu" → `WunderbaumInfo / WunderbaumInfoSelect / WunderbaumInfoMultiSelect / WunderbaumInfoSimple / WunderbaumInfoMultiSelectMenu` (코드 prefix 일관성) |
| §2.2 Tree 기본 설정 | "drag & drop 가능 여부" / "단일/복수 선택 여부" / "checkbox 사용 여부" / "menu tree용 옵션 여부" 설명은 그대로 유지 |
| §4.3 호출 흐름 요약 | "CmDataTable" / "CmJsTree" 인스턴스 생성 호출이 "CmDataTable" / "CmWunderbaum"으로 변경 |
| §5.2 Tree 화면 예시 | `new innerJS.ui.CmJsTree(...)` → `new innerJS.ui.CmWunderbaum(...)`으로 갱신, `JstreeInfo` → `WunderbaumInfo` (실제 코드와 일치) |
| 끝 | "문서 이력" 표 추가 (1.0 / 2026-06-01 admin → 1.1 / 2026-10-16 AI / Wunderbaum + DataTables 3.1.4 반영) |

#### 2-E. `am_public_menu_policy.md`

| 변경 위치 | 작업 내용 |
|---|---|
| §3.2 클라이언트 구분 (`clientOid`) | SQL 상태 주석 그대로 유지 (변경 없음) |
| §3.3 중복 처리 | "이론적 가능성은 있으나 실제로 발생하지 않음" 표현을 보강하거나 그대로 유지 (변경 없음) |
| §4.2 개발자 주의사항 | (1) "빈 문자열 vs NULL" 항목에 multi-tenant 환경에서의 `client_oid` 처리 정책 참고 문구 추가 검토 — 변경 최소 |
| §5 관련 SQL | "SQL 계약은 `docs/reference/now-am/public-menu-sql.md`" 참조 — 링크 살아있는지 확인 (없으면 그대로) |
| §6 의존 관계 | "선행 이슈" / "후속 이슈" 링크 그대로 유지 |
| §7 문서 이력 | 1.0 / 2026-06-23 admin → 1.1 / 2026-10-16 AI / (이번 갱신에서 변경 없음임을 명시) |

### 최종 — 보고서 및 todo

| 산출물 | 위치 | 내용 |
|---|---|---|
| 최종 보고서 | `aiworks/report/2026_10/task_m100_67_report.md` | 작업 요약, 단계별 결과, AC 충족 현황, 발견된 issue, 후속 작업 제안 |
| 오늘 할일 갱신 | `aiworks/todos/2026_10/todo_20261016.md` | 이슈 #67 행의 "상태" 컬럼을 "완료"로, 비고에 보고서 경로 추가 |

## 3. 단계별 상세 절차

### Stage 1 상세 절차 (architecture/module-structure/db-naming)

| 순서 | 작업 | 산출/검증 |
|---|---|---|
| 1-1-1 | `module-structure.md` §1 모듈 표에 `persistence-jpa-entity`/`-entity-schema` 행 추가 | `grep` |
| 1-1-2 | `module-structure.md` §2/§3 도메인 예시 트리에 두 모듈 추가 | `grep` |
| 1-1-3 | `module-structure.md` §신규 §3.5 신규 도메인 예시(flm/ncf/sync/ai) 4건 추가 | `grep` |
| 1-1-4 | `module-structure.md` 끝에 "문서 이력" 표 추가 | `grep "문서 이력"` |
| 1-2-1 | `architecture.md` §"🛠️ Technology Stack" Persistence 항목에 `java.net.http.HttpClient` 1줄 추가 | `grep HttpClient` |
| 1-2-2 | `architecture.md` §"4. 데이터 영속성" 하위에 `-persistence-jpa-entity`/`-entity-schema` 언급 1줄 추가 | `grep entity-schema` |
| 1-2-3 | `architecture.md` §"4. 데이터 영속성" `persistence-rest` 설명에 HttpClient 사용 명시 | `grep HttpClient` |
| 1-2-4 | `architecture.md` (신규) §"📂 도메인 목록"에 flm/ncf/sync/ai + now-inter 6 서브모듈 반영 | `grep "now-flm\\|now-ncf\\|now-sync\\|now-ai"` |
| 1-2-5 | `architecture.md` §"🕸️ GraphQL 서비스 계층 설계"에 `CmGraphQLException` + `AbstractDataFetcherExceptionResolver` 언급 | `grep CmGraphQLException` |
| 1-2-6 | `architecture.md` §"6. 실행 및 웹 계층"에 now-mvc-server 3종 서버 명시 | `grep now-admin-ai-server` |
| 1-2-7 | `architecture.md` §"📂 프로젝트 모듈 및 패키지 구조" 트리에 now-corp-persistence-jpa-entity/-entity-schema 노드 추가 | `grep "now-corp-persistence-jpa-entity"` |
| 1-2-8 | `architecture.md` 끝에 "문서 이력" 표 추가 | `grep "문서 이력"` |
| 1-3-1 | `db-naming-guide.md` §3 도메인 표에 flm/ncf/sync/ai 행 추가 | `grep "flm\\|ncf\\|sync\\|ai"` |
| 1-3-2 | `db-naming-guide.md` §17 "문서 변경 이력" 1.1 추가 | `grep "1.1"` |

### Stage 2 상세 절차 (jpa-guide/webui 3종/am_public_menu)

| 순서 | 작업 | 산출/검증 |
|---|---|---|
| 2-1-1 | `persistence-jpa-guide.md` §1/§2에 multi-tenant entity/schema 분리 모듈 패턴 1-2줄 추가 | `grep "entity-schema"` |
| 2-1-2 | `persistence-jpa-guide.md` 끝에 "문서 이력" 표 추가 | `grep "문서 이력"` |
| 2-2-1 | `webui-architecture.md` §2.1 라이브러리: jsTree → Wunderbaum, DataTables → 3.1.4, AdminLTE → 4.9.1 | `grep "Wunderbaum\\|dataTables 3.1.4\\|AdminLTE 4.9.1"` |
| 2-2-2 | `webui-architecture.md` §2.2: dark theme 추가 | `grep "theme-dark"` |
| 2-2-3 | `webui-architecture.md` §3.3, §4.4, §4.5: `CmJsTree` → `CmWunderbaum`, jsTree → Wunderbaum | `grep "CmWunderbaum"` |
| 2-2-4 | `webui-architecture.md` 끝에 "문서 이력" 표 추가 | `grep "문서 이력"` |
| 2-3-1 | `webui_custom_guide.md` §3.1 표에 `getButtonConfig(item)` 행 추가 | `grep "getButtonConfig"` |
| 2-3-2 | `webui_custom_guide.md` 끝에 "문서 이력" 표 추가 | `grep "문서 이력"` |
| 2-4-1 | `webui_flow_guide.md` §2.1 DataTables 3.1.4 명시 | `grep "DataTables 3.1.4"` |
| 2-4-2 | `webui_flow_guide.md` §2.2 jsTree → Wunderbaum, JstreeInfo → WunderbaumInfo, `cm.jstree.js` → `cm.tree.js` | `grep "Wunderbaum\\|WunderbaumInfo"` |
| 2-4-3 | `webui_flow_guide.md` §4.3, §5.2: `CmJsTree` → `CmWunderbaum` | `grep "CmWunderbaum"` |
| 2-4-4 | `webui_flow_guide.md` 끝에 "문서 이력" 표 추가 | `grep "문서 이력"` |
| 2-5-1 | `am_public_menu_policy.md` §7 문서 이력 1.1 추가 (변경 없음 명시) | `grep "1.1"` |

### 최종 절차

| 순서 | 작업 | 산출/검증 |
|---|---|---|
| F-1 | `aiworks/report/2026_10/task_m100_67_report.md` 작성 | 파일 존재 |
| F-2 | `aiworks/todos/2026_10/todo_20261016.md` 상태 갱신 | `grep "완료"` |
| F-3 | `git status --short` 확인 (수정/신규 0건 외 모두 커밋) | 커밋 대기 |
| F-4 | 작업지시자 최종 승인 요청 → 승인 후 커밋 | 승인 |

## 4. 단계별 완료 기준

### Stage 1 완료 기준

- [ ] `module-structure.md`에 `persistence-jpa-entity` / `persistence-jpa-entity-schema` 모듈이 1회 이상 등장
- [ ] `module-structure.md` §3.5 신규 도메인 예시에 `now-flm` / `now-ncf` / `now-sync` / `now-ai` 4종 모두 등장
- [ ] `module-structure.md` 끝에 "문서 이력" 표 존재
- [ ] `architecture.md`에 `HttpClient` (java.net.http) 1회 이상 등장
- [ ] `architecture.md`에 `CmGraphQLException` 1회 이상 등장
- [ ] `architecture.md`에 `now-flm` / `now-ncf` / `now-sync` / `now-ai` 각 1회 이상 등장
- [ ] `architecture.md`에 `now-admin-ai-server` 1회 이상 등장
- [ ] `architecture.md`에 `now-corp-persistence-jpa-entity` 1회 이상 등장
- [ ] `architecture.md` §"📜 Implementation Rules for AI"에 "Interface-First" / "Strict Layering" / "inter Layer" 3대 원칙 문구 보존
- [ ] `architecture.md` 끝에 "문서 이력" 표 존재
- [ ] `db-naming-guide.md` §3 도메인 표에 `flm` / `ncf` / `sync` / `ai` 4행 추가
- [ ] `db-naming-guide.md` §17 "문서 변경 이력" 1.1 추가
- [ ] AC-1, AC-2, AC-3, AC-4, AC-5, AC-8, AC-9, AC-10, AC-11, AC-13 (architecture/module-structure/db-naming 부분) 충족

### Stage 2 완료 기준

- [ ] `persistence-jpa-guide.md`에 `entity-schema` 1회 이상 등장
- [ ] `persistence-jpa-guide.md` 끝에 "문서 이력" 표 존재
- [ ] `webui-architecture.md`에 `Wunderbaum` / `AdminLTE 4.9.1` / `DataTables 3.1.4` 각 1회 이상 등장
- [ ] `webui-architecture.md`에 `CmWunderbaum` 1회 이상 등장
- [ ] `webui-architecture.md` 끝에 "문서 이력" 표 존재
- [ ] `webui_custom_guide.md` §3.1 표에 `getButtonConfig` 등장
- [ ] `webui_custom_guide.md` 끝에 "문서 이력" 표 존재
- [ ] `webui_flow_guide.md`에 `Wunderbaum` / `WunderbaumInfo` 1회 이상 등장
- [ ] `webui_flow_guide.md`에 `CmWunderbaum` 1회 이상 등장
- [ ] `webui_flow_guide.md` 끝에 "문서 이력" 표 존재
- [ ] `am_public_menu_policy.md` §7 "문서 이력" 1.1 추가
- [ ] AC-6, AC-7, AC-11, AC-13 (webui 3종/am_public_menu 부분) 충족

### 최종 완료 기준

- [ ] `task_m100_67_report.md` 작성 완료
- [ ] `todo_20261016.md`의 이슈 #67 행 "상태" 컬럼 = "완료"
- [ ] `git status --short` 결과 8개 문서 수정 + 보고서/plan/impl 신규 파일이 보임 (커밋 직전 상태)
- [ ] `git diff --stat docs/manual/` 결과 비어있지 않음 (실제 변경 발생)
- [ ] AC-12 충족

## 5. 단계별 검증

### Stage 1 검증 명령

```bash
# module-structure
grep -E "persistence-jpa-entity" docs/architecture/module-structure.md
grep -E "now-flm|now-ncf|now-sync|now-ai" docs/architecture/module-structure.md
grep "문서 이력" docs/architecture/module-structure.md

# architecture
grep -E "HttpClient" docs/manual/architecture.md
grep -E "CmGraphQLException" docs/manual/architecture.md
grep -E "now-flm|now-ncf|now-sync|now-ai" docs/manual/architecture.md
grep "now-admin-ai-server" docs/manual/architecture.md
grep "now-corp-persistence-jpa-entity" docs/manual/architecture.md
grep -E "Interface-First|Strict Layering" docs/manual/architecture.md
grep "문서 이력" docs/manual/architecture.md

# db-naming
grep -E "flm|ncf|sync|ai" docs/db/naming.md | head
grep "1.1" docs/db/naming.md
```

### Stage 2 검증 명령

```bash
# persistence-jpa
grep "entity-schema" docs/manual/persistence-jpa-guide.md
grep "문서 이력" docs/manual/persistence-jpa-guide.md

# webui-architecture
grep -E "Wunderbaum|AdminLTE 4.9.1|DataTables 3.1.4" docs/architecture/webui.md
grep "CmWunderbaum" docs/architecture/webui.md
grep "문서 이력" docs/architecture/webui.md

# webui_custom
grep "getButtonConfig" docs/manual/webui/customize.md
grep "문서 이력" docs/manual/webui/customize.md

# webui_flow
grep -E "Wunderbaum|WunderbaumInfo" docs/flows/webui.md
grep "CmWunderbaum" docs/flows/webui.md
grep "문서 이력" docs/flows/webui.md

# am_public_menu
grep "1.1" docs/reference/now-am/public-menu.md
```

### 최종 검증 명령

```bash
git status --short
git diff --stat docs/manual/
ls aiworks/report/2026_10/task_m100_67_report.md
```

## 6. 단계별 리스크

| 단계 | 리스크 | 영향 | 대응 |
|---|---|---|---|
| Stage 1 | `architecture.md`가 1300+ 라이어서 부분 수정 시 회귀 가능 | 무관한 섹션이 영향을 받을 수 있음 | § 단위로 patch, 매 작업 후 `git diff` 확인, 잘못 수정 시 `git checkout -- docs/manual/architecture.md` 후 재시도 |
| Stage 1 | `now-inter` 6 서브모듈이 기존 §"📂 모듈별 상세 설명"에 명시되지 않을 수 있음 | § 트리 다이어그램과 불일치 | §"1. 공통 및 인터페이스 계층" 아래에 짧은 "참고" 단락을 추가하여 별도 트리 다이어그램으로 안내 |
| Stage 2 | `webui-architecture.md` §3.5의 템플릿 표(이름/역할)가 코드와 부분 불일치할 수 있음 | 디버깅 표가 잘못된 정보를 줌 | 표 자체는 그대로 유지하되, §"3.5.4 현재 실사용이 확인되지 않은 템플릿" 절을 갱신 (cmView 외 추가/제거 확인) — 변경 최소 |
| Stage 2 | `webui_flow_guide.md` §2.2의 `JstreeInfo*` 5종이 실제 코드에 존재하지 않을 수 있음 | 표가 거짓 정보를 줌 | 코드 `cm.tree.js`에 `innerJS.info.setInfo('WunderbaumInfo', ...)` 등이 있는지 grep 확인 후 표 갱신 |
| Stage 2 | `am_public_menu_policy.md`는 정책 문서라 변경이 거의 없을 수 있음 | "변경 없음"으로 처리 | §7 "문서 이력" 1.1에 "이번 갱신에서 변경 없음" 명시 |
| Stage 2 | Plan에 없는 추가 변경(WunderbaumInfo 정확한 명칭 등) 발견 | 표가 여전히 부정확 | 작업지시자에게 보고 후 plan 갱신 또는 stage 보고서에 "추가 발견 사항"으로 기록 |
| 최종 | 커밋 시 메시지 컨벤션 위반 | 히스토리 관리 | `[docs] task_m100_67: ...` 형식 사용, Squash는 merge 직전 일괄 처리 |

## 7. 작업 순서 요약 (체크리스트)

```
□ Stage 1
  □ 1-1 module-structure.md
  □ 1-2 architecture.md
  □ 1-3 db-naming-guide.md
  □ Stage 1 검증 (grep/git)
  □ Stage 1 보고서 작성 (aiworks/working/2026_10/task_m100_67_stage1.md)
  □ 작업지시자 승인 요청
  □ 승인 후 커밋 (작업 브랜치 local/task67)

□ Stage 2
  □ 2-1 persistence-jpa-guide.md
  □ 2-2 webui-architecture.md
  □ 2-3 webui_custom_guide.md
  □ 2-4 webui_flow_guide.md
  □ 2-5 am_public_menu_policy.md
  □ Stage 2 검증 (grep/git)
  □ 작업지시자 승인 요청
  □ 승인 후 커밋

□ 최종
  □ task_m100_67_report.md 작성
  □ todo_20261016.md 갱신
  □ git status --short (0건 외 모두 커밋 완료 상태)
  □ 작업지시자 최종 승인
  □ 승인 후 커밋
```

---

**작성일**: 2026-10-16
**작성자**: AI Agent
**상태**: 사용자 승인 완료 (2026-10-16)
