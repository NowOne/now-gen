# [#241](https://github.com/NowOne/now-msa/issues/241) · 1단계 · 동시 저장 재현과 제약 대조

H2 2.4.240의 READ_COMMITTED에서 두 요청이 모두 검사한 후 저장하도록 맞추자 대표 두 곳과 겹친 기간 두 건이 각각 커밋되었다. 현행 결함을 고정한 관찰 테스트를 다음 단계에서 업무 조건을 검증하는 테스트로 전환한다.

```text
[두 독립 트랜잭션 시작] → [각 요청이 검사 완료] → [두 INSERT 동시 허용] → [별도 트랜잭션에서 2건 확인]
```

서비스 모듈의 테스트 의존성과 `HrGroupUserIntegrationSupport`, `HrGroupUserConcurrencyIntegrationTest`, `HrGroupUserSchemaIntegrationTest`만 추가했다. 실제 JPA와 서비스를 사용하며 외부 이력 연동은 커밋 이후 관찰로 대체했다. 코드 검토에서 DB별 격리와 커밋 후 조회, 시간 초과의 기술 실패 처리를 확인했다.

## 제약 비교

| 대상 | [DBML](../../../docs/db/dbml/hr.dbml)과 [수행계획 §2](../../plans/2026_12/task_m100_241.md) | 엔티티에서 생성한 H2 실제 결과 |
| --- | --- | --- |
| 그룹 | 유일 2, 일반 5 | PK와 parent_oid만 존재. 정렬 및 업무 키는 별도 검토 |
| 소속 | 유일 1, 일반 5 | PK와 사용자·그룹 FK 단일 인덱스만 존재. 복합 유일 키 설치 시 [100,200) 뒤 [200,300)도 SQLState 23505. 3단계에서 대체 |
| 사용자 | 유일 2, 일반 4 | PK만 존재. 사용자 ID와 이메일 해시 등은 별도 검토 |

세 테이블의 PK는 OID다. 모든 열의 null 허용·기본값을 JDBC로 수집했다. 공통 item_status는 DBML에서 필수·ENABLED 기본값이나 격리 DB에서는 null 허용·기본값 없음이다. 나머지 NOT NULL 열은 그룹의 유형·ID·이름, 소속의 사용자·그룹 OID, 사용자의 ID·상태·구분·이름·이메일 및 전화 확인 여부와 각 PK다. 공통 엔티티는 변경하지 않는다.

## 단계 검증과 승인

- V1.0.0 · `local/task241` · Full / HIGH · 2026-12-14 · [수행계획 §6](../../plans/2026_12/task_m100_241.md)와 [구현계획 v1](../../plans/2026_12/task_m100_241_impl.md) §§1~6. 작업지시자가 1단계 착수와 1~4단계 Batch를 승인했다.
- Hyper-Waterfall과 Skill Router로 범위·전이 조건을 확인하고 Java 규칙과 테스트 우선 절차로 검증했다. 프로덕션 구조를 바꾸지 않아 Graphify 갱신을 생략했다.
- [구현계획 §6](../../plans/2026_12/task_m100_241_impl.md)의 단위·통합 테스트 4개 클래스를 한 명령으로 재실행했다. 대상 50건 및 형식 검사 통과(종료 0). 전체 회귀는 152건 중 기존 34건 실패(종료 1). 기존 테스트 이름·예외·실패 메시지와 비교해 새 실패가 없었다. JPA 모듈 단독 테스트는 NO-SOURCE이며 서비스 통합 테스트가 JPA를 실행한다.
- 기준선은 서비스 148건 중 114건 통과, 34건 실패, 영속성 모듈 자체 테스트 없음이다. 아래에 실패 목록을 첨부한다. 실제 운영 DDL은 미확인이다.
- 승인 범위와 단계 검증을 확인한 뒤 커밋하고 사전 승인에 따라 다음 단계로 진행한다. 추가 단계 승인 요청은 없다.

