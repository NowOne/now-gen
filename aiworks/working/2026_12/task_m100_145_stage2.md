# #145 Stage 2 완료보고서 — 목록 API 격리 계약 회귀 고정

- Issue: [GitHub #145](https://github.com/NowOne/now-msa/issues/145), 상위 #137, 마일스톤 `m100`(`V1.0.0`)
- 브랜치/Worktree: `local/task145` / `../wt/task145/now-msa`, 기준 커밋 `4f3a0cded`, Stage 1 커밋 `654e0ff66`
- 상태: `STAGE_REVIEW_PENDING` · Stage 2/3 · Batch 모드 · 위험도 `HIGH`
- 승인: 수행계획 v1·Batch Stage 1~3, 구현계획 v1·소스 수정·검증·단계 커밋(2026-12-02 KST). Stage 2는 사전 일괄 승인(계획서 v1 §4 Stage 2)으로 진입했다.
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`.

## 1. 목표와 결과

Stage 2의 목표는 Stage 1에서 확정한 "조회 반환 원소는 내부 상태와 분리된 가변 복사본" 계약을 목록 API 전체(`listAll`·`list`·`listWithPage`)에 대해 회귀 테스트로 고정하는 것이다. 기존 테스트와 소스는 변경하지 않는다.

| 수락 기준 | 결과 |
|---|---|
| `listAll` 원소 수정이 내부 상태에 영향 없음 | 달성. `test_listAll_returns_detached_snapshot` 통과 |
| 반환 후 내부 변경이 이미 반환한 스냅샷에 반영되지 않음 | 달성. 같은 테스트에서 양방향 분리 확인 |
| `list` 원소가 예외 없이 수정되고 내부에 영향 없음 | 달성. `test_list_result_maps_are_detached_copies` 통과 |
| `listWithPage` 원소가 예외 없이 수정되고 내부에 영향 없음 | 달성. `test_listWithPage_result_maps_are_detached_copies` 통과 |
| 기존 테스트 무수정 | 달성. 기존 25건 본문·이름·기대값 변경 0, 추가만 +39줄 |
| 모듈 회귀 종료 코드 0 | 달성. 46건·실패/오류/스킵 0 |

## 2. 변경 범위

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-data/src/test/java/com/nowone/cm/data/service/DefaultMapDataServiceTest.java` | +39/−0 | 회귀 테스트 3건 추가 |
| `aiworks/working/2026_12/task_m100_145_stage2.md` | 신규 | 본 보고서 |

- 소스(`DefaultMapDataAdapter.java`)는 Stage 1 커밋 이후 변경하지 않았다.
- 기존 테스트 25건은 수정하지 않았다. diff는 파일 끝에 추가된 39줄뿐이다.
- `now-cm-data/build.gradle`, 다른 모듈, DBML, 의존성은 변경하지 않았다.

## 3. 추가한 테스트

### 3.1 `test_listAll_returns_detached_snapshot`

```java
List<Map<String, Object>> snapshot = dataService.listAll();

// 반환된 맵을 수정해도 내부 데이터는 그대로여야 한다.
snapshot.get(0).put("name", "스냅샷 수정");
assertEquals("이기자", dataService.get("key_0").get("name"));

// 내부 데이터를 수정해도 이미 반환된 목록에는 반영되지 않아야 한다.
dataService.edit(getMap(0, new Object[] {"내부 수정", 20, 1974L, 30.0}));

assertEquals("내부 수정", dataService.get("key_0").get("name"));
assertEquals("스냅샷 수정", snapshot.get(0).get("name"));
```

- 수정 방향과 조회 방향을 모두 고정한다. `listAll()` 결과가 라이브 뷰라면 두 번째 `assertEquals`가 `"내부 수정"`을 보게 되어 실패한다.
- Stage 1 이전 구현(읽기 전용 라이브 뷰)에서는 첫 `put`이 `UnsupportedOperationException`으로 실패한다. Batch 중 red 실행은 하지 않았고, 이 사실은 Stage 1 보고서의 원인 분석으로 갈음한다.

### 3.2 `test_list_result_maps_are_detached_copies`

```java
List<Map<String, Object>> resultList = dataService.list(SearchParam.builder().build());

// 목록의 원소 맵은 예외 없이 수정할 수 있고, 내부 데이터에는 반영되지 않는다.
resultList.get(0).put("name", "목록 수정");

assertEquals("이기자", dataService.get("key_0").get("name"));
```

- `list(SearchParam)`이 `listAll()`을 경유해 같은 계약을 얻는지 확인한다. `AbstractLocalDataAdapter`의 경유 경로를 직접 고정한다.

### 3.3 `test_listWithPage_result_maps_are_detached_copies`

```java
PageResult<Map<String, Object>> pageResult =
        dataService.listWithPage(SearchParam.builder().page(0).size(3).build());

// 페이지로 반환된 원소 맵도 수정할 수 있고, 내부 데이터에는 반영되지 않는다.
pageResult.getList().get(0).put("name", "페이지 수정");

assertEquals("이기자", dataService.get("key_0").get("name"));
```

- 페이징 경로(`listPage`가 새 리스트를 만들되 원소 참조를 유지하는 구조)에서도 원소가 분리됐는지 확인한다.
- 리스트 컨테이너의 불변성과 깊은 복사 격리는 이번 계약의 수용 기준이 아니므로 고정하지 않았다.

## 4. 검증 결과

실행 결과는 부모가 검증한 값이며, 이 보고서는 그 결과를 기록한다. 이 보고서 작성 시점에 에이전트가 테스트를 재실행하지는 않았다.

| 명령 | 결과 |
|---|---|
| `./gradlew :now-cm:now-cm-data:test --offline --console=plain --no-daemon --tests 'com.nowone.cm.data.service.DefaultMapDataServiceTest'` | **종료 코드 0**, 28건·실패 0·오류 0·스킵 0, 8.232초 |
| `./gradlew :now-cm:now-cm-data:test --offline --console=plain --no-daemon` | **종료 코드 0**, 46건·실패 0·오류 0·스킵 0, 7.984초 |
| JUnit XML 파서 | 5개 스위트, 합계 46건·실패 0·오류 0·스킵 0 |
| `git diff --check` | 종료 코드 0(추적 파일 공백 오류 0) |
| 미추적 문서 공백 검사 | 출력 0줄 |
| 허용 범위 | PASS. 테스트 1개 파일(+39/−0)만 변경, 소스·빌드·설정 변경 없음 |

### 4.1 JUnit XML 상세

| 스위트 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `com.nowone.cm.data.CmmPublicApiDependencyTest` | 4 | 0 | 0 | 0 |
| `com.nowone.cm.data.search.SearchInputTest` | 5 | 0 | 0 | 0 |
| `com.nowone.cm.data.search.SearchParamTest` | 7 | 0 | 0 | 0 |
| `com.nowone.cm.data.search.SearchUtilTest` | 2 | 0 | 0 | 0 |
| `com.nowone.cm.data.service.DefaultMapDataServiceTest` | 28 | 0 | 0 | 0 |
| **합계** | **46** | **0** | **0** | **0** |

### 4.2 결과 출력 과정의 표시 오류

- 부모가 결과를 출력하던 명령 1회가 인자 구문 오류로 실패했다. 이는 **테스트 실행이 아닌 표시용 명령**의 실패이며, JUnit XML 파서로 5개 스위트·46건·실패 0을 다시 확인했다.
- 따라서 이 실패는 게이트 실패가 아니다. 테스트 실행 자체의 종료 코드는 위 표의 두 명령 모두 0이다.

### 4.3 회귀 대조

| 구분 | 테스트 | 실패 | 판정 |
|---|---:|---:|---|
| 역사적 기준선(#139) | 43 | 1 | 교정 대상 1건 실패, 모듈 빌드 종료 코드 1 |
| Stage 1 종료 | 43 | 0 | 실패 1건 소멸, 신규 실패 0 |
| Stage 2 종료 | 46 | 0 | 신규 3건 추가·전부 통과, 기존 43건 유지, 신규 실패 0 |

- Stage 1 대비 증가분은 정확히 신규 테스트 3건이다. 기존 테스트 삭제·비활성화·기대값 변경은 없다.

## 5. 위험·미검증·다음 단계

- **깊은 복사 미보장**: 계약은 맵 컨테이너의 얕은 복사다. 값에 가변 컬렉션이 들어오면 참조가 공유된다. 이번 테스트는 현재 데이터(`String`·`Integer`·`Long`·`Double`)만 사용하므로 이 경계를 넘지 않는다.
- **리스트 컨테이너 불변성**: `Stream.toList()`의 읽기 전용 성질은 이번 수용 기준이 아니며 새로 고정하지 않았다. 동작 변경도 없다.
- **외부 publish 소비자**: `now-cm-data`는 게시 모듈이나 저장소 밖 소비자의 사용은 미검증이다.
- **성능**: 목록 API가 호출마다 `HashMap`을 할당한다. 로컬 인메모리 어댑터 범위에서 수용했고 측정하지 않았다.
- **미실행**: 전체 저장소 빌드, `:now-cm:now-cm-gen:test`, `spotlessApply`, 다른 모듈 기준선, 운영 환경, 외부 publish 소비자 컴파일·실행.
- **다음 단계**: Stage 3 — `:now-cm:now-cm-data:build` 통합 검증, 공백·허용 범위 대조, Graphify 갱신, Stage 3 보고서와 최종 결과보고서 초안. Stage 2 커밋은 부모 검토 후 생성한다.

## 6. 승인 상태

- Stage 2는 사전 일괄 승인(계획서 v1 §4 Stage 2)과 구현계획 v1 승인 범위에 포함된다.
- 단계 커밋은 아직 생성하지 않았다. 부모 검토·검증 후 생성한다.
- 최종 결과보고서, 통합(merge·push), GitHub #145 종료는 각각 별도 승인이다.
