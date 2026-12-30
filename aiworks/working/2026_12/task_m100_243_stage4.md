# [#243](https://github.com/NowOne/now-msa/issues/243) · 4단계 · 퇴사·소속 경합과 최종 검증

일반 수정과 전용 퇴사 요청이 같은 트랜잭션으로 대표 부서와 일반 소속을 정리하고 사용자를 OUT으로 변경한다. [H2 통합 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java)에서 양방향 경합, 실패 시 복원과 재시도를 확인했다. 삭제 응답의 경로 검사 오류로 중단한 뒤 직접 재개 승인을 받았다. 남은 결정은 최종 승인이다.

## 동작과 확인 결과

```text
[전용 퇴사] ── resign ───┐
[관리자 수정] ─ edit ────┴→ [사용자 잠금·최신 상태 확인]
                          ├─ 동일 상태와 정보 → 기존 결과
                          └─ OUT 전환 → 소속 정리 → 사용자 변경 → 이벤트 발행
                                         └─ 도중 예외 → 전체 롤백
```

[사용자 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java)에서 전환이 허용되면 소속 전체에 동일한 퇴사 시각을 적용한다.

```java
if (status == UserStatusType.OUT) {
    // 사용자 잠금을 보유한 채 한 시각으로 대표·일반·예약 소속을 정리한다.
    hrGroupUserService.cleanupForOut(dto.getOid(), DateUtil.currentTime(), dto.getUpdateUser());
}
```

- [소속 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)는 대표를 무효화하고 현재 일반 소속의 종료 시각만 단축한다. 기준 시각에 시작하거나 이후에 시작하는 행은 본래 기간을 보존하고 무효화한다. 이미 끝난 행과 시작이 없는 기존 이력은 보존한다.
- [소속 저장소](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java)가 잠금 뒤 사용자 행을 다시 읽고 [검증기](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java)가 OUT 이후 활성 가입·소유자 변경·재활성화를 거부한다. 일괄 등록 도중 거부되면 앞선 변경도 취소된다. 먼저 가입한 경우 퇴사가 해당 관계까지 종료한다.
- [사용자 저장소](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java)는 OUT의 부서 값을 명시적으로 비운다. 개인 메일을 업무 메일과 분리하고 상태와 일반 정보를 함께 바꿔도 기존 마스킹 값을 재암호화하지 않는다. 퇴사자의 ID 변경과 기존 ID·OID 재사용을 차단했다.
- [입사 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java)는 후보 검사에 사용한 활성 예정 메타만 정리한다. 직원의 예정 부서가 여럿이고 서로 다르면 거부한다. 세부 업무 기준과 제약은 [소속 문서](../../../docs/reference/now-hr/membership.md)에 반영했다.

## 실패 재현 및 재개

아래 각 명령을 수정 전후에 실행했다. 퇴사 후 ENABLED 유지, 활성 가입 허용, ID 재사용, 이름 정정 누락, 개인 메일 값 혼동, 퇴사자 ID 변경, 수정 시 ID 중복, 예정 부서 충돌 누락, 시작이 없는 과거 소속 처리 예외를 차례로 재현하고 수정 후 모두 통과했다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.endsMembershipOnOut'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.rejectsJoiningAfterOut'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.rejectsReusedIdentity'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.changesProfileWithStatus'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.separatesEmailFields'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.retainsOutIdentity'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.preventsDuplicateOnEdit'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.rejectsConflictingPlans'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest.preservesEndedLegacyPeriod'
```

4단계 첫 대상 검사에서 156/157건이 통과하고 [GraphQL 삭제 오류 경로](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrUserMutationGqlControllerTest.java)가 실패했다. Spring GraphQL의 `getPath()`는 문자열 `hrUser.remove`를 반환한다. 기존 목록 기대값에 맞춰 `getParsedPath()`를 사용했다. 17시 03분 작업지시자의 “승인”으로 기존 예산과 범위에서 재개했다. 아래 단독 테스트와 전체 대상 검사를 다시 실행해 경로, 처리자와 대상 OID까지 확인했다. 운영 코드는 재개 후 변경하지 않았다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrUserMutationGqlControllerTest.bindsLeaveAndReturn'
```

## 검증과 승인

- 2026-12-14 · V1.0.0 · local/task243 · Full / HIGH. [수행계획 §5](../../plans/2026_12/task_m100_243.md)와 [구현계획 v1](../../plans/2026_12/task_m100_243_impl.md)을 직접 승인받았다. Hyper-Waterfall·Skill Router로 범위를 대조하고 프로젝트 Java 규칙과 TDD를 적용했다.
- 아래 대상 및 형식 검사 종료 0, 157건 통과. git diff --check와 Graphify 갱신 종료 0.
- [수행계획 §4의 두 명령](../../plans/2026_12/task_m100_243.md#4-변경-전-검증과-완료-판정)을 각각 실행했다. 첫 명령은 종료 1로 271건 중 통과 257, 기존 실패 14건이다. 테스트 식별자·예외 유형과 정규화한 메시지 첫 줄을 비교했다. 신규 실패·누락·건너뜀은 없다. 별도 격리 가입 테스트는 5건 통과했다. 기존 중복 카탈로그 때문에 관리자 서버 리소스 복사와 JS 축소를 제외했다.
- 착수 통과/전체는 HR 서비스 164/189, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 7/7, 공통 소셜 13/13, 서버 소셜 5/5다. JPA 자체는 NO-SOURCE다. 최종 승인만 별도로 요청한다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserLifecycleIntegrationTest' --tests '*HrUserTransitionPolicyTest' --tests '*HrUserValidatorTest' --tests '*DefaultHrUserStatusServiceTest' --tests '*DefaultHrUserServiceTest' --tests '*HrGroupUserConcurrencyIntegrationTest' --tests '*DefaultHrGroupUserServiceTest' --tests '*HrGroupUserPeriodOverlapTest' --tests '*HrGroupUserQueryIntegrationTest' --tests '*HrGroupUserSchemaIntegrationTest' :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrUserMutationGqlControllerTest' :now-hr:now-hr-service:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence:spotlessCheck :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-graphql-service-default-controller:spotlessCheck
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
