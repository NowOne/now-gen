# [#252](https://github.com/NowOne/now-msa/issues/252) 2단계 · 경로·깊이와 정렬 순서 보호

부모가 그대로라면 일반 수정 화면에서 오래된 경로와 순서를 보내도 기존 구조가 유지된다. 단위·H2 4건에서 /A/B가 /D/B로 바뀌는 문제를 재현했고 수정 후 모두 통과했다. [구현계획 v1](../../plans/2026_12/task_m100_252_impl.md)의 사전 승인으로 3단계를 진행한다. 추가 승인은 필요하지 않다.

V1.0.0 · local/task252 · Full HIGH · Batch 2/3. tdd와 java-coding-standards로 수정 전후의 실제 저장 결과를 비교했다.

## 저장 기준

```text
[일반 수정] → [저장된 순서 유지] ─ 부모 생략·동일 → [기존 경로와 깊이]
                              └ 실제 이동 → [검증한 부모에서 계산]
```

[prepareTreeEdit](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L110)는 요청의 일반 필드와 저장된 구조를 조합한다.

```java
HrGroup.DTO.DTOBuilder<?, ?> patch = dto.toBuilder().sortOrder(before.getSortOrder());
```

| 입력 | 수정 전 | 수정 후 |
|---|---|---|
| 부모 생략, 경로 /D/B, 깊이 8, 순서 0 | 요청 경로 /D/B 반영 | /A/B, 깊이 1, 순서 7 |
| 기존 부모 A 명시, 같은 오래된 구조 값 | 요청 경로 /D/B 반영 | /A/B, 깊이 1, 순서 7 |

두 경우 모두 이름은 전략으로 바뀌고 C의 /A/B/C·깊이 2·순서 3이 유지됐다. 정렬 변경은 전용 명령에서만 수행한다.

## 검증 결과

[수행계획 §5](../../plans/2026_12/task_m100_252.md#5-검증과-중단-기준)의 명령을 --dry-run으로 확인했다. 기준 `fd44cd118`은 서비스 282, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1건으로 기존 실패 0건이다. 선별 검사는 전체 B에 포함한다.

- S는 [preservesStoredTreeFields](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java)와 [ignoresStaleTreeFields](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java)다. 수정 전 종료 1, 4건 모두 기대 /A/B와 실제 /D/B가 달랐다. 수정 후 종료 0, 같은 4건 통과다. 단위 검사에서 하위 경로 갱신 0회와 EDIT 1건, H2에서 커밋된 B·C와 이벤트를 확인했다.
- A 45건, I 14건, B 336건 모두 종료 0이다. 324건 유지, 누적 신규 12건, 누락·건너뜀·실패·오류 0건이다. 컴파일·Spotless와 git diff --check 통과다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0, 48,976개 노드다. 기존 SQL 파서와 구문 분석 경고는 유지됐다.

누적 8파일이다. 기존 손상 데이터와 실서버는 확인하지 않았다. 실제 이동 시 하위 경로 갱신과 커밋·롤백은 3단계에서 확인한다.
