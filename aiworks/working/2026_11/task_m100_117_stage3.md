# TypeDB 지식 기반 — Stage 3 진행 보고

작성일: 2026-11-17. GitHub NowOne/now-msa #117 / m100 / `local/task117`.

최신 상태: **Stage 3 실제 24/24 판단 및 근거 검증 완료·사용자 승인, 관련 커밋 및 Stage 4 착수 승인 확인**. §1~8은 당시 진행/실패/복구 기록이며 최종 결과는 §9를 따른다.

## 1. 승인·상태

[변경 구현계획 v2](../../plans/2026_11/task_m100_117_impl_v2.md)에 대해 사용자가 “계획 승인·Stage 3 착수 (Recommended)”을 선택했다. 현재 STAGE_IMPLEMENTING(Stage 3), 오프라인 구현·부모 검토 완료 및 안전한 실제 인증 입력 대기다. Stage 3 완료·Stage 4·커밋·통합은 미승인이다.

적용 Skill: `hyper-waterfall`·`skill-router`로 승인/범위를 관리하고, 부모가 로드한 `verification-planning`의 actual/expected·거래·해시 증거 경로를 담당자에게 전달했다. 담당자가 별도로 해당 Skill을 실행했다고 주장하지 않는다.

## 2. 구현·검토 범위

- 추가: `typedb_http.py`, `validate.py`, `test_validation.py`, `cases.json`.
- 수정: 실행 폴더의 `README.md`, `.gitignore`.
- 증거: [오프라인 자체 검증](../../draft/onto/typedb-validation/reports/stage3-offline-20261117T022728Z.json).
- 기존 TypeQL 3개·조회 템플릿은 유지한다. 업무 Java·DBML·GraphQL·GenTest 변경은 없다.

부모는 Python 파일 3개·사례24개·오프라인 증거 전문과 README 실행 안내를 읽었다. 주소/DB/거래 allowlist·기본 DB 쓰기 차단·redirect/프록시 차단·30초 timeout·오류/close 비성공·비밀 반사 제거를 확인했다. 실제 사용자/L 전달, 같은 read 거래의 원시 후보/금지/관리 및 expected와 actual의 분리를 검토했다.

V08은 resolve-account가 반환하는 U4/L4와 실제 inactive 상태를 구분하며, V16 등 외부 주입은 실제 DB 행을 보존한다. 관리 지정은 READ 허용이 아니다. 변형은 신규4개 이름 충돌과 원본 치환 단위를 생성 전에 확인하며 V18은 결과 상태만 검증한다.

## 3. 실제 검증

담당자의 검증 후 부모가 다음 focused 검증을 직접 실행했다.

```bash
python3 -m unittest discover -s aiworks/draft/onto/typedb-validation -p 'test_validation.py'
git diff --check
```

결과: **37 tests / OK / 종료 코드 0**, diff 검사 종료 코드 0. 모의 HTTP 결과이며 실제 24개 판단 통과가 아니다. Graphify 갱신은 부모가 `graphify update .`로 시작했으며 완료 결과는 별도 기록한다. Gradle·GenTest는 실행하지 않았다(독립 Python·TypeQL 검증 범위).

## 4. 실제 실행 진입 조건

현재 도구의 Python 프로세스에 비밀을 안전하게 주입한 수단이 없다. 비밀번호/토큰을 셸 명령·소스·파일에 넣지 않으며 JS fetch로 대신 실행한 결과를 Python 하네스 통과로 보고하지 않는다.

사용자는 저장소 루트의 실제 터미널에서 다음 명령을 실행하고 사용자명과 비밀번호를 프롬프트에 입력할 수 있다.

```bash
python3 aiworks/draft/onto/typedb-validation/validate.py prepare-variants
```

성공 시 `PASS`와 준비 증거 경로가 출력된다. 실패하면 재실행·DB 삭제·이름 변경 없이 부모에게 결과를 알린다. 준비가 성공한 다음에만 출력된 증거를 `run --preparation`에 전달한다. 준비·실행 명령은 비밀을 인자로 받지 않는다.

현재 신규 변형 DB 생성·실제 Python 인증/적재·24개 판단은 **미실행**이다. `test_db`는 읽기 전용으로 보존한다. 다음 조건은 사용자 보안 입력을 통한 실제 실행이며 추가 범위 승인을 요청하는 것은 아니다.

## 5. 최초 실제 실행 실패와 원인 분리

