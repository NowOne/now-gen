# task_m100_10 Stage 5 완료 보고서

## 단계

Stage 5: 입사 확정 성공 후 `PLANNED_DEPT` 정리 및 재검증

## Red

추가 테스트:

- `DefaultHrUserServiceTest.confirmAdmission_shouldRemovePlannedDeptAfterSuccessfulAdmissionConfirmation`

검증 내용:

- 입사 확정 성공 후 활성 `HrUserMeta.PLANNED_DEPT`가 제거되어야 한다.
- `PLANNED_DEPT`의 `metaValue`가 payload 대표 부서 후보와 일치하는 성공 경로에서 `HrUserMetaService.remove(metaOid)` 호출을 검증한다.

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRemovePlannedDeptAfterSuccessfulAdmissionConfirmation
```

결과:

- 실패 확인
- 실패 사유: `PLANNED_DEPT` 제거 호출이 없어 Mockito `WantedButNotInvoked` 발생

## Green

변경 내용:

- `confirmAdmission` 성공 경로에서 대표 부서 관계 생성 후 `removePlannedDept(userOid)`를 호출한다.
- 활성 `PLANNED_DEPT` 메타를 조회해 `HrUserMetaService.remove(metaOid)`로 제거한다.

## Refactor

변경 내용:

- `plannedDeptMetaList(userOid)`를 추가하여 `PLANNED_DEPT` 조회 중복을 제거했다.
- `getPlannedDeptOid(userOid)`와 `removePlannedDept(userOid)`가 같은 내부 조회 메서드를 사용하도록 정리했다.

## 검증

Stage 1~5 대상 테스트 실행:

```bash
./gradlew :now-hr:now-hr-service-default:test \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsMissing \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenPayloadDeptAndPlannedDeptAreDifferent \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsInactiveDept \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldActivateEmployeeAndCreateRepresentativeDepartmentRelation \
  --tests com.nowone.hr.service.impl.DefaultHrUserServiceTest.confirmAdmission_shouldRemovePlannedDeptAfterSuccessfulAdmissionConfirmation
```

결과:

- 성공

모듈 전체 테스트 실행:

```bash
./gradlew :now-hr:now-hr-service-default:test
```

결과:

- 실패: 101개 중 15개 실패
- 실패 목록:
  - `DefaultHrGroupServiceTest` 2개
  - `DefaultHrUserMetaServiceTest` 8개
  - `DefaultHrUserServiceTest` 기존 `useYn` 관련 5개
- 본 Stage 대상 테스트는 성공했다.

추가 작업:

- `graphify update .` 실행 완료

## 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`

## 다음 단계 요청

최종 결과 보고서 작성 및 오늘 할일 상태 갱신 전 승인 요청.
