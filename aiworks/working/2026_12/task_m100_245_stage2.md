# [#245](https://github.com/NowOne/now-msa/issues/245) HR-06 2단계 · 사용자 프로필 변경과 상태 전환 처리 분리

프로필 입력의 변경 여부와 저장할 필드를 HrUserProfilePatch에 모으고 사용자 잠금과 상태 전환에 따른 소속 처리는 서비스에 유지했다. 변경 전후 대상 검사 74건을 통과했다. [통합계획 v1](../../plans/2026_12/task_m100_245.md) §5·6의 사전 일괄 승인 범위이며 별도 단계 승인을 요청하지 않는다.

V1.0.0 · local/task245 · Standard MEDIUM · 2026-12-15. Hyper-Waterfall과 Skill Router로 승인·영향 범위를 대조하고 프로젝트 Java 규칙에 따라 직접 구현과 자체 검토를 진행했다.

## 구현과 검토

[사용자 잠금] → [전환·아이디 검증] → [변경 없는 연락처 제외] → [프로필과 전환 판단] → [필요한 소속 처리와 저장·발행]

editsProfileAndStatusTogether는 이름과 휴직을 동시에 요청할 때 한 번만 저장·발행하고 처리자 외에 등록자와 대표 부서 입력을 전달하지 않는지 검증한다. 상태만 변경하거나 같은 연락처를 다시 보낼 때의 기존 검사와 퇴사·삭제 거부 검사도 통과했다. 연락처 비교·암호화 및 기존 전환 정책 구현은 그대로 두었다.

- [HrUserRepository.java](../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrUserRepository.java)
- [DefaultHrUserService.java](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java)
- [DefaultHrUserServiceTest.java](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java)
- [HrUserService.java](../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrUserService.java)
- [HrUserProfilePatch.java](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/HrUserProfilePatch.java)

## 검증과 다음 단계

대상 검사 명령은 다음과 같다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrUserServiceTest' --tests '*HrUserTransitionPolicyTest' --tests '*HrUserLifecycleIntegrationTest' --tests '*DefaultHrUserStatusServiceTest'
```

- 변경 전 전체 비교 B는 서비스 구현 234/248, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 15/15였다. A는 서비스 223건과 다른 세 모듈 41건, C는 관리자 53건이 통과했다.
- 변경 후 A 266건·C 53건 통과, B 291건 중 277건 통과. 기존 실패 14건 일치. A·C 종료 0, B 종료 1이다. 기존 XML과 이름·예외·원인을 대조했고 신규 실패·누락·건너뜀이 없다. JPA 단독 테스트는 NO-SOURCE이며 서비스 모듈에서 H2와 실제 어댑터를 검사했다.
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