## 기존 실패 목록

| 테스트 | 실패 유형 |
| --- | --- |
| `DefaultHrGroupMetaServiceTest.remove_shouldPublishRemoveEventWithDeletedSnapshot()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.add_shouldAllowManagementDeptOidWhenDepartmentIsActiveDept()` | UnnecessaryStubbingException |
| `DefaultHrUserMetaServiceTest.add_shouldAllowPlannedDeptOidWhenDepartmentIsActiveDept()` | UnnecessaryStubbingException |
| `DefaultHrUserMetaServiceTest.add_shouldRejectManagementDeptOidWhenDepartmentDoesNotExist()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenDepartmentDoesNotExist()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenDepartmentIsInactive()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.add_shouldRejectPlannedDeptOidWhenGroupIsNotDept()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.edit_shouldRejectManagementDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.edit_shouldRejectPlannedDeptOidBeforeLoadingOrSavingWhenDepartmentDoesNotExist()` | AssertionFailedError |
| `DefaultHrUserMetaServiceTest.remove_shouldPublishRemoveEventWithDeletedSnapshot()` | AssertionFailedError |
| `DefaultHrUserServiceTest.add_shouldAllowContractorInitUser()` | AssertionFailedError |
| `DefaultHrUserServiceTest.add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid()` | AssertionFailedError |
| `DefaultHrUserServiceTest.add_shouldCreateSpecifiedDeptRelationWhenSystemUserHasDeptOid()` | AssertionFailedError |
| `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromActiveUserStatus()` | AssertionFailedError |
| `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromLeaveUserStatus()` | AssertionFailedError |
| `DefaultHrUserServiceTest.edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut()` | AssertionFailedError |
| `DefaultHrUserServiceTest.edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave()` | AssertionFailedError |
| `DefaultHrUserServiceTest.remove_shouldDelegateToRepositoryAndPublishEvent()` | AssertionFailedError |
| `DefaultHrUserStatusServiceTest.confirmAdmission_shouldActivateContractorWithoutRepresentativeDepartment()` | AssertionFailedError |
| `DefaultHrUserStatusServiceTest.confirmAdmission_shouldActivateEmployeeAndCreateRepresentativeDepartmentRelation()` | AssertionFailedError |
| `DefaultHrUserStatusServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsInactiveDept()` | AssertionFailedError |
| `HrGroupEventListenerTest.onAdded_shouldRemoveCacheAndUpdateChildrenPath()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.onAdded_shouldUseSelfOidWhenRootGroupPathChanges()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.onEdited_shouldRemoveBeforeAndAfterCachesAndUpdateChildrenPath()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.onPathChanged_shouldIgnoreVirtualGroupForDeptFullPathRecalculation()` | InvalidUseOfMatchersException |
| `HrGroupEventListenerTest.onPathChanged_shouldRemoveBeforeAndAfterCachesWithoutUpdatingChildrenPathSynchronously()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit()` | AssertionFailedError |
| `HrGroupEventListenerTest.onRemoved_shouldRemoveDeletedGroupCache()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.onUseChanged_shouldRemoveOnlyChangedGroupCache()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.removeCache_shouldRemoveDeptCacheForDeptGroupType()` | WantedButNotInvoked |
| `HrGroupEventListenerTest.removeCache_shouldRemoveVuGroupCacheForVirtualGroupType()` | WantedButNotInvoked |
| `HrGroupMetaEventListenerTest.onAdded_shouldRemoveDeptCacheAndAddHistory()` | WantedButNotInvoked |
| `HrGroupMetaEventListenerTest.onEdited_shouldRemoveBeforeAndAfterCachesAndAddHistory()` | WantedButNotInvoked |
| `HrGroupMetaEventListenerTest.onRemoved_shouldRemoveVuGroupCacheAndAddHistory()` | WantedButNotInvoked |
