# [#245](https://github.com/NowOne/now-msa/issues/245) HR-06 3단계 · 그룹 계층 이동과 비활성화·삭제 검증 구분

부모 이동에 필요한 유형과 깊이 계산, 비활성화 제약, 변경 이벤트 생성을 분리했다. 변경 전후 대상 검사 26건을 통과했다. [통합계획 v1](../../plans/2026_12/task_m100_245.md) §5·6의 사전 일괄 승인 범위이며 별도 단계 승인을 요청하지 않는다.

V1.0.0 · local/task245 · Standard MEDIUM · 2026-12-15. Hyper-Waterfall과 Skill Router로 승인·영향 범위를 대조하고 프로젝트 Java 규칙에 따라 직접 구현과 자체 검토를 진행했다.

## 구현과 검토

[공통 트리의 이동 검사] → [부모 유형·깊이 확인] → [저장·경로 갱신] → [부모 변경 시 발행]

rejectsParentOfDifferentType은 가상그룹 아래로 부서를 이동할 때 TYPE_MISMATCH와 groupType을 반환하고 저장·이벤트가 없음을 검증한다. 부모 잠금과 형제 순번 처리는 기존 공통 트리 서비스가 담당한다. 비활성화할 때만 하위 부서의 대표 소속을 검사하며 삭제 검증은 기존 그룹 기준이다. 발행 시 캐시 회사 키를 구성하는 동작과 이벤트별 전후 값, 발행 횟수를 대조했다.

- [HrGroupRepository.java](../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupRepository.java)
- [DefaultHrGroupService.java](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java)
- [HrGroupValidator.java](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupValidator.java)
- [DefaultHrGroupServiceTest.java](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java)
- [HrGroupService.java](../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupService.java)

## 검증과 다음 단계

대상 검사 명령은 다음과 같다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupServiceTest' --tests '*DefaultHrGroupLifecyclePolicyTest' --tests '*HrGroupCacheInvalidationTest'
```

- 변경 전 전체 비교 B는 서비스 구현 234/248, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 15/15였다. A는 서비스 223건과 다른 세 모듈 41건, C는 관리자 53건이 통과했다.
- 변경 후 A 267건·C 53건 통과, B 292건 중 278건 통과. 기존 실패 14건 일치. A·C 종료 0, B 종료 1이다. 기존 XML과 이름·예외·원인을 대조했고 신규 실패·누락·건너뜀이 없다. JPA 단독 테스트는 NO-SOURCE이며 서비스 모듈에서 H2와 실제 어댑터를 검사했다.
- 각 명령은 dry-run 후 실행했다. 4개 모듈 컴파일 및 Spotless 검사 통과. GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update . 실행 완료. SQL 파서 미설치와 일부 소스 추출 한계는 남는다.
- 운영 DB 및 전체 서버 기동은 제외했다. 변경 범위와 공백을 확인하고 단계 커밋을 마친 뒤 다음 단계에 진입한다.

### 변경 전부터 남은 실패

그룹 리스너의 전역 캐시 호출 3건과 부모 경로 1건, 메타 삭제 값 2건, 부서 검증 예외 6건, 미사용 모의 설정 2건이다.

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
