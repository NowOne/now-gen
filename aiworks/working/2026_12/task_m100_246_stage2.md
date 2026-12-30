# [#246](https://github.com/NowOne/now-msa/issues/246) HR-07 · 2단계 HR 빈 선택 예시와 관리 서버 조립 근거 정리

[모듈 안내](../../../docs/modules/now-hr.md)에 11개 프로젝트의 진입점과 함께 빈 선택 근거, 실제 SDL, 테스트를 연결했다. HrGroupService는 #245에서 과거 예시가 이미 제거됐다. 이번에는 GraphQL 계약 5개와 메타 서비스·저장소 4개의 설정 예시를 실제 기본 구현 이름으로 바꿨다.

[관리 서버 의존성] → [com.nowone 하위 기본 구현 스캔] → [생성자 또는 HrBeanConfig 인자 타입으로 주입]

아홉 인터페이스의 주석·공백을 제거해 최초 기준과 비교했다. 선언이 일치하고 각 주석의 이름에 대응하는 구현 빈을 확인했다. HR의 캐시 한정자와 AM의 설정 기반 pickBean은 적용 지점이 다르다. XML의 userpost 예시는 주석이다.

## 검사와 잔여 위험

§6 D·A·C를 dry-run 후 실행했다. 컴파일·Spotless와 A 271건, C 53건 모두 통과했다. B는 3단계에서 다시 실행한다. 안내 문서 내부 링크 69개를 대조했다. 실제 서버 전체 기동과 모든 GraphQL 요청은 검사하지 않았다. GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update . 실행 완료. SQL 파서 부재와 일부 파일의 불완전한 추출 때문에 설정·소스도 직접 확인했다.

2026-12-15 · V1.0.0 · local/task246 · Standard MEDIUM. [통합계획 v1](../../plans/2026_12/task_m100_246.md) §5·6 사전 일괄 승인에 따라 진행했다. Hyper-Waterfall과 Skill Router로 범위를 확인하고 java-coding-standards을 적용했다. 승인 경로와 공백을 대조했다. 추가 단계 승인은 요청하지 않는다. 다음 절차는 3단계다.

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
