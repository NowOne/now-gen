# 캐시에서 부서 정보 목록 조회 시 meta 데이터 포함 Stage 2 완료 보고서

## 1. 단계 개요

- 이슈: #38
- 단계: Stage 2. 부서 목록 캐시 응답에 metaList 결합
- 작업 브랜치: `local/task38`
- 구현계획서: `aiworks/plans/task_m100_38_impl.md`
- 작성일: 2026-06-17

## 2. 단계 목표

캐시에 저장되거나 캐시에서 반환되는 부서 목록 DTO에 부서별 메타 데이터가 포함되도록 구현한다.

## 3. 수정 파일

### 3.1 Java 소스

- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java`

## 4. 구현 내용

### 4.1 HrGroupMetaService 의존성 추가

`DefaultHrGroupInterService` 생성자에 `HrGroupMetaService`를 추가 주입했다.

이를 통해 inter-service 캐시 miss 경로에서 부서/가상그룹 DTO별 메타 데이터 목록을 조회할 수 있게 했다.

### 4.2 캐시 저장 전 metaList 결합

`listGroupType(String groupType, String cacheId)`에서 `HrGroupService.list(SearchParam)`으로 원본 목록을 조회한 뒤, 캐시에 저장하기 전에 `withMetaList(...)`를 호출하도록 변경했다.

변경 후 흐름은 다음과 같다.

1. 캐시 hit: 기존처럼 JSON 문자열을 `List<HrGroup.DTO>`로 역직렬화해 반환
2. 캐시 miss: `groupType`과 `useYn=Y` 조건으로 그룹 목록 조회
3. 그룹 목록의 `oid`를 모아 `groupOid IN (...)` 조건으로 `HrGroupMetaService.list(SearchParam)` 1회 호출
4. 조회된 메타 목록을 `groupOid` 기준으로 그룹화
5. 그룹별 메타 목록을 `group.toBuilder().metaList(listMetaList).build()` 방식으로 결합
6. 메타 포함 DTO 목록을 기존 캐시 키에 JSON 문자열로 저장

### 4.2.1 구현 방식 비교

- 기존 Stage 2 1차 구현: 그룹 DTO마다 `HrGroupMetaService.list(...)`를 호출하는 N+1 구조
- 피드백 반영 후 구현: 그룹 OID 목록을 `IN` 조건으로 한 번 조회한 뒤 `groupOid`로 그룹핑

비교 결과, 피드백 반영 후 구현이 더 적합하다.

1. 캐시 miss 시 메타 조회가 그룹 수만큼 반복되지 않는다.
2. 부서/가상그룹 수가 늘어도 DB 또는 RestClient 호출 수가 1회로 유지된다.
3. GraphQL 배치 로더(`GqlBatchLoadHelper`)의 자식 목록 일괄 조회 패턴과도 일관된다.
4. 캐시 저장 전 한 번만 실행되는 조립 로직이므로, 메모리 그룹핑 비용보다 외부 조회 횟수 절감 효과가 더 크다.

### 4.3 적용 범위

`listDept()`와 `listVuGroup()`은 모두 `listGroupType(...)`를 사용한다. 따라서 이번 변경은 다음 캐시 경로에 공통 적용된다.

- `HR_DEPT_LIST_ALL`
- `HR_VUGROUP_LIST_ALL`

이슈 제목은 부서 목록을 명시하지만, 동일 DTO와 동일 캐시 경로를 사용하는 가상그룹도 같은 메타 결합 방식으로 보강했다.

### 4.4 계약 유지

다음 항목은 변경하지 않았다.

- `HrGroupInterService` 외부 인터페이스
- `HrGroup.DTO` 필드 구조
- GraphQL 스키마
- DB 스키마
- #37에서 정리한 캐시 키 및 `HrGroupEventListener` 캐시 무효화 흐름

## 5. 구현상 특이 사항

`applyMetaList(...)`는 리플렉션을 사용하지 않고 다음 방식으로 구현했다.

```java
return group.toBuilder().metaList(listMetaList).build();
```

현재 LSP 환경에서는 Lombok 생성 메서드(`toBuilder`, getter)를 일부 해석하지 못하지만, Gradle 컴파일 기준으로는 `:now-hr:now-hr-inter-default:build`가 성공해 실제 빌드에는 문제가 없음을 확인했다.

## 6. 검증 결과

### 6.1 LSP diagnostics

- 대상: `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java`
- 결과:
  - 현재 LSP 환경에서는 Lombok 생성 메서드(`toBuilder`, `getGroupOid`)와 `now-hr-inter-default` 모듈 의존성 일부를 해석하지 못하는 진단이 출력됨
  - 동일 모듈의 기존 `DefaultHrUserInfoInterService.java`에도 import resolution 진단이 발생해, 코드 변경 자체가 아닌 LSP 모듈 해석 상태 문제가 포함된 것으로 판단
  - 실제 컴파일 검증은 Gradle 빌드 결과를 기준으로 확인

### 6.2 Gradle 테스트 및 빌드

실행 명령:

```bash
./gradlew :now-hr:now-hr-inter-default:test :now-hr:now-hr-inter-default:build
```

결과:

- `:now-hr:now-hr-inter-default:test`는 테스트 소스가 없어 `NO-SOURCE`
- `:now-hr:now-hr-inter-default:build` 성공
- 관련 의존 모듈 compile 성공

### 6.3 graphify 갱신

실행 명령:

```bash
graphify update .
```

결과:

- `graphify-out/graph.json`
- `graphify-out/GRAPH_REPORT.md`
- 기타 graphify 산출물 갱신

## 7. 남은 확인 사항

Stage 3에서 다음 항목을 검증한다.

1. inter-default 모듈 테스트 추가 가능 여부 확인
2. 캐시 miss 시 메타 목록이 `IN` 조건 1회 조회로 가져와지는지 검증
3. `groupOid` 그룹핑 후 각 DTO의 `metaList`가 올바르게 설정되는지 검증
4. 캐시 hit 시 JSON 역직렬화 후 `metaList`가 유지되는지 확인
5. `listDept()`와 `listVuGroup()` 공통 경로 적용 결과 확인

## 8. 승인 요청

Stage 2 구현 및 빌드 검증을 완료했다. Stage 3에서 테스트 보강 및 회귀 확인을 진행해도 되는지 승인 요청한다.
