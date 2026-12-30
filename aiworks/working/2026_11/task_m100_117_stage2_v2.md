# Knowledge Person 모델 전환 — Stage 2 스키마·함수·가상 데이터 적재 보고

작성일: 2026-11-19

Issue: GitHub NowOne/now-msa #117 / m100 / `local/task117`

상태: Stage 2 완료. Batch 사전 일괄 승인(수행 v2·구현 v3 Stage 1~4) 범위의 Stage 커밋 후 Stage 3에 자동 진입한다.

## 1. 승인과 범위

작업지시자는 “모든 knowledge 문서를 지금 설계한 방향으로 모두 변경”에 이어 “Person + Affiliation 으로 적용해줘”, 스키마 파일 교체, 그리고 “지금 #117에 진행. 작업은 끝까지 진행”을 지시했다. 대상 서버는 `http://localhost:8000`, DB는 `test_db`, 데이터는 새 가상 데이터, 검증 범위는 **후보·계층·미결 차단**으로 확정했다.

사용자가 직접 작성한 실행 스키마(`aiworks/draft/onto/typedb-validation/person-affiliation/schema.tql`)가 SSOT다. 이전 세션이 작성한 구 구조 스키마·함수·픽스처·쿼리는 폐기하고 그 계약에 맞춰 다시 작성했다.

## 2. 스키마와 3.15.0 호환 조정

실측|TypeDB CE 3.15.0|결과|
|---|---|---|
| 하위 타입 `@abstract`|공식 오류 `ANN9`(`Annotation '@abstract' is not supported for sub`)|`principal`·`organization`·`resource`·`affiliation`의 `@abstract`만 제거. 논리 추상성은 검증 계층이 직접 인스턴스 0개를 확인해 보장|
| `let $x = $obj.attr`|구문 불가|속성값은 `has attr $var` + `let $x = $var`로 값 변환|
| `is` 비교|값·타입 범주 불일치(`REP28`)|`is`는 동일 타입끼리만 사용하고, 다른 타입 비교는 oid 값 비교로 대체|
| 동일 이름 변수 재사용|한 `define` 안에서 함수별 변수 충돌|함수마다 변수명을 분리|
| `let` 다중 출력|출력 개수 불일치(`REP2`)|출력 개수를 맞춰 호출|
| `links (parent:/child:)`|두 관계의同名 역할로 모호(`INF11`)|계층 조회는 객체 비교와 역할 지정 패턴으로 정리|

커밋 없이 컴파일만 반복해 확인했고, 마지막에 `define` → 함수 `define` → 픽스처 `insert` 순으로 실제 커밋했다.

## 3. 실제 실행 결과

| 항목 | 결과 |
|---|---|
| 오프라인 하네스 | `python -B -m unittest discover -s aiworks/draft/onto/typedb-validation/person-affiliation -p test_validation.py` → **32개 통과, 실패 0, 종료 코드 0** |
| 빈 상태 게이트 | schema `define`, entity/relation/attribute 타입 0 확인 후에만 적재 |
| 적재 | `validate.py prepare --approved-source-sha256 …` → **passed**. 스키마·함수·픽스처 3단계 각각 별도 거래로 commit/close |
| 영속 확인 | 새 read 거래에서 타입별 oid 16종 49개 일치(엔티티 22 + 관계 27) |
| 기준선 검증 | `validate.py baseline` → **passed**. 조회 53개(oid 목록 16, 논리 추상성 4, 종료 1, 직원 1, 업무 관계 3, 소속 4, 하위 그룹 2, READ 후보 6, 금지 후보 3, 무결성 13)가 기대값과 일치 |
| 기대 READ 후보 | P1/D1, P1/D2(하위 경로 H1), P1/D3, P2/D2, P2/D3, P3/D3 = 6건 |
| 금지 후보 | 0건. 금지 사실을 적재하지 않았으므로 최종 ALLOW/DENY 판정을 하지 않는다 |

증거 파일은 `aiworks/draft/onto/typedb-validation/person-affiliation/reports/`의 `prepare-*`, `baseline-*` JSON이다. 자격 정보·토큰·인증 본문은 저장하지 않았고 보고서에 비밀 반사 검사도 포함한다.

## 4. 문서 반영

현행 설계 10개 문서와 매뉴얼을 새 스키마 계약에 맞춰 정비했다. 반영 내용은 다음과 같다.

- 타입·관계: `base-entity`/`base-relation` 공통 속성, `principal`·`person`·`organization`(company·group)·`resource`(document·folder·application-resource)·`access-policy`, `affiliation`(employment·advisory-engagement)·`organization-membership`·`organization-hierarchy`·`resource-responsibility`·`resource-hierarchy`·`policy-assignment`·`policy-application`.
- 값 매핑: 그룹 종류 `DEPT`/`VR`, 소속 구분 `REP`/`GEN`, 출처 `source-system`·`source-oid`·`source-version`·`sync-time`(선택), `snapshot` 미사용, 키 `oid`, 기간 `start-time`/`end-time`.
- 금지 구조: `access-policy(access-effect DENY)`를 `policy-assignment`로 주체에 연결하고 `policy-application`으로 자원에 연결하는 **Person+resource 단정**이며, 업무관계 단정 금지는 이 스키마로 표현되지 않는다(스키마 확장 필요, 미결).
- 저장 함수 23종과 무결성 조회 13종의 역할 분리, 최종 ALLOW/DENY 함수 없음, `candidate-evidence` 중첩 없음.
- 계층 범위·형제 순서는 이 스키마에서 모델링하지 않으며 정렬 기준은 oid다.

## 5. 한계와 남은 미결

- 금지·관리 지정의 Person/업무관계 적용 범위, 기간·철회·지정 주체는 여전히 미결이다. 금지 사실은 적재하지 않았고 최종 ALLOW·관리 허용을 주장하지 않는다.
- 자연인 식별 원천·HR 매핑, Company/HR 그룹 대응, 다중 업무 관계 결합, oid 발급·유일성, 출처 완전성, 자원 계층의 종류 조합·삭제·고아·표시 정책은 미결이다.
- `PA01~PA22`·`RH01~RH07` 29조건은 아직 미실행이다. Stage 2는 기준선과 무결성 조회만 검증했다.
- 논리 추상성은 스키마가 아니라 검증 계층의 책임이다. 계층 범위와 형제 순서도 이 스키마에 없다.
- 운영 최신성·철회·동시성·성능·실원장 연동은 범위 밖이다.

## 6. 다음 단계

Stage 3에서 29개 PA/RH 조건을 독립 변형으로 실행한다. 변형은 커밋하지 않는 거래에서만 적용하고 기본 사실을 보존한다. 조건부·미결 차단 검사와 실제 후보/계층 검사를 구분해 기록하며, 최종 인가 29건 통과로 집계하지 않는다.

선택 Skill은 hyper-waterfall(승인·단계 게이트), verification-planning(증거 경로), domain-modeling(개념·관계 경계)다. 최종 승인·통합·Issue 종료는 여전히 별도다.
