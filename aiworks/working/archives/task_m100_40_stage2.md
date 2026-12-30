# task_m100_40 Stage 2 완료 보고서

## 1. 단계 개요

- 이슈: `#40`
- 단계: Stage 2 - 부서 메타 이벤트 발행 추가
- 대상: `DefaultHrGroupMetaService`

## 2. 완료 내용

- `DefaultHrGroupMetaService`에 `EventPublisher` 의존성을 추가했다.
- `add`에서 저장 후 `HrGroupMeta.Event.ADD`를 발행하도록 변경했다.
- `edit`에서 변경 전 DTO를 조회하고 저장 후 `HrGroupMeta.Event.EDIT`를 발행하도록 추가했다.
- `remove`에서 삭제 결과 DTO를 기준으로 `HrGroupMeta.Event.REMOVE`를 발행하고, 삭제 전 스냅샷이 이력에 남도록 full DTO를 `beforeDTO`로 전달했다.

## 3. 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupMetaServiceTest.java`

## 4. 검증 결과

- `DefaultHrGroupMetaServiceTest` 포함 집중 테스트 성공
- `./gradlew :now-hr:now-hr-service-default:build` 성공

## 5. 비고

- 사용자 메타 서비스(`DefaultHrUserMetaService`)의 이벤트 발행 패턴을 그대로 맞췄다.
