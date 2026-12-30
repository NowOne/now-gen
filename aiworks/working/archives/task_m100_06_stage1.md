# ISSUE-06 Stage 1 완료 보고서

## 1. 단계 범위

- `HrGroupUser.orgYn = "N"` Additional Group Relation 기간 검증 구현
- `HrGroupUser.orgYn = "Y"` Representative Department Relation 최대 기간 정규화 구현
- `add/edit` 공개 경로에 동일 기간 정책 적용

## 2. TDD 진행 내역

### Red 1

- 테스트: `add_shouldRejectAdditionalGroupRelationWithoutStartTime`
- 실패 원인: 기존 `add`가 `startTime == null`을 `CmConst.Date.START_TIME`으로 보정하고 저장함

### Green 1

- `HrGroupUserValidator`에 `orgYn=N && startTime == null` 저장 거부 추가
- 단독 테스트 통과

### Red 2

- 테스트: `add_shouldRejectAdditionalGroupRelationWhenStartTimeEqualsEndTime`
- 실패 원인: 기존 구현이 `startTime >= endTime`을 거부하지 않음

### Green 2

- `HrGroupUserValidator`에 `orgYn=N` 기간 순서 검증 추가
- `endTime == CmConst.Date.START_TIME`은 무기한 정규화 입력으로 보고 순서 검증 전 허용
- 단독 테스트 통과

### Red 3

- 테스트: `add_shouldNormalizeRepresentativeDeptRelationToMaxPeriod`
- 실패 원인: 기존 구현이 `orgYn=Y` 입력 기간 `100/200`을 덮어쓰지 않음

### Green 3

- `DefaultHrGroupUserService.add`에서 `orgYn=Y`를 `START_TIME/END_TIME`으로 정규화
- 단독 테스트 통과

### Red 4

- 테스트: `edit_shouldRejectAdditionalGroupRelationWithoutStartTime`
- 실패 원인: 기존 `edit`의 `orgYn=N` 경로가 validator 없이 바로 저장함

### Green 4

- `DefaultHrGroupUserService.edit`의 `orgYn=N` 경로에 validator 적용
- 단독 테스트 통과

### Red 5

- 테스트: `edit_shouldNormalizeRepresentativeDeptRelationToMaxPeriod`
- 실패 원인: 기존 `edit`의 `orgYn=Y` 경로가 입력 기간을 그대로 저장함

### Green 5 / Refactor

- `DefaultHrGroupUserService.normalizeAddPeriod`, `normalizeEditPeriod` 도입
- `add/edit` 저장 전 기간 정책 분리
- 기존 대표 부서 변경 테스트 fixture를 새 기간 정책에 맞게 조정

### Feedback 1

- 작업지시자 피드백: `edit`일 경우 `end_time == null`은 수정하지 않고 null 그대로 전달
- Red: `edit_shouldKeepAdditionalGroupRelationNullEndTimeBeforeSaving` 실패 확인
- Green: `normalizeEditPeriod`에서 `orgYn=N`은 `endTime`을 정규화하지 않도록 수정

## 3. 구현 결과

- `orgYn=N`
  - `startTime` 필수
  - 생성 시 `endTime == null || endTime == CmConst.Date.START_TIME`이면 `CmConst.Date.END_TIME`으로 정규화
  - 수정 시 `endTime == null`은 null 그대로 전달
  - `startTime >= endTime` 저장 거부
- `orgYn=Y`
  - 입력 기간과 무관하게 `startTime = CmConst.Date.START_TIME`, `endTime = CmConst.Date.END_TIME`으로 저장
- `add/edit` 모두 동일 정책 적용

## 4. 변경 파일

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- `aiworks/todos/todo_20260630.md`
- `aiworks/plans/task_m100_06.md`
- `aiworks/plans/task_m100_06_impl.md`

## 5. 검증 결과

### 통과

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
```

- 결과: 성공
- 대상 테스트: 15개 통과

### 참고: 모듈 전체 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test
```

- 결과: 실패
- 실패 테스트: `DefaultHrGroupServiceTest`, `DefaultHrUserMetaServiceTest`, `DefaultHrUserServiceTest` 등 변경 대상 외 기존 테스트 16개
- `DefaultHrGroupUserServiceTest`는 전체 실행 중 통과함

### graphify

```bash
graphify update .
```

- 결과: 성공
- `graphify-out/graph.json`, `graphify-out/GRAPH_REPORT.md` 갱신됨

## 6. 승인 요청

Stage 1 결과 승인 후 다음 단계 진행 또는 커밋을 진행한다.
