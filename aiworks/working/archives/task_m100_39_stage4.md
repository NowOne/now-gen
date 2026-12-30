# Stage 4 완료 보고서 - #39 now-hr 사용자 및 그룹 변경 이벤트 기록

## 1. 단계 정보

- **이슈**: #39
- **단계**: Stage 4
- **목표**: `DefaultHrGroupService` 이벤트 발행 로직 점검 및 보정

## 2. 완료 내용

`DefaultHrGroupService`의 이벤트 발행 로직을 점검하여 `beforeDTO`가 올바르게 전달되지 않는 문제를 발견하고 수정했습니다.

### 수정 사항

**파일**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`

- **`remove(String oid)` 메서드 수정**:
  - 기존: `beforeDTO`로 `HrGroup.DTO.builder().oid(oid).build()`(빈 DTO)를 전달하여 이력 기록 시 이전 상태 정보가 손실되었습니다.
  - 변경: `beforeDTO`를 `get(oid)`로 조회한 원본 `dto`를 저장하여 전달하도록 수정. 이력 기록에서 실제 삭제 직전의 데이터를 볼 수 있게 되었습니다.

### 확인된 정상 로직

- `add()`: `new HrGroup.Event(ADD, savedDTO, dto)` — 저장된 DTO 및 입력 DTO 전달.
- `edit()`: `new HrGroup.Event(EDIT, savedDTO, beforeDTO)` — 수정 전후 상태 정상 전달.
- `changeParentOrder()`: `new HrGroup.Event(PATH_CHANGE, savedDTO, dto)` — 부모 변경 시 이전 상태 전달.
- `changeUseYn()`: 양쪽 분기(`N`, `Y`) 모두 `beforeDTO` 전달 확인.

## 3. 결론

`DefaultHrGroupService`의 모든 이벤트 발행 지점에서 `beforeDTO`와 `afterDTO`가 의도에 맞게 전달되는 것을 확인 및 보정 완료했습니다.

