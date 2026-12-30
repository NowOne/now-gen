# 캐시에서 부서 정보 목록 조회 시 meta 데이터 포함 Stage 1 완료 보고서

## 1. 단계 개요

- 이슈: #38
- 단계: Stage 1. 현재 구조 및 적용 범위 확정
- 작업 브랜치: `local/task38`
- 구현계획서: `aiworks/plans/task_m100_38_impl.md`
- 작성일: 2026-06-17

## 2. 단계 목표

부서 목록 캐시 조회 흐름, DTO builder 패턴, 메타 조회 API를 확인해 실제 수정 범위를 확정한다.

## 3. 확인 대상

### 3.1 캐시 조회 구현

- 파일: `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java`
- 확인 결과:
  - `listDept()`는 `listGroupType("DEPT", "HR_DEPT_LIST_ALL")`를 호출한다.
  - `listVuGroup()`은 `listGroupType("VG", "HR_VUGROUP_LIST_ALL")`를 호출한다.
  - `listGroupType(...)`는 캐시 hit 시 JSON 문자열을 `List<HrGroup.DTO>`로 역직렬화해 반환한다.
  - 캐시 miss 시 `HrGroupService.list(SearchParam)`으로 원본 목록을 조회한 뒤 그대로 JSON 문자열로 저장한다.
  - 현재 흐름에는 `HrGroup.DTO.metaList`를 채우는 로직이 없다.

### 3.2 DTO 구조

- 파일: `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroup.java`
- 확인 결과:
  - `HrGroup.DTO`는 `@Builder(toBuilder=true)`를 사용한다.
  - `HrGroup.DTO`에 `protected List<HrGroupMeta.DTO> metaList` 필드가 이미 존재한다.
  - 신규 DTO 필드 추가나 외부 계약 변경 없이 `dto.toBuilder().metaList(...).build()` 방식으로 메타 포함 DTO를 만들 수 있다.

### 3.3 메타 데이터 조회 구조

- 파일: `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupMetaService.java`
- 파일: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java`
- 확인 결과:
  - `HrGroupMetaService`는 별도 전용 메서드를 추가하지 않고 `CmService<HrGroupMeta.DTO, String>`를 상속한다.
  - `AbstractCmService.list(SearchParam)`는 repository의 `list(SearchParam)`를 호출한다.
  - 따라서 Stage 2에서는 `SearchParam.builder().isAll(true).needPage(false).addColumn("groupOid", groupOid)` 형태로 그룹별 메타 목록을 조회하는 방식이 가장 작은 변경이다.

### 3.4 기존 참고 패턴

- 파일: `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java`
- 확인 결과:
  - 사용자 캐시 miss 시 `HrUserService.get(oid)`로 기본 DTO를 조회한다.
  - `HrUserMetaService.listUser(oid)`로 메타 목록을 조회한다.
  - `userDTO.toBuilder().metaList(listMetaList).build()` 후 캐시에 저장한다.
  - #38도 동일하게 캐시 저장 전 메타 포함 DTO를 생성하는 패턴을 적용할 수 있다.

### 3.5 GraphQL 메타 로딩 패턴

- 파일: `now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupQueryGqlController.java`
- 확인 결과:
  - GraphQL 필드 `HrGroup.metaList`는 DataLoader를 통해 `groupOid` 기준으로 지연 로딩한다.
  - inter-service 캐시 응답에 메타를 포함하는 변경은 GraphQL 스키마 변경 없이 가능하다.

### 3.6 캐시 무효화 흐름

- 파일: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
- 확인 결과:
  - `DEPT`는 `HR_DEPT_LIST_ALL`, `VG`는 `HR_VUGROUP_LIST_ALL` 캐시를 삭제한다.
  - #37에서 정리된 캐시 키와 동일하므로, 메타 포함 DTO를 저장해도 기존 그룹 변경 이벤트에 의한 목록 캐시 삭제 흐름은 유지된다.
  - 단, `HrGroupMeta` 자체 변경 이벤트가 목록 캐시를 삭제하는지는 별도 확인 대상이다. 이번 Stage 2 구현에서는 기존 #37 캐시 무효화 정책을 전면 변경하지 않는다.

## 4. 적용 범위 확정

1. 주요 수정 대상은 `DefaultHrGroupInterService`로 확정한다.
2. 외부 인터페이스 `HrGroupInterService`는 변경하지 않는다.
3. DTO 구조는 변경하지 않고 `HrGroup.DTO.toBuilder()`를 사용한다.
4. 메타 조회는 `HrGroupMetaService.list(SearchParam)`를 사용한다.
5. `listGroupType(groupType, cacheId)`가 `DEPT`와 `VG`를 공통 처리하므로, 보조 메서드를 공통 적용하면 `listDept()`와 `listVuGroup()` 모두 메타 포함 목록을 반환할 수 있다.
6. 이슈 제목은 부서 정보 목록을 명시하지만, 동일 DTO·동일 캐시 경로를 공유하는 가상그룹도 공통 보강 대상에 포함하는 것이 중복 구현과 누락을 줄인다.

## 5. Stage 2 진행 방향

Stage 2에서는 다음 방식으로 구현한다.

1. `DefaultHrGroupInterService` 생성자에 `HrGroupMetaService`를 추가 주입한다.
2. 캐시 miss 후 조회된 `List<HrGroup.DTO>`를 메타 포함 목록으로 변환한다.
3. 각 그룹 DTO의 `oid`로 `HrGroupMetaService.list(SearchParam)`를 호출해 `metaList`를 채운다.
4. 변환된 목록을 기존 캐시 키에 JSON 문자열로 저장한다.
5. 캐시 hit 경로는 기존 역직렬화 반환 방식을 유지한다.

## 6. 변경 사항

- 추가 문서:
  - `aiworks/working/task_m100_38_stage1.md`
- Java 소스 변경: 없음
- 테스트 변경: 없음

## 7. 검증 결과

- 소스 코드를 수정하지 않았으므로 LSP diagnostics 및 Gradle 빌드는 Stage 2 이후 수행한다.
- Stage 1에서는 관련 파일 구조와 변경 범위만 확인했다.

## 8. 승인 요청

Stage 1 확인 결과에 따라 Stage 2에서 `DefaultHrGroupInterService`에 `HrGroupMetaService` 기반 메타 결합 로직을 추가해도 되는지 승인 요청한다.
