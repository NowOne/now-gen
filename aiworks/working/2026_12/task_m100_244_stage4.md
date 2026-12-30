# [#244](https://github.com/NowOne/now-msa/issues/244) HR-05 4단계 · 관리자 이벤트 조립과 Share 이력 복구

## v1 구현 당시의 결과

기존 HR 리스너 4종을 유지하고 HR 서비스 프록시에서 Share까지 연결했다. 실제 이력 커밋 이후 응답과 첫 확인 조회가 모두 실패해도 같은 키로 재시도한 결과 DB에 한 행만 남았다.

- `RegisteredEventListenerTestConfig`에서 운영 HR 빈 설정의 의존성을 분리해 등록 목록 검사와 공유했다. 기존 S0의 빈 목록과 단언을 변경하지 않았다. `RegisteredEventListenerHrMembershipTest`는 HR 저장소 응답을 고정하고 실제 트랜잭션·Share JPA·H2를 사용했다. 대표 해제 및 미래 예약의 종류별 조회와 JDBC 행 수, 롤백 0건, 일시 장애와 응답 유실을 검증했다.
- `RegisteredEventListenerHrFailureTest`에서 운영 실행기와 시험용 예외 처리기로 사용자·사용자 메타·그룹·그룹 메타의 실패 4건을 관찰했다. 업무 표식 1건, 실패 직후 이력 0건, 요청 회사와 해당 사용자 캐시 키 삭제를 확인했다. 실패 건만 한 번 재전달한 뒤 종류별 한 행이었고 롤백 발행은 영향을 주지 않았다. 기존 4종의 자동 재처리나 성공 건 재전달의 중복 방지까지 보장하지 않는다.
- 관리자 이벤트 검사 47건이 통과했다. 전체 서버 기동과 운영 DB는 제외했다. [소속 기준](../../../docs/reference/now-hr/membership.md)과 [이벤트 이력](../../../docs/reference/event-history.md)의 링크·앵커를 확인했다. 리뷰에서 #182의 등록 범위, #39·#40의 점검 범위, 실패 시 누락 가능성과 재시작 복구 제외를 대조했다.

## 실행과 판정

2026-12-14 · V1.0.0 · `local/task244` · Full HIGH. [수행계획 v1](../../plans/2026_12/task_m100_244.md) §5·6, [구현계획 v1](../../plans/2026_12/task_m100_244_impl.md) §2·3의 1~4단계 사전 일괄 승인을 적용한다. Hyper-Waterfall과 Skill Router로 범위를 대조하고 Java 규칙과 격리 통합 검사로 검증했다.

- 단계 검사 명령은 구현계획 §3의 4단계 명령을 사용했다. 생성 태스크가 없음을 확인했다.
- 수행계획 §6 A는 변경 전 HR 101, Share 연동 1·서비스 22·영속성 10, 관리자 42건이 통과했다. 이번에는 HR 111, Share 33, 관리자 47건으로 총 191건 통과, 종료 0이다.
- B는 변경 전 HR 113건 중 109건 통과, 나머지 모듈은 A와 같다. 이번에는 203건 중 199건이 통과했다. 종료 1은 기존 `HrGroupEventListenerTest`의 전역 캐시 키 3건과 PATH_CHANGE의 new-parent 기대 1건이다. 수행계획 §6 실패 목록과 테스트 이름·예외·원인을 대조했다. 신규 실패와 건너뜀은 없다.
- 테스트와 문서만 변경해 직전 단계의 그래프를 유지했다. 공백 및 허용 파일 검사와 커밋이 끝나면 사전 승인 조건을 대조해 최종 독립 검증을 진행한다. 별도 단계 승인 요청은 없다.

## 4단계 보완 · DEF-01

[독립 검증 1회차](task_m100_244_verify.md)에서 관리자 소속 삭제의 처리자 누락과 등록·수정 요청값 신뢰를 발견했다. [수행계획 v2](../../plans/2026_12/task_m100_244_v2.md)와 [구현계획 v2](../../plans/2026_12/task_m100_244_impl_v2.md)를 직접 승인받고 기존 예산에서 4단계만 다시 열었다.

