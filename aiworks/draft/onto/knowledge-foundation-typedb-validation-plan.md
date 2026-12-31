# Knowledge — Person + Affiliation TypeDB 검증 계획

갱신일: 2026-11-18
상태: #117/m100/local/task117 Batch Stage 2 재작업 기준의 검증 계약. 사용자 교체 스키마·3.15.0 최소 호환 조정을 반영한다. 이 문서 파트에서는 DB·함수 컴파일·사례 실행을 수행하지 않는다.

## 1. 목적과 승인 경계

[기반 설계](../../../docs/specs/knowledge/foundation.md), [Person 설계](../../../docs/specs/knowledge/person-affiliation.md), [Resource 설계](../../../docs/specs/knowledge/resource.md), [논리 명세](../../../docs/specs/knowledge/typeql.md), [독립 가상 모델](../../../docs/specs/knowledge/virtual-model.md)의 일치 여부를 후속 검증 대상으로 삼는다.

실행 SSOT는 [사용자 제공 schema.tql + TypeDB 3.15.0 최소 호환 조정](typedb-validation/person-affiliation/schema.tql)이다. 교체 지시·Batch 재개 승인은 [기반 설계 Q26](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/tech/knowledge-design-history-117.md#11-질문답변-이력)에 기록한다. 현재 실행·커밋 허용 범위와 실제 결과는 [수행 변경계획](../../plans/2026_11/task_m100_117_v2.md)·[구현 변경계획](../../plans/2026_11/task_m100_117_impl_v3.md) 및 작업지시자의 명시적 승인에 따른다. 이 문서 자체가 Batch 승인 원본이거나 실행 성공 증거는 아니다. 문서 담당은 legacy README·기존 계획·보고·상태파일을 수정하지 않고 링크로만 연결한다.

보안 계약 영향으로 HIGH이며 공식 맥락은 GitHub #117/m100/local/task117이다. [아키텍처](../../../docs/manual/architecture.md)·[소스 생성 규칙](../../../docs/manual/source-generation-workflow.md)을 따르며 DBML SSOT 예외·GenTest 실행을 임의 승인하지 않는다. Batch 승인 범위 밖 변경·새 설계 결정·외부 연동은 별도 승인 전 수행하지 않는다.

## 2. 검증 대상 계약

| 영역 | 현행 계약 | 입증할 한계 |
| --- | --- | --- |
| 주체 | base-entity/base-relation은 추상, Principal→Person/Organization, Organization→Company/Group | ANN9에 따라 principal/organization/resource/affiliation은 concrete. 논리 추상성은 정확 타입 인스턴스 각각 0개 확인 |
| 직원 조회 | WorkforceUser=유효 Employment를 가진 Person 조회 결과 | 별도 entity·subtype·HR 레코드 없음. 목록 포함은 권한 아님 |
| 외부 경계 | 검증된 Person 참조+행위+대상+T, 필요 시 Affiliation 연결검증 | Account·로그인·자격·계정 연결·resolve-account 없음. snapshot 인자 없음 |
| 식별 | HR OID 자동 변환·병합 금지, SYSTEM Person 금지 | 자연인 식별 원천·서비스 신뢰는 아직 미결 |
| 업무 관계 | 입사/재입사 별도 Employment, 종료 고용의 배정 혼합 금지 | 계약·자문 인정 종류와 복수 Affiliation 결합은 미결 |
| 그룹 | group-kind=DEPT/VR 중 1개, 같은 종류 Group 계층만 | 혼합 경로·Company 공통 루트 금지. Person 별도 복수 소속 허용 |
| 소속 | member→Person, 선택 affiliation→업무 관계, organization→Group, membership-kind=REP/GEN | 직원 READ에는 유효 Employment·Person 일치 검증. 별도 assignment 사본 없음 |
| 식별·시간 | 공통 부모의 oid @key·active·start-time 필수, end-time 선택·반개구간 | UTC 정규화 datetime. 운영 전역 유일성 보장 아님 |
| provenance | source-system/source-oid/source-version/sync-time 각각 선택 0..1 | 출처·버전 별도 보존, 완전성은 스키마 필수가 아니라 검증 대상. snapshot 미사용 |
| 원천 기간 | 대표 소속 무기간/일반 소속 기간 차이 보존 | 대표 기간을 임의 생성하지 않으며 실제 투영 계약 미결 |
| 정책 | access-policy(action=READ, 선택 access-effect=DENY) | 별도 policy-version 없음. oid와 source-version 구분 |
| 자원 | Document/Folder/ApplicationResource만 Resource | KnowledgeBlock·KnowledgeChunk 제외. 문서 정책 자동 확대 금지 |
| 책임·정책 대상 | resource-responsibility(Principal,Resource), policy-application(AccessPolicy,Resource) | 첫 문서 READ는 Document+DEPT 책임. Folder·ApplicationResource 자동 확대 없음 |
| 조직 옵션 | application.include-descendants=하위 책임그룹 허용, assignment.include-descendants=금지 주체 하위그룹 전파 | 각각 선택·기본 false 해석. Resource 계층 상속과 별개 |
| 계층 | 단일 부모·무순환·자기 참조/중복 금지 | 자원/조직 범위·형제 순서는 미모델링, oid 정렬. scope/order 기반 기대는 검증 불가 |
| 금지 | DENY 정책을 assignment(subject=Person)·application(resource=대상)으로 연결 | Person+Resource 범위. Affiliation 한정 불가·스키마 확장 필요 미결. 관리 지정 없음 |
| 결과 | 후보·금지·무결성 분리, 금지 우선 결합은 검증기 | 최종 ALLOW/DENY 함수 없음. DN1/MG1 적재 없이 차단. READ≠management≠audit |

명칭 매핑은 [기반 설계 §3.1](../../../docs/specs/knowledge/foundation.md#31-이전-명칭과-실행-계약-매핑)을 따른다. 예전 DEPARTMENT/VIRTUAL·document-responsibility·policy-version·source-id·observed-time·snapshot 표기는 대조·과거 이력일 뿐 실행 계약으로 사용하지 않는다.

## 3. 실행 전 설계 게이트

현재 스키마가 표현하는 가상 후보·계층 검증과 운영 설계 미결을 구분한다. 미결을 임의 기본값으로 채우지 않는다.

1. 자연인 식별 원천·매핑 책임·신뢰된 전달 주체와 잘못된 Person/Affiliation 입력 차단 방식.
2. Company/DEPT 대응·HR 대표·일반 소속의 상태·기간·철회 투영. 스키마 employer는 Organization을 허용하므로 직원 모델의 Company 상대를 검증한다.
3. 인정 Affiliation 종류·다중 관계 결합. Person+Resource 금지 구조로 Affiliation 한정 요청을 대체 확정하지 않는다. 업무관계 한정 금지는 스키마 확장 필요·미결, 관리 지정·기간·철회·지정 주체도 미결이다.
4. 선택 affiliation 역할이 없는 소속의 안전한 처리·동일 Person 근거 검증. 물리 역할은 현재 SSOT에 존재하며 assignment를 추가·이중 적재하지 않는다.
5. oid 운영 발급·유일성, 선택 provenance 완전성·sync-time/source-version 기반 사실 기준, UTC 정규화·열린 기간/미확인 구분. snapshot을 재도입하지 않는다.
6. 자원/조직 계층 범위·형제 순서 미모델링을 수락한 가상 검증과 운영 모델 확장 결정을 분리한다. hierarchy-scope는 무소유 선언이고 hierarchy-order는 현재 SSOT에 선언도 없다. oid 정렬만 확인한다. 가상 RH 타입 조합은 운영 허용 조합을 승인하지 않으며 운영 채택 전에 원천 계약을 별도로 확인한다. 이동·삭제·고아·수집 오류 정책은 미결이다.
7. 자원 계층과 권한 상속의 분리, 비공개 조상 표시·메뉴 중복 배치 요구의 별도 정책.
8. 운영 최신성·철회 한계, 감사 권한·개인정보 보존, 재귀·증거 크기 제한.

DN1/MG1은 권한 사실로 적재하지 않는다. 미결 차단·현행 Person+Resource deny-candidates 경로 검증과 완성된 운영 인가 통과는 다르다. 논리 추상성 4종의 정확 타입 인스턴스 0개·선택 provenance 완전성·소속 근거 검증도 별도 게이트로 둔다.

## 4. 후속 환경·격리 게이트

목표 제품 계약은 TypeDB 3.15.0이다. 과거 3.13.6/3.14.2 관측으로 현재 환경을 입증하지 않는다. 승인된 실행 담당이 서버·Console 버전·기존 test_db 상태·대상 소유권·스키마 해시·접속 설정을 실제 증거로 확인한다. 이 문서 파트는 네트워크·DB를 조회하지 않는다. 설치·업그레이드·다운로드는 별도 승인 대상이다.

현행 Batch 계획에 지정된 test_db만 승인된 상태 게이트를 거쳐 사용하며 새 DB·초기화·삭제를 임의 수행하지 않는다. 과거 legacy 아티팩트를 덮어쓰지 않는다. 기동/접속 성공은 실제 readiness·쿼리·commit 로그로 확인하며 고정 대기나 래퍼 종료 코드만으로 성공 처리하지 않는다. 스키마 문서가 존재한다는 사실도 컴파일 증거가 아니다.

실행 계약에는 자리표시자 없는 명령·허용 파일·DB·로그·환경 해시·예상 종료 코드·중단 조건을 명시한다. 자격 증명을 문서·명령행 로그·저장소에 남기지 않는다. 삭제·서버 종료·정리는 각각 별도 승인 대상이다.

## 5. 주장별 검증 설계

기준은 [가상 모델](../../../docs/specs/knowledge/virtual-model.md)의 49 oid(엔티티22·관계27)와 PA01~22/RH01~07 총29조건이다. PERSON-AFFILIATION-DRAFT는 데이터 묶음 이름일 뿐 snapshot 값이 아니다. 기존 U/Account 픽스처를 이름만 치환하지 않는다.

29조건의 실행 경로는 [person-affiliation/cases.json](typedb-validation/person-affiliation/cases.json)와 `validate.py cases`다. 변형이 있는 조건은 write 거래에서 변형을 적용하고 같은 거래에서 조회를 실행한 뒤 커밋하지 않아 기본 사실이 보존된다. 조건부·미결 차단 검사와 실제 후보/계층 검사를 구분해 기록하며 최종 인가 29건 통과로 집계하지 않는다. 실행 결과는 `reports/cases-*.json`에 남는다.

| 주장 | 사례·입력 | 필요한 실제 관찰 증거 |
| --- | --- | --- |
| PA 타입·식별 | P1~P4, CO1, E1~E5, AD1, PA07/19 | 저장된 타입·각 oid·원천 매핑, Person/Affiliation 연결, 잘못된 연결의 거부 |
| 조회와 인가 분리 | PA01/10/21 | 직원 목록·근거 Employment, 별도 READ/관리/감사 결과 |
| 고용 일관성 | PA02/03/06/09 | E와 M의 동일 witness, 재입사 배정 비승계, 경계 시간 결과 |
| 정책 경로 | PA01/04/05/15/16/17 | resource-responsibility/AP/access-policy·AP 옵션·실제 M/H 경로, 전체 조직/관계 상태 |
| 그룹 분리 | PA11~14/22 | 종류 혼합·가상 루트·순환·복수 부모·중복 거부와 별도 복수 소속 조회 |
| 미결·불완전 안전성 | PA08/18/19 | 범위/원천 미확인과 빈 결과 구분, 최종 허용 차단 |
| 금지 우선 | PA20 | 명시된 가상 Person+Resource DENY 정책·assignment/application·후보를 검증기에서 결합. Affiliation 한정은 차단, DN1 범위 확정 아님 |
| 자원 계층 | RH01~04 | 실제 parent/child·oid 정렬·기간·출처, 부모 최대1·무순환·이동 oid 유지. 범위/업무 순번 입증 불가 |
| 권한·표시 분리 | RH05~07 | 부모 접근으로 자식 허용하지 않음, 비공개 조상 비노출, 누락/중복 배치 별도 처리 |
| 논리 추상성 | principal/organization/resource/affiliation | 정확 타입 인스턴스 각각0. 하위 타입 포함 count와 구분 |
| provenance | 49 oid 및 PA18 | 선택 source-system/source-oid/source-version/sync-time을 직접 대조. 누락을 스키마 필수 제약 성공으로 대체하지 않음 |

RH01~07은 가상 모델의 사례명이다. 운영 타입 조합·표시 정책 미결과 현재 스키마 표현 한계를 별도 기록하고 기대값을 낮춰 성공 처리하지 않는다.

검산은 49 oid의 타입·역할·상태·기간·출처와 각 독립 변형 diff를 비교한다. 기본 데이터에는 policy-assignment·DN1/MG1이 없고 PA20의 명시적 가상 금지 변형과 구분한다. 구 모델 raw69·함수9·판단24를 새 모델 통과 기준으로 복사하지 않는다.

## 6. 함수와 검증기 책임

저장 함수 계약 27종과 무결성 조회 13종으로 나눈다. 저장 함수는 live-principals/live-relations/live-resources/active-affiliations/active-employments/active-advisories/workforce-users/active-memberships/active-employment-memberships/raw-organization-edges/organization-edges/organization-children/organization-reachable/active-group-edges/group-children/active-descendants/active-group-descendants/read-policies/read-policy-include-descendants/resource-responsibilities/read-candidates/deny-candidates/resource-edges/resource-children/resource-reachable/resource-descendants-of/resource-descendants이다. 무결성은 13종 조회로 확인한다. 입력·반환 책임은 [명세 §6](../../../docs/specs/knowledge/typeql.md#6-함수-논리-계약)을 따른다. 내부 재귀 보조 함수 수는 계약 수와 구분한다. snapshot·scope 인자, 중첩 evidence wrapper, 최종 ALLOW/DENY·관리·감사 함수는 없다. 무결성은 조회로 확인하고 논리 추상성 확인은 별도 게이트다.

DB는 관계 탐색·허용 후보·금지 후보·무결성 witness를 반환한다. 검증기는 금지 우선 결합, 미결 차단·optional provenance 완전성·실제 함수 결과·동일 read 거래의 edge 증거를 비교한다. DB 탐색을 재구현하거나 예상 oid만 출력해 성공 처리하지 않는다. candidate-evidence 중첩 함수를 재도입하지 않는다.

도달 가능성은 전체 증거 경로가 아니다. 실제 연결된 E/M/H/R/AP/정책과 기간·상태를 복원해야 하며 후보와 설명이 다르면 실패다. 외부 인증과 Knowledge read의 원자적 스냅샷·즉시 철회·운영 안전성을 주장하지 않는다.

실행 오류·빈 결과·미확인 원천·확인된 비활성을 분리한다. 쿼리 오류를 INDETERMINATE 예상 사례의 통과로 바꾸지 않는다. 미결 정책 차단 성공과 정책 완성 성공도 구분한다.

## 7. 단계와 승인

| 단계 | 허용될 후속 작업 | 완료 조건·다음 게이트 |
| --- | --- | --- |
| 1 | 승인된 환경·클라이언트·대상 DB 상태 게이트 | 실제 완료 증거는 공식 Stage 보고·커밋으로 확인. 문서로 소급 완료하지 않음 |
| 2 | 사용자 교체 SSOT·3.15 최소 호환 조정에 맞춰 함수·가상 데이터 재작업 | schema/write commit·저장 함수 23종·무결성 조회 13종·49 oid·논리 추상성·provenance 실제 확인. 이 문서 파트는 DB 미실행 |
| 3 | PA/RH 독립 사례·미결 차단·경로·권한 결합 검증 | 승인된 기대값과 실제 원시/정규화 결과 비교, 신규 실패0 후 승인 |
| 4 | 반복 재현·독립 검토·한계·최종 보고 | 환경/파일/픽스처 해시·명령·종료 코드·로그를 보존하고 최종 승인 |

이 표는 공식 Batch 계약을 대체하지 않는다. 사전 승인된 Stage 자동 진행은 검증 통과·Stage 커밋·허용 파일·무중단 조건을 모두 충족해야 한다. 설계 미결을 새로 해결해야 하는 경우·검증 실패·허용 범위 초과·사용자 변경 충돌 시 중단하고 재승인을 요청한다. 최종 승인·통합·Issue 종료는 별도다.

## 8. 증거·실패·복구 규약

- 사례마다 기본 데이터와 독립 변형을 준비한다. 원본·변형·결과 해시와 T·access-policy oid·source-version·sync-time을 기록한다. snapshot 인자를 만들지 않는다.
- 원시 응답·실제 쿼리/commit 상태·정규화 결과·기대값·비교 결과를 분리한다. 가상 데이터 선언을 실행 증거로 보고하지 않는다.
- 후보 성립, 최종 비허용, 미결 차단, 승인 후 최종 판단을 서로 다른 관찰 항목으로 남긴다.
- 일반 사용자 요약과 감사 상세를 분리하고 실제 개인정보·비밀을 넣지 않는다.
- 실패 시 해당 사례·쿼리·거래·오류를 보존한다. 기대값을 낮추거나 금지 평가를 생략해 통과시키지 않는다.
- 미커밋 거래 폐기와 커밋된 데이터 복구를 혼동하지 않는다. 재실행은 승인된 새 DB나 명시적 복구 계약만 사용한다.
- 로컬 가상 검증 통과는 실원장 매핑·대규모 성능·운영 동기화·인증·TOCTOU 방어의 입증이 아니다.

## 9. 과거 #117과 현행 계획의 분리

과거 계약·환경·실행 수량·결과는 [수행계획](../../plans/2026_11/task_m100_117.md), [당시 구현계획](../../plans/2026_11/task_m100_117_impl.md), [Stage 3 보고서](../../working/2026_11/task_m100_117_stage3.md), [Stage 4 보고서](../../working/2026_11/task_m100_117_stage4.md), [최종 보고서](../../report/2026_11/task_m100_117_report.md), [실행 아티팩트](typedb-validation/)로 보존한다.

raw69·9함수·24판단은 기존 U/Account 모델의 증거이며 새 모델 49 oid·29조건의 결과가 아니다. legacy README·기존 계획·보고·상태파일은 소급 수정하지 않는다. 이 문서 담당은 TypeDB·Console·함수 컴파일·DB·네트워크·커밋을 실행하지 않으며 문서 정합성·링크·펜스·공백·문자 검사를 별도로 보고한다.
