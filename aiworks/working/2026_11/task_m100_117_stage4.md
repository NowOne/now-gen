# TypeDB 지식 기반 — Stage 4 최종 재현·리뷰 보고

작성일: 2026-11-17.
Issue: GitHub NowOne/now-msa #117 / m100 / `local/task117`.
상태: FINAL_APPROVED. Stage 4 완료·최종 결과 및 문서·증거 커밋 사용자 승인 확인.

## 1. 승인과 기준 커밋

작업지시자의 **“완료·커밋·Stage 4 승인 (Recommended)”**으로 Stage 3 완료·관련 커밋과 Stage 4 최종 재현·리뷰·보고가 승인되었다. Stage 3 관련20파일을 `5b1e74b20`에 커밋했다. 외부 plist·임시 백업·비밀·무관한 파일은 포함하지 않았다. 최종 승인·push·merge·Issue 종료는 별개다.

기준: [구현계획 v1 Stage 4](../../plans/2026_11/task_m100_117_impl.md), [변경계획 v2](../../plans/2026_11/task_m100_117_impl_v2.md), [Stage 3 최종 결과](task_m100_117_stage3.md#9-실제-24개-판단-최종-검증).

## 2. 검증 예산과 분담

- 실행 소스·TypeQL·픽스처·사례가 바뀌지 않아 오프라인52개·실제24개 판단의 유효 증거를 재사용한다. 전체 테스트/적재를 무조건 반복하지 않는다.
- 동일 구현 담당 세션: 최종 서버 버전·5DB canonical schema·B1/M1 차이 및 V01/V02/V06/V17~V20/MGT01~03의 focused read-only 재현을 한 번 수행하고 별도 JSON에 보존한다.
- 독립 Explorer: 실제 코드·사례·보존 JSON의 경계/범위/보안 hard defect 정적 검토. 테스트·네트워크·파일 변경 없음.
- 부모: 독립 결과와 현재 해시를 대조하고 보고서·허용 범위·비밀·Git 상태를 최종 확인한다. 결과보고서는 부모가 작성한다.

## 3. 독립 정적 리뷰 결과

검토 범위에서 구체적 hard defect 없음. actual/expected 분리, 동일 read 거래의 실제 사용자/L 전달, 기본 DB 쓰기 차단, queryOptions/응답 오류/비밀 처리, V17 한정 보존복구·과거 거래 출처를 검토했다.

대상: `validate.py` 평가/비교·복구/준비 증거 검사, `typedb_http.py` HTTP 경계, `test_validation.py` 전체 흐름 재생과 오류 처리, 실제 run·준비·실패 JSON의 identity/transaction/query 해시 및 raw↔trace 일관성.

이는 정적 검토이며 현재 DB·인프라·운영 보안 검증을 대신하지 않는다. 부모는 앞선 Stage 3에서 실제 JSON 전체24개·필수근거·현재 해시·HTTP349건200·read29거래close를 기계 대조했다.

## 4. 소스·자원·미실행

Stage 4에서는 실행 소스·DB 데이터·서버 설정을 변경하지 않는다. 읽기 전용 증거·단계/최종 보고·todo/진행 색인만 변경한다. 서버 조작·DB 삭제/초기화·재적재·설치·Gradle/GenTest는 수행하지 않는다.

사용 Skill은 부모의 `verification-planning`(기존 유효 증거 재사용과 최소 비중복 실제 확인), `hyper-waterfall`·`skill-router`(승인 경계)다. Graphify는 최종 Python 소스 갱신의 기존 결과를 재사용하며 문서만 추가하는 Stage 4에서 무조건 재구축하지 않는다.

최종 결과는 [최종 결과보고서](../../report/2026_11/task_m100_117_report.md)에 통합한다. focused 실제 재현과 최종 파일 검증 후 Stage 4 완료·최종 승인 및 문서/증거 커밋 허용을 요청한다. 통합·push·Issue 종료는 수행하지 않는다.

## 5. 실제 재현 증거와 부모 최종 대조

[Stage 4 독립 read-only JSON](../../draft/onto/typedb-validation/reports/stage4-parent-independent-readonly-20261117T040421394Z.json)을 부모가 읽고 실제/기대·해시·거래를 기계 대조했다. 도구는 JS fetch, 평가시점은 고정 UTC T, 실제 서버는 TypeDB CE3.14.2다.

- 5개 DB canonical schema 전문 동일(각7,703자·함수9개), SHA256=`110d71133d818510c9f2de497ece44e22c0d1d602c5d53aa793af8b76ad6b68d`.
- B1/M1 경계 등 핵심 상태15조회와 지정10사례의 계정→후보/금지/관리40조회, 합계 **55조회 실제/기대 일치**.
- focused V01/V02/V06/V17~V20/MGT01~03의 결과는 ALLOW5/DENY5, Stage 3 실제 결과와 일치한다.
- HTTP72건 모두200, read5거래 각각 close1회 성공, commit/쓰기/재시도0.
- 현재 소스8개 해시와 Stage 3 actual 증거 일치. V15/16/21 외부 주입은 기존 실제 증거를 재사용했다.
- 부모 검증 명령(Python 표준 라이브러리)의 종료 코드0: 전체55개 문서배열/10사례·query SHA/동일거래·current source8/reused2 SHA·schema5·HTTP72·close5·비밀 패턴 검사.
- 증거 파일 SHA256=`0da9bcce8842545f3f933ce8f51cc92f9a5725e83571bcf17beb90fcca05a7ad`.

실행 소스를 변경하지 않아 기존 오프라인52개·Python actual24개·Graphify 갱신 증거는 여전히 유효하다. 이번 Stage 4를 Python 하네스 전체 재실행이나 V18 실제 금지 등록/해제 실행으로 표현하지 않는다.

새 파일은 위 JSON·본 보고서·최종 결과보고서이며 todo를 갱신했다. Stage 4의 DB·서비스·source 변경은 없다. 최종 문서 링크·diff·Git 허용 범위 검사를 마친 뒤 최종 승인과 해당 문서/증거 커밋을 요청한다.

승인 결과: 작업지시자가 **“최종 승인·보고서 커밋 (Recommended)”**을 선택했다. 최종 파일 링크·Unicode·현재 소스8해시·diff 검사는 부모 실행 종료 코드0이다. 승인된4개 파일만 커밋하며 통합·push·Issue 종료는 수행하지 않는다.