[소속 변경 컨트롤러](../../../now-hr/now-hr-graphql-service-default-controller/src/main/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlController.java)는 관리자 로그인 OID를 확인해 처리자로 전달한다.

```diff
- return HrGroupUser.DTO.builder().oid(oid).build();
+ return HrGroupUser.DTO.builder().oid(oid).updateUser(actorOid()).build();
```

[로그인 OID 확인] → [최초 등록만 등록자 설정] → [대상 소속과 처리자를 구분해 서비스에 전달]. 로그인 정보가 없거나 OID가 공백이면 변경 전에 거부한다. 회사 바인딩은 유지한다. 관리자 입력이 기존 등록자를 덮어쓰지 않도록 했다.

- [컨트롤러 검사](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrGroupUserMutationGqlControllerTest.java)의 수정 전 결과는 4건 실패다. 삭제 처리자와 GraphQL 세 매핑의 처리자가 null이었고 등록자에는 요청값 forged가 전달됐다. 미인증 요청도 거부되지 않았다. 수정 후 동일 4건 모두 통과했다. 격리 GraphQL은 변경에 필요한 필드만 구성하고 업무 서비스로 전달하는 DTO를 관찰했다.
- 구현계획 v2의 대상 검사와 수행계획 v2 §6 C는 생성 태스크 없이 실행했다. C는 변경 전 11건에서 15건으로 늘었고 모두 통과했다. A 191건 통과, B 203건 중 199건 통과로 기존 4건의 실패 이름과 원인이 같다. 추가 실패와 건너뜀은 없다.
- Java 규칙과 tdd를 적용해 입력 경계와 단언을 검토했다. `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행했다. SQL 파서 미설치 등 기존 추출 제한이 남는다. 사전 승인 조건을 대조하고 동일 검증자에게 전체 재검증을 맡긴다. 사용자 최종 승인은 별도다.

## 4단계 보완 · 소속 리스너 등록과 이력 통합

[수행계획 v3](../../plans/2026_12/task_m100_244_v3.md)와 [구현계획 v3](../../plans/2026_12/task_m100_244_impl_v3.md)를 적용했다. 작업지시자는 소속 리스너 한 종류의 등록과 두 클래스 구성, 누적 120분·35파일·8커밋을 승인했다. v1·v2의 미등록 방침은 이 결정으로 변경했다.

- [관리자 설정](../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/HrBeanConfig.java)에서 소속 빈을 한 번 등록했다. 서비스가 발행한 이벤트를 [리스너](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java)가 동기적으로 받아 이력 값과 요청 순번을 확보한다. 업무 커밋 후 저장과 재시도를 예약하는 책임을 이곳에 모으고 서비스의 직접 예약과 HrGroupUserHistory를 제거했다. 저장·확인 조회는 각각 독립 트랜잭션이 필요해 별도 빈으로 유지했다.
- 등록 검사에서 변경 전 16종 중 소속 1종만 누락돼 실패했다. 변경 후 동일 명령으로 16종의 이름·타입과 팩터리를 확인했다. HR은 기존 4종과 소속 1종이다. 관리자 격리 검사에서 서비스를 거치지 않고 Spring에 발행해 트랜잭션 밖·롤백·커밋 전 0건, 커밋 후 1건을 확인했다. 기존 업무 서비스 경유 검사도 유지했다.
- A 192건(HR 111, Share 33, 관리자 48), C 15건 통과. B 204건 중 200건 통과, 종료 1. 기준 HR 113건의 식별자와 실패 4건의 예외·메시지를 대조했다. 추가 HR 검사 10건은 모두 통과했다. 누락과 건너뜀은 없다.
- 생성 태스크를 제외하고 실행했다. 개발자 문서와 링크·앵커, 공백, 변경 범위와 단일 발행 경로를 검토했다. Graphify 갱신은 완료했다. SQL 파서 누락과 일부 추출 제한은 남는다. 사전 승인한 4단계 보완 커밋을 기준으로 별도 검증자가 FINAL 3회차를 수행한다.
