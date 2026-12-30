# ISSUE-07 orgYn=N 기간 중복 방지 최종 보고서

## 1. 작업 개요

- 프로젝트: `now-hr`
- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/07-groupuser-period-overlap.md`
- 브랜치: `local/task07`
- 목표: 동일 `user + group`의 활성 `orgYn=N` Additional Group Relation 기간 overlap을 저장 전에 거부한다.

## 2. 최종 정책

- 검사 대상은 동일 `userOid + groupOid + orgYn=N + useYn=Y` 관계다.
- 과거/현재/미래 예약 전체를 대상으로 검사한다.
- 기간은 `[startTime, endTime)` 반열림 구간이다.
- overlap 조건:

```text
existingStart < targetEnd && targetStart < existingEnd
```

- `endTime == null` 또는 `endTime == CmConst.Date.START_TIME`은 overlap 판정 시 `CmConst.Date.END_TIME`으로 해석한다.
- `edit`에서는 동일 `oid` 후보를 자기 자신으로 보고 제외한다.
- overlap 발생 시 자동 조정하지 않고 `CmException`으로 저장을 거부한다.
- 충돌 관계 `oid`는 `CmException.msgArgs[2]`에 포함한다.

## 3. 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserPeriodOverlapTest.java`
- `aiworks/todos/todo_20260630.md`
- `aiworks/plans/task_m100_07.md`
- `aiworks/plans/task_m100_07_impl.md`
- `aiworks/working/task_m100_07_stage1.md`

## 4. TDD 결과

추가된 주요 행동 테스트:

- `add_shouldRejectOverlappingActiveAdditionalGroupRelation`
- `add_shouldAllowAdjacentAdditionalGroupRelationPeriod`
- `add_shouldIgnoreInactiveAdditionalGroupRelationWhenCheckingOverlap`
- `edit_shouldIgnoreSelfWhenCheckingAdditionalGroupRelationOverlap`
- `edit_shouldRejectOverlapWithDifferentAdditionalGroupRelation`
- `add_shouldIncludeConflictRelationOidWhenRejectingOverlap`

## 5. 검증 결과

### 변경 대상 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "*.HrGroupUserPeriodOverlapTest"
```

- 결과: 성공

### 회귀 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
```

- 결과: 성공

### graphify

```bash
graphify update .
```

- 결과: 성공

## 6. 남은 사항

- 다중 인스턴스 환경의 분산 lock 또는 DB lock은 이번 범위에서 제외했다.
- 전체 `now-hr-service-default:test`의 기존 타 테스트 실패는 ISSUE-07 변경 범위 밖이다.

## 7. 승인 요청

최종 보고서 승인 후 작업 커밋을 진행한다.
