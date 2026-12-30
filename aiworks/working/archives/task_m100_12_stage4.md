# task_m100_12 Stage 4 완료 보고서

## 1. Stage 범위

- Stage: 예외 활성 DEPT 지정 허용
- 목표: `SYSTEM` 계정 생성 시 기본 시스템 부서가 아닌 명시된 부서 oid가 있으면 해당 부서로 `orgYn=N` 일반 부서 관계가 생성되는 동작을 public service interface 테스트로 검증한다.

## 2. 변경 사항

### 테스트

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
  - `add_shouldCreateSpecifiedDeptRelationWhenSystemUserHasDeptOid` 추가
  - `HrUserService.add(dto)` 입력에 `division=SYSTEM`, `userStatus=ACTIVE`, `deptOid=custom-dept-1` 지정
  - 저장된 사용자 oid로 `HrGroupUserService.add(dto)`가 호출되는지 확인
  - 생성 관계의 `groupOid`가 기본 시스템 부서가 아니라 입력의 `custom-dept-1`인지 확인
  - 생성 관계가 `orgYn=N`, `useYn=Y`, `startTime` 포함, `endTime=null`임을 확인

### 프로덕션 코드

- 신규 프로덕션 코드 변경 없음
- Stage 3에서 추가한 `systemDeptOid(savedDTO)`가 `deptOid`가 있으면 해당 값을 사용하고, 없으면 `HrConst.Group.SYSTEM_DEPT`를 사용하므로 Stage 4 요구 동작을 이미 만족했다.

## 3. TDD 실행 결과

### Red

신규 테스트 작성 후 실행 결과, 테스트가 실패하지 않고 즉시 통과했다.

- 원인: Stage 3 최소 구현에서 기본 시스템 부서 결정 로직을 `deptOid` 유무 기준으로 작성했기 때문에 명시 부서 지정 경로가 이미 동작했다.
- 조치: 신규 기능 구현은 추가하지 않고, 해당 동작을 public service interface 테스트로 고정했다.

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrUserServiceTest.add_shouldCreateSpecifiedDeptRelationWhenSystemUserHasDeptOid"
```

결과: `BUILD SUCCESSFUL`

### Green

- 별도 신규 기능 구현 없음
- 기존 Stage 3 구현으로 테스트 통과

### Refactor

- Stage 4 범위에서는 추가 리팩토링 없음
- 기본 부서와 명시 부서 선택은 `systemDeptOid`에 국소화되어 있음

## 4. 회귀 검증

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrUserServiceTest.add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid" --tests "com.nowone.hr.service.impl.DefaultHrUserServiceTest.add_shouldCreateSpecifiedDeptRelationWhenSystemUserHasDeptOid" --tests "com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest"
```

결과: `BUILD SUCCESSFUL`

## 5. 다음 단계

Stage 5에서는 관련 테스트 및 가능한 범위의 모듈 테스트를 실행하고, `graphify update .`, 오늘 할일 갱신, 최종 보고서를 작성한다.
