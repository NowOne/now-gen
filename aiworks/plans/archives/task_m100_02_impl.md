# task_m100_02 구현 계획서

## 1. 작업 개요

- 이슈: `ISSUE-02` 메타 검증 레지스트리 구현
- 수행 계획서: `aiworks/plans/task_m100_02.md`
- 작업 브랜치: `local/task02`
- 대상 모듈: `now-hr/now-hr-service-default`

## 2. 구현 범위와 차단 항목

### 2.1 이번에 구현 가능한 범위

- `metaType = plannedDeptOid`인 `HrUserMeta`는 `metaValue`가 존재하는 활성 `DEPT` OID일 때만 저장/수정 허용
- `metaType = managementDeptOid`인 `HrUserMeta`는 `metaValue`가 존재하는 활성 `DEPT` OID일 때만 저장/수정 허용
- 비핵심 `metaType`은 기존 확장 가능 정책을 유지하여 저장/수정 허용
- 메타 검증 레지스트리 모듈과 서비스 진입점 연결 구조 추가

### 2.2 TBD로 남기는 범위

- `metaType = vgPurpose`의 허용 목적 코드 목록은 작업지시자 지시에 따라 TBD로 유지한다.
- 따라서 이번 구현에서는 `vgPurpose`의 실제 목적 코드 검증을 완료하지 않는다.
- `vgPurpose`는 `HrGroupMeta` 핵심 `metaType`으로 인식 가능한 구조만 남기고, 허용 코드 확정 후 별도 Red-Green-Refactor로 구현한다.

> 주의: 이 상태에서는 ISSUE-02 인수 조건 중 “`vgPurpose`는 허용된 목적 코드만 허용”은 완료 처리하지 않는다.

## 3. 구현 원칙

1. TDD 세로 슬라이스를 지킨다.
   - 테스트 1개 작성 → 실패 확인 → 최소 구현 → 통과 확인
2. 테스트는 공개 서비스 동작을 우선 검증한다.
   - `DefaultHrUserMetaService.add/edit()`
   - `DefaultHrGroupMetaService.add/edit()`
3. 검증 실패 시 저장소 호출과 이벤트 발행이 없어야 한다.
4. 검증 실패는 `CmException`과 `CmErrorCode.DATA_VALIDATE_ERROR`로 표현한다.
5. 필드명 진단을 위해 `CmException(String msgNameId, ErrorCode, String[])` 생성자를 사용한다.
6. DB/JPA 직접 의존 없이 서비스 인터페이스인 `HrGroupService`를 통해 부서 존재/활성 여부를 확인한다.

## 4. 메타 검증 레지스트리 설계

### 4.1 신규 모듈 후보

- `now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrMetaValidationRegistry.java`
- `now-hr-service-default/src/main/java/com/nowone/hr/service/validator/DefaultHrMetaValidationRegistry.java`

### 4.2 레지스트리 책임

- `validateUserMeta(HrUserMeta.DTO dto)`
- `validateGroupMeta(HrGroupMeta.DTO dto)`
- 핵심 `metaType`별 검증 선택
- 비핵심 `metaType` 통과

### 4.3 활성 DEPT 검증 기준

`plannedDeptOid`, `managementDeptOid`의 `metaValue`는 다음 조건을 모두 만족해야 한다.

```text
HrGroupService.get(metaValue) != null
groupType == "DEPT"
useYn == "Y"
```

## 5. 구현 단계

### Stage 1. `plannedDeptOid` add 거부 동작 TDD

#### Red

- `DefaultHrUserMetaServiceTest`에 테스트 1개 추가
- 행동: `metaType = plannedDeptOid`, `metaValue`가 존재하지 않는 부서 OID이면 `add()`가 거부한다.
- 기대:
  - `CmException` 발생
  - `HrUserMetaRepository.add(...)` 호출 없음
  - `EventPublisher.publish(...)` 호출 없음

#### Green

- `DefaultHrMetaValidationRegistry` 최소 구현
- `DefaultHrUserMetaService.add()` 진입 시 레지스트리 호출
- `HrGroupService.get(metaValue)`가 `null`이면 거부

