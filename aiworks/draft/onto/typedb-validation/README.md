# TypeDB 독립 가상 검증 — legacy #117 실행물 전용

## 현행 설계와 실행물의 분리

문서 경계 갱신: 2026-11-18. 이 폴더의 실제 스키마·픽스처·9개 함수·Python/PowerShell 실행기는 **기존 #117 Account/U 기반 모델 전용**이다. Person + Affiliation·Group 종류 분리·Resource 트리의 실행 구현은 이 폴더에 반영되지 않았다. 아래 명령에 Person oid를 넣거나 U를 Person으로 해석해서 새 모델을 검증할 수 없다.

현행 문서: [Person + Affiliation](../../../../docs/specs/knowledge/person-affiliation.md), [Resource](../../../../docs/specs/knowledge/resource.md), [TypeQL 명세](../../../../docs/specs/knowledge/typeql.md), [검증 계획](../knowledge-foundation-typedb-validation-plan.md), [후속 검증 진입 계약](../knowledge-foundation-typedb-stage1-contract.md), [모델 이해 매뉴얼](../../../../docs/specs/knowledge/person-affiliation.md).

현재 승인은 문서 정비·문서 검증뿐이다. **새 모델 실행은 미승인·미구현**이며 아래 과거 승인 문구가 새 서버/DB 조작을 허용하지 않는다. 기존 실행물 재실행도 현재 상태·준비 증거·권한과 별도 승인 범위를 확인해야 한다. 비밀번호·토큰·환경 변수 값·인증 본문을 문서나 명령행에 복사하지 않는다.

## #117 당시 결과와 아래 사용 안내의 시간 범위

[최종 보고서](../../../report/2026_11/task_m100_117_report.md)와 [Stage 3 보고서](../../../working/2026_11/task_m100_117_stage3.md)에 기존 모델의 실제 24개 판단 및 증거가 기록되어 있다. 아래 “오프라인 단계”, “아직 주장하지 않는다”, “이번 구현 담당”은 각 절 작성 시점의 기록이다. 이후 #117 결과가 없었다는 뜻도, 새 Person 모델이 통과했다는 뜻도 아니다.

당시 스키마는 Entity 5개·Relation 7개·Attribute 10개다. S1은 계정·사용자·조직·문서 각각 6, 정책 2, L/M/H/R/AP/B/G는 6/8/3/6/5/1/1이다. Stage 1 기본 검산 18개, Stage 2 후보·근거 검산 69개, Stage 3 V01~V21/MGT01~03의 24개 판단은 **구모델 증거**이며 새 모델의 검증 수량으로 바꾸지 않는다.

아래 파일·버전·입력·명령·보안·복구 제약은 실제 실행 코드와 대응하는 legacy 사용 안내로 보존한다. 특히 prepare/recover는 현재 준비된 환경에서 반복 실행할 일반 명령이 아니다. 당시 macOS/Windows 자원 상태를 이번에 재조회하지 않았으며 실패 자원 삭제·초기화·재사용 권한을 추정하지 않는다.

## 당시 macOS Stage 3 실행 계약

#117 / m100 / `local/task117`. 구현계획 v2 및 Stage 3 착수는 승인되었다.
아래 Python 실행기는 표준 라이브러리만 사용하며 **현재 오프라인 검증 단계**다.
TypeDB 실제 24개 판정이나 변형 DB 준비 성공을 아직 주장하지 않는다.
실제 DB 쓰기는 부모의 코드 검토·준비 확인 후 진행하며 Stage 4·커밋은 범위 밖이다.
아래 Windows 절은 과거 3.13.6 기록이며 현재 서버 조작 명령이 아니다.

### 파일과 실행

- `typedb_http.py`: 정확히 `http://localhost:8000`, TypeDB CE 3.14.2만 허용.
  프록시·redirect·자동 재시도를 차단하고 요청별 30초 timeout을 적용한다.
- `validate.py prepare-variants`: `test_db`의 실제 읽기 기준선·함수9개 및
  신규 이름 전체 충돌을 검사한 다음 `kf_117_v17_r01`~`kf_117_v20_r01`만 생성한다.
  이름 하나라도 존재하면 모든 생성 전에 중단한다. 기존 자원을 재사용/초기화하지 않는다.
- 원본 schema·functions를 각각 schema 거래로 compile/commit/close하고 독립 변형
  fixture를 write 거래로 commit/close한다. 원본 파일은 수정하지 않는다.
  대상 B1/M1 구문이 정확히 한 개가 아니면 첫 CREATE 전에 중단한다.
