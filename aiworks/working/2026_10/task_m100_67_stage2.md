# 단계별 완료 보고서 - Stage 2 — #67

## 1. 작업 개요

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #67 |
| 단계 | Stage 2 — 영속성/WebUI/도메인 운영 문서 5종 |
| 대상 문서 | `docs/manual/persistence-jpa-guide.md`, `webui-architecture.md`, `webui_custom_guide.md`, `webui_flow_guide.md`, `am_public_menu_policy.md` |
| 작업 브랜치 | `local/task67` |
| 작업 일자 | 2026-10-16 |

## 2. 변경 사항

### 2.1 `docs/manual/persistence-jpa-guide.md`

| 변경 위치 | 변경 내용 |
|---|---|
| §1 ④ (신규) | "Multi-tenant 도메인의 Entity/Schema 분리" 절 추가. `-persistence-jpa-entity` / `-persistence-jpa-entity-schema` 모듈의 책임과 적용 도메인(`now-corp`, `now-login`) 명시, module-structure.md §3.6 교차 참조 |
| §2 ③ AbstractJPAAdapter | 항목 끝에 "Multi-tenant 분리 모듈 호환" 항목 1줄 추가 |
| 끝 | "문서 이력" 표 1.1 추가 |

### 2.2 `docs/architecture/webui.md`

| 변경 위치 | 변경 내용 |
|---|---|
| §2.1 라이브러리 | `jsTree` → `Wunderbaum (mar10)`, `DataTables` → `DataTables 3.1.4`, `AdminLTE` → `AdminLTE 4.9.1` 갱신 |
| §2.1 UI 클래스 | `cm.jstree.js` 제거, `cm.tree.js` (Wunderbaum 어댑터) 명시, `cm.datatables.js` (DataTables 3.1.4 기반) 명시 |
| §2.2 헤더 기능 | "테마 선택"에 `theme-dark` (2026-10 추가) 추가 |
| §3.3 `cmTree.html` | `jsTree 렌더링 영역` → `Wunderbaum(mar10.Wunderbaum) 렌더링 영역` |
| §3.5.1/§3.5.2 표 | `CmJsTree` → `CmWunderbaum` 일괄 갱신 (5행) |
| §4.4 클래스 계층 | `CmJsTree` → `CmWunderbaum` 트리 갱신, `cm.jstree.js` → `cm.tree.js` 갱신 |
| §4.5 각 클래스 역할 | `CmJsTree` 절 → `CmWunderbaum` 절로 전면 교체 (Wunderbaum/mar10.Wunderbaum, dark mode 지원, `WunderbaumInfo*` 명시) |
| 끝 | "문서 이력" 표 1.1 추가 |

### 2.3 `docs/manual/webui/customize.md`

| 변경 위치 | 변경 내용 |
|---|---|
| §3.1 override 지점 표 | `getButtonConfig(item)` 행 추가 ("Tree 화면에서 노드별 버튼 구성을 동적으로 만들 때 사용 (2026-10 분리됨)") |
| 끝 | "문서 이력" 표 1.1 추가 |

### 2.4 `docs/flows/webui.md`

| 변경 위치 | 변경 내용 |
|---|---|
| §1.1 흐름 | `CmJsTree` → `CmWunderbaum` |
| §2.1 Grid 기본 설정 | "DataTables 3.1.4 기반" 명시 |
| §2.2 Tree 기본 설정 | 기준 파일 `cm.jstree.js` → `cm.tree.js`, `JstreeInfo*` 5종 → `WunderbaumInfo*` 5종 일괄 갱신 |
| §4.3 호출 흐름 | `CmJsTree` → `CmWunderbaum`, `jsTree core.data` → `Wunderbaum core.data` |
| §5.2 Tree 예시 | `JstreeInfo` → `WunderbaumInfo`, `CmJsTree` → `CmWunderbaum`, `jsTree 프리셋` → `Wunderbaum 프리셋` |
| §7.3 새 Tree 화면 | `CmJsTree` → `CmWunderbaum` |
| 끝 | "문서 이력" 표 1.1 추가 |

