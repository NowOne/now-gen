# M6 #404 사용자 행과 부서 노드의 작업 메뉴

[설계와 대응표](../../../docs/architecture/now-js.md#사용자-행과-부서-노드의-작업-메뉴)에 원본과 변환 결과, 우선순위, 추가 작업 예시를 정리했다. 사용자 등록은 상단에 유지한다. 행에서 상세·수정·메타, 부서 노드에서 상세·수정을 열 수 있다. 각각 기존 폼, 이름 입력, 메타 영역에 초점을 둔다.

## 수락 결과

| 조건 | 입력과 관찰 결과 |
| --- | --- |
| AC-01 | [변환 시험](../../../now-ui/now-js/test/actions.test.mjs)에서 미등록 클래스는 원본 위치와 사유가 남고 controlbutton을 끄면 노출이 해제됐다. _id는 서버 투영에서 제외됐다. [Chrome 시험](../../../now-ui/now-js/examples/verify-actions.mjs)에서 순서와 메시지 키를 바꾸고 메타를 숨겨 save·edit·copy 순서로 표시했다. |
| AC-02 | 한영 전환 후 수정, 이름 정렬 후 메타, 부서 접기·펼치기 후 상세, 사용자 재진입 순서로 U004·U003·D003·U004가 한 번씩 조회됐다. 열기만 했을 때 상세 요청과 선택 변경이 없었다. |
| AC-03 | b의 수정은 거부하고 c의 추가 작업은 c만 전달했다. 삭제 처리기를 시험 등록해도 사용자 삭제는 표시되지 않았다. 업무 화면 변경 요청 0건. 루트 등록과 미연결 동작은 숨겼다. |
| AC-04 | Enter와 방향키 이동, Escape 초점 복귀, 한영 전환, 재진입을 확인했다. 체크박스와 multi를 함께 설정한 2행 페이지에서 다음 쪽으로 이동한 뒤 a 선택이 복원됐다. A2UI 위젯 생성과 해제는 각 13회였다. |

## 검사 근거

- Windows에서 `python -B scripts/worktree.py ui --install` 기준 197건. 변환 전 메뉴 누락으로 실패한 시험을 포함해 198건이 통과했다. build/baseline.log, red.log, test.log 참조.
- now-ui/now-js에서 pnpm typecheck(변환 일치 포함), lint, format:check, test, build, test:consumer, build:spa가 모두 통과했다. build/results.log와 각 명령 로그에 기록했다.
- 같은 폴더에서 node examples/verify-이름.mjs 형식으로 actions, entities, editing, widget-state, renderer, widgets, locales, admin, am을 Chrome으로 두 번 검증했다. 처음 playwright-core만 있는 경로에서 시작하지 못한 renderer와 widgets는 playwright 설치 경로를 EVIDENCE에 지정해 두 번씩 통과했다. build/browser.log, retry.log와 각 회차 로그 참조.
- `python -B scripts/check_workflow.py --base fa266665f`가 check-docs.py로 문서 234쪽과 링크 7,821개를 확인했다. 오류 0건. waterfall.py scope --impact --risk HIGH의 등록 도메인이 없어 Java·DB Gate와 대시보드 검사는 제외했다. 고정 후보의 단위·브라우저 결과를 다시 수집했다.

<!-- waterfall:checks 2e40a88872ed650c2f1933c095832189f12ecdf1177f5fbb849a22a7c7a6c00d -->
## 검사 요약

UI 외부 검사만 수집했다.

후보 `313d4f44fe5074ba334f210af92b0130d2931a49` · 트리 `18558ece8aae76ea874e4c77a7d84f7e562e42df`

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 198 | 4047 |
| browser | 실행 | 13 | 3016 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797863556841082800-vitest/run.json`
- browser `1797863561575402100-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 검증 1회차 · FINAL

- GitHub [NowOne/now-msa #404](https://github.com/NowOne/now-msa/issues/404) · Full HIGH · BATCH · 1단계 · local/task404
- 기준 fa266665f4ec2cd1d7aa4526f198306f8f87dcdf · 계획 7be893e60faf9b377f83e299f1d1a72e0f0244ec
- 검증 HEAD 313d4f44fe5074ba334f210af92b0130d2931a49 · 트리 18558ece8aae76ea874e4c77a7d84f7e562e42df
- 판정 PASS

구현에 참여하지 않은 /root/verify404가 2026-12-21 23:32:41~23:33:08 KST에 Windows, Chrome, Node 26.15.0 환경에서 작업 트리 D:/nowworks/wt/task404/now-msa를 확인했다. 전후 HEAD와 트리가 일치하고 작업 파일과 인덱스가 깨끗했다. 20개 파일 모두 승인 범위에 속하며 기존 시험 완화와 서버·DB·WebUI 원본 변경이 없었다.

검증자는 AC-01 변환 시험과 AC-02~04의 verify-actions.mjs를 독립 실행했다. 위 표의 순서·숨김·키·권한별 노출과 조회 횟수, 키보드·언어·선택 복원을 재현하고 전체 검사 원본과 대조했다. 내부 상태 헤더의 단계 표시 지적은 최종 보고 시 본문과 동기화했다.

## 적용 범위와 최종 승인

관리자 SDL에 사용자 remove와 부서 add·changeUseYn이 있다. 서버 연산 유무와 화면에서 허용하는 작업은 구분했다. 접근은 기존 메뉴·세션 검사와 모의 권한으로 확인했고, 실제 서버 계정의 개별 권한은 호출 검증하지 않았다. 부서 하위 등록·사용 여부·메타 처리기와 폼 자동화는 후속 범위다.

2026-12-21 작업지시자의 #404 Batch 및 설계 반영 지시로 착수했다. 보고서 포함 약 20분/120분, 21파일/35파일, 2커밋/6커밋이다. 작업지시자가 f0e8100c4를 최종 승인하고 로컬 통합, 그래프 갱신과 이슈 종료를 요청했다.

local/devel 병합 커밋 7a2b1f0c8의 트리는 승인본과 동일하다. 통합 후 단위 198건과 Chrome actions, widget-state, renderer가 통과했다. A2UI 생성·해제는 각각 13회였다. Graphify가 파일 23개를 다시 분석해 노드 57,022개와 연결 145,512개로 그래프와 보고서를 갱신했다.

report_pilot.py check는 승인본의 ‘검증 범위와 최종 승인’ 제목을 검증 회차로 해석해 실패했다. 승인본과 통합본에서 회차 번호가 있는 FINAL 절을 별도로 대조해 1회차 PASS와 위 HEAD·트리 일치를 확인했다. 이 기록에서 후속 절 제목을 구분했다.

2026-12-21 23:38:50 KST GitHub #404의 CLOSED · COMPLETED 상태를 확인했다. 원격 브랜치에 push하지 않았다. 통합·종료 기록까지 21파일, 4커밋이다.
