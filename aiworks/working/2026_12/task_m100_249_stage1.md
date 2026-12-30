# [#249](https://github.com/NowOne/now-msa/issues/249) HR 회귀 · 1단계 사용자 메타 부서 키와 검증기 초기화 정정

[사용자 메타 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserMetaServiceTest.java)에서 Mockito가 저장소를 준비한 뒤 검증기를 만든다. 실제 상수 PLANNED_DEPT·MANAGEMENT_DEPT로 검사하고 비활성 부서의 잘못된 ENABLED 입력을 DISABLED로 고쳤다. 검증 실패 시 해당 키의 업무 오류, 저장·이벤트 발행 없음과 기존 수정 전 조회 차단을 확인했다. 관리 책임 부서의 VG·비활성 거부 2건을 추가했다. 운영 동작은 변경하지 않았다.

## 검사와 잔여 위험

수행계획 §6 A1을 변경 전후 각각 --dry-run 후 실행했다. 변경 전 예외 미발생 6건과 미사용 설정 2건으로 종료 1, 변경 후 8/8로 종료 0이다. B도 실행 계획 확인 후 실행했다. 서비스 251/257, 그 외 42/42로 총 293/299이며 종료 1이다. XML 대조에서 기존 297건 누락·추가 실패·건너뜀이 없다. 삭제 2건과 그룹 이벤트 4건은 아래 목록과 예외·원인이 같아 다음 단계에서 처리한다. 컴파일과 Spotless 검사를 통과했다. 테스트와 문서만 수정해 Graphify 갱신은 생략했다.

2026-12-15 · V1.0.0 · local/task249 · Full HIGH. [수행계획 v1](../../plans/2026_12/task_m100_249.md) §5·6과 [구현계획 v1](../../plans/2026_12/task_m100_249_impl.md) 사전 일괄 승인에 따라 진행했다. Hyper-Waterfall과 Skill Router로 범위를 확인하고 diagnosing-bugs, tdd, java-coding-standards을 적용했다. 승인 경로와 공백을 대조했다. 추가 단계 승인은 요청하지 않는다. 다음 절차는 2단계다.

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
