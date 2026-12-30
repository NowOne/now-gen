# 캐시에서 부서 정보 목록 조회 시 meta 데이터 포함 Stage 3 완료 보고서

## 1. 단계 개요

- 이슈: #38
- 단계: Stage 3. 테스트 보강 및 회귀 확인
- 작업 브랜치: `local/task38`
- 구현계획서: `aiworks/plans/task_m100_38_impl.md`
- 작성일: 2026-06-17

## 2. 단계 목표

부서 목록 캐시 경로에서 메타 데이터가 포함되는지 검증하고, 기존 조회 동작이 깨지지 않았는지 확인한다.

## 3. 추가 테스트 파일

- `now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java`

## 4. 테스트 보강 내용

### 4.1 캐시 miss 경로 검증

테스트명:

```java
listDept_shouldLoadMetaWithSingleInQueryGroupByGroupOidAndCacheEnrichedList()
```

검증 내용:

1. `HR_DEPT_LIST_ALL` 캐시 miss 상황을 구성한다.
2. `HrGroupService.list(SearchParam)`으로 부서 목록을 반환한다.
3. `HrGroupMetaService.list(SearchParam)`이 `groupOid IN (...)` 조건으로 1회 호출되는지 확인한다.
4. 조회된 메타 목록이 `groupOid` 기준으로 각 `HrGroup.DTO.metaList`에 결합되는지 확인한다.
5. 캐시에 저장되는 JSON 문자열에도 `metaList`가 포함되는지 확인한다.

### 4.2 캐시 hit 경로 검증

테스트명:

```java
listDept_shouldReturnCachedMetaListWithoutReloadingServices()
```

검증 내용:

1. `HR_DEPT_LIST_ALL` 캐시 hit 상황을 구성한다.
2. 캐시 JSON 문자열에 포함된 `metaList`가 역직렬화 후에도 유지되는지 확인한다.
3. 캐시 hit 시 `HrGroupService.list(...)`와 `HrGroupMetaService.list(...)`가 호출되지 않는지 확인한다.

## 5. 확인 결과

### 5.1 테스트 실행

실행 명령:

```bash
./gradlew :now-hr:now-hr-inter-default:test
```

결과:

- BUILD SUCCESSFUL
- 신규 테스트 컴파일 및 실행 성공

### 5.2 빌드 실행

실행 명령:

```bash
./gradlew :now-hr:now-hr-inter-default:build
```

결과:

- BUILD SUCCESSFUL
- inter-default 모듈 assemble/check/build 성공

### 5.3 graphify 갱신

실행 명령:

```bash
graphify update .
```

결과:

- `graphify-out/graph.json` 갱신
- `graphify-out/GRAPH_REPORT.md` 갱신
- 그래프 노드 수가 시각화 제한보다 커 `graph.html` 생성은 스킵됨

## 6. LSP diagnostics 참고

신규 테스트 파일과 수정 파일에서 LSP가 Lombok 생성 메서드(`builder`, `toBuilder`, getter)를 해석하지 못하는 진단을 표시한다. 동일한 현상은 기존 테스트와 DTO에서도 발생하며, Gradle 테스트/빌드는 성공하므로 이번 변경의 실제 컴파일 오류는 아닌 것으로 확인했다.

## 7. 변경 사항

- 추가:
  - `now-hr/now-hr-inter-default/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java`
- 유지:
  - `HrGroupInterService` 외부 계약 변경 없음
  - GraphQL 스키마 변경 없음
  - DB 스키마 변경 없음

## 8. 승인 요청

Stage 3 테스트 보강 및 회귀 확인을 완료했다. Stage 4에서 최종 정적 진단, 빌드 확인, 최종 문서화 및 todo 상태 정리를 진행해도 되는지 승인 요청한다.
