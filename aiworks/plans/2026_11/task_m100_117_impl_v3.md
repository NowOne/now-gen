---
provider: github
project: NowOne/now-msa
issue: 117
milestone: m100
version: v3
mode: BATCH
batch:
  approved_stages: [1, 2, 3, 4]
  max_commits: 5
  max_changed_files: 32
  stop_on_new_design_decision: true
risk: HIGH
status: IMPL_PLAN_APPROVED
---

# Knowledge Person 모델 — 구현 변경계획 v3

작성일: 2026-11-18. 기준: [수행 변경계획 v2](task_m100_117_v2.md). 과거 v1/v2 실행물은 보존한다.

승인 증거: 작업지시자는 본 계획·수행 변경계획 v2와 **Batch Stage 1~4·각 단계 허용 파일 커밋** 요청에 “승인”했다. 아래 승인 대기·Batch 선택 전 문구는 초안 이력이며 현재는 위 front matter 범위의 사전 일괄 승인으로 실행한다. 검증 실패·범위 초과·새 설계 결정 시 중단하고 최종 승인은 별도로 요청한다.

## 1. 승인할 실행 계약

### 1.1 스키마 교체 반영 기록 (2026-11-18, Stage 2 도중)

작업지시자가 `aiworks/draft/onto/typedb-validation/person-affiliation/schema.tql`을 직접 교체했다. 이 파일이 **실행 스키마 SSOT**가 되며, 이전에 이 세션이 작성한 스키마·함수·픽스처·쿼리는 그 구조에 맞춰 다시 작성한다.

새 스키마가 바꾸는 것: 공통 추상 부모 `base-entity`/`base-relation` 도입, 출처 속성의 `source-oid`·`sync-time` 전환과 optional화, `snapshot` 제거, 그룹 종류 값 `DEPT`/`VR`, 소속 구분 `REP`/`GEN`, `policy-version` → `access-policy`(+`access-effect`), `document-responsibility` → `resource-responsibility`(대상은 resource), `policy-assignment`(subject·policy) 추가, `include-descendants`를 policy-application/policy-assignment가 각각 보유.

TypeDB CE 3.15.0은 하위 타입의 `@abstract`를 거부한다(공식 오류 ANN9: `Annotation '@abstract' is not supported for sub`). 유형 계층·역할·속성은 그대로 두고 해당 4개 선언(`principal`·`organization`·`resource`·`affiliation`)의 `@abstract`만 제거했다. 논리적 추상성은 검증 계층이 해당 타입 인스턴스 0개를 확인해 보장한다. 이 조정은 되돌릴 수 있는 최소 변경이며, 원본 의도는 `schema.tql` 주석에 남겼다.

증거: 수정한 전체 스키마를 schema 거래에서 **커밋 없이 컴파일**해 HTTP 200을 확인했고, 종료 후 `GET /v1/databases/test_db/schema`가 다시 `define`(6바이트)임을 확인했다. 즉 컴파일 성공·롤백 확인이며 실제 스키마 반영이 아니다. 실제 반영은 Stage 2 적재 단계에서 수행한다.

새 스키마가 함의하는 결정(문서에 반영): 금지는 Person+resource 단정으로 표현되며 업무관계 단정 금지는 이 스키마로 표현되지 않는다(스키마 확장 필요, 미결). 출처 4종은 선택값이라 provenance 완전성은 검증 대상이다. `hierarchy-scope`·`hierarchy-order`는 소유자가 없어 계층 범위와 형제 순서를 모델링하지 않는다(정렬은 oid 기준). 범용 Resource 상속 실행은 아직 수행하지 않는다.

