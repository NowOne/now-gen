# task_m100_12 Stage 2 완료 보고서

## 1. Stage 범위

- Stage: SYSTEM 일반 DEPT 관계 생성 허용 및 기간 모델 적용
- 목표: `SYSTEM` 사용자가 `orgYn=N` 일반 부서 관계로 가입할 수 있고, 해당 관계에 기존 `orgYn=N` 기간 모델이 적용되는 동작을 public service interface 테스트로 고정한다.

## 2. 변경 사항

### 테스트

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
  - `add_shouldAllowSystemUserAdditionalDeptRelationWithPeriodModel` 추가
  - `SYSTEM` 사용자 oid와 시스템 부서 oid를 가진 `orgYn=N` 관계 생성 확인
  - `endTime = null` 입력이 저장 전 `CmConst.Date.END_TIME`으로 정규화되는지 확인
  - `startTime`과 `orgYn=N` 값이 유지되는지 확인

### 프로덕션 코드

- 신규 프로덕션 코드 변경 없음
- 기존 `HrGroupUserService.add(dto)` 경로와 `orgYn=N` 기간 모델이 요구 동작을 이미 만족했다.

## 3. TDD 실행 결과

### Red

신규 테스트 작성 후 실행 결과, 테스트가 실패하지 않고 즉시 통과했다.

- 원인: 기존 `DefaultHrGroupUserService.normalizeAddPeriod` 및 `HrGroupUserValidator`의 `orgYn=N` 검증이 이미 `SYSTEM` 일반 부서 관계를 차단하지 않고 기간 모델을 적용하고 있었다.
- 조치: 신규 기능 구현은 추가하지 않고, 해당 동작을 public service interface 테스트로 고정했다.

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest.add_shouldAllowSystemUserAdditionalDeptRelationWithPeriodModel"
```

결과: `BUILD SUCCESSFUL`

### Green

- 별도 신규 기능 구현 없음
- 기존 구현으로 테스트 통과

### Refactor

- Stage 2 범위에서는 추가 리팩토링 없음
- Stage 1에서 대표 부서 검증 의도 정리는 완료됨

## 4. 회귀 검증

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest"
```

결과: `BUILD SUCCESSFUL`

## 5. 다음 단계

Stage 3에서는 부서가 명시되지 않은 `SYSTEM` 계정에 기본 시스템 부서 `orgYn=N` 관계를 생성하는 공개 interface를 검증한다.
