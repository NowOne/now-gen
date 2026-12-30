# M6 · [#381](https://github.com/NowOne/now-msa/issues/381) 전문 기능의 SPA 진입과 종료

**격리 JAR에서 승인된 기능을 확인했다. 현행 서버 메뉴 배포는 보류한다.** 실제 관리자 메뉴는 hr-dept-user 한 건이다. [업무 등록](../../../now-ui/now-js/src/spa/admin.ts)은 서버가 보내는 메뉴와 같은 사용자·회사·세대의 업무 증명을 모두 요구한다. UI25D 시험 메뉴만 공급했을 때는 서버가 접근을 거부했다. 이후 격리 H2에서만 기존 관리자와 같은 권한으로 두 리소스를 등록했다. 브라우저에서 메뉴 응답에 시험 항목을 추가했고 업무 증명·파일·GraphQL·장면은 실제 서버를 사용했다.

[시작 계획](../../plans/2026_12/task_m6_381.md)에 따라 서버·스키마·운영 데이터는 그대로 뒀다. 실제 메뉴와 UI25D 리소스를 제공하는 제품에서 두 빌드를 함께 조립한 뒤 시험 메뉴 없이 재검사해야 한다. 복원 시 등록을 해제하고 직전 자산으로 복귀한다.

## 수락 결과

| 항목 | 확인한 입력과 결과 |
| --- | --- |
| S13-01 파일 | m9FixtureFolder의 일반 파일 NOW01MA97FYHYER98GQ6AJX0SKGGE와 항목 NOW01MA97FYHYER98GQAXCGJFBAZ3의 버전 1과 원본 바이트 일치. 소유권 회수 뒤 원본·view·thumb·meta·list가 모두 403이고 복구 뒤 원본은 200. SPA에서 초기 다운로드·전송 0건. |
| S13-01 임시 참조 | 응답 유실 후 같은 ID로 재시도. 성공 응답 뒤 정리 대상에서 빠지던 문제를 수정했다. 파일 57745bd7-a2b8-4526-b5a9-6ccc958f20eb의 임시 항목 701776e4-4056-4f68-b4b2-228a1fb68b1e는 SPA 이탈 시 DELETE 200, 이전 주소 403, 재진입 행 0개. 재진입은 응답 유실에 대비해 같은 ID로 멱등 정리를 재시도한다. 전용 H2에 취소 행 1개, 남은 물리 파일 0개. |
| S13-01 CMS | e2eNotice의 HTML 초안에서 S13 draft 입력 후 편집기 종료·장면 방문·재생성 시 같은 입력과 e2eDraft 확인. 기존 선택 앱에서 충돌 시 입력 보존·최신본 비교, HTML 정화, Markdown·JSON·TEXT 원문 왕복과 공개본 보존 확인. |
| S13-02 장면 | 일반 진입 장면 요청 0건. Stage 3·편집기 독립 문서 총 6회 진입·6회 해제, 활성 장면 캔버스 1개, 복귀 뒤 자식 문서 0개. 내부 포커스 복귀 시 세션을 재검사하며 첫 Enter 입력을 보존한다. NPC 중복 클릭 요청 1건, 종료 뒤 늦은 응답 표시 0건. 표본 전환 20회와 실패 복구, 협업 이탈·오프라인·온라인·재참가와 재이탈 확인. 연결은 별도 Stage 10 표본에서 확인했다. |
| 공통 | ko 390px와 en 1280px에서 키보드, SPA 가로 넘침, 재진입과 콘솔 오류 0건 확인. 장면 제목은 두 언어를 대조했고 내부 기존 표본의 한국어 문구는 유지했다. 렌더 루프와 입력 종료는 문서 해제 및 표본 자원 검사로 확인했다. |

M9-01b는 고정 파일 버전과 다중 첨부·확정·분리·권한 상속 계약 및 승인이 필요하다. M9-03a~e 차트·KPI/대시보드·달력·엑셀·보고서는 실제 업무 소비자와 입력 계약을 확인한 뒤 각각 재개한다. 새 메뉴나 해당 도구를 제품에 추가하지 않았다. M9-05의 제한 자산 6개는 선택 JAR에서 제외하고 직접 요청과 대체 화면을 확인했다.

## 실행 근거

전용 작업 트리 D:/nowworks/wt/task381/now-msa, Windows JDK 25 · Gradle 9.1.0 · Node 24.24.0 · pnpm 10.34.10 · Chrome 159.0.8154.108. 기준 a3652bf82에서 pnpm test 29파일 176건. 최초 브라우저 메뉴 0/17 실패 후 [Chrome 검사](../../../now-ui/now-js/examples/verify-admin.mjs) 두 번 모두 17메뉴·17증명·쓰기 0건. CRLF 계약 검사 실패는 인덱스 LF 추출로 해결했다. 린트 공백과 소비자 임시 드라이브·브라우저 실행 경로·문서 모듈 경로를 수정한 뒤 재검사했다.

