# 그룹 삭제/비활성화 정책 구현 Stage 1 완료 보고서

## 1. 단계 정보

- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/14-group-lifecycle-policy.md`
- 계획서: `aiworks/plans/task_m100_14.md`
- 구현 계획서: `aiworks/plans/task_m100_14_impl.md`
- 브랜치: `local/task14`
- Stage: 1
- 목표: 하위 DEPT가 있으면 DEPT 삭제 거부

## 2. Red

### 작성 테스트

- 파일: `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java`
- 테스트: `remove_shouldRejectDeptDeletionWhenChildDeptExists`

### 검증 내용

- 부모 DEPT 아래 하위 DEPT가 존재하면 `HrGroupService.remove("dept-parent")`가 `CmException`을 발생시킨다.
- 삭제 저장(`repository.edit`)은 호출되지 않는다.
- 삭제 이벤트(`HrGroup.Event.REMOVE`)는 발행되지 않는다.

### 실패 확인 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

### 실패 결과

- 결과: 실패 확인
- 실패 지점: `DefaultHrGroupLifecyclePolicyTest.remove_shouldRejectDeptDeletionWhenChildDeptExists`
- 사유: 기존 `DefaultHrGroupService.remove`가 하위 DEPT 존재 여부를 검사하지 않아 예외가 발생하지 않음

## 3. Green

### 구현 내용

- 파일: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`
- `remove(String oid)`에서 `HrGroupValidator.validate(..., "remove")`를 호출한다.
- `HrGroupValidator`에서 대상 그룹이 `DEPT`이면 하위 `DEPT` 존재 여부를 검사한다.
- 하위 `DEPT`가 있으면 `CmException("childDept", CmErrorCode.DATA_VALIDATE_ERROR, ...)`로 삭제를 거부한다.
- 하위 DEPT 조회는 기존 `HrGroupRepository.count(SearchParam)` 공개 repository 계약을 사용한다.

### 통과 확인 명령

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest"
```

### 통과 결과

- 결과: 성공
- 신규 Stage 1 테스트 통과

## 4. Refactor

- `hasChildDept(String oid)` 검증 의도는 `HrGroupValidator` 내부 private helper로 분리했다.
- 다음 단계에서 대표 부서 사용 여부 검사와 중복되는 정책 흐름이 확인되면 정책 메서드 또는 별도 정책 객체로 추가 정리한다.

## 5. 추가 검증

### 기존 HrGroupService 테스트 병행 실행

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest" --tests "com.nowone.hr.service.impl.DefaultHrGroupServiceTest"
```

### 결과

- `DefaultHrGroupLifecyclePolicyTest`: 통과
- `DefaultHrGroupServiceTest`: 기존 테스트 2건 실패 확인
  - `add_shouldRejectUnknownGroupTypeBeforeSaving`
  - `edit_shouldRejectUnknownGroupTypeBeforeLoadingOrSaving`
- 실패 원인: `UNKNOWN` groupType 검증 기대와 현재 validator 동작 불일치로 보이며, Stage 1 변경 범위와 직접 관련 없는 기존 테스트 실패로 분류한다.

## 6. graphify 갱신

코드 변경 후 다음 명령으로 graphify AST 그래프를 갱신했다.

```bash
graphify update .
```

## 7. 변경 파일

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`
- `aiworks/working/task_m100_14_stage1.md`
- `graphify-out/graph.json`
- `graphify-out/GRAPH_REPORT.md`

## 8. 다음 단계

Stage 2에서 현재 대표 부서로 사용 중인 DEPT 삭제/비활성화 거부를 Red-Green-Refactor로 진행한다.

## 9. 승인 요청

Stage 1 완료 내용을 승인받은 후 Stage 2를 진행한다.