- `validate.py run --preparation <성공한 준비 JSON>`: 모든 DB가 읽기 전용이다.
  준비 증거의 소스 해시·자원·종료 상태를 확인하고 실제 기준선을 다시 읽는다.
  준비 후 실행 소스·사례·템플릿이 바뀌면 낡은 증거로 실행하지 않는다.
  자동 재준비/삭제/이름 변경 대신 부모 검토를 요청한다.
- `validate.py recover-variants --failure <아래 고정 실패 JSON>`: 사용자 별도
  **보존 복구 승인**에 한정한 명시적 예외다. 일반 `prepare-variants`는 여전히
  기존 이름이 하나라도 있으면 중단한다.
- `cases.json`: V01~V21, MGT01~03의 정확한 입력·기대값·필수 근거.
  판정 함수에는 사례 ID나 expected를 전달하지 않으며 기대값은 사후 비교에만 사용한다.
- `test_validation.py`: 네트워크 없는 모의 HTTP/거래·판정·증거·변형 검증.

저장소 루트의 정확한 오프라인 명령:

```bash
python3 -m unittest discover -s aiworks/draft/onto/typedb-validation -p 'test_validation.py'
git diff --check
```

**아래 두 명령은 부모의 live 준비 확인 후 사용자 보안 입력이 가능한 터미널에서만 실행한다.**
자격 증명은 CLI 인자나 파일에 넣지 않는다.

```bash
python3 aiworks/draft/onto/typedb-validation/validate.py prepare-variants
python3 aiworks/draft/onto/typedb-validation/validate.py run --preparation <출력된-성공-준비-JSON-경로>
```

사용자 이름은 터미널 입력, 비밀은 `getpass`로 입력한다. 또는 사용자가 실행 환경에
`TYPEDB_USERNAME`·`TYPEDB_PASSWORD` 두 환경 변수를 **별도 보안 수단으로 주입**해야 한다.
변수 값이나 이를 포함한 셸 명령을 기록하지 않는다. 비대화형 환경에 안전한 주입이
없으면 `SECURE_INPUT_UNAVAILABLE` 조건으로 실패한다. JS fetch의 과거 성공은
이 Python 실행기의 인증·적재·실행 성공 증거가 아니다.

성공은 종료 코드 0, 모든 오류·비교 실패·warning·응답 절단·commit/close 실패는 비0다.
오류 반사 원문을 출력하지 않고 `reports/stage3-<명령>-<UTC>.json`에 비밀 제거
HTTP 상태·원본/실행기/템플릿/사례 해시·거래 수명·실제 행·기대·검사 결과를 저장한다.
CE 3.14.2에서 실제 확인된 query 응답의 `query: null`은 허용한다.
공식3.14.2 요청 계약에 따라 모든 query에 아래 옵션을 명시해 사용하지 않는 구조를 끈다.
비null query 값·알 수 없는 필드·절단·warning은 계속 실패로 처리한다.
write `conceptRows`는 `{data, involvedBlocks}` 형태를 검사한 후 원시 concept literal
없이 `rowCount`만 준비 보고서에 투영한다. schema `ok`의 answers는 null이어야 한다.

```json
{"query": "<TypeQL>", "queryOptions": {"includeQueryStructure": false}}
```

