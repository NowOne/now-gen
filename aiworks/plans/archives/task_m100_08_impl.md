# ISSUE-08 구현 계획서: orgYn=N 관계 종료와 OUT 전환 시 관계 정리 구현

## 1. 구현 원칙

- 엄격한 TDD를 적용한다.
- 한 사이클에는 하나의 행동만 검증하는 테스트를 추가한다.
- Red 실패를 확인한 뒤 최소 구현만 수행한다.
- 모든 테스트가 Green인 상태에서만 리팩토링한다.

## 2. 단계 1: 일반 orgYn=N 관계 종료

### 의미 구분

| 상황 | 처리 | 의미 |
|---|---|---|
| 정상 소속을 끝냄 | `endTime` 변경, `useYn=Y` | 정상 이력 |
| 오입력/취소/미래 예약 취소 | `useYn=N`, `updateUser`, `updateTime`만 변경 | 무효 관계 |
| OUT 시 이미 시작된 관계 | `endTime=퇴사시각`, `useYn=Y` | 퇴사 전까지는 정상 이력 |
| OUT 시 미래 예약 관계 | `useYn=N`, `updateUser`, `updateTime`만 변경 | 실제 발생하지 않은 예약 취소 |

### Red

- `terminateAdditionalGroupRelation` 공개 인터페이스를 호출하면 대상 관계의 `endTime`만 종료 시각으로 바꾸고 `useYn = "Y"`를 유지해야 한다는 테스트를 작성한다.

### Green

- `HrGroupUserService`에 종료 메서드를 추가한다.
- `DefaultHrGroupUserService`에서 대상 관계를 조회한 뒤 `endTime`과 `updateUser`만 반영하여 저장한다.

### Refactor

- 종료 대상 검증과 DTO 변경 로직을 읽기 쉬운 보조 메서드로 정리한다.

## 3. 단계 2: OUT 시 이미 시작된 관계 종료

### Red

- `cleanupAdditionalGroupRelationsForOut` 호출 시 `startTime <= outTime < endTime`인 `orgYn=N`, `useYn=Y` 관계가 `endTime = outTime`으로 종료되는 테스트를 작성한다.

### Green

- 사용자 기준 활성 일반 관계 목록을 조회하고 이미 시작된 관계만 종료한다.

### Refactor

- 기간 판정 로직을 반열림 구간 의미에 맞게 정리한다.

## 4. 단계 3: OUT 시 과거 종료 관계 보존

### Red

- `endTime <= outTime`인 과거 관계는 저장 호출이 발생하지 않는 테스트를 작성한다.

### Green

- 과거 종료 관계를 변경 대상에서 제외한다.

### Refactor

- 변경 대상 필터를 의도가 드러나게 분리한다.

## 5. 단계 4: OUT 시 미래 예약 관계 무효화와 이벤트 기록

### Red

- `startTime > outTime`인 미래 예약 관계는 `useYn = "N"`으로 변경되고 미래 예약 무효화 이벤트가 발행되는 테스트를 작성한다.

### Green

- `HrGroupUser.Event`에 미래 예약 무효화 이벤트 타입을 추가한다.
- 서비스에서 미래 예약 무효화 시 이벤트를 발행한다.

### Refactor

- 이벤트 파라미터 구성과 관계 변경 로직을 정리한다.

## 6. 단계 5: 이벤트 이력 기록

### Red

- 미래 예약 무효화 이벤트 수신 시 `ShareHistory`가 저장되는 테스트를 작성한다.

### Green

- `HrGroupUserEventListener`에 미래 예약 무효화 이벤트 처리 분기를 추가한다.

### Refactor

- 기존 대표 부서 변경 이력 처리와 공통 파라미터 접근 로직을 유지하면서 중복을 줄인다.

## 7. 완료 조건

- 이슈 인수 조건을 모두 테스트로 검증한다.
- `./gradlew :now-hr:now-hr-service-default:test`가 통과한다.
- 필요 시 `graphify update .`를 실행해 코드 그래프를 갱신한다.
