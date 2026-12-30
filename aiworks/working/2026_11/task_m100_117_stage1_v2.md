# Knowledge Person 전환 — Stage 1 안전 경계·기준선 보고

작성일: 2026-11-18

Issue: GitHub NowOne/now-msa #117 / m100 / local/task117

상태: Stage 1 검증 완료. 초기 중단·사용자 재개 승인 이력은 보존한다. Batch 사전 일괄 승인 범위의 Stage 커밋 후 Stage 2에 진입한다.

현재 결과: 수정된 빈 스키마 게이트 확인·안전 HTTP/inspect 5개 파일 구현·부모 오프라인18개 테스트 종료0. 아래 §2~§4의 중단·미작성·미실행 문구는 최초 중단 당시 기록이며, 후속 상태는 §5를 따른다.

## 1. 승인과 실행 범위

작업지시자는 [수행 변경계획 v2](../../plans/2026_11/task_m100_117_v2.md)·[구현 변경계획 v3](../../plans/2026_11/task_m100_117_impl_v3.md), Batch Stage 1~4와 단계별 허용 파일 커밋을 승인했다. 접속·검증 실패 시 중단하는 조건도 유지한다.

이번 실행은 localhost:8000 / TypeDB CE3.15.0 / test_db의 비인증 버전·인증·DB 목록·스키마 및 읽기 데이터 검산 시도까지다. 서버·DB 삭제·초기화·설정 변경은 하지 않았다.

## 2. 실제 확인

| 항목 | 관찰 결과 |
| --- | --- |
| 서버 버전 | TypeDB CE3.15.0 |
| 인증 | 성공. 자격 정보·토큰은 증거에 보존하지 않음 |
| 대상 DB | test_db 존재 |
| 스키마 | GET schema 응답은 `define` |
| 데이터 개수 | 첫 entity 루트 count 질의가 HTTP400. 실제 개수·빈 데이터 여부 미확인 |
| 남은 count | relation·attribute 검산은 실행하지 않음 |
| 거래 | read 거래 close 성공. write/schema 거래·commit 없음 |

실패 질의는 `match $x isa entity; reduce $count = count; fetch {"count": $count};`다. 응답 오류 원문을 보존하지 않았으며 정확한 원인은 미확정이다. 스키마가 비어 보인다는 사실만으로 데이터0개를 확인했다고 주장하지 않는다.

[비밀 제거 사전 확인 증거](../../draft/onto/typedb-validation/person-affiliation/reports/stage1-preflight-blocked-20261118.json)는 출력된 관찰을 정리한 것이며 원시 HTTP 응답 전체 기록이나 실행기 생성 보고서는 아니다.

## 3. 소스·검증·보존 상태

- Stage 1 클라이언트 담당은 공식/실제 3.15 응답·count 계약 확인을 요청한 뒤 **파일 변경 없이 중단**했다.
- 신규 schema/functions/fixture/클라이언트/검증기·테스트 코드는 아직 작성하지 않았다.
- 오프라인 테스트·TypeQL 컴파일·실제 적재·PA/RH 사례 검증·Graphify update는 미실행이다.
- 기존 legacy 실행물·기존 사용자 변경·서버/DB는 변경하지 않았다.
- 새 계획·상태·보고서·정제된 사전 확인 관찰만 기록했다. 미완료 Stage 1은 커밋하지 않는다.

## 4. Skill·위험·다음 조건

hyper-waterfall·skill-router로 승인/위험을, verification-planning으로 실제 빈 DB 확인 경로를, Context7 공식 문서로 HTTP 경로를 확인했다. 추정한 질의가 실제 빈 스키마 환경에서 거부되어 검산 경로가 미완성이다.

현재 위험은 데이터 검산 미완료다. 실패를 무시하거나 기대값을 낮춰 쓰기를 진행하지 않는다. **진단용 읽기 요청·안전한 오류 코드 확인·3.15 질의 수정 및 Stage 1 재개 승인을 요청한다.** 적재는 새 검산이 통과한 뒤에만 가능하다.

## 5. 사용자 재개 승인 후 결과

직전 진단·질의 수정·Stage 1 재개 요청에 작업지시자가 “승인”했다. 오류 REP27은 예약어 entity를 isa 식별자로 사용한 문제였고, 동적 타입 인스턴스 질의도 정의 타입이 없는 상태에서 INF11로 거부됐다.

공식 타입 열거 문법과 실제3.15 관찰에 따라 schema=define 및 entity/relation/attribute 타입 count 각각0으로 빈 스키마 게이트를 확인했다. 인스턴스 부재는 가질 정의 타입이 없다는 사실로 추론하며, 직접 인스턴스 count 성공으로 보고하지 않는다. [수정 진단 증거](../../draft/onto/typedb-validation/person-affiliation/reports/stage1-diagnostic-resumed-20261118.json)를 보존한다.

새 클라이언트·inspect·오프라인 테스트·README·ignore 5파일을 구현했다. 부모는 소스를 직접 검토하고 표준 unittest를 실행해 **18개 통과·실패0·종료 코드0**을 확인했다([오프라인 결과](../../draft/onto/typedb-validation/person-affiliation/reports/stage1-offline-20261118.json)). 주소/버전/DB·인증 형식·비밀 반사·redirect/proxy·읽기/쓰기·오류·close 경계를 검사한다.

실제 빈 스키마 확인은 부모의 메모리 인증 HTTP 요청이고 오프라인18개는 새 Python 코드의 모의 응답 검사다. 이를 새 Python 클라이언트의 실제 인증·적재 성공으로 합쳐 주장하지 않는다. 실제 Python 명령은 아직 inspect의 안전 입력 실행 전이며 새 스키마 적재는 Stage 2다.

선택된 Stage 1 검증과 보호 범위를 통과했으므로 Batch 사전 승인(수행 v2·구현 v3 Stage 1~4)에 따라 해당 허용 파일만 커밋한다. 새 단계 승인 추정이 아니라 명시된 사전 일괄 승인에 따른 진행이다. 서버·DB 변경은 여전히0이며 추가 신규 미결은 없다.
