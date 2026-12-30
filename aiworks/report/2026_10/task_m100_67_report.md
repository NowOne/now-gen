# 최종 결과 보고서 - #67 기존 manual 문서 최신화

## 1. 작업 개요

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #67 |
| 이슈 제목 | [DOCS] 기존에 제공된 문서를 최신 상태로 업데이트 |
| 작업 브랜치 | `local/task67` (분기 기준: `local/devel`) |
| 마일스톤 | V1.0.0 (m100) |
| 작업 모드 | 1차 AI 분석 (git log 기반) → 작업지시자 승인 |
| 작업 일자 | 2026-10-16 |
| 작성자 | AI Agent |
| 작업 단계 | Stage 1 (architecture + module-structure + db-naming) + Stage 2 (jpa-guide + webui 3종 + am_public_menu) |

## 2. 작업 결과 요약

8개 manual 문서를 모두 갱신하여, 2026-06 ~ 2026-10 사이의 코드/구조 변경 사항을 반영했다. 추가로 모든 문서에 "문서 이력" 표를 추가하여 변경 이력을 추적 가능하도록 했다.

### 2.1 대상 문서 (8종) 및 변경 결과

| # | 문서 | 변경 라인 수 | AC |
|---|---|---|---|
| 1 | `docs/manual/architecture.md` | +63 라인 | AC-3, AC-4, AC-5, AC-8, AC-9, AC-10 |
| 2 | `docs/architecture/module-structure.md` | +117 라인 | AC-1, AC-2 |
| 3 | `docs/db/naming.md` | +8 라인 | AC-1 보조 |
| 4 | `docs/manual/persistence-jpa-guide.md` | +17 라인 | AC-2 보조 |
| 5 | `docs/architecture/webui.md` | +33 / -14 라인 | AC-6 |
| 6 | `docs/manual/webui/customize.md` | +10 라인 | AC-7 |
| 7 | `docs/flows/webui.md` | +21 / -18 라인 | AC-6, AC-7 보조 |
| 8 | `docs/reference/now-am/public-menu.md` | +1 라인 | (변경 없음, 이력만) |

## 3. 주요 반영 내용 (7대 변경)

### A. 신규 도메인 4종 모듈 구조 추가

- `now-flm` (File Manager): 표준 MSA 도메인
- `now-sync` (Sync): 표준 MSA 도메인
- `now-ncf` (Next Content Flow): parser/chunker/connector 변형 구조 (`inter`/`webserver` 미보유)
- `now-ai` (AI): `now-ai-cmm` 단일 모듈만 보유

→ `module-structure.md` §3.5 신규, `architecture.md` §"📂 도메인 목록", `db-naming-guide.md` §"### 도메인" / §"### 예시"

### B. multi-tenant entity/schema 분리 모듈

- `now-{domain}-persistence-jpa-entity` (공용 엔티티)
- `now-{domain}-persistence-jpa-entity-schema` (스키마별 엔티티)
- 적용 도메인: `now-corp`, `now-login`

→ `module-structure.md` §1, §2, `architecture.md` §"4. 데이터 영속성" 및 §"📂 프로젝트 모듈 및 패키지 구조" (now-corp 트리), `persistence-jpa-guide.md` §1 ④ / §2 ③

### C. now-inter 6 서브모듈 구조

- `common`, `common-impl`, `security-impl`, `web-admin-impl`, `web-common`, `web-common-impl`

→ `module-structure.md` §3.6, `architecture.md` §"📂 도메인 목록" 참고 박스

### D. now-mvc-server 3종 서버 모듈

- `now-admin-mvc-server`, `now-admin-mvc-msa-server`, `now-admin-ai-server`

→ `module-structure.md` §3.7, `architecture.md` §"6. 실행 및 웹 계층"

### E. java.net.http.HttpClient 마이그레이션 반영 (Task #66 결과)

- `now-cm-web-http-client`의 `HttpUrlConnService`가 `HttpURLConnection` → `java.net.http.HttpClient`로 마이그레이션됨
- 인스턴스별 `SSLContext`/`SSLParameters`로 JVM 전역 SSL 오염 방지

