# task_m100_13 구현 계획서

## 1. 구현 목표

`ISSUE-01`의 DEPT 계층 `fullPath` 최종 일관성 요구사항을 엄격한 TDD 방식으로 구현한다. parent 변경 트랜잭션에서는 하위 `fullPath`를 직접 동기 갱신하지 않고, `PATH_CHANGE` 이벤트 이후 재계산 seam으로 위임한다. `VG`는 HR 조직 계층 규칙에서 제외한다.

## 2. 구현 원칙

- 한 번에 하나의 실패 테스트만 추가한다.
- 실패를 확인한 뒤 해당 테스트를 통과시키는 최소 프로덕션 코드만 작성한다.
- Green 상태에서만 중복 제거와 이름 정리를 수행한다.
- 테스트는 public service interface 또는 이벤트 listener의 공개 동작을 통해 검증한다.
- `DEPT`, `VG`, `HrGroup`, `Domain Event / History` 용어는 `now-hr/GLOSSARY.md`를 따른다.

## 3. Stage 구성

### Stage 1. parent 변경은 PATH_CHANGE 이벤트만 발행하고 하위 fullPath를 즉시 갱신하지 않는다

#### Red

- 대상 테스트: `DefaultHrGroupServiceTest`
- 추가 테스트:
  - `changeParentOrder_shouldPublishPathChangeWithoutUpdatingChildrenPathSynchronously`
- 검증:
  - `HrGroupService.changeParentOrder` public interface 호출
  - parent가 변경되면 `EDIT`, `PATH_CHANGE` 이벤트가 발행된다.
  - parent 변경 메서드 안에서 `repository.updateChildrenPath(...)` 또는 동등한 하위 path 갱신이 호출되지 않는다.

#### Green

- 현재 `DefaultHrGroupService.changeParentOrder`가 이미 `PATH_CHANGE` 이벤트를 발행하므로, 동기 갱신이 없다면 테스트만으로 고정한다.
- 테스트 실패가 기존 코드의 직접 갱신을 드러내면 해당 직접 호출만 제거한다.

#### Refactor

- 기존 `changeParentOrder_shouldPublishPathChangeWhenParentChanges`와 중복 setup을 최소한으로 정리한다.
- 테스트 이름을 동작 중심으로 유지한다.

#### 검증 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupServiceTest"
```

### Stage 2. PATH_CHANGE 이벤트 처리는 DEPT fullPath 재계산 seam을 호출하며 반복 호출해도 안전하다

#### Red

- 대상 테스트: `HrGroupEventListenerTest`
- 추가 테스트:
  - `onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit`
  - 단, 한 번에 하나씩 작성한다.
- 검증:
  - `PATH_CHANGE` 이벤트의 after DTO가 `DEPT`이면 cache 제거 후 재계산 seam을 호출한다.
  - 같은 이벤트를 두 번 처리해도 예외 없이 동일 재계산 요청으로 수렴한다.

#### Green

- `HrGroupEventListener`에 DEPT fullPath 재계산 요청을 표현하는 작은 protected/public seam을 둔다.
- 최초 구현은 기존 `hrGroupService.updateChildrenPath(parentOid 또는 selfOid)` 호출을 seam 뒤로 이동하는 최소 변경으로 시작한다.
- 멱등성은 이벤트 처리에서 상태를 누적하지 않고, 동일 target 기준의 재계산 요청을 반복 허용하는 방식으로 보장한다.

#### Refactor

- `changeChildrenPath`의 오타성 지역 변수(`parenetOid`)를 의미 있는 이름으로 정리한다.
- root/group parent 기준 target oid 계산을 별도 helper로 분리하되 테스트는 helper에 직접 결합하지 않는다.

#### 검증 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest"
```

### Stage 3. VG parent/fullPath는 HR 계층 재계산 규칙에서 무시한다

#### Red

- 대상 테스트: `HrGroupEventListenerTest`
- 추가 테스트:
  - `onPathChanged_shouldIgnoreVirtualGroupForDeptFullPathRecalculation`
- 검증:
  - after DTO가 `VG`이면 VG cache는 제거할 수 있다.
  - `hrGroupService.updateChildrenPath(...)`는 호출하지 않는다.
  - before DTO가 `DEPT`이고 after DTO가 `VG`인 경우에도 after 기준의 HR 계층 재계산은 수행하지 않는다.

#### Green

- `GroupType.DEPT.name()`인 경우에만 fullPath 재계산 seam을 호출한다.
- `VG`의 `parentOid/fullPath` 값 유무와 무관하게 재계산 대상에서 제외한다.

#### Refactor

- `removeCache`와 재계산 필터링을 혼동하지 않도록 메서드 이름을 명확히 한다.
- cache 제거는 기존 동작을 유지하고, HR 계층 재계산만 DEPT로 제한한다.

#### 검증 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest"
```

### Stage 4. 보정 배치 seam을 제공한다

#### Red

- 대상 테스트: 신규 또는 기존 service/listener 테스트 중 가장 작은 공개 seam 선택
- 후보 테스트 이름:
  - `repairDeptFullPath_shouldRequestRecalculationForDeptOnly`
- 검증:
  - 보정 배치가 호출할 수 있는 작은 public interface를 제공한다.
  - `DEPT` target에 대해서는 재계산 요청으로 연결된다.
  - `VG` target은 무시된다.

#### Green

- 운영 스케줄러나 메시지 브로커는 추가하지 않는다.
- 보정 배치가 호출할 수 있는 최소 seam만 추가한다.
  - 우선 후보: `HrGroupService`에 `repairDeptFullPath(String groupOid)` 또는 유사 이름 추가
  - 구현 후보: `DefaultHrGroupService`에서 대상 `HrGroup`을 조회한 뒤 `DEPT`인 경우 `updateChildrenPath(targetOid)` 호출
- 이름은 실제 코드 확인 후 가장 작은 interface로 확정한다.

#### Refactor

- 이벤트 처리 seam과 보정 seam이 같은 DEPT 필터링 규칙을 중복 구현하지 않도록 정리한다.
- 필요 시 `HrGroup` 계층 정책 helper를 service-default 내부에 둔다. 외부 interface는 늘리지 않는다.

#### 검증 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupServiceTest"
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.event.HrGroupEventListenerTest"
```

## 4. 최종 검증

모든 Stage 완료 후 다음을 실행한다.

```bash
./gradlew :now-hr:now-hr-service-default:test
```

기존 실패가 있으면 신규 변경 영향과 분리해 단계 완료 보고서에 기록한다.

지식 그래프가 존재하면 갱신한다.

```bash
graphify update .
```

## 5. 예상 변경 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupEventListenerTest.java`
- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
- 단계 완료 보고서: `aiworks/working/task_m100_13_stage{N}.md`

## 6. 승인 요청

본 구현 계획 승인 후 Stage 1 Red 단계부터 시작한다. Stage별 완료 후 `aiworks/working/task_m100_13_stage{N}.md`를 작성하고 승인 요청한다.
