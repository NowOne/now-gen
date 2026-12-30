# task_m100_11 Stage 4 완료 보고서

## 1. 단계 목표

재입사는 기존 `OUT` 상태의 `HrUser`를 되살리는 방식이 아니라 새 `HrUser` 생성 경로로만 허용한다. 따라서 기존 `OUT` 사용자를 `INIT`으로 되돌려 재입사 대기 상태처럼 사용하는 전환도 거부한다.

## 2. Red

추가 테스트:

- `DefaultHrUserServiceTest.edit_shouldRejectOutUserReactivationToInit`

시나리오:

- 저장된 기존 사용자 상태: `OUT`, `useYn = N`
- 수정 요청 상태: `INIT`
- 기대 동작: `CmException` 발생, repository 저장 및 이벤트 발행 없음

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectOutUserReactivationToInit
```

실패 결과:

- `AssertionFailedError`
- 원인: 기존 검증은 `OUT → ACTIVE`만 거부하고 `OUT → INIT`은 허용함

## 3. Green

변경 내용:

- `validateRehireCreatesNewHrUser`를 `OUT → ACTIVE` 전용 검증에서 `OUT → OUT 외 상태` 검증으로 확장
- 기존 `OUT` 사용자가 `OUT` 상태를 유지하는 수정은 허용
- 기존 `OUT` 사용자를 `INIT`, `ACTIVE` 등 다른 상태로 전환하는 재활성화 경로는 거부

## 4. Refactor

- 재입사 정책을 `DefaultHrUserService.edit`의 public service seam 내부 검증으로 유지
- 동일 인물 연결이나 Person/Master identity 모델은 추가하지 않음
- 새 `HrUser` 생성 경로는 기존 `add` 경로를 유지하며, 기존 `OUT` row를 재사용하지 않는 정책만 명시적으로 방어

## 5. 검증 결과

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectOutUserReactivationToActive \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectOutUserReactivationToInit \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldNotCleanupGroupRelationsWhenAlreadyOutUser
```

결과:

- `BUILD SUCCESSFUL`

## 6. 변경 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- `aiworks/working/task_m100_11_stage4.md`

## 7. 다음 단계

Stage 5에서 관련 테스트를 종합 실행하고 최종 보고서 및 오늘 할일을 갱신한다.
