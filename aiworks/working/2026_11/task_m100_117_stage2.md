# TypeDB 관계 중심 지식 기반 — Stage 2 구현·검증 보고

작성일: 2026-11-17
상태: 아래 §13의 최종 두 단계 조회 구현·검증 완료. **미커밋·Stage 완료 승인 대기**. §2~§12는 장애·분석·복구 과정의 당시 기록이다.

## 1. 작업과 승인

- Issue: [GitHub NowOne/now-msa #117](https://github.com/NowOne/now-msa/issues/117).
- 마일스톤: V1.0.0 = m100, 브랜치 `local/task117`.
- 기준: [구현계획 v1](../../plans/2026_11/task_m100_117_impl.md).
- Stage 1 커밋: `3654b89688f97b12fe133164c13dc0e9ca411416`.
- 직전 Stage 1 결과·관련 커밋·완료와 Stage 2 착수 요청에 대한 작업지시자의 “승인”을 확인했다.
- 현재 정식 상태: STAGE_IMPLEMENTING(Stage 2). Stage 3·추가 커밋·통합은 미승인.

## 2. 현재 산출물

- `aiworks/draft/onto/typedb-validation/functions.tql`: 함수·재귀 문자열 witness의 미검증 초안.
- [함수 시도 기록](../../draft/onto/typedb-validation/reports/stage2-functions-blocked.json): 실패·미확인 범위 기록.
- `queries.json`: 아직 미작성.
- 기존 Stage 1 스키마·픽스처와 서버 PID16500·전용 DB를 보존한다. 삭제·재초기화·서버 종료를 하지 않았다.

## 3. 실제 확인한 실패와 한계

### 함수 컴파일

담당자의 시도 기록을 부모가 읽고 실제 함수 소스와 대조했다.

- 최초 종료 부재 분기 변수·속성 값 표현에서 REP44·REP35를 확인해 좁은 표현 수정을 수행했다.
- schema 정의는 미커밋 거래에서 `ok`, 종료 코드 0까지 확인했다.
- 전체 query-level 함수 전제의 컴파일은 종료 코드 1, **CEX18**. `read-candidates`에서 같은 `path`를 표현식 할당과 함수 반환 바인딩으로 혼용했다.
- 3.13.6 공식 컴파일러를 검토한 결과 함수 반환 변수의 선등록과 표현식 할당 검사가 충돌하는 구조였다. OR 양쪽의 표현식 할당 자체가 금지된 것으로 일반화하지 않는다. `descendant-paths`는 양쪽 모두 표현식이므로 같은 이유로 바꿀 근거가 없다.
- 재귀 문자열 실행·실제 후보·정책·witness 조회는 아직 검증하지 못했다.

이 시도에는 commit 호출이 없었고 모든 거래에서 finally close를 호출했다고 담당자가 보고했다. 다만 상세 transaction ID·HTTP audit은 보존하지 못했다. 이를 완료 증거로 사용하지 않으며, 다음 실행에서는 명령·거래·오류·실제 결과를 비밀 제거한 보고서로 남겨야 한다.

### 부모의 현재 스키마 확인 시도

부모는 인증 후 기존 허용 GET schema 경로로 실제 영속 함수 수를 확인하려 했으나, 클라이언트가 HTTP 200 응답을 JSON 객체로 가정한 부분에서 파싱 실패(종료 코드 1)했다.

그 후 담당자가 실제 3.13.6 응답이 `text/plain; charset=utf-8`의 `define` 시작 스키마임을 확인했다. 해당 GET endpoint에만 엄격한 검사·텍스트 정규화를 추가하고 다른 JSON 검사·주소 제한을 유지했다.

[실제 응답·회귀 보고](../../draft/onto/typedb-validation/reports/stage2-client-schema-format.json)의 종료 코드 0·감사 기록·해시를 부모가 확인했다. 당시 영속 함수 선언은 **0개**였다. 초기 실패 시도가 함수를 영속화하지 않았다는 후속 읽기 증거다.

## 4. 분석 원칙과 다음 검증

공식 근거:

- [3.13.6 pipeline의 변수 annotation](https://github.com/typedb/typedb/blob/3.13.6/compiler/annotation/pipeline.rs#L237-L247)
- [3.13.6 expression compiler](https://github.com/typedb/typedb/blob/3.13.6/compiler/annotation/expression/block_compiler.rs#L78-L83)

하위 분기의 함수 반환은 별도 `desc-path`로 받고 최종 `path`는 양쪽 모두 표현식으로 할당하는 최소 보정을 승인된 Stage 2 범위에서 진행한다. 업무 규칙·스키마·원천·정책을 바꾸지 않는다.

검증 순서: 변수 바인딩 격리 → 재귀 문자열 격리 → 활성·기간 필터 포함 전체 함수 → focused 후보·금지·관리·증거 조회 → 통과 후 함수 커밋·새 read 거래 확인. 재귀 진단에서 비활성 필터를 뺀 결과는 기능 확인용이며 정책 허용 근거로 쓰지 않는다.

- 두 차례 이상의 좁은 수정 뒤 `step-back`을 적용해 반복 패치 대신 함수 구조를 재검토하고 기술 자문을 요청했다.
- 도달 가능성·정책 조건과 완전한 witness를 DB에서 계산한다는 목표는 유지한다.
- PowerShell 그래프 순회, 서로 다른 분기 H 관계의 단순 합집합, 특정 사례의 기대값 하드코딩은 대안으로 사용하지 않는다.
- 기술 표현만 단순화할 수 있으면 최소 probe로 먼저 확인한다. 업무 의미·정책 경계 변경이 필요하면 사용자 재승인 전 중단한다.
- 미검증 초안을 성공한 함수로 commit하거나 Stage 3에 넘기지 않는다.

## 5. 미실행

V01~V14에 대한 실제 후보·근거 검증, 최종 24개 판단, Stage 2 커밋·완료 승인, Stage 3 작업은 미실행이다. 이 문서는 중간 진행 기록이며 최종 Stage 2 결과보고가 아니다.

## 6. 후속 probe와 서버 중단 관측

[실제 probe 보고](../../draft/onto/typedb-validation/reports/stage2-functions-live-20261116T1520592810237Z.json)에서 다음을 확인했다.

- OR 변수 정규화: 빈 경로·H1의 2개 행 반환.
- 진단용 문자열 재귀: O2/H1, O5/H2, O6/H2|H3 반환. 이 조회만 활성 필터를 생략했으며 권한 근거로 사용하지 않는다.
- 실제 활성·기간 필터를 둔 production path와 도달성: O2/H1 및 O2만 반환. 비활성 O5를 지나는 경로는 제외됨.
- 이후 **V01 candidate-evidence** 요청에서 HTTP 전송 실패, 명령 종료 코드 1. close 요청도 실패하여 read 거래 `d230bdf3-58cd-44d6-a34c-ed9c3d3e36a6`의 정상 종료는 확인하지 못했다.
- 함수 schema 거래·commit 단계에는 도달하지 않았다. queries.json은 이 시도에서 생성되었다.

첫 진행 알림의 “production-path 실패”는 잘못된 요약이었다. 실제 보고서의 `production-path`·`production-reach`는 통과했고, 실패 위치는 V01이다. 실제 행과 감사 기록을 기준으로 정정한다.

부모의 후속 관측:

1. 2026-11-17 00:22:49 KST에는 PID16500과 루프백 리스너가 남아 있었다. stderr·서버 로그에는 초기 Ready 외 추가 오류가 없었다.
2. 5초 제한의 읽기 전용 `/v1/version` 요청도 실패했다. 당시에는 프로세스가 살아 있으므로 즉시 “crash”로 단정하지 않았다.
3. 00:24:44 KST 재확인에서는 **PID16500이 없고 두 리스너도 없었다**. 로그에는 종료 원인이 기록되어 있지 않았다. Windows Application 이벤트 조회로도 확정 근거를 얻지 못했다.

프로세스 종료 사실과 원인은 구분한다. 쿼리·엔진·외부 요인 중 무엇이 원인인지 아직 미확인이다. AI는 종료·재시작·DB 삭제·재초기화를 수행하지 않았다.

기존 `runtime/r01` 데이터·로그는 보존하며, 복구 재기동은 기존 승인 범위의 “사용된 런타임 재사용 금지·종료/정리 별도 승인”과 구분해 실행 범위를 확인한다. 복구 후에는 기존 스키마·가상 데이터 보존을 먼저 읽기로 검증하고, 전체 후보 쿼리를 즉시 반복하지 않고 작은 함수·조합부터 원인을 분리한다.

## 7. 복구 범위 승인

작업지시자가 **“데이터 보존 재기동”**을 선택했다. [구현계획 복구 부록](../../plans/2026_11/task_m100_117_impl.md)의 범위로 정지 확인·백업·해시 검증·기존 데이터 재기동과 읽기 검증을 진행한다. 새 버전·초기화·삭제·강제 종료는 허용하지 않는다.

별도 담당자가 오프라인으로 후보 조회의 의존 함수와 최소 진단 순서를 준비한다. 복구 건강성이 확인되기 전 해당 조회를 실행하지 않는다.

## 8. 데이터 보존 복구 결과

- 최초 `-Recover` 실행은 백업 해시 검증 뒤 PowerShell 합계 바인딩 문제로 **서버 시작 전에** 종료 코드 1로 중단했다. [실패 기록](../../draft/onto/typedb-validation/reports/stage2-recovery-stopped-before-start.json)을 보존했다.
- OrderedDictionary의 bytes를 명시적으로 꺼내 합산하도록 수정했다. 부모가 parser와 16+9=25의 최소 회귀 검사를 실행한 뒤 같은 승인 범위에서 복구를 실행했다.
- 실제 명령: `pwsh -NoProfile -File aiworks/draft/onto/typedb-validation/Start-IsolatedTypeDb.ps1 -Recover`, **종료 코드 0**.
- [복구 결과 JSON](../../draft/onto/typedb-validation/reports/stage2-recovery-20261116T2108576335175Z.json): 기존 r01의 **137개 파일·776,525바이트**를 별도 runtime 백업에 복사하고 원본/복사 해시 일치 검증.
- 새 서버 **PID21248**, 기존과 같은 루프백 gRPC11729·HTTP18000. 이전 로그는 보존하고 새 복구 로그 경로를 사용했다.
- 기존 DB의 타입별 ID 집합 **12개 기준선 검사 통과**, 저장 함수 0개 확인. HTTP 감사 18건 모두 200.
- DB 삭제·재생성·픽스처 재적재·버전 변경을 하지 않았다.

복구 보고서를 부모가 직접 대조한 뒤 최소 진단 순서 D01~D06의 실행을 허용했다. 이전 전체 전제 쿼리를 자동 반복하지 않고, 계정·정책·소속·책임·후보·계정 결합 순서로 의존성을 나눈다. 각 결과와 수행 시간을 보존하고 최초 실패 시 후속 요청을 중단한다. 이 진단은 현재 진행 중이며 Stage 2 완료를 의미하지 않는다.

## 9. 최소 진단의 입력 형식 오류

첫 D01은 [진단 보고](../../draft/onto/typedb-validation/reports/stage2-functions-diagnostic-20261116T2110348989664Z.json)에서 HTTP400·30ms로 실패하고, 같은 read 거래 close는 HTTP200으로 확인됐다. D02~D06은 실행하지 않았다.

실제 전송문에는 `let $t = 11/16/2026 00:00:00;`이 들어 있었다. JSON 시각 문자열이 DateTime으로 자동 변환된 뒤 지역 표시 형식으로 렌더링된 진단 입력 결함이다. TypeDB 함수나 서버의 결함 증거로 집계하지 않는다.

부모는 현재 PowerShell에서 `ConvertFrom-Json -AsHashtable -DateKind String` 지원과 정확한 UTC 리터럴 `2026-11-16T00:00:00` 보존을 오프라인 회귀 검사로 확인했다(종료 코드 0). 입력 형식을 먼저 검증한 다음 같은 최소 진단을 한 번 다시 수행하도록 지시했다. 함수·업무 규칙·데이터는 바꾸지 않는다.

이 시간 문자열 회귀는 Stage 3 실행기에도 필수 검사로 이관한다. 기대된 INDETERMINATE 사례와 잘못 렌더링된 쿼리 오류를 섞지 않는다.

## 10. 최소 진단의 최종 관측과 변경 제안

[정상 시각 입력 진단](../../draft/onto/typedb-validation/reports/stage2-functions-diagnostic-20261116T2112313580482Z.json):

| 진단 | 실제 결과 |
| --- | --- |
| D01 계정 해석 | PASS, L1/U1, 72ms |
| D02 정책 선택 | PASS, AP1·DIRECT·하위 포함 false, 20ms |
| D03 활성 소속 | PASS, M1/O2·대표 소속, 37ms |
| D04 유효 책임 | PASS, R1/O2, 24ms |
| D05 사용자 지정 후보 | PASS, AP1/R1/M1·직접 경로, 5,067ms |
| D06 계정 해석과 후보의 중첩 결합 | HTTP 전송 실패, 30,052ms |

동일 read 거래 `4cd21f75-2551-4e34-8963-d7d675c3e6c7`의 close 1회도 30,025ms 뒤 실패했다. 명령 종료 코드 1이며 함수·데이터 커밋은 하지 않았다. 부모는 06:14:37 KST에 PID21248·두 리스너가 남아 있음을 확인했다. 즉시 “서버 crash”로 단정하지 않는다.

계정 해석과 후보 조회는 각각 동작하지만 중첩 결합 경로가 실패한다는 비교 근거를 얻었다. 이것만으로 TypeDB 내부 원인이나 종료 원인을 입증한 것은 아니다.

추가 우회 코드를 중첩하기보다 다음의 단순한 구조를 제안한다.

1. 하나의 read 트랜잭션에서 계정→업무 사용자·L 근거를 먼저 조회한다.
2. 유효 사용자가 정확히 하나일 때만 그 식별자로 DB의 후보·경로·금지를 조회한다.
3. 같은 트랜잭션의 두 조회 결과를 연결하고 정책·소속·조직 경로 계산은 DB에 그대로 둔다.

실행기는 계정 식별 결과를 다음 DB 조회의 입력으로 전달할 뿐 그래프를 탐색하거나 권한 정책을 재구현하지 않는다. 모호한 계정은 임의 선택하지 않는다. 직접·하위 포함·명시적 금지·평가 불완전성·설명 근거의 업무 의미는 유지한다.

이 구조 변경 및 필요시 작업 전용 인스턴스의 종료·복구 범위를 사용자에게 확인하고, 승인 전 기존 실패 요청을 반복하거나 자동 종료·재기동하지 않는다.

## 11. 사용자 승인에 따른 구조 정리

작업지시자가 **“두 단계 조회로 변경”**, **“소유 서버 종료·보존 복구”**를 선택했다. [구현계획 부록 §12](../../plans/2026_11/task_m100_117_impl.md)의 범위로 진행한다.

- 중첩 wrapper를 더 보강하지 않고 제거한다. 같은 read 거래의 계정 해석 결과를 DB 후보 조회에 넘기는 명시적 흐름으로 단순화한다.
- READ 조건·유효 기간·대표/일반 소속·하위 포함·복수 책임·금지 우선·근거 경로는 유지한다.
- 서버 건강성·소유권·백업·복구가 확인되기 전 새 흐름을 라이브로 실행하지 않는다.
- 정상 응답인 서버는 종료하지 않으며, 불응 시 승인된 해당 프로세스만 대상이다. 초기화·재적재·새 버전으로 우회하지 않는다.

## 12. 추가 복구 확인과 새 흐름 준비

[추가 복구 확인 보고](../../draft/onto/typedb-validation/reports/stage2-recovery-20261116T2119192884553Z.json)의 실제 명령은 `Start-IsolatedTypeDb.ps1 -Recover -StopUnresponsive`, 종료 코드 0이다.

비인증 버전 조회가 정상 응답했으므로 **PID21248을 종료·백업·재기동하지 않았다**. 인증·스키마·12종 ID 기준선 검산도 통과했고 당시 저장 함수는 0개였다. 이전 요청 실패를 영구적인 서버 불응이나 crash로 일반화하지 않는다. 명시적 종료 분기는 구현했지만 이번 실행에서 실제로 사용하지 않았다.

부모는 위 보고서·소스와 [두 단계 준비 명세](../../draft/onto/typedb-validation/reports/stage2-functions-two-step-readiness.json)를 직접 확인한 후 라이브 검증을 재개하도록 지시했다. 함수는 중첩 wrapper를 제외한 9개, 계정→후보 흐름은 같은 read 거래의 두 조회로 표현한다.

검증 순서: V01·V02·V06·G1과 범위 밖 관리 → 통과 시 V01~V14의 원시 후보·금지·관리 focused 검증 → 모두 통과한 뒤 9개 함수 schema commit → 새 read 거래의 영속 함수·출력 확인. Stage 3의 24개 최종 판정 실행기로 확대하지 않는다.

## 13. 최종 두 단계 조회 검증 결과

주요 증거:

- [실제 함수·후보 검증 JSON](../../draft/onto/typedb-validation/reports/stage2-functions-two-step-live-20261116T2122144860861Z.json)
- [부모 독립 read-only 검증 JSON](../../draft/onto/typedb-validation/reports/stage2-parent-verification-20261116T2126362469096Z.json)
- [현재 함수 정의](../../draft/onto/typedb-validation/functions.tql), [조회 흐름](../../draft/onto/typedb-validation/queries.json)

### 결과

- 구현·실행 명령 **종료 코드 0**, 원시 후보·금지·관리 검사 **69/69 PASS**.
- HTTP **81건 모두 200**, 관련 거래 3개 모두 정상 종료 확인.
- 일관된 계정 연결·정책·조직 경로 witness **11개** 기록.
- query-level 통과 후 9개 함수의 schema define·commit을 성공시켰다.
- 새 read 거래에서 query-level 전제 없이 영속 함수를 호출해 V01·V02·V06·G1과 범위 밖 관리 결과가 일치했다.
- 데이터·기본 스키마 속성·픽스처를 변경하거나 DB를 재적재하지 않았다.

거래 구분:

| 거래 | 역할 |
| --- | --- |
| `708ff88e-bf45-4bee-9600-95e89a1461f9` | 같은 read 거래의 기본 두 단계 흐름 후 V01~V14 원시 후보·금지·관리 검증 |
| `086b2155-01d5-4979-8a68-0bae3b9cc420` | 최종 9개 함수 정의·커밋 |
| `bf8a3111-d659-4a99-b498-d4e2142463e3` | 새 read 거래에서 영속 함수·동일 출력 확인 |

영속 함수: valid-organizations, resolve-account, read-policies, active-memberships, descendant-paths, active-descendants, read-candidates, active-read-denials, management-candidates. 중첩 candidate-evidence는 제거했다.

### 핵심 근거

- V02: 실제 A1→U1/L1을 해석한 후 AP2·P-DESC-v1·R2·M1·O1→O2의 H1 경로를 DB 후보 행으로 확인했다.
- V06: 실제 A2→U2/L2, AP2·R2·M3의 직접 후보와 B1을 같은 read 거래에서 확인했다. 금지가 있다는 사실만 검증했으며 최종 DENY 조립은 Stage 3 대상이다.
- READ 외 행위는 DB 조회의 action 조건으로 READ 후보를 얻지 못한다.
- G1은 U3/D2의 관리 범위에만 해당하고 U3/D1에는 없음을 확인했다. 관리 지정으로 READ 후보를 생성하지 않는다.

### 독립 검증·해시

부모는 전체 JSON의 69개 actual/expected를 키 정렬 후 대조하고, 각 TypeQL 전문의 SHA256·모든 HTTP 상태·거래 종료·11개 witness의 사용자/L 연결을 검사했다(종료 코드 0).

별도 read 거래에서 영속 함수 9개 이름, 실제 계정 해석을 이용한 V02·V06 원시 근거, WRITE 비허용, G1의 정확한 문서 범위를 **9개 조회**로 재검증했다. 거래 close도 성공했다. 이 재검증은 저장된 69개 예상값을 출력하는 방식이 아니라 실제 TypeDB 조회다.

- functions SHA256: `3BD74572313C4B99C278171D41208CD6483D813DC4BC958DBD21E0FE498921ED`
- TypeDbClient SHA256: `34F8AFEFA3043991898232235A199700DB6DB776C929E4E62E435926E93B2CD8`
- 최종 queries SHA256: `D8A74726BF60314DAA9538E1EB8F37A00A3EB4518D6DD205D2E725F932DBBC7A`

실행 뒤 queries.json의 상태·보고서 링크만 갱신한 점은 원본 보고서 `postValidationMetadata`에 별도 해시로 기록했다. 쿼리 템플릿·함수 본문은 바뀌지 않았다.

focused 리뷰에서 핵심 의미·안전 조건의 중대한 결함은 확인되지 않았다. 리뷰어의 출력 제한으로 전체 69개 대조는 확인하지 못한 부분이 있었으며, 위 부모의 전체 JSON 검산과 독립 실제 조회로 보완했다.

최종 정적·안전 검사(부모 실행, 종료 코드 0): PowerShell 7.6.10에서 실행 파일 3개 parser, 허용 밖 경로 4건의 무요청 거부(HTTP audit 0), Recover 없이 종료 옵션을 주면 예상 종료 코드 1로 거부, Stage 2 JSON 파싱·비밀 마커·문서 링크·Unicode·브랜치·diff 검사를 통과했다. 최초 비밀 마커 검사에서는 실제 비밀이 아닌 승인 설명 키 `authorization`이 탐지되어 `approvalEvidence`로 명확히 이름을 바꿨다. 실제 인증 값의 발견·삭제를 뜻하지 않으며 함수·쿼리 의미와 실행 증거는 변경하지 않았다.

### 한계와 다음 승인

- 최종 24개 ALLOW/DENY/INDETERMINATE 사례·결함 주입·실행기 자체 검증은 **Stage 3 대상, 아직 미실행**이다.
- 전체 69개는 원시 후보·근거 검사이며 69개 최종 권한 판정으로 표현하지 않는다.
- 가장 오래 걸린 개별 검증 쿼리는 11,107ms였다. 작은 가상 데이터에서의 기능 확인이지 운영 인가 성능·SLA 검증이 아니다.
- 이전 중첩 함수의 지연·서버 종료 인과관계는 미확정이다. 현재 두 단계 구조가 해당 문제의 엔진 원인을 수정했다고 주장하지 않는다.
- 현재 서버 PID21248·DB·데이터를 보존하며, 함수 9개 저장 이후 기존 0개 함수 기준의 복구 모드를 자동 실행하지 않는다.
- Stage 2 Git 커밋·완료 승인·Stage 3 착수는 아직 하지 않았다.

Graphify: `graphify update .`의 실제 출력 로그를 직접 읽어 코드 그래프 재구축 43,854 nodes / 112,143 edges / 2,595 communities와 graph.json·graph.html·GRAPH_REPORT.md 갱신 메시지를 확인했다. 종료 코드 수치는 도구 출력에 표시되지 않았다. 미분류522파일, SQL parser 부재37파일, 구문 오류225파일, 무기호347파일 경고와 문서 의미 추출 미실행 안내가 있었다. 의존성을 추가 설치하지 않았으며 그래프로 TypeQL·PowerShell의 실제 검증을 대체하지 않는다.

**현재 요청:** Stage 2 관련 소스·설계·보고서 커밋 허용, Stage 2 완료 승인 및 Stage 3 착수. 사용자 변경·자격 증명·runtime·백업·원시 로그·무관한 변경은 커밋에서 제외한다.

## 14. macOS test_db 이관 후 독립 확인

2026-11-17 재개 시 Stage 2 산출물이 `67bc66c698a3e1fd29a84cee17e808df1377c279`에 포함된 것을 확인했다. 앞의 “미커밋”은 당시 기록이며 현재 Git 상태가 아니다. [구현계획 §13](../../plans/2026_11/task_m100_117_impl.md)에 사용자의 새 환경 적재·기준선 검증 승인을 기록했다. Stage 3 착수 승인으로 확대 해석하지 않는다.

- 새 대상은 실행 중인 `http://localhost:8000`의 기존 `test_db`, 실제 버전은 TypeDB CE 3.14.2다. 인증된 사전 schema GET은 HTTP 200·본문 `define`이었다.
- 적재 담당자는 기본 스키마·함수·픽스처의 각 compile/commit/close와 이후 39개 조회 성공을 알렸지만, 증거 파일 저장 전에 세션 사용량 제한으로 중단됐다. 그 알림만으로 39개 전체 통과를 확정하지 않으며 같은 담당 세션에 증거 저장을 요청했다. 원본 적재를 반복하지 않는다.
- 부모는 별도로 **읽기 전용** 재확인을 실행했다. 도구는 Code Mode의 JS `fetch`이며 redirect를 금지했다. 인증 정보·토큰은 메모리에만 사용했다. 이 도구에는 셸 종료 코드가 없으므로 HTTP 응답과 실제 결과로 판정한다.
- 확인 시각: `2026-11-17T02:06:52.551Z`. read 거래: `145c92e4-3c3b-4e85-8bfd-548106f68445`.
- 영속 스키마에서 함수 이름 9개를 확인했다: active-descendants, active-memberships, active-read-denials, descendant-paths, management-candidates, read-candidates, read-policies, resolve-account, valid-organizations.
- 동일 read 거래의 다음 12개 ID 집합 조회 모두 HTTP 200, 실제/기대 일치, 경고 없음이었다. 거래 close도 HTTP 200이었다.

| 타입 | 실제 ID 전집(기대와 일치) |
| --- | --- |
| account | A1, A2, A3, A4, A5, A6 |
| workforce-user | U1, U2, U3, U4, U5, U6 |
| organization | O1, O2, O3, O4, O5, O6 |
| document | D1, D2, D3, D4, D5, D6 |
| policy-version | P-DESC-v1, P-DIRECT-v1 |
| account-link | L1, L2, L3, L4, L5, L6 |
| organization-hierarchy | H1, H2, H3 |
| organization-membership | M1, M2, M3, M4, M5, M6, M7, M8 |
| document-responsibility | R1, R2, R3, R4, R5, R6 |
| policy-application | AP1, AP2, AP3, AP4, AP6 |
| read-denial | B1 |
| document-management | G1 |

조회 형식은 `match $x isa <타입>, has <속성> $id; fetch { "id": $id };`이다. 처음 다섯 객체 타입은 `object-id`, 나머지 관계는 `fact-id`를 사용했다. 응답 `answerType=conceptDocuments`와 중복을 포함한 정렬 ID 배열을 비교했다.

부모가 확인한 현재 SHA-256(`shasum -a 256`, 종료 코드 0):

- schema.tql: `6c2e6289a3d53cac18c02eecf52868237673427b2afa59829c26dd2bbe463d53`
- functions.tql: `3bd74572313c4b99c278171d41208cd6483d813dc4bc958dbd21e0fe498921ed`
- fixture-s1.tql: `314a7fbddca1ee2e392b3aaf240a891fbfef30dddfffbd1a7f3f24dbf3454f34`
- queries.json: `d8a74726bf60314daa9538e1eb8f37a00a3eb4518d6dd205d2e725f932dbbc7a`

이 독립 확인은 데이터·함수 정의의 현재 영속 상태를 확인한 것이며, 상세 속성·후보·금지·관리 조회 39개 전체나 최종 24개 판단의 대체 증거는 아니다. 적재 거래의 정확한 감사 기록은 담당자의 원 실행 증거가 확보되는 대로 대조한다. Gradle·GenTest·Graphify 재구축은 실행하지 않았다(업무/실행 소스 변경 없음). 서버 종료·재기동·DB 삭제/초기화·추가 적재·Git 커밋은 하지 않았다.

### 증거 저장 복구 및 최종 대조

동일 담당 세션이 기존 실행 context의 결과를 [환경 이관 기준선 JSON](../../draft/onto/typedb-validation/reports/environment-transfer-baseline-20261117T014652949Z.json)에 저장했다. 저장 재개 시 HTTP·적재 요청은 반복하지 않았다.

부모는 보고서 전문을 읽고 Python 표준 라이브러리로 원본 파일 해시 6개, 고유한 조회 39개의 실제/기대 문서 배열, 3개 적재 거래의 commit/close·HTTP 200 기록, 영속 함수 9개 이름과 비밀 패턴을 대조했다. 종료 코드 0이며 `git diff --check`도 종료 코드 0이다. 조회 구성은 ID 12개·상세 6개·단독 함수 5개·대표 후보/금지/관리 16개다. V02의 H1 경로, V06의 B1, G1의 문서 한정 관리 및 READ 비부여를 확인했다.

환경 이관 기준선 검증은 통과했다. 다만 원 HTTP 요청 본문 별도 해시는 계산하지 않았으며 저장 결과는 실행 context에서 전사한 증거다. 부모의 별도 실제 read 거래로 영속 함수와 12종 ID를 보완 확인했다. 최종 24개 판단·Stage 3 실행기는 여전히 미실행이며 이번 통과와 구분한다.

현재 승인 요청은 환경 이관 기준선 완료 및 Stage 3 변경계획 작성이다. 새 환경의 지속 실행기 방식과 V17~V20 독립 변형 DB 허용 범위는 그 변경계획에서 확정·승인받기 전 구현하지 않는다.
