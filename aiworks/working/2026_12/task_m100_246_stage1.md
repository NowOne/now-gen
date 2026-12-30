# [#246](https://github.com/NowOne/now-msa/issues/246) HR-07 · 1단계 소속 생성 입력의 null 허용 선언 정렬

[HrGroupUserGenTest](../../archive/sources.md#hrgroupusergentest-73f270404)의 orgYn·syncYn 두 선언에서 nullable을 true로 바꿨다. 길이는 1로 유지했다. [DBML](../../../docs/db/dbml/hr.dbml)과 기존 JPA 매핑에 맞춰 생성 입력만 정리했다.

| 항목 | 대조 결과 |
|---|---|
| 직접 매핑 | 15열. oid·group_oid·user_oid 필수, 나머지 12열은 null 허용 |
| 상속 | AbstractEditEntity의 등록·수정 사용자와 시각 4열, AbstractEntity의 item_status와 삭제 사용자·시각 3열 |
| 입력 차이 | 22열 중 20개가 FieldInfo다. delete_user·delete_time은 상속으로 처리한다. item_status는 DBML 필수, 기본 ENABLED이며 상속 코드에서 @NotNull과 초기값을 쓴다. @Column 단독으로 같은 제약을 표현하지 않는다. |
| 수동 보완 | 사용자·그룹 연관, 기간 인덱스, DB별 활성 대표 유일성, DBML의 보조 인덱스는 입력 목록만으로 보장되지 않는다. |

## 검사와 잔여 위험

계획 §6 E를 실행해 수정 전 22/20/22열 중 org_yn·sync_yn 두 차이로 실패한 것을 확인했다. 같은 검사에서 수정 후 차이가 0건이다. D는 dry-run 후 종료 0이다. GenTest와 생성 태스크는 실행하지 않았다. 기존 엔티티와 스키마는 변경하지 않았다. 테스트 입력만 수정해 Graphify 갱신은 2단계 Java 주석 변경 후 수행한다. 전체 회귀는 뒤 단계에서 수행한다.

2026-12-15 · V1.0.0 · local/task246 · Standard MEDIUM. [통합계획 v1](../../plans/2026_12/task_m100_246.md) §5·6 사전 일괄 승인에 따라 진행했다. Hyper-Waterfall과 Skill Router로 범위를 확인하고 java-coding-standards을 적용했다. 승인 경로와 공백을 대조했다. 추가 단계 승인은 요청하지 않는다. 다음 절차는 2단계다.

### 변경 전 기준선

A는 서비스 230/230, 연동 14/14, GraphQL 서비스 12/12와 컨트롤러 15/15였다. C는 관리자 53/53이다. B는 서비스 241/255, 나머지 세 모듈 41/41이었다. A와 B는 합산하지 않는다. B에서만 기존 실패 14건을 개별 비교한다.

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
