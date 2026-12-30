# now-hr 사용자/부서 메타 데이터 변경 이력 및 캐시 처리 구현 계획서

## 1. 개요

`#40` 작업은 사용자 메타 데이터 변경 시 이력 기록을 추가하고, 부서(그룹) 메타 데이터 변경 시 이벤트 발행·캐시 삭제·이력 기록이 동작하도록 연결하는 작업이다. 기존 `HrUserEventListener`와 `HrGroupEventListener`의 이력 기록 패턴을 그대로 따르며, `ShareEventHistoryInterService`를 공통 이력 저장 진입점으로 사용한다.

## 2. 구현 원칙

- 기존 아키텍처의 Interface-First 및 계층 분리 원칙을 유지한다.
- 서비스 계층은 기존 이벤트 발행 구조를 따르고, 캐시/이력 처리는 이벤트 리스너에서 수행한다.
- 신규 DB 스키마나 공통 DTO 변경 없이 `ShareHistory` 구조를 재사용한다.
- 기존 캐시 삭제 동작은 유지하고, 이력 기록 추가로 인한 회귀를 방지한다.

## 3. 단계별 구현 계획

### Stage 1: `HrUserMetaEventListener` 이력 기록 추가

**작업 대상**

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserMetaEventListener.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrUserMetaEventListenerTest.java`

**세부 내용**

- 생성자에 `ShareEventHistoryInterService` 의존성을 추가한다.
- `HrUserMeta.Event`를 받아 `ShareHistory.DTO`를 생성하는 `addEventHistory` 메서드를 작성한다.
- `histBefore`는 `event.getBeforeDTO()`, `histAfter`는 `event.getDto()`를 JSON 문자열로 직렬화한다.
- `ADD` 이벤트에서는 기존 패턴에 맞춰 `histBefore`를 비워 처리한다.
- `onAdded`, `onEdited`, `onRemoved`에서 기존 `removeCache` 호출을 유지하고 `addEventHistory(event)`를 추가한다.
- 테스트에서 캐시 삭제와 이력 저장 호출을 함께 검증한다.

### Stage 2: `DefaultHrGroupMetaService` 이벤트 발행 추가

**작업 대상**

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java`

**세부 내용**

- `add`, `edit`, `remove` 흐름에서 저장 전/후 DTO 확보 방식을 확인한다.
- `HrGroupMeta.Event.ADD`, `HrGroupMeta.Event.EDIT`, `HrGroupMeta.Event.REMOVE` 이벤트를 발행한다.
- 수정/삭제 이벤트는 변경 전 DTO가 이력의 `beforeDTO`로 전달되도록 보장한다.
- 기존 저장/삭제 동작과 반환값은 변경하지 않는다.

### Stage 3: `HrGroupMetaEventListener` 신규 작성 및 Bean 등록

**작업 대상**

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupMetaEventListener.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupMetaEventListenerTest.java`

**세부 내용**

- `HrGroupMeta.Event`를 수신하는 리스너를 신규 생성한다.
- `onAdded`, `onEdited`, `onRemoved`를 구현한다.
- `HrGroupMeta.DTO`의 소속 그룹 정보를 기준으로 `DEPT`는 `HR_DEPT_LIST_ALL`, `VG`는 `HR_VUGROUP_LIST_ALL` 캐시를 삭제한다.
- `groupType`을 이벤트 DTO에서 직접 판단할 수 없으면 서비스/리포지토리 조회 또는 기존 DTO 필드 활용 가능성을 먼저 확인하고 최소 변경으로 구현한다.
- `ShareEventHistoryInterService`를 사용해 `HrGroupMeta` 변경 이력을 기록한다.
- `EventListenerConfig`에 신규 리스너 Bean을 등록한다.

### Stage 4: 검증 및 회귀 테스트

**작업 대상**

- Stage 1~3에서 수정한 Java 파일 및 테스트 파일

**세부 내용**

- 수정한 Java 파일 전체에 대해 LSP diagnostics를 실행한다.
- 사용자 메타 이벤트 테스트에서 `hrUserCache.remove(userOid)`와 `eventHistoryService.addEvent(...)` 호출을 검증한다.
- 부서 메타 이벤트 테스트에서 부서/가상그룹 캐시 삭제와 이력 저장 호출을 검증한다.
- 기존 사용자/그룹 이벤트 테스트가 깨지지 않는지 확인한다.
- `./gradlew :now-hr:now-hr-service-default:build`를 실행한다.

### Stage 5: 산출물 정리

**작업 대상**

- `aiworks/working/task_m100_40_stage{N}.md`
- `aiworks/report/task_m100_40_report.md`
- `aiworks/todos/todo_20260618.md`

**세부 내용**

- 각 단계 완료 후 단계별 완료 보고서를 작성한다.
- 모든 구현과 검증 완료 후 최종 결과 보고서를 작성한다.
- `aiworks/todos/todo_20260618.md`의 `#40` 상태를 완료 상태로 갱신한다.

## 4. 예상 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserMetaEventListener.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupMetaEventListener.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrUserMetaEventListenerTest.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupMetaEventListenerTest.java`
- `aiworks/working/task_m100_40_stage{N}.md`
- `aiworks/report/task_m100_40_report.md`
- `aiworks/todos/todo_20260618.md`

## 5. 참고 구현

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserEventListener.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserMetaEventListener.java`
- `now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareEventHistoryInterService.java`
- `now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareHistory.java`

## 6. 검증 계획

1. 수정 파일 LSP diagnostics 확인
2. 관련 테스트 실행
3. `./gradlew :now-hr:now-hr-service-default:build`
4. 필요 시 `./gradlew :now-hr:build`

## 7. 롤백 계획

- 신규 `HrGroupMetaEventListener`와 Bean 등록을 제거하면 부서 메타 이벤트 후처리 추가분을 되돌릴 수 있다.
- `HrUserMetaEventListener`의 이력 기록 의존성과 `addEventHistory` 호출을 제거하면 사용자 메타 이력 기록 추가분을 되돌릴 수 있다.
- `DefaultHrGroupMetaService`의 이벤트 발행 추가분을 제거하면 기존 저장/삭제 동작으로 복귀할 수 있다.

## 8. 승인 요청

본 구현 계획에 따라 Stage 1부터 순차적으로 구현을 진행하기 위한 승인을 요청한다.
