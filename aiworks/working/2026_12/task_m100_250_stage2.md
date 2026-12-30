# [#250](https://github.com/NowOne/now-msa/issues/250) 2단계 · 부서 이름 부분 수정의 커밋과 롤백 검증

[격리 H2 통합 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java) 두 건과 HR 전체 316건이 통과했다. 부모를 생략한 이름 수정이 기존 부서와 하위 부서의 구조를 유지하는지 실제 HR 어댑터에서 확인했다. 다음 절차는 1~2단계 전체의 독립 검증이다.

## 저장 결과

기존 HrGroupUserIntegrationSupport의 테스트별 H2와 트랜잭션을 재사용했다. A 아래에 B, B 아래에 C를 두고 B의 OID와 새 이름만 전달했다.

- commitsNameOnly에서 커밋 후 별도 트랜잭션으로 B를 조회했다. 이름은 전략으로 바뀌고 부모 A, /A/B, 깊이 1, 순번 7이 유지됐다. C도 부모 B, /A/B/C, 깊이 2, 순번 3을 유지했다. EDIT의 이전 이름 B와 새 이름 전략, 구조와 서비스 결과를 대조했다.
- rollsBackAfterFlush에서 flush 후 영속성 컨텍스트를 비우고 새 이름과 구조를 확인했다. 의도한 예외로 롤백한 뒤 별도 조회에서 기존 이름 B와 두 부서의 구조가 유지됐다.

## 검증과 한계

통합계획 §3의 I와 B를 각각 --dry-run 확인 후 실행했다. I는 2건 모두 통과했다. B는 컴파일과 Spotless 통과, 서비스 274건과 나머지 42건 통과다. 기존 313건과 신규 3건의 XML 식별자를 대조했고 실패·오류·건너뜀·누락이 없다. 1단계에서 수정한 동작의 추가 통합 검사이므로 이전 코드를 되돌리지 않았다. 테스트와 보고서만 추가해 Graphify는 1단계 갱신본을 유지했다.

검증 범위는 단일 스키마의 격리 H2 및 발행 시점까지다. 실제 비동기 이벤트 전파, 운영 DB와 기존 데이터의 보정은 제외했다.

## 기준선과 승인

변경 전 B 전체 313건이 통과했다. 서비스 271건, 연동 14건, GraphQL 서비스 12건, 컨트롤러 15건, HR 공통 1건이다. 기존 실패와 건너뜀이 없다. 선별 검사 결과를 B에 중복 합산하지 않았다.

2026-12-15 · V1.0.0 · local/task250 · Standard MEDIUM. [통합계획 v1](../../plans/2026_12/task_m100_250.md) §2~4의 1~2단계 Batch 승인에 따라 진행했다. Hyper-Waterfall과 Skill Router로 단계와 위험도를 확인했다. tdd로 공개 동작을 검사하고 java-coding-standards의 주석과 형식 기준을 적용했다. git diff --check와 허용 파일을 대조했다. 별도 단계 승인 없이 전체 독립 검증으로 진행한다.
