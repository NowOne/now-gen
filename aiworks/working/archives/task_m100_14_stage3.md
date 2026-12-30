# 그룹 삭제/비활성화 정책 구현 Stage 3 완료 보고서

## 1. 단계 정보

- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/14-group-lifecycle-policy.md`
- 계획서: `aiworks/plans/task_m100_14.md`
- 구현 계획서: `aiworks/plans/task_m100_14_impl.md`
- 브랜치: `local/task14`
- Stage: 3
- 목표: 부모 DEPT 비활성화 시 하위 트리 대표 부서 사용 여부 검사

## 2. Red

### 작성 테스트

- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java`
- 테스트: `changeUseYn_shouldRejectDeptTreeDisableWhenDescendantRepresentativeDeptExists`

### 검증 내용

- 부모 DEPT 자체는 현재 대표 부서로 사용 중이지 않다.
- 하위 DEPT 트리 중 현재 대표 부서로 사용 중인 DEPT가 있으면 부모 DEPT 비활성화를 거부한다.
- 거부 시 `repository.changeSelfAndChildrenUseYn(...)`과 이벤트 발행은 수행하지 않는다.

### 실패 확인 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

### 실패 결과

- 결과: 테스트 실패 확인
- 사유: validator 이관 전에는 하위 트리 대표 부서 사용 여부를 비활성화 흐름에서 검증하지 않았음

## 3. Green

### 구현 내용

- `DefaultHrGroupService.changeUseYn(String oid, String useYn)`에서 DEPT를 `useYn=N`으로 변경하기 전 validator를 호출한다.
- `HrGroupValidator`에서 하위 트리 대표 부서 사용 여부를 검사한다.
- 하위 트리에서 대표 부서 사용 중이면 `CmException("currentRepresentativeDeptInTree", CmErrorCode.DATA_VALIDATE_ERROR, ...)`로 거부한다.
- 하위 트리 후보 조회는 `HrGroupRepository.list(SearchParam(fullPath LIKE, useYn=Y))`를 사용한다.
- 대표 부서 사용 여부는 `HrGroupUserRepository.count(SearchParam(groupOid IN, orgYn=Y, useYn=Y))`를 사용한다.
- 별도 JPA/REST repository 공개 계약 확장은 추가하지 않았다.

## 4. Refactor

- 현재 대표 부서 자체 검사와 하위 트리 검사를 `HrGroupValidator` 내부 helper로 분리했다.
  - `validateNotCurrentRepresentativeDept(HrGroup.DTO dto)`
  - `validateNoCurrentRepresentativeDeptInTree(HrGroup.DTO dto)`
- Stage 4에서 정상 비활성화 흐름을 추가 검증한 뒤 검증 순서와 명명을 최종 정리할 예정이다.

## 5. 검증

### Stage 3 대상 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

- 결과: 성공

### Adapter 컴파일 검증

```bash
./gradlew :now-hr:now-hr-persistence-jpa:compileJava :now-hr:now-hr-persistence-rest:compileJava :now-hr:now-hr-persistence-rest-controller:compileJava
```

- 결과: 성공

## 6. graphify 갱신

코드 변경 후 다음 명령으로 graphify AST 그래프를 갱신했다.

```bash
graphify update .
```

## 7. 변경 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java`
- `now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupRepository.java`
- `now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java`
- `aiworks/working/task_m100_14_stage3.md`
- `graphify-out/graph.json`
- `graphify-out/GRAPH_REPORT.md`

## 8. 다음 단계

Stage 4에서 하위 트리에 현재 대표 부서 사용이 없으면 부모와 하위 DEPT가 함께 비활성화되는 정상 흐름을 Red-Green-Refactor로 검증한다.

## 9. 승인 요청

Stage 3 완료 내용을 승인받은 후 Stage 4를 진행한다.
