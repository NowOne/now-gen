# [#403](https://github.com/NowOne/now-msa/issues/403) Grid·Tree 조회, 선택과 저장

업무 화면에서 Grid의 여러 페이지에 걸쳐 선택한 키와 현재 행을 구분할 수 있다. Tree는 저장한 형제 순서를 부분 조회에도 반영한다. [설계 문서](../../../docs/architecture/now-js.md) §13·17·19에 호출 순서와 상태별 결과, 업무용 설정과 예시를 추가했다.

## 수락 결과

| [계획](../../plans/2026_12/task_m6_403.md) | 변경 전 관찰 | 변경 후 확인 |
|---|---|---|
| AC-01 | 공용 위젯의 기능과 업무용 옵션이 달랐다 | 생성 함수·타입 추론과 단일 선택을 유지하고 설정 우선순위와 제한을 명시했다 |
| AC-02 마지막 페이지 | 3건을 두 쪽으로 표시한 뒤 마지막 행을 지우면 빈 표가 남았다 | 1쪽부터 세는 화면에서 첫 쪽으로 돌아가 2건과 총 2건을 표시했다. 보정 요청은 한 번이다 |
| AC-02 실패와 선택 | 실패 뒤 총 2건과 데이터 없음이 함께 표시됐다. 새로고침 시 선택 통지는 1, 0, 0이었다 | 실패는 0건과 오류, 정상 빈 결과는 0건과 성공을 반환한다. HR 저장 후 조회 실패도 성공으로 표시하지 않는다. 통지는 1, 0이며 이탈 거부 시 추가 조회가 없다 |
| AC-02 원격 Tree | 40노드에서 없는 검색어로 누적 14회 요청했다 | 검색과 전체 펼침 후에도 최초 1회다. 전체 자료를 가진 화면에서는 자손을 찾는다 |
| AC-03 | 업무용 위젯에서 다중 선택과 이동 저장 설정을 모두 전달하지 못했다 | 태그 없이 전체 키 a·c와 현재 행 a를 구분했다. Tree는 활성 a와 체크 b를 구분하고, 이동 거부 시 rabc, 성공 후 부분·전체 조회에서 rcab를 유지했다 |
| AC-04 | 정렬 버튼과 제목 선택자가 화면에 퍼져 있었다 | 어댑터에서 처리한다. 한영 전환 시 A2UI 선택과 요청 수가 유지되고, 키보드 정렬·검색·크기 변경 때 실제 선택 해제만 한 번 알린다 |

## 검증 근거

Windows에서 python -B scripts/worktree.py ui --install 기준선과 변경 후 pnpm typecheck, lint, format:check, test, build, test:consumer, build:spa가 통과했다. 단위 34개 파일 196건에서 페이지 경계 검사 한 건을 더했다. 소비자 검사는 다른 드라이브의 오프라인 캐시 누락 후 기준선과 같은 build/worktree-tmp에서 통과했다.

[회귀 시험](../../../now-ui/now-js/examples/verify-widget-state.mjs)의 변경 전 결과는 build/red2.log, 변경 후 결과는 green.log와 first·second-widget-state.log에 있다. 초기 린트와 이동 직후 렌더링 시점 문제를 정리하고 Chrome 159에서 node examples/verify-이름.mjs 형식으로 widget-state, widgets, entities, renderer, editing, locales, am, admin을 두 번씩 통과했다. 기준선은 widgets, entities, renderer, editing, locales 다섯 종이다. AM과 관리 화면은 변경 후에 추가했다.

build/results.log와 additional.log, consumer-retry.log, workflow.log에 결과를 남겼다. 기본 Python의 graphql 모듈 누락은 공용 docs-tools로 해결했다. python -B scripts/check_workflow.py --base 5f7efe918이 check-docs.py를 실행해 234쪽, 링크 7,818개에서 오류가 없었다. waterfall.py scope --impact에 등록 도메인이 없어 Java·DB 대시보드는 생략했다. 아래 browser 13건은 A2UI 위젯 생성·해제 쌍이다.

<!-- waterfall:checks f5055ed0e00951a1ab9921c54af02154b7ea77194d5a61d50ace49e24293a187 -->
## 검사 요약

UI 외부 검사만 수집했다.

후보 `ec1570c73c88146abb001c8aaba2cde9f16c4f5e` · 트리 `40be2f03f8cb0ba3639e10b3bc081c455817ba3d`

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 197 | 59297 |
| browser | 실행 | 13 | 25594 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797862033340388400-vitest/run.json`
- browser `1797862108246637700-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 검증 1회차 · FINAL

- GitHub NowOne/now-msa #403 · Full HIGH · BATCH · 1단계 · local/task403
- 기준 5f7efe918a1b65ba4fbd87a1ba267949c038a6e6 · 계획 6db425873e23eaa00b9e60bfdfed768f7ad0c68b
- 검증 HEAD ec1570c73c88146abb001c8aaba2cde9f16c4f5e · 트리 40be2f03f8cb0ba3639e10b3bc081c455817ba3d
- 판정 PASS

구현에 참여하지 않은 /root/verify403이 2026-12-21 23:06:56~23:08:09 KST에 D:/nowworks/wt/task403/now-msa에서 전체 20개 파일과 AC-01~04를 대조했다. 검증 전후 HEAD와 트리, 깨끗한 인덱스와 작업 파일이 일치했다. node examples/verify-widget-state.mjs 독립 실행은 종료 코드 0이었다. 위 표의 보정·실패·선택·요청 수와 순서를 재현했고 이전 요청이 AbortError로 끝난 뒤 fresh가 유지되는 것도 확인했다. 단위·브라우저·문서 검사와 환경 오류 복구 근거를 대조했다.

## 검증 범위와 최종 승인

저장과 권한은 모의 데이터로 확인했다. 실제 전체 재조회 순서는 서버가 저장한 순서를 반환해야 한다. 원격 Tree의 검색 범위는 읽은 가지까지다.

2026-12-21 22:53:12 KST 작업지시자의 #403 Batch 및 설계 반영 지시로 착수했다. 보고서 작성 시점까지 적극 실행 1046초/7,200초, 보고서 포함 21파일/35파일, 2커밋/6커밋이다.

작업지시자가 보고서 89a0ded1c를 최종 승인하고 로컬 통합, Graphify 갱신과 이슈 종료를 요청했다. local/devel 병합 커밋 c055716d의 트리는 승인본과 일치했다. 병합 전후 report_pilot으로 승인과 독립 검증 근거를 대조했다.

통합 후 pnpm test와 Chrome의 verify-widget-state, verify-widgets, verify-renderer가 통과했다. A2UI 생성과 해제는 각각 13회였다. Graphify가 변경 파일 23개를 다시 분석해 노드 56,989개와 연결 145,444개로 그래프와 보고서를 갱신했다.

2026-12-21 23:14:04 KST에 [#403](https://github.com/NowOne/now-msa/issues/403)을 종료하고 CLOSED · COMPLETED를 확인했다. 통합과 종료 기록까지 21파일과 4커밋을 사용했다. 원격 push는 수행하지 않았으며 작업 브랜치와 Worktree를 유지했다.
