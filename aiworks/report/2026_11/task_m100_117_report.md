# TypeDB 관계 중심 지식 기반 — 최종 결과보고

작성일: 2026-11-17.
상태: **FINAL_APPROVED**. Stage 4 완료·최종 결과 및 문서·증거 커밋을 사용자 승인받았다. 통합·Issue 종료 전.

## 1. 작업·승인·커밋

- GitHub [NowOne/now-msa #117](https://github.com/NowOne/now-msa/issues/117), V1.0.0=m100, `local/task117`.
- 기준: [수행계획](../../plans/2026_11/task_m100_117.md), [구현계획 v1](../../plans/2026_11/task_m100_117_impl.md), [환경 변경 v2](../../plans/2026_11/task_m100_117_impl_v2.md).
- HIGH / Full / Interactive. 사용자 명시 승인으로 Stage 1~3을 실행했고, “완료·커밋·Stage 4 승인 (Recommended)”으로 Stage 3 완료·관련 커밋 및 Stage 4 재현·리뷰·보고에 착수했다. 최종 승인은 별개다.
- Stage 1: `3654b89688f97b12fe133164c13dc0e9ca411416`.
- Stage 2 산출물: `67bc66c698a3e1fd29a84cee17e808df1377c279`.
- Stage 3: `5b1e74b20` — Python 실행기·24개 판단·부분 적재 보존 복구 및 승인/실패 증거20개 파일 커밋.

## 2. 달성 결과

| 검증 | 실제 결과 | 의미·한계 |
| --- | --- | --- |
| Stage 2 원시 조회 | 69개 검사·독립9조회 통과 | 과거 Windows3.13.6 환경의 증거 |
| macOS 이관 기준선 | 실제39조회·함수9개, 부모 독립ID12종 일치 | 새 TypeDB CE3.14.2의 `test_db` |
| 오프라인 하네스 | 최종52 tests / OK / 종료 코드0 | 실제형 HTTP 재생·오류·부분복구·전체 흐름 검사 |
| 실제 최종 판단 | **24/24 기대·필수근거 일치** | 허용7·거부14·판정불가3, 관리3사례 포함 |
| 실제 run 거래 | HTTP349건200·read29개 정상close·commit0 | 기준선5거래+사례24거래 |
| Stage 4 독립 재현 | **55조회·focused10사례 일치**, HTTP72건200·read5close | 5DB canonical schema·핵심 변형 데이터 및 대표 후보/금지/관리 |
| 최종 리뷰 | 검토 범위의 구체적 hard defect 없음 | 코드·보존 JSON 정적 검토, 운영 인가 감사 아님 |

실제 Python 명령은 사용자가 터미널의 보안 입력으로 실행했다. 부모는 결과 JSON의 actual/expected·사유·필수근거·부재조건·전체24개 고유성·현재 소스 해시·준비 증거 해시·TypeQL 해시·동일 거래 연결·HTTP/close와 비밀 패턴을 기계 대조했다(종료 코드0). 사용자 터미널의 숫자 종료 코드를 직접 수집하지 못한 점은 PASS 출력/보고서 증거와 구분한다.

Stage 4는 별도 JS fetch의 실제 read-only 재현이다. 부모는 해당 JSON의 전체55개 actual/expected·focused10개·현재 소스8해시·재사용 증거2해시·쿼리 해시·schema5개·HTTP72개·거래5개close·비밀 패턴을 대조했다(종료 코드0). 이를 Python 전체52개/24개 하네스 재실행으로 표현하지 않으며, 소스가 동일한 기존 증거를 재사용했다.

## 3. 구현·영향 범위

실행 폴더: `aiworks/draft/onto/typedb-validation/`.

- 기존 스키마·S1 가상 데이터·TypeQL 함수9개와 확정된 조회 템플릿을 유지했다.
- `typedb_http.py`: 정확한 loopback/DB/거래 allowlist, 기본 DB 쓰기 금지, 인증·응답·commit/close·오류·비밀 경계.
- `validate.py`: 원본 준비와 이번 장애의 한정 보존 복구, 동일 read 거래의 실제 계정→사용자→후보/금지/관리 조회, 평가·비교·증거.
- `cases.json`: V01~V21·MGT01~03. expected는 actual 계산에 전달하지 않는다.
- `test_validation.py`: Python 표준 unittest, 외부 의존성/설치 없음.
- `README.md`, 로컬 ignore 및 단계별 JSON·계획·보고서를 갱신했다.

업무 Java·DBML·GraphQL·공통 모듈·운영 인가·원장·실데이터는 변경하지 않았다. 자연인 자동 연결·새로운 업무 정책·서비스/UI도 추가하지 않았다.

## 4. 판단·증거 경계

- 정책·기간·소속·조직 경로는 TypeDB가 계산한다. Python은 그래프를 순회하지 않고 실제 사용자 식별·완전성/금지우선·후보 결과를 결합한다.
- V02는 L1/U1·AP2/P-DESC-v1/R2/M1·H1의 한 후보 경로로 허용된다.
- V06은 실제 허용 후보가 있어도 B1이 우선하여 거부된다.
- 관리 지정 G1은 해당 문서 READ 금지 관리만 의미하며 READ를 허용하지 않는다.
- V17~V20은 독립 DB `kf_117_v17_r01`~`kf_117_v20_r01`에서 각각 ALLOW/DENY/DENY/ALLOW다. 기본 `test_db`를 순차 변경하지 않는다.
- V15·V16·V21은 외부 불완전성/모호성 주입으로 INDETERMINATE다. 원시 DB 행은 보존하며 순수 엔진 단독 검증으로 주장하지 않는다.
- V18은 금지 해제 후의 결과 상태만 검증한다. 실제 금지 등록·해제 API·동시성·감사 절차를 실행한 것이 아니다.

## 5. 실패·복구와 현재 자원

실패 증거는 삭제하지 않았다.

1. 과거 중첩 함수 지연은 사용자 승인으로 같은 read 거래의 두 단계 조회로 정리했다. TypeDB 내부 결함의 인과관계를 확정한 것은 아니다.
2. 새 Python 실행기가 정상 `query:null` 및 쓰기 구조 응답을 거부한 문제를 실제형 회귀로 확인했다. 공식3.14.2 요청의 `queryOptions.includeQueryStructure=false`로 불필요한 구조를 끄고 엄격한 응답 검사를 유지했다.
3. 부분 V17 준비는 schema/함수 commit·fixture 미commit/close 상태였다. 사용자 승인 후 정확한 실패 해시·거래·원본·canonical schema 일치·데이터0개를 검사하여 fixture만 적재하고 나머지3DB를 신규 준비했다.
4. 서버가 파일 한도256 때문에 RocksDB를 열지 못하고 반복 종료했다. 사용자 별도 승인으로 **TypeDB LaunchAgent만** soft/hard NumberOfFiles=8192로 수정·재로딩했다. 기존 DB·config·전역 한도는 유지했다.

외부 파일: `/Users/nowone/Library/LaunchAgents/sh.brew.typedb.plist`. 백업·정확한 명령·해시는 [Stage 3 보고서 §8](../../working/2026_11/task_m100_117_stage3.md#8-homebrew-파일-한도-장애-복구)에 기록했다. 외부 plist/임시 백업/비밀은 Git에 포함하지 않았다. Homebrew가 plist를 재생성하면 한도가 사라질 수 있으므로 재발 시 먼저 확인해야 한다.

현재 기본 DB와 독립 변형4개, 기존 Windows 자원은 삭제·초기화하지 않는다. 정상 종료·정리·DB 삭제·재적재는 별도 승인 대상이다.

## 6. 검증·Skill·미실행

- 실행한 Skill: `hyper-waterfall`·`skill-router`(승인/분류), `verification-planning`(증거 경로), `diagnosing-bugs`·`step-back`(실응답 및 접속 실패 분리/설계 정리), `graphify`(관계 탐색·갱신), `git`·`shell`(안전한 실행/승인 커밋).
- Graphify 최종 소스 갱신: 47,674 nodes / 115,785 edges / 3,696 communities, graph.json·graph.html·GRAPH_REPORT.md 갱신. 미분류522·SQL parser 부재37·구문 오류225·무기호347파일 및 문서 의미 미갱신 경고가 있었다. 종료 코드 수치는 알림에 표시되지 않았다. 의존성을 설치하지 않았고 실제 DB 검증을 그래프로 대체하지 않았다.
- `git diff --check` 통과. 원본 TypeQL·조회 템플릿 해시는 유지했다.
- Gradle·GenTest 미실행: 업무 Java 변경이 없고 소스 생성 부작용을 피한다.
- 운영 최신성(Q13), 관리자 지정 주체(Q16), 실원장 연동·순환 그래프·대규모 성능·동시 철회·운영 보안은 범위 밖이다.

주요 증거:

- [환경 이관 기준선](../../draft/onto/typedb-validation/reports/environment-transfer-baseline-20261117T014652949Z.json)
- [오프라인 최종52개](../../draft/onto/typedb-validation/reports/stage3-preserved-recovery-offline-20261117T030018Z.json)
- [실제 보존 복구](../../draft/onto/typedb-validation/reports/stage3-recover-variants-20261117T034117432684Z.json)
- [실제24개 판단](../../draft/onto/typedb-validation/reports/stage3-run-20261117T035725423284Z.json)
- [Stage 4 독립 읽기 재현](../../draft/onto/typedb-validation/reports/stage4-parent-independent-readonly-20261117T040421394Z.json)
- [Stage 4 재현·리뷰 보고](../../working/2026_11/task_m100_117_stage4.md)

## 7. 다음 승인

Stage 4 완료 및 최종 결과를 검토하고 **최종 승인과 Stage 4 문서·증거의 타스크 브랜치 커밋 허용**을 요청한다. 현재 해당 커밋·통합·push·Issue 종료는 수행하지 않았다. 통합·외부 시스템 작업은 별도 승인 없이 진행하지 않으며, 검증 통과나 리뷰 의견 부재를 최종 승인으로 처리하지 않는다.

승인 결과: 작업지시자가 위 요청에 **“최종 승인·보고서 커밋 (Recommended)”**을 선택했다. 최종 승인과 남은 Stage 4 증거·단계보고·최종보고·todo 4개 파일 커밋을 허용받았다. 통합·push·Issue 종료는 이번 승인에 포함되지 않는다.
