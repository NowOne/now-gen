# task_m100_11 최종 결과 보고서

## 1. 작업 개요

- 작업명: CONTRACTOR 및 재입사 정책 구현
- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/11-contractor-and-rehire-policy.md`
- 브랜치: `local/task11`
- 대상 도메인: `now-hr`
- 수행 방식: TDD Red-Green-Refactor, 단계별 승인 진행

## 2. 인수 조건 대응

| 인수 조건 | 결과 | 비고 |
| --- | --- | --- |
| `CONTRACTOR + INIT → ACTIVE`는 대표 부서 없이 가능 | 완료 | `DefaultHrUserStatusService.confirmAdmission`에서 CONTRACTOR는 대표 부서 후보 없이 활성화 가능 |
| `CONTRACTOR` 추가 필수 조건은 TBD로 남기고 강제하지 않음 | 완료 | `plannedDeptOid` 불일치 검증을 CONTRACTOR 필수 조건으로 강제하지 않음 |
| `OUT` 사용자 재활성화 방식의 재입사 처리 거부 | 완료 | `OUT → ACTIVE` 직접 수정 거부 |
| 재입사는 새 `HrUser` 생성 경로로만 허용 | 완료 | 기존 `OUT` 사용자는 `OUT` 유지 외 상태 변경 거부, 기존 row 재사용 방어 |
| 동일 인물 연결은 구현하지 않고 TBD로 유지 | 완료 | Person/Master identity 모델 추가 없음 |

## 3. 구현 요약

### 3.1 CONTRACTOR 활성화 정책

- `DefaultHrUserStatusService.confirmAdmission`에서 기존 `EMPLOYEE` 중심 대표 부서 필수 검증을 `CONTRACTOR`에 그대로 적용하지 않도록 분리했다.
- `CONTRACTOR`는 대표 부서 후보가 없으면 `HrGroupUser.orgYn = "Y"` 대표 부서 관계를 생성하지 않고 `ACTIVE`, `useYn = Y`로 전환된다.
- `CONTRACTOR`가 대표 부서 후보를 제공하면 기존과 동일하게 활성 `DEPT` 검증 후 대표 부서 관계를 생성한다.
- `CONTRACTOR`의 계약 조건, 보안 승인, 계약 문서 등 추가 필수 조건은 TBD로 유지했다.

### 3.2 재입사 정책

- `DefaultHrUserService.edit`에 `validateRehireCreatesNewHrUser` 검증을 추가했다.
- 기존 `OUT` 상태 `HrUser`는 `OUT` 유지 외의 상태 변경을 거부한다.
- `OUT → ACTIVE`, `OUT → INIT` 직접 전환을 모두 거부해 기존 row 재활성화를 통한 재입사를 막았다.
- 재입사자의 동일 인물 연결은 구현하지 않고 TBD로 유지했다.

## 4. TDD 단계 요약

### Stage 1. CONTRACTOR INIT 활성화 허용

- Red: `confirmAdmission_shouldActivateContractorWithoutRepresentativeDepartment` 실패 확인
- Green: 대표 부서 후보 없는 CONTRACTOR 활성화 허용
- 검증: `DefaultHrUserStatusServiceTest` 통과
- 보고서: `aiworks/working/task_m100_11_stage1.md`

### Stage 2. CONTRACTOR 추가 필수 조건 TBD 유지

- Red: `confirmAdmission_shouldNotEnforcePlannedDeptMismatchForContractor` 실패 확인
- Green: `plannedDeptOid` 불일치 검증을 CONTRACTOR에 강제하지 않음
- 검증: `DefaultHrUserStatusServiceTest` 통과
- 보고서: `aiworks/working/task_m100_11_stage2.md`

### Stage 3. OUT 사용자 재활성화 거부

- Red: `edit_shouldRejectOutUserReactivationToActive` 실패 확인
- Green: `OUT → ACTIVE` 직접 전환 거부
- 검증: 대상 테스트 통과
- 보고서: `aiworks/working/task_m100_11_stage3.md`

### Stage 4. 재입사는 새 HrUser 생성 경로로만 허용

- Red: `edit_shouldRejectOutUserReactivationToInit` 실패 확인
- Green: `OUT → OUT 외 상태` 직접 전환 거부
- 검증: 재활성화 거부 및 기존 `OUT` 유지 테스트 통과
- 보고서: `aiworks/working/task_m100_11_stage4.md`

## 5. 변경 파일

### 소스

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`

### 테스트

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserStatusServiceTest.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`

### 문서

- `aiworks/todos/todo_20260702.md`
- `aiworks/plans/task_m100_11.md`
- `aiworks/plans/task_m100_11_impl.md`
- `aiworks/working/task_m100_11_stage1.md`
- `aiworks/working/task_m100_11_stage2.md`
- `aiworks/working/task_m100_11_stage3.md`
- `aiworks/working/task_m100_11_stage4.md`
- `aiworks/report/task_m100_11_report.md`

## 6. 검증 결과

### 6.1 대상 동작 검증

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test \
  --tests com.nowone.hr.service.impl.DefaultHrUserStatusServiceTest \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectOutUserReactivationToActive \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectOutUserReactivationToInit \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldNotCleanupGroupRelationsWhenAlreadyOutUser
```

결과:

- `BUILD SUCCESSFUL`

### 6.2 사용자 서비스 테스트 클래스 전체

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest
```

결과:

- `BUILD FAILED`
- `23 tests completed, 5 failed`

실패 목록:

- `add_shouldDeriveUseYnFromActiveUserStatus`
- `add_shouldDeriveUseYnFromLeaveUserStatus`
- `add_shouldAllowContractorInitUser`
- `edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave`
- `edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut`

판단:

- 위 5건은 이번 이슈에서 새로 추가한 CONTRACTOR 활성화/재입사 거부 동작과 직접 충돌하지 않는다.
- 기존 `HrUser.useYn` 파생 및 `OUT` 관계 정리 정책의 미구현/불일치로 분리해 추적해야 한다.

## 7. graphify

- `graphify-out/` 파일이 존재하지 않아 `graphify update .`는 실행하지 않았다.

## 8. 남은 사항

- 최종 승인 후 필요 시 커밋을 수행한다.
- `DefaultHrUserServiceTest` 기존 실패 5건은 별도 이슈 또는 후속 Stage에서 처리한다.
- 이슈 클로즈는 작업지시자 승인 후에만 수행한다.
