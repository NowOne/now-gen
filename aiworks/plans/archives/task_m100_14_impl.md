# 그룹 삭제/비활성화 정책 구현 계획서

## 1. 작업 식별

- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/14-group-lifecycle-policy.md`
- 수행 계획서: `aiworks/plans/task_m100_14.md`
- 마일스톤: `m100`
- 브랜치: `local/task14`
- 대상 도메인: `now-hr`

## 2. 구현 원칙

- 엄격한 TDD 방식으로 한 인수 조건씩 Red-Green-Refactor를 수행한다.
- 테스트는 `HrGroupService` 공개 동작인 `remove(String oid)`, `changeUseYn(String oid, String useYn)` 중심으로 작성한다.
- 구현 세부, private helper, 내부 분기 구조를 테스트하지 않는다.
- 도메인 규칙은 `HrGroupValidator`에 위치시키고 GraphQL/REST Controller에는 두지 않는다.
- `DefaultHrGroupService`는 validator 호출 후 저장/이벤트 흐름을 담당한다.
- repository 공개 계약 확장은 피하고, 기존 `HrGroupRepository.count/list(SearchParam)`과 `HrGroupUserRepository.count(SearchParam)` 추상화를 우선 사용한다.

## 3. 예상 변경 파일

### 테스트

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java`

