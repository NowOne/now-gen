# task_m100_12 Stage 1 완료 보고서

## 1. Stage 범위

- Stage: SYSTEM 대표 부서 관계 생성 거부
- 목표: `SYSTEM` 사용자가 `orgYn=Y` 대표 부서 관계를 생성하려 하면 `HrGroupUserService.add(dto)` 호출이 거부되는 동작을 public service interface 테스트로 고정한다.

## 2. 변경 사항

### 테스트

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
  - `add_shouldRejectSystemUserRepresentativeDeptRelation` 추가
  - `SYSTEM + orgYn=Y` 입력에서 `CmException` 발생 확인
  - 대표 부서 무효화 및 저장 repository 호출이 발생하지 않음을 확인

### 프로덕션 코드

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java`
  - 기존 대표 부서 검증 동작을 유지하면서 사용자 검증과 그룹 검증을 분리
  - `isSystemUser`로 `SYSTEM` 대표 부서 금지 의도를 명확화

## 3. TDD 실행 결과

### Red

신규 테스트 작성 후 실행 결과, 테스트가 실패하지 않고 즉시 통과했다.

- 원인: 기존 `HrGroupUserValidator.validateRepresentativeDept`에 이미 `SYSTEM + orgYn=Y` 거부 동작이 구현되어 있었다.
- 조치: 신규 기능 구현은 추가하지 않고, 해당 동작을 public service interface 테스트로 고정했다.

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest.add_shouldRejectSystemUserRepresentativeDeptRelation"
```

결과: `BUILD SUCCESSFUL`

### Green

- 별도 신규 기능 구현 없음
- 기존 구현으로 테스트 통과

### Refactor

- 대표 부서 사용자 검증과 대표 부서 그룹 검증을 분리했다.
- 리팩토링 후 동일 테스트를 재실행했다.

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest.add_shouldRejectSystemUserRepresentativeDeptRelation"
```

결과: `BUILD SUCCESSFUL`

## 4. 회귀 검증

실행 명령:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest"
```

결과: `BUILD SUCCESSFUL`

## 5. 다음 단계

Stage 2에서는 `SYSTEM + orgYn=N` 일반 `DEPT` 관계 생성 허용과 기간 모델 적용을 하나의 public service interface 테스트로 검증한다.
