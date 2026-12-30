# task_m100_10 Stage 4 완료 보고서

## 단계

Stage 4: 입사 확정 성공 경로 구현

## Red

추가 테스트:

- `DefaultHrUserServiceTest.confirmAdmission_shouldActivateEmployeeAndCreateRepresentativeDepartmentRelation`

검증 내용:

- `confirmAdmission` 성공 시 `EMPLOYEE + INIT` 사용자가 `ACTIVE`로 저장된다.
- 저장되는 `HrUser`의 `useYn`은 `Y`이고 `updateUser`는 처리자 oid이다.
- 성공 시 `HrGroupUser` 대표 부서 관계가 생성된다.
  - `userOid = 입사 확정 사용자 oid`
  - `groupOid = 후보 부서 oid`
  - `orgYn = Y`
  - `useYn = Y`

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldActivateEmployeeAndCreateRepresentativeDepartmentRelation
```

결과:

- 실패 확인
- 실패 사유: 기존 `confirmAdmission`이 후보 검증 후 성공 처리 없이 `CmException`을 발생시킴

## Green

변경 내용:

- `confirmAdmission`에서 현재 사용자를 조회한다.
- 입사 확정 시 저장할 `HrUser`를 `ACTIVE`, `useYn = Y`, `deptOid = 후보 부서 oid`, `updateUser = 처리자 oid`로 구성한다.
- 일반 `edit(...)` 경로의 입사 확정 차단을 우회하기 위해 저장은 `repository.edit(...)`로 수행한다.
- `HrGroupUserService.add(...)`로 대표 부서 관계를 생성한다.
- 사용자 수정 이벤트를 발행한다.

## 검증

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsMissing \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenPayloadDeptAndPlannedDeptAreDifferent \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsInactiveDept \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldActivateEmployeeAndCreateRepresentativeDepartmentRelation
```

결과:

- 성공

추가 작업:

- `graphify update .` 실행 완료

## 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`

## 다음 단계 요청

Stage 5 진행 전 승인 요청:

- 성공 후 `PLANNED_DEPT` 제거 또는 비활성화 Red 테스트부터 진행한다.
