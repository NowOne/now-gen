# [#249](https://github.com/NowOne/now-msa/issues/249) HR 회귀 · 3단계 그룹 캐시와 등록·수정 경로 검증 분리

회사별 캐시 검사를 리스너에 두고 등록·일반 수정 때의 저장 경로와 깊이는 서비스에서 확인했다. A3 24건이 통과했다. 배치 재개 승인에 따라 남은 부서 이동 1건은 4단계에서 확인한다.

## 기존 검사 대응

HrGroupEventListenerTest의 전역 키 단언을 발행 회사 A의 키로 교체했다. 다른 회사·전역 키·중복 삭제 및 리스너의 서비스 호출을 금지했다. DefaultHrGroupServiceTest에서 실제 저장과 발행 순서를 검사한다.

| 이전 메서드 | 현재 메서드 | 경로와 발행 회사 확인 |
|---|---|---|
| `onAdded_shouldRemoveCacheAndUpdateChildrenPath()` | `onAdded_shouldInvalidateOnlyCompanyDeptCache()` | addChildDept에서 /root/parent/child, 깊이 2, 하위 갱신 0회, 회사 A |
| `onAdded_shouldUseSelfOidWhenRootGroupPathChanges()` | `onAdded_shouldInvalidateOnlyCompanyRootVgCache()` | add_shouldGenerateRootPathSortOrderAndPublishAddEvent에서 /generated, 깊이 0, 하위 갱신 0회, 회사 A |
| `onEdited_shouldRemoveBeforeAndAfterCachesAndUpdateChildrenPath()` | `onEdited_shouldInvalidateBothTypesForPublishingCompany()` | editMovesDepartment에서 자식 저장 후 child 기준 +1로 한 번 갱신하고 회사 A에 발행. editKeepsParent는 하위 갱신 0회 |

## 검사 결과

- 수정 전 B에서 세 검사 모두 전역 키 호출을 찾지 못했다. 변경 후 첫 A3에서는 저장소의 int 인수에 any()를 사용해 null 언박싱 3건과 후속 Mockito 오류 6건이 발생했다. 보류 후 작업지시자의 재개 승인에 따라 네 곳을 anyInt()로 고쳤다.
- 수행계획 §6의 A3와 B를 각각 --dry-run 확인 후 재실행했다. A3는 그룹 서비스 17건, 리스너 3건, 커밋·롤백 등을 다루는 회사별 캐시 4건이 통과했다.
- B는 309/310건 통과, 건너뜀·누락 0건이다. 서비스 267/268, 나머지 42/42다. XML 대조에서 onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit 한 건만 같은 원인으로 남아 종료 코드 1이다. 컴파일·포맷 검사는 통과했다. DB별 하위 행 갱신 결과는 호출 검사로 판단하지 않는다.

## 승인과 범위

2026-12-15 · V1.0.0 · local/task249 · Full HIGH. [수행계획 v1](../../plans/2026_12/task_m100_249.md) §5·6과 [구현계획 v1](../../plans/2026_12/task_m100_249_impl.md)의 사전 일괄 승인 범위다. Hyper-Waterfall과 Skill Router로 단계와 위험도를 확인했다. Java 코딩 규칙을 적용하고 기존 실패를 기준으로 테스트를 정정했다. 운영 코드가 그대로여서 2단계에 갱신한 Graphify를 유지했다. git diff --check와 승인 경로를 대조했다. 별도 단계 승인 없이 4단계로 진행한다.

### 변경 전 기준선

B는 서비스 241/255, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 15/15와 HR 공통 1/1이었다. C는 관리자 53/53이다. B와 개별 선별 검사는 합산하지 않는다.

| 테스트 | 예외 |
|---|---|
| `HrGroupEventListenerTest.onEdited_shouldRemoveBeforeAndAfterCachesAndUpdateChildrenPath()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.onAdded_shouldRemoveCacheAndUpdateChildrenPath()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.onAdded_shouldUseSelfOidWhenRootGroupPathChanges()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit()` | AssertionFailedError |
| `DefaultHrGroupMetaServiceTest.remove_shouldPublishRemoveEventWithDeletedSnapshot()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.edit_shouldRejectManagementDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.add_shouldRejectManagementDeptOidWhenDepartmentDoesNotExist()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.remove_shouldPublishRemoveEventWithDeletedSnapshot()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenDepartmentDoesNotExist()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenGroupIsNotDept()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.add_shouldAllowManagementDeptOidWhenDepartmentIsActiveDept()` | UnnecessaryStubbingException |
| `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenDepartmentIsInactive()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.add_shouldAllowPlannedDeptOidWhenDepartmentIsActiveDept()` | UnnecessaryStubbingException |
| `DefaultHrUserMetaServiceTest.edit_shouldRejectPlannedDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist()` | AssertionFailedError |