Stage 1 진단·재개 승인 보충: 초기 읽기 질의 HTTP400 중단 후 작업지시자가 읽기 진단·질의 수정·Stage 1 재개에 “승인”했다. 실제 3.15.0에서 `entity`는 isa 대상 식별자가 아닌 예약어이며, 타입이 전혀 없으면 인스턴스 isa 질의도 타입 추론이 실패한다. 따라서 빈 상태 게이트는 **스키마 응답이 define뿐 + entity/relation/attribute 타입 열거 count 각각0**으로 확인한다. 인스턴스가 가질 정의 타입이 없는 상태임을 확인하는 것이며, 이를 실제 인스턴스 count 질의0건 성공으로 보고하지 않는다. 타입 하나라도 존재하거나 스키마 내용이 다르면 여전히 적재 전 중단한다. 승인된 검산 수정일 뿐 비어 있지 않은 DB를 허용하는 기준 완화가 아니다.

주소 `http://localhost:8000`, 제품 TypeDB CE3.15.0, DB test_db, 새 가상 데이터 PERSON-AFFILIATION-DRAFT, 범위는 후보·계층·미결 차단이다. 비인증 버전 확인 외의 접속·DB 상태는 아직 미확인이다.

첫 읽기에서 DB가 없거나 비어 있지 않으면 즉시 중단한다. “모든 내용 삭제 됨”을 새로운 DELETE/DROP 권한으로 해석하지 않는다. 본 계획 승인 전에는 스키마·데이터·실행 소스를 수정하지 않는다.

## 2. 허용 파일

B = `aiworks/draft/onto/typedb-validation/person-affiliation/`

