# task_m100_10 Stage 3 완료 보고서

## 단계

Stage 3: 후보 부서 활성 `DEPT` 검증

## Red

추가 테스트:

- `DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsInactiveDept`

검증 내용:

- 입사 확정 대표 부서 후보가 `DEPT`이지만 비활성(`useYn = N`)이면 `CmException`이 발생해야 한다.
- 후보 부서는 `HrGroupService` 공개 인터페이스로 조회한다.
- 저장소 `edit`와 이벤트 발행은 수행되지 않아야 한다.

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsInactiveDept
```

결과:

- 실패 확인
- 실패 사유: `DefaultHrUserService` 생성자에 `HrGroupService` 의존성이 없어 컴파일 실패

## Green

변경 내용:

- `DefaultHrUserService`에 `HrGroupService` 의존성을 추가했다.
- `validateRepresentativeDepartmentCandidate(...)`를 추가하여 후보 그룹을 조회하고 다음 조건을 검증했다.
  - 후보 그룹 존재
  - `useYn = Y`
  - `groupType = DEPT`

## 검증

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsMissing \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenPayloadDeptAndPlannedDeptAreDifferent \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsInactiveDept
```

결과:

- 성공

추가 작업:

- `graphify update .` 실행 완료

## 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`

## 다음 단계 요청

Stage 4 진행 전 승인 요청:

- 입사 확정 성공 시 `HrUser`가 `ACTIVE`로 전환되고 대표 부서 관계가 생성되는 Red 테스트부터 진행한다.
