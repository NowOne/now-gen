# [#251](https://github.com/NowOne/now-msa/issues/251) 그룹 일반 수정의 상태 변경 차단 독립 검증

## 검증 1회차 · FINAL

**PASS**. 구현에 참여하지 않은 검증자가 네 수락 조건과 전체 HR 회귀를 확인했다. 차단 결함과 신규 실패가 없어 결과 기록 대조 후 작업지시자에게 최종 승인을 요청할 수 있다.

### 1. 대상과 독립성

- github:NowOne/now-msa#251 · Batch 진입 전 확보한 작업 상태 §0~3의 공식 원문과 승인, [통합계획 v1](../../plans/2026_12/task_m100_251.md), 기준 커밋의 AGENTS.md·verify·검증 절차를 적용했다. Standard MEDIUM, Batch 1~2단계 전체다.
- 검증자 `/root/verify251`은 구현에 참여하지 않았다. 2026-12-15 13:52:49~13:54:31 KST, Darwin arm64, OpenJDK 25.0.2, Gradle 9.1.0 오프라인 환경이다.
- local/task251 · `/Users/nowone/.codex/worktrees/task251/now-msa`
- 기준 `bb50ce953d26b51b150eaf26a6699cf642388cca` · HEAD `32f97fa08b9cb6785c9d2d7d5c7a0ff6c7aba5ad` · 트리 `7da6cdda4ef97b7223b53ab795f289b330a40b31`
- 전후 HEAD와 트리가 동일했다. git status --short --untracked-files=all 출력 없음, 인덱스와 작업 파일 일치, 최초 기준 대비 git diff --check 종료 0. 전체 변경의 SHA-256은 전후 모두 `bbc51d02316ef99cc62c31ffba82f139bbf3729e11a8869a8978614054f1991f`였다. 허용 경로 안의 7파일·2커밋, 258줄 추가, 삭제 0줄이다.

### 2. 수락 조건과 설계 검토

| ID | 요구사항 | 코드와 테스트 | 확인 결과 | 판정 |
|---|---|---|---|---|
| REQ-01 | 일반 수정의 상태 변경 차단 | [서비스 85~101](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L85)과 [단위 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L183) | 기존 유형 검사와 대상 조회 후 다른 상태는 부모 처리 전 itemStatus·INVALID_STATUS로 거부한다. DEPT·VG 공통 분기이며 미존재 오류를 유지한다. | PASS |
| REQ-02 | 대표 부서와 상위 부서 보호 | [격리 H2](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L91)와 [공통 준비](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java#L60) | 실제 어댑터로 A→B→C와 u1 대표 B를 커밋했다. B 비활성화·삭제와 A 비활성화 거부 후 재조회 시 부서 상태와 소속 OID·u1·B·Y·ENABLED가 유지됐다. 단위 검사에서 저장·하위 상태·경로 갱신·발행 0회, H2에서 그룹 이벤트 0회다. | PASS |
| REQ-03 | 정상 수정과 전용 명령 | [부분 수정](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L56), [복합 입력](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java#L116), [전용 명령](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L288) | 상태 생략·동일 상태의 이름 수정과 EDIT 1회, 강제 롤백, 혼합 요청의 이름 미저장을 확인했다. 전용 비활성화·활성화와 비활성 부모·중복 요청도 통과했다. | PASS |
| REQ-04 | 수정 전 실패와 회귀 | [계획 §3](../../plans/2026_12/task_m100_251.md#3-검사-명령과-완료-기준) | 변경 전 단위와 H2 각 3건 실패 XML에서 CmException 미발생을 확인했다. 동일 사례 6건 재실행과 기존 316건이 모두 통과했다. | PASS |

기존 단언의 삭제나 완화가 없다. lenient는 거부 검사가 빠진 경우에도 저장 대역이 결과를 반환하도록 신규 단위 검사의 해당 스텁에만 적용했다. 기존 트랜잭션과 조회를 사용하고 쿼리·설정·공개 구조 변경은 없다. Java 타입·주석·Javadoc 및 포맷 기준을 충족했다.

### 3. 검사와 회귀 비교

[계획 §3](../../plans/2026_12/task_m100_251.md#3-검사-명령과-완료-기준)의 R·A·I·B 각각 --dry-run 종료 0을 확인하고 생성·번들·자동 포맷 적용 없이 원문 명령을 --rerun으로 실행했다.

| 구분 | 종료 | 통과 | 실패·오류·건너뜀·누락 | 결과 |
|---|---:|---:|---|---|
| R | 0 | 6 | 모두 0 | 단위 3, H2 3 |
| A | 0 | 40 | 모두 0 | 서비스 24, 리스너 12, 캐시 4 |
| I | 0 | 7 | 모두 0 | 격리 H2 |
| B | 0 | 324 | 모두 0 | 서비스 282, 연동 14, GraphQL 서비스 12, 컨트롤러 15, 공통 1 |

R·A·I는 B에 포함된다. 4개 모듈 컴파일·Spotless는 UP-TO-DATE, JPA 자체 테스트는 기준과 같이 NO-SOURCE다. 나머지 5개 테스트 태스크를 재실행했다. `/private/tmp/now251.bksHKDwH/xml/`과 실행 후 36개 XML을 클래스·테스트명·횟수로 대조했다. 기존 실패 없이 316건 유지, 8건 추가다. 같은 디렉터리의 형제 폴더 red에 보존한 6건은 기대한 예외가 발생하지 않은 AssertionFailedError였다.

### 4. 결함과 재검증

첫 회차로 이전 결함이 없으며 차단 결함·신규 회귀는 0건이다.

### 5. 추가 테스트와 미검증 항목

별도 독립 테스트를 추가하지 않았다. 운영·공유 DB, 실서버, 외부 호출자와 동시성은 계획에서 제외했다. Graphify 로그·출력에 48,925개 노드와 122,426개 간선이 있고 변경된 edit 참조를 확인했다. SQL 파서 부재와 일부 분석 경고가 있어 변경한 Java를 직접 검토했다.

### 6. 회차 판정

**PASS**. 필수 검사 종료 0, 수락 조건 충족, 범위 이탈과 누락 없음. 주관자가 결과 기록만 추가됐는지 확인하고 최종 승인을 요청한다. 코드·테스트·검사 기준이 바뀌면 전체를 다시 검증한다.
