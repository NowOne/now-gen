# #327 M4-02 Wunderbaum 단계 검증

- M4-01 ce6f8831c 기반. Wunderbaum 0.14.1 고정, 신규 Tree는 `ui/tree/index.ts`와 어댑터에서 업무 필드와 노드 이벤트를 교환한다. 부모/키 유효성 검사, 지연 요청, 명시 해제·재선택, 같은 노드 중복 펼침, 소유 범위의 AbortSignal 및 dispose.
- RED 실제 Chrome 동적 import 실패, 동일 시험 GREEN. 0.14.1 `setActive(false)` 경로가 활성 키를 유지하는 동작 확인, 어댑터에서 명시 해제 시 활성 참조와 표시 갱신. 종료 시 라이브러리 내부 lazy 응답과 destroy 경합을 재현해 취소 먼저 처리하고 DOM 즉시 분리 후 위젯 정리. 재실행에서 pageerror 0건.
- `build/327/tree.json`: 루트 초기 미선택, 호출 null→root→child(중복 1회)→child(취소 후 재시도 1회), 활성 child→null→child, 늦은 자식 반영 없음, 폐기 후 잔여 행 없음. 실제 Chrome + Vite.
- 기존 #278 통합 JAR의 동일 HR 화면 연구소 6행 정상, 권한 및 실제 API 회귀 PASS. 기존 Tree CSS는 `/webjars/wunderbaum/0.14.1/dist/wunderbaum.css`, `cm-wunderbaum-bs5.css`, 계산 글자색 rgb(86, 83, 76). jsTree 및 30px/32px/40px/throbber 네트워크 0건.
- 기존 추적: `a67cee9a6`에서 bootstrap style.less와 배포 style.css/이미지를 동봉, `7a0c49d0f`에서 경로 이전. 현재 style.less의 상위 mixins/base/main.less는 저장소와 전체 Git 이력 검색에서 확인되지 않았다. `style.css`는 32px.png·40px.png·throbber.gif 사용, 30px.png 참조 없음. 기존 페이지에서는 동적 jsTree 테마 호출 관측되지 않음. 신규 npm 의존성 및 소스·CSS에 jsTree 없음. 앱 번들과 기존/A2UI/표본 3개 화면 실측은 Stage4에서 재검증한다.
- pnpm typecheck, lint, 48/48 PASS.
- Graphify 업데이트 PASS 53,257 노드 및 133,030 간선. 전체 품질 stage PASS(quick/gate/boundaries/architecture), 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/17-46-29_all/2026-12-18_18-08-02_stage/evidence.json`.
