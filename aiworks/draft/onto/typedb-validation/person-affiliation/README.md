# Person/Affiliation 독립 검증 — Stage 1~2

#117 / m100 / local/task117. 수행계획 v2·구현계획 v3의 승인 범위 중
Stage 2 재작업의 **정적 작성**이다. 기존 상위 경로의 실행물은 수정하거나 재사용하지 않는다.
이 작업에서는 실제 DB에 접속하지 않았다. 함수 컴파일·적재·기준선 실측은 부모가 수행한다.

## 실행

이 디렉터리에서 `python -m unittest -v test_validation`은 네트워크 없는 모의 검사다.
`python validate.py inspect`는 **실제 서버에 읽기 요청**을 한다.
주소는 정확히 `http://localhost:8000`, DB는 `test_db`, 제품은 TypeDB CE 3.15.0만 허용한다.
DB 생성·삭제·자동 복구·주소 전환은 없다.

자격은 실행 프로세스의 `TYPEDB_USERNAME`/`TYPEDB_PASSWORD`, 비표시 터미널 입력,
또는 `connect(username, password)`의 메모리 주입만 허용한다.
명령행·파일로 비밀을 전달하지 않는다. 안전 입력 불가 시
`SECURE_INPUT_UNAVAILABLE`로 중단한다. 프록시·redirect·자동 재시도를 사용하지 않는다.
HTTP 오류·인증 본문·토큰은 출력/보고하지 않는다.

## inspect의 의미

버전 → 인증 → DB 존재 → 빈 스키마 → entity/relation/attribute **타입 개수**를 확인한다.
공백·`#` 주석만 있는 스키마 또는 `define`만 있는 스키마를 허용한다.
추가 정의·함수·타입·데이터가 확인되면 실패하며 쓰지 않는다.
타입 개수 질의는 `match entity $type; reduce $count = count; fetch {"count": $count};`
형태다(다른 두 종류도 동일).

3.15 실제 부모 진단에서 이 질의·응답과 빈 스키마 `define`을 확인했다.
빈 스키마에서 인스턴스 질의는 컴파일되지 않았으므로 **인스턴스 개수를 실제 조회해
0으로 확인했다고 주장하지 않는다**. 보고서 `instanceCounts`는 null이고,
부재 근거는 빈 스키마·정의 타입 전무에 따른 추론으로 명시한다.

정제 보고서는 `reports/inspect-*.json`에 소스/스키마 해시, 고정 버전, 타입 개수,
HTTP 상태와 거래 close 결과만 보존한다. 원문 스키마·질의 결과·외부 오류는 저장하지 않는다.
실패/절단/경고/close 오류는 통과가 아니다. read 거래는 commit하지 않는다.
클라이언트의 별도 승인 쓰기 모드는 prepare만 사용하며 inspect는 쓰기를 하지 않는다.

## 실행 스키마 SSOT와 의미 매핑

- `schema.tql`은 사용자가 교체한 실행 스키마 SSOT다. 이 재작업에서는 수정하지 않는다.
  base-entity/base-relation이 공통 속성을 소유한다. Person·Organization(Company/Group)은
  Principal의 하위 타입이고 Document/Folder/ApplicationResource는 Resource의 하위 타입이다.
  access-policy가 READ action과 선택적인 DENY access-effect를 소유한다.
  oid는 key이며 다른 속성을 식별 키로 사용하지 않는다. 운영 전역 유일성은 별도 문제다.
- principal/organization/resource/affiliation은 논리 추상 타입이다. 부모가 반영한
  3.15 호환 변경으로 하위 타입의 `@abstract`가 없으므로 스키마만으로 추상성을 강제하지 않는다.
  `logical-abstraction`을 각 직접 타입에 적용해 **직접 인스턴스 0**을 확인해야 한다.
  base-entity/base-relation은 스키마에서도 abstract다.
- `functions.tql`: 유효성·소속·정책·READ 후보 및 계층 무결성 witness.
  객체 helper는 명시 시그니처대로 객체를, 값 함수는 oid 등 string/boolean 값을 반환한다.
  유한 객체 튜플 재귀로 도달성을 계산하고 경로 문자열·중첩 candidate-evidence wrapper는 없다.
- `fixture.tql`: 가상 엔티티 22개·관계 27개, 총 oid 49개.
  실제 HR 매핑이 아니다. 정책은 PV1/PV2, 적용 AP1~AP4이며 policy-assignment는 **0개**다.
- `queries.json`: 정확한 템플릿과 독립 정적 기대값. 아직 실제 응답으로 입증한 값이 아니다.
  동적 타입 조회는 `$x isa! $type`로 직접 타입만 조회하여 상속에 따른 중복을 피한다.
  타입별 inventory도 `isa!`를 사용한다.

