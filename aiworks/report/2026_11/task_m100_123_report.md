# 최종 결과보고서 — [SHARE] ShareConfig 를 group으로 나누어 보여줌 (Issue #123)

| 항목 | 값 |
|---|---|
| Provider / Project / Issue | github / NowOne/now-msa / [#123](https://github.com/NowOne/now-msa/issues/123) (OPEN) |
| 마일스톤 / 브랜치 | m100 (V1.0.0) / `local/task123` (기준 `805f7e686`) |
| 모드 / 위험도 | Interactive / **HIGH** — Full Task (수행·구현계획 분리, 5단계) |
| 수행계획서 / 구현계획서 | `aiworks/plans/2026_11/task_m100_123.md` (v1 + D1′ 보정) / `aiworks/plans/2026_11/task_m100_123_impl.md` (v1 + D1′ 보정) |
| 작성일 | 2026-11-26 |

---

## 1. 목표 달성 결과

Issue 요구: **ShareConfig 를 group 으로 나누어 보여준다 (group tree | config 목록)** — `ShareGroup` 의 `groupType = CONFIG` 그룹 이용.

| 수락 조건 | 결과 | 근거 |
|---|---|---|
| AC1 좌측에 `groupType='CONFIG'` ShareGroup 트리 표시 | **충족** | `/adm/share-config` 좌측에 `설정` + 6개 하위 설정 그룹 표시, ROLE/PERM 그룹 미표시 |
| AC2 노드 선택 시 해당 그룹의 ShareConfig 만 표시 | **충족** | `캐시 설정` 선택 → 7건(시드 7건 일치), `SSO 설정` 선택 → 11건(서버 EQUAL 조회로 확인, 화면은 페이지 크기 10) |
| AC3 등록 시 `configGroup` 자동 입력 | **충족** | 등록 폼 `configGroup=sharegroup0011` 자동 입력 → 저장 후 목록 반영 |
| AC4 우측 목록 기존 기능(검색/상세/수정/삭제/status) 유지 | **충족** | 상세 모달 값 확인, 삭제 Confirm 후 목록 복원, 필터 검색 정상 |
| AC5 ko/en 로케일 1:1 | **충족** | 신규 불일치 0건(기존 `itemStatus`/`useYn` 5쌍은 본 변경 무관) |
| AC6 번들(`dist/js`) 반영·커밋 | **충족** | `minifyJS` 재생성, 의미적 변경은 CONFIG 추가 1건뿐(정규화 비교로 확인) |

## 2. 변경 파일 총괄 (커밋별)

| 커밋 | Stage | 파일 |
|---|---|---|
| `4fc9aa952` | 계획 | `aiworks/plans/2026_11/task_m100_123.md`, `aiworks/plans/2026_11/task_m100_123_impl.md`, `aiworks/todos/2026_11/todo_20261126.md` |
| `806bb9bb5` | 1 | `base/info/share/share.group.ui.info.js`(groupTypeKeys + `CONFIG`), `base/locales/share_message_ko.js`, `base/locales/share_message_en.js` |
| `d96c80ae4` | 2 | `templates/admin/adminShareConfig.html`(2열 레이아웃), `base/pagejs/share/admin.share.config.js`(`CmTreeNaviGrid`) |
| `3200ded98` | 3 | `dist/js/nowjs.infos.min.js(.map)`, `dist/js/nowjs.locales.min.js(.map)` |
| `4cdc712e6` | 4 (보정) | `base/pagejs/share/admin.share.config.js` (D1′ `oid` 매핑 2줄), `aiworks/working/2026_11/task_m100_123_stage4.md`, 계획 문서 보정 |

변경 소스 4종 + 생성 산출물 2종 + 문서. **서버 코드·DBML·GraphQL 스키마·라우팅 매핑 변경 0건.**

## 3. 최종 구현 핵심

```javascript
/* base/pagejs/share/admin.share.config.js */
const compInfo = {
    navi: {                                  /* 좌측 ShareGroup(CONFIG) 트리 */
        treeType: 'WubTree',
        fixedColumnList: [
            {column: 'groupType',  keyword: 'CONFIG',  opType: 'EQUAL'},
            {column: 'itemStatus', keyword: 'ENABLED', opType: 'EQUAL'}
        ],
        selector: '#tree-simple-ShareGroup-cont-wrap',
        uiInfo: innerJS.ui.BaseUiUtil.getTreeUiInfo({uiType: 'WubtreeInfoSimple', entity: 'ShareGroup'}),
        params: {prefix: 'sc', type: 'simple'}
    },
    grid: {                                  /* 우측 ShareConfig 목록 */
        selector: '#grid-ShareConfig-cont-wrap',
        uiInfo: innerJS.ui.BaseUiUtil.getGridUiInfo({uiType: 'DataTableInfo', entity: 'ShareConfig'}),
        params: {}
    },
    toGrid: {
        filter: {'oid': 'configGroup'},       /* D1′: 그룹 OID ≡ configGroup */
        edit:   {'oid': 'configGroup'}       /* 등록 시 자동 입력 */
    }
};
const shareConfigTreeNaviGrid = new innerJS.ui.CmTreeNaviGrid(compInfo);
```

- 레이아웃: `adminHrGroupUser.html` 선례와 동일(`col-sm-3` `cmSimpleTree` + `col-sm-9` `cmGrid`).
- D5(기존 동작 유지): `CmTreeNaviGrid` 는 그리드 `initFetchData=false`, `CmWubTree.afterLoaded()` 가 첫 root 노드 자동 `selectOnly` → 별도 분기 코드 **0줄**.

## 4. 검증 결과 요약

| 분류 | 항목 | 결과 |
|---|---|---|
| 정적 | `node --check` (변경 JS 4종 + min 2종) | PASS (0 오류) |
| 정적 | ko/en 로케일 키 집합 비교 | PASS (ko 146 / en 146, 신규 불일치 0) |
| 빌드 | `./gradlew :now-cm:now-cm-webui:minifyJS` | PASS (BUILD SUCCESSFUL in 4s) |
| 정적 | 번들 의미적 변경 비교(HEAD vs 신규, CONFIG 제거 후 정규화) | PASS (CONFIG 추가 1건만 차이, 나머지는 줄바꿈 재배치) |
| E2E | 관리자 서버 8021 실기동 (H2 test 프로필) | E1~E8 **전부 PASS** (등록·삭제 포함, 테스트 데이터 정리 완료) |
| E2E | 콘솔 | PASS (신규 오류 0건) |
| 서버 | `shareConfig.list(searchParam: configGroup EQUAL 'sharegroup0014')` | PASS (11건, 전건 일치) |

## 5. 결정 이력(작업지시자 승인)

| 시각 | 결정 | 내용 |
|---|---|---|
| 2026-11-26 | D1~D4 | 연결 키 `groupId`≡`configGroup`(D1, 추후 보정), `CONFIG` 그룹타입 선택지 추가, 트리 고정 조건, EQUAL 매핑 |
| 2026-11-26 | D5 | 기존 동작 유지(첫 노드 자동 선택) |
| 2026-11-26 | 구현계획서 v1 | 5단계 정의·허용 파일 10종 |
| 2026-11-26 | Stage 1 / 2 / 3 | 각각 승인 |
| 2026-11-26 | **D1′ / F2** | E2E 실측 결과에 따른 보정 — 연결 키를 `groupId` → **`oid`** 로 변경, F2 는 기본안 (a) 확정 |

## 6. 잔여 사항 (보고)

| 항목 | 내용 | 처리 |
|---|---|---|
| DBML 주석 불일치 | `docs/db/dbml/share.dbml` 의 `now_share_config.config_group` 주석("설정 그룹 (예: SECURITY, EMAIL, OAUTH ...)")이 실제 값(그룹 OID)과 다름 | **별도 이슈 후보** (본 작업 범위 밖) |
| 초기 화면 목록 0건 | F2=(a) 확정 동작. CONFIG 루트에 직속 config 가 없어 최초 진입 시 목록이 비어 보임 | 결정된 동작. UX 변경 필요 시 후속 이슈 |
| 영문 로케일 `itemStatus` 미치환 | 상세 모달의 `domain.shareConfig.itemStatus` 가 원문 키로 표시 | **기존 ko/en 불일치**(ko `itemStatus` vs en `useYn`)로 본 변경과 무관. 별도 이슈 후보 |
| 운영 데이터 | CONFIG 그룹 row 는 시드에 이미 존재(`sharegroup0010`~`0016`) | 운영 반영 시 동일 구조로 그룹 생성 필요(그룹 OID 를 configGroup 으로 저장) |

## 7. 롤백

- 커밋 단위 롤백: `4cdc712e6` ← `3200ded98` ← `d96c80ae4` ← `806bb9bb5` ← `4fc9aa952` 순 revert 또는 브랜치 삭제.
- DB 스키마·운영 DDL·데이터 마이그레이션 없음 → 롤백 비용 최소. E2E 에서 생성한 테스트 config 1건은 삭제 완료(잔여 0건).

## 8. 다음 단계 (작업지시자 지시에 따른 처리)

작업지시자 지시(2026-11-26): **"이슈만 종료"** — 통합(병합·push)은 수행하지 않고 Issue #123 만 종료한다.

| 단계 | 처리 | 상태 |
|---|---|---|
| 최종 승인 | 본 보고서 | 승인(2026-11-26) |
| 통합(병합·push) | `local/task123` → `local/devel` → `devel` | **수행하지 않음**(작업지시자 지시로 생략) — 브랜치 `local/task123` 에 커밋 6개 보존 |
| Issue #123 종료 | 완료 보고 + `gh issue close` | 수행(2026-11-26) |

- 통합 미수행에 따른 배포 반영은 별도 절차로 진행 필요(작업지시자 정리 대상).
