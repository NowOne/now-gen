# ISSUE-07 Stage 1 완료 보고서

## 1. 단계 범위

- 동일 `userOid + groupOid + orgYn=N + useYn=Y` Additional Group Relation 기간 overlap 방지 구현
- `add/edit` 저장 전 overlap 검증 적용
- 수정 시 자기 자신 row 제외
- 충돌 관계 oid를 예외 인자에 포함

## 2. TDD 진행 내역

### Red 1

- 테스트: `add_shouldRejectOverlappingActiveAdditionalGroupRelation`
- 실패 원인: 기존 `add`가 후보 조회 없이 중복 기간을 저장함

### Green 1

- `DefaultHrGroupUserService.validateNoPeriodOverlap` 추가
- `add` 저장 전 동일 user/group 활성 `orgYn=N` 후보 조회 및 overlap 검사 적용

### Red/Green 2

- 테스트: `add_shouldAllowAdjacentAdditionalGroupRelationPeriod`
- 결과: 반열림 조건(`existingStart < targetEnd && targetStart < existingEnd`) 기준으로 인접 기간 허용 확인

### Red 3

- 테스트: `add_shouldIgnoreInactiveAdditionalGroupRelationWhenCheckingOverlap`
- 실패 원인: repository 후보 목록에 비활성 관계가 포함되면 overlap으로 처리함

### Green 3

- 후보 검사 시 `useYn=Y`가 아닌 후보를 방어적으로 제외

### Red 4

- 테스트: `edit_shouldIgnoreSelfWhenCheckingAdditionalGroupRelationOverlap`
- 실패 원인: `edit` 경로에서 overlap 후보 조회가 실행되지 않음

### Green 4

- `edit` 저장 전 overlap 검사 적용
- 동일 `oid` 후보는 자기 자신으로 제외

### Red/Green 5

- 테스트: `edit_shouldRejectOverlapWithDifferentAdditionalGroupRelation`
- 결과: 다른 row와 overlap 발생 시 저장 거부 확인

### Red/Green 6

- 테스트: `add_shouldIncludeConflictRelationOidWhenRejectingOverlap`
- 결과: `CmException.getMsgArgs()[2]`에 충돌 관계 oid 포함 확인

## 3. 구현 결과

- overlap 판정 기준:

```text
existingStart < targetEnd && targetStart < existingEnd
```

- `endTime == null` 또는 `endTime == CmConst.Date.START_TIME`은 overlap 판정 시 `CmConst.Date.END_TIME`으로 해석
- 검사 대상은 활성 Additional Group Relation(`orgYn=N`, `useYn=Y`)으로 제한
- `orgYn=Y`는 overlap 검사 제외
- `edit`에서는 동일 `oid` 후보 제외
- overlap 발생 시 자동 조정 없이 `CmException` 발생

## 4. 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserPeriodOverlapTest.java`
- `aiworks/todos/todo_20260630.md`
- `aiworks/plans/task_m100_07.md`
- `aiworks/plans/task_m100_07_impl.md`

## 5. 검증 결과

### 통과

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "*.HrGroupUserPeriodOverlapTest"
```

- 결과: 성공

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
```

- 결과: 성공

### graphify

```bash
graphify update .
```

- 결과: 성공

## 6. 승인 요청

Stage 1 결과 승인 후 최종 보고서 작성 또는 추가 피드백을 반영한다.
