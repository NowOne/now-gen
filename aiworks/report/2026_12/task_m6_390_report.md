# [#390](https://github.com/NowOne/now-msa/issues/390) 회귀 기준선과 시험 분리

[통합계획](../../plans/2026_12/task_m6_390.md) · Standard MEDIUM · Batch · 최종 승인 대기

[시험 29개](../../../now-ui/now-js/test/)를 src에서 분리했다. 실행한 176건의 이름과 입력·단언이 유지됐고 제품 소스 변경은 없다. [검사 설정](../../../now-ui/now-js/package.json)에서 Vitest 실행 전 [구조 검사](../../../now-ui/now-js/test/helpers/structure.mjs)를 수행한다. CI가 test 경로를 UI로 인식하고 변경을 감지한다. 원복 시 2017dd8의 이동과 검사 설정을 함께 되돌리면 c28eeda의 기준선이 남는다.

## 이동 전후 비교

#384 통합 커밋 3e8e3cf32에서 새로 빌드했다. #384 배포 승인본의 수치를 재사용하지 않았다. Chrome 159.0.8154.108, 같은 격리 H2 관리자 시드와 회사, 병행 JAR에서 [HR 검사](../../../scripts/test/nowjs-hr-baseline.cjs)를 실행했다. 세 화면 모두 최초·반복 조회 시 연구소 6행, joboid05 1행, joboid02 0행이었다. 소속 ID 집합이 같고 단일 결과의 마스킹 값은 `87a402109713`이다. 선택 앱에서 이 소속의 직무를 joboid08로 수정해 응답 ID와 직무를 확인했다.

아래 값은 진입부터 6행 표시까지의 응답 수, 응답 헤더와 본문 바이트 합계, 경과 밀리초, JS·CSS·이미지·폰트 응답 수 순이다. 각 경로에서 앞의 두 값과 자원 수가 이동 전후 같았다. 시간은 한 번씩 관찰한 값이며 성능 개선의 근거로 쓰지 않는다.

| 화면 | 진입 | 이동 전 | 이동 후 |
|---|---|---|---|
| 관리자 | 최초 | 75 / 100062 / 1842 / 70 | 75 / 100062 / 1759 / 70 |
| 관리자 | 반복 | 75 / 89733 / 868 / 70 | 75 / 89733 / 858 / 70 |
| SPA | 최초 | 23 / 298115 / 897 / 9 | 23 / 298115 / 791 / 9 |
| SPA | 반복 | 23 / 10142 / 722 / 9 | 23 / 10142 / 701 / 9 |
| 선택 앱 | 최초 | 86 / 823924 / 978 / 73 | 86 / 823924 / 971 / 73 |
| 선택 앱 | 반복 | 89 / 74424 / 932 / 73 | 89 / 74424 / 899 / 73 |

선택 앱은 마지막 조건을 복원한 뒤 빈 직무로 재조회해 반복 요청이 3건 더 많았다. 검색당 응답은 관리자 1건, SPA와 선택 앱 각각 3건이다. 390px에서 가로 넘침 0px, Tab 후 버튼 초점, SPA 영어·한국어 및 테마 왕복을 확인했다. 메뉴·회사 전환과 권한 회수는 [관리자 시나리오](../../../now-ui/now-js/examples/verify-admin.mjs)의 모의 세션으로 확인했다. 운영 계정 변경과 실제 모바일 기기 시험은 하지 않았다.

## 재현과 검증 근거

- Node 24.24.0, pnpm 10.34.10에서 `python -B scripts/worktree.py ui`를 실행했다. 검사 전용 TS와 JS에 문자열을 숫자로 지정하면 각각 TS2322가 발생한다. 임시 입력 제거 후 타입·린트·형식·Vitest·앱·소비자·SPA 검사를 통과했다.
- `python -B -m unittest discover -s scripts/quality -p 'test_*.py' -v` 124건 통과. 경로 분류와 변경 감지 2건은 수정 전 실패했다. `python -B scripts/check-docs.py` 오류 0건.
- [병행 빌드](../../../docs/manual/webui/now-js-migration.md)의 both 설정과 [JAR 검사](../../../docs/manual/webui/now-js-playground.md)에서 NOWJS_TEST_SPA와 NOWJS_RELEASE를 both로 지정하고 NOWJS_BASELINE=1로 NowJsViteJarTest.packagedSpaUsesRegisteredGet을 실행한다. 검색 직후 표가 비워지는 시점과 실제 결과를 구분하기 위해 GraphQL 응답과 표시 상태를 기다린다.
- 전용 worktree의 `build/390`에 before·after JSON, ast.log, browser 및 browser-after의 hr.json·spa.json, 검사 로그와 JAR을 보관했다. JAR SHA-256 `3ece27906d4e4eb87c10b8dd5c495de7ef56bbf2052967f548aa6b004f745c2a`, 자산 551개, 패키지 57파일의 tarball SHA-256 `37610d0286f88c96fd01185385030b94e482b7c52b3ee3dfb828a8059d6e6376` 모두 동일하다.
- 기존 외부 자료 참조는 #395 범위에 남는다. 제품 구조가 같아 Graphify 갱신은 생략했다. #387 보류를 유지하며 통합·원격 반영·배포는 수행하지 않았다.

## 검증 1회차 · FINAL

- 기준 github:NowOne/now-msa#390 · local/task390 · D:/nowworks/wt/task390/now-msa · 3e8e3cf320a12a26e6984982d2ccb1e9af403249
- 검증 HEAD 2017dd8a8c42561298ab875e8ac4174875d986f1 · 트리 4530d112a71427fe3d9d8abb146b3dba7b940b8c
- 검증자 /root/verify390 · 구현 미참여 · 2026-12-20 20:15:25~20:16:03 KST · Windows · 위 Node와 pnpm 환경
- AGENTS.md와 verify 기준은 분기 시점과 동일하다. 계획 c28eeda와 공식 이슈를 대조했고 두 단계의 후보 트리가 커밋과 일치했다. 검증 전후 변경은 없었다.

| 조건 | 독립 확인 결과 | 판정 |
|---|---|---|
| AC-01 | HR 원본에서 최초·반복 6/1/0행과 마스킹 ID, 쓰기, 모바일·키보드, 언어·테마와 모의 회사 전환을 확인했다. | PASS |
| AC-02 | pnpm test를 재실행했다. 고정·로컬·렌더러 HTML 13/3/1, DOM 156, 외부 참조 제품 4·시험 14였다. DOM 157번째 호출을 차단한 로그를 확인했다. | PASS |
| AC-03 | Vitest 29파일 176건 재통과. build/390/ast.cjs로 import 대상 경로를 정규화해 29개 구문 트리를 대조했다. 이름·상태·빈도가 같다. 소속 응답 거부 시험은 기존과 같이 한 제목으로 5개 입력을 실행했다. | PASS |
| AC-04 | tsc --listFilesOnly에서 시험 29개를 확인했다. TS·JS 음성 검사, 전체 UI 통과 기록, JAR·자산 해시와 패키지 파일을 대조했다. 시험과 전용 입력의 배포 유입은 없었다. | PASS |

- 판정 PASS

정적 구문 검사는 계산된 경로 전체를 추적하지 않는다. 검증 조건이나 대상 변경 시 다시 검증한다. 작업지시자의 최종 승인과 별도 로컬 통합 전에는 #391 구현을 시작하지 않는다.