사용자가 준비 명령의 실패를 알렸다. 부모는 [실패 증거](../../draft/onto/typedb-validation/reports/stage3-prepare-variants-20261117T023518546574Z.json)를 읽었다. 실제 Python 인증·스키마 GET·첫 account ID 조회와 read 거래 close는 모두 HTTP 200이었다. 신규 DB 생성 요청은 없고 read 거래는 `34945d87-60c6-4f5d-9844-79605f4fd907`, closed=true다. 앞 절의 “실제 인증 미실행”은 이 요청 이전 상태다.

부모는 실제 read 거래 `e036a667-25e9-4d19-a46a-103ab4ac1280`에서 첫 조회를 재현했다. 원문 오류·비밀은 수집하지 않았다. 응답은 다음 정상 envelope였고 close도 성공했다.

```json
{"queryType":"read","answerType":"conceptDocuments","answers":[{"id":"A1"},{"id":"A2"},{"id":"A3"},{"id":"A4"},{"id":"A5"},{"id":"A6"}],"query":null,"warning":null}
```

현재 클라이언트의 허용 envelope 키에는 `query`가 없다. 테스트의 모의 응답에도 이 실제 키가 없어 오프라인 테스트로 차이를 발견하지 못했다. 실제 응답을 사용한 실패 회귀를 먼저 추가하고 최소 수정하는 작업을 동일 담당자에게 요청했다. 또한 기존 main의 고정 `VALIDATION_FAILED`가 안전한 검사 코드까지 감추므로, 비밀 비노출을 유지하면서 고정 오류 코드만 보고하도록 보완한다. DB 변경·자동 재시도는 하지 않는다.

적용 Skill은 부모가 로드한 `diagnosing-bugs`이며 실제 HTTP 응답 → 오프라인 실패 회귀 → 최소 수정 → 통합 재검증 순서로 진행한다.

Graphify 최초 갱신 완료 로그: 47,621 nodes / 115,650 edges / 3,668 communities 및 graph.json·graph.html·GRAPH_REPORT.md 갱신. 미분류522파일·SQL parser 미설치37파일·구문 오류225파일·무기호347파일 경고와 문서 의미 갱신 미실행 안내가 있었다. 의존성을 설치하지 않았고 종료 코드 수치는 알림에 표시되지 않았다. 후속 Python 수정으로 영향받는 그래프는 최종 파일 조정 후 다시 갱신한다.

### 응답 호환성 수정 검증

[수리 증거](../../draft/onto/typedb-validation/reports/stage3-query-envelope-repair-20261117T023936Z.json)를 부모가 읽고 변경 코드와 대조했다. 실제 응답을 그대로 넣은 회귀는 수정 전 `QUERY_ENVELOPE` 오류를 재현했고, 고정 오류 코드 소실 회귀도 실패했다(2 tests, error 1/failure 1, 종료 코드 1). 수정 후 부재/null `query`만 허용하며 비null·unknown·truncated·warning은 계속 거부한다. 오류 보고는 명시 allowlist의 단일 `ValidationError` 코드만 허용하고 임의 예외 원문은 저장하지 않는다.

담당 focused 2개·전체 42개 통과 후 부모가 전체 unittest를 재실행했다: **42 tests / OK / 0.116s / 종료 코드 0**, `git diff --check` 종료 코드 0. 원본 TypeQL·조회 템플릿은 변경하지 않았다. 이 수정은 live 실행을 대신하지 않는다.

최초 실패는 DB 생성 전 중단됐으므로, 사용자가 동일 준비 명령에 안전 입력하여 다시 실행할 수 있다. 새 이름 충돌 검사는 그대로 유지하며 기존 DB 발견 시 중단한다. 실제 준비 성공 증거를 확인한 뒤에만 `run --preparation`을 안내한다.

## 6. 두 번째 준비 실패 — 부분 자원 보존·재시도 중단

사용자의 [두 번째 실패 증거](../../draft/onto/typedb-validation/reports/stage3-prepare-variants-20261117T024657277124Z.json)를 부모가 확인했다. 기본 DB의 기준선 18조회는 통과했고 V17 DB `kf_117_v17_r01`이 생성됐다. 기본 schema·함수는 각각 commit/close 성공했으나 변형 fixture write 응답 HTTP 200을 `QUERY_ENVELOPE`로 거부하여 커밋하지 않았다. write 거래 `ec2f1b12-a54c-4954-bc4f-69cb5ad3aa31`은 closed=true, committed=false다. V18~V20 생성에는 도달하지 않았다.

