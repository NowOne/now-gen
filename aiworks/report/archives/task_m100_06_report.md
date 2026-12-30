# ISSUE-06 orgYn=N 기간 모델 생성/수정 검증 최종 보고서

## 1. 작업 개요

- 프로젝트: `now-hr`
- 이슈: `aiworks/scratch/now-hr-domain-rules/issues/06-groupuser-period-model.md`
- 브랜치: `local/task06`
- 목표: `HrGroupUser` 사용자-그룹 관계에서 `orgYn=N` 기간 모델 검증과 `orgYn=Y` 기간 정규화 정책을 구현한다.

## 2. 최종 정책

### `orgYn=N` Additional Group Relation

- `startTime`은 필수다.
- 생성(`add`) 시 `endTime == null` 또는 `endTime == CmConst.Date.START_TIME`이면 `CmConst.Date.END_TIME`으로 정규화한다.
- 수정(`edit`) 시 `endTime == null`은 null 그대로 저장 경계에 전달한다.
- `endTime`이 실제 값이면 `startTime < endTime`이어야 한다.
- `startTime >= endTime`은 저장을 거부한다.

### `orgYn=Y` Representative Department Relation

- 생성/수정 모두 입력 기간과 무관하게 최대 기간으로 저장한다.
- 저장 전 최종 값:
  - `startTime = CmConst.Date.START_TIME`
  - `endTime = CmConst.Date.END_TIME`

## 3. 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- `aiworks/todos/todo_20260630.md`
- `aiworks/plans/task_m100_06.md`
- `aiworks/plans/task_m100_06_impl.md`
- `aiworks/working/task_m100_06_stage1.md`

## 4. TDD 결과

추가/갱신된 주요 행동 테스트:

- `add_shouldRejectAdditionalGroupRelationWithoutStartTime`
- `add_shouldRejectAdditionalGroupRelationWhenStartTimeEqualsEndTime`
- `add_shouldNormalizeOpenEndedAdditionalGroupRelationEndTime`
- `add_shouldNormalizeRepresentativeDeptRelationToMaxPeriod`
- `edit_shouldRejectAdditionalGroupRelationWithoutStartTime`
- `edit_shouldKeepAdditionalGroupRelationNullEndTimeBeforeSaving`
- `edit_shouldNormalizeRepresentativeDeptRelationToMaxPeriod`

## 5. 검증 결과

### 변경 대상 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
```

- 결과: 성공
- 대상 테스트: 15개 통과

### 모듈 전체 테스트 참고

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 결과: 실패
- 실패 범위: 변경 대상 외 기존 `DefaultHrGroupServiceTest`, `DefaultHrUserMetaServiceTest`, `DefaultHrUserServiceTest` 등 16개
- 변경 대상 `DefaultHrGroupUserServiceTest`는 통과

### graphify

```bash
graphify update .
```

- 결과: 성공

## 6. 남은 사항

- 동일 `user + group + orgYn=N + useYn=Y` 기간 overlap 금지는 `ISSUE-07` 범위로 남긴다.
- 표준 코드 정책 기반 검증은 선행 이슈 `01-standard-code-policy.md` 범위로 남긴다.

## 7. 승인 요청

최종 보고서 승인 후 작업 커밋을 진행한다.
