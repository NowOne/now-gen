# [#244](https://github.com/NowOne/now-msa/issues/244) HR-05 소속 변경 이력과 장애 복구 · 최종 결과

대표 부서 변경과 미래 예약 무효화가 업무 커밋 후 Share 이력에 남는다. 실제 Share 저장과 조회를 연결한 격리 검사에서 커밋 직후 응답이 끊기고 첫 확인 조회까지 실패해도 한 행만 남았다. [독립 검증](../../working/2026_12/task_m100_244_verify.md) 1회차의 관리자 처리자 결함을 수정했고 2회차에서 해소를 확인했다. 소속 리스너 등록 후 3회차 결과는 **PASS**다. 필수 검사 A와 C 207건을 모두 통과했다. 승인 대상은 `local/task244`의 1~4단계 구현과 검증 결과다.

2026-12-14 · V1.0.0 · Full HIGH · 기준 `5dc52cfa1` · 구현 `9726bd17f`. [수행계획 v1](../../plans/2026_12/task_m100_244.md)과 [구현계획 v1](../../plans/2026_12/task_m100_244_impl.md), 소스 변경은 작업지시자가 직접 승인했다. 1~4단계는 사전 일괄 승인으로 진행했다. 독립 검증 1회차에서 DEF-01이 발견돼 중단한 뒤 [수행계획 v2](../../plans/2026_12/task_m100_244_v2.md)와 [구현계획 v2](../../plans/2026_12/task_m100_244_impl_v2.md)의 수정 범위, 4단계 재개와 재검증을 직접 승인받았다. 이어 작업지시자가 [수행계획 v3](../../plans/2026_12/task_m100_244_v3.md)와 [구현계획 v3](../../plans/2026_12/task_m100_244_impl_v3.md)의 소속 리스너 등록, 두 클래스 구성 및 4단계 재검증을 승인했다.

## 1. 업무 결과

| 상황 | 변경 전 | 변경 후 |
|---|---|---|
| 대표 부서 A에서 B로 이동 | 이벤트 발행 후 실제 Share 기록 경로가 없었다. | 사용자와 처리자, A·B, 변경 시각·출처와 선택 사유를 기록한다. |
| 대표 관계 삭제 또는 퇴사 | 직접 호출한 테스트에서는 기존 부서가 새 부서로도 남았다. | 새 부서를 비우고 REMOVE와 OUT으로 해제 이유를 구분한다. |
| 퇴사 뒤 시작할 예약 두 건 | 상태는 무효화했지만 별도 이력으로 조회할 수 없었다. | 관계와 그룹을 식별하는 DISABLED 이력 두 건을 남긴다. 시작과 퇴사 시각이 같은 관계는 미래 예약에서 제외한다. |
| 관리자 소속 등록·수정·삭제 | 요청값이 처리자로 쓰이거나 삭제 시 누락됐다. | 로그인 사용자 OID를 적용하고 로그인 정보나 OID가 없으면 거부한다. |
| 이력 저장 장애 | 소속 변경의 저장 실패와 재처리를 확인할 경로가 없었다. | 동일 키로 최대 두 번 더 시도한다. 성공을 확인하지 못하면 추적 로그를 남기고 다음 사건을 처리한다. |

## 2. 기록과 복구 경로

```text
[소속 서비스] ── 이벤트 발행 ──▶ [소속 리스너가 값·키 복사]
  ├─ 롤백 ──▶ 이력 0건
  └─ 커밋 ──▶ [별도 트랜잭션에서 Share 저장]
                 ├─ 성공 또는 동일 사건 확인 ──▶ 종료
                 ├─ 미확인, 3회 미만 ──▶ 같은 키로 다시 저장
                 └─ 3회 후에도 미확인 ──▶ 최종 오류 기록
```

