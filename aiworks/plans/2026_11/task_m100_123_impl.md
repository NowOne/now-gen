# 구현계획서 — Issue #123 ShareConfig group tree | config 목록

| 항목 | 값 |
|---|---|
| Issue | [#123](https://github.com/NowOne/now-msa/issues/123) |
| 마일스톤 / 브랜치 | m100 (V1.0.0) / `local/task123` |
| 수행계획서 | `aiworks/plans/2026_11/task_m100_123.md` v1 (**승인 완료** — 2026-11-26, D1~D4 승인 / D5 기존 동작 유지) |
| 모드 / 위험도 | Interactive / HIGH — Full Task (5단계, Stage별 승인) |
| 작성일 | 2026-11-26 |

> 본 구현계획서는 **수행계획서 승인 이후** 작성되었으며, 승인 전에는 어떤 소스도 수정하지 않는다.

---

## 1. 확정된 설계 (수행계획서 §4 승인 결과)

| # | 결정 | 확정 내용 | 승인 |
|---|---|---|---|
| D1 | 연결 키 | `ShareGroup.groupId` ≡ `ShareConfig.configGroup` | 승인 (2026-11-26) |
| D2 | CONFIG 그룹 생성 | ShareGroup 관리 화면 `groupType` 선택지에 `CONFIG` 추가 + 로케일 `enums.shareGroupType.CONFIG` (ko/en) | 승인 (2026-11-26) |
| D3 | 트리 고정 조건 | `groupType='CONFIG'` AND `itemStatus='ENABLED'` | 승인 (2026-11-26) |
| D4 | 트리↔그리드 매핑 | `toGrid.filter = {'groupId':'configGroup'}` / `toGrid.edit = {'groupId':'configGroup'}` (EQUAL 정확 일치) | 승인 (2026-11-26) |
| D5 | 초기 상태 | **기존 동작 유지** — 트리 로드 시 첫 root 노드가 자동 선택되고 그 노드의 목록이 표시됨(`CmWubTree.afterLoaded` → `selectOnly` → `onSelected`). 별도 분기 코드 없음 | 승인 (2026-11-26, "그 기능 유지") |
| D1′ | **보정 (2026-11-26 승인)** | Stage 4 E2E 실측 결과 `ShareConfig.configGroup` 는 `ShareGroup.groupId` 가 아닌 **`ShareGroup.oid`** 를 저장하고 있음을 확인(시드 34건 전건 확인). 따라서 `toGrid.filter` / `toGrid.edit` 의 키를 **`'groupId'` → `'oid'`** 로 변경(허용 파일 #5, 2줄). 서버·DB·스키마 변경 0건 | 승인 (2026-11-26) |
| F2 | 초기 화면 목록 | **기본안 (a)** — 노드 정확 일치(EQUAL)만. CONFIG 루트에는 직속 config 가 0건이므로 최초 진입 시 목록 0건(트리는 정상 표시), 하위 그룹 클릭 시 해당 config 표시. (b) 첫 리프 자동선택 / (c) 서브트리 IN 집계는 **채택하지 않음** | 승인 (2026-11-26) |

### 1.1 D5 관련 구현 메모

- `CmTreeNaviGrid` 는 `grid.uiInfo.initFetchData = false` 로 두어 **그리드가 트리 선택 시점에만 조회**한다.
- `CmWubTree.afterLoaded()` 가 cache·기존 선택이 없으면 `getRootChildren()[0]` 을 `selectOnly` → `activate` → `CmTreeNaviGrid.onNaviSelected()` → `setGridFilter/setGridEdit` + `grid.reload(true)`.
- 따라서 "아무것도 선택되지 않으면 첫 노드 자동 선택"은 **프레임워크 기존 동작**이며, 별도 코드 추가가 필요 없다. (초기 화면 = 첫 CONFIG 그룹의 ShareConfig 목록)

---

## 2. 단계별 구현 계획 (5단계)

### Stage 1 — ShareGroup `CONFIG` 그룹타입 + 로케일

| 항목 | 내용 |
|---|---|
| 허용 파일 | ① `base/info/share/share.group.ui.info.js`<br>② `base/locales/share_message_ko.js`<br>③ `base/locales/share_message_en.js` |
| 변경 내용 | ① `groupTypeKeys = ['ROLE','PERM']` → `['ROLE','PERM','CONFIG']`<br>② `enums.shareGroupType` 에 `"CONFIG": "설정"` 추가<br>③ `enums.shareGroupType` 에 `"CONFIG": "Config"` 추가 |
| 검증 | `node --check` 3개 파일 / ko-en 로케일 키 1:1 비교(flatten) / `grep "CONFIG" share_message_*.js` |
| 롤백 | 커밋 1개 revert |
| 주의 | `ShareGroupGrid` 의 groupType 입력은 `createSelect` 이므로 선택지에 없으면 CONFIG 그룹 생성 불가. **기존 ROLE/PERM 동작 유지** |

### Stage 2 — ShareConfig 화면 레이아웃 + TreeNaviGrid 구성

| 항목 | 내용 |
|---|---|
| 허용 파일 | ④ `templates/admin/adminShareConfig.html`<br>⑤ `base/pagejs/share/admin.share.config.js` |
| 변경 내용 | ④ `adminHrGroupUser.html` 패턴으로 2열 구성: `col-sm-3` → `ui/cmSimpleTree :: ui-content ('ShareGroup','domain.shareGroup.entity')` (selector `#tree-simple-ShareGroup-cont-wrap`), `col-sm-9` → `ui/cmGrid :: ui-content ('ShareConfig','domain.shareConfig.entity')` (selector `#grid-ShareConfig-cont-wrap`)<br>⑤ `getPageGrid` → `CmTreeNaviGrid` 로 교체:<br>· navi: `treeType:'WubTree'`, uiInfo = `innerJS.info.getTreeInfo('ShareGroupGrid','WubtreeInfoSimple','ShareGroupValidate')`, `fixedColumnList:[{groupType,CONFIG,EQUAL},{itemStatus,ENABLED,EQUAL}]`, params `{prefix:'sc', type:'simple'}`<br>· grid: uiInfo = `innerJS.info.getGridInfo('ShareConfigGrid','DataTableInfo','ShareConfigValidate')`<br>· `toGrid.filter = {'groupId':'configGroup'}`, `toGrid.edit = {'groupId':'configGroup'}`<br>· `destroyPage` 에 `shareConfigTreeNaviGrid.destroy()` |
| 검증 | `node --check` 1개 파일 / Thymeleaf selector id 와 JS selector 일치 확인(`#tree-simple-ShareGroup-cont-wrap`, `#grid-ShareConfig-cont-wrap`) / `getTreeInfo('ShareGroupGrid', ...)` 대상 정보가 `base/info/share/share.group.ui.info.js` 에 정의되어 있음 확인 / `listShareGroup` GQL 등록 확인(`base/info/share/share.group.gql.query.js`) |
| 롤백 | 커밋 1개 revert (화면 원복) |
| 위험 | `share.group.ui.info.js` 의 `ShareGroupGrid` 는 `inputform/viewform` 이 켜져 있어도 simple 트리 경로에서는 사용되지 않음(`now-hr` `HrGroupGrid` 동일 패턴 · 검증된 선례) |

**허용 파일 밖 변경 금지**: `base/info/share/share.config.ui.info.js` 는 **수정하지 않는다**(configGroup 입력은 트리 선택값이 자동 입력되고, 수동 입력도 가능한 상태를 유지).

### Stage 3 — 번들 재생성 + 정적 검증

| 항목 | 내용 |
|---|---|
| 허용 파일 | ⑥ `dist/js/nowjs.infos.min.js`<br>⑦ `dist/js/nowjs.locales.min.js` (생성 산출물) |
| 변경 내용 | `./gradlew :now-cm:now-cm-webui:minifyJS` 실행으로 재생성 |
| 검증 | ① 빌드 종료 코드 0 / `BUILD SUCCESSFUL`<br>② `grep -c "CONFIG" dist/js/nowjs.infos.min.js dist/js/nowjs.locales.min.js` > 0<br>③ `node --check` 2개 min 파일<br>④ `git status` 로 변경 파일이 ⑥⑦ 뿐인지 확인(범위 외 파일 변경 0건)<br>⑤ **번들 외 임의 파일 재생성 금지** (`spotlessApply` 등 미실행) |
| 롤백 | 커밋 1개 revert |

### Stage 4 — 관리자 서버 E2E

| 항목 | 내용 |
|---|---|
| 허용 파일 | 소스 변경 없음(검증 전용). 보고서 `aiworks/working/2026_11/task_m100_123_stage4.md` 만 추가 |
| 전제 | `:now-cm:now-cm-webui:jar` 재빌드 후 `now-admin-mvc-server` 재기동 (포트 8021, H2 `nowone_db`, 관리자 `test` / `12345`) — #122 Stage 4와 동일 절차 |
| E2E 항목 | E1 화면: 좌측 CONFIG 트리 표시(다른 groupType 그룹 미표시, DISABLED 미표시)<br>E2 초기 상태: 첫 노드 자동 선택 → 우측 목록이 그 그룹의 config 만 표시(D5)<br>E3 노드 선택 → 목록 재필터(GraphQL `listShareConfig` 의 `columnList` 에 `configGroup`/`EQUAL` 포함)<br>E4 등록 → `configGroup` 자동 입력값 확인 / 저장 후 목록 재현<br>E5 수정·삭제·상세 정상<br>E6 필터 검색 정상(필터 입력 + 검색 버튼)<br>E7 회귀: ShareGroup 관리 화면에서 CONFIG 타입 그룹 생성·수정 가능(D2), ROLE/PERM 동작 유지<br>E8 콘솔 신규 오류 0건 |
| 검증 | 위 항목별 PASS/FAIL 표로 기록, 실패 시 동일 Stage 에서 수정 후 재검증 |

### Stage 5 — 최종 결과보고서 + todos 갱신

| 항목 | 내용 |
|---|---|
| 허용 파일 | ⑧ `aiworks/report/2026_11/task_m100_123_report.md`<br>⑨ `aiworks/todos/2026_11/todo_20261126.md` |
| 내용 | 수락 조건별 충족표 / Stage별 검증 결과 / 변경 파일 목록 / 남은 사항(운영 데이터 정합화 등) / 롤백 방법 |
| 이후 | 최종 승인 → 통합(병합·push) → Issue #123 종료 (각각 별도 승인) |

---

## 3. 허용 파일 총괄 (§5 scope)

| # | 파일 |
|---|---|
| 1 | `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/info/share/share.group.ui.info.js` |
| 2 | `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/locales/share_message_ko.js` |
| 3 | `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/locales/share_message_en.js` |
| 4 | `now-cm/now-cm-webui/src/main/resources/templates/admin/adminShareConfig.html` |
| 5 | `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/pagejs/share/admin.share.config.js` |
| 6 | `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/dist/js/nowjs.infos.min.js` (생성 산출물) |
| 7 | `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/dist/js/nowjs.locales.min.js` (생성 산출물) |
| 8 | `aiworks/report/2026_11/task_m100_123_report.md` |
| 9 | `aiworks/todos/2026_11/todo_20261126.md` |
| 10 | `aiworks/working/2026_11/task_m100_123_stage{N}.md` |

**범위 밖(변경 금지)**: `now-share` 서버 코드 · `docs/db/dbml/share.dbml` · GraphQL 스키마 · `now-mvc-server` 라우팅 매핑 · `base/ui/cm/*.js` 공용 클래스 · `now-cm-webui` 의 다른 도메인 UI 정보.

---

## 4. 롤백 계획

- Stage 커밋 1개 = 롤백 단위 (`git revert <sha>` 또는 브랜치 삭제).
- DB 스키마·운영 DDL·데이터 마이그레이션 없음 → 롤백 비용 최소.
- 번들 산출물(⑥⑦)은 Stage 3 커밋에 포함되어 함께 롤백된다.

---

## 5. 승인 요청

1. **구현계획서 v1 승인** — 위 5개 단계 정의와 허용 파일 목록(§3).
2. 승인 후 Stage 1 구현 착수 → Stage 1 보고서(`aiworks/working/2026_11/task_m100_123_stage1.md`) + 커밋 → **Stage 1 승인 요청** (Stage별 승인).
