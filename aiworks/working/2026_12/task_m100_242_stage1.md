# [#242](https://github.com/NowOne/now-msa/issues/242) · 1단계 · 그룹 연관 경로로 소속 검색

[서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)에서 소속이 참조하는 그룹 유형으로 검색하도록 변경했다. [격리 DB 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java)에서 같은 사용자에게 DEPT와 VG를 등록하고 다른 사용자를 같은 부서에 등록했다. 사용자와 유형을 바꾼 네 조회가 각각 해당 소속 또는 빈 목록을 반환했다.

```diff
- .addColumn("groupType", groupType)
+ .addColumn("hrGroup.groupType", groupType)
```

[서비스 단위 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java)의 기대 키도 고쳤다. 공통 어댑터가 점 경로를 해석하므로 별도 조인 매핑을 추가하지 않았다. 기간·상태 필터와 업무 계약은 유지했다. 운영 DB 검증은 제외했다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupUserQueryIntegrationTest.separatesGroupTypeAndUser'
```

변경 전에는 HrGroupUserEntity에서 groupType을 찾지 못하는 PathElementException으로 실패했다(종료 1). 수정 후 같은 명령으로 1건 통과했다(종료 0).

## 검증과 승인

- V1.0.0 · local/task242 · 2026-12-14 · Full / HIGH. [수행계획 v1 §5](../../plans/2026_12/task_m100_242.md)와 [구현계획 v1](../../plans/2026_12/task_m100_242_impl.md)을 직접 승인받았다. 1~4단계 사전 일괄 승인 범위에서 처리한다.
- Hyper-Waterfall·Skill Router로 범위를 확인하고 Java 코딩 규칙과 TDD로 동작을 검증했다. 변경 경로와 수락 조건을 대조했다. 아래 대상 및 형식 검사는 종료 0으로 78건 모두 통과했다. git diff --check 및 Graphify 갱신 종료 0.
- [수행계획 §4 회귀 명령](../../plans/2026_12/task_m100_242.md#4-변경-전-기준선과-검증) 종료 1. 217건 중 통과 177, 기존 실패 39, 기존 건너뜀 1건이다. 클래스·테스트명, 예외 유형과 정규화한 메시지 첫 줄을 비교했다. 신규 실패와 누락은 없다.
- 착수 시 통과/전체는 HR 서비스 145/179, 연동 6/11, GraphQL 4/4, AM 선별 21/22(기존 건너뜀 1)였다. JPA 단독은 NO-SOURCE다. 실패와 건너뜀 목록을 아래에 첨부한다. 검증 후 단계 커밋과 자동 전이를 진행한다. 별도 승인은 요청하지 않는다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupUserServiceTest' --tests '*HrGroupUserPeriodOverlapTest' --tests '*HrGroupUserConcurrencyIntegrationTest' --tests '*HrGroupUserSchemaIntegrationTest' --tests '*HrGroupUserQueryIntegrationTest' :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence-jpa:spotlessCheck
```

## 착수 기준선

| 모듈 | 테스트 | 원인 |
| --- | --- | --- |
| now-am-service-default | `DefaultAmRoleSubjectServiceTest.edit_shouldNormalizeTimeFields()` | 기존 건너뜀 |
| now-hr-inter-default | `DefaultHrGroupInterServiceTest.listDept_shouldKeepNullGroupWithoutLoadingMetaForIt()` | NullPointerException |
| now-hr-inter-default | `DefaultHrGroupInterServiceTest.listDept_shouldLoadMetaWithSingleInQueryGroupByGroupOidAndCacheEnrichedList()` | NullPointerException |
| now-hr-inter-default | `DefaultHrGroupInterServiceTest.listDept_shouldNotLoadMetaWhenGroupListIsEmpty()` | NullPointerException |
| now-hr-inter-default | `DefaultHrGroupInterServiceTest.listDept_shouldReturnCachedMetaListWithoutReloadingServices()` | NullPointerException |
| now-hr-inter-default | `DefaultHrGroupInterServiceTest.listVuGroup_shouldUseVuGroupCacheKeyAndAttachMetaList()` | NullPointerException |
| now-hr-service-default | `DefaultHrGroupMetaServiceTest.remove_shouldPublishRemoveEventWithDeletedSnapshot()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserMetaServiceTest.add_shouldAllowManagementDeptOidWhenDepartmentIsActiveDept()` | UnnecessaryStubbingException |
| now-hr-service-default | `DefaultHrUserMetaServiceTest.add_shouldAllowPlannedDeptOidWhenDepartmentIsActiveDept()` | UnnecessaryStubbingException |
| now-hr-service-default | `DefaultHrUserMetaServiceTest.add_shouldRejectManagementDeptOidWhenDepartmentDoesNotExist()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenDepartmentDoesNotExist()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenDepartmentIsInactive()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenGroupIsNotDept()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserMetaServiceTest.edit_shouldRejectManagementDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserMetaServiceTest.edit_shouldRejectPlannedDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserMetaServiceTest.remove_shouldPublishRemoveEventWithDeletedSnapshot()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserServiceTest.add_shouldAllowContractorInitUser()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserServiceTest.add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserServiceTest.add_shouldCreateSpecifiedDeptRelationWhenSystemUserHasDeptOid()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromActiveUserStatus()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromLeaveUserStatus()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserServiceTest.edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserServiceTest.edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserServiceTest.remove_shouldDelegateToRepositoryAndPublishEvent()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserStatusServiceTest.confirmAdmission_shouldActivateContractorWithoutRepresentativeDepartment()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserStatusServiceTest.confirmAdmission_shouldActivateEmployeeAndCreateRepresentativeDepartmentRelation()` | AssertionFailedError |
| now-hr-service-default | `DefaultHrUserStatusServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsInactiveDept()` | AssertionFailedError |
| now-hr-service-default | `HrGroupEventListenerTest.onAdded_shouldRemoveCacheAndUpdateChildrenPath()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupEventListenerTest.onAdded_shouldUseSelfOidWhenRootGroupPathChanges()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupEventListenerTest.onEdited_shouldRemoveBeforeAndAfterCachesAndUpdateChildrenPath()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupEventListenerTest.onPathChanged_shouldIgnoreVirtualGroupForDeptFullPathRecalculation()` | InvalidUseOfMatchersException |
| now-hr-service-default | `HrGroupEventListenerTest.onPathChanged_shouldRemoveBeforeAndAfterCachesWithoutUpdatingChildrenPathSynchronously()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupEventListenerTest.onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit()` | AssertionFailedError |
| now-hr-service-default | `HrGroupEventListenerTest.onRemoved_shouldRemoveDeletedGroupCache()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupEventListenerTest.onUseChanged_shouldRemoveOnlyChangedGroupCache()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupEventListenerTest.removeCache_shouldRemoveDeptCacheForDeptGroupType()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupEventListenerTest.removeCache_shouldRemoveVuGroupCacheForVirtualGroupType()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupMetaEventListenerTest.onAdded_shouldRemoveDeptCacheAndAddHistory()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupMetaEventListenerTest.onEdited_shouldRemoveBeforeAndAfterCachesAndAddHistory()` | WantedButNotInvoked |
| now-hr-service-default | `HrGroupMetaEventListenerTest.onRemoved_shouldRemoveVuGroupCacheAndAddHistory()` | WantedButNotInvoked |
