# task_m100_02 Stage 1 완료 보고서

## 1. 단계 개요

- 이슈: `ISSUE-02` 메타 검증 레지스트리 구현
- 브랜치: `local/task02`
- 수행 계획서: `aiworks/plans/task_m100_02.md`
- 구현 계획서: `aiworks/plans/task_m100_02_impl.md`
- 대상 모듈: `now-hr/now-hr-service-default`

## 2. 완료 내용

### 2.1 메타 검증 레지스트리 구조 추가

- 신규 파일:
  - `HrMetaValidationRegistry.java`
  - `DefaultHrMetaValidationRegistry.java`
- 책임:
  - `validateUserMeta(HrUserMeta.DTO dto)`
  - `validateGroupMeta(HrGroupMeta.DTO dto)`
- `metaType`을 핵심 metaKey로 판단하고, `metaValue`를 검증 대상 값으로 사용한다.

### 2.2 `plannedDeptOid` 검증

`HrUserMeta.metaType = "plannedDeptOid"`인 경우 `metaValue`가 다음 조건을 모두 만족해야 저장/수정된다.

- `HrGroupService.get(metaValue)`로 조회 가능
- `groupType = "DEPT"`
- `useYn = "Y"`

### 2.3 `managementDeptOid` 검증

`HrUserMeta.metaType = "managementDeptOid"`인 경우 `plannedDeptOid`와 동일하게 활성 `DEPT` 참조만 허용한다.

### 2.4 서비스 경계 연결

- `DefaultHrUserMetaService.add/edit()` 시작 지점에서 `validateUserMeta(...)` 호출
- `DefaultHrGroupMetaService.add/edit()` 시작 지점에서 `validateGroupMeta(...)` 호출
- 검증 실패 시 저장소 호출과 이벤트 발행 전 `CmException(DATA_VALIDATE_ERROR)` 발생

### 2.5 비핵심 metaType 확장성 유지

- 핵심 metaKey가 아닌 `metaType`은 레지스트리에서 거부하지 않는다.
- 기존 저장/수정 흐름을 유지한다.

### 2.6 `vgPurpose` 처리

- 작업지시자 지시에 따라 `vgPurpose` 허용 목적 코드는 TBD로 유지했다.
- `DefaultHrMetaValidationRegistry.validateGroupMeta(...)`에는 후속 구현 TODO를 남겼다.
- 이번 Stage에서는 `vgPurpose` 허용 코드 검증을 완료 처리하지 않는다.

## 3. 테스트 추가

### 3.1 `DefaultHrUserMetaServiceTest`

- `add_shouldRejectPlannedDeptOidWhenDepartmentDoesNotExist`
- `edit_shouldRejectPlannedDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist`
- `add_shouldRejectPlannedDeptOidWhenGroupIsNotDept`
- `add_shouldRejectPlannedDeptOidWhenDepartmentIsInactive`
- `add_shouldAllowPlannedDeptOidWhenDepartmentIsActiveDept`
- `add_shouldRejectManagementDeptOidWhenDepartmentDoesNotExist`
- `add_shouldAllowManagementDeptOidWhenDepartmentIsActiveDept`
- `edit_shouldRejectManagementDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist`
- `add_shouldAllowNonCoreMetaTypeWithoutDepartmentValidation`

### 3.2 `DefaultHrGroupMetaServiceTest`

- 생성자 변경에 맞춰 `HrGroupService` mock 주입
- 기존 add/edit/remove 이벤트 테스트 통과 확인

## 4. 리뷰 반영

@oracle 리뷰 결과를 반영했다.

- 차단: `plannedDeptOid` edit 거부 테스트 추가
- Medium: `managementDeptOid` 활성 DEPT 허용 테스트 추가
- Low: 미존재 부서 테스트에 명시적 null stub과 조회 검증 추가
- Low: `vgPurpose` TODO에 후속 구현 참조 추가

## 5. 검증 결과

### 5.1 테스트

```bash
./gradlew :now-hr:now-hr-service-default:test
```

결과: `BUILD SUCCESSFUL`

### 5.2 지식 그래프 갱신

```bash
graphify update .
```

결과: `graphify-out/graph.json`, `graphify-out/GRAPH_REPORT.md` 갱신 완료

## 6. 인수 조건 충족 여부

| 인수 조건 | 상태 | 비고 |
| --- | --- | --- |
| `plannedDeptOid`는 존재하는 활성 DEPT만 허용 | 완료 | add/edit 검증 |
| `managementDeptOid`는 존재하는 활성 DEPT만 허용 | 완료 | add/edit 검증 |
| `vgPurpose`는 허용된 목적 코드만 허용 | 보류 | 허용 코드 TBD |
| 비핵심 metaKey는 확장 가능 정책 유지 | 완료 | no-op 통과 |

## 7. 특이사항

- `vgPurpose` 허용 코드 목록이 TBD이므로 ISSUE-02 전체 완료가 아니라 부분 완료로 보고한다.
- 후속 결정 필요: `vgPurpose` 허용 목적 코드 목록 또는 공통코드 조회 방식.

## 8. 승인 요청

본 Stage 1 완료 보고서 승인 후 커밋을 진행한다.
