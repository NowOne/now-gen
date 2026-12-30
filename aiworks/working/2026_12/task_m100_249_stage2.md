# [#249](https://github.com/NowOne/now-msa/issues/249) HR 회귀 · 2단계 사용자와 그룹 메타 논리 삭제 및 입사·캐시 검증

두 메타 서비스는 저장 행에 상태와 처리자만 반영한다. REMOVE에는 원본과 비활성화 결과가 담긴다. 기존 삭제 검사 두 건은 원본 조회를 설정하고 반환값, 변경 필드, 발행 전후를 대조한다. 이미 비활성인 행과 없는 행을 분리하고 저장 오류까지 발행이 없는지 검사했다. 사용자 테스트에서 old 설정과 missing 호출을 함께 둔 탓에 Mockito가 거부해 보류했다. 작업지시자의 2~4단계 재개 승인에 따라 엄격 설정을 유지하고 각 테스트에 필요한 설정만 두었다.

- 두 HR 어댑터는 DTO·OID 직접 삭제를 모두 거부한다. 격리 H2에서 행과 소유자, 유형, 값 및 처리자를 확인했다.
- 입사 성공 시 예정 부서가 사라져야 한다는 단언은 승인된 보존 방침에 따라 같은 OID의 비활성 행, 최초 확정자와 원본 값 단언으로 바꿨다. 강제 실패 직전 비활성화와 롤백 후 활성 복구, 사용자·대표 복원과 타 메타 보존을 확인했다.
- 사용자 정보와 회사별 목록의 반환값·캐시에서 DISABLED를 제외한다. 상태 미지정 데이터와 이력·GraphQL 필터는 유지한다. 기존 캐시를 일괄 삭제하지 않는다. [업무 기준](../../../docs/reference/now-hr/membership.md)에 기록했다.

## 검사와 잔여 위험

각 명령은 먼저 --dry-run으로 범위를 확인했다. 다음 순서로 두 서비스 결과 null, 두 어댑터 예외 미발생, 입사 처리자 null, 두 캐시의 비활성 행 포함을 각각 재현했다. 수정 후 동일 대상이 모두 통과했다. 서비스 클래스와 수명주기 검사도 통과했다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrUserMetaServiceTest.remove_shouldPublishRemoveEventWithDeletedSnapshot'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrGroupMetaServiceTest.remove_shouldPublishRemoveEventWithDeletedSnapshot'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrMetaRemovalIntegrationTest.preservesUserMetadata'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrMetaRemovalIntegrationTest.preservesGroupMetadata'
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*DefaultHrUserStatusServiceTest.confirmAdmission_shouldRemovePlannedDeptAfterSuccessfulAdmissionConfirmation'
./gradlew --offline --console=plain :now-hr:now-hr-inter-default:test --rerun --tests '*DefaultHrUserInfoInterServiceTest.get_shouldAttachMetaListAndCacheEncryptedUserOnCacheMiss'
./gradlew --offline --console=plain :now-hr:now-hr-inter-default:test --rerun --tests '*DefaultHrGroupInterServiceTest.listDept_shouldLoadMetaWithSingleInQueryGroupByGroupOidAndCacheEnrichedList'
```

- 수행계획 §6 A2 서비스 79건과 연동 14건, C 관리자 53건, F 포맷 통과. 건너뜀 0건.
- 비교 B는 307건 중 303건 통과, 4건 실패, 건너뜀 0건이다. 서비스 261/265, 나머지 42/42다. XML에서 아래 그룹 리스너 4건의 이름·예외가 일치했고 기존 297건 누락은 없다. 컴파일과 포맷 검사는 통과했다.
- Graphify 갱신 완료. SQL 파서 미설치로 SQL 12개 미추출, 일부 파일 부분 추출 경고가 있다. DB별 SQL과 실데이터는 검증 대상에서 제외했다.

2026-12-15 · V1.0.0 · local/task249 · Full HIGH. [수행계획 v1](../../plans/2026_12/task_m100_249.md) §5·6과 [구현계획 v1](../../plans/2026_12/task_m100_249_impl.md) 사전 일괄 승인에 따라 진행했다. Hyper-Waterfall과 Skill Router로 범위를 확인하고 diagnosing-bugs, tdd, java-coding-standards을 적용했다. 승인 경로와 공백을 대조했다. 추가 단계 승인은 요청하지 않는다. 다음 절차는 3단계다.

### 변경 전 기준선

B는 서비스 241/255, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 15/15와 HR 공통 1/1이었다. C는 관리자 53/53이다. B와 개별 선별 검사는 합산하지 않는다.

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
