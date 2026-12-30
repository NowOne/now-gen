# [#249](https://github.com/NowOne/now-msa/issues/249) HR 회귀 · 4단계 부서 이동의 하위 경로 갱신과 발행 순서 검증

부서 이동 시 하위 경로를 갱신하는 실제 서비스 호출을 검사했다. HR 313건과 관리자 선별 53건이 모두 통과했다. 단계별 사전 승인을 적용했고 최종 승인 전 독립 검증을 남겨 두었다.

## 검증 책임과 대응

기존 HrGroupEventListenerTest의 `onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit`은 기록하는 곳이 없는 필드에서 새 부모 OID를 기대해 실패했다. `onPathChanged_shouldInvalidateDeptCacheWithoutRepeatingMove`는 DTO의 회사 B와 발행 회사 A를 구별하고 A의 부서 목록만 한 번 삭제하는지, 그룹 서비스의 추가 호출이 없는지 확인한다. 가상그룹 검사도 빈 필드 대신 같은 방식으로 A의 가상그룹 키와 호출 부재를 확인한다.

[그룹 서비스 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java)에서 실제 이동한 노드 저장과 하위 갱신 요청, 이벤트 발행 순서를 검증했다. 다른 노드로 추가 호출해도 실패한다. 일반 수정은 앞 단계의 editMovesDepartment와 editKeepsParent가 담당한다.

| 전용 이동 검사 | 저장 경로와 깊이 | 하위 갱신과 이벤트 |
|---|---|---|
| changeParentOrder_shouldPublishPathChangeWhenParentChanges | /new-parent/group-1, 깊이 1 | group-1 기준 차이 0, 1회 후 PATH_CHANGE |
| moveToDeeperParent | /root/team/target/child, 깊이 3 | child 기준 +2, 1회 후 회사 A에 PATH_CHANGE |
| moveToRoot | /child, 깊이 0 | child 기준 -2, 1회 후 PATH_CHANGE |
| reorderWithinParent | /parent/child, 깊이 1, 순번 1 | 하위 갱신과 이벤트 모두 0회 |

[소속 규칙](../../../docs/reference/now-hr/membership.md#22-부서-계층과-fullpath)과 [ADR 0005](../../../docs/adr/0005-now-hr-group-fullpath-eventual-consistency.md)에 기본 서비스의 edit와 공통 트리의 processChangeParentOrder가 같은 트랜잭션에서 갱신하는 순서를 기록했다. 비동기 재시도·보정은 설계 목표로 구분했다. 두 문서의 내부 경로와 앵커 51건을 확인했다.

## 회귀와 한계

수행계획 §6의 B·C·F를 각각 --dry-run 확인 후 실행해 모두 종료 0을 확인했다. B는 서비스 271건, 연동 14건, GraphQL 서비스 12건, 컨트롤러 15건, HR 공통 1건이다. 기준 XML과 3·4단계 이름 변경 4건을 대조했다. 기존 통과 282건, 해소 14건, 추가 공통 1건과 신규 16건 모두 통과했다. C는 별도 53건이다. 실패·건너뜀·누락이 없다. 컴파일과 포맷 검사도 통과했다.

서비스의 실제 저장 요청과 호출 순서가 확인돼 그룹 운영 코드 변경이나 별도 H2 경로 검사는 추가하지 않았다. 루트의 빈 부모 문자열은 어댑터가 null로 바꾸는 것을 코드로 확인했다. DB별 하위 행 SQL 실행과 운영 환경은 검증하지 않았다.

## 승인과 범위

2026-12-15 · V1.0.0 · local/task249 · Full HIGH. [수행계획 v1](../../plans/2026_12/task_m100_249.md) §5·6과 [구현계획 v1](../../plans/2026_12/task_m100_249_impl.md)의 사전 일괄 승인 범위다. Hyper-Waterfall과 Skill Router로 단계와 위험도를 확인했다. Java 코딩 규칙을 적용하고 기존 실패를 기준으로 테스트를 정정했다. 운영 코드가 그대로여서 2단계에 갱신한 Graphify를 유지했다. git diff --check와 승인 경로를 대조했다. 별도 단계 승인 없이 전체 변경의 독립 검증으로 진행한다.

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
