# M6 · [#373](https://github.com/NowOne/now-msa/issues/373) 교육관리 HR 확장 실증

[계획](../../plans/2026_12/task_m6_373.md)에 따라 [솔루션 등록표](../../../now-ui/now-js/examples/web/src/modules.ts)에서 기본 minimal, 교육관리 training, 교체 해제 original을 비교했다. 기존 HR 모듈과 공개 API만 사용했다. [교육관리 화면](../../../now-ui/now-js/examples/web/src/training.ts)은 문서에서 openA2uiSurface를 호출하고 전용 화면은 고정 import 경로로 연다. 두 화면은 같은 선택 Plugin을 쓴다. 표본 세션과 로컬 기록 함수로 검증했으며 실제 신청이나 운영 권한 변경은 없다.

## 수락 결과

| 항목 | 입력과 관찰 |
| --- | --- |
| S11-01 권한 및 ID | 기본·거부·허용의 교육 신청 버튼은 0·0·1개였다. 선택 전 두 동작을 잠갔다. 사용자 위치에서 userOid u1 또는 u2, 소속 위치에서 oid m1 또는 m2를 클릭당 한 번 전달했다. |
| S11-01 문서 | [JSON](../../../now-ui/now-js/examples/web/src/training.page.json)의 순서를 바꾸고 복원했다. 누락 시 training.absent를 표시하고 첫 위젯도 실행하지 않았다. 중복 등록 표본도 화면에 버튼이 없었다. |
| S11-02 전용 화면 | 문서 → 전용 → 문서 → 전용 → 기본 순으로 열었다. 선택 도구 1개, 종료 화면 이벤트 호출 0건이었다. 같은 대상의 재설치 전 해제 함수를 호출해도 새 구독은 한 번만 동작했고 종료 뒤 도구는 0개였다. |
| S11-02 교체 | training.membership 미리보기의 원본·교체·해제 값은 m2, #m2, m2였다. 동일 권한을 유지하고 매번 결과를 비웠다. 복수 교체 1건과 입력·결과·권한·정리 불일치 4건을 거부했다. |
| 공통 | ko/en × 390/1280px에서 키보드 선택과 실행, 가로 잘림을 확인했다. 재진입 중 중복 호출과 콘솔 오류 0건. 기본 복원 시 교육 동작 0개였다. |

## 실행 근거

Windows, Node 24.24.0, pnpm 10.34.10, Chrome 159.0.8154.108. [브라우저 검사](../../../now-ui/now-js/examples/verify-training.mjs)의 위젯 등록과 전용 경로 단언이 각각 false로 실패한 뒤 구현했다. 변경 전후 단위 29파일 176건, 독립 소비자와 제품 회귀, 타입·린트·형식·빌드 및 문서 검사 통과. 공통 플랫폼·서버·DBML·스키마 변경은 없다. waterfall.py scope --impact에서 등록 도메인이 없어 솔루션 브라우저 검사를 두 번 실행했다.

전용 작업 트리 aiworks/.scratch/373-checks.log와 373-assets.log, 373-docs.log에 명령과 결과를 보관했다. D 드라이브 임시 폴더에서 오프라인 소비자 캐시를 사용했다. Windows CRLF에서 생성 계약 문자열 비교가 실패해 git checkout-index로 같은 후보를 build/373에 LF로 추출했다. 소스 생성은 실행하지 않았다. 예제 타입 검사는 tsc --ignoreConfig의 엄격 모드로 정리 함수 배열 타입을 보완한 뒤 통과했다. 문서 검사는 build/docs-tools를 PYTHONPATH로 지정해 graphql 모듈을 제공했다.

| 자산 | SHA-256 |
| --- | --- |
| 교육관리 JSON 재배치 전후 | d2ca535fcb18e1e96eacf5a662e66bd9d4a4268f110794c0dafe1c5da9e57477 |
| 선택 앱 app-CUqaXGPA.js | BCD4C4D4102D7AB84EAA9D9352E6E08ED7E55071C5C6DDB152C1A3223F0A7238 |
| SPA spa-DrLEFHiy.js | B811FE5BC0C8F4EEE6647B7AFC0054933408A4AEFE5804A9C50701E78F7C6C3D |

P4 조회 명령은 `python -B scripts/report_pilot.py status github:NowOne/now-msa#373`이다. 16시 05분부터 기록해 초기 구간이 빠졌다. 전 구간을 관찰하지 못한 지표는 NA로 남겼다. Batch 기본 상한은 120분·35파일·6커밋이다.

## 검증 1회차 · FINAL

- 검증 HEAD 9e52a81ef231f0ad4df54ede78d8866fdb3db41f · 트리 0aecc91193a65ec7d05b732a17629c9f67e51f57
- 판정 PASS
- 구현에 참여하지 않은 verify373이 2026년 12월 20일 16시 08분 51초부터 16시 09분 16초 KST까지 local/task373에서 Standard MEDIUM Batch 계획 §1과 GitHub 원문, 기준 a5eb4573e29455acace6a160702be5743ad5d2f4 이후 10파일을 대조했다. 검사 전후 트리가 일치했다.
- 독립 Chrome 재실행에서 위 수락 결과를 확인했고 단위·소비자·빌드·품질 원본과 자산 전체 해시, 문서 재검사를 대조했다. 차단 결함과 신규 회귀가 없었다.
- 원 요청의 “끝날때 까지 모두 승인”을 검증 통과 조건부로 적용했다. 별도 사후 응답은 없었다.

## 통합과 종료

원 요청의 조건부 사전 승인을 보고서 1e4ae72e23becf9f2edf4f2ea51685274911014b에 적용했다. local/devel 통합 1cfaf143183b5eae957187e1e11981479966f436의 트리 f8816bb772c1af7f15b763a120b8b385d8040c1f가 승인본과 일치했다. P4 연결과 종료 전 검사에서 위반은 0건이었다.

통합 후 단위 176건과 제품 검사, Chrome 두 차례, 문서 검사를 통과했다. 앱·SPA를 다시 빌드해 메타데이터 포함 22개 파일의 SHA-256이 모두 같음을 확인했다. 원본 저장소 aiworks/.scratch/task_m6_373에 실행 로그와 해시를 보관했다. Graphify를 한 번 갱신했다.

2026년 12월 20일 16시 11분 55초 KST에 #373을 종료하고 CLOSED·COMPLETED를 확인했다. 기록 포함 11파일·4커밋이며 15분 이내에 진행했다. 원격 push와 운영 변경 없이 전용 브랜치와 작업 트리를 유지했다.
