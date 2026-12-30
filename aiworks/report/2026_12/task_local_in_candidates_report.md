# 로컬 IN·NOT_IN 검색 후보 목록의 반복 변환 제거

2026-12-12 · Light · MEDIUM · 기준 `71c884ee0`

같은 조건을 세 행에 적용한 테스트에서 후보 원소의 문자열 변환과 IN 조건의 JSON 파싱이 각각 3회에서 1회로 줄었다. `now-cm-data` 테스트 120건과 포맷 검사가 통과했다. 요청한 구현을 작업 브랜치에 반영했으며 `local/devel` 병합은 최종 승인 대기 중이다.

## 변경 범위와 판정 기준

[AbstractLocalDataAdapter](../../../now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/abst/AbstractLocalDataAdapter.java)의 목록, 페이지 목록, 건수 조회가 [SearchUtil](../../../now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/SearchUtil.java)에서 검색 한 번에 사용할 조건을 준비한다. 원본 검색 파라미터를 변경하지 않는다.

```diff
- List<SearchColumn> columns = sp.getColumnList();
+ List<SearchColumn> columns = SearchUtil.prepareLocalColumns(sp.getColumnList());
```

```text
[조회 시작] ── IN·NOT_IN 있음 ──→ [조건별 준비] ── 첫 비교 대상 값이 있음 ──→ [문자열 후보 집합 생성]
           └─ IN·NOT_IN 없음 ──→ [기존 조건 목록 사용]                         └─ 다음 행 ──→ [집합 재사용]
```

AND·OR 단축 평가로 건너뛰거나 비교할 값이 null인 조건은 후보를 변환하지 않는다. 같은 컬럼이라도 조건별로 후보 집합을 분리하고, 다음 조회에서는 변경된 후보를 다시 읽는다.

## 회귀 검증과 코드 검토

[AbstractLocalDataAdapterTest](../../../now-cm/now-cm-data/src/test/java/com/nowone/cm/data/persistence/abst/AbstractLocalDataAdapterTest.java)에 5건을 추가했다.

- `convertsCandidatesOncePerSearch`는 기존 IN과 NOT_IN에서 후보 하나가 각각 세 번 변환되어 실패했다. 변경 후 목록, 건수, 페이지 목록 조회마다 한 번씩 변환하며 중간에 추가한 후보도 반영한다.
- `parsesEachMembershipConditionOnce`는 기존 IN 조건이 JSON을 세 번 파싱해 실패했다. 변경 후 같은 컬럼에 지정한 IN과 NOT_IN이 각각 한 번만 파싱된다.
- `skipsUnusedMembershipCandidates`에서 단축 평가와 null 대상에 대한 파싱이 없음을 확인했다.
- `preservesKeywordsAndDirectMembershipResults`에서 하위 클래스에 전달하는 키워드를 검증했다. 검토 중 원래 키워드와 후보 집합을 분리했으며 단일 숫자, 혼합 JSON, 잘못된 JSON, 빈 배열에 대한 판정이 직접 호출 결과와 일치했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --tests com.nowone.cm.data.persistence.abst.AbstractLocalDataAdapterTest --console=plain
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck --console=plain
```

최종 검사에서 로컬 어댑터 11건을 포함한 모듈 테스트 120건이 통과했다. 실패, 오류, 건너뛴 테스트는 없었다. Spotless와 `git diff --check`도 통과했다.

## 남은 고려 사항

후보 집합은 첫 비교 시점의 값을 조회가 끝날 때까지 보관한다. 조회 도중 후보 목록을 바꾸는 경우 다음 조회부터 변경이 반영된다. 후보가 적거나 한 행만 검색할 때는 집합 구성 비용이 추가된다. 이번 검증은 변환 횟수와 결과를 비교했으며 실행 시간은 측정하지 않았다.
