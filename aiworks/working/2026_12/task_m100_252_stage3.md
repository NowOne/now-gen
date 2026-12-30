# [#252](https://github.com/NowOne/now-msa/issues/252) 3단계 · 같은 깊이 이동과 하위 경로의 커밋·롤백

B를 A에서 D 아래로 옮기면 하위 부서 C도 같은 트랜잭션에서 이동한다. 실제 H2 쿼리로 두 행의 커밋과 롤백을 확인했다. [구현계획 v1](../../plans/2026_12/task_m100_252_impl.md)의 사전 승인 범위에서 전체 독립 검증으로 넘어간다. 별도 단계 승인 요청은 없다.

V1.0.0 · local/task252 · Full HIGH · Batch 3/3. tdd와 java-coding-standards의 기준으로 앞 단계에서 구현한 동작에 회귀 검사를 추가했다. 기존 단언과 운영 동작은 변경하지 않았다.

## 검사한 동작

```text
[B 저장] → [updateChildrenPath("B", 0) 1회] → [EDIT 1회]
         ├─ 커밋 → [B와 C의 새 경로 재조회]
         └─ 이동 확인 후 예외 → [B와 C의 원래 경로 재조회]
```

| 대상 | 변경 전 | 커밋 후 | 롤백 후 | 깊이·순서 |
|---|---|---|---|---|
| B | /A/B | /D/B | /A/B | 1·7 |
| C | /A/B/C | /D/B/C | /A/B/C | 2·3 |

- [editMovesAtSameDepth](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L211)는 요청의 잘못된 경로·깊이와 순서 0을 무시하고 저장 → 하위 갱신 → 발행의 횟수와 순서를 확인했다.
- [commitsMoveAtSameDepth와 rollsBackMoveAtSameDepth](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L236)는 [관리자 H2 XML](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.h2.xml#L29)의 원래 쿼리를 읽어 별도 HR 어댑터에 제공한다. 같은 격리 DB와 영속성 컨텍스트를 사용한다. 이동 후 flush·clear로 두 경로를 확인하고 의도한 예외로 롤백한 뒤 별도 트랜잭션에서 복원을 확인했다. 공용 테스트 준비 코드를 변경할 필요가 없었다.
- [서비스 설명](../../../now-hr/now-hr-service/src/main/java/com/nowone/hr/service/HrGroupService.java)과 [소속 규칙](../../../docs/reference/now-hr/membership.md#L50)에 유형·상태 변경 거부, 부모 생략 및 기존 정렬 유지, 전용 명령의 역할을 기록했다.

## 검증과 제한

[수행계획 §5](../../plans/2026_12/task_m100_252.md#5-검증과-중단-기준)의 명령을 --dry-run으로 확인했다. 기준 `fd44cd118`은 서비스 282, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1건으로 기존 실패 0건이다. 선별 검사는 전체 B에 포함한다.

A 46건, I 16건, B 339건 모두 종료 0이다. 기존 324건 유지, 신규 15건, 누락·실패·오류·건너뜀 0건이다. 컴파일·Spotless와 git diff --check가 통과했고 소속 문서 링크 47건을 확인했다. JPA 단독 test는 기준선과 같은 NO-SOURCE다.

프로덕션 변경은 인터페이스 주석뿐이며 구조가 그대로여서 이번 단계 Graphify 갱신을 생략했다. 운영 DB별 방언, 동시 이동, 기존 손상 데이터는 확인하지 않았다. 누적 11파일이며 단계 커밋 후 승인된 1~3단계 전체를 최초 기준에서 독립 검증한다.