부모는 승인된 변형 이름만 목록에서 확인하고 V17을 읽기 전용으로 조회했다. 거래 `0a34b27f-103d-46b5-8c84-87cb1071059b`, `match $x isa $type; reduce $count = count; fetch { "count": $count };`의 결과는 HTTP 200·count=0이고 close도 성공했다. 영속 함수9개는 존재하며 다른 승인 변형 DB3개는 없었다. 서버 종료·삭제·재적재는 하지 않았다.

`step-back`을 적용해 정상 read 응답 하나에만 맞춘 검사를 반복 확장하지 않고 read/write/schema 응답 계약 전체를 공식 근거와 기존 클라이언트로 확인하도록 읽기 전용 조사를 배정했다. 전체 응답별 회귀 검증 뒤 복구 실행안을 제시한다.

현재 **준비 명령 재실행 금지**다. 기존 이름 충돌 차단은 유지한다. V17의 기존 스키마·함수와 빈 데이터 검증을 근거로 남은 fixture만 적재하는 명시적 복구는 원 계획의 기존 DB 재사용 금지에 대한 예외이므로 별도 승인을 받기 전 구현·실행하지 않는다. DB 삭제·초기화·다른 이름으로 재시도하지 않는다.

### 복구 승인 및 공식 계약 재검토

