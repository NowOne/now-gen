# [#252](https://github.com/NowOne/now-msa/issues/252) 1단계 · 부모와 유형 검증

자기 자신이나 자손, 다른 유형의 그룹을 부모로 지정할 수 없도록 했다. 일반 수정에서 기존 그룹의 유형도 바꿀 수 없다. 수정 전 통과해 버린 요청 4건이 수정 후 거부됐다. [수행계획](../../plans/2026_12/task_m100_252.md)과 [구현계획](../../plans/2026_12/task_m100_252_impl.md) v1의 사전 승인에 따라 2단계를 진행하며 별도 승인 요청은 없다.

V1.0.0 · local/task252 · Full HIGH · Batch 1/3. diagnosing-bugs로 원인을 좁히고 tdd와 java-coding-standards를 적용했다.

## 변경과 영향

```text
[저장 대상 확인] → [상태·유형 변경 거부] ─ 새 부모 → [순환·존재·유형 검사] → [경로 계산]
                                    └ 부모 생략·동일 → [기존 수정 경로]
```

[일반 수정](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85)과 전용 이동은 저장된 유형을 비교한다. 일반 이동도 저장된 B와 새 부모에 공통 검사를 적용한다.

```java
validateTreeMove(before.getOid(), parentOid, null, before, parent, null);
requireSameGroupType(before.getGroupType(), parent.getGroupType());
```

B의 부모로 B·C를 지정하면 INVALID_STATUS, V를 지정하거나 부서 B의 유형을 VG로 바꾸면 TYPE_MISMATCH, 없는 부모면 DATA_NOT_FOUND로 거부한다. 정상 이동에서는 확인한 부모의 경로와 깊이를 사용한다. 기존 제약과 트랜잭션은 유지했다.

## 검증과 잔여 범위

[수행계획 §5](../../plans/2026_12/task_m100_252.md#5-검증과-중단-기준)의 명령을 --dry-run으로 확인했다. 기준 `fd44cd118`은 서비스 282, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1건으로 기존 실패 0건이다. 선별 검사는 전체 B에 포함한다.

- R은 [단위 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java) 3건과 [H2 유형 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java) 1건이다. 수정 전 종료 1, 네 건 모두 CmException 미발생을 XML로 확인했다. 수정 후 같은 검사 종료 0, 4건 통과다. 단위 검사에서 저장·하위 경로 갱신·이벤트 발행은 0회다.
- 저장 전 검사 적용 후 H2에서도 부모 B·C·V·미존재를 독립 검사했다. 별도 트랜잭션으로 B·C 구조와 이름 보존을 확인했다. A 43건, I 12건, B 332건 모두 종료 0이다. 기존 324건 유지, 신규 8건, 실패·오류·건너뜀·누락 0건이며 컴파일·Spotless와 git diff --check 통과다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0, 48,970개 노드. SQL 파서 부재와 일부 분석 경고가 있어 변경한 Java는 직접 대조했다.

누적 7파일이다. 기존 계층은 정상이라고 가정하며 동시성·기존 손상 데이터 정비는 대상 밖이다. 오래된 경로·순서 입력은 2단계에서 보호하고 실제 이동의 커밋과 롤백은 3단계에서 확인한다.
