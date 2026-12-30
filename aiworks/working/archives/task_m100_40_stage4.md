# task_m100_40 Stage 4 완료 보고서

## 1. 단계 개요

- 이슈: `#40`
- 단계: Stage 4 - 테스트 및 회귀 검증

## 2. 완료 내용

- `HrUserMetaEventListenerTest`에 이력 기록 호출 검증을 추가했다.
- `HrGroupMetaEventListenerTest`를 신규 작성했다.
- `DefaultHrGroupMetaServiceTest`와 `DefaultHrUserMetaServiceTest`를 추가해 메타 서비스의 이벤트 발행을 검증했다.
- 부서/가상그룹 캐시 삭제, 알 수 없는 그룹 타입 무시, null groupOid 무시 동작을 검증했다.
- 삭제 이벤트는 full DTO를 before 스냅샷으로 전달하고 이력의 after는 비우도록 보정했다.

## 3. 검증 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests 'com.nowone.hr.service.event.HrUserMetaEventListenerTest' --tests 'com.nowone.hr.service.event.HrGroupMetaEventListenerTest'
./gradlew :now-hr:now-hr-service-default:test --tests 'com.nowone.hr.service.event.HrUserMetaEventListenerTest' --tests 'com.nowone.hr.service.event.HrGroupMetaEventListenerTest' --tests 'com.nowone.hr.service.impl.DefaultHrGroupMetaServiceTest' --tests 'com.nowone.hr.service.impl.DefaultHrUserMetaServiceTest'
./gradlew :now-hr:now-hr-service-default:build
./gradlew :now-mvc-server:now-admin-mvc-server:build
```

## 4. 검증 결과

- 사용자/부서 메타 이벤트 집중 테스트 성공
- 사용자/부서 메타 서비스 이벤트 발행 집중 테스트 성공
- `now-hr-service-default` 빌드 성공
- `now-admin-mvc-server` 빌드 성공

## 5. 비고

- LSP diagnostics는 일부 `now-hr-service-default` 파일에서 classpath/Lombok 미해결을 표시했으나, 동일 파일들이 Gradle 컴파일/테스트를 통과해 실제 컴파일 오류가 아님을 확인했다.
