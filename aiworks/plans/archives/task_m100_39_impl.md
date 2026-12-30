# now-hr 사용자 및 그룹 변경 이벤트 기록 구현 계획서

## 1. 개요

`HrGroupEventListener`에 그룹 변경 이벤트 기록 기능을 구현한다. 기존 `HrUserEventListener`의 `addEventHistory` 패턴을 동일하게 적용하며, `ShareEventHistoryInterService`를 활용하여 이력을 저장한다.

## 2. 단계(Stages)

### Stage 1: `HrGroupEventListener`에 의존성 추가 및 `addEventHistory` 구현

**작업 대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`

**세부 내용**:
- `ShareEventHistoryInterService` 및 `CmRequestContext`/`CmScopedHelper`, `JsonUtil`, `DateUtil`, `ShareHistory` 의존성 추가.
- 생성자에 `eventHistoryService` 파라미터 추가.
- `addEventHistory(HrGroup.Event event)` 메서드 구현:
  - `event.getBeforeDTO()` → JSON 직렬화 (`before`)
  - `event.getDto()` → JSON 직렬화 (`after`)
  - 이벤트 타입이 `ADD`인 경우 `before`는 `null`로 설정.
  - `ShareHistory.DTO` 빌드 및 저장.
  - `targetType`은 `event.getTargetType()` 사용.
  - `targetVersion`은 `eventHistoryService.getNextTargetVersion(targetType, targetOid)` 사용.
  - `requestSeq`는 1로 고정.

### Stage 2: 그룹 이벤트 핸들러에 이력 기록 연동

**작업 대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`

**세부 내용**:
- `onAdded(HrGroup.Event event)` → `addEventHistory(event)` 호출 추가.
- `onEdited(HrGroup.Event event)` → 기존 `removeCache` 로직 유지, `addEventHistory(event)` 호출 추가.
- `onRemoved(HrGroup.Event event)` → 기존 `removeCache` 로직 유지, `addEventHistory(event)` 호출 추가.
- `onPathChanged(HrGroup.Event event)` → 기존 `removeCache` 및 `changeChildrenPath` 로직 유지, `addEventHistory(event)` 호출 추가.
- `onUseChanged(HrGroup.Event event)` → 기존 `removeCache` 로직 유지, `addEventHistory(event)` 호출 추가.

### Stage 3: `DefaultHrGroupService` 이벤트 발행 로직 점검 및 보정

**작업 대상**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`

**세부 내용**:
- `add` 메서드: `new HrGroup.Event(HrGroup.Event.ADD, savedDTO, dto)` 확인 (beforeDTO 전달 여부 확인).
- `edit` 메서드: `new HrGroup.Event(HrGroup.Event.EDIT, savedDTO, beforeDTO)` 확인.
- `remove` 메서드: `new HrGroup.Event(HrGroup.Event.REMOVE, savedDTO, dto1)` 확인. `dto1`이 `beforeDTO` 역할을 할 수 있는지 확인. `get(oid)` 결과를 `beforeDTO`로 전달하도록 보정 필요시 수정.
- `changeParentOrder` 메서드: `PATH_CHANGE` 이벤트 발행 시 `dto`(before)와 `savedDTO`(after) 전달 확인.
- `changeUseYn` 메서드: `USE_YN_CHANGE` 이벤트 발행 시 `beforeDTO`와 `dto`/`savedDTO` 전달 확인.

### Stage 4: LSP diagnostics 및 빌드 검증

**작업 내용**:
- 수정된 `HrGroupEventListener.java`와 `DefaultHrGroupService.java`에 대해 LSP diagnostics를 실행하여 문법/타입 오류를 확인한다.
- Lombok 관련 LSP 오류는 제외하고 실제 컴파일 오류만 확인한다.
- `./gradlew :now-hr:now-hr-service-default:build` 명령을 수행하여 정상 빌드 여부를 확인한다.
- 빌드 실패 시 오류 메시지를 분석하여 Stage 1~3을 수정한다.

### Stage 5: 최종 결과 보고서 작성 및 TODO 상태 갱신

**작업 내용**:
- `aiworks/report/task_m100_39_report.md`에 최종 결과를 기록한다.
- 변경된 파일 목록, 주요 구현 내용, 빌드 상태를 포함한다.
- `aiworks/todos/todo_20260618.md`의 #39 상태를 `완료`로 변경한다.

## 3. 예상 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java` (필요시)

## 4. 참고 구현

- `HrUserEventListener.java`의 `addEventHistory` 메서드 및 생성자.
- `DefaultHrUserService.java`의 이벤트 발행 구조.
