# task_m100_01 구현 계획서

## 1. 작업 개요

- 이슈: `ISSUE-01` 표준 코드 정책 검증 경계 구현
- 수행 계획서: `aiworks/plans/task_m100_01.md`
- 작업 브랜치: `local/task01`
- 대상 모듈: `now-hr/now-hr-service-default`

## 2. 구현 원칙

1. TDD 세로 슬라이스를 지킨다.
   - 테스트 1개 작성 → 실패 확인 → 최소 구현 → 통과 확인
   - 한 번에 모든 테스트 또는 모든 구현을 작성하지 않는다.
2. 테스트는 공개 서비스 동작을 검증한다.
   - `DefaultHrGroupService.add/edit()`
   - `DefaultHrUserService.add/edit()`
3. 검증 실패 시 저장소와 이벤트 발행으로 진행하지 않아야 한다.
4. 예외는 프로젝트 공통 예외인 `CmException`과 `CmErrorCode.DATA_VALIDATE_ERROR` 사용을 우선한다.
5. `userDivision` 표준 값은 공통 `UserDivision` enum을 source of truth로 사용한다.
6. `userStatus` 표준 값은 `UserStatusType` enum을 source of truth로 사용한다.

## 3. 표준 값 범위

| 구분 | 허용 값 | 근거 |
| --- | --- | --- |
| `groupType` | `DEPT`, `VG` | `now-hr/GLOSSARY.md` |
| `userDivision` (`HrUser.DTO.division`) | `EMPLOYEE`, `CONTRACTOR`, `SYSTEM` | 공통 `UserDivision` |
| `userStatus` | `INIT`, `CHANGE_PW`, `ACTIVE`, `REJECT`, `SLEEPER`, `LEAVE`, `OUT` | `UserStatusType` |

## 4. 구현 단계

### Stage 1. `groupType` 거부 동작 TDD

#### Red

- `DefaultHrGroupServiceTest`에 테스트 1개 추가
- 행동: `HrGroupService.add()`가 알 수 없는 `groupType`을 받으면 거부한다.
- 기대:
  - `CmException` 발생
  - `repository.add(...)` 호출 없음
  - `eventPublisher.publish(...)` 호출 없음

#### Green

- 최소 구현:
  - 표준 코드 검증 모듈을 추가하거나 서비스 내부 최소 검증 메서드를 추가한다.
  - `DefaultHrGroupService.add()` 시작 지점에서 `groupType`을 검증한다.

#### Refactor

- 검증 로직을 서비스 내부에 남기지 않고 작은 검증 모듈로 이동한다.
- 상수 중복이 생기면 검증 모듈 안으로 모은다.
- 테스트 재실행.

### Stage 2. `groupType` 수정 거부 동작 TDD

#### Red

- `DefaultHrGroupServiceTest`에 테스트 1개 추가
- 행동: `HrGroupService.edit()`가 알 수 없는 `groupType`을 받으면 거부한다.
- 기대:
  - `CmException` 발생
  - 변경 전 조회, 저장, 이벤트 발행이 진행되지 않음

#### Green

- `DefaultHrGroupService.edit()` 시작 지점에서 같은 검증 모듈을 호출한다.

#### Refactor

- `add/edit` 공통 호출 위치를 정리한다.
- 테스트 재실행.

### Stage 3. `userDivision` 거부 동작 TDD

#### Red

- `DefaultHrUserServiceTest`에 테스트 1개 추가
- 행동: `HrUserService.add()`가 알 수 없는 `division` 값을 받으면 `userDivision` 정책 위반으로 거부한다.
- 기대:
  - `CmException` 발생
  - `repository.add(...)` 호출 없음
  - `eventPublisher.publish(...)` 호출 없음

#### Green

- 검증 모듈에 공통 `UserDivision` enum 기반 `userDivision` 검증을 추가한다.
- `DefaultHrUserService.add()` 시작 지점에서 호출한다.

#### Refactor

- 테스트명과 메시지에서 도메인 용어 `userDivision`을 유지하되 코드 필드는 기존 DTO 필드명 `division`을 따른다.
- 테스트 재실행.

### Stage 4. `userStatus`/`UserStatusType` 거부 동작 TDD

#### Red

- `DefaultHrUserServiceTest`에 테스트 1개 추가
- 행동: `HrUserService.add()`가 `UserStatusType`에 없는 임의 `userStatus`를 받으면 거부한다.
- 기대:
  - `CmException` 발생
  - `repository.add(...)` 호출 없음
  - `eventPublisher.publish(...)` 호출 없음

#### Green

- 검증 모듈에 `UserStatusType.valueOf(...)` 기반 검증을 추가한다.
- `DefaultHrUserService.add()`에서 `division`, `userStatus`를 함께 검증한다.
- 필요 시 `DefaultHrUserService.edit()`에도 동일 검증을 적용한다.

#### Refactor

- 검증 메서드 이름을 도메인 동작 중심으로 정리한다.
- null/blank 처리 정책은 기존 서비스 기본 동작과 충돌하지 않도록 “값이 있을 때 표준 값 검증”으로 제한한다.
- 테스트 재실행.

## 5. 예상 파일 변경

### 테스트

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java`

### 프로덕션 코드

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java`
- 신규: `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrStandardCodeValidator.java`

## 6. 검증 명령

각 Red/Green/Refactor 단계에서 가능한 한 좁게 실행한다.

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "*DefaultHrGroupServiceTest*"
./gradlew :now-hr:now-hr-service-default:test --tests "*DefaultHrUserServiceTest*"
```

최종 검증:

```bash
./gradlew :now-hr:now-hr-service-default:test
```

코드 수정 후 지식 그래프 갱신:

```bash
graphify update .
```

## 7. 범위 보류 사항

- 핵심 `metaKey`(`plannedDeptOid`, `managementDeptOid`, `vgPurpose`)는 이슈 설명에는 포함되어 있으나 인수 조건에는 직접 검증 항목이 없다. 이번 구현에서는 인수 조건의 `groupType`, `userDivision`, `userStatus`를 우선 완료하고, metaKey 검증은 별도 이슈 또는 후속 단계에서 다룬다.
- DB 제약, GraphQL 입력 검증, REST adapter 검증은 이번 단계 범위가 아니다.

## 8. 승인 요청

본 구현 계획서 승인 후 Stage 1 Red 단계부터 진행한다.
