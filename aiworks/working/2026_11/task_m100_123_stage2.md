# Stage 2 완료보고서 — ShareConfig 화면 레이아웃 + TreeNaviGrid 구성

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#123](https://github.com/NowOne/now-msa/issues/123) / m100 (V1.0.0) |
| 브랜치 | `local/task123` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_123_impl.md` v1 §2 Stage 2 |
| Stage | 2 / 5 |
| 작성일 | 2026-11-26 |

## 1. Stage 2 목표

`adminShareConfig` 화면을 **좌측 ShareGroup(CONFIG) 트리 | 우측 ShareConfig 목록** 2열 구조로 바꾸고,
`CmTreeNaviGrid` 로 트리 선택 → 그리드 필터/입력값 연결(설계 결정 D1·D3·D4)을 구성한다.

## 2. 변경 파일 (허용 목록 #4~#5)

| # | 파일 | 변경 내용 |
|---|---|---|
| 4 | `now-cm/now-cm-webui/src/main/resources/templates/admin/adminShareConfig.html` | `row m-0` 2열 구성: `col-sm-3` → `ui/cmSimpleTree :: ui-content ('ShareGroup','domain.shareGroup.entity')`, `col-sm-9` → `ui/cmGrid :: ui-content ('ShareConfig','domain.shareConfig.entity')` |
| 5 | `.../base/pagejs/share/admin.share.config.js` | `getPageGrid` 단독 그리드 → `CmTreeNaviGrid` 로 교체 (navi: ShareGroup 단순 트리, grid: ShareConfig) |

### 2.1 `admin.share.config.js` 핵심 코드

```javascript
const shareConfigGroupTreeInfo = innerJS.ui.BaseUiUtil.getTreeUiInfo({ uiType: 'WubtreeInfoSimple', entity: 'ShareGroup' });
const shareConfigGridInfo     = innerJS.ui.BaseUiUtil.getGridUiInfo({ uiType: 'DataTableInfo', entity: 'ShareConfig' });

const compInfo = {
    navi: {
        treeType: 'WubTree',
        fixedColumnList: [
            {column: 'groupType',  keyword: 'CONFIG',  opType: 'EQUAL'},
            {column: 'itemStatus', keyword: 'ENABLED', opType: 'EQUAL'}
        ],
        selector: '#tree-simple-ShareGroup-cont-wrap',
        uiInfo: shareConfigGroupTreeInfo,
        params: {prefix: 'sc', type: 'simple'}
    },
    grid: {selector: '#grid-ShareConfig-cont-wrap', uiInfo: shareConfigGridInfo, params: {}},
    toGrid: {
        filter: {'groupId': 'configGroup'},   /* D1: groupId ≡ configGroup */
        edit:   {'groupId': 'configGroup'}
    }
};
const shareConfigTreeNaviGrid = new innerJS.ui.CmTreeNaviGrid(compInfo);
```

- **레퍼런스**: `now-hr` 의 `pagejs/hr/admin.hr.dept.user.js`(트리 `groupType` 고정 + `toGrid.filter={'oid':'groupOid'}`) 동일 패턴.
- **D5(기존 동작 유지)**: 별도 분기 코드 없음. `CmTreeNaviGrid` 가 그리드의 `initFetchData=false` 로 두어 그리드는 트리 선택 시점에만 조회하고, `CmWubTree.afterLoaded()` 가 첫 root 노드를 `selectOnly` → `onNaviSelected` → 필터 주입 + `grid.reload(true)` 로 초기 목록이 결정된다.

## 3. 검증 결과

| # | 명령/방법 | 결과 | 근거 |
|---|---|---|---|
| V1 | `node --check` (변경 JS 1종) | **PASS** | 오류 0 (1/1 OK) |
| V2 | Thymeleaf 생성 selector ↔ JS selector 일치 | **PASS** | `cmSimpleTree.html` → `tree-simple-'+${entity}+'-cont-wrap'` = `#tree-simple-ShareGroup-cont-wrap` ↔ JS ①, `cmGrid.html` → `grid-'+${entity}+'-cont-wrap'` = `#grid-ShareConfig-cont-wrap` ↔ JS ② |
| V3 | 트리 UI 정보 정의 확인 | **PASS** | `getTreeInfo('ShareGroupGrid','WubtreeInfoSimple','ShareGroupValidate')` — `base/info/share/share.group.ui.info.js` 에 `ShareGroupGrid`(parentName=parentOid, titleName=groupName)·`ShareGroupValidate` 정의 확인 |
| V4 | 그리드 UI 정보 정의 확인 | **PASS** | `getGridInfo('ShareConfigGrid','DataTableInfo','ShareConfigValidate')` — `base/info/share/share.config.ui.info.js` 에 정의 확인. `configGroup` 에 `filter: createFilterInput()` 존재 → `setFilterValue('configGroup', …)` 동작 조건 충족 |
| V5 | 트리 데이터 필드 확인 | **PASS** | `share.group.gql.query.js` 의 `shareGroupProps` 에 `groupId`/`groupType`/`itemStatus` 포함 → `toGrid.filter` 의 `naviItem['groupId']` 참조 가능 |
| V6 | 서버 필터 지원 확인 | **PASS** | `listShareGroup(searchParam)` / `listShareConfig(searchParam)` — `SearchParam` 기반 컬럼 필터, 텍스트 필터 기본 opType `EQUAL` (`cm.ui.common.js` 1913행 `let opType = 'EQUAL'`) |
| V7 | `git status` 범위 확인 | **PASS** | 소스 2종 + Stage 보고서 외 변경 0건 |
| V8 | 빌드·E2E | **NOT_RUN** | Stage 3(번들)·Stage 4(E2E) 예정 |

