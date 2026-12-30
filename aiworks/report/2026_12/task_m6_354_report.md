# #354 공통 위젯 등록과 카탈로그

[GitHub #354](https://github.com/NowOne/now-msa/issues/354) · [시작 문서](../../plans/2026_12/task_m6_354.md) · Full HIGH BATCH

[위젯 등록부](../../../now-ui/now-js/src/a2ui/registry.ts)에서 공개한 규격을 관리자 서버에 함께 배포한다. [실행 규격 대조](../../../now-ui/now-js/src/a2ui/catalog.ts)는 서버가 허용한 범위 안에서 제품과 실행기가 지원하는 항목을 선택한다. Studio는 검증과 저장 전에 카탈로그를 다시 조회한다. AI에는 같은 기준을 적용한 후보를 전달한다.

## 수락 결과

| 입력 | 기대값과 관찰값 |
| --- | --- |
| S5-01 ID·태그 중복, 구현 누락, 미공개 설정 | 등록 배열 위치와 id·tag·mount, 입력 경로 $.properties.vendor로 거부했다. 카탈로그에 라이브러리 옵션과 함수가 없다. |
| 일반 호출과 A2UI 등록부 호출 | [Chrome 비교](../../../now-ui/now-js/examples/verify-widgets.mjs)에서 Tree·Grid는 선택 ID 1, Form은 입력 ‘테스트’, Dialog는 닫기 1회를 전달했다. 8회 모두 종료 후 자식 요소 0개였다. Tree는 Wunderbaum을 사용한다. |
| S5-02 제품 제외·기능 해제·권한 회수·실행기 미지원 | [교집합 테스트](../../../now-ui/now-js/src/a2ui/catalog.test.ts)에서 Tree와 종속 패턴, members 원본, HrGroup.sortOrder, clearSelection, 비허용 토큰을 AI 요청과 Studio 후보 양쪽에서 제외했다. 원본 하나로는 MultiGrid를 제안하지 않는다. notify 해제 시 validate → load만 남기고, load까지 해제하면 flow 속성을 제거한다. |
| 회사 A alice → 회사 B bob | 관리자 컨트롤러와 모의 권한으로 비교했다. A는 codes와 Grid 1.0을 받고 비계층 원본에서 Tree는 받지 않았다. B는 허용 원본·위젯·패턴이 모두 비었다. 브라우저는 응답 도중 소유자가 바뀌면 SESSION으로 거부했다. |
| 실행 규격 1.0, Grid 1.0 | 호환되는 독립 문서를 허용했다. 기존 nowone.page/1을 읽고 /2로 변환하는 경로를 유지했다. |
| Grid 2.0·비활성·누락 | 서버는 후보에서 제외하고 검증 경로 $.runtime.widgets.A2GridUI를 반환했다. 브라우저의 버전 불일치에서는 A2GridUI를 표시하고 게시 전송과 화면 실행을 차단했다. |
| 실행 규격 2.0 | 브라우저가 $.runtime.version에서 거부했다. 기존 관리자 상세 보기 A2ViewUI는 서버의 기존 독립 조회 규칙을 유지하고 신규 브라우저의 생성 후보에서 제외했다. |

## 검사와 복구

- Windows 11, JDK 25.0.1, Gradle 9.1.0, Node 26.15.0, pnpm 10.34.10, Chrome 159.0.8154.108. 프로젝트 권장 Node 24.24.0과 실행 버전이 다르다. Vite의 큰 청크 경고가 남는다.
- 작업 트리 aiworks/.scratch의 red1.log, red2-ui.log, red2.log에서 Tree 태그·대조 API·Grid 버전 누락을 재현했다. validate1.log와 validate2.log에 pnpm test 145건 기준에서 151건, 158건, 교정 후 validate3.log의 159건으로 증가한 결과와 lint, tsc, 앱·라이브러리 빌드, 독립 소비자와 Chrome 검사 결과를 남겼다. SPA 빌드도 통과했다. pnpm typecheck는 CRLF 차이를 제거한 Git 인덱스 LF 사본에서 통과했다.
- node scripts/export-a2ui-catalog.mjs --check 통과. 관리자 processResources 결과와 공개 JSON의 SHA-256은 5785a6139a8f43585ee4d1d1069a32f3cc2e88b39e4b3daa478b4797925037db로 일치했다. java2.log에서 A2uiPageStoreTest 38건과 두 모듈 spotlessCheck 통과를 확인했다. python -B scripts/check-docs.py는 설치된 문서 검사 의존성을 지정해 오류 0건이었다.
- waterfall.py --domain all --risk HIGH의 실행 원본은 aiworks/quiality/2026-12-20/hyper-waterfall/09-02-51_all에 있다. 기준선 1,131건, Gate 583건, 경계 11건, 아키텍처 3건, 최종 Full 1,131건과 계약 11건, 추가 검사 71건이 통과했다. 중복 검사는 합산하지 않았다.
- 실사용자나 운영 데이터에는 접근하지 않았다. 제품별 실제 배포와 운영 권한 변경은 모의 검사 범위 밖이다. DBML·GraphQL 스키마 변경은 없다. 복구가 승인되면 단계 커밋의 역순으로 구현과 카탈로그를 함께 되돌린다. Graphify 갱신 결과는 아래 통합 기록에 남겼다.

## 검증 1회차 · FINAL

- 검증 HEAD d4aba46df464dbc7cf8c6ef48e625af835ef31e9 · 트리 10c4f2b287dd3f9f810b171a292d3fe19f256f27
- 판정 FAIL
- 구현에 참여하지 않은 /root/independent가 2026-12-20 09:24:48~09:25:18 KST에 18개 파일과 검사 원본을 대조했다. 카탈로그 검사와 Vitest 13건 재실행은 통과했다. 빌드된 라이브러리에서 departments만 허용하고 notify를 끄면 MultiGrid와 notify가 남았다.
- red3.log에서 같은 실패를 재현했다. 필터를 거친 원본 개수로 반복 패턴을 다시 검사하고, 허용된 시퀀스에서 동작 목록을 계산하도록 교정했다. 부서 사용자 실행기의 미지원 흐름도 제외했다.

## 검증 2회차 · FINAL

- 검증 HEAD 8adee6085d48ef1a5aef5d6834ea16e63e40799b · 트리 ba83968cc57b1c2d6e2a27053a6a5dcd105694ec
- 판정 PASS
- /root/independent가 2026-12-20 09:32:34~09:32:44 KST에 구현에 참여하지 않은 검증자로서 S5-01·02를 확인했다. NowOne/now-msa의 local/task354 전용 작업 트리에서 기준 6686545eeb07c9b47ef490ebc3ca2ae779569d56 이후 승인 범위의 18개 파일을 대조했다. 전후 HEAD·트리 일치, 인덱스·작업 파일 차이와 미추적·공백 오류 0건이다.
- 카탈로그 --check 종료 0. 배포용 라이브러리에서 단일 원본, notify 해제, load 또는 validate 해제를 각각 실행해 반복 패턴과 비활성 동작이 제외되는 것을 확인했다. 09-28-23_stage, 09-32-21_final의 위 검사 전체가 종료 코드 0이며 후보 트리와 일치한다. 교정은 UI 세 파일에 한정해 Java 계약과 포맷 검사 근거를 재사용했다.
- 기본 상한 120분·35파일·6커밋 중 보고서 포함 약 32분·19파일·4커밋이다. 이 집계는 최종 승인 요청 시점 기준이다.

## 최종 승인과 통합 및 종료

2026-12-20 작업지시자가 7121a6cdd를 최종 승인하고 local/devel 통합과 GitHub 댓글·종료를 요청했다. 원본 저장소에서 54fef3eba로 병합했다. 승인본과 병합본의 유일한 차이는 먼저 반영된 #351 종료 기록이다.

- 통합본에서 카탈로그 --check, pnpm test 159건, pnpm build, Chrome 8건과 A2uiPageStoreTest 38건이 통과했다. 서버에 복사된 JSON과 통합본 원본의 해시가 같다. 승인 후보와의 JSON 차이는 CRLF 줄바꿈뿐이다. 검사 로그는 aiworks/.scratch/354-integration에 보관한다.
- Graphify 갱신 결과는 노드 55,486개와 연결 141,914개다. 파일 3개에서 심볼을 추출하지 못했다는 경고가 있었다.
- [검증 결과 댓글](https://github.com/NowOne/now-msa/issues/354#issuecomment-7877637879)을 게시하고 2026-12-20 09:40:16 KST에 GitHub #354가 CLOSED·COMPLETED로 종료된 것을 확인했다. 원격 브랜치에는 푸시하지 않았다. 추가 정리 승인 후 7121a6cdd가 local/devel에 포함되고 미커밋 변경이 없음을 확인했다. 검증 자료 230개를 aiworks/.scratch/354-integration/candidate에 보관하고 SHA-256을 대조한 뒤 전용 Worktree와 잔여 폴더, local/task354 브랜치를 삭제했다.
