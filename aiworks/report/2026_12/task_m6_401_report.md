# M6 · #401 Grid 다중 선택·체크박스·태그와 페이지 복원

[Grid 사용 예시](../../../docs/architecture/now-js.md#페이지-간-다중-선택)처럼 다중 선택을 켜면 다른 페이지의 항목도 태그로 확인하고 지울 수 있다. 검색 범위가 달라지면 호출자가 선택을 초기화한다. 서버에서 삭제된 항목은 제출 시 확인해야 한다.

## 수락 결과

[계획](../../plans/2026_12/task_m6_401.md)과 [브라우저 테스트](../../../now-ui/now-js/examples/verify-widgets.mjs)를 함께 확인한다. Windows에서 Playwright 1.56.1 설치 경로를 EVIDENCE에, 그 아래 node_modules를 NODE_PATH에 지정한 뒤 now-ui/now-js에서 `node examples/verify-widgets.mjs`를 실행한다.

| 조건 | 실제 동작 |
|---|---|
| AC-01 | 옵션 없는 Grid의 단일 선택은 new 행을 반환한다. 다중 선택에서는 첫 칸의 체크박스로 선택할 수 있다. |
| AC-02 | A를 체크한 뒤 같은 키를 다시 선택해도 태그는 하나다. 행 해제와 태그 삭제가 서로 반영된다. |
| AC-03 | A와 B를 선택하고 내림차순으로 재조회했다. B 페이지에서 A 태그를 삭제하고 A로 돌아오면 A는 미선택이고 B만 남았다. 전체 해제 후 태그와 키가 사라졌다. |
| AC-04 | B 페이지에서 B의 위치는 0이고 A는 undefined와 -1이다. getSelected는 B만 반환한다. |
| AC-05 | 거부된 입력은 선택을 바꾸지 않았다. Enter와 Space, 중복 알림 방지, 지연 응답 무시, 해제 후 재생성을 확인했다. |

기존 CmGrid가 태그 값과 localList를 대조하던 동작을 [어댑터](../../../now-ui/now-js/src/ui/grid/adapters/datatables.ts)에 구현했다. 행 객체는 현재 페이지만 조회한다. 페이지를 넘는 선택은 키와 문구를 보관하고 새로 표시한 행과 대조한다.

## 변경 전후 비교

- 기준 `b6c4e1853`에서 `python -B scripts/worktree.py ui --install`, 변경 후 `python -B scripts/worktree.py ui`를 실행했다. 두 실행 모두 단위 196건, 타입·린트·포맷, 앱·SPA 빌드, 라이브러리 JS 실행과 TS 소비자 검사를 통과했다. 패키지의 기존 공개 경로를 검사했으며 Grid별 동작은 소스 진입점에서 확인했다.
- 추가 직후 체크박스가 1개 대신 0개여서 실패했다. 구현 후 같은 브라우저 검사를 통과했다. 타입 추론 오류와 줄 간격을 수정한 뒤 전체 검사를 다시 실행했다. Worktree의 build 아래 base.log, red.log, green.log, stage.log에 기록했다.
- Chrome 159로 변경 전후 examples/verify-widgets.mjs, verify-entities.mjs, verify-renderer.mjs, verify-editing.mjs, verify-locales.mjs를 각각 node로 실행했다. 업무 등록·수정·언어 전환과 A2UI를 포함해 모두 통과했다. 아래 browser 건수는 renderer가 생성하고 해제한 위젯 수다.
- 등록된 서버 도메인이 없어 waterfall scope는 NOT_APPLICABLE이다. UI 검사를 새로 실행하고 `python -B scripts/check_workflow.py --base b6c4e1853`로 문서 오류 0건을 확인했다. Graphify 갱신은 통합 시 수행한다.

<!-- waterfall:checks 974a201c147fc750e73150cee8c6199a81d33696e4660774759158c34983bd32 -->
## 검사 요약

UI 외부 검사만 수집했다.

후보 `9c81b0d34e038db0e069e016fb1192ba9fc1e23f` · 트리 `e5cad4dce2ab7281e00458680073546713972254`

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 196 | 4313 |
| browser | 실행 | 13 | 2859 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797857179665367500-vitest/run.json`
- browser `1797857184522296300-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 검증 1회차 · FINAL

- GitHub [NowOne/now-msa #401](https://github.com/NowOne/now-msa/issues/401) · Full HIGH · BATCH · 1단계 · local/task401 · D:/nowworks/wt/task401/now-msa
- 기준 b6c4e185372c7ae13df878220c81c9cbd106dd9d · 최초 계획과 구현 5개 파일의 범위 일치
- 검증 HEAD 9c81b0d34e038db0e069e016fb1192ba9fc1e23f · 트리 e5cad4dce2ab7281e00458680073546713972254
- 판정 PASS

구현에 참여하지 않은 /root/verify401이 2026-12-21 21:46:38~21:47:01 KST에 검증했다. 검증 전후 커밋과 트리가 같고 미커밋 변경은 없었다. Chrome 159에서 `node examples/verify-widgets.mjs`를 직접 실행해 위 AC-01~05의 관찰값과 종료 코드 0을 확인했다. 검색 변경 규약과 기존 단언도 검토했다.

기준과 단계 로그의 34개 테스트 파일, 업무·A2UI·소비자 회귀 원본 및 aiworks/.scratch/task_m6_401/external 아래 두 실행 기록과 로그 해시를 대조했다. 두 외부 검사의 종료 코드는 0이다. 차단 결함과 새 회귀는 발견하지 못했다.

## 예산과 승인

보고서 포함 약 10분/120분, 6파일/35파일, 2커밋/6커밋이다. 2026-12-21 작업지시자가 최종 보고서와 로컬 통합 및 이슈 종료를 승인했다. 승인 근거와 FINAL 판정을 대조한 후 local/devel을 b6c4e1853에서 43876b965로 fast-forward 통합했다. 승인본과 통합 트리가 일치했다.

통합 후 pnpm test 196건, Chrome의 verify-widgets 다중 선택과 verify-renderer 위젯 생성·해제 13쌍이 통과했다. Graphify 증분 갱신을 완료했다. 21:56:06 KST에 GitHub #401을 완료로 종료하고 CLOSED · COMPLETED 상태를 확인했다. 원격 push는 하지 않았고 작업 브랜치와 Worktree는 유지했다. 종료 기록을 포함한 커밋은 총 3건이다.
