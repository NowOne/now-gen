# Stage 4 완료보고서 — 관리자 서버 E2E (D1′ 보정 후 최종 검증)

| 항목 | 값 |
|---|---|
| Issue / 마일스톤 | [#123](https://github.com/NowOne/now-msa/issues/123) / m100 (V1.0.0) |
| 브랜치 | `local/task123` |
| 구현계획서 | `aiworks/plans/2026_11/task_m100_123_impl.md` v1 §2 Stage 4 (+ D1′ 보정 반영) |
| Stage | 4 / 5 |
| 검증 환경 | `now-admin-mvc-server` · `http://localhost:8021` · 프로필 `test`(H2 `nowone_db`) · 시드 데이터 · 로그인 `test` / `12345` · 브라우저 실기동 |
| 작성일 | 2026-11-26 |
| 상태 | 검증 완료 → Stage 5(최종 결과보고서) 진행 |

> Stage 4 1차 검증에서 **F1**(승인된 D1 전제와 실제 데이터 불일치)이 발견되어 `CHANGE_PENDING` 로 중단했고,
> 작업지시자 승인(2026-11-26) 후 **D1′(`oid` 매핑)** 및 **F2=(a) 기본안**으로 보정·재검증했다.

---

## 1. 변경 (D1′ 보정)

| 파일 | 변경 내용 |
|---|---|
| `base/pagejs/share/admin.share.config.js` | `toGrid.filter` / `toGrid.edit` 의 키 `'groupId'` → **`'oid'`** (2줄). 트리 노드의 **oid** 가 `ShareConfig.configGroup` 과 일치 |

- 근거: 실측 시드 데이터에서 `ShareConfig.configGroup` 는 `ShareGroup.oid` 를 저장(`sharegroup0011`~`0016`), `groupId` 아님.
- 서버·DB·GraphQL 스키마 변경 **0건**. `now-hr` `HrGroupUser` 선례(`{'oid':'groupOid'}`)와 동일 구조.

## 2. E2E 결과 (D1′ 보정 후, 커밋 `3200ded98` + 보정)

| # | 항목 | 결과 | 근거 |
|---|---|---|---|
| E1 | 좌측 CONFIG 트리 표시 | **PASS** | `설정`(루트) + `캐시 설정`/`메일 설정`/`클라이언트 설정`/`SSO 설정`/`OAUTH 설정`/`AGENT 설정` 7노드. ROLE/PERM 그룹 미표시 |
| E2 | 초기 자동 선택 + 필터 주입 | **PASS** | 첫 root `설정` 자동 선택 → 필터 `configGroup=sharegroup0010` 자동 입력 |
| E3 | **노드 선택 시 목록 필터** | **PASS** | `캐시 설정` 클릭 → 필터 `configGroup=sharegroup0011` → **7건** 표시(`cache.use.cm.config` 등, 시드 7건과 일치). `SSO 설정` 클릭 → `sharegroup0014` → 10건(페이지 크기 10, 전체 11건) |
| E4 | 등록 시 configGroup 자동 입력 | **PASS** | `캐시 설정` 선택 상태에서 등록 폼의 `configGroup=sharegroup0011` 자동 입력 → 저장 후 목록 8건, 신규 행 `e2e.test.config \| sharegroup0011 \| E2E 검증용 설정 \| E2E_VALUE` 표시 |
| E5 | 상세 / 삭제 | **PASS** | 상세 모달: `Id=e2e.test.config, Group=sharegroup0011, Title=E2E 검증용 설정, Value=E2E_VALUE` 확인. 삭제: Confirm 모달("Are you sure you want to delete it?") → OK → 목록 7건 복원(테스트 데이터 정리 완료) |
| E6 | 필터 검색 | **PASS** | `configId=cache.use.cm.user` + 트리 주입 `configGroup=sharegroup0011` 동시 적용 → 1건. 필터 해제 후 SSO 그룹 10건 재표시 |
| E7 | ShareGroup 화면 회귀 | **PASS** | `/adm/share-group` 루트 추가 폼 `groupType` 선택지 `ROLE:Role, PERM:Permission, CONFIG:Config` → CONFIG 그룹 생성 가능(Stage 1 반영) |
| E8 | 콘솔 | **PASS** | 신규 오류/경고 0건 |
| — | 서버측 필터 검증 | **PASS** | `shareConfig.list(searchParam: columnList=[{column:"configGroup",keyword:"sharegroup0014",opType:EQUAL}])` → **11건**, 전건 `configGroup=sharegroup0014` 일치 |

## 3. F2=(a) 확정 동작 (기본안)

- 노드 정확 일치(EQUAL)만 적용. **CONFIG 루트 `설정`(oid `sharegroup0010`)에는 직속 config 가 0건**이므로 최초 진입 시 목록은 0건으로 표시된다(왼쪽 트리는 정상 표시).
- 하위 그룹(예: `캐시 설정`)을 클릭하면 해당 그룹의 config 가 표시된다.
- 작업지시자 승인(2026-11-26): D1′ + F2 기본안(a).

## 4. 잔여 사항(범위 밖 · 보고)

| 항목 | 내용 |
|---|---|
| DBML 주석 불일치 | `docs/db/dbml/share.dbml` 의 `now_share_config.config_group` 주석은 "설정 그룹(예: SECURITY, EMAIL, OAUTH ...)" 이나 **실제 값은 ShareGroup OID**. 문서 정정 별도 이슈 후보 |
| 초기 화면 빈 목록 | F2=(a) 결정에 따른 의도된 동작. 별도 UX 변경이 필요하면 후속 이슈 |
| 영문 로케일 `itemStatus` 미치환 | 상세 모달의 `domain.shareConfig.itemStatus` 가 원문 키로 표시됨 — **기존 ko/en 불일치**(`ko: itemStatus` vs `en: useYn`)로, Stage 1에서 확인한 기존 문제이며 본 변경과 무관 |

## 5. 롤백

- Stage 2 보정 커밋 1개 revert 하면 D1′ 이전 상태로 복귀. DB·데이터 변경 0건(테스트용 config 1건은 검증 중 삭제 완료).
