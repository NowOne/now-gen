# ISSUE-06 orgYn=N 기간 모델 생성/수정 검증 구현 계획서

## 1. 구현 원칙

- TDD Red → Green → Refactor 순서를 엄격히 지킨다.
- 한 번에 모든 테스트를 작성하지 않고, 하나의 행동 테스트를 실패시킨 뒤 해당 테스트만 통과시키는 최소 구현을 한다.
- 테스트는 `HrGroupUserService.add/edit` 공개 동작을 통해 검증한다.
- 내부 구현 세부보다 저장 거부 예외와 repository에 전달되는 최종 `HrGroupUser.DTO`를 관찰한다.
- `now-hr/GLOSSARY.md`의 도메인 용어를 유지한다.

## 2. 확정 정책

### 2.1 Additional Group Relation (`orgYn = "N"`)

- `startTime`은 필수다.
- 생성(`add`) 시 `endTime == null` 또는 `endTime == CmConst.Date.START_TIME`이면 `CmConst.Date.END_TIME`으로 정규화한다.
- 수정(`edit`) 시 `endTime == null`은 null 그대로 저장 경계에 전달한다.
- 정규화 후 기간은 `[startTime, endTime)` 반열림 구간으로 본다.
- `startTime >= endTime`이면 저장을 거부한다.
- DEPT와 VG 모두 `orgYn = "N"` 관계로 허용한다.

### 2.2 Representative Department Relation (`orgYn = "Y"`)

- 입력된 기간 값과 무관하게 항상 최대 기간으로 정규화한다.
- 저장 전 최종 값:
  - `startTime = CmConst.Date.START_TIME`
  - `endTime = CmConst.Date.END_TIME`
- 기존 대표 부서 검증과 대표 부서 변경 이벤트 정책은 유지한다.

## 3. 변경 파일

- 테스트:
  - `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`
- 프로덕션 코드:
  - `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
  - 필요 시 `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java`

## 4. 구현 구조

`DefaultHrGroupUserService`에 저장 전 기간 정책을 적용하는 작은 내부 메서드를 둔다.

후보 메서드:

```java
private HrGroupUser.DTO normalizeAndValidatePeriod(HrGroupUser.DTO dto)
```

역할:

- `orgYn = "Y"`이면 대표 부서 관계 최대 기간 DTO 반환
- `orgYn = "N"`이면 추가 그룹 관계 기간 필수/정규화/순서 검증 후 DTO 반환
- 그 외 값은 현재 이슈 범위 밖이므로 기존 동작을 최대한 유지하되, 표준 코드 정책 검증은 `ISSUE-01`에서 다룬다.

적용 위치:

- `add`: 기존 validator 호출 이후, 대표 부서 변경/저장 전 최종 DTO를 정규화한다.
- `edit`: 대표 부서 관계는 최대 기간으로 정규화하되, 추가 그룹 관계의 `endTime == null`은 null 그대로 전달한다.

## 5. 단계별 TDD 계획

### Stage 1. Red: `orgYn=N` 생성 시 `startTime` 필수

- 테스트명 후보: `add_shouldRejectAdditionalGroupRelationWithoutStartTime`
- 입력:
  - `orgYn = "N"`
  - `startTime = null`
  - `endTime = null`
- 기대:
  - 예외 발생
  - `repository.add(...)` 호출 없음
- 예상 실패:
  - 현재 구현은 `startTime`을 `CmConst.Date.START_TIME`으로 보정하고 저장한다.

### Stage 2. Green: `orgYn=N` startTime 필수 최소 구현

- `orgYn = "N"`이고 `startTime == null`이면 `CmException` 또는 기존 검증 계층에서 사용하는 검증 예외를 던진다.
- 해당 테스트만 통과시킨다.

### Stage 3. Red: `orgYn=N` 생성 시 `endTime` 기본값 정규화

- 테스트명 후보: `add_shouldNormalizeOpenEndedAdditionalGroupRelationEndTime`
- 입력:
  - `orgYn = "N"`
  - `startTime = 100L`
  - `endTime = null`
- 기대:
  - repository에 전달되는 DTO의 `endTime = CmConst.Date.END_TIME`
  - `startTime = 100L` 유지

추가 Red는 별도 사이클로 `endTime = CmConst.Date.START_TIME`도 검증한다.

### Stage 4. Green: `orgYn=N` endTime 정규화 최소 구현

- `endTime == null || endTime.equals(CmConst.Date.START_TIME)`이면 `CmConst.Date.END_TIME`으로 변경한다.
- `orgYn = "N"`에만 적용한다.

### Stage 5. Red: `orgYn=N` 반열림 구간 순서 검증

- 테스트명 후보:
  - `add_shouldRejectAdditionalGroupRelationWhenStartTimeEqualsEndTime`
  - 후속 사이클: `add_shouldRejectAdditionalGroupRelationWhenStartTimeAfterEndTime`
- 입력:
  - `startTime = 200L`
  - `endTime = 200L`
- 기대:
  - 예외 발생
  - repository 저장 없음

### Stage 6. Green: 기간 순서 검증 최소 구현

- 정규화 후 `startTime >= endTime`이면 저장을 거부한다.

### Stage 7. Red: `orgYn=Y` 생성 시 최대 기간 정규화

- 테스트명 후보: `add_shouldNormalizeRepresentativeDeptRelationToMaxPeriod`
- 입력:
  - `orgYn = "Y"`
  - `startTime = 100L`
  - `endTime = 200L`
  - 유효한 EMPLOYEE 사용자와 활성 DEPT 그룹 fixture
- 기대:
  - repository에 전달되는 DTO의 `startTime = CmConst.Date.START_TIME`
  - repository에 전달되는 DTO의 `endTime = CmConst.Date.END_TIME`
  - 기존 대표 부서 검증은 유지

### Stage 8. Green: `orgYn=Y` 최대 기간 정규화 최소 구현

- 대표 부서 관계는 입력 기간과 무관하게 `START_TIME/END_TIME`으로 덮어쓴다.
- 기존 대표 부서 중복 시 무효화 정책은 유지한다.

### Stage 9. Red: `edit` 경로 동일 정책 적용

- 테스트명 후보:
  - `edit_shouldNormalizeAdditionalGroupRelationPeriodBeforeSaving`
  - `edit_shouldNormalizeRepresentativeDeptRelationToMaxPeriod`
- 기대:
  - `edit`에서도 `add`와 동일한 정규화/검증이 적용된다.
  - `orgYn=N`의 `startTime` 누락과 잘못된 기간은 저장 거부된다.
  - `orgYn=N`의 `endTime=null`은 수정 시 null 그대로 repository에 전달된다.

### Stage 10. Green: `edit` 공통 정책 적용

- `edit` 저장 전 수정 전용 기간 정책을 적용한다.
- 대표 부서 변경 여부 판단은 정규화된 DTO 기준으로 수행한다.

### Stage 11. Refactor

- 테스트 fixture helper를 최소한으로 정리한다.
- 기간 정책 메서드명을 도메인 의미에 맞게 정리한다.
- `add/edit`의 중복 정규화 흐름을 줄인다.
- 리팩토링 후 대상 테스트를 재실행한다.

## 6. 검증 명령

각 Red/Green 사이클에서 대상 테스트 단독 실행:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest
```

최종 검증:

```bash
./gradlew :now-hr:now-hr-service-default:test
```

그래프 갱신:

```bash
graphify update .
```

## 7. 승인 요청

본 구현 계획서 승인 후 Stage 1 Red 테스트 작성과 실패 확인을 시작한다.