[소속 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)는 이벤트만 발행한다. [관리자 서버 설정](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/HrBeanConfig.java)에 [소속 리스너](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java)를 한 번 등록했다. [#182 결정](https://github.com/NowOne/now-msa/issues/182#issuecomment-7425852368) 이후 이번 승인으로 소속 리스너 한 종류의 등록 방침을 변경했다.

리스너가 발행 시점의 값과 키를 복사해 커밋 후 처리와 재시도를 담당한다. 기존 HrGroupUserHistory를 리스너에 통합하고 서비스의 직접 예약을 제거했다. [저장·확인 조회](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserHistoryRecorder.java)는 별도 빈으로 유지해 매 시도와 확인 조회마다 Spring 프록시를 거쳐 새 트랜잭션을 연다. [소속 조회 기준](../../../docs/reference/now-hr/membership.md)과 [오류 로그 확인법](../../../docs/reference/event-history.md#hr-소속-변경의-저장과-재시도)을 갱신했다.

### 관리자 요청의 처리자

[관리자 소속 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java)에서는 등록 시 등록자와 수정자를 로그인 사용자로 채운다. 수정 시 기존 등록자는 보존하고 삭제 시 처리자를 명시한다. 예를 들어 관리자가 다른 직원의 대표 부서를 해제하면 이력의 대상은 해당 직원이고 처리자는 관리자다.

```diff
- return HrGroupUser.DTO.builder().oid(oid).build();
+ return HrGroupUser.DTO.builder().oid(oid).updateUser(actorOid()).build();
```

## 3. 검사와 독립 검증

| 단계 | 구현 커밋 | 필수 통과 | 비교 회귀 통과 |
|---|---|---:|---:|
| 변경 전 | `5dc52cfa1` | 176/176 | 184/188 |
| [1. 필드와 키](../../working/2026_12/task_m100_244_stage1.md) | `d2a066556` | 179/179 | 187/191 |
| [2. 커밋 후 연결](../../working/2026_12/task_m100_244_stage2.md) | `7a8e88894` | 181/181 | 189/193 |
| [3. 장애 복구](../../working/2026_12/task_m100_244_stage3.md) | `f26a694ad` | 186/186 | 194/198 |
| [4. 실제 Share 저장·조회](../../working/2026_12/task_m100_244_stage4.md) | `83179fff9` | 191/191 | 199/203 |
| [4단계 보완. 관리자 처리자](../../working/2026_12/task_m100_244_stage4.md) | `97171960b` | 191/191 및 C 15/15 | 199/203 |
| [4단계 보완. 소속 리스너 등록](../../working/2026_12/task_m100_244_stage4.md) | `9726bd17f` | 192/192 및 C 15/15 | 200/204 |

[수행계획 §6](../../plans/2026_12/task_m100_244.md)의 명령 A는 종료 0, B는 종료 1이다. B의 기존 실패는 `HrGroupEventListenerTest`에서 전역 캐시 키 삭제를 기대하는 3건과 새 부모 경로 재계산을 기대하는 1건이다. 건너뜀이나 신규 실패는 없다. 두 검사는 범위가 겹치므로 통과 건수를 합산하지 않는다.

[관리자 소속 변경 검사](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlControllerTest.java)는 수정 전 4건 모두 실패했다. 삭제 시 처리자 누락, 다른 등록자 전달, 로그인 정보 없는 요청 통과, GraphQL 매핑 세 곳에서 처리자 누락을 재현했다. 수정 후 4건과 기존 11건이 모두 통과했다. 추가 필수 검사 C는 다음 명령으로 실행했다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --rerun
```

[등록 검사](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerIsolationS0Test.java)는 변경 전 소속 빈 한 종류의 누락을 검출했고 변경 후 관리자 설정 3곳에서 등록한 16종의 이름·타입·출처가 일치했다. [Spring 직접 발행 검사](../../../now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerHrMembershipTest.java)는 트랜잭션 밖·롤백·커밋 전 0건과 커밋 후 1건을 확인했다.

결과 기록까지 누적 34파일과 8커밋이다. 기준과 비교한 최종 차이는 31파일이다. 승인한 120분·35파일·8커밋 범위다. 최종 승인과 통합은 자동 실행에서 제외했다.

## 4. 운영상 한계와 복구

- 업무 커밋 후 같은 스레드에서 처리하므로 장애 시 응답 시간이 길어질 수 있다. 재시도 소진이나 프로세스 종료로 이력이 누락될 수 있다. 영속 대기열과 재시작 복구는 제외했다.
- 기존 사용자·그룹·사용자 메타·그룹 메타는 시험용 예외 처리기로 실패를 관찰하고 실패한 건만 시험에서 재전달했다. 캐시 삭제와 업무 커밋을 확인했다. 이 네 경로에 별도 자동 재시도나 성공 건의 재전달 방지는 추가하지 않았다.
- 격리 H2와 관리자 빈 구성을 검사했다. 전체 관리자 서버 기동, 운영 DB 및 재시작 복구는 검증하지 않았다. Graphify 갱신은 완료했으나 SQL 파서 미설치 등으로 일부 파일 분석에 제한이 있다.
- 복구 시 단계 커밋을 역순으로 되돌리는 방안을 검토하고 기존 감사 이력을 보존한다. 로컬 통합·푸시·이슈 종료는 별도 지시를 따른다.
