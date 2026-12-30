# task_m100_10 Stage 1 완료 보고서

## 단계

Stage 1: 입사 확정 없는 ACTIVE 전환 차단

## Red

추가 테스트:

- `DefaultHrUserServiceTest.edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation`

검증 내용:

- `EMPLOYEE + INIT` 상태의 `HrUser`를 일반 `edit` 경로로 `ACTIVE` 전환하면 `CmException`이 발생해야 한다.
- 저장소 `edit`와 이벤트 발행은 수행되지 않아야 한다.

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation
```

결과:

- 실패 확인
- 실패 사유: `AssertionFailedError` (`CmException`이 발생하지 않음)

## Green

변경 내용:

- `DefaultHrUserService.edit(...)`에서 저장 전 기존 사용자 상태를 조회한 뒤 `EMPLOYEE + INIT → ACTIVE` 전환을 검사한다.
- 일반 수정 경로에서 해당 전환이 감지되면 `CmException`을 발생시킨다.
- 전환 판정은 `validateAdmissionConfirmationRequired(...)` 메서드로 분리했다.

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation
```

결과:

- 성공

## Refactor 및 추가 검증

리팩토링:

- Green 구현 시점에 전환 판정 로직을 별도 메서드로 분리하여 추가 리팩토링 변경은 하지 않았다.

관련 테스트 클래스 전체 실행:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest
```

결과:

- 실패
- 실패 테스트 5개:
  - `add_shouldDeriveUseYnFromLeaveUserStatus`
  - `edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave`
  - `edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut`
  - `add_shouldAllowContractorInitUser`
  - `add_shouldDeriveUseYnFromActiveUserStatus`
- 실패 내용은 기존 `useYn` 파생 기대값 관련 `AssertionFailedError`이며, Stage 1 변경 대상인 입사 확정 차단 테스트는 통과했다.

## 변경 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`

## 다음 단계 요청

Stage 2 진행 전 승인 요청:

- `HrUserService`에 `confirmAdmission` 공개 인터페이스를 추가한다.
- 대표 부서 후보가 없으면 거부하는 Red 테스트부터 시작한다.