### 서비스/정책

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java`
- `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/validator/ValidTarget.java`

### Repository 사용 경계

- `now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupRepository.java`
- `now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java`

## 4. Validator 검증 seam

인수 조건은 `HrGroupValidator`에서 기존 repository 추상화를 조합해 검증한다.

- `HrGroupRepository.count(SearchParam(parentOid, groupType=DEPT))`
  - 하위 DEPT가 있는 DEPT 삭제 거부
- `HrGroupUserRepository.count(SearchParam(groupOid, orgYn=Y, useYn=Y))`
  - 현재 대표 부서로 사용 중인 DEPT 삭제/비활성화 거부
- `HrGroupRepository.list(SearchParam(fullPath LIKE, useYn=Y))` + `HrGroupUserRepository.count(SearchParam(groupOid IN, orgYn=Y, useYn=Y))`
  - 부모 DEPT 비활성화 시 하위 트리 대표 부서 사용 여부 검사
- `HrGroupUserRepository.count(SearchParam(groupOid, useYn=Y))`
  - 사용자 관계가 있는 VG 삭제 거부

기존 `changeSelfAndChildrenUseYn`, `countParentUseYn`은 유지한다. 하위 트리 비활성화는 기존 `changeSelfAndChildrenUseYn(oid, "N")`를 우선 활용한다.

## 5. 단계별 TDD 계획

### Stage 1. 하위 DEPT가 있는 DEPT 삭제 거부

#### Red

- 테스트: `remove_shouldRejectDeptDeletionWhenChildDeptExists`
- 준비:
  - `repository.get("dept-parent")`가 `groupType=DEPT`, `useYn=Y`인 부모 DEPT를 반환
  - validator가 `HrGroupRepository.count(SearchParam)`로 하위 DEPT 존재를 확인하면 `1` 반환
- 기대:
  - `service.remove("dept-parent")`는 `CmException` 발생
  - `repository.edit(...)` 호출 없음
  - `eventPublisher.publish(...)` 호출 없음

#### Green

- `DefaultHrGroupService.remove`에서 `HrGroupValidator.validate(..., "remove")`를 호출한다.
- `HrGroupValidator`에서 DEPT 삭제 전 하위 DEPT 개수를 확인하고 1 이상이면 거부한다.

#### Refactor

- 삭제 검증 메서드를 `HrGroupValidator` 내부 private helper로 정리한다.
- 테스트 재실행 후 Stage 1 완료 보고서 작성 대상 내용을 기록한다.

### Stage 2. 현재 대표 부서로 사용 중인 DEPT 삭제/비활성화 거부

#### Red

- 테스트 1: `remove_shouldRejectDeptDeletionWhenCurrentRepresentativeDeptExists`
- 테스트 2: `changeUseYn_shouldRejectDeptDisableWhenCurrentRepresentativeDeptExists`
- 기대:
  - 삭제/비활성화 모두 `CmException` 발생
  - 삭제는 `repository.edit(...)` 호출 없음
  - 비활성화는 `repository.changeSelfAndChildrenUseYn(...)` 호출 없음
  - 이벤트 발행 없음

#### Green

- DEPT 삭제와 `useYn=N` 변경 전 `HrGroupUserRepository.count(SearchParam)`로 현재 대표 부서 사용 여부를 확인한다.
- 1 이상이면 도메인 검증 실패로 거부한다.

#### Refactor

- DEPT 삭제 검증과 DEPT 비활성화 검증의 중복을 `HrGroupValidator` 내부 helper로 줄인다.

### Stage 3. 부모 DEPT 비활성화 시 하위 트리 대표 부서 사용 여부 검사

#### Red

- 테스트: `changeUseYn_shouldRejectDeptTreeDisableWhenDescendantRepresentativeDeptExists`
- 준비:
  - 대상 부모 DEPT 자체는 대표 부서 사용 없음
  - 하위 트리 대표 부서 사용 카운트가 1 이상
- 기대:
  - `CmException` 발생
  - `repository.changeSelfAndChildrenUseYn(...)` 호출 없음
  - 이벤트 발행 없음

#### Green

- DEPT를 `useYn=N`으로 변경할 때 `HrGroupRepository.list(SearchParam)`로 하위 트리 후보를 조회하고, `HrGroupUserRepository.count(SearchParam)`로 대표 부서 사용 여부를 확인한다.
- 하위 트리 조회는 이슈 13의 `fullPath` 최종 일관성 전제와 보정 경계 위에서 동작한다.

#### Refactor

- Stage 2의 자기 대표 부서 검사와 Stage 3의 트리 검사를 `HrGroupValidator` 내부 helper로 정리한다.

### Stage 4. 조건 충족 시 부모와 하위 DEPT 함께 비활성화

#### Red

- 테스트: `changeUseYn_shouldDisableDeptTreeWhenNoRepresentativeDeptExists`
- 준비:
  - 대상 DEPT `useYn=Y`
  - 트리 대표 부서 사용 카운트 0
- 기대:
  - `repository.changeSelfAndChildrenUseYn(oid, "N")` 호출
  - 반환 DTO의 `useYn=N`
  - `HrGroup.Event.USE_YN_CHANGE` 발행

#### Green

- 기존 `changeUseYn`의 `changeSelfAndChildrenUseYn` 흐름을 정책 검증 이후 유지한다.

#### Refactor

- 기존 `DefaultHrGroupServiceTest.changeUseYn_shouldDisableSelfAndChildrenAndPublishUseYnChange`와 새 테스트의 중복 fixture를 정리할 수 있으면 정리한다.

### Stage 5. 사용자 관계가 있는 VG 삭제 거부, 비활성화 허용

#### Red

- 테스트 1: `remove_shouldRejectVgDeletionWhenGroupUserExists`
- 테스트 2: `changeUseYn_shouldAllowVgDisableWhenGroupUserExists`
- 기대:
  - VG 삭제는 `CmException` 발생, 저장/이벤트 없음
  - VG 비활성화는 사용자 관계 존재 여부와 무관하게 기존 비활성화 흐름 수행

#### Green

- `HrGroupValidator`에서 `groupType=VG`이고 `HrGroupUserRepository.count(SearchParam(groupOid, useYn=Y)) > 0`이면 거부한다.
- `changeUseYn`은 VG에 대해 관계 존재 여부를 검사하지 않는다.

#### Refactor

- `HrGroupValidator`의 `remove` 검증을 DEPT/VG별 명확한 private helper로 분리한다.
- 오류 메시지 또는 코드 선택을 기존 프로젝트 컨벤션에 맞춘다.

## 6. Adapter 구현 계획

TDD 단계에서는 우선 서비스 테스트를 통과시키기 위해 service-default 테스트와 validator 검증 seam을 작성한다. 별도 repository 공개 계약을 추가하지 않으므로 JPA/REST adapter 확장은 원칙적으로 필요하지 않다.

### JPA

- 기존 `count(SearchParam)`, `list(SearchParam)` 추상화를 사용한다.
- 하위 트리 대표 부서 검사는 이슈 13의 fullPath 최종 일관성 및 보정 경계 위에서 동작한다.

### REST

- 별도 REST repository 계약을 추가하지 않는다.
- 기존 repository REST 추상화가 제공하는 `count/list` 경계를 사용한다.

## 7. 검증 명령

각 단계별 기본 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

Adapter 포함 컴파일/검증:

```bash
./gradlew :now-hr:now-hr-service-default:test
```

가능하면 최종 확인:

```bash
./gradlew :now-hr:build
```

## 8. 단계별 보고와 승인

- Stage 1 완료 후 `aiworks/working/task_m100_14_stage1.md` 작성 및 승인 요청
- Stage 2 완료 후 `aiworks/working/task_m100_14_stage2.md` 작성 및 승인 요청
- Stage 3 완료 후 `aiworks/working/task_m100_14_stage3.md` 작성 및 승인 요청
- Stage 4 완료 후 `aiworks/working/task_m100_14_stage4.md` 작성 및 승인 요청
- Stage 5 완료 후 `aiworks/working/task_m100_14_stage5.md` 작성 및 승인 요청
- 모든 단계 완료 후 `aiworks/report/task_m100_14_report.md` 작성 및 승인 요청

## 9. 위험과 주의 사항

- 이슈 14는 이슈 13의 fullPath 최종 일관성 이후 작업이다. 대표 부서 검사는 fullPath 최신성에 의존하지 않아야 한다.
- VG 비활성화는 관계가 있어도 허용해야 하므로 삭제 정책과 비활성화 정책을 혼동하지 않는다.
- `HrGroup.useYn=N`은 무효 데이터가 아니라 비활성/폐지 그룹이므로 삭제도 실제 row 삭제가 아닌 기존 `remove`의 비활성화 동작과 충돌하지 않도록 정책 의미를 명확히 한다.
- 기존 모듈 테스트에 알려진 실패가 있을 수 있으므로 신규 실패와 기존 실패를 구분한다.

## 10. 승인 요청

본 구현 계획서 승인 후 Stage 1 Red 단계부터 시작한다.
