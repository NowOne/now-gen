# task_m100_03 구현 계획서

## 1. 작업 개요

- 이슈: `ISSUE-03` 대표 부서 지정 최소 경로 구현
- 수행 계획서: `aiworks/plans/task_m100_03.md`
- 작업 브랜치: `local/task03`
- 대상 모듈:
  - `now-hr/now-hr-service`
  - `now-hr/now-hr-service-default`

## 2. 구현 원칙

1. TDD 세로 슬라이스를 지킨다.
   - 테스트 1개 작성 → 실패 확인 → 최소 구현 → 통과 확인
2. 공개 저장 경계는 기존 `HrGroupUserService.add(...)`로 둔다.
3. 대표 부서 정책은 `CmValidator<HrGroupUser.DTO>` 구현체인 `HrGroupUserValidator`에서 검증한다.
4. 기존 대표 부서 무효화, 유일성 보장, 이력 기록은 후속 이슈 범위다.
5. 검증 실패는 `CmException(CmErrorCode.DATA_VALIDATE_ERROR)`로 표현한다.
6. 저장소/JPA 직접 의존 대신 기존 서비스 인터페이스를 우선 사용한다.

## 3. 공개 인터페이스

공통 검증 인터페이스:

```text
now-cm/now-cm-cmm/src/main/java/com/nowone/cm/validator/CmValidator.java
```

메서드:

```java
void validate(T target);
```

서비스 공개 경계:

```java
HrGroupUser.DTO HrGroupUserService.add(HrGroupUser.DTO dto);
```

## 4. 구현 클래스

검증 구현 파일:

```text
now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java
```

의존성:

- `HrUserService`: 사용자 조회 및 `division` 확인
- `HrGroupService`: 그룹 조회 및 `groupType`, `useYn` 확인
- `DefaultHrGroupUserService`: `CmValidator<HrGroupUser.DTO>`를 주입받아 저장 전 검증 실행

저장은 기존 `HrGroupUserService.add(...)`를 사용한다. 이를 통해 기존 `DefaultHrGroupUserService.add(...)`의 OID/startTime 보정 흐름을 유지하면서, 대표 부서 정책만 validator로 분리한다.

## 5. 생성되는 대표 부서 관계

`HrGroupUserService.add(dto)` 성공 시 대표 부서 관계 DTO는 다음 값을 기준으로 검증된다.

| 필드 | 값 |
| --- | --- |
| `userOid` | DTO의 `userOid` |
| `groupOid` | DTO의 `groupOid` |
| `orgYn` | `CmConst.YES` |
| `useYn` | `CmConst.YES` |

`oid`, `startTime` 등 기존 `HrGroupUserService.add(...)`가 보정하는 값은 별도 중복 구현하지 않는다.

`orgYn != CmConst.YES`인 일반 그룹 소속 관계는 이번 대표 부서 정책 검증 대상에서 제외한다.

## 6. 검증 규칙

### 6.1 사용자 검증

- `HrUserService.get(userOid)`가 `null`이면 거부
- `division = SYSTEM`이면 거부
- `division = EMPLOYEE`이면 허용
- `division = CONTRACTOR`이면 허용

### 6.2 그룹 검증

- `HrGroupService.get(deptGroupOid)`가 `null`이면 거부
- `groupType != GroupType.DEPT.name()`이면 거부
- `useYn != CmConst.YES`이면 거부
- `groupType = DEPT`, `useYn = Y`이면 허용

## 7. 구현 단계

### Stage 1. `CmValidator<HrGroupUser.DTO>` 주입 및 EMPLOYEE + 활성 DEPT 성공 경로 TDD

#### Red

- 테스트 파일: `DefaultHrGroupUserServiceTest.java`
- 테스트: `add_shouldCreateRepresentativeDeptForActiveEmployeeAndActiveDept`
- 기대:
  - `HrUserService.get(userOid)` 호출
  - `HrGroupService.get(groupOid)` 호출
  - `HrGroupUserRepository.add(...)` 호출
  - 저장 DTO의 `userOid`, `groupOid`, `orgYn=Y`, `useYn=Y` 확인

#### Green

- `CmValidator<T>` 인터페이스 추가
- `HrGroupUserValidator` 최소 구현
- `DefaultHrGroupUserService`에 `CmValidator<HrGroupUser.DTO>` 주입 및 `add(...)` 저장 전 호출 추가
- EMPLOYEE와 활성 DEPT 성공 경로만 통과

#### Refactor

- `validateRepresentativeDept(...)` 보조 메서드 추출
- 테스트 재실행

### Stage 2. VG 대표 부서 지정 거부 TDD

#### Red

- 테스트: `add_shouldRejectVirtualGroupForRepresentativeDept`
- `groupType = VG`, `useYn=Y`인 그룹을 대표 부서로 지정하면 거부
- `HrGroupUserRepository.add(...)` 호출 없음 확인

#### Green

- `groupType` 검증 추가

#### Refactor

- `validateActiveDept(...)`로 그룹 검증 정리
- 테스트 재실행

### Stage 3. 비활성 DEPT 거부 TDD

#### Red

- 테스트: `add_shouldRejectInactiveDeptForRepresentativeDept`
- `groupType = DEPT`, `useYn=N`이면 거부

#### Green

- `useYn` 검증 추가

#### Refactor

- 그룹 검증 예외 생성 중복 제거
- 테스트 재실행

### Stage 4. SYSTEM 대표 부서 지정 거부 TDD

#### Red

- 테스트: `add_shouldRejectSystemUserForRepresentativeDept`
- `division = SYSTEM`이면 저장 전 거부

#### Green

- 사용자 division 검증 추가

#### Refactor

- `validateRepresentativeDeptUser(...)`로 사용자 검증 정리
- 테스트 재실행

### Stage 5. CONTRACTOR 대표 부서 선택 가능 TDD

#### Red

- 테스트: `add_shouldCreateRepresentativeDeptForContractorAndActiveDept`
- `division = CONTRACTOR`, 활성 DEPT이면 대표 부서 관계 생성

#### Green

- CONTRACTOR 허용 경로 확인 및 필요 최소 수정

#### Refactor

- EMPLOYEE/CONTRACTOR 허용 조건을 명확히 정리
- 테스트 재실행

## 8. 예상 파일 변경

### 신규

- `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/validator/CmValidator.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java`

### 수정

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java`

### 문서

- `aiworks/todos/todo_20260629.md`
- `aiworks/working/task_m100_03_stage1.md`

## 9. 검증 명령

단계별 좁은 검증:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "*DefaultHrGroupUserServiceTest*"
```

최종 검증:

```bash
./gradlew :now-hr:now-hr-service-default:test
```

그래프 갱신:

```bash
graphify update .
```

## 10. 완료 기준

- `EMPLOYEE + 활성 DEPT` 성공 테스트 통과
- `CONTRACTOR + 활성 DEPT` 성공 테스트 통과
- `VG` 거부 테스트 통과
- `비활성 DEPT` 거부 테스트 통과
- `SYSTEM` 거부 테스트 통과
- 기존 `now-hr-service-default` 테스트 통과

## 11. 승인 요청

본 구현 계획서 승인 후 Stage 1 Red 단계부터 진행한다.
