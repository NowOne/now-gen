# [#243](https://github.com/NowOne/now-msa/issues/243) · 1단계 · 업무 사용자 물리 삭제 차단

[사용자 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java)는 조회·삭제 전에 요청을 거부한다. [JPA 어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java)의 DTO와 식별자 삭제도 차단했다. [관리자 변경 요청](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserMutationGqlController.java)의 로그인 사용자 OID와 서버 시각, 대상과 사유를 기록한다. 미확인 처리자는 UNKNOWN으로 표시한다.

[격리 H2 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java)에서 아래 두 메서드를 각각 단독 실행했다. 기존 사용자에게 예외가 없어 각각 실패한 뒤 같은 명령으로 통과했다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.rejectsDeletionOfExistingUser'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.rejectsRepositoryDeletion'
```

참조 없는 사용자와 소속·메타·합성 로그인 참조가 있는 사용자를 검증했다. 기존 remove_shouldDelegateToRepositoryAndPublishEvent의 이름을 유지하고 승인된 거부 계약에 따라 저장소와 성공 이벤트 호출이 없다고 단언했다. 로그인 DB 자체와 공통 JPA의 직접 사용은 검증 범위 밖이다.

## 검증과 승인

- 2026-12-14 · V1.0.0 · local/task243 · Full / HIGH. [수행계획 §5](../../plans/2026_12/task_m100_243.md)와 [구현계획 v1](../../plans/2026_12/task_m100_243_impl.md)을 직접 승인받았다. Hyper-Waterfall·Skill Router로 범위를 대조하고 프로젝트 Java 규칙과 TDD를 적용했다.
- 아래 대상 및 형식 검사 종료 0, 4건 통과. git diff --check와 Graphify 갱신 종료 0.
- [수행계획 §4의 두 명령](../../plans/2026_12/task_m100_243.md#4-변경-전-검증과-완료-판정)을 각각 실행했다. 첫 명령은 종료 1로 238건 중 통과 214, 기존 실패 24건이다. 테스트 식별자·예외 유형과 정규화한 메시지 첫 줄을 비교했다. 신규 실패·누락·건너뜀은 없다. 별도 격리 가입 테스트는 5건 통과했다. 기존 중복 카탈로그 때문에 관리자 서버 리소스 복사와 JS 축소를 제외했다.
- 착수 통과/전체는 HR 서비스 164/189, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 7/7, 공통 소셜 13/13, 서버 소셜 5/5다. JPA 자체는 NO-SOURCE다. 사전 일괄 승인에 따라 단계 커밋 후 다음 단계로 진행한다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest' --tests '*DefaultHrUserServiceTest.remove*' :now-hr:now-hr-service:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence:spotlessCheck :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-graphql-service-default-controller:spotlessCheck
```

## 잔존 실패

| HR 서비스 테스트 | 기존 예외 |
| --- | --- |
| `DefaultHrUserStatusServiceTest.confirmAdmission_shouldRejectWhenRepresentativeDepartmentCandidateIsInactiveDept()` | AssertionFailedError |
| `DefaultHrUserStatusServiceTest.confirmAdmission_shouldActivateEmployeeAndCreateRepresentativeDepartmentRelation()` | AssertionFailedError |
| `DefaultHrUserStatusServiceTest.confirmAdmission_shouldActivateContractorWithoutRepresentativeDepartment()` | AssertionFailedError |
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
| `DefaultHrUserServiceTest.add_shouldCreateDefaultSystemDeptRelationWhenSystemUserHasNoDeptOid()` | AssertionFailedError |
| `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromLeaveUserStatus()` | AssertionFailedError |
| `DefaultHrUserServiceTest.edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave()` | AssertionFailedError |
| `DefaultHrUserServiceTest.edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut()` | AssertionFailedError |
| `DefaultHrUserServiceTest.add_shouldAllowContractorInitUser()` | AssertionFailedError |
| `DefaultHrUserServiceTest.add_shouldCreateSpecifiedDeptRelationWhenSystemUserHasDeptOid()` | AssertionFailedError |
| `DefaultHrUserServiceTest.add_shouldDeriveUseYnFromActiveUserStatus()` | AssertionFailedError |