공식 근거:
[3.14.2 query message](https://github.com/typedb/typedb/blob/3.14.2/server/service/http/message/query/mod.rs#L46-L81),
[답변 encode](https://github.com/typedb/typedb/blob/3.14.2/server/service/http/message/query/mod.rs#L95-L135).
이 공식 요청 적용의 오프라인 재생 통과는 실제 write 응답 호환성 입증이 아니다.
이전 실패 응답 원문은 보존되지 않았으므로 구조 기본값과 오류의 인과는 유력가설이며,
수정 후 사용자 안전 입력 실행으로 확인해야 한다.
진단용 `error`에는 명시적 allowlist의 단일 `ValidationError` 코드만 남긴다.
임의 예외·알 수 없는 코드의 원문은 `VALIDATION_FAILED`로 대체하며 최종 비밀 검사도 유지한다.
인증 본문·토큰·환경 변수 값은 저장하지 않는다. 비밀 반사가 탐지되면 오염된
보고서 전체를 폐기하고 고정 실패 문서만 남긴다. 생성·적재 부분 실패 자원은 보존한다.

### 이번 V17 보존 복구

아래 명령도 **부모의 코드 검토·live 진입 확인 후 사용자 보안 터미널에서만** 실행한다.
이번 구현 담당은 live 요청·쓰기를 하지 않았다.

```bash
python3 aiworks/draft/onto/typedb-validation/validate.py recover-variants --failure aiworks/draft/onto/typedb-validation/reports/stage3-prepare-variants-20261117T024657277124Z.json
python3 aiworks/draft/onto/typedb-validation/validate.py run --preparation <출력된-성공-복구-JSON-경로>
```

- 실패 파일 경로와 SHA-256
  `de444333b397b6ff14610c0e9b5c6a20014e792dadcfa20115a579137516294b`,
  원본4개 해시, 정확한 거래 ID·schema2개 commit/close·fixture 미commit/close를 고정 검사한다.
  기존 실패 증거를 편집하거나 현재 Python 해시로 과거 실행 증거를 위장하지 않는다.
- 첫 쓰기 전에 현재 DB 이름이 V17만 존재하고 나머지3개가 없는지,
  `test_db` 실제 기준선18개, `test_db`와 V17의 **전체 canonical schema 원문 exact equality**
  및 함수9개, V17 전체 데이터 `count`의 정수0을 새 read 거래로 검사한다.
  부모의 사전 독립 조회는 참고 증거이지 이 재검사를 생략하는 근거가 아니다.
- V17은 기존 스키마/함수를 절대 재정의하지 않고 fixture만 write/commit/close한다.
  HTTP 경계도 복구 모드에서 V17 CREATE/schema 거래를 차단한다.
  V18~V20은 신규 생성하여 준비한다. 원본 test_db는 항상 읽기 전용이다.
- 복구 보고서에서 보존된 과거 schema 거래와 이번 실제 fixture 거래를 구분하고,
  실패 파일 해시·schema 전체 해시 비교·count0의 실제 문서/거래를 보존한다.
  `run`은 성공 복구 보고서의 준비 출처와 현재 실행 소스 해시를 확인한다.
- 중간 실패 시 자동 재시도·삭제·초기화·새 이름을 만들지 않는다.
  V17에 데이터가 하나라도 있거나 다른3개가 생긴 상태에서는 이 복구를 반복하지 않는다.

### 판단·원시 근거

- 이관 기준선 JSON의 원본4개 해시를 대조해 유효한 증거를 재사용하며 12종 ID/상세6개를
  실제 DB에서 검산한다. 준비·실행 증거는 그 보고서 자체의 SHA-256도 기록한다.
- 각 사례의 계정→사용자/L→후보·금지·관리·정책·소속·책임 조회는 동일 read 거래/T다.
  사용자 ID는 실제 유일 계정 응답만 사용한다. trace의 쿼리 전문·해시·실제 행과
  `identityEvidence`가 같은 snapshot 거래를 연결한다.
- 현 `resolve-account`는 L 활성·기간을 검사하고 **사용자 active는 필터링하지 않는다**.
  V08은 실제 U4/L4를 받은 뒤 사용자 상태 false로 DENY다. 다른 0행·복수/중복
  식별 결과는 사용자 선택 없이 INDETERMINATE이며, 쿼리 오류와는 다르다.
- 기간·정책·조직 경로·활성 소속은 TypeDB가 계산한다. Python은 그래프를 순회하지 않는다.
  후보 행을 섞지 않고 ALLOW의 필수 근거가 한 실제 witness와 L에 함께 있는지 확인한다.
  B1 금지 우선과 V11의 책임 부재를 다른 사유로 보존한다.
- V15/V16/V21은 외부 완전성/모호성 **선언 주입**이다. 실제 DB 행을 수정하거나
  모호한 연결을 DB에 생성하지 않는다. 선언과 실제 원시 응답을 별도로 보존한다.
- V17은 B1 관계만 없는 독립 결과 상태, V19/V20은 M1 종료/시작 경계다.
  **V18은 S1과 동일한 관련 결과 상태일 뿐 실제 금지 등록·해제 실행 입증이 아니다.**
- MGT01~03은 문서 한정 관리 사실만 검사하며 금지 변경·관리자 지정·READ 부여를 하지 않는다.
- 운영 최신성·실데이터·동시 철회·순환 그래프·관리자 지정 주체는 범위 밖이다.
  소스 변경 후 Graphify 갱신은 모든 writer 조정 뒤 부모 담당이다.

## 과거 Windows Stage 1·2 기록

## 승인된 명시적 복구 모드

별도 소유 서버 종료 승인이 있을 때만 `-Recover -StopUnresponsive`를 사용한다.
기록 PID·경로·UTC 시작 시각·리스너 소유권을 확인하고 비인증 `/v1/version`을
redirect/프록시 없이 최대 5초간 한 번 조회한다. 응답 정상인 서버는 종료·재기동하지 않고
읽기 기준선만 검산한다. 응답하지 않는 정확한 소유 프로세스만 승인된 `Stop-Process`로
종료하며, 종료 확인 후에만 백업·복구한다. PID 재사용/다른 소유자는 즉시 중단한다.

`Start-IsolatedTypeDb.ps1 -Recover`는 #117의 별도 복구 승인에 한해서 사용한다.
기본 실행은 여전히 신규 경로만 허용한다. 복구는 정확한 r01의 기존 기록·설정·버전,
기록 PID 종료 및 다른 TypeDB 부재·포트 확보를 확인한다.
서버가 정지한 상태에서 전체 r01을 `runtime/r01-backup-<UTC>`에 복사하고,
원본 전후 및 복사본의 모든 파일 경로·크기·SHA256 일치를 확인한 뒤에만 재기동한다.
기존 데이터·로그·소유 기록은 백업에 보존하며 신규 로그는 timestamp 하위 폴더에 둔다.
최대 30회의 1초 foreground readiness 대기 뒤 인증·DB 목록·저장 함수 0개와
Stage 1의 12종 ID 전집을 읽기 전용으로 검산한다.
실패하면 보존하고 중단한다. DB 삭제/재적재·버전 변경·자동 종료는 하지 않는다.
증거는 `reports/stage2-recovery-*.json`에 남긴다.

#117 / m100 / `local/task117`. 승인된 Stage 1·2 범위의 가상 검증이다.
업무 DBML·Java·GraphQL·실데이터와 분리한다. 이 절 작성 당시에는 Stage 3 실행기가 없었다.

## 실행 전제와 순서

- 부모 세션의 파일 통합·검토 후 실행한다. 파일 작성만으로 서버/DB 검증 성공을 뜻하지 않는다.
- 설치된 TypeDB CE 3.13.6과 Windows `pwsh` 기본 기능만 사용한다.
- 원본 `C:/Users/nowone/AppData/Local/TypeDB/server/config.yml`은 읽기 전용이다.
- 런타임은 이 폴더의 **새 `runtime/r01`**뿐이다. 기존 경로/DB/포트 발견 시 중단한다.
- 서버는 별도 수명 프로세스다. PID·시작 시각·인자·설정 해시는 `runtime/r01/process.json`,
  stdout/stderr 및 서버 로그는 제외된 `runtime/r01/logs/`에 기록한다. 자동 종료·삭제하지 않는다.
- gRPC `127.0.0.1:11729`, HTTP `127.0.0.1:18000`만 허용한다. Admin/진단/외부 보고/TLS는 비활성이다.
- 자격 증명은 같은 세션의 `PSCredential` 또는 사용자 Windows DPAPI 파일
  `C:/Users/nowone/AppData/Local/Temp/opencode/typedb-117/credential.xml`만 사용한다.
  파일이 없으면 프롬프트 없이 실패한다. 사용자가 보안 입력 후 해당 경로에
  `Get-Credential | Export-Clixml -LiteralPath <위 경로>`로 저장하거나 메모리로 전달한다.
  상위 폴더 생성과 보안 입력은 사용자 수동 단계다. 비밀번호를 CLI 인자/소스/로그에 쓰지 않는다.

```powershell
pwsh -NoProfile -File aiworks/draft/onto/typedb-validation/Start-IsolatedTypeDb.ps1
pwsh -NoProfile -File aiworks/draft/onto/typedb-validation/Invoke-Stage1.ps1
# 메모리 방식은 대화형 pwsh의 동일 세션에서만:
# $credential = Get-Credential
# & ./aiworks/draft/onto/typedb-validation/Invoke-Stage1.ps1 -Credential $credential
```

기동 요청 성공은 readiness가 아니다. 적재 실행기는 소유 PID/루프백 리스너·실제 HTTP 버전·인증된
databases 응답을 확인한 뒤 **새 `kf_s1_20261116_r01`만** 생성한다.
기동 직후 준비되지 않았다면 적재 이전에 중단하며, 기존 DB가 생긴 뒤에는 재적재하지 않는다.
실패 자원은 보존하고 부모에게 보고한다. 종료/정리/재시도 자원명 변경은 별도 승인 대상이다.

## HTTP 계약과 증거

HTTP advertise 주소는 `http://127.0.0.1:18000` URI로 지정한다.
TypeDB **3.13.6 태그**의 `server/parameters/config.rs` 설정 테스트도
`http://127.0.0.1:8000` 형식을 사용한다(설정 필드 자체는 문자열).
M8 참여자는 공식 3.x `statements/links.adoc`의
`$relation isa type, links (role: $player)` 패턴으로 명시한다.
Stage 1의 쿼리 컴파일·오류 프로브와 Stage 2의 함수·후보 조회를 실제 3.13.6에서 검증했다.

공식 `typedb-docs/3.x-development`의 `typedb-http-api.adoc` 및
`partials/http-api/responses/{query,transaction,get-databases,error}.json.adoc`를 기준으로 구현했다.
사용한 endpoint는 실제 3.13.6 응답으로 확인했지만 현행 문서의 모든 API 호환을 보장하지 않는다.
`token`, `transactionId`, `databases:[{name}]`,
`queryType/answerType/answers/warning` 객체를 엄격히 읽으며 알 수 없는 형식/경고/절단은 중단한다.
commit/close/DB 생성은 HTTP 200 빈 본문만 인정한다.
단, schema GET은 실제 응답인 `text/plain; charset=utf-8`과 `define` 시작을 검사한 뒤 원문 스키마로 정규화한다.

클라이언트는 redirect·프록시를 차단하며 정확한 GET/POST 경로와 자신이 연 트랜잭션만 허용한다.
DELETE·one-shot query·외부 주소·다른 DB·토큰 재인증 전환은 지원하지 않는다.
오류 본문/인증 본문/토큰은 출력·보존하지 않는다. 임의 오류 문자열의 비밀 반사를 막기 위해
원시 오류 메시지/코드를 고정 표시로 대체하고 HTTP 상태·경로만 기록한다.
이는 원시 오류 보존보다 비밀 비노출을 우선한 제한이며 상세 원문이 필요하면 별도 안전 검토한다.

`reports/stage1-*.json`은 해시·고정 UTC T·ID 전집/수량·상태·종료 경계·옵션·트랜잭션 참조와
비밀 제거 HTTP 상태를 담는다. 예상 오류 프로브는 별도 읽기 트랜잭션의 400 오류 envelope만 인정한다.
S1 시간은 UTC DATETIME이며 M6 종료는 `2026-11-16T00:00:00`이다.
이 보고서는 V01~V21/MGT01~03 통과 증거가 아니다.

## 실제 Stage 1 결과

3.13.6의 신규 격리 인스턴스에서 schema/write commit과 기본 검산 18개·의도된 오류 프로브가 성공했다.
현재 결과와 승인 상태는 [정식 Stage 1 보고서](../../../working/2026_11/task_m100_117_stage1.md)를 따른다.
기본 DB가 이미 존재하므로 `Invoke-Stage1.ps1`을 재적재 목적으로 반복 실행하지 않는다.

## 실제 Stage 2 결과와 두 단계 조회

중첩 계정→후보 함수의 지연 문제를 피하기 위해 작업지시자가 승인한 **동일 READ 거래의 두 단계 조회**를 사용한다.

1. `resolve-account`가 실제로 반환한 업무 사용자·L 연결을 정확히 한 행 확인한다. 0행·복수행은 임의 선택하지 않는다.
2. 그 사용자만 `read-candidates` 조회에 전달한다. 정책·AP·R·M·활성/기간·하위 경로는 DB가 계산하고 요청 행위 READ 검사도 DB 쿼리에 둔다.
3. 같은 거래에서 금지·관리 근거를 조회하고 실제 L을 일관된 후보 행에 결합한다. 실행기가 조직 그래프를 탐색하지 않는다.

`functions.tql`의 9개 함수가 DB에 저장되었고, 원시 후보·금지·관리 검산 69개와 새 read 거래의 영속 함수 검증을 통과했다.
판단·증거·장애 이력·한계는 [Stage 2 보고서](../../../working/2026_11/task_m100_117_stage2.md)를 따른다.
이는 최종 ALLOW/DENY/INDETERMINATE 24개 사례나 운영 보안·성능 검증의 완료가 아니다.

`queries.json`의 productionEvidenceFlow가 현재 계약이다. 과거 diagnosticSequence는 진단 이력이며 D06 중첩 wrapper는 비활성이다.
현재 복구 스크립트의 읽기 기준선은 함수가 없던 시점(0개)에 고정되어 있다. **9개 함수 저장 후에는 복구 명령을 자동 재실행하지 말고**, 현재 스키마 기준선을 반영하는 후속 검토·승인을 먼저 받는다. 런타임·백업·자격 증명은 커밋하지 않는다.