### 2.5 `docs/reference/now-am/public-menu.md`

| 변경 위치 | 변경 내용 |
|---|---|
| §7 문서 이력 | 1.1 행 추가 (본문 변경 없음 명시, §3.3(중복 처리) / §5(관련 SQL 키)가 현재 코드와 일치 확인, multi-tenant `client_oid` 활성화 시 별도 이슈로 갱신 예정) |

## 3. AC 충족 현황

| AC | 내용 | 충족 | 검증 |
|---|---|---|---|
| AC-6 | `webui-architecture.md`에 Wunderbaum, dataTables 3.1.4, AdminLTE 4.9.1 반영 | ✅ | 3개 키워드 모두 발견 |
| AC-7 | `webui_custom_guide.md` §3.1 override 표에 `getButtonConfig` 추가 | ✅ | 1회 발견 |
| AC-11 | 모든 8개 문서에 문서 이력 표 추가 (Stage 2분: 5개) | ✅ | 5개 문서 모두 grep 통과 |
| AC-13 | 8개 문서 상호 참조 링크 보존 | ✅ | webui-architecture ↔ webui_flow_guide ↔ webui_custom_guide 상호 링크 유지 |

## 4. 변경 규모

```text
 docs/reference/now-am/public-menu.md   |  2 +
 docs/manual/persistence-jpa-guide.md   | 14 +++++++++++++++
 docs/architecture/webui.md      | 19 +++++++++++++++----
 docs/manual/webui/customize.md      |  6 ++++++
 docs/flows/webui.md        | 31 +++++++++++++++++++------------
 5 files changed, 55 insertions(+), 17 deletions(-)
```

## 5. 인코딩 무결성

UTF-8 손실 문자(U+FFFD) 검사 결과 — 모두 0건:

| 파일 | U+FFFD count |
|---|---|
| `docs/manual/persistence-jpa-guide.md` | 0 |
| `docs/architecture/webui.md` | 0 |
| `docs/manual/webui/customize.md` | 0 |
| `docs/flows/webui.md` | 0 |
| `docs/reference/now-am/public-menu.md` | 0 |

## 6. 발견된 부수 사항

- `webui-architecture.md`의 §3.5 표(템플릿/역할/JS)에는 여전히 `admin.iamauth.js`, `otpUser` 등 과거 명명(`iam-*` 디렉터리)이 남아 있으나, 본 작업 범위(라이브러리/Tree 갱신)와는 별개이므로 변경하지 않음. 후속 이슈로 디렉터리 명명 일관성 정리 검토.
- `webui-architecture.md`의 §3.5.4 "현재 실사용이 확인되지 않은 템플릿" 절은 `cmView.html` 1건만 언급하는데, 그 외 미사용 템플릿이 더 있을 수 있음(별도 grep 필요). 본 task 범위 외.
- `am_public_menu_policy.md`의 SQL 키(`query.am.menu.with.perm.list.public` 등)는 code grep 결과 실제 키와 일치하므로 변경 불필요.

## 7. 커밋 정책

본 보고서는 작업지시자 승인 후 `local/task67` 브랜치에서 커밋 예정.

커밋 메시지 (안):
```
[docs] task_m100_67 stage2: 운영/도메인 문서 5종 최신화
```

## 8. 다음 단계

- [ ] 작업지시자 승인
- [ ] `git add docs/manual/persistence-jpa-guide.md docs/architecture/webui.md docs/manual/webui/customize.md docs/flows/webui.md docs/reference/now-am/public-menu.md aiworks/working/2026_10/task_m100_67_stage2.md`
- [ ] 커밋 (작업지시자 승인 후)
- [ ] 최종 보고서 작성 (`aiworks/report/2026_10/task_m100_67_report.md`)
- [ ] todo 갱신
- [ ] 최종 커밋

---

**작성일**: 2026-10-16
**작성자**: AI Agent
**상태**: 작업지시자 승인 대기
