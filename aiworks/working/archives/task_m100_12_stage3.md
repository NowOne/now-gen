# task_m100_12 Stage 3 완료 보고서

## 1. Stage 범위

- Stage: 기본 시스템 부서 관계 생성
- 목표: 부서가 명시되지 않은 `SYSTEM` 계정 생성 시 기본 시스템 부서에 `orgYn=N` 일반 부서 관계가 생성되는 동작을 public service interface 테스트로 검증한다.

## 2. 변경 사항

### 테스트

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`
  - `add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid` 추가
  - `HrUserService.add(dto)`를 통해 `SYSTEM + ACTIVE` 사용자를 생성
  - 저장된 사용자 oid로 `HrGroupUserService.add(dto)`가 호출되는지 확인
  - 생성 관계가 `orgYn=N`, `useYn=Y`, 기본 시스템 부서 oid, `startTime` 포함, `endTime=null`임을 확인

### 프로덕션 코드

- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/constant/HrConst.java`
  - `HrConst.Group.SYSTEM_DEPT` 추가
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
  - `HrGroupUserService` 의존성 추가
  - `SYSTEM` 사용자 저장 후 기본 시스템 부서 `orgYn=N` 관계 생성
  - 부서 oid가 없는 경우 `HrConst.Group.SYSTEM_DEPT`를 사용
  - 관계의 기간 모델 적용을 위해 `startTime`을 설정하고 `endTime`은 `HrGroupUserService` 정규화 경로에 맡김

## 3. TDD 실행 결과

### Red

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrUserServiceTest.add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid"
```

결과: `BUILD FAILED`

실패 원인:

- `DefaultHrUserService` 생성자에 `HrGroupUserService` seam이 없음
- `HrConst.Group.SYSTEM_DEPT` 기본 시스템 부서 상수가 없음

### Green

- 위 최소 구현 적용 후 동일 테스트 재실행

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrUserServiceTest.add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid"
```

결과: `BUILD SUCCESSFUL`

### Refactor

- `isSystemUser`, `systemDeptOid`, `addSystemDeptRelation`으로 책임을 분리했다.
- 기본 시스템 부서 결정과 관계 생성 호출을 `DefaultHrUserService` 내부에 국소화했다.

## 4. 회귀 검증

### Stage 관련 성공 검증

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrUserServiceTest.add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid" --tests "com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest"
```

결과: `BUILD SUCCESSFUL`

### 기존 실패 확인

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrUserServiceTest" --tests "com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest"
```

결과: `BUILD FAILED`

실패 목록:

- `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromActiveUserStatus`
- `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromLeaveUserStatus`
- `DefaultHrUserServiceTest.add_shouldAllowContractorInitUser`
- `DefaultHrUserServiceTest.edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave`
- `DefaultHrUserServiceTest.edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut`

비고: 위 5건은 `aiworks/todos/todo_20260702.md`에 이미 기록된 기존 `DefaultHrUserServiceTest` 실패 범주와 일치한다. Stage 3 신규 테스트와 `DefaultHrGroupUserServiceTest`는 통과했다.

## 5. 다음 단계

Stage 4에서는 `SYSTEM` 계정 생성 시 기본 시스템 부서가 아닌 명시적 활성 `DEPT`가 지정된 경우 해당 부서로 `orgYn=N` 관계가 생성되는 동작을 검증한다.