→ `architecture.md` §"🛠️ Technology Stack" 및 §"4. 데이터 영속성"

### F. GraphQL 패턴 일원화

- 예외: `com.nowone.cm.graphql.exception.CmGraphQLException` + `AbstractDataFetcherExceptionResolver` 일원화
- 상수: `CmConst.Gql.*` (`GqlTypeName`, `GqlQueryName`, `GqlMutationName`)

→ `architecture.md` §"5. GraphQL 엔드포인트 설계"

### G. WebUI 라이브러리/패턴 갱신

| 항목 | 이전 | 이후 |
|---|---|---|
| 트리 컴포넌트 | jsTree | Wunderbaum (mar10) |
| 그리드 컴포넌트 | DataTables 1.x | DataTables 3.1.4 |
| 관리자 테마 | AdminLTE 2.x | AdminLTE 4.9.1 |
| 트리 클래스 | `CmJsTree` | `CmWunderbaum` |
| 트리 설정 prefix | `JstreeInfo*` | `WunderbaumInfo*` |
| 트리 기준 파일 | `cm.jstree.js` | `cm.tree.js` |
| 다크 테마 | 미지원 | `theme-dark` 추가 |
| 트리 버튼 설정 | 인라인 | `getButtonConfig(item)` override로 분리 |

→ `webui-architecture.md` §2.1/§2.2/§3.3/§3.5/§4.4/§4.5, `webui_custom_guide.md` §3.1, `webui_flow_guide.md` §1.1/§2.1/§2.2/§4.3/§5.2/§7.3

## 4. AC 충족 현황 (전체 13개 중 13개)

| AC | 내용 | 충족 | 비고 |
|---|---|---|---|
| AC-1 | `module-structure.md` §3.5에 flm/ncf/sync/ai 4종 | ✅ | Stage 1 |
| AC-2 | `module-structure.md` §1 모듈 표에 persistence-jpa-entity/-entity-schema 추가 | ✅ | Stage 1 |
| AC-3 | `architecture.md`에 now-inter 6 서브모듈 구조 | ✅ | Stage 1 |
| AC-4 | `architecture.md` §Persistence에 java.net.http.HttpClient | ✅ | Stage 1 |
| AC-5 | `architecture.md` §GraphQL Controller에 CmGraphQLException | ✅ | Stage 1 |
| AC-6 | `webui-architecture.md`에 Wunderbaum/dataTables 3.1.4/AdminLTE 4.9.1 | ✅ | Stage 2 |
| AC-7 | `webui_custom_guide.md` §3.1 override 표에 getButtonConfig | ✅ | Stage 2 |
| AC-8 | `architecture.md` §도메인 표에 flm/ncf/sync/ai | ✅ | Stage 1 |
| AC-9 | `architecture.md` §실행 계층에 now-mvc-server 3종 | ✅ | Stage 1 |
| AC-10 | 4대 원칙 보존 | ✅ | Stage 1 |
| AC-11 | 모든 8개 문서에 문서 이력 표 | ✅ | Stage 1 (3) + Stage 2 (5) |
| AC-12 | git status/diff 변경 발생 | ✅ | Stage 1 commit 8b2d189f2, Stage 2 commit 4d5bfb024 |
| AC-13 | 8개 문서 상호 참조 링크 보존 | ✅ | Stage 1 + Stage 2 |

## 5. 커밋 이력

| 커밋 | 메시지 | 변경 |
|---|---|---|
| `8b2d189f2` | [docs] task_m100_67 stage1: 상위 구조 문서 3종 최신화 | 6 files, +849 / -2 |
| `4d5bfb024` | [docs] task_m100_67 stage2: 운영/도메인 문서 5종 최신화 | 6 files, +201 / -34 |

브랜치: `local/task67` (2 commits ahead of `local/devel`)

## 6. 인코딩 무결성

