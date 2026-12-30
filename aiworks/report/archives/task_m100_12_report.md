# task_m100_12 최종 보고서

## 1. 작업 개요

- 작업명: SYSTEM 계정 시스템 부서 가입 구현
- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/12-system-account-department.md`
- 브랜치: `local/task12`
- 대상 도메인: `now-hr`

## 2. 완료 범위

### Stage 1. SYSTEM 대표 부서 관계 생성 거부

- `SYSTEM + orgYn=Y` 대표 부서 관계 생성 시 `CmException` 발생을 public service interface 테스트로 고정했다.
- 기존 구현에 이미 거부 동작이 있어 신규 기능 구현은 없었다.
- 대표 부서 validator의 사용자 검증과 그룹 검증을 분리해 의도를 명확히 했다.
- 완료 보고서: `aiworks/working/task_m100_12_stage1.md`

### Stage 2. SYSTEM 일반 DEPT 관계 생성 허용 및 기간 모델 적용

- `SYSTEM + orgYn=N` 관계 생성이 허용되고, `endTime=null`이 `CmConst.Date.END_TIME`으로 정규화되는 동작을 테스트로 고정했다.
- 기존 `orgYn=N` 기간 모델이 요구 동작을 이미 만족했다.
- 완료 보고서: `aiworks/working/task_m100_12_stage2.md`

### Stage 3. 기본 시스템 부서 관계 생성

- `SYSTEM` 사용자 생성 시 `deptOid`가 없으면 기본 시스템 부서 `HrConst.Group.SYSTEM_DEPT`에 `orgYn=N` 관계를 생성하도록 구현했다.
- `DefaultHrUserService`에 `HrGroupUserService` seam을 추가했다.
- 완료 보고서: `aiworks/working/task_m100_12_stage3.md`

### Stage 4. 예외 지정 DEPT 관계 생성

- `SYSTEM` 사용자 생성 시 `deptOid`가 있으면 기본 시스템 부서 대신 해당 부서로 `orgYn=N` 관계가 생성되는 동작을 테스트로 고정했다.
- Stage 3 구현이 이미 요구 동작을 만족해 신규 프로덕션 코드는 추가하지 않았다.
- 완료 보고서: `aiworks/working/task_m100_12_stage4.md`

## 3. 주요 변경 파일

- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/constant/HrConst.java`
  - `HrConst.Group.SYSTEM_DEPT` 추가
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
  - `SYSTEM` 사용자 생성 후 시스템 부서 `orgYn=N` 관계 생성
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java`
  - 대표 부서 검증 리팩토링
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
  - SYSTEM 대표 부서 거부 및 SYSTEM 일반 부서 관계 기간 모델 테스트 추가
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
  - 기본 시스템 부서 및 명시 부서 관계 생성 테스트 추가

## 4. 검증 결과

### 관련 테스트

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrUserServiceTest.add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid" --tests "com.nowone.hr.service.impl.DefaultHrUserServiceTest.add_shouldCreateSpecifiedDeptRelationWhenSystemUserHasDeptOid" --tests "com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest"
```

결과: `BUILD SUCCESSFUL`

### 모듈 전체 테스트

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test
```

결과: `BUILD FAILED`

실패 수: 109개 테스트 중 15개 실패

실패 목록:

- `DefaultHrGroupServiceTest.add_shouldRejectUnknownGroupTypeBeforeSaving`
- `DefaultHrGroupServiceTest.edit_shouldRejectUnknownGroupTypeBeforeLoadingOrSaving`
- `DefaultHrUserMetaServiceTest.edit_shouldRejectManagementDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist`
- `DefaultHrUserMetaServiceTest.add_shouldRejectManagementDeptOidWhenDepartmentDoesNotExist`
- `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenDepartmentDoesNotExist`
- `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenGroupIsNotDept`
- `DefaultHrUserMetaServiceTest.add_shouldAllowManagementDeptOidWhenDepartmentIsActiveDept`
- `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenDepartmentIsInactive`
- `DefaultHrUserMetaServiceTest.add_shouldAllowPlannedDeptOidWhenDepartmentIsActiveDept`
- `DefaultHrUserMetaServiceTest.edit_shouldRejectPlannedDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist`
- `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromLeaveUserStatus`
- `DefaultHrUserServiceTest.edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave`
- `DefaultHrUserServiceTest.edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut`
- `DefaultHrUserServiceTest.add_shouldAllowContractorInitUser`
- `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromActiveUserStatus`

비고: 위 실패는 이번 Stage 관련 성공 테스트와 분리되며, 기존 작업 기록의 `DefaultHrUserServiceTest` 기존 실패 및 메타/그룹 validator 계열 기존 실패 범주와 일치한다.

### graphify 갱신

실행 명령:

```bash
graphify update .
```

결과: graphify-out `graph.json`, `GRAPH_REPORT.md` 갱신 완료

## 5. 인수 조건 대응

- `SYSTEM`은 `orgYn=Y` 관계 생성 불가: 완료
- `SYSTEM`은 기본 시스템 부서에 `orgYn=N` 관계 생성: 완료
- 예외적으로 다른 활성 `DEPT` 지정 가능: 지정 부서 사용 경로 완료
- `SYSTEM` 부서 관계도 기간 모델 적용: 완료

## 6. 승인 요청

본 최종 보고서 승인 후 작업지시자 지시에 따라 커밋 및 후속 merge 절차를 진행한다.
