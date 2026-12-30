# task_m100_40 Stage 1 완료 보고서

## 1. 단계 개요

- 이슈: `#40`
- 단계: Stage 1 - 사용자 메타 이력 기록 추가
- 대상: `HrUserMetaEventListener`

## 2. 완료 내용

- `HrUserMetaEventListener` 생성자에 `ShareEventHistoryInterService` 의존성을 추가했다.
- `HrUserMeta.Event`를 `ShareHistory.DTO`로 변환하는 `addEventHistory` 메서드를 추가했다.
- `onAdded`, `onEdited`, `onRemoved`에서 기존 사용자 캐시 삭제 동작을 유지하면서 이력 기록을 호출하도록 보완했다.

## 3. 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserMetaEventListener.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrUserMetaEventListenerTest.java`

## 4. 검증 결과

- `./gradlew :now-hr:now-hr-service-default:test --tests 'com.nowone.hr.service.event.HrUserMetaEventListenerTest' --tests 'com.nowone.hr.service.event.HrGroupMetaEventListenerTest'` 성공
- `./gradlew :now-hr:now-hr-service-default:build` 성공

## 5. 비고

- 테스트에서는 request scope 의존성을 피하기 위해 기존 이벤트 리스너 테스트와 동일하게 테스트 전용 서브클래스에서 `addEventHistory`를 오버라이드했다.
