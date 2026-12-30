# 부서 사용자 목록 jobName 추가 Stage 1 완료 보고서

## 1. 작업 개요

- 이슈: #36
- 단계: Stage 1. 반환 타입과 기존 후처리 구조 확인
- 작업 브랜치: `local/task36`
- 수행 계획서: `aiworks/plans/task_m100_36.md`
- 구현 계획서: `aiworks/plans/task_m100_36_impl.md`

## 2. 확인 대상

- `now-hr/now-hr-graphql-service-default/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java`
- `now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractGqlService.java`
- `now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/GqlService.java`
- `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/search/PageResult.java`
- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroupUser.java`

## 3. 확인 결과

### 3.1 일반 목록 반환 타입

- `GqlService<D, ID>.list(SearchParam sp)` 반환 타입은 `List<D>`이다.
- `AbstractGqlService<D, ID>.list(SearchParam searchParam)`는 `service.list(searchParam)` 결과를 그대로 반환한다.
- 따라서 `DefaultHrGroupUserGqlService`에서 `List<HrGroupUser.DTO> list(SearchParam searchParam)`를 override하면 목록 DTO 후처리를 적용할 수 있다.

### 3.2 페이징 목록 반환 타입

- `GqlService<D, ID>.listWithPage(SearchParam sp)` 반환 타입은 `PageResult<D>`이다.
- `AbstractGqlService<D, ID>.listWithPage(SearchParam searchParam)`는 `service.listWithPage(searchParam)` 결과를 그대로 반환한다.
- `PageResult<T>`는 다음 값을 가진다.
  - `page`
  - `size`
  - `totalCount`
  - `list`
- `PageResult<T>`에는 setter가 없으므로, 내부 목록을 변환할 때는 `new PageResult<>(list, page, size, totalCount)` 생성자로 새 객체를 만들어야 한다.

### 3.3 기존 HrGroupUser 후처리 구조

- `DefaultHrGroupUserGqlService.processDTO(HrGroupUser.DTO dto)`는 다음 흐름으로 동작한다.
  1. DTO가 `null`이면 `null` 반환
  2. `dto.getJobOid()` 확인
  3. `shareModelService.getCodeMap("JOB")` 조회
  4. `jobMap.get(jobOid)` 결과를 `dto.toBuilder().jobName(jobName).build()`로 반영
- 현재 `get`, `add`, `edit`, `remove`는 `processDTO()`를 호출한다.
- 현재 `list`, `listWithPage`는 override되어 있지 않아 목록 결과에는 `jobName` 후처리가 적용되지 않는다.

### 3.4 DTO 구조

- `HrGroupUser.DTO`는 Lombok `@Builder(toBuilder=true)` 기반 클래스이다.
- `jobOid`, `jobCode`, `jobName` 필드가 이미 존재한다.
- 기존 패턴과 동일하게 `toBuilder()`로 `jobName`만 변경한 새 DTO를 만들 수 있다.

## 4. Stage 2/3 구현 방향 확정

1. `DefaultHrGroupUserGqlService`에 `list(SearchParam searchParam)` override를 추가한다.
2. `DefaultHrGroupUserGqlService`에 `listWithPage(SearchParam searchParam)` override를 추가한다.
3. 목록 처리에서는 `shareModelService.getCodeMap("JOB")`를 한 번만 조회하고, 각 DTO에 같은 맵을 적용한다.
4. 기존 단건 `processDTO()`는 유지하되, 목록 처리에서 재사용 가능한 보조 메서드를 추가해 중복을 줄인다.
5. `PageResult`는 새 인스턴스로 재생성하여 `page`, `size`, `totalCount`를 보존한다.

## 5. 소스 변경 여부

- Stage 1에서는 소스 코드를 변경하지 않았다.
- 변경 파일은 이 완료 보고서뿐이다.

## 6. 다음 단계

승인 후 Stage 2를 진행한다. Stage 2에서는 `DefaultHrGroupUserGqlService.list(SearchParam)`를 override하여 일반 목록 결과에 `jobName`을 설정한다.
