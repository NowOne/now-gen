# #145 최종 결과보고서 — DefaultMapDataService 반환 계약 교정

- Issue: [GitHub #145](https://github.com/NowOne/now-msa/issues/145), 상위 #137, 마일스톤 `m100`(`V1.0.0`)
- 브랜치/Worktree: `local/task145` / `../wt/task145/now-msa`, 기준 커밋 `4f3a0cded`
- 완료 커밋: Stage 1 `654e0ff66`, Stage 2 `0890f2b9d`. Stage 3 커밋은 부모 검토 후 생성
- 상태: `STAGE_REVIEW_PENDING` · Batch 모드 · 위험도 `HIGH` · 최종 승인 대기
- 이 문서는 최종 승인 전 초안이다. 중단·재개 이력은 §0에 보존한다.

## 0. 중단·재개 이력

이 작업은 Stage 3에서 한 차례 강제 중단됐고, 작업지시자 승인 후 재개됐다. 중단 원인과 필요한 결정은 아래와 같으며, 현재는 해소됐다.

| 시각(2026-12-02) | 사건 | 결과 |
|---|---|---|
| 17:01:11 | Stage 3 1차 `:now-cm:now-cm-data:build` | 종료 코드 1, 7.830초. `spotlessJavaCheck`가 `DefaultMapDataServiceTest.java:390`의 `resultList =` 뒤 개행 요구. **테스트 미도달**, Graphify 미실행 |
| 17:01:11 | Batch §5 강제 중단 | `hold: BLOCKED`. 미완료 Stage 미커밋, HOLD 초안 작성. 판단·수리는 하지 않음 |
| 17:03:30 | 작업지시자 승인 | **`승인`** — 단일 `resultList =` 개행 수정과 Stage 3 재실행·재개 |
| 17:03:30 | 포맷 치환 | Fixer가 승인된 1건만 적용. 부모가 기대 치환과 **바이트 단위 일치** 확인, `git diff --check` 종료 코드 0 |
| 17:04:37 | Stage 3 재실행 `build` | **종료 코드 0**, 8.555초. `spotlessCheck`·`test` 통과 |
| 17:04:37 | hold 해제 | `hold: NONE`. Stage 3 보고서·본 보고서 작성 |

- 보조 확인 명령 `diff -w`가 종료 코드 1을 반환한 것은 공백 무시 비교에서 예상되는 차이이며 게이트 실패가 아니다. 부모의 바이트 단위 비교가 일치를 확인했다.
- 중단·재개 과정에서 소스 로직과 테스트 기대값은 바뀌지 않았다. 변경은 포맷 개행 1건(+2/−1)뿐이다.

## 1. 목표와 결과

Issue의 범위는 `#139` 기준선 1건(`DefaultMapDataServiceTest.test_returned_data_does_not_expose_internal_state`의 `UnsupportedOperationException`)의 원인 확인과, 반환값의 불변성·내부 상태 격리 계약에 맞는 코드 또는 테스트 교정, 모듈 빌드 결과 기록이다.

| 단계 | 목표 | 결과 |
|---|---|---|
| Stage 1 | `listAll()`을 내부 상태와 분리된 복사본 반환으로 교정 | **완료** `654e0ff66`. 소스 +14/−7, 기존 테스트 무수정 통과, 43/0/0/0 |
| Stage 2 | `listAll`·`list`·`listWithPage` 격리 계약 회귀 고정 | **완료** `0890f2b9d`. 테스트 +39줄(3건), 46/0/0/0 |
| Stage 3 | 통합 빌드·공백/범위 대조·Graphify·보고 | **완료**. 빌드 종료 코드 0(8.555초), XML 46/0/0/0, Graphify 종료 코드 0 |

- 원인은 `DefaultMapDataAdapter.listAll()`이 `Collections.unmodifiableMap`으로 내부 맵을 감싼 읽기 전용 라이브 뷰를 반환한 것이다. 테스트는 반환값을 수정한 뒤 내부 불변을 확인하므로 `put`에서 `UnsupportedOperationException`이 났다.
- 교정 후 `listAll()`은 `this::copy`로 원소마다 분리된 `HashMap`을 반환한다. `get`/`add`/`edit`와 같은 "조회 반환값은 내부 상태와 분리된 가변 복사본" 계약으로 통일됐다.

## 2. 변경 파일과 커밋

| 파일 | 변경 | 커밋 |
|---|---|---|
| `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/impl/DefaultMapDataAdapter.java` | +14/−7 | `654e0ff66` |
| `aiworks/todos/2026_12/todo_20261202.md` | #145 진행 기록 | `654e0ff66`, `0890f2b9d`, Stage 3 |
| `aiworks/plans/2026_12/task_m100_145.md` | 수행계획 v1 | `654e0ff66` |
| `aiworks/plans/2026_12/task_m100_145_impl.md` | 구현계획 v1 | `654e0ff66` |
| `aiworks/working/2026_12/task_m100_145_stage1.md` | Stage 1 보고 | `654e0ff66` |
| `aiworks/working/2026_12/task_m100_145_stage2.md` | Stage 2 보고 | `0890f2b9d` |
| `now-cm/now-cm-data/src/test/java/com/nowone/cm/data/service/DefaultMapDataServiceTest.java` | +39/−0(테스트 3건) + Stage 3 포맷 +2/−1 | `0890f2b9d`, Stage 3 |
| `aiworks/working/2026_12/task_m100_145_stage3.md` | Stage 3 보고 | Stage 3 커밋 |
| `aiworks/report/2026_12/task_m100_145_report.md` | 최종 결과보고서 초안 | Stage 3 커밋 |

- 소스 변경은 `DefaultMapDataAdapter.java` 1개 파일뿐이다. 빌드 파일·의존성·DBML·다른 모듈은 변경하지 않았다.
- `graphify-out/`은 `.gitignore` 대상이며 커밋하지 않는다.

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| Stage 1 대상 테스트 | PASS | 종료 코드 0, 25/0/0/0, 11.109초 |
| Stage 1 모듈 `test` | PASS | 종료 코드 0, 43/0/0/0, 7.166초 |
| Stage 2 대상 테스트 | PASS | 종료 코드 0, 28/0/0/0, 8.232초 |
| Stage 2 모듈 `test` | PASS | 종료 코드 0, 46/0/0/0, 7.984초 |
| Stage 3 1차 `build` | FAIL(중단) | 종료 코드 1, 7.830초, `spotlessJavaCheck`. 포맷 수정·재개로 해소 |
| **Stage 3 재실행 `build`** | **PASS** | **종료 코드 0, 8.555초, `spotlessCheck`·`test` 실행** |
| JUnit XML(Stage 3) | PASS | 5스위트, **46/0/0/0** |
| `git diff 4f3a0cded --check` | PASS | 종료 코드 0 |
| Graphify | PASS(경고 있음) | 종료 코드 0, 37.743초, 39,197 노드·93,264 엣지·2,065 커뮤니티. HTML 미생성 |

- 역사적 기준선은 `now-cm-data` 43건·실패 1건(#139 `stage1.md` §4, `stage2.md` §3, `report.md` §6)이다. Stage 1에서 실패 1건이 소멸했고, Stage 2에서 신규 3건이 전부 통과했으며, Stage 3에서 46건 전부 통과했다.
- Graphify 경고: 지원하지 않는 파일 305건, SQL 파서 부재로 SQL 17건 제외, 부분 추출 180건, 심볼 없음 234건. 그래프 갱신 자체는 성공이며, 그래프는 탐색 보조로만 사용했다.

## 4. 계약 변경 요약

| 항목 | 이전 | 이후 |
|---|---|---|
| `listAll()` 원소 | 내부 맵을 감싼 읽기 전용 라이브 뷰 | 내부 상태와 분리된 가변 `HashMap` 복사본 |
| 내부 변경의 반환값 반영 | 반영됨(라이브 뷰) | 반영되지 않음(스냅샷) |
| `get`·`add`·`edit` | 방어적 복사본 | 변경 없음 |
| 리스트 컨테이너 | 읽기 전용(`Stream.toList()`) | 변경 없음 |
| 깊은 복사 | 해당 없음 | 보장하지 않음(얕은 복사, 값 참조 공유) |

- 값 타입은 제네릭 `Object`이며, 현재 사용 데이터는 `String`·`Integer`·`Long`·`Double`로 모두 불변이다. 가변 값의 깊은 격리는 이번 계약에 포함하지 않았다.

## 5. 승인 이력

| 종류 | 범위 | 출처 |
|---|---|---|
| 수행계획서 v1 | 기본안 + §5 허용 파일 + §6 검증 기준 | 작업지시자 `#145 수행계획서 v1과 Stage 1~3을 Batch 모드로 승인합니다.`(2026-12-02) |
| Batch 사전 일괄 승인 | Stage 1~3 | 같은 승인 |
| 구현계획서 v1 | Stage 1~3 소스 수정·로컬 검증·단계 커밋 | 작업지시자 `#145 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다.`(2026-12-02) |
| Stage 1 | 교정·검증·커밋 `654e0ff66` | 사전 일괄 승인(계획서 v1 §4 Stage 1) |
| Stage 2 | 회귀 테스트·검증·커밋 `0890f2b9d` | 사전 일괄 승인(계획서 v1 §4 Stage 2) |
| Stage 3 포맷 수정·재개 | 단일 `resultList =` 개행 + 재실행/재개 | 작업지시자 `승인`(2026-12-02T17:03:30+09:00) |
| Stage 3 | 통합 검증·Graphify·보고 | 사전 일괄 승인(계획서 v1 §4 Stage 3) + 재개 승인 |
| 최종 보고서 | - | PENDING |
| 통합(merge·push)·Issue 종료 | - | PENDING |

## 6. 잔여 위험·미검증

- **공개 동작 변경**: `listAll()` 원소가 읽기 전용 뷰에서 수정 가능한 복사본으로 바뀐다. `UnsupportedOperationException`에 의존하던 소비자는 동작이 달라진다. 저장소 내 호출자는 테스트뿐이나 `now-cm-data`는 게시 모듈이므로 저장소 밖 publish 소비자는 **미검증**이다.
- **얕은 복사 한계**: 값이 가변 컬렉션이면 참조가 공유된다. 현재 데이터에는 해당하지 않는다.
- **성능**: 목록 API 호출마다 `HashMap`을 할당한다. 로컬 인메모리 어댑터 범위에서 수용했고 측정하지 않았다.
- **Graphify 한계**: §3의 경고. 그래프는 탐색 보조 수단이다.
- **미실행**: 전체 저장소 빌드, `:now-cm:now-cm-gen:test`, `spotlessApply`, 다른 모듈 기준선, 운영 환경, 외부 publish 소비자 컴파일·실행.
- **기준선 잔존**: `now-cm-crypto-bc` 등 다른 모듈의 기준선 실패는 이 작업과 무관하며 수정하지 않았다.

## 7. 최종 판정과 다음 승인 요청

- Stage 1~3의 수락 기준을 충족했다. 신규 테스트 실패 0, 회귀 기준선 초과 실패 0, 허용 범위 이탈 0, 미결 설계 결정 0이다. **PASS**로 기록하되 최종 승인은 작업지시자의 판정이다.
- Stage 3 커밋은 부모 검토 후 생성한다. 그 뒤 아래 승인을 각각 요청한다.
  1. **최종 결과보고서 승인**
  2. **`local/devel`·`devel` 통합 및 `origin/devel` push**
  3. **GitHub #145 종료**
