# task_m100_11 Stage 2 완료 보고서

## 1. 단계 목표

`CONTRACTOR` 활성화의 추가 필수 조건은 TBD로 유지하고, `EMPLOYEE` 입사 확정용 `plannedDeptOid` 불일치 검증을 `CONTRACTOR`에게 필수 조건처럼 강제하지 않는다.

## 2. Red

추가 테스트:

- `DefaultHrUserStatusServiceTest.confirmAdmission_shouldNotEnforcePlannedDeptMismatchForContractor`

시나리오:

- `CONTRACTOR + INIT` 사용자
- payload 대표 부서 후보: `dept-payload-1`
- `HrUserMeta.PLANNED_DEPT`: `dept-meta-1`
- 두 값이 달라도 `CONTRACTOR`는 활성화되어야 하며, payload 부서가 대표 부서 관계로 생성되어야 함

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserStatusServiceTest.confirmAdmission_shouldNotEnforcePlannedDeptMismatchForContractor
```

실패 결과:

- `CmException` 발생
- 원인: 기존 `plannedDept` 불일치 검증이 `CONTRACTOR`에도 동일하게 적용됨

## 3. Green

변경 내용:

- `plannedDept` payload/meta 불일치 검증을 `CONTRACTOR`가 아닌 경우에만 적용하도록 변경
- `CONTRACTOR`가 대표 부서 후보를 명시하면 기존과 동일하게 활성 `DEPT` 검증 후 대표 부서 관계를 생성
- 계약 필수 조건, 동일 인물 연결 등 TBD 항목은 구현하지 않음

## 4. Refactor

- Stage 1에서 도입한 `contractor` 분기를 재사용해 조건을 최소화함
- 신규 public method나 별도 registry를 성급하게 추가하지 않음

## 5. 검증 결과

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrUserStatusServiceTest
```

결과:

- `BUILD SUCCESSFUL`
- `DefaultHrUserStatusServiceTest` 전체 통과

## 6. 변경 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserStatusServiceTest.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java`
- `aiworks/working/task_m100_11_stage2.md`

## 7. 다음 단계

Stage 3에서 `OUT` 사용자를 `ACTIVE`로 직접 재활성화하는 재입사 처리를 거부한다.
