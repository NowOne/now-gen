# [#400](https://github.com/NowOne/now-msa/issues/400) Tree·Grid 클래스 전환과 기존 WebUI 기능 비교

[설계](../../../docs/architecture/now-js.md)와 두 어댑터를 변경했다. 공개 생성 함수, 호출 방법과 타입 선언은 그대로다. 클래스는 인스턴스 상태와 자원 정리를 담당한다. 호출자가 메서드를 분리해도 원래 인스턴스를 사용하도록 반환 객체에 바인딩 또는 위임을 유지했다.

## 기존 표와 트리의 구현 범위

저장소에 CmTable이라는 식별자가 없어 [CmDataTable](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/ui/cm/cm.datatables.js)과 [CmGrid](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/ui/cm/cm.grid.js)를 표의 기준으로 삼았다. 트리는 [CmTree](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/ui/cm/cm.tree.js)의 실제 Wunderbaum 구현인 [CmWubTree](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/ui/cm/cm.wubtree.js)와 비교했다. 주요 기능을 소스에서 대조했으며 기존 화면 전체가 동일하게 동작한다고 판정할 수 없다.

| 기능 | 현재 대응 | 차이와 영향 |
|---|---|---|
| 표 조회·정렬·페이지 | [Grid](../../../now-ui/now-js/src/ui/grid/adapters/datatables.ts)의 서버 조회·정렬·페이지 크기·이동, [entityGrid](../../../now-ui/now-js/src/ui/grid/entity-grid.ts)의 검색·초기화 | 검색 폼은 화면 조합에서 처리한다. 기존 localList, idToRowIndex를 그대로 호출할 수 없다. |
| 표 선택 | 현재 페이지의 단일 선택, 키로 선택, [사용자 화면](../../../now-ui/now-js/src/pages/hr/hr-user.ts)의 저장 후 선택 복원 | 기존 선택 모드 설정, 체크박스 다중 선택, 태그와 선택의 양방향 동기화와 페이지 간 태그 복원은 공통 API에 없다. |
| 트리 탐색·이동 | [Tree](../../../now-ui/now-js/src/ui/tree/adapters/wunderbaum.ts)의 지연 조회·단일 활성화·검색·전체 펼침과 접기, [계층 모델](../../../now-ui/now-js/src/data/tree.ts)의 경로·순환·깊이 검사 | 기존 다중·계층 선택과 체크박스가 없다. 모델은 형제 위치를 계산할 수 있지만 어댑터의 드롭은 부모 안으로 옮기는 경우만 받는다. |
| 트리 편집·재조회 | [부서 화면](../../../now-ui/now-js/src/pages/hr/hr-dept.ts)과 [entityTree](../../../now-ui/now-js/src/ui/tree/entity-tree.ts)가 저장·이동 후 전체를 다시 읽는다. | 기존 addNode, editNode, removeNode, disableNode와 enableNode, 지연 노드별 reloadNode에 해당하는 공개 조작이 없다. |

이 차이는 변경 전부터 있었다. 다중 선택 화면이나 노드 단위 편집 화면을 이전할 때는 해당 동작의 필요성과 수락 조건을 별도로 정해야 한다. 이번에는 기능을 추가하지 않았다.

## 수락 결과와 재현

- AC-01. [계획](../../plans/2026_12/task_m6_400.md)에 따라 함수와 클래스의 선택 기준, 공개 경계와 조합 원칙을 명시했다.
- AC-02. 초기화 전 펼침, 동일 키 중복 요청, 전체 접기·펼치기, 연속 필터와 선택 해제, 초기화 도중 해제와 재생성을 Chrome에서 확인했다.
- AC-03. 조회 경합 시 최신 행만 표시하며 실패 시 오류와 로딩 종료가 통지됐다. 중복 해제와 재생성 뒤 늦은 응답도 새 표에 표시되지 않았다. 업무 화면에서 정렬 요청, 페이지 크기, 페이지 이동 보호, 언어 전환과 저장 후 선택을 확인했다.
- AC-04. 변경 전과 후 UI 선언 파일 4개의 SHA-256이 일치했다. 독립 JS·TS 소비자는 정상 사용과 잘못된 타입·미공개 경로의 거부를 확인했다.

