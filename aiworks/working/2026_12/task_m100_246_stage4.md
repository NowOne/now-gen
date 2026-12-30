# [#246](https://github.com/NowOne/now-msa/issues/246) HR-07 · 4단계 HR 23개 발견과 11개 모듈의 참고 범위 재평가

[2026-12-12 회차](../../agents/evaluation/reports/2026-12-12/README.md#hr07)에서 최초 HR 검토와 #240~245 및 #247의 변경, #246의 선언·문서를 구분했다. 03·06 완료, 04·05 부분 평가를 유지한다. 발견 23건은 해결 6건, 부분 개선 13건, 재확인 2건, 미해결 2건이다. 전체 판정과 원래 ID를 보존하고 HR 보완 결과를 기록했다.

[모듈별 판정](../../agents/evaluation/reports/2026-12-12/projects/now-hr/06-ai-reference.md#hr07)에서 10개는 명시한 범위에서 조건부로 참고한다. 서비스 구현은 기존 실패 때문에 개선 후 재평가로 분류했다. 07은 변경하지 않았다.

## 검사와 잔여 위험

§6 D·A·C·B의 실행 계획 확인 후 실행했다. D 통과, A 271/271, C 53/53이다. B는 종료 1이며 282/296이다. 기준선 XML과 대조해 실패 14건의 식별자·예외·메시지가 동일하며 누락이나 건너뜀이 없음을 확인했다. E는 22/20/22열과 차이 0건, 주석을 제외한 선언 9개 일치다. ID 23개와 settings.gradle 하위 경로 11개를 집합으로 대조했다. 평가 문서 내부 참조 302건에 오류가 없었다.

운영 DB와 실제 인가·배포·CI, 그룹 리스너와 메타 실패의 후속 확인은 남는다. 문서만 바뀌어 Graphify는 2단계 결과를 유지했다. 평가 시에는 회차 파일 5개만 편집했고, 종료 후 단계 기록과 커밋은 승인된 Batch 절차에서 처리했다.

2026-12-15 · V1.0.0 · local/task246 · Standard MEDIUM. [통합계획 v1](../../plans/2026_12/task_m100_246.md) §5·6 사전 일괄 승인에 따라 진행했다. Hyper-Waterfall과 Skill Router로 범위를 확인하고 evaluate을 적용했다. 승인 경로와 공백을 대조했다. 추가 단계 승인은 요청하지 않는다. 다음 절차는 전체 독립 검증이다.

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
