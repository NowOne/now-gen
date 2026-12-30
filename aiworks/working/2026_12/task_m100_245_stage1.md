# [#245](https://github.com/NowOne/now-msa/issues/245) HR-06 1단계 · 소속 기간과 퇴사 처리 분리

> **최종 적용 내용**은 [1단계 보완](#integration)이다. 퇴사 처리는 서비스 내부에서 수행한다.

최초 구현은 대표 자격과 일반 소속 기간 검증을 분리하고 기간 보정과 퇴사 시점 판단을 내부 정책으로 옮겼다. 변경 전후 대상 검사 50건을 통과했다. [통합계획 v1](../../plans/2026_12/task_m100_245.md) §5·6의 사전 일괄 승인 범위이며 별도 단계 승인을 요청하지 않는다.

V1.0.0 · local/task245 · Standard MEDIUM · 2026-12-15. Hyper-Waterfall과 Skill Router로 승인·영향 범위를 대조하고 프로젝트 Java 규칙에 따라 직접 구현과 자체 검토를 진행했다.

## 구현과 검토

[사용자 잠금] → [대표 해제 및 발행] → [일반 소속별 처리] → [미래 예약만 추가 발행]

종료된 행과 시작 누락은 보존한다. 퇴사 시각과 같은 시작은 무효화만 한다. cleanupPreservesEventOrderAcrossBoundary에서 앞뒤 순서와 결과 목록을 고정했다. 기존 자격 오류·중복·정규화·롤백 검사도 유지했다. 등록과 수정의 검증 순서 및 잠금 위치는 동일하다.

최초 필수 검사에서 추가 테스트의 줄바꿈이 지적됐다. 재개 승인 후 수동 정리 과정에서 dept 선언이 한 줄 더 나뉜 것을 바로잡아 동일 검사를 통과했다. 자동 포맷은 실행하지 않았다.

- [HrGroupUserRepository.java](../../../now-hr/now-hr-persistence/src/main/java/com/nowone/hr/persistence/HrGroupUserRepository.java)
- [DefaultHrGroupUserService.java](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)
- [HrGroupUserValidator.java](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/validator/HrGroupUserValidator.java)
- [DefaultHrGroupUserServiceTest.java](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java)
- [HrGroupUserService.java](../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupUserService.java)
- 최초 구현에 추가한 HrGroupUserEndPolicy.java는 v3에서 서비스로 통합했다.
- [HrGroupUserPeriodPolicy.java](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/HrGroupUserPeriodPolicy.java)

## 검증과 다음 단계

대상 검사 명령은 다음과 같다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupUserServiceTest' --tests '*HrGroupUserPeriodOverlapTest' --tests '*HrGroupUserHistoryIntegrationTest'
```

- 변경 전 전체 비교 B는 서비스 구현 234/248, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 15/15였다. A는 서비스 223건과 다른 세 모듈 41건, C는 관리자 53건이 통과했다.
- 변경 후 A 265건·C 53건 통과, B 290건 중 276건 통과. 기존 실패 14건 일치. A·C 종료 0, B 종료 1이다. 기존 XML과 이름·예외·원인을 대조했고 신규 실패·누락·건너뜀이 없다. JPA 단독 테스트는 NO-SOURCE이며 서비스 모듈에서 H2와 실제 어댑터를 검사했다.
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

<a id="integration" name="integration"></a>

## 1단계 보완 · 소속 종료 처리 통합

[통합계획 v3](../../plans/2026_12/task_m100_245_v3.md) 승인 후 HrGroupUserEndPolicy.java를 제거했다. 종료·무효화할 DTO를 만드는 기존 보호 메서드로 구현을 옮기고 일반 소속의 퇴사 분기를 DefaultHrGroupUserService.cleanupAdditionalRelationsForOut에 모았다. 트랜잭션과 잠금, 대표 해제 순서는 유지했다.

[대표 처리 후] ── 현재 소속 → [종료] · 동시 시작 → [무효화] · 미래 예약 → [무효화 후 발행]

기존 1단계 검사 50건은 변경 전에 통과했다. 기존 재정의 지점을 검증하는 cleanupRespectsOverriddenPeriodChecks를 추가했다. isStartedAt과 isFutureReservedAt에서 처리 대상을 제외해도 기존 구현은 저장을 2회 호출해 이 테스트만 실패했다. 서비스에 통합한 뒤에는 변경 목록이 비고 저장과 발행 모두 0회였다. 기존 effectiveEndTime을 퇴사 처리에서도 다시 사용한다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupUserServiceTest' --tests '*HrGroupUserPeriodOverlapTest' --tests '*HrGroupUserHistoryIntegrationTest'
```

4단계 조회 검사를 함께 실행해 96건이 통과했다. v1 §6 A 271건·C 53건과 컴파일·Spotless를 통과했다. B 296건 중 282건이 통과했고 기존 실패 14건은 위와 같다. 각 명령은 dry-run을 거쳤다. Graphify 갱신을 완료했다. 1·4단계 보완을 같은 구현 커밋에 포함하고 전체 독립 검증 3회차를 진행한다.
