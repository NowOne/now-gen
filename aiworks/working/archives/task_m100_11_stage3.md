# task_m100_11 Stage 3 완료 보고서

## 1. 단계 목표

기존 `OUT` 상태의 `HrUser`를 `ACTIVE`로 직접 수정해 재활성화하는 재입사 처리를 거부한다.

## 2. Red

추가 테스트:

- `DefaultHrUserServiceTest.edit_shouldRejectOutUserReactivationToActive`

시나리오:

- 저장된 기존 사용자 상태: `OUT`, `useYn = N`
- 수정 요청 상태: `ACTIVE`, `useYn = Y`
- 기대 동작: `CmException` 발생, repository 저장 및 이벤트 발행 없음

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectOutUserReactivationToActive
```

실패 결과:

- `AssertionFailedError`
- 원인: 기존 `DefaultHrUserService.edit`가 `OUT → ACTIVE` 직접 전환을 거부하지 않음

## 3. Green

변경 내용:

- `DefaultHrUserService`에 `validateRehireCreatesNewHrUser` 검증 추가
- `beforeDTO.userStatus = OUT`이고 `editDTO.userStatus = ACTIVE`이면 `CmException("rehireCreatesNewHrUser", DATA_VALIDATE_ERROR, ...)` 발생
- 기존 사용자 저장과 이벤트 발행을 수행하지 않음

## 4. Refactor

- 기존 `validateAdmissionConfirmationRequired`와 같은 서비스 내부 검증 패턴을 사용해 상태 전환 규칙을 public service seam 내부에 유지
- 새 public interface 또는 identity/Person 모델은 추가하지 않음

## 5. 검증 결과

### 대상 테스트

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectOutUserReactivationToActive
```

결과:

- `BUILD SUCCESSFUL`

### 사용자 서비스 테스트 클래스

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest
```

결과:

- `BUILD FAILED`
- 실패 5건:
  - `add_shouldDeriveUseYnFromActiveUserStatus`
  - `add_shouldDeriveUseYnFromLeaveUserStatus`
  - `add_shouldAllowContractorInitUser`
  - `edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave`
  - `edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut`

비고:

- 위 실패는 Stage 3 신규 재활성화 거부 테스트와 별개로, 기존 `HrUser.useYn` 파생 및 `OUT` 관계 정리 정책 미구현/불일치에 해당한다.
- 이번 Stage에서는 `OUT → ACTIVE` 직접 재활성화 거부만 최소 구현했다.

## 6. 변경 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- `aiworks/working/task_m100_11_stage3.md`

## 7. 다음 단계

Stage 4에서 재입사는 기존 `HrUser` 재활성화가 아니라 새 `HrUser` 생성 경로로만 허용된다는 동작을 검증한다.