## 4. 수락 조건 대비

| 수락 조건 | 상태 | 확인 근거 |
|---|---|---|
| AC1 좌측 CONFIG 트리 표시 | 구현 완료 / E2E는 Stage 4 | V3, V6 |
| AC2 노드 선택 시 목록 필터 | 구현 완료 / E2E는 Stage 4 | V4, V5, V6 |
| AC3 등록 시 configGroup 자동 입력 | 구현 완료 / E2E는 Stage 4 | `toGrid.edit` (구현계획 §2 Stage 2) |
| AC4 우측 목록 기존 기능 유지 | 구현 완료 / E2E는 Stage 4 | `ShareConfigGrid` 정보 변경 0건 |

## 5. 위험 · 남은 사항

| 항목 | 상태 | 비고 |
|---|---|---|
| `share.group.ui.info.js` 의 `ShareGroupGrid` 이 `inputform/viewform/remove` 을 포함 | 위험 낮음 | `now-hr` `HrGroupGrid` 동일 구조로 simple 트리 경로에서 사용 검증된 선례. 실제 동작은 Stage 4 E1~E2 에서 확인 |
| CONFIG 그룹이 운영 DB 에 없음 | 수용 | 트리가 비어 보일 수 있음. 운영 데이터는 범위 밖(수행계획 §6) |
| 다른 타입 그룹이 CONFIG 트리에 섞임 | 제약 | `groupType='CONFIG'` 고정 필터로 배제. `parent_oid` 가 다른 타입 부모를 가진 CONFIG 노드는 트리에서 사라질 수 있음 → CONFIG 그룹은 루트/타입 내 계층으로 운영 |
| 번들 미반영 (Stage 1 로케일) | Stage 3 예정 | 페이지 JS 는 `base/pagejs` 직접 제공되어 즉시 반영, `info`/`locales` 는 번들 재생성 필요 |

## 6. 작업지시자 승인 요청

- Stage 2(2개 파일 변경 + 정적 검증 PASS) 승인 → Stage 3(번들 재생성) 착수