#### Refactor

- 핵심 metaKey 상수를 레지스트리 내부에 모은다.
- 테스트 재실행

### Stage 2. 활성 DEPT 조건 TDD

#### Red

- `DefaultHrUserMetaServiceTest`에 테스트를 추가한다.
- 행동: `plannedDeptOid`의 `metaValue`가 존재하지만 `VG`이거나 `useYn = "N"`인 그룹이면 거부한다.

#### Green

- `groupType = "DEPT"`, `useYn = "Y"` 조건을 구현한다.

#### Refactor

- `isActiveDept(HrGroup.DTO group)` 보조 메서드로 정리한다.
- 테스트 재실행

### Stage 3. `managementDeptOid` add/edit 검증 TDD

#### Red

- `DefaultHrUserMetaServiceTest`에 테스트 1개씩 추가한다.
- 행동:
  - `metaType = managementDeptOid` add 시 비활성/비DEPT/미존재 그룹 거부
  - edit 시에도 같은 검증을 저장 전 수행

#### Green

- `DefaultHrUserMetaService.add/edit()` 모두 레지스트리 검증 호출
- `managementDeptOid`를 `plannedDeptOid`와 같은 활성 DEPT 검증 경로에 연결

#### Refactor

- `validateActiveDeptReference(metaType, metaValue)`로 중복 제거
- 테스트 재실행

### Stage 4. 비핵심 metaType 확장성 유지 TDD

#### Red

- `DefaultHrUserMetaServiceTest` 또는 `DefaultHrGroupMetaServiceTest`에 테스트 1개 추가
- 행동: 알 수 없는 비핵심 `metaType`은 검증 레지스트리에서 거부하지 않고 기존 저장 흐름으로 진행한다.

#### Green

- 레지스트리에서 등록되지 않은 `metaType`은 no-op 처리

#### Refactor

- 핵심/비핵심 분기 이름 정리
- 테스트 재실행

### Stage 5. `vgPurpose` TBD 구조 반영

#### Red

- `DefaultHrGroupMetaServiceTest`에 문서화 성격의 테스트를 추가하지 않는다.
- 허용 코드가 미정이므로 실패/성공 조건을 고정하지 않는다.

#### Green

- `DefaultHrGroupMetaService.add/edit()`에 레지스트리 호출 구조를 연결한다.
- 단, `vgPurpose`는 허용 코드 목록 확정 전까지 검증 실패를 발생시키지 않는다.

#### Refactor

- `validateGroupMeta(...)` 메서드에 `vgPurpose` 분기를 위한 명시적 TODO 주석 또는 문서화된 보류 경로를 둔다.
- 테스트 재실행

## 6. 예상 파일 변경

### 테스트

- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserMetaServiceTest.java`
- `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupMetaServiceTest.java`

### 프로덕션 코드

- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java`
- `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java`
- 신규 메타 검증 레지스트리 파일

## 7. 검증 명령

단계별 좁은 검증:

```bash
./gradlew :now-hr:now-hr-service-default:test --tests "*DefaultHrUserMetaServiceTest*"
./gradlew :now-hr:now-hr-service-default:test --tests "*DefaultHrGroupMetaServiceTest*"
```

최종 검증:

```bash
./gradlew :now-hr:now-hr-service-default:test
```

그래프 갱신:

```bash
graphify update .
```

## 8. 완료 기준

이번 구현 계획 기준 완료:

- `plannedDeptOid` 활성 DEPT 검증 완료
- `managementDeptOid` 활성 DEPT 검증 완료
- 비핵심 `metaType` 확장성 유지 확인
- `vgPurpose`는 TBD로 완료 제외 및 후속 작업 필요 사항에 명시

전체 ISSUE-02 완료를 위해 추가로 필요한 결정:

- `vgPurpose` 허용 목적 코드 목록 또는 공통코드 조회 방식 확정

## 9. 승인 요청

본 구현 계획서 승인 후 Stage 1 Red 단계부터 진행한다.