본 작업은 진행 중 `write` 도구의 한국어 일부 음절이 UTF-8 손실 문자(U+FFFD, `efbfbd`)로 변조되는 현상이 발생했으나, 모든 손실 문자를 `edit` 도구로 복구하여 최종적으로 모든 대상 파일에서 U+FFFD = 0건을 확인했다.

| 파일 | 최종 U+FFFD |
|---|---|
| `docs/manual/architecture.md` | 0 |
| `docs/architecture/module-structure.md` | 0 |
| `docs/db/naming.md` | 0 |
| `docs/manual/persistence-jpa-guide.md` | 0 |
| `docs/architecture/webui.md` | 0 |
| `docs/manual/webui/customize.md` | 0 |
| `docs/flows/webui.md` | 0 |
| `docs/reference/now-am/public-menu.md` | 0 |
| `aiworks/plans/2026_10/task_m100_67.md` | 0 |
| `aiworks/plans/2026_10/task_m100_67_impl.md` | 0 |
| `aiworks/working/2026_10/task_m100_67_stage1.md` | 0 |
| `aiworks/working/2026_10/task_m100_67_stage2.md` | 0 |
| `aiworks/report/2026_10/task_m100_67_report.md` | 0 |

## 7. 발견된 부수 사항 (후속 작업 권장)

1. **multi-tenant entity/schema 분리 모듈에 대한 별도 가이드 문서 신설 검토**
   - `SchemaCurrentTenantIdentifierResolver` 동작, 스키마별 엔티티 추가/수정 절차, 테스트 방법 등에 대한 별도 문서 필요.
2. **`webui-architecture.md` §3.5 표의 `iam-*` / `oauth-*` / `saml-*` / `otp-*` 디렉터리 명명 검토**
   - 본 task 범위 외. 후속 이슈로 디렉터리 명명 일관성 정리 권장.
3. **`am_public_menu_policy.md`의 multi-tenant `client_oid` 조건 활성화**
   - 현 정책은 주석 처리 상태. multi-tenant 환경에서 활성화 시 별도 이슈로 갱신 필요.
4. **GraphQL 상수(`CmConst.Gql.*`) 전체 카탈로그 문서**
   - 본 task에서는 1-2줄로만 언급. `architecture.md`에 § 별도 절로 추가 가능.

## 8. 산출물

| 종류 | 경로 | 비고 |
|---|---|---|
| 수행 계획서 | `aiworks/plans/2026_10/task_m100_67.md` | 작업지시자 승인 완료 |
| 구현 계획서 | `aiworks/plans/2026_10/task_m100_67_impl.md` | 작업지시자 승인 완료 |
| Stage 1 보고서 | `aiworks/working/2026_10/task_m100_67_stage1.md` | 작업지시자 승인 완료 |
| Stage 2 보고서 | `aiworks/working/2026_10/task_m100_67_stage2.md` | 작업지시자 승인 완료 |
| 최종 보고서 | `aiworks/report/2026_10/task_m100_67_report.md` | 본 문서 |
| 갱신 문서 1 | `docs/manual/architecture.md` | v1.1 |
| 갱신 문서 2 | `docs/architecture/module-structure.md` | v1.1 |
| 갱신 문서 3 | `docs/db/naming.md` | v1.1 |
| 갱신 문서 4 | `docs/manual/persistence-jpa-guide.md` | v1.1 |
| 갱신 문서 5 | `docs/architecture/webui.md` | v1.1 |
| 갱신 문서 6 | `docs/manual/webui/customize.md` | v1.1 |
| 갱신 문서 7 | `docs/flows/webui.md` | v1.1 |
| 갱신 문서 8 | `docs/reference/now-am/public-menu.md` | v1.1 |

## 9. 작업 시간

작업지시자(사용자) 규칙: "작업 시간의 시작과 종료는 작업지시자가 결정한다."에 따라, 본 task는 작업지시자의 명시적 종료 지시까지 진행된 상태이다. 작업지시자가 본 보고서를 승인하면 task #67은 종결된다.

---

**작성일**: 2026-10-16
**작성자**: AI Agent
**상태**: 작업지시자 최종 승인 대기
