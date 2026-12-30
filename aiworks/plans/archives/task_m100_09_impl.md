# ISSUE-09 구현 계획서: 사용자 상태 전환 정책 레지스트리 구현

## 1. 구현 원칙

- 엄격한 TDD를 적용한다.
- 한 번에 하나의 행동만 테스트하고, 실패를 확인한 뒤 최소 구현한다.
- 테스트는 공개 인터페이스인 `HrUserService.add/edit` 동작 중심으로 작성한다.

## 2. 단계 1: `UserStatusType.valid → useYn` 파생

### Red

- `ACTIVE` 사용자를 등록하면 저장 DTO의 `useYn`이 `Y`가 되는 테스트를 작성한다.
- `LEAVE` 또는 `OUT` 사용자를 저장하면 `useYn`이 `N`이 되는 테스트를 작성한다.

### Green

- `DefaultHrUserService`에 상태 정책 정규화 로직을 추가한다.

### Refactor

- `deriveUseYn` 같은 의도가 드러나는 보조 메서드로 분리한다.

## 3. 단계 2: INIT 허용 조건

### Red

- `EMPLOYEE + INIT`, `CONTRACTOR + INIT`은 허용되고 `SYSTEM + INIT`은 거부되는 테스트를 작성한다.

### Green

- `HrUserValidator` 또는 상태 정책에서 `SYSTEM + INIT`을 거부한다.

### Refactor

- 사용자 구분/상태 검증을 `UserDivisionType`, `UserStatusType` 기준으로 명확히 분리한다.

## 4. 단계 3: LEAVE 전환 효과

### Red

- `ACTIVE → LEAVE` 수정 시 그룹 관계 정리 서비스가 호출되지 않고 저장 DTO의 `useYn=N`인 테스트를 작성한다.

### Green

- `LEAVE`는 관계 정리를 수행하지 않도록 상태 전환 효과를 구현한다.

## 5. 단계 4: OUT 전환 효과

### Red

- `ACTIVE → OUT` 수정 시 `HrGroupUserService.cleanupForOut(userOid, outTime, updateUser)`가 호출되는 테스트를 작성한다.

### Green

- `DefaultHrUserService`에 `HrGroupUserService` 의존성을 추가하고 OUT 전환 후 정리를 호출한다.

### Refactor

- 전환 감지와 전환 효과 적용 메서드를 분리한다.

## 6. 완료 조건

- ISSUE-09 인수 조건이 테스트로 검증된다.
- `DefaultHrUserServiceTest`가 통과한다.
- ISSUE-08 관련 테스트도 회귀 없이 통과한다.
