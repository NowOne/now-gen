# [#244](https://github.com/NowOne/now-msa/issues/244) 소속 변경 이력과 장애 복구 · 독립 검증 보고서

## 검증 1회차 · FINAL

**FAIL** · 관리자 로그인 사용자의 OID가 대표 소속 삭제 시 누락되고 등록·수정 시 입력값을 신뢰한다. 필수 검사는 통과했으나 처리자 정확성은 충족하지 못했다. 기존 4단계 커밋을 유지하고 관리자 입력 경계와 검증 범위에 대한 승인을 기다린다.

### 1. 대상과 독립성

- GitHub NowOne/now-msa [#244](https://github.com/NowOne/now-msa/issues/244) · Batch 진입 전 공식 이슈 원문과 승인 근거는 `aiworks/.scratch/workflow/state/task_github_244.md`에 보관했다.
- [수행계획 v1](../../plans/2026_12/task_m100_244.md)과 [구현계획 v1](../../plans/2026_12/task_m100_244_impl.md) · Full HIGH Batch 1~4단계 · 최초 기준과 규칙 `5dc52cfa154d634f97ad8b232b28139c43231d0c`.
- `local/task244` · `/Users/nowone/.codex/worktrees/task244/now-msa` · HEAD `83179fff9fb3a61040cf26bdc6c3507a2b88817e` · 트리 `20588c0a515c20381c37f4eaeb5dc3f5ea6ce9ac`.
- 구현에 참여하지 않은 `/root/verify244`가 2026-12-14 18:54~18:57:58 KST에 Gradle 9.1.0 오프라인과 격리 H2로 검사했다. 최초 회차다.
- 검증 전후 HEAD·트리·인덱스·작업 파일이 일치했고 미추적 파일은 없었다. 기준 대비 변경 SHA-256은 `58192e30cbb0f705f5511f460413fa7bca3890b2047ec1acf6f3eebddbfd31a6`로 동일했다. 허용 27개 중 변경 23개, 4커밋이다.

### 2. 수락 조건과 설계 검토

| ID | 요구사항 | 확인 근거와 실제 결과 | 판정 |
|---|---|---|---|
| REQ-01 | 발행·등록·저장·조회 | DefaultHrGroupUserService → HrGroupUserHistory → HrGroupUserHistoryRecorder → Share addEvent/listEvent. 직접 호출과 관리자 Spring 프록시·Share JPA 조립 검사를 구분했다. | PASS |
| REQ-02 | 상태·건수·처리자·대상 | HrGroupUserHistoryIntegrationTest, HrGroupUserConcurrencyIntegrationTest, RegisteredEventListenerHrMembershipTest에서 DISABLED·예약별 1건·커밋 실패 및 롤백 0건·경계 제외와 주어진 처리자·대상 보존을 확인했다. 실제 관리자 입력에서 DEF-01을 발견했다. | FAIL |
| REQ-03 | 장애 탐지·재시도·중복 방지 | HrGroupUserHistoryRecorderTest와 관리자 이력 검사에서 새 트랜잭션·동일 키 최대 3회 저장·최종 오류·불일치 거부·응답 유실 후 DB 1행을 확인했다. 첫 예약의 실패 뒤 OUT과 후속 처리를 확인했다. | PASS |
| REQ-04 | #182와 등록 리스너 | HrBeanConfig와 S0 목록 유지. RegisteredEventListenerHrFailureTest에서 4종 비동기 실패·수동 재전달·업무 표식·회사별 캐시 호출·롤백을 확인했다. | PASS |

기존 단언을 삭제하거나 완화하지 않았다. 직접 호출을 제거한 테스트는 서비스에서 실제로 발생한 요청을 관찰한다. 공통·Share 운영 코드와 스키마는 유지했다. 단계 커밋을 역순으로 되돌려도 저장된 이력을 보존하는 방침을 검토했다.

### 3. 검사와 회귀 비교

| 구분 | 실행 | 종료 | 통과 | 실패 | 건너뜀·누락 |
|---|---|---|---|---|---|
| 사전 검사 | 수행계획 §6 A·B 각각 `--dry-run`, 5개 모듈에서 생성 태스크 없음 | 0·0 | — | — | — |
| 필수 | §6 A 원문 | 0 | 191 | 0 | 0 |
| 비교 | §6 B 원문 | 1 | 199 | 4 | 0 |
| 공백 검사 | `git diff --check 5dc52cfa1...HEAD`와 기준·후보 트리 대조 | 0 | — | — | — |

A는 HR 111, Share 연동 1·서비스 22·영속성 10, 관리자 47건이다. B는 HR 123건이고 나머지 모듈은 A와 같다. `/private/tmp/now244.i2pHisfS/xml/`의 HR 기준 113건은 식별자·실패 유형·메시지·건너뜀까지 모두 일치했다. 나머지는 §6의 기준선·변경 내역과 실행 XML을 대조했다.

기존 실패는 전부 `HrGroupEventListenerTest`에서 발생했다.

- `onEdited_shouldRemoveBeforeAndAfterCachesAndUpdateChildrenPath`와 `onAdded_shouldRemoveCacheAndUpdateChildrenPath`에서 HR_DEPT_LIST_ALL 삭제 호출이 없어 WantedButNotInvoked가 발생했다.
- `onAdded_shouldUseSelfOidWhenRootGroupPathChanges`에서 HR_VUGROUP_LIST_ALL 삭제 호출이 없어 WantedButNotInvoked가 발생했다.
- `onPathChanged_shouldRequestDeptFullPathRecalculationAfterCommit`에서 기대한 new-parent가 null이어서 AssertionFailedError가 발생했다.

### 4. 결함과 재검증

**DEF-01 · HIGH · 차단** · 관리자 대표 부서 변경 이력의 처리자를 신뢰할 수 없다.

- 정적 재현 경로는 활성 대표 관계의 `hrGroupUser.remove(oid)`다. 공통 컨트롤러의 remove가 [소속 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java#L37)에서 OID만 채운 DTO를 받는다. [소속 서비스](../../archive/sources.md#defaulthrgroupuserservice-l413)는 비어 있는 updateUser를 REMOVE 처리자로 발행한다. HrGroupUserHistory와 ShareHistoryJPAdapterRepository가 null을 그대로 전달하며 DB도 이를 허용한다.
- 등록·수정 시 컨트롤러의 inputToDTO는 입력의 insertUser와 updateUser를 전달한다. 서비스는 이를 처리자에 사용한다. 기대값은 [소속 기준 §3.3](../../../docs/reference/now-hr/membership.md#33-대표-부서-이력-필드)의 실제 처리자다. 기존 삭제 테스트와 관리자 OUT 검사는 처리자 값을 미리 제공해 이 경로를 발견하지 못했다.
- 수정 후에는 로그인 OID가 누락·위조된 요청값에 우선하고 처리자가 없는 요청을 거부하는지 등록·수정·삭제 모두 검증한다. 최초 기준부터 새 후보까지 전체 A·B와 추가 검사를 다시 실행한다.

### 5. 추가 테스트와 미검증 항목

추가 테스트 파일 없이 승인된 명령을 독립 실행했다. DEF-01은 코드 대조로 확인했다. 전체 서버·실제 GraphQL 요청, 운영 DB, Spotless는 승인 범위 밖이다. 기존 네 리스너의 재전달은 시험에서만 수행했다. 재시도 소진과 커밋 직후 프로세스 종료에 따른 누락 위험은 남는다.

### 6. 회차 판정

**FAIL** · DEF-01을 해소할 GraphQL 컨트롤러와 검사 범위는 v1 §5·6 밖이다. 주관자는 Batch를 보류하고 범위 변경 및 재개 승인 후 수정·재검증한다.

## 검증 2회차 · FINAL

**PASS** · 1회차의 DEF-01이 해소됐다. 필수 검사 A·C 206건이 통과했고 비교 B의 기존 4건 외에 신규 실패나 누락이 없다.

### 1. 대상과 독립성

- GitHub NowOne/now-msa [#244](https://github.com/NowOne/now-msa/issues/244) · 공식 확인본과 승인 기록은 1회차와 같은 상태 파일에 있다. Full HIGH Batch 1~4단계 전체에 [수행계획 v2](../../plans/2026_12/task_m100_244_v2.md)와 [구현계획 v2](../../plans/2026_12/task_m100_244_impl_v2.md)의 보완을 반영했다.
- 검증자 `/root/verify244`는 두 회차 모두 구현에 참여하지 않았다. 2026-12-14 19:05:03~19:06:58 KST, Gradle 9.1.0 오프라인·격리 H2에서 직접 검사했다.
- `local/task244` · `/Users/nowone/.codex/worktrees/task244/now-msa` · 최초 기준 및 규칙 `5dc52cfa154d634f97ad8b232b28139c43231d0c`.
- HEAD `97171960b556e47536fc8c6ba6b07de7957a1778` · 트리 `f146765f5a5e1d85d7a9a524d36a0b16f7ff49a0`. 전후 HEAD·트리·인덱스·작업 파일이 일치했다. 미추적 파일은 없었다. 기준 대비 변경 SHA-256은 `e22e40ab9763526d09fd93cd7248caf251b9df4d159e9ce16b7544e944c62b60`로 동일했다.
- 허용 경로 31개 중 28개 변경, 5커밋이다. 첫 검증 이후 변경한 6개 파일과 최초 기준부터의 누적 변경을 대조했다.

### 2. 수락 조건과 설계 검토

| ID | 요구사항과 확인 결과 | 판정 |
|---|---|---|
| REQ-01 | DefaultHrGroupUserService의 두 발행 지점, HrGroupUserHistory의 커밋 콜백, HrGroupUserHistoryRecorder의 별도 트랜잭션과 Share 저장·조회 경로를 확인했다. 직접 호출과 관리자 격리 조립 검사를 구분했다. | PASS |
| REQ-02 | 대표 변경·해제와 미래 예약의 DISABLED, 커밋 후 사건별 한 건, 롤백·커밋 실패 0건, 시각 경계와 사용자·처리자 매핑을 확인했다. v2에서 관리자 입력 경계를 보완했다. | PASS |
| REQ-03 | 최대 세 번의 동일 키 저장, 최종 응답 유실 후 확인, 다른 사건 거부, 최종 오류 로그, DB 한 행과 OUT·후속 예약 유지를 확인했다. | PASS |
| REQ-04 | #182 미등록 결정과 기존 HR 리스너 네 종류를 유지했다. 비동기 장애, 시험용 재전달, 회사별 캐시 무효화 호출과 롤백을 확인했다. | PASS |

기존 단언의 삭제나 완화는 없었다. 회사 바인딩과 GraphQL 매핑, 소속 대상을 보존하고 JPA 수정 시 등록자를 null로 넘겨 기존 등록자를 유지한다. 공통·Share 운영 코드, 스키마와 등록 목록은 바뀌지 않았다. 보완 커밋만 되돌리면 DEF-01이 재발한다.

### 3. 검사와 회귀 비교

| 검사 | 직접 실행한 명령 | 종료 | 통과 | 실패 | 건너뜀·누락 |
|---|---|---|---|---|---|
| 사전 | A·B·C 각각 `--dry-run`, 생성 태스크 없음 | 모두 0 | — | — | — |
| 필수 A | 수행계획 v1 §6 A 원문 | 0 | 191 | 0 | 0 |
| 필수 C | 수행계획 v2 §6 C 원문 | 0 | 15 | 0 | 0 |
| 비교 B | 수행계획 v1 §6 B 원문 | 1 | 199 | 4 | 0 |
| 공백 | `git diff --check 5dc52cfa1...HEAD`와 기준·후보 트리 대조 | 0 | — | — | — |

A는 HR 111건, Share 연동 1·서비스 22·영속성 10건, 관리자 47건을 실행했다. B는 HR 123건, 다른 모듈은 A와 같다. 1회차 §3의 기준 HR 113건과 식별자·예외·메시지·건너뜀이 일치했다. 기존 그룹 리스너의 전역 키 삭제 미호출 세 건과 새 부모 기대 불일치 한 건만 동일하게 남았다.

### 4. 결함과 재검증

**DEF-01 · HIGH · 해소** · [소속 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java)가 LoggedInfoService의 로그인 OID를 사용한다. 등록은 등록자와 수정자 모두 로그인한 사용자, 수정은 기존 등록자를 보존하고 수정자만 로그인한 사용자, 삭제는 대상 OID와 관리자를 전달한다. 로그인 정보나 OID가 없거나 공백이면 ACCESS_DENIED로 거부한다.

[회귀 검사](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlControllerTest.java)의 `identifiesRemovalActor`, `ignoresForgedActorOnAddAndEdit`, `rejectsMissingActor`, `bindsActorInGraphqlMappings`는 수정 전 actor-red.log에서 모두 실패했고 C에서 기존 11건과 함께 통과했다.

### 5. 추가 테스트와 미검증 항목

검증자는 파일을 추가하거나 수정하지 않았다. GraphQL 검사는 최소 스키마와 서비스 대역을 사용했다. 관리자 전체 기동·운영 DB·Spotless는 승인 범위 밖이다. 기존 네 리스너의 재전달은 시험에서만 수행했다. 소속 이력은 재시도 소진 또는 커밋 직후 프로세스 종료 시 누락될 수 있다.

### 6. 회차 판정

**PASS** · DEF-01을 포함한 전체 수락 조건을 충족했다. 최종 승인과 통합은 별도 절차로 진행한다.

## 검증 3회차 · FINAL

**PASS** · 소속 리스너 한 종류를 추가하고 서비스의 직접 예약을 제거해 이력 저장 경로를 한 곳으로 유지했다. 필수 207건을 통과했고 기존 DEF-01 해소를 재확인했다.

### 1. 대상과 독립성

- GitHub NowOne/now-msa [#244](https://github.com/NowOne/now-msa/issues/244) · 공식 원문과 승인 근거는 `aiworks/.scratch/workflow/state/task_github_244.md`에 보관했다.
- Full HIGH Batch 1~4단계, 수행·구현계획 v1~v3. [수행계획 v3](../../plans/2026_12/task_m100_244_v3.md)와 [구현계획 v3](../../plans/2026_12/task_m100_244_impl_v3.md)에서 작업지시자가 소속 리스너 등록과 두 클래스 구성을 승인했다.
- 구현 미참여 검증자 `/root/verify244` · 2026-12-14 19:19:29~19:21:45 KST · 오프라인 Gradle 9.1.0과 격리 H2.
- `local/task244` · `/Users/nowone/.codex/worktrees/task244/now-msa` · 최초 기준과 규칙 `5dc52cfa154d634f97ad8b232b28139c43231d0c`.
- HEAD `9726bd17f94ad96e6645f17c7447b86b6cf40fd8` · 트리 `c3a6eec723ec8a1c9e8339c0811b96ebf812a9c3`. 실행 전후 HEAD·트리·인덱스·작업 파일 일치, 미추적 파일 없음. 기준 대비 변경 SHA-256 `9977f1c7aa1cdce408da0c53cf4a6c5411f0d1fa9a7c1b017a894538facfd165` 동일.
- 검증 시점 누적 34/35파일, 7/8커밋. 기존 테스트 2개를 최초 상태로 되돌리고 HrGroupUserHistory를 통합해 기준 대비 31파일이 달라졌다. 허용 경로 밖 변경은 없다.

### 2. 수락 조건과 설계 검토

| ID | 확인 결과 | 판정 |
|---|---|---|
| REQ-01 | HrBeanConfig가 소속 리스너를 한 번 등록한다. 서비스는 두 이벤트를 발행한다. 리스너가 동기 수신 시 값을 복사하고 커밋 뒤 별도 저장 빈의 독립 트랜잭션을 호출한다. | PASS |
| REQ-02 | recordsOnlyCommittedSpringEvent에서 트랜잭션 밖·롤백·커밋 전 0건과 커밋 후 1건을 확인했다. recordsBothChangesAfterCommit에서 대표 해제와 예약 무효화 각 1건의 사용자·처리자·상태·순번·버전·체크섬을 검증했다. | PASS |
| REQ-03 | HR 저장·통합 검사와 관리자 Share JPA 검사에서 동일 키 최대 3회 저장, 응답 유실 후 한 행 유지, 다른 사건 거부, 최종 로그, OUT·후속 예약 보존을 확인했다. | PASS |
| REQ-04 | 관리자 설정의 AM 9종, HR 5종, Share 2종의 이름·타입·팩터리가 일치했다. 기존 HR 4종의 비동기 장애, 시험 재전달, 회사별 캐시 검사도 유지했다. | PASS |

등록 검사 이름은 승인한 대로 Fifteen에서 Sixteen으로 바꾸고 목록과 출처의 완전 일치 단언을 유지했다. 빈 등록과 서비스 직접 예약 제거를 함께 되돌리면 이전 단일 경로로 복귀한다. 저장 이력은 보존한다.

### 3. 검사와 회귀 비교

| 검사 | 검증자 실행 근거 | 종료 | 통과 | 실패 | 건너뜀·누락 |
|---|---|---:|---:|---:|---:|
| 사전 | 등록·A·B·C 각각 `--dry-run`, 생성 태스크 없음 | 모두 0 | — | — | — |
| 등록 | 구현계획 v3의 등록 명령, A에도 포함 | 0 | 1 | 0 | 0 |
| 필수 A | 수행계획 v1 §6 A | 0 | 192 | 0 | 0 |
| 필수 C | 수행계획 v2 §6 C | 0 | 15 | 0 | 0 |
| 비교 B | 수행계획 v1 §6 B | 1 | 200 | 4 | 0 |
| 공백 | `git diff --check 5dc52cfa1...HEAD` 및 기준·후보 트리 대조 | 0 | — | — | — |

A는 HR 111건, Share 연동 1·서비스 22·영속성 10건, 관리자 48건이다. B는 HR 123건이며 다른 모듈은 동일하다. 기준 HR 113건의 테스트 이름·예외·메시지·건너뜀이 일치했다. 기존 HrGroupEventListenerTest 실패는 부서 전역 캐시 삭제 미호출 2건과 가상 그룹 전역 캐시 삭제 미호출 1건, 새 부모 경로 기대값 new-parent와 실제 null 불일치 1건이다.

### 4. 결함과 재검증

**DEF-01 · HIGH · 해소 유지** · 2회차 이후 변경이 없는 관리자 소속 컨트롤러와 회귀 검사에서 로그인 OID 전달, 위조값 무시, 인증 누락·공백 거부, 회사와 대상 보존 및 세 GraphQL 매핑을 검증한 4건이 통과했다. 신규 차단 결함은 없다.

### 5. 추가 테스트와 미검증 항목

검증자는 파일을 변경하지 않았다. 관리자 전체 기동, 운영 DB와 Spotless는 범위 밖이다. GraphQL은 최소 스키마와 서비스 대역을 사용했다. 기존 네 리스너의 재전달은 시험에서만 확인했다. 재시도 소진이나 커밋 직후 프로세스 종료로 소속 이력이 누락될 수 있다.

### 6. 회차 판정

**PASS** · 이전 최종 보고서의 미등록 설명과 제거한 파일 링크는 v3 결과에 맞춰 갱신한다. 검증 뒤 변경은 결과 기록으로 제한하고 최종 승인을 별도로 받는다.