- aiworks/.scratch의 baseline.log, red.log, docs.log, workflow2.log 및 build/381/aiworks/.scratch/final.log. 단위 176건, 타입·린트·형식·소비자·기본 제품·앱·SPA 빌드와 세션·작업 화면·게시본 통과. python -B scripts/check_workflow.py --base HEAD와 check-docs.py 통과. waterfall.py scope --impact는 등록 도메인 없음, UI 반복 대상.
- build/381의 Gradle 초기화 스크립트로 NowJsViteJarTest의 격리 H2와 [M9 브라우저 시험](../../working/2026_12/task_m9_332_probe.cjs)을 재사용했다. 일반 파일 복구 직후 [SPA 검사](../../../scripts/test/nowjs-tools.cjs)를 호출했다. 별도 임시 파일 시험에서는 성공 뒤 수동 삭제 대신 checkExit를 호출했다. build/381/build 아래 s13·life1·life2, exit·exitagain, samples·samplesagain의 jar.json, 같은 이름의 JUnit XML과 aiworks/.scratch의 test.log·again.log·life.log를 대조했다. 첫 장면 시험은 버튼 표시 전에 키를 보냈고, 표시 대기 뒤 실제 포커스 회귀를 찾아 수정했다. s13again은 기존 레이아웃의 history.replaceState까지 프레임으로 세어 12회로 실패했다. 같은 실행의 exitagain과 samplesagain은 각각 통과했다. 집계 수정 후 life1과 life2에서 문서 요청 수·고유 프레임 수·분리 수를 각각 6개로 대조했다.
- JAR SHA-256 2d959fb39abce5bcb428762b7440c12ae6c0be19fa20dac424e865e9d45def5c. 독립 빌드와 JAR의 선택 앱 7개·관리 SPA 21개 바이트 일치. 진입 JS SHA-256은 각각 b91ef2a840475347917658588cc8f642a8f75ce3f8e6239db4d5be2594516982와 89522b1eeb5371203f9cd01a196332f19e7bad7b30ed82deca53b94604ffa087. 전체 해시와 UI25D 파일 목록은 전용 트리 aiworks/.scratch/assets.log에 보존했다.

## 검증 1회차 · FINAL

- 검증 HEAD a826fe854473fe71a497f5d596631ef6419d4665 · 트리 a25c7d3fdaac81093f1d57f698bf755799a9c344
- 판정 PASS
- 구현에 참여하지 않은 verify381이 2026-12-20 17:08:11~17:08:43 KST에 local/task381의 기준 a3652bf82 이후 변경 10개와 공식 본문·계획·상태를 확인했다. 검사 전후 트리가 같고 인덱스와 작업 파일 차이가 없었다.
- 단위 176/176과 Chrome 17메뉴·17증명·쓰기 0건을 직접 재현했다. 두 명령은 종료 코드 0이다. JAR 해시와 자산, 최종 JUnit XML 7건의 실패·누락 0건, life1과 life2 각각 27개와 프레임 6/6, 임시 파일·CMS·재접속·제외 자산 근거를 확인했다. 승인 범위에서 신규 회귀나 차단 결함이 없었다.
- 등록 도메인이 없어 보고서의 판정·SHA와 문서 링크를 직접 검사한다. 최초 지시 “끝날때 까지 모두 승인”을 독립 검증 통과 조건에 따라 적용한다. 통합 검사 후 종료하며 원격 push와 정리는 제외한다.

## 통합과 종료

2026-12-20 local/devel 통합 a0b101e9c13851a7e988d61f7e7ce95e92b1f59d. local/task381의 보고서 커밋 a63f2eac7과 통합 트리 d9978ae29ca08312ae64509a2c6524b739ae6b36 일치, 기준 diff --check 오류 0건. 최종 제품과 JAR은 동일하므로 전체 결과를 재사용하고 원본 aiworks/.scratch/task_m6_381에 단위 176건, 브라우저 두 차례, 문서 링크와 자산 28개 재검사 결과를 남겼다. Graphify는 main.js 심볼 없음 경고와 함께 56,115노드·143,430간선으로 갱신했다.

통합 검사 후 GitHub에서 2026-12-20 17:10:44 KST CLOSED·COMPLETED를 확인했다. Batch 기본 120분·35파일·6커밋 중 종료 기록 포함 30분 이내·11파일·4커밋을 사용했다. 원격 push·운영 변경·작업 트리 삭제는 하지 않았다. 위 배포 조건과 보류 항목은 유지한다.
