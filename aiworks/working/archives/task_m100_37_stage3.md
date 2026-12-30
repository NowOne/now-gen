# 사용자, 부서 및 가상그룹 캐시 설정 Stage 3 완료 보고서

## 1. 단계 개요

- 이슈: #37
- 마일스톤: m100
- 작업 브랜치: `local/task37`
- 단계: Stage 3. 사용자 메타 및 부서 사용자 변경 영향 확인
- 수행계획서: `aiworks/plans/task_m100_37.md`
- 구현계획서: `aiworks/plans/task_m100_37_impl.md`

## 2. 작업 목표

사용자 캐시에 저장되는 `HrUser.DTO`가 사용자 메타(`metaList`) 또는 부서 사용자(`deptList`) 변경으로 stale cache가 될 수 있는지 확인하고, 이슈 #37의 즉시 처리 범위와 후속 처리 범위를 구분한다.

## 3. 확인 대상 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- `now-hr/now-hr-inter-default/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrUserMetaService.java`
- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupUserService.java`
- `now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserQueryGqlController.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`

## 4. 확인 결과

### 4.1 사용자 DTO 캐시 구조

`DefaultHrUserInfoInterService.get(String oid)`는 `hrUserService.get(oid)`가 반환한 `HrUser.DTO` 전체를 `hrUserCache`에 저장한다.

```java
HrUser.DTO userDTO = hrUserService.get(oid);
hrUserCache.put(oid, userDTO);
```

따라서 `DefaultHrUserService.get(...)`에서 조립된 필드가 있으면 해당 조립 결과도 사용자 캐시에 포함된다.

### 4.2 사용자 메타 변경 영향

`DefaultHrUserService.get(String oid, boolean isOrigin)`는 사용자 조회 결과에 `HrUserMetaService.listUser(oid)` 결과를 `metaList`로 조립한다.

```java
List<HrUserMeta.DTO> listMetaList = hrUserMetaService.listUser(oid);
return dto.toBuilder().metaList(listMetaList).build();
```

그러나 `DefaultHrUserMetaService`는 별도 이벤트 발행기를 갖고 있지 않고, 공통 `AbstractCmService`의 CRUD도 이벤트를 발행하지 않는다. `EventListenerConfig`에도 `HrUserMeta` 전용 이벤트 리스너 Bean은 없다.

따라서 사용자 메타 등록/수정/삭제 후 기존 `hrUserCache`의 `HrUser.DTO.metaList`는 stale cache가 될 수 있다.

### 4.3 부서 사용자 변경 영향

`HrUser.DTO`에는 `deptList` 필드가 존재하지만, 현재 `DefaultHrUserService.get(...)`는 `deptList`를 조립하지 않는다.

GraphQL 사용자 조회의 `deptList`는 `HrUserQueryGqlController.userDeptList(...)`에서 DataLoader를 통해 별도 조회된다.

```java
@SchemaMapping(typeName = "HrUser", field = "deptList")
public CompletableFuture<List<HrGroupUser.DTO>> userDeptList(...)
```

따라서 현재 코드 기준으로 `HrGroupUserService` 변경은 `DefaultHrUserInfoInterService`가 캐시하는 `HrUser.DTO`에 직접 포함되지 않는다.

다만 `DefaultHrGroupUserService`도 별도 이벤트 발행기가 없고, `EventListenerConfig`에도 `HrGroupUser` 전용 리스너 Bean은 없다. 향후 `deptList`를 사용자 DTO에 조립하거나 별도 캐시를 도입하면 캐시 무효화 설계가 필요하다.

## 5. 영향 범위 판단

### 즉시 처리 필요

- `HrUserMeta` 변경에 따른 사용자 캐시 무효화
  - 이유: 현재 사용자 캐시에 `metaList`가 포함된다.
  - 대상 변경: 사용자 메타 등록/수정/삭제
  - 삭제 대상: 해당 `userOid`의 `hrUserCache`

### 후속 검토 또는 별도 이슈 분리

- `HrGroupUser` 변경에 따른 사용자 캐시 무효화
  - 현재 `deptList`는 GraphQL DataLoader에서 별도 조회되므로 사용자 캐시에 직접 포함되지 않는다.
  - 향후 `deptList`를 `HrUser.DTO` 조회 캐시에 포함하거나 부서 사용자 전용 캐시를 도입하면 별도 무효화가 필요하다.

## 6. 권장 후속 구현 방향

Stage 4 또는 후속 작업에서 다음 중 하나를 선택할 수 있다.

1. 이슈 #37 즉시 범위에 `HrUserMeta` 캐시 무효화를 포함한다.
   - `DefaultHrUserMetaService`에서 메타 변경 이벤트를 발행한다.
   - 또는 서비스 계층에서 사용자 캐시 삭제를 직접 호출할 수 있는 별도 인터페이스를 도입한다.
   - 기존 이벤트 패턴을 유지하려면 `HrUserMeta.Event` 및 리스너를 추가하는 방향이 더 일관적이다.
2. `HrGroupUser`는 현재 사용자 캐시 직접 영향이 없으므로 이번 이슈에서는 문서화만 하고 후속 이슈로 분리한다.

## 7. 검증 결과

- 소스 수정 없음.
- graphify 쿼리와 병렬 explore 에이전트 분석을 함께 수행했다.
- 직접 확인한 코드와 explore 결과가 모두 다음 결론으로 일치했다.
  - `HrUserMeta` 변경은 cached `HrUser.DTO.metaList` stale 가능성이 있다.
  - `HrGroupUser` 변경은 현재 cached `HrUser.DTO`에 직접 포함되지 않는다.

## 8. 남은 작업

다음 단계(Stage 4)에서 최종 검증 및 정리를 진행한다. 단, Stage 3 결론에 따라 `HrUserMeta` 캐시 무효화를 이슈 #37 범위에 즉시 포함할지 여부는 작업지시자 승인이 필요하다.

## 9. 승인 요청

Stage 3 분석을 완료했으며, Stage 4 진행 전 아래 판단에 대한 승인을 요청한다.

1. `HrUserMeta` 변경에 따른 사용자 캐시 무효화를 이슈 #37 범위에 포함한다.
2. `HrGroupUser` 변경에 따른 사용자 캐시 무효화는 현재 직접 영향이 없으므로 후속 검토로 분리한다.