| 파일 | 책임 |
| --- | --- |
| B/schema.tql | Person/Organization/Group/Resource·업무/소속/계층·oid/기간/원천 속성 |
| B/functions.tql | 직원 목록·유효 업무 관계·소속·조직 경로·READ 후보·계층 무결성 논리 |
| B/fixture.tql | 문서상 가상 Person·Company·Employment·Group·Resource·정책 데이터 |
| B/queries.json | 반환 구조와 실제 입력의 조회 템플릿 |
| B/cases.json | PA/RH29조건·독립 변형·기대 근거·조건부/차단 분류 |
| B/typedb_http.py | 주소/버전/DB/거래 allowlist·인증·응답·오류·비밀 경계 |
| B/validate.py | inspect/prepare/run 분리·빈 DB 게이트·적재·비교·증거 |
| B/test_validation.py | 네트워크 없는 HTTP·거래·시간·미결·오류·해시 테스트 |
| B/README.md | 새 모델 실행법·승인 범위·과거 실행과의 구분 |
| B/.gitignore | 캐시·비밀·로컬 runtime 제외. 정제된 보고서는 보존 |
| B/reports/*.json | 비밀 제거한 실제 baseline/prepare/run/review 증거 |

관리 문서 허용 범위는 본 계획·수행 변경계획 v2, `aiworks/todos/2026_11/todo_20261118.md`, `.scratch/workflow/state/task_github_117.md`, 새 stage1~4_v2 보고서 및 최종 report_v2다. 현행 Knowledge 문서는 필요한 실행 상태·새 README 링크만 승인된 구현 범위 안에서 갱신하며 의미 변경이 필요하면 중단한다.

기존 typedb-validation 루트 실행 소스·그 보고서·통합 온톨로지·기존 승인 계획·기존 보고서·기존 미커밋 사용자 변경은 수정·스테이징하지 않는다.

## 3. 표현 결정 — 가상 검증 한정

- Principal은 추상, Person·Organization을 구분하고 Company·Group은 조직 개념으로 표현한다.
- Affiliation/Employment 및 organization-membership의 관계 참여·역할은 3.15.0에서 확인한다. membership은 Person·근거 Affiliation·Group을 논리적으로 직접 연결한다. 별도 assignment를 이중 적재하지 않는다.
- Resource의 Document/Folder/ApplicationResource와 resource-hierarchy는 독립적인 타입/관계다. 조직 Group의 같은 종류 제한과 자원 계층 범위를 혼동하지 않는다.
- oid는 각 객체·사실·정책 버전의 키다. 참조·상태·원천 버전·관측·정렬·계층 범위는 별도 속성이다.
- start-time/end-time은 UTC 정규화 datetime의 `[start-time,end-time)`이다. 실제 구문·응답 타입은 최소 컴파일/조회로 확인한다.
- 테스트용 자원 조합은 Folder→Document, ApplicationResource→ApplicationResource, ApplicationResource→Document로 한정한다. 운영 타입 조합 승인으로 표현하지 않는다.
- 금지·관리 범위·자연인 원천은 확정하지 않는다. DN/MG 등의 미결 요청은 권한 사실로 커밋하지 않고 검증기의 비허용 입력으로 분리한다.

## 4. HTTP·보안·거래

1. 정확한 scheme/host/port/DB를 allowlist로 제한한다. 프록시·redirect·자동 재시도·임의 주소/DB 전환을 차단한다.
2. 요청별 timeout, 응답 상태·구조·warning·절단·commit/close 오류를 검증한다. 원시 비밀·토큰·환경 변수 값·인증 본문은 반환하지 않는다.
3. 비인증 버전→안전 인증→DB 존재/스키마/개수의 읽기 기준선을 순서대로 확인한다.
4. inspect는 영속 데이터 변경 없이 상태만 확인한다. prepare는 빈 DB 및 승인된 소스 해시를 검사하고 schema/functions/fixture를 단계적으로 적재한다.
5. 부분 적재·거래 실패 시 증거를 보존하고 자동 재시도·삭제·복구하지 않는다. 재개에는 실제 기준선과 별도 승인이 필요하다.
6. 기본 데이터 적재 후 각 사례의 쓰기 변형은 독립 거래에서 검사하고 commit 없이 close하여 롤백한다. rollback을 커밋된 사실 삭제로 표현하지 않는다.
7. 후보·정책·시간·소속·계층 탐색은 DB가 수행한다. 검증기는 그래프 순회를 재구현해 실제 DB 결과로 위장하지 않는다.
8. 같은 거래의 후보 witness와 설명 경로를 대조한다. 미결 차단·외부 완전성 선언·실제 DB 근거를 분리한다.

## 5. 단계별 구현·증거

Stage 2의 코드·픽스처·쿼리는 위 스키마 교체를 반영해 새로 작성한다. 이전 초안의 `snapshot` 필터·`source-id`·`observed-time`·`document-responsibility`·`policy-version`·`hierarchy-order` 사용은 폐기한다.

Stage 3에서 순환 변형이 들어오면 재귀 도달 함수가 무한히 전개돼 실행이 멈춘다. 깊이 인자 방식도 각 단계에서 간선을 다시 전개해 계산량이 급증해 상한이 지켜지지 않았다. 최종적으로 도달은 **재귀 없이 1~3단계를 펼치는 구조**로 바꿨다. 각 단계는 바로 아래 한 단계만 확장하므로 순환이 있어도 반드시 종료한다. 이 구조는 검증 전용이며 운영 계층 깊이 규칙이 아니다.

저장 함수를 수정한 뒤에는 이미 적재된 함수를 교체해야 한다. 타입 정의는 바꾸지 않고 함수만 다시 정의하며, 교체 방법(재정의 지원 여부)을 먼저 확인하고 지원하지 않으면 승인 범위 밖의 DB 삭제·재생성 없이 중단해 재승인을 요청한다.

확인 결과(TypeDB CE 3.15.0 실측): `redefine`는 존재하는 함수만 대체하고 새 함수 생성에는 실패한다(FUN1). `undefine fun <name>;`는 지원된다. 상호 참조하는 함수들의 시그니처를 함께 바꿀 때는 기존 함수를 모두 `undefine` 한 뒤 새 `functions.tql` 전체를 `define`으로 한 번에 정의해야 컴파일 순서 문제가 없다. 이 교체는 타입·데이터를 건드리지 않으며 `validate.py apply-functions`가 승인된 절차로 수행한다.

### Stage 1 — 사전 확인·안전 경계

- 보호 파일 해시·현재 브랜치/미커밋 변경을 기록한다. 과거 #117 결과와 이번 test_db 상태를 분리한다.
- 안전한 인증 입력 수단을 확보하고 버전·DB 존재·빈 스키마/데이터를 읽기 확인한다.
- HTTP 클라이언트·inspect 및 오프라인 모의 응답 테스트를 구현한다.
- 검증: 오프라인 해당 테스트 종료0, 주소/버전/DB/비밀/오류 거부, 읽기 기준선. 실패 시 쓰기 금지.

### Stage 2 — 스키마·함수·기본 가상 데이터

- schema/functions/fixture/queries를 구현하고 3.15.0 문법·관계 참여·카디널리티·시간을 확인한다.
- 빈 DB 게이트 후 test_db에 새 정의·기본 사실을 적재한다.
- 최소 스키마 컴파일·원천별 oid 집합·역할·기간·Group 종류·자원 범위를 검산한다.
- 검증: 실제 commit/close 증거, 새 거래에서 영속 상태·함수·기본 후보 재조회. 실패 시 후속 중단.

### Stage 3 — PA/RH 인수 조건

- PA01~PA22·RH01~RH07의 독립 변형을 구현하고 기본 사실을 보존한다.
- PA07/08/18/19/20/21 등은 실제 후보 결과와 외부 입력 불확실성/범위 미결 차단을 구분한다.
- PA20은 최종 금지 범위를 새로 확정하는 테스트가 아니다. 승인된 범위가 없으면 최종 허용 차단 상태를 확인하고 한계를 기록한다.
- 계층 위반은 DB의 무결성 조회 결과로 검출하고 변형 거래는 영속 커밋하지 않는다. 역할 카디널리티만으로 무순환·부모 유일성이 보장된다고 주장하지 않는다.
- 검증: 각 사례 actual/expected·근거·T/S·query/transaction·종료를 기록, 신규 예상 밖 실패0. 조건부 검사를 완전한 최종 인가 통과로 집계하지 않는다.

### Stage 4 — 회귀·독립 검토·보고

- 오프라인 전체 테스트·실제 후보/계층 대표 읽기·기준선 해시·기존 보호 파일·비밀 패턴을 확인한다.
- 독립 검토 담당과 부모가 코드·기대값·실제 증거를 나눠 대조한다.
- 소스 변경 후 Graphify update를 실행하고 경고·실패·미커버리지를 기록한다.
- 새 단계 보고·최종 report_v2 및 todo 갱신 후 최종 승인 요청. 기존 계획/보고서의 실제 결과를 고치지 않는다.

## 6. Batch를 선택하는 경우의 계약 초안

이 절은 아직 사전 승인이 아니다. 작업지시자가 선택하면 두 계획의 front matter에 다음 내용을 반영한다.

```yaml
mode: BATCH
batch:
  approved_stages: [1, 2, 3, 4]
  max_commits: 5
  max_changed_files: 32
  stop_on_new_design_decision: true
```

Stage별 커밋에는 해당 승인 파일과 새 보고서만 포함한다. 기존 문서 정비·사용자 변경은 포함하지 않는다. 각 Stage 검증 종료0·신규 실패0·허용 파일 범위 일치·Stage 커밋/보고서가 있어야 다음 단계로 진행한다.

접속/인증/검증 실패, test_db 비어 있지 않음, 새 설계 결정·범위 초과·사용자 변경 충돌·부분 적재 발생 시 즉시 중단한다. 마지막 성공 Stage까지만 커밋하며 실패·부분 DB 상태는 지우지 않는다. 운영 DDL·서버 조작·외부 Issue 변경·push·merge·브랜치 삭제·최종 승인 우회는 금지한다.

## 7. 현재 요청하는 승인

수행 변경계획 v2·구현 변경계획 v3, test_db의 빈 상태 확인 후 스키마·함수·새 가상 데이터 적재, PA/RH 후보·계층·미결 차단 검증, 위 허용 파일을 승인받는다.

끝까지 단계별 재질문 없이 진행하려면 **Batch 모드 — Stage 1~4 사전 일괄 승인·해당 Stage 커밋 허용**을 명시적으로 선택해야 한다. 최종 결과·통합·Issue 종료 승인은 여전히 별도다.
