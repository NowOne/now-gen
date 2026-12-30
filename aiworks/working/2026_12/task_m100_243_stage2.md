# [#243](https://github.com/NowOne/now-msa/issues/243) · 2단계 · 등록·전환 정책과 관리자 감사 주체

## 변경 및 근거

- [정책](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/HrUserTransitionPolicy.java)은 직원·협력자 등록을 INIT으로 제한하고 시스템·외부 가입은 명시한 ACTIVE만 허용한다. [단위 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserTransitionPolicyTest.java)에서 네 구분과 일곱 상태의 모든 전환 조합을 검사했다.
- 아래 명령에서 서비스의 직원 ACTIVE 허용, 기존 구분 변경 허용, 휴직자 사용 여부 변경 허용과 [관리자 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrUserMutationGqlController.java)의 위조 수정자 전달을 각각 재현했다. 운영 코드 변경 후 같은 명령으로 모두 통과했다. 별도 OID 재입사와 퇴사 이력 보존도 H2로 점검했다.
- 상태 전환 저장 및 반복 요청 처리, 입사·퇴사 연동과 실제 SDL 요청은 구현계획 3~4단계에서 검증한다. 현재 기존 사용자 관련 실패 5건이 남았다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrUserServiceTest.add_rejectsEmployeeAdmissionBypass'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.rejectsDivisionChange'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.rejectsItemStatusOverride'
./gradlew --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrUserMutationGqlControllerTest.usesAuthenticatedActor'
```

## 검증과 승인

- 2026-12-14 · V1.0.0 · local/task243 · Full / HIGH. [수행계획 §5](../../plans/2026_12/task_m100_243.md)와 [구현계획 v1](../../plans/2026_12/task_m100_243_impl.md)을 직접 승인받았다. Hyper-Waterfall·Skill Router로 범위를 대조하고 프로젝트 Java 규칙과 TDD를 적용했다.
- 아래 대상 및 형식 검사 종료 0, 28건 통과. git diff --check와 Graphify 갱신 종료 0.
- [수행계획 §4의 두 명령](../../plans/2026_12/task_m100_243.md#4-변경-전-검증과-완료-판정)을 각각 실행했다. 첫 명령은 종료 1로 247건 중 통과 228, 기존 실패 19건이다. 테스트 식별자·예외 유형과 정규화한 메시지 첫 줄을 비교했다. 신규 실패·누락·건너뜀은 없다. 별도 격리 가입 테스트는 5건 통과했다. 기존 중복 카탈로그 때문에 관리자 서버 리소스 복사와 JS 축소를 제외했다.
- 착수 통과/전체는 HR 서비스 164/189, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 7/7, 공통 소셜 13/13, 서버 소셜 5/5다. JPA 자체는 NO-SOURCE다. 사전 일괄 승인에 따라 단계 커밋 후 다음 단계로 진행한다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest' --tests '*DefaultHrUserServiceTest.remove*' --tests '*HrUserTransitionPolicyTest' --tests '*HrUserValidatorTest' --tests '*DefaultHrUserServiceTest.add*' :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrUserMutationGqlControllerTest' :now-hr:now-hr-service:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence:spotlessCheck :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-graphql-service-default-controller:spotlessCheck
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
| `DefaultHrUserServiceTest.edit_shouldKeepGroupRelationsWhenUserStatusChangesToLeave()` | AssertionFailedError |
| `DefaultHrUserServiceTest.edit_shouldCleanupGroupRelationsWhenUserStatusChangesToOut()` | AssertionFailedError |
