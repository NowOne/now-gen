# task_m100_40 Stage 3 완료 보고서

## 1. 단계 개요

- 이슈: `#40`
- 단계: Stage 3 - 부서 메타 이벤트 리스너 추가
- 대상: `HrGroupMetaEventListener`, `EventListenerConfig`

## 2. 완료 내용

- 신규 `HrGroupMetaEventListener`를 추가했다.
- `HrGroupMeta.Event.ADD`, `EDIT`, `REMOVE` 이벤트를 수신하도록 구현했다.
- `HrGroupMeta.DTO.groupOid`로 그룹을 조회하고, 그룹 타입에 따라 `HR_DEPT_LIST_ALL` 또는 `HR_VUGROUP_LIST_ALL` 캐시를 삭제하도록 구현했다.
- `ShareEventHistoryInterService` 기반 부서 메타 변경 이력 기록을 추가했다.
- `EventListenerConfig`에 `hrGroupMetaEventListener` Bean을 등록했다.

## 3. 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupMetaEventListener.java`
- `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/EventListenerConfig.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupMetaEventListenerTest.java`

## 4. 검증 결과

- `./gradlew :now-hr:now-hr-service-default:test --tests 'com.nowone.hr.service.event.HrUserMetaEventListenerTest' --tests 'com.nowone.hr.service.event.HrGroupMetaEventListenerTest'` 성공
- `./gradlew :now-mvc-server:now-admin-mvc-server:build` 성공

## 5. 비고

- `HrGroupMeta.DTO`에는 `groupType`이 없으므로 `HrGroupService.get(groupOid)`로 그룹 타입을 확인했다.