| 문서상 의미/기존 이름 | 실행 스키마 |
| --- | --- |
| DEPARTMENT / VIRTUAL | group-kind DEPT / VR |
| 대표 / 일반 | membership-kind REP / GEN |
| document-responsibility | resource-responsibility(responsible, resource) |
| policy-version | access-policy |
| source-id / observed-time | source-oid / sync-time |
| READ 정책의 자원 적용 | policy-application(policy, resource), include-descendants 소유 |
| 명시적 금지의 주체 지정 | policy-assignment(subject, policy), include-descendants 소유 |

## 후보·증거 및 한계

T는 `2026-11-18T00:00:00` UTC이며 timezone 없는 datetime 리터럴을 사용한다.
snapshot은 스키마·함수 인자에 없다. 기간은 `[start-time,end-time)`이며 열린 종료는
이 가상 입력에서 의도한 선언이다. 종료 속성은 E3 하나뿐이다.

1. 하나의 read 거래를 열어 논리 추상성·provenance·조직/자원/소속 무결성을 확인한다.
2. 같은 거래에서 `read-candidates`와 `deny-candidates`를 조회한다.
3. 같은 거래에서 관련 membership/affiliation/policy/responsibility와
   `organization-path-edges`를 조회하여 후보 구성요소 oid와 경로 witness를 대조한다.
4. 오류·불완전한 필수 근거·무결성 위반을 비허용으로 다루며 금지 우선 결합은 검증기 계층의 책임이다.
   최종 ALLOW/DENY 함수는 없고 Stage 3 run도 아직 없다.

경로 edge 집합은 정상 단일 부모 트리를
전제로 하며 도달성만으로 경로 설명 완료라고 하지 않는다.
inactive O4를 지나는 O5 경로는 배제한다. organization-edges는 같은 group-kind만 반환하며
mixed-kind 검출은 별도 raw edge helper로 누락 없이 검사한다.
active-memberships는 유효한 Affiliation 근거가 있는 소속만 포함한다. 근거가 없으면 READ
근거로 쓰지 않고, 있으면 그 관계의 활성·기간과 Person 일치를 확인한다. E3 종료 후 M4는
제외하고 재입사 E4의 M6만 유효하다. affiliation의 Person이 member와 다르면
membership-integrity가 검출하고 후보에서 제외한다. AD1은 직원 목록에 포함되지 않으며
이 기본 픽스처에 자문 근거 membership은 없다.
READ는 DEPT 책임 그룹과 DEPT 소속만 사용한다. application.include-descendants가 true일 때만
책임 그룹의 유효한 하위 그룹 소속을 허용한다. VR 소속으로 DEPT READ를 만들지 않는다.
자원 타입 조합은 가상 Folder→Document, ApplicationResource→ApplicationResource,
ApplicationResource→Document만 검사하며 운영 정책을 확정하지 않는다.

금지 후보는 **같은 DENY access-policy**에 대한 policy-assignment와
policy-application을 함께 요구하여 Person+resource로 범위를 한정한다.
주체가 Person이면 그 사람, Group이면 직접 구성원에게 적용하고,
assignment.include-descendants=true이면 활성 하위 그룹 구성원까지 후보를 전파한다.
자원 계층을 통한 권한 전파는 구현하지 않는다.
Affiliation은 subject가 될 수 없으므로 **업무관계 단정 금지는 표현 불가·미결**이다.
금지 사실 적재와 최종 금지 적용 범위는 승인 전이므로 baseline deny 후보 0을
“deny 우선 검증 통과”로 세지 않는다. PA20은 최종 ALLOW를 하지 않는 조건부 기준이다.

source-system/source-oid/source-version/sync-time은 선택값이며 기본 49개 사실에 모두 미기재다.
provenance fetch는 선택 속성을 하위 조회 배열로 반환해 누락을 빈 배열로 드러낸다.
출처 미기재는 완전성 통과가 아니며 source-version 필터로 미기재 사실을 숨기지 않는다.
hierarchy-scope는 선언만 있고 소유자가 없으며 hierarchy-order도 모델링하지 않았다.
따라서 scope·형제 순서를 발명하지 않고 표시는 oid 기준으로 정렬한다.

## prepare 실행 경계

