# ISSUE-07 orgYn=N 기간 중복 방지 구현 계획서

## 1. 구현 원칙

- 엄격한 TDD Red → Green → Refactor 순서를 지킨다.
- 테스트는 `DefaultHrGroupUserService.add/edit` 공개 동작을 통해 검증한다.
- 내부 repository 구현이나 DB 쿼리 세부가 아니라, 저장 거부/허용 및 repository 호출 여부를 검증한다.
- 기간 overlap 판정은 `[startTime, endTime)` 반열림 구간 기준으로 한다.

## 2. 구현 방향

### 2.1 검사 대상

다음 조건을 모두 만족하는 기존 `HrGroupUser` 후보만 overlap 대상으로 본다.

- `userOid` 동일
- `groupOid` 동일
- `orgYn = CmConst.NO`
- `useYn = CmConst.YES`

`orgYn=Y` Representative Department Relation은 overlap 검사를 하지 않는다.

### 2.2 후보 조회

`HrGroupUserRepository.list(SearchParam)`를 사용한다.

```java
SearchParam sp = SearchParam.builder()
    .addColumn("userOid", dto.getUserOid())
    .addColumn("groupOid", dto.getGroupOid())
    .addColumn("orgYn", CmConst.NO)
    .addColumn("useYn", CmConst.YES)
    .build();
```

조회된 후보는 서비스 내부에서 기간 overlap을 판정한다.

### 2.3 overlap 판정

```text
existingStart < targetEnd && targetStart < existingEnd
```

- `endTime == null` 또는 `endTime == CmConst.Date.START_TIME`은 판정 시 `CmConst.Date.END_TIME`으로 해석한다.
- `startTime`은 `ISSUE-06` 검증으로 필수 보장된다.
- `edit`에서는 `candidate.oid == target.oid`이면 자기 자신으로 보고 제외한다.

### 2.4 예외

기존 검증 스타일에 맞춰 `CmException`과 `CmErrorCode.DATA_VALIDATE_ERROR`를 사용한다.

충돌 관계 정보는 예외 파라미터에 포함한다.

후보:

```java
throw new CmException("periodOverlap", CmErrorCode.DATA_VALIDATE_ERROR,
    new String[] { dto.getUserOid(), dto.getGroupOid(), conflict.getOid() });
```

## 3. 변경 파일

- 테스트 신규:
  - `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserPeriodOverlapTest.java`
- 프로덕션 코드:
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`

## 4. 단계별 TDD 계획

### Stage 1. Red: add 완전 중복 기간 저장 거부

- 테스트명: `add_shouldRejectOverlappingActiveAdditionalGroupRelation`
- 기존 후보: `[100, 200)`, `useYn=Y`, 동일 user/group, `orgYn=N`
- 신규 입력: `[100, 200)`
- 기대:
  - `CmException` 발생
  - `repository.add` 미호출
- 예상 실패:
  - 현재 구현은 후보 조회 없이 저장한다.

### Stage 2. Green: add overlap 최소 구현

- `add`에서 `orgYn=N && useYn=Y`이면 후보 조회 후 overlap 검사
- 첫 충돌 발견 시 예외 발생
- Stage 1 테스트만 통과시키는 최소 구현

### Stage 3. Red: 반열림 인접 기간 허용

- 테스트명: `add_shouldAllowAdjacentAdditionalGroupRelationPeriod`
- 기존 후보: `[150, 200)`
- 신규 입력: `[100, 150)`
- 기대:
  - 저장 허용
  - `repository.add` 호출

### Stage 4. Green: 반열림 overlap 조건 확정

- overlap 조건을 `existingStart < targetEnd && targetStart < existingEnd`로 구현/정리

### Stage 5. Red: useYn=N 후보 제외

- 테스트명: `add_shouldIgnoreInactiveAdditionalGroupRelationWhenCheckingOverlap`
- 기존 후보: `[100, 200)`, `useYn=N`
- 신규 입력: `[100, 200)`, `useYn=Y`
- 기대:
  - 저장 허용

### Stage 6. Green: 활성 후보만 검사

- SearchParam 조건에 `useYn=Y`를 포함하고, 테스트 fixture에서도 후보 목록 내 비활성 후보를 무시하도록 방어 필터를 둔다.

### Stage 7. Red: edit 자기 자신 제외

- 테스트명: `edit_shouldIgnoreSelfWhenCheckingAdditionalGroupRelationOverlap`
- 기존 후보: 동일 `oid`, `[100, 200)`
- 수정 입력: 동일 `oid`, `[100, 200)`
- 기대:
  - 저장 허용
  - `repository.edit` 호출

### Stage 8. Green: edit 자기 자신 제외 구현

- 후보 검사 시 `dto.oid`와 `candidate.oid`가 같으면 제외

### Stage 9. Red: edit 다른 row overlap 거부

- 테스트명: `edit_shouldRejectOverlapWithDifferentAdditionalGroupRelation`
- 기존 후보: 다른 `oid`, `[150, 250)`
- 수정 입력: `[100, 200)`
- 기대:
  - `CmException` 발생
  - `repository.edit` 미호출

### Stage 10. Green: edit overlap 검사 적용

- `edit` 경로에도 add와 같은 후보 조회/검사 적용

### Stage 11. Red: 충돌 관계 정보 포함

- 테스트명: `add_shouldIncludeConflictRelationOidWhenRejectingOverlap`
- 기대:
  - 발생한 `CmException`에서 충돌 후보 oid를 확인할 수 있음

### Stage 12. Green: 예외 파라미터 정리

- 충돌 후보의 `oid`를 예외 파라미터에 포함

### Stage 13. Refactor

- helper 후보:
  - `validateNoPeriodOverlap(HrGroupUser.DTO dto, boolean excludeSelf)`
  - `activeAdditionalGroupRelationCandidates(HrGroupUser.DTO dto)`
  - `overlaps(HrGroupUser.DTO a, HrGroupUser.DTO b)`
  - `effectiveEndTime(HrGroupUser.DTO dto)`
- 테스트 fixture helper 정리
- 대상 테스트 전체 재실행

## 5. 검증 명령

각 Red/Green 사이클:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "*.HrGroupUserPeriodOverlapTest"
```

회귀 확인:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
```

그래프 갱신:

```bash
graphify update .
```

## 6. 승인 요청

본 구현 계획서 승인 후 Stage 1 Red 테스트 작성과 실패 확인을 시작한다.
