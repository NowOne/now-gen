# Stage 2 완료 보고서 - #39 now-hr 사용자 및 그룹 변경 이벤트 기록

## 1. 단계 정보

- **이슈**: #39
- **단계**: Stage 2
- **목표**: 그룹 이벤트 핸들러에 이력 기록 연동

## 2. 완료 내용

`HrGroupEventListener`의 각 이벤트 처리 메서드에 `addEventHistory(event)` 호출을 추가하여, 그룹 생성/수정/삭제/경로변경/사용여부변경 시 이력이 기록되도록 하였습니다.

### 변경 사항

**파일**: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`

- `onAdded(HrGroup.Event event)`: `addEventHistory(event)` 호출 추가.
- `onEdited(HrGroup.Event event)`: `addEventHistory(event)` 호출 추가.
- `onRemoved(HrGroup.Event event)`: `addEventHistory(event)` 호출 추가.
- `onPathChanged(HrGroup.Event event)`: `addEventHistory(event)` 호출 추가.
- `onUseChanged(HrGroup.Event event)`: `addEventHistory(event)` 호출 추가.

### 연동 방식

각 핸들러는 기존의 캐시 제거(`removeCache`) 및 자식 경로 갱신(`changeChildrenPath`) 처리 후, 마지막에 `addEventHistory(event)`를 호출하도록 수정되었습니다.

## 3. 참고

- 기존 비즈니스 로직(캐시 제거, 경로 갱신)에 영향을 주지 않고 이력 기록 기능만 추가되었습니다.
