# #402 Tree 계층 선택과 노드별 변경

활성 행을 그대로 둔 채 여러 노드를 체크할 수 있다. 지연 조회로 받은 자식도 계층 체크를 이어받는다. 형제 순서는 화면이 저장 성공을 알린 뒤 바뀐다. 위젯의 깊이·선택 검사는 로드된 범위에 한정되므로 화면과 서버가 전체 계층과 권한을 확인해야 한다.

[구현 전 대응표](../../plans/2026_12/task_m6_402.md) · [호출 규약](../../../docs/architecture/now-js.md#tree) · [Chrome 회귀 검사](../../../now-ui/now-js/examples/verify-widgets.mjs)

## 동작별 관찰 결과

| 수락 조건 | Chrome에서 확인한 결과 |
|---|---|
| AC-01 선택 | B를 활성화하고 A를 체크한 뒤 지연 자식 C·D와 손자 E까지 체크됐다. E를 해제하면 A는 부분 선택이고 활성 행은 B다. multi에서는 A와 B만 선택됐다. |
| AC-02 편집 | F를 추가하고 이름을 바꿨다. 중복 F, 없는 부모, 수정으로 부모 변경을 거부했다. C 삭제 후 활성 F가 해제되고 A·D 체크만 남았다. |
| AC-03 상태 | C와 자손을 비활성화하면 E 체크와 활성화, C 앞으로 이동이 차단됐다. 부모 포함 활성화와 일괄 활성화 후 조작을 확인했다. |
| AC-04 조회 | A를 닫은 뒤 reveal로 E를 표시했다. B 동시 재조회 두 건은 한 번만 호출했고 실패 시 X와 다른 가지를 유지했다. 삭제와 dispose 뒤 늦은 응답을 버렸다. |
| AC-05 이동 | D를 C 앞으로 옮긴 화면과 모델은 ADCEB였다. 뒤로 이동 저장 실패 시 ADCEB를 유지했고 성공 시 ACEDB가 됐다. 순환, 깊이 3 초과, 금지 부모를 거부했다. |
| AC-06 호환성 | 기본 단일 활성화, 전체 펼침·접기, 필터, 업무 등록·편집·언어 전환과 A2UI 선택 이벤트가 유지됐다. |

## 재현과 비교

Windows에서 `python -B scripts/worktree.py ui --install` 기준선과 구현 후 `python -B scripts/worktree.py ui`가 모두 통과했다. 단위 34개 파일, 타입·린트·포맷·앱·SPA 빌드 및 패키지 JS·TS 소비자를 검사했다. Tree는 소스 진입점에서 검증했다.

Playwright 설치 폴더를 EVIDENCE로, 그 아래 node_modules를 NODE_PATH로 지정하고 now-ui/now-js에서 `node examples/verify-widgets.mjs`를 실행했다. 신규 단언은 setChecked 미정의로 실패한 뒤 구현 후 통과했다. 린트 형식 교정 후 widgets, entities, renderer, editing, locales 다섯 검사를 Chrome 159에서 두 번 반복해 통과했다. Worktree의 build 아래 base.log, red.log, green.log, stage.log, browser-base.log, browser1.log, browser2.log에 기록했다.

scope --impact에서 등록 도메인이 없어 UI 전용 검사를 적용했다. check_workflow 문서 오류는 0건이다. 아래 browser 수치는 renderer의 생성·해제 개수다. Graphify는 통합 시 갱신한다. 추가 Chrome 마우스 검사에서 Third를 First 위쪽으로 끌면 Root, Third, First, Second 순서와 previous=null, depth=2를 확인했다. 기존 방식은 First로의 이동을 allowed에서 거부하고 Second 중앙으로 끌면 drop(Third, Second)만 호출했다(build/drag.log, over.log). 실제 서버 저장은 실행하지 않았다.

<!-- waterfall:checks 024ab9b4ca4914f436a9c3d11ae8d3b7b5cc844df3dabd2f09ad0d82e36b7343 -->
## 검사 요약

UI 외부 검사만 수집했다.

후보 `e7878dff76558ee3ace1bafb6e84ae1a29980a48` · 트리 `20595e659a9066a91f983fc20697060b3bd1dfa1`

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 196 | 3500 |
| browser | 실행 | 13 | 4219 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797858306479034100-vitest/run.json`
- browser `1797858310494317800-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 검증 1회차 · FINAL

- GitHub [NowOne/now-msa #402](https://github.com/NowOne/now-msa/issues/402) · Full HIGH · BATCH 1단계 · local/task402 · D:/nowworks/wt/task402/now-msa
- 최초 지시 범위와 기준 43876b9650737fc15f03fd74f1bbf3b1261af460의 운영 규칙, 계획 1ce89bf7f0eb2a4371f0b67a49064120b968987d에 따라 구현 5개 파일을 대조했다.
- 검증 HEAD e7878dff76558ee3ace1bafb6e84ae1a29980a48 · 트리 20595e659a9066a91f983fc20697060b3bd1dfa1
- 판정 PASS

구현에 참여하지 않은 /root/verify402가 2026-12-21 22:05:33~22:05:57 KST에 Windows Chrome 159에서 검증했다. 전후 커밋과 트리가 같고 미커밋 변경은 없었다. verify-widgets.mjs 직접 실행 결과는 종료 코드 0이다. AC-01~05의 활성 B와 부분 선택 A, 지연 체크, 편집과 삭제, 비활성 차단, 요청 1회와 늦은 응답, ADCEB 유지와 ACEDB 변경을 확인했다. 금지 대상은 미조회 상태여서 독립 검증자는 allowed 거부를 코드로 대조했고 주관자가 별도 브라우저 검사로 보완했다.

AC-06의 기준·단계 로그와 브라우저 두 회차, A2UI 생성·해제 일치, aiworks/.scratch/task_m6_402/external 실행 두 건의 종료 코드 0과 로그 해시를 확인했다. 차단 결함과 새 회귀는 발견되지 않았다.

## 예산과 승인

2026-12-21 작업지시자가 보고서 662845a6c와 local/devel 통합, 이슈 종료를 승인했다. report_pilot으로 승인·독립 판정을 병합 전후 대조했다. 병합 커밋 ad432813b는 승인본과 비교해 #401 종료 보고서만 달랐다.

통합 후 pnpm test 196건과 Chrome verify-widgets, verify-renderer 생성·해제 13쌍이 통과했다. Graphify 증분 갱신을 완료했다. 22:15:46 KST에 [#402](https://github.com/NowOne/now-msa/issues/402)를 종료하고 CLOSED · COMPLETED를 확인했다. 원격 push는 수행하지 않았으며 작업 브랜치와 Worktree를 유지했다.

승인 대기를 제외한 누적 약 14분/120분, 6파일/35파일, 병합과 이력 기록 포함 4커밋/6커밋을 사용했다.
