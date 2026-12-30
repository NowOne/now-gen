# 그룹 삭제/비활성화 정책 구현 Stage 2 완료 보고서

## 1. 단계 정보

- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/14-group-lifecycle-policy.md`
- 계획서: `aiworks/plans/task_m100_14.md`
- 구현 계획서: `aiworks/plans/task_m100_14_impl.md`
- 브랜치: `local/task14`
- Stage: 2
- 목표: 현재 대표 부서로 사용 중인 DEPT 삭제/비활성화 거부

## 2. Red 1: 현재 대표 부서 DEPT 삭제 거부

### 작성 테스트

- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java`
- 테스트: `remove_shouldRejectDeptDeletionWhenCurrentRepresentativeDeptExists`

### 실패 확인

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

### 실패 결과

- 결과: 테스트 실패 확인
- 사유: validator 이관 전에는 현재 대표 부서 사용 여부를 `remove`/`changeUseYn` 흐름에서 검증하지 않았음

## 3. Green 1: 삭제 거부 최소 구현

### 구현 내용

- `HrGroupValidator`에 현재 대표 부서 사용 여부 검증 추가
- `DefaultHrGroupService.remove(String oid)`에서 validator 호출 추가
- 현재 대표 부서로 사용 중이면 `CmException("currentRepresentativeDept", CmErrorCode.DATA_VALIDATE_ERROR, ...)` 발생
- 검증은 기존 `HrGroupUserRepository.count(SearchParam)` 계약을 사용

### 통과 확인

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

- 결과: 성공

## 4. Red 2: 현재 대표 부서 DEPT 비활성화 거부

### 작성 테스트

- 테스트: `changeUseYn_shouldRejectDeptDisableWhenCurrentRepresentativeDeptExists`

### 실패 확인

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

### 실패 결과

- 결과: 테스트 실패 확인
- 사유: 기존 `changeUseYn(oid, "N")` 흐름은 현재 대표 부서 사용 여부를 검사하지 않고 `changeSelfAndChildrenUseYn`을 호출함

## 5. Green 2: 비활성화 거부 최소 구현

### 구현 내용

- `DefaultHrGroupService.changeUseYn(String oid, String useYn)`에서 DEPT를 `useYn=N`으로 변경하기 전 validator를 호출한다.
- `HrGroupValidator`가 현재 대표 부서 사용 여부를 검사한다.
- 현재 대표 부서 사용 중이면 `CmException("currentRepresentativeDept", CmErrorCode.DATA_VALIDATE_ERROR, ...)`를 발생시키고 `repository.changeSelfAndChildrenUseYn` 및 이벤트 발행을 하지 않는다.

### 통과 확인

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

- 결과: 성공

## 6. Refactor

- 삭제와 비활성화에서 중복되던 현재 대표 부서 검증을 `HrGroupValidator.validateNotCurrentRepresentativeDept(HrGroup.DTO dto)` helper로 분리했다.
- Stage 3에서 하위 트리 대표 부서 검사가 추가되면 이 검증 흐름을 트리 정책과 함께 추가 정리할 예정이다.

## 7. 추가 검증

### Stage 2 대상 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

- 결과: 성공

### Adapter 컴파일 검증

```bash
./gradlew :now-hr:now-hr-persistence-jpa:compileJava :now-hr:now-hr-persistence-rest:compileJava :now-hr:now-hr-persistence-rest-controller:compileJava
```

- 결과: 성공

## 8. graphify 갱신

코드 변경 후 다음 명령으로 graphify AST 그래프를 갱신했다.

```bash
graphify update .
```

## 9. 변경 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java`
- `now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java`
- `aiworks/working/task_m100_14_stage2.md`
- `graphify-out/graph.json`
- `graphify-out/GRAPH_REPORT.md`

## 10. 다음 단계

Stage 3에서 부모 DEPT 비활성화 시 하위 트리 대표 부서 사용 여부 검사를 Red-Green-Refactor로 진행한다.

## 11. 승인 요청

Stage 2 완료 내용을 승인받은 후 Stage 3를 진행한다.