`python validate.py prepare --approved-source-sha256 <검토·승인된 묶음 해시>`는
**쓰기 명령**이다. 소스 해시는 `source_digest(source_hashes())`로 계산하되
계산 자체를 승인으로 간주하지 않는다. 자격은 inspect와 같은 안전 입력만 허용한다.
승인 해시 일치·현재 빈 DB 게이트를 거친 뒤 schema/functions/fixture를 각각
독립 거래로 query→commit→close한다. 순서는
`schema.tql` define(schema) → `functions.tql` define(schema) → `fixture.tql` insert(write)다.
게이트 실패 시 아무것도 적재하지 않는다. 새 read 거래에서 타입별 oid 집합을 대조한다.
정제 보고서는 전체 소스 해시·순서·단계별 SHA256·거래 ID·query 응답 분류/개수·
commit HTTP200/빈 본문·commit/close 결과를 기록한다. 외부 응답 값·원문 오류는 저장하지 않는다.
부분 실패는 실패 보고서에 남기고 재시도·삭제·복구하지 않는다.
oid 검산 성공은 정책·시간·계층의 모든 인수 조건 통과가 아니며 부모가 별도 검증한다.

## apply-functions 실행 경계

`python validate.py apply-functions`는 **저장 함수만 교체**한다. 타입 정의와 데이터는
건드리지 않는다. 절차는 현재 DB 스키마 본문에서 저장된 함수 이름을 읽어 그 함수들만
`undefine` 한 뒤, 새 `functions.tql` 전체를 `define`으로 한 번에 정의하고 커밋한다.
상호 참조하는 함수들의 시그니처가 함께 바뀌면 한꺼번에 교체해야 하므로 이 순서를 지킨다.

- `redefine`는 이미 존재하는 함수만 대체하며 새 함수 생성에는 쓰지 않는다.
- `undefine`/`redefine`는 이 승인된 교체 절차에서만 허용한다. 타입 삭제(undefine entity/relation)는
  허용하지 않는다.
- 실패 시 커밋하지 않고 거래를 종료해 기존 정의를 유지한다. 부분 교체가 남지 않는다.
- 정제 보고서는 `reports/apply-functions-*.json`에 교체된 함수 목록과 함께 남는다.

## baseline 실행 경계

`python validate.py baseline`은 **읽기 전용**으로 `queries.json`의 기준선 기대값과
실제 조회를 집합 비교한다. 비교는 oid 순 정렬 집합 비교이며 datetime 소수점 표기만
정규화한다. 무결성 13종 조회도 함께 확인한다. 쓰기는 하지 않으며 보고서는
`reports/baseline-*.json`에 남는다.

계층 도달은 재귀가 아니라 1~3단계 전개로 계산한다. 순환 변형에서도 반드시 종료한다.

변형 문장은 `match`로 기존 대상을 찾은 뒤 `insert`하거나 `match ...; delete $x;` 형태로 작성한다. 같은 쿼리 안에서 여러 `insert`를 이어 쓸 수 있다.

## cases 실행 경계 (Stage 3)

`python validate.py cases`는 `cases.json`의 PA01~PA22·RH01~RH07 29조건을 실행한다.

- 변형이 있는 조건은 **write 거래**에서 변형을 적용하고 **같은 거래**에서 조회를 실행한 뒤
  **커밋하지 않는다**. 기본 49개 사실은 보존된다.
- 변형 문장은 자기 완결적이며 기존 oid를 다시 삽입하지 않는다. 필요하면 match로
  기존 대상을 찾아 참조한다.
- 기대값은 집합 비교하며, 실제값이 다르면 `actual`을 함께 남긴다.
- `expectVariantError` 조건은 스키마가 거부하는 것을 확인하고 거부 코드를 기록한다.
- `conditional` 조건은 미결 범위 때문에 최종 인가 판정을 하지 않는다. deny 우선 결합은
  검증기 규칙이며 모델에 최종 ALLOW/DENY 함수가 없다.
- 오류를 기대된 비허용으로 바꾸지 않는다. 실패는 `failures`에 `조건:검사` 형태로 남는다.

queryType 허용값은 read/write/schema이며 **거래 종류가 아닌 문장 종류**와 일치해야 한다.
match/fetch는 read, insert/update/delete/put은 write, define/undefine/redefine은 schema다.
read 거래는 변경 문장을, write 거래는 스키마 문장을 거부한다.
이 경계의 schema 거래는 define 적재만 허용하고 undefine/redefine도 거부한다.
write 거래 안 match는 허용하고 read 응답을 기대한다. read 거래는 승인 모드여도 commit 금지다.
부모가 3.15.0 read 거래 match→read를 실측했다. write/schema 문장의 실제 응답 분류는
아직 미확인이고 기대값과 다르면 실패한다. 3.14 legacy 가정으로 통과시키지 않는다.

실제 3.15 함수 컴파일·적재·기준선 검증은 부모의 메모리 인증 실행 증거로 확인했고
`reports/prepare-*.json`, `reports/baseline-*.json`, `reports/cases-*.json`에 남긴다.
Python 모의 실행과 실제 HTTP 증거를 구별한다.
