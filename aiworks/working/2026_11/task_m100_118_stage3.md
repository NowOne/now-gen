# Stage 3 완료보고서 — 분류 매핑 모달(connect / unlink / reorder)

## 1. 작업 식별

| 항목 | 내용 |
|---|---|
| Issue | #118 (github / NowOne/now-msa) |
| Milestone | m100 (V1.0.0) |
| 작업 브랜치 | `local/task118` |
| 작업 유형 / 위험도 | `NEW_FEATURE` / `MEDIUM` |

## 2. 현재 단계와 승인 상태

- Hyper-Waterfall 단계: `STAGE_IMPLEMENTING` → `STAGE_REVIEW_PENDING`
- 승인 상태: 수행·구현계획서 v1 승인 완료. Stage 1~3 한 번 구현 지시(작업지시자).

## 3. 선택한 Skill

| Skill | 선택 이유 | 실행 여부 |
|---|---|---|
| `verification-planning` | 매핑 CRUD 동작(연결/해제/정렬) 검증 경로 정의 | 계획 반영 |
| `graphify` | 변경 후 그래프 갱신 | 실행 완료(Stage 4) |

## 4. 구현 내용

### 4.1 화면 구성

- 템플릿에 `ui/cmGrid :: ui-content-modal ('CmsContentTaxon', ...)` 추가 → `grid-CmsContentTaxon-modal` / `grid-CmsContentTaxon-cont-wrap` 생성.
- 매핑 그리드는 `entity:'CmsContentTaxon'` + `initFetchData:false`, `filter:false`, `inputform:false`, `remove:false` 로 초기화(조회 전용 + 전용 액션).

### 4.2 행 액션 추가 방식

- 공용 info 파일(`cms.contenttaxon.ui.info.js`)은 **변경하지 않았다**.
- 페이지 런타임에 `cmsContentTaxonGrid.uiInfo.itemsInfo` 의 `_id` render 를 교체한다.
  - `innerJS.info.getGridInfo()` 가 등록 정보를 **deepcopy** 하므로 다른 화면(`adminCmsContent.html`)에 영향이 없다.

### 4.3 매핑 기능

| 기능 | 구현 | 서버 호출 |
|---|---|---|
| 연결 | 콘텐츠 행 액션 "선택 분류에 연결" → `connect(cntOid, revOid=draftRevOid, taxonOid=선택분류, sortOrder=0)` | `connectCmsContentTaxon` |
| 매핑 목록 | 콘텐츠 행 액션 "분류 연결" → 모달 오픈. `listDataCustom` 으로 `cntOid EQUAL` + `itemStatus EQUAL ENABLED` 고정 필터 | `listWithPageCmsContentTaxon` |
| 해제 | 매핑 행 액션 "연결 해제" → 확인 후 `unlink(cntOid, revOid, taxonOid)` | `unlinkCmsContentTaxon` |
| 정렬 | 매핑 행 액션 "정렬 순서 변경" → 정수 입력 후 `reorder(cntOid, revOid, taxonOid, sortOrder)` | `reorderCmsContentTaxon` |

### 4.4 함정 준수(§3.3)

- **공용 `remove(oid)` 를 쓰지 않는다.** 서버 `idToDTO` 가 `cntOid`·`revOid`·`taxonOid` 를 채우지 않아 `unlink(null,null)` → `REQUIRED_ERROR` 로 실패한다. → 명시 인자 mutation 만 사용.
- `revOid` = 콘텐츠의 `draftRevOid`. 서버 `validateTargets` 는 리비전 실존 + 해당 콘텐츠 소속을 검증한다(다른 콘텐츠 리비전은 `ACCESS_DENIED`).
- 서버 `connect` 는 활성 중복 시 `ALREADY_REGISTERED_VALUE` 로 거절 → 동일 분류 재연결 시 서버 메시지가 그대로 노출된다.
- 매핑 변경 후 목록 필터 결과도 함께 갱신(`loadTaxonContentOids(selectedTaxonOid)` 재호출).

## 5. 검증 결과

| 항목 | 명령 | 결과 |
|---|---|---|
| 문법 | `node --check` | 통과 |
| i18n | ko/en `cmsContentTaxon` 키 17개 1:1 | 불일치 0 |
| 정합성 | `scripts/verify-cms-webui.sh` | PASS 14 / FAIL 0 |
| 화면 | 관리자 서버 기동 후 수동 확인 | **작업지시자 확인 대기** (연결 → 목록 반영 / 해제 / 정렬) |

## 6. 위험·미해결

| ID | 내용 | 처리 |
|---|---|---|
| R5 | `revOid` 를 `draftRevOid`(초안 리비전) 로 고정 | 확정 동작. 발행본 기준 연결이 필요하면 후속 결정 사항 |
| R8 | `connect` 는 활성 중복을 서버가 거절한다 | 확정 동작(서버 메시지 노출) |
| R9 | 트리 미선택 상태에서는 "선택 분류에 연결" 이 불가 | 안내 문구(`selectTaxonFirst`)로 처리 |

## 7. 요청 승인 항목

1. Stage 3 매핑 모달 구현 결과 확인 후 승인
2. 화면 확인 방법 안내 후 Stage 1~3 일괄 완료 승인
