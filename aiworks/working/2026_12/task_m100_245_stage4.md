# [#245](https://github.com/NowOne/now-msa/issues/245) HR-06 4단계 · JPA 사용자·그룹 공통 필드 변환과 조회별 반환 범위 분리

> **최종 적용 내용**은 [기존 매퍼 복원](#mapper)이다. v2에서 제거한 매퍼를 후속 지시에 따라 복원했다.

최초 구현에서는 HrDtoMapper에서 사용자 31개와 그룹 17개 공통 필드를 변환한다. 단독 조회의 원문·암호문 처리와 소속 조회의 표시 정보 범위를 각각 유지했다. 변경 전후 대상 검사 45건을 통과했다. [통합계획 v1](../../plans/2026_12/task_m100_245.md) §5·6의 사전 일괄 승인 범위이며 별도 단계 승인을 요청하지 않는다.

V1.0.0 · local/task245 · Standard MEDIUM · 2026-12-15. Hyper-Waterfall과 Skill Router로 승인·영향 범위를 대조하고 프로젝트 Java 규칙에 따라 직접 구현과 자체 검토를 진행했다.

## 최초 구현과 검토

[사용자·그룹 엔티티] → [공통 필드] → [조회별 연락처·그룹 정보 구성]

세 어댑터의 주입 필드 이름을 타입에 맞췄다. 저장소 내부에서 이전 이름을 참조하는 외부 코드가 없는지 확인했다. 공개·확장 메서드와 트랜잭션·빈 선언을 대조했다. 사용자와 그룹의 단독·중첩 필드, 그룹 포함 조건과 빈 페이지를 검사하고, 같은 H2 자료를 매번 새 영속성 컨텍스트에서 조회했다. 실제 복호화 대신 구별 가능한 시험값을 사용했다.

| 조회 | 행 수 | 변경 전 SQL / 엔티티 추가 조회 | 변경 후 SQL / 엔티티 추가 조회 |
|---|---:|---:|---:|
| 목록 | 1 | 1 / 0 | 1 / 0 |
| 목록 | 2 | 1 / 0 | 1 / 0 |
| 페이지 | 1 | 3 / 1 | 3 / 1 |
| 페이지 | 2 | 4 / 2 | 4 / 2 |

기존 페이지 조회에서는 행마다 사용자 연관 조회가 발생한다. 공통 어댑터가 페이징 시 fetch join을 제한하고 사용자 연관은 즉시 로딩된다. 쿼리와 로딩 정책은 유지했으며, 변환 분리로 추가된 조회는 없다.

- [HrGroupJPAdapterRepository.java](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java)
- [HrGroupUserJPAdapterRepository.java](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java)
- [HrUserJPAdapterRepository.java](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java)
- [HrGroupUserIntegrationSupport.java](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java)
- [HrGroupUserQueryIntegrationTest.java](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java)
- HrDtoMapper.java는 최초 구현 후 작업지시자의 요청으로 제거했다.

## 검증과 다음 단계

대상 검사 명령은 다음과 같다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrGroupUserQueryIntegrationTest' --tests '*HrUserLifecycleIntegrationTest'
```

- 변경 전 전체 비교 B는 서비스 구현 234/248, 연동 14/14, GraphQL 서비스 12/12, 컨트롤러 15/15였다. A는 서비스 223건과 다른 세 모듈 41건, C는 관리자 53건이 통과했다.
- 변경 후 A 270건·C 53건 통과, B 295건 중 281건 통과. 기존 실패 14건 일치. A·C 종료 0, B 종료 1이다. 기존 XML과 이름·예외·원인을 대조했고 신규 실패·누락·건너뜀이 없다. JPA 단독 테스트는 NO-SOURCE이며 서비스 모듈에서 H2와 실제 어댑터를 검사했다.
- 각 명령은 dry-run 후 실행했다. 4개 모듈 컴파일 및 Spotless 검사 통과. GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update . 실행 완료. SQL 파서 미설치와 일부 소스 추출 한계는 남는다.
- 운영 DB 및 전체 서버 기동은 제외했다. 변경 범위와 공백을 확인하고 단계 커밋을 마친 뒤 전체 독립 검증을 진행한다.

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

<a id="restore" name="restore"></a>

## 4단계 보완 · 어댑터별 DTO 변환 복원

작업지시자의 직접 지시로 [변경계획 v2](../../plans/2026_12/task_m100_245_v2.md)를 적용했다. 최초 기준 b20545eef와 비교해 HrGroupJPAdapterRepository와 HrUserJPAdapterRepository 각 1개, HrGroupUserJPAdapterRepository 2개의 convertToDTO 구현이 일치한다. 공통 변환기 파일 및 Java 참조는 남아 있지 않다. 주입 이름과 기존 소스 주석 정리, 1~3단계 및 모든 테스트를 유지했다.

[직접 조회] ── 사용자·그룹 어댑터 → [조회별 필드 포함 DTO]

[소속 조회] ── 소속 어댑터 → [표시 연락처와 선택한 연관만 포함한 DTO]

복원 전후 같은 대상 검사 45건이 각각 통과했다. 목록 1·2행의 SQL/연관 조회는 1/0과 1/0, 페이지는 3/1과 4/2로 최초 기준과 같다. 중복 매핑은 복원으로 다시 남으므로 필드 변경 시 직접·중첩 조회를 함께 대조한다.

v1 §6의 원문 명령을 dry-run 확인 후 실행했다. A 270건과 C 53건이 통과했다. 컴파일과 Spotless 검사도 통과했다. B는 295건 중 281건이 통과했고 위 14건은 같은 원인으로 실패했다. 새 실패와 누락·건너뜀이 없다. Graphify를 다시 갱신했다. 6번째 커밋 이후 전체 변경에 대해 독립 검증 2회차를 수행한다.

<a id="mapper" name="mapper"></a>

## 4단계 재보완 · 기존 매퍼 복원

[통합계획 v3](../../plans/2026_12/task_m100_245_v3.md) 실행 중 작업지시자가 기존 매퍼 복원을 지시했다. [HrDtoMapper.java](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrDtoMapper.java)와 세 어댑터가 최초 구현 82ea61597의 파일과 바이트 단위로 일치한다. 직접·중첩 사용자 공통 31개와 그룹 공통 17개 필드를 다시 공유하고, 연락처·소유자·경로·깊이는 조회별 반환 범위를 유지한다.

복원 전 45건이 통과했다. 복원 후 같은 사례를 포함한 [통합 대상 검사](task_m100_245_stage1.md#integration) 96건이 통과했다. 목록 1·2행의 SQL/연관 추가 조회는 각각 1/0, 페이지는 3/1과 4/2로 기존과 같다. A 271건·C 53건, 컴파일·Spotless 통과. B는 282/296으로 기존 실패 14건만 남는다. Graphify 갱신 후 1단계 보완과 함께 독립 재검증을 진행한다.
