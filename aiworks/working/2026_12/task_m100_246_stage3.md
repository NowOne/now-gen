# [#246](https://github.com/NowOne/now-msa/issues/246) HR-07 · 3단계 소속·전환·이력과 설계 결정의 현행 기준 정리

[모듈 안내](../../../docs/modules/now-hr.md)에서 실제 검사로 이동할 수 있다. [용어집](../../../docs/specs/now-hr/GLOSSARY.md)과 [소속 규칙](../../../docs/reference/now-hr/membership.md)에 현재 인원, 대표 해제 시 새 부서 생략과 SYSTEM 기본값을 반영했다. ADR 0002~0005와 0007은 원래 결정을 보존하고 잠금·기간·전환·경로 갱신·기본 부서의 구현 차이를 기록했다. 이력 재시도와 제약 이행 절차는 현행 문서를 유지한다.

## 실행 증거

| 조건 | 실행한 클래스와 메서드 | 관찰 결과 |
|---|---|---|
| 소속 등록·부분 수정 | HrGroupUserConcurrencyIntegrationTest의 statusOmittedDoesNotBypassOverlap, partialEditAfterAnotherCommit | 생략한 상태로 중복 검사를 우회하지 못하고 최신 값으로 수정한다. |
| 대표 유일성 | 같은 클래스의 concurrentRepresentatives, rollbackAfterRelease와 HrGroupUserSchemaIntegrationTest의 onlyOneActiveRepresentative | 두 요청 성공 뒤 활성 대표 한 건, 교체 실패 시 기존 대표 복원, H2 제약 확인 |
| 기간 중복 | HrGroupUserConcurrencyIntegrationTest의 concurrentOverlappingPeriods, rejoinWithAdjacentPeriods, reactivationRechecksOverlap | 교차 기간 차단, 인접 재가입 허용, 재활성화 검사 |
| 집계와 이력 | HrGroupUserQueryIntegrationTest의 countsCurrentUsersWithoutFilteringHistory, appliesHalfOpenPeriodsAndKeepsDisabledHistory | 현재 인원과 이력 범위 구분 |
| 상태별 조회와 처리자 | HrUserQueryGqlControllerTest의 separatesAliasesInBothOrders, HrGroupQueryGqlControllerTest의 separatesEnabledDisabledAndNullInOneRequest, HrGroupUserMutationGqlControllerTest의 ignoresForgedActorOnAddAndEdit | 별칭별 상태 분리, 서버 처리자 사용 |
| 사용자 전환 | HrUserTransitionPolicyTest의 verifiesEveryEditPair, HrUserLifecycleIntegrationTest의 leaveAndReturn, endsMembershipOnOut, rejectsDeletionOfExistingUser | 전환 허용표, 휴직·복직, 퇴사 시 소속 정리, 물리 삭제 거부 |
| 이력 | RegisteredEventListenerHrMembershipTest의 recordsBothChangesAfterCommit, recordsNothingOnRollback, retriesFailedInsert, survivesLostCommitResponse | 커밋 후 두 종류 저장, 롤백 시 미저장, 재시도와 중복 방지 |

## 검사와 잔여 위험

§6 A·C·B를 각각 사전 실행 계획 확인 후 재실행했다. A 271/271, C 53/53 통과. B는 282/296으로 종료 1이다. 아래 기존 실패 14건과 XML의 시험 식별자·예외·메시지 및 건너뜀을 대조했다. 신규 실패나 누락은 없다. 그룹 캐시·경로와 메타 실패를 해결로 판정하지 않는다. JPA 단독은 NO-SOURCE이고 서비스의 H2 통합 검사를 사용했다. 관리자 일부 검사만 실행해 전체 서버·실제 키·운영 DB·외부 연동과 CI는 미확인이다. 소속 이력은 최대 세 번 시도하며 재시작 복구는 지원하지 않는다.

대상 개발 문서의 로컬 참조 379건에서 오류가 없었다. 문서만 바뀌어 Graphify는 2단계 결과를 유지했다.

2026-12-15 · V1.0.0 · local/task246 · Standard MEDIUM. [통합계획 v1](../../plans/2026_12/task_m100_246.md) §5·6 사전 일괄 승인에 따라 진행했다. Hyper-Waterfall과 Skill Router로 범위를 확인하고 java-coding-standards을 적용했다. 승인 경로와 공백을 대조했다. 추가 단계 승인은 요청하지 않는다. 다음 절차는 4단계다.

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

## 2026-12-15 독립 검증 1회차 후 보완

[FINAL 1회차](task_m100_246_verify.md)에서 DEF-01·02로 보류한 뒤 작업지시자가 기존 예산 내 문서 3곳 정정과 Batch 재개 및 독립 재검증을 승인했다. 업무 코드와 평가 기준은 변경하지 않았다.

- DEF-01은 일반 수정으로 orgYn=N만 지정하는 경로를 서비스와 JPA 어댑터에서 추적했다. 기간 충돌이 없으면 활성 상태를 유지하고 대표 변경 이벤트를 발행하지 않는다. 용어집에 일반 수정·교체·삭제 및 OUT을 구분했다. 이 사례는 정적 대조다.
- DEF-02는 이행 문서와 최초 기준 ADR, 39daa878e의 DBML을 대조했다. ADR 0002에 기존 사용자·부서 복합 키의 한계, ADR 0003에 과거 건수 조회와 동시 첫 등록 문제를 복원했다.

개발 문서와 평가 자료의 로컬 참조 683건을 확인했다. 4단계 결과 파일은 그대로이며 23개 ID와 11개 모듈이 일치한다. §6 D·A·C·B를 사전 실행 계획 확인 후 재실행했다. D 통과, A 271/271, C 53/53, B 282/296으로 기존 14건의 실패만 동일하다. E의 비교 차이는 0건이며 인터페이스 9개 선언이 동일하다. 문서 변경이므로 Graphify는 2단계 결과를 유지했다. 다음 절차는 전체 독립 재검증이다.
