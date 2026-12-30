# [#251](https://github.com/NowOne/now-msa/issues/251) 1단계 · 그룹 일반 수정의 상태 변경 거부

일반 수정에서 저장된 상태와 다른 값을 보내면 저장 전에 요청 전체를 거부한다. 수정 전 예외가 없었던 6건이 수정 후 모두 통과했다. [통합계획 v1](../../plans/2026_12/task_m100_251.md)의 Batch 승인 범위 안에서 정상 수정과 전용 명령의 호환성을 다음 단계에서 확인한다. 추가 승인 요청은 없다.

## 변경과 영향

V1.0.0 · local/task251 · Standard MEDIUM · 1/2단계. 원인 분석에는 diagnosing-bugs, 테스트 우선 구현에는 tdd 및 java-coding-standards를 적용했다.

```text
[edit] → [유형 검사와 기존 그룹 조회] ─ 상태 다름 → [itemStatus 오류]
                                   └ 생략·동일 → [기존 일반 수정]
```

[DefaultHrGroupService.edit](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85)에서 기존 조회 결과를 사용한다. 대상이 없을 때의 처리와 전용 changeUseYn·remove는 유지했다.

```java
String requestedStatus = dto.getItemStatus();
if (before != null && requestedStatus != null && !requestedStatus.equals(before.getItemStatus())) {
    throw new CmException("itemStatus", CmErrorCode.INVALID_STATUS);
}
```

| 입력 | 변경 전 | 변경 후 |
|---|---|---|
| 대표 부서 B의 DISABLED·DELETED | 일반 수정이 예외 없이 종료 | 저장·하위 처리·이벤트 전에 거부 |
| 상위 부서 A의 DISABLED | 일반 수정이 예외 없이 종료 | A·B·C와 u1의 대표 소속 유지 |
| 비활성 그룹의 ENABLED | 단위 대역에서 일반 수정 허용 | 전용 명령을 거치도록 거부 |

## 검증

[검사 명령 §3](../../plans/2026_12/task_m100_251.md#3-검사-명령과-완료-기준)을 dry-run으로 확인했다. 기준 `bb50ce953`은 서비스 274, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1건으로 316건 통과, 잔존 실패 0건이다.

- R은 [editRejectsStatusChange](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java)와 [rejectsRepresentativeStatusChange](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java)다. 운영 코드 변경 전 종료 1, 여섯 건 모두 CmException이 발생하지 않아 실패했다. 변경 후 같은 검사 종료 0, 6건 통과다. 단위 검사에서 저장·하위 상태·경로 갱신·발행 0회와 오류 키를 확인했다. H2에서 별도 트랜잭션으로 부서 상태와 실제 대표 소속을 재조회했다.
- A 40건, I 5건, B 322건 모두 종료 0이다. B에 선별 검사가 포함된다. 36개 XML 대조 시 기존 316건 유지, 신규 6건, 실패·오류·건너뜀 0건이다. 컴파일·Spotless와 git diff --check를 통과했다. JPA 자체 테스트는 NO-SOURCE다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0, 48,925개 노드를 갱신했다. SQL 파서 부재로 12개 파일이 제외됐고 일부 구문 분석 경고가 있었다. 변경 범위의 Java는 직접 대조했다.

상태 전환을 일반 수정으로 처리하던 외부 호출은 전용 명령을 사용해야 한다. 운영 DB와 실서버는 제외했다. #252의 트리 검증은 변경하지 않았다. 이 단계까지 계획·할 일·운영 코드 1개·테스트 2개·이 보고서로 6파일이다. 단계 커밋과 범위를 대조한 뒤 2단계에 진입한다.