Windows Node 26.15.0, pnpm 10.34.10에서 now-ui/now-js의 `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, `pnpm test`, `pnpm build`, `pnpm test:consumer`가 통과했다. 소비자 오프라인 설치에 필요한 캐시를 채우고 TEMP와 TMP를 저장소와 같은 드라이브의 build로 지정했다. 의존성 버전과 잠금 파일은 유지했다. 구조 검사에서 스타일 요소 필드명이 인라인 스타일로 감지되어 styleElement로 구분했다.

Playwright 1.56.1 설치 폴더를 EVIDENCE, 그 아래 node_modules를 NODE_PATH에 지정하고 `node examples/verify-widgets.mjs`와 같은 방식으로 verify-renderer, verify-entities, verify-editing, verify-locales를 실행했다. [추가 브라우저 검사](../../../now-ui/now-js/examples/verify-widgets.mjs)는 운영 코드 변경 전후 모두 통과했다. 루트의 `python -B scripts/check_workflow.py --base b4ff1910b`로 문서 검사 오류 0건을 확인했다.

<!-- waterfall:checks 0386a8dcd11e9b9f3849842501d6a6dd7190ed5e3c46ffeae24f950a70948081 -->
## 검사 요약

UI 외부 검사만 수집했다.

후보 `4f021c4cb4ea5ab647e96f24c2ad1eb477c90f21` · 트리 `10d037e9bbab318e7f385bd915704e671bbee0a0`

## UI 검사

| 검사 | 출처 | 확인 건수 | 실행 시간(ms) |
|---|---|---:|---:|
| vitest | 실행 | 196 | 3985 |
| browser | 실행 | 13 | 2672 |

원본이 있는 종류만 표시한다. 빌드·브라우저·단위 건수는 합산하지 않는다.

<details>
<summary>UI 실행 원본</summary>

- vitest `1797855946825254200-vitest/run.json`
- browser `1797855951332173300-browser/run.json`

</details>
<!-- /waterfall:checks -->

## 검증 1회차 · FINAL

구현에 참여하지 않은 /root/verify400이 2026-12-21 21:25:44~21:26:25 KST에 Windows Chrome 159에서 [#400](https://github.com/NowOne/now-msa/issues/400)의 전체 구현을 검증했다. Standard MEDIUM, Batch 2단계. local/task400 작업 트리 D:/nowworks/wt/task400/now-msa에서 기준 b4ff1910bb06b8b5b79916dfce62987bf580c970, 계획 9d8fcb59b42b3d3dabf2a1a2b2a9217a8542679f과 대조했다.

- AC-01~04 PASS. 승인한 5개 파일의 변경과 테스트 단언을 검토했다. 위젯 직접·등록 경로 8건 및 분리 호출·요청 경합·해제·재생성을 직접 재실행했다. UI 선언 4개가 동일했다.
- 원본 aiworks/.scratch/task_m6_400과 변경 전 기준선에서 단위 검사 양쪽 34파일 196건 통과, 실패·제외 0건을 대조했다. 렌더러 13개 생성과 13개 해제, 업무 화면·소비자·빌드·정적 검사와 문서 결과를 확인했다.
- 검증 전후 대상이 동일했다. 미해결 회귀는 없다. 실제 서버와 배포 JAR은 변경 범위에 없어 실행하지 않았다. 기존 WebUI와의 차이는 위 표에 기록했다.
- 검증 HEAD 4f021c4cb4ea5ab647e96f24c2ad1eb477c90f21 · 트리 10d037e9bbab318e7f385bd915704e671bbee0a0
- 판정 PASS

## 승인 상태

기본 예산 120분·35파일·6커밋 중 보고서 포함 약 12분·6파일·3커밋. 2026-12-21 작업지시자의 최종 승인 후 local/devel을 b4ff1910b에서 승인본 bce853f2a로 fast-forward 통합했다. 추가 승인에 따라 2026-12-21 21:35 KST에 GitHub #400을 완료로 종료했다. 검증 자료를 보존하고 전용 작업 트리와 local/task400 브랜치를 삭제했다. 원격 push는 수행하지 않았다.

통합 후 단위 검사 196건, Chrome 위젯 계약과 렌더러 생성·해제 각 13건이 통과했다. Graphify 갱신에서 일부 파일의 구문 분석과 심볼 추출 경고가 있었으며 두 어댑터 클래스의 등록을 확인했다. 미구현 기능은 [Grid #401](https://github.com/NowOne/now-msa/issues/401)과 [Tree #402](https://github.com/NowOne/now-msa/issues/402)에서 추적한다.
