# task_m100_10 Stage 2 완료 보고서

## 단계

Stage 2: 입사 확정 공개 인터페이스 추가와 후보 부서 검증

## Red 1

추가 테스트:

- `DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsMissing`

검증 내용:

- `confirmAdmission` 공개 인터페이스로 입사 확정을 요청할 때 payload 대표 부서 후보와 `PLANNED_DEPT` 후보가 모두 없으면 `CmException`이 발생해야 한다.
- 저장소 `edit`와 이벤트 발행은 수행되지 않아야 한다.

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsMissing
```

결과:

- 실패 확인
- 실패 사유: `confirmAdmission` 메서드가 없어 컴파일 실패

## Green 1

변경 내용:

- `HrUserService`에 `confirmAdmission(String userOid, String payloadDeptOid, String actorUserOid)` 인터페이스를 추가했다.
- `DefaultHrUserService`에 최소 구현을 추가하고 대표 부서 후보가 없으면 `CmException`을 발생시켰다.

결과:

- 대상 테스트 성공

## Red 2

추가 테스트:

- `DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenPayloadDeptAndPlannedDeptAreDifferent`

검증 내용:

- payload 대표 부서 후보와 활성 `HrUserMeta.PLANNED_DEPT`가 모두 존재할 때 값이 다르면 `CmException`이 발생해야 한다.
- 저장소 `edit`와 이벤트 발행은 수행되지 않아야 한다.

결과:

- 실패 확인
- 실패 사유: `DefaultHrUserService` 생성자에 `HrUserMetaService` 의존성이 없어 컴파일 실패

## Green 2

변경 내용:

- `DefaultHrUserService`에 `HrUserMetaService` 의존성을 추가했다.
- `getPlannedDeptOid(...)`로 활성 `PLANNED_DEPT` 메타 값을 조회하도록 했다.
- payload와 `PLANNED_DEPT`가 모두 있고 다르면 `CmException`을 발생시켰다.

## 검증

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsMissing \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenPayloadDeptAndPlannedDeptAreDifferent
```

결과:

- 성공

추가 작업:

- `graphify update .` 실행 완료

## 변경 파일

- `now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`

## 다음 단계 요청

Stage 3 진행 전 승인 요청:

- 후보 부서가 활성 `DEPT`가 아니면 거부하는 테스트부터 진행한다.
