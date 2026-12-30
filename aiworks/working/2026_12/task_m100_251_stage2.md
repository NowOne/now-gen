# [#251](https://github.com/NowOne/now-msa/issues/251) 2단계 · 정상 이름 수정과 상태 전환 분리

저장된 상태와 같은 값을 보낸 경우에는 새 이름이 커밋됐다. 상태가 다른 요청은 호출자가 예외를 처리하고 트랜잭션을 종료해도 기존 이름이 유지됐다. 격리 H2 두 사례와 HR 324건이 통과했다. [통합계획 v1](../../plans/2026_12/task_m100_251.md)의 Batch 승인에 따라 전체 독립 검증으로 넘어간다. 이번 단계에서 별도 승인 요청은 없다.

V1.0.0 · local/task251 · Standard MEDIUM · 2/2단계. tdd와 java-coding-standards에 따라 [HrGroupPartialEditIntegrationTest](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java)에 회귀 검사를 추가했다. [1단계](task_m100_251_stage1.md)의 운영 코드와 기존 검사는 유지했다.

```text
[이름과 상태 제출] ─ 같은 상태 → [이름 저장·EDIT 1회] → [새 트랜잭션에서 확인]
                 └ 상태 다름 → [예외 처리·발행 0회] → [기존 이름·구조 확인]
```

- commitsRenameWithSameStatus에서 B의 ENABLED를 포함한 수정은 이름만 전략으로 바꾼다. 커밋 후 상태·경로·깊이·순서와 C, EDIT 전후 값을 확인했다.
- rejectsCombinedRenameAndDisable에서 대표 소속이 없는 B도 이름과 비활성화를 함께 요청하면 itemStatus 오류가 발생한다. 예외를 트랜잭션 안에서 처리해 롤백에 의존한 단언을 피했다.
- [기존 단위 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java)에서 changeUseYn의 정상 비활성화·활성화, 비활성 부모와 중복 요청을 확인했다. #250의 상태 생략과 강제 롤백도 유지했다.

[§3 명령](../../plans/2026_12/task_m100_251.md#3-검사-명령과-완료-기준) A 40건, I 7건, B 324건과 컴파일·Spotless, git diff --check가 모두 종료 0이다. 기존 서비스 274, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1건에 잔존 실패가 없었다. XML 대조 결과 기존 316건 유지, 서비스 8건 추가, 누락·실패·오류·건너뜀 0건이다. A·I는 B에 포함된다.

누적 7파일이며 테스트와 보고서만 추가해 이번 단계의 Graphify 갱신은 생략했다. 외부 호출과 실서버·운영 DB는 확인하지 않았다. 단계 커밋 후 최초 기준부터 전체 후보를 고정하고 독립 검증을 수행한다.