사용자가 **“보존 복구 승인 (Recommended)”**을 선택했다. [변경계획 §7](../../plans/2026_11/task_m100_117_impl_v2.md#7-부분-준비의-명시적-보존-복구-승인)에 정확한 예외를 기록하고 동일 담당자에게 오프라인 수정·복구 검증을 배정했다. 실제 복구 쓰기는 아직 하지 않았다.

Explorer의 공식 태그 조사 후 부모도 [3.14.2 HTTP query 모듈 원문](https://github.com/typedb/typedb/blob/3.14.2/server/service/http/message/query/mod.rs#L46-L135)을 직접 읽었다.

- 요청은 최상위 `queryOptions` 객체의 `includeQueryStructure: false`로 사용하지 않는 구조 메타데이터를 끌 수 있다.
- 응답은 `queryType/answerType/answers/query/warning` 5개 필드다. 문서형은 query=null, 행형은 기본 구조 포함 시 객체를 반환할 수 있으며 schema ok는 answers/query/warning=null이다.
- 구조 객체를 무조건 허용하는 넓은 파서 대신 요청에서 명시적으로 끄고 null 응답을 엄격히 검증하는 단순 경로를 선택했다.
- 실제 실패 응답 원문은 보존되지 않았으므로 nonnull 구조 때문에 거부됐다는 설명은 공식 기본값·실패 위치에 기반한 유력 원인이다. 새 옵션을 사용한 실제 준비 성공 전까지 원인 수정 완료를 선언하지 않는다.

부모는 추가 GET 2개(각 HTTP200)에서 `test_db`와 V17의 canonical schema 전문이 **정확히 동일(각 7,703자)**함을 확인했다. 복구 실행기에서도 기본 DB 기준선 검산과 canonical 전문 비교, 데이터0개·나머지3개 DB 부재를 쓰기 직전에 다시 확인하도록 지시했다.

### 보존 복구 구현의 검토·오프라인 재검증

[보존 복구 자체검증 증거](../../draft/onto/typedb-validation/reports/stage3-preserved-recovery-offline-20261117T030018Z.json)를 부모가 전문 확인했다. `recover-variants --failure`는 정확한 실패 문서 SHA·원본4개·기존 schema 거래의 commit/close 출처를 고정하고, 모든 복구 전 상태 검사를 첫 write 전에 수행한다. HTTP 경계에서도 V17 생성·schema 거래는 거부한다. 정상 write 응답은 필요한 shape 검사 뒤 rowCount로 투영하여 원시 concept·구조 리터럴을 보존하지 않는다.

담당자의 RED2개 → focused9개 → 전체52개 통과 증거를 확인하고, 부모가 전체 unittest를 재실행했다: **52 tests / OK / 0.178s / 종료 코드 0**, `git diff --check` 종료 코드 0. 전체 준비→run24 및 보존복구→run24, rollback/close, 잘못된 부분 상태와 증거 변조 거부가 포함된다. 이는 실제 TypeDB24개 판정이 아닌 오프라인 재생 증거다.

최종 Python 수정 뒤 `graphify update .`를 다시 시작했다. 실제 보존복구는 사용자 터미널의 안전 입력 대기다. 기존 `prepare-variants` 대신 아래 승인된 한정 복구 명령만 안내한다.

```bash
python3 aiworks/draft/onto/typedb-validation/validate.py recover-variants --failure aiworks/draft/onto/typedb-validation/reports/stage3-prepare-variants-20261117T024657277124Z.json
```

## 7. 실제 보존 복구 성공 및 판단 실행의 서버 접속 차단

사용자가 “복구 성공”을 알렸고 부모는 [실제 복구 JSON](../../draft/onto/typedb-validation/reports/stage3-recover-variants-20261117T034117432684Z.json)을 검사했다. 현재 소스 해시로 `verify_preparation`을 통과했고 HTTP158건 모두200, 거래16개 모두 정상 close, 신규 schema6거래·fixture write4거래 commit을 확인했다. V17의 기존 schema2거래는 과거 실패 증거 출처로 유지되며 재정의하지 않았다. 변형별 baseline은 18/18/19/19개다. 복구 직전 canonical 전문 해시가 양쪽 동일했고 실제 count0 검사를 통과했다. 보고서 쿼리 해시 대조·검증 명령 종료 코드0이다.

이어 사용자가 읽기 전용 run의 실패를 알렸다. [실제 run 실패 JSON](../../draft/onto/typedb-validation/reports/stage3-run-20261117T034235482450Z.json)은 `HTTP_TRANSPORT_OR_FORMAT_FAILURE`이며 첫 비인증 GET `/v1/version`부터 status=null·17ms로 실패했다. 계정 인증·거래·사례 조회에 도달하지 않았고 결과0개다.

부모는 Python 표준 라이브러리·프록시 차단·5초 timeout으로 같은 비인증 URL을 확인했다. 결과는 **ConnectionRefusedError / errno61 / 종료 코드1**이다. 이는 판단 로직 실패나 잘못된 기대값의 증거가 아니라 현재 서버 접속 차단이다. 서버 종료 원인은 미확인이고 에이전트가 서버를 종료·재시작하지 않았다.

현재 준비 증거·DB를 보존한다. 사용자에게 기존 서버 상태/HTTP8000 확인을 요청하고, 응답이 복구된 뒤 **동일 준비 증거를 사용하는 read-only run만** 재시도한다. prepare/recover 재실행·DB 삭제·초기화는 하지 않는다.

Graphify 최종 Python 수정 후 완료 로그: **47,674 nodes / 115,785 edges / 3,696 communities** 및 graph.json·graph.html·GRAPH_REPORT.md 갱신. 경고는 미분류522·SQL parser 부재37·구문 오류225·무기호347파일 및 문서 의미 갱신 미실행이다. 추가 설치는 하지 않았으며 종료 코드 수치는 알림에 표시되지 않았다.

## 8. Homebrew 파일 한도 장애 복구

사용자가 `brew services start typedb` 이후에도 HTTP 접속이 안 된다고 알렸다. 읽기 전용 조사와 부모의 직접 확인 결과 서비스 loaded=true/running=false/exit_code=1, launchd soft maxfiles=256, 서비스별 한도 없음이었다. `/opt/homebrew/var/log/typedb/typedb.log.2026-11-17-03`에는 RocksDB가 V17의 OptimisedPrefix25를 열다가 `Too many open files`로 실패하고 main.rs에서 panic한 기록이 있었다. HTTP는 config에서 활성화되어 있었고 DB 손상을 단정할 근거는 없었다.

작업지시자는 정확한 대상·8192 한도·재로딩 범위를 설명한 질문에 **“서비스별 한도 수정·재기동 승인 (Recommended)”**을 선택했다. 이는 원 계획의 서버 조작 금지에 대한 이번 장애의 한정 예외다.

부모 실행(각 종료 코드0):

1. `sh.brew.typedb`의 Label·ProgramArguments를 확인하고 원 plist를 승인 임시 폴더에 복사·바이트/해시 일치 검사했다.
2. `launchctl bootout gui/501 /Users/nowone/Library/LaunchAgents/sh.brew.typedb.plist`.
3. 위 plist에만 SoftResourceLimits/HardResourceLimits의 NumberOfFiles=8192를 추가했다.
4. `plutil -lint` 통과 후 `launchctl bootstrap gui/501`로 동일 plist를 로딩했다.
5. 백업 대비 다른 설정 불변 및 서버 config 해시 불변을 확인했다.

백업: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/typedb-117-service-20261117T035359Z/sh.brew.typedb.plist`, SHA256=`067157725bd8ae137a67017f3a426931be441826985882296510ba5cca816e8d`.

config.yml 유지 해시: `5f880c79223ea47ba8982ab56a3d34d8680df32a057e4beaa94e9172e014d680`. 전역 launchctl/kernel 한도·DB·데이터 경로는 변경하지 않았다.

실제 재검증: brew running=true/status=started/PID6814, launchctl maxfiles soft/hard=8192, 비인증 version GET HTTP200(TypeDB CE3.14.2). `2026-11-17T03:54:49.301Z`에 부모가 5개 DB에서 계정A1~A6과 금지ID를 읽기 전용으로 대조했다. 총10조회 모두HTTP200·기대 일치, 모든 거래close 성공. B1은 V17에만 없고 기본·V18~20에는 존재했다.

거래: 기본 `b9f9ce09-cdd7-4921-ad47-c984819404b1`, V17 `e9870f74-9f0b-4f1e-b5fa-efd514c3e561`, V18 `7f86a7aa-077a-4ed1-a52a-758f8be533e5`, V19 `ac0468eb-52fc-49b1-8793-3a92e37fa3e6`, V20 `60b66cbe-c9b8-4ee8-8838-750e239be44b`.

제한: Homebrew가 생성 plist를 재생성하면 서비스별 한도가 사라질 수 있다. 영구적인 Homebrew formula/custom service 변경은 이번에 수행하지 않았다. 재발 시 한도를 먼저 확인하며 DB를 삭제하지 않는다. 현재 다음 작업은 기존 준비 증거를 이용한 read-only run 재시도다.

## 9. 실제 24개 판단 최종 검증

사용자가 보안 입력으로 run을 실행해 “검증 성공”을 알렸다. 부모는 [실제 run 성공 JSON](../../draft/onto/typedb-validation/reports/stage3-run-20261117T035725423284Z.json)을 직접 기계 대조했다.

- **24/24 실제 결과·필수 근거 일치**, 누락/중복0, 실패0.
- ALLOW7 / DENY14 / INDETERMINATE3. 관리 범위 사례 MGT01~03도 이 24개에 포함된다.
- HTTP349건 모두200, read 거래29개 모두 close 성공·commit 없음. 사례 조회192개는 각 판단과 같은 read 거래에 연결되어 있다. 29거래는 기본/변형 기준선5개와 사례24개다.
- 현재 소스 해시와 성공 준비 증거 해시 일치. 모든 사례 TypeQL 전문의 SHA256·거래 참조 일치, 필수 근거/사유/부재 조건·응답 비밀 패턴 검사 통과.
- 부모 검증은 Python 표준 라이브러리에서 `validate.compare`·`validate.verify_preparation`과 별도 해시/거래/HTTP/고유성 검사를 수행했고 종료 코드0이다. 최종 `git diff --check`도 종료 코드0이다.
- V02: 실제 L1/U1, AP2/P-DESC-v1/R2/M1, O1→O2/H1의 일관된 후보 행으로 ALLOW.
- V06: 실제 허용 후보가 있어도 B1 근거로 DENY.
- V17/V18/V19/V20: 독립 DB에서 각각 ALLOW/DENY/DENY/ALLOW.
- V15/V16/V21: 실제 DB 반환값을 보존한 외부 불완전성/모호성 주입으로 INDETERMINATE. 엔진 단독 판정이 아니다.
- MGT01만 관리 ALLOW, MGT02~03은 DENY. G1은 READ 허용이 아니다.

오프라인 최종52개 테스트와 실제24개 판단은 서로 다른 증거다. 사용자 터미널 명령의 종료 코드 숫자는 직접 수집하지 못했으나 사용자 PASS 보고와 실제 JSON passed=true·HTTP·결과·거래를 확인했다. 부모 검증/테스트의 종료 코드와 구분한다.

원본 TypeQL·업무 소스·기본 DB 데이터는 변경하지 않았고, 새 변형 DB4개와 Homebrew 서비스별 한도 수정은 각각 명시적 승인 범위로 수행했다. 외부 plist와 임시 백업은 저장소 커밋 대상이 아니다. 커밋·통합·push·Issue 조작은 하지 않았다.

현재 요청: **Stage 3 완료 승인, 관련 소스·계획·증거·보고서의 타스크 브랜치 커밋 허용 및 Stage 4 최종 재현/리뷰·결과보고 착수 승인**. Stage 4는 승인 전 시작하지 않는다. 최종 승인·통합·Issue 종료는 별개다.

승인 결과: 사용자가 위 구체적 질문에 **“완료·커밋·Stage 4 승인 (Recommended)”**을 선택했다. Stage 3 관련 저장소 파일만 커밋하고 Stage 4 읽기 전용 재현·리뷰·최종 보고에 착수한다. 외부 서비스 plist/임시 백업·비밀은 커밋 대상이 아니며 push·merge·Issue 종료·최종 승인은 포함하지 않는다.
