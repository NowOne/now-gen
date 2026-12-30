# [#243](https://github.com/NowOne/now-msa/issues/243) · 3단계 · 입사 확정과 휴직·복직

## 변경과 근거

- [입사 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java)를 Spring 빈으로 등록했다. [사용자 저장소 계약](../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrUserRepository.java)과 [JPA 어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java)에서 잠금 뒤 최신 행을 읽고 저장 후 갱신 시각을 확인한다. [사용자 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java)는 전환과 일반 정보 수정을 구분하며 [소속 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)가 직원 복직 시 대표 부서를 검증한다.
- 아래 순서로 [관리자 SDL](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/hr/hr.user.graphqls)의 LEAVE 누락, 확정 재시도 시 부서 후보 오류, 휴직 후 ENABLED 유지를 재현했다. 각 수정 후 같은 테스트가 통과했다. [컨트롤러 테스트](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrUserMutationGqlControllerTest.java)는 실제 열거형과 변경 요청 선언·응답 필드로 Spring GraphQL을 실행했다. 관리자 전체 스키마 기동은 포함하지 않았다.
- [H2 통합 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java)에서 Spring 프록시로 입사를 호출해 활성 예정 메타 정리와 감사 이벤트, 대표 저장·메타 정리 실패의 롤백, 동시 입사와 복직 조건을 검증했다. 부서 조회에는 모의 서비스를, 대표 검증에는 실제 JPA를 사용했다. 기존 사용자 관련 실패 중 OUT 한 건은 4단계 대상이다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrUserMutationGqlControllerTest.bindsLeaveAndReturn'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrUserStatusServiceTest.repeatsAdmissionWithoutChanges'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.leaveAndReturn'
```

## 검증과 승인

- 2026-12-14 · V1.0.0 · local/task243 · Full / HIGH. [수행계획 §5](../../plans/2026_12/task_m100_243.md)와 [구현계획 v1](../../plans/2026_12/task_m100_243_impl.md)을 직접 승인받았다. Hyper-Waterfall·Skill Router로 범위를 대조하고 프로젝트 Java 규칙과 TDD를 적용했다.
- 아래 대상 및 형식 검사 종료 0, 70건 통과. git diff --check와 Graphify 갱신 종료 0.
- [수행계획 §4의 두 명령](../../plans/2026_12/task_m100_243.md#4-변경-전-검증과-완료-판정)을 각각 실행했다. 첫 명령은 종료 1로 256건 중 통과 241, 기존 실패 15건이다. 테스트 식별자·예외 유형과 정규화한 메시지 첫 줄을 비교했다. 신규 실패·누락·건너뜀은 없다. 별도 격리 가입 테스트는 5건 통과했다. 기존 중복 카탈로그 때문에 관리자 서버 리소스 복사와 JS 축소를 제외했다.
- 착수 통과/전체는 HR 서비스 164/189, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 7/7, 공통 소셜 13/13, 서버 소셜 5/5다. JPA 자체는 NO-SOURCE다. 사전 일괄 승인에 따라 단계 커밋 후 다음 단계로 진행한다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest' --tests '*DefaultHrUserServiceTest.remove*' --tests '*HrUserTransitionPolicyTest' --tests '*HrUserValidatorTest' --tests '*DefaultHrUserServiceTest.add*' --tests '*DefaultHrUserStatusServiceTest' --tests '*HrGroupUserConcurrencyIntegrationTest' --tests '*DefaultHrUserServiceTest.edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave' --tests '*DefaultHrUserServiceTest.edit_shouldRejectEmployeeInitToActiveWithoutAdmissionConfirmation' :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrUserMutationGqlControllerTest' :now-hr:now-hr-service:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence:spotlessCheck :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-graphql-service-default-controller:spotlessCheck
```

## 잔존 실패

| HR 서비스 테스트 | 기존 예외 |
| --- | --- |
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
| `DefaultHrUserServiceTest.edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut()` | AssertionFailedError |
