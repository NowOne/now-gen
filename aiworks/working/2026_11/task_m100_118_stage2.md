# Stage 2 완료보고서 — taxon 필터 적용(`listByTaxon` → `oid IN`)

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
| `verification-planning` | 필터 동작 검증 경로(필터 미적용=전체 / 선택=해당 분류만 / 재선택=교체) 정의 | 계획 반영 |
| `graphify` | 변경 후 그래프 갱신 | 실행 완료(Stage 4) |

## 4. 구현 내용

- 트리 선택 이벤트: `cmsTaxonTree.onSelectedCustom(nodeId, ...)` → `selectedTaxonOid` 저장 → `loadTaxonContentOids(taxonOid)` 호출.
- `loadTaxonContentOids()`: 기존 operation `listByTaxonCmsContentTaxon` 호출 → 응답 `list` 에서 `cntOid` 만 추출 → `Set` 으로 중복 제거(리비전 무시·콘텐츠 기준) → `selectedCntOids` 배열.
- 목록 필터 주입: `cmsContentGrid.listDataCustom(searchParam)` 에 `{column:'oid', opType:'IN', keyword: JSON.stringify(selectedCntOids)}` 추가 → `cmsContentGrid.reload(true)` 로 재조회.
- 초기 상태: `selectedCntOids === null` 이면 조건을 넣지 않는다 → **전체 콘텐츠** 표시(D7).
- 서버 보장 사항: `DefaultCmsContentTaxonService.listByTaxon` 은 `taxonOid` 정확히 일치 + `itemStatus=ENABLED` 로 거른다 → **선택한 분류만(D3)** · **활성 연결만(D4)** 은 서버가 보장. 자손 누적 없음.

### 주요 계약 확인 근거

| 확인 항목 | 결과 |
|---|---|
| `OpType.IN` 파싱 | `JpaCriteriaSupport` 의 `case IN` 이 `keyword` 를 JSON 배열 문자열로 파싱 → `JSON.stringify(oidArray)` 사용 |
| `oid` 검색 가능 | `CmsContent` 의 `oid` 는 `@Id` 컬럼 → `resolvePath` 로 검색 컬럼 사용 가능, `count` 쿼리도 동일 specification 공유 → 페이지네이션·총건수 일치 |
| 서버 변경 없음 | GraphQL SDL·DBML·서버 소스 무변경 |

## 5. 검증 결과

| 항목 | 명령 | 결과 |
|---|---|---|
| 문법 | `node --check` | 통과 |
| 정합성 | `scripts/verify-cms-webui.sh` | PASS 14 / FAIL 0 (기준선 동일) |
| 화면 | 관리자 서버 기동 후 수동 확인 | **작업지시자 확인 대기** (분류 1개 선택 → 해당 분류 콘텐츠만 / 미선택 → 전체 / 다른 분류 선택 → 교체) |

## 6. 위험·미해결

| ID | 내용 | 처리 |
|---|---|---|
| R1 | `oid IN (...)` 대상이 매우 많으면 요청·카운트 비용 증가 | 상한 강제 안 함(잔여). 대량 분류는 서버 조인 쿼리 도입 이슈로 분리 |
| R2 | `IN` 은 정확히 일치만 지원 | 확정 동작(콘텐츠 OID 는 UUID 계열) |
| R6 | 분류별 콘텐츠 0건 → 목록이 빈 상태 | 확정 동작(빈 목록) |

## 7. 요청 승인 항목

1. Stage 2 필터 구현 결과 확인 후 승인
2. 화면 확인 방법 안내 후 Stage 1~3 일괄 완료 승인
