# now-js 관리자 페이지 수명 관리 — 내부 작업 / Light MEDIUM

관리자 본문의 종료 신호가 A2UI 세션을 닫는다. 보기만 다시 그리는 JSON 적용·초기화는 편집기와 메뉴의 세션을 유지하고 사이트가 등록한 `nowJS.web.destroyPage`도 보존한다. 메뉴 이동에서는 사이트 종료 함수, A2UI 세션, 남은 공통 컴포넌트 순으로 이전 DOM이 연결된 상태에서 정리한다.

- 최초 승인: 대화에서 리팩토링 첫 단계 진행과 `local/task-now-js-page-lifecycle` Worktree 생성을 승인했다.
- 기준: `e0bddb1118062f02de4862fafc6ee5a574334c2b`. 변경 대상은 now-js의 [관리자 진입점](../../../now-ui/now-js/src/a2ui/a2ui-admin.js)과 [세션](../../../now-ui/now-js/src/a2ui/pagejs/page-session.js)이다.
- 수락 범위: [REQ-173](../../../docs/prd/now-msa/ACCEPTANCE.md#req-173)의 화면 재진입·해제와 늦은 응답, [REQ-172](../../../docs/prd/now-msa/ACCEPTANCE.md#req-172)의 기존 본문 교체 회귀. 편집 이탈 보호·입력 복원이나 서버 권한 자체의 변경은 이번 수락 범위가 아니다.

## 검증 근거

- `python -B scripts/worktree.py ui`: 변경 전후 모두 단위 검사 273건, 템플릿 3건 통과. 카탈로그 대조, 타입 검사 및 배포 빌드 통과.
- [브라우저 회귀](../../../now-ui/now-js/browser/page-scope.cjs): 변경 전 `pnpm --dir now-ui/now-js test:browser dev page-scope membership lifecycle`에서 기존 18건 통과. 추가한 사례는 보기를 다시 그린 뒤 사이트 종료 함수가 대체되어 실패했다. 수정 후 같은 새 사례를 단독 실행해 통과했다.
- `now-ui/now-js`에서 `node --test --test-force-exit --test-concurrency=2 --test-timeout=60000 browser/page-scope.cjs browser/hr-dept-user.cjs browser/lifecycle.cjs browser/pagejs.cjs`: 개발 서버와 같은 후보에서 빌드한 배포 미리보기(`NOWJS_PREVIEW=1`)에서 각 22건 통과, 실패·건너뜀 0건. 최초 통합 실행은 개발 서버 프로세스가 종료되지 않아 중단했고, 같은 네 파일을 프로세스 종료 옵션으로 다시 실행했다.
- `node --test`로 A2UI 중첩 해제, 화면 교체 실패 후 복구와 반복 재적용, JSON 표시 설정 변경 검사 3건과 `a2ui-lifecycle.test.cjs` 4건 통과.
- `python -B project-test e2e a2ui --offline`: 실제 관리자 서버의 테스트 1건 통과, 건너뜀 0건. `build/test-evidence/20261226-143810-b55e2987/summary.json`과 서버의 `build/a2ui-browser.log`에서 화면 56개, 이전 부서의 지연 응답 무시, Studio·사용자 메뉴 전환과 뒤로 가기, 부서 사용자 중복 요청 검사, JSON 저장·재진입을 대조했다.
- `python -B scripts/check_workflow.py --base HEAD`: 문서 검사 오류 0건.
- 코드 대조: 기존 종료 함수 호출 위치와 페이지 교체 순서는 그대로이며, 보기를 바꿀 때는 세션과 등록된 종료 함수가 유지된다. 세션이 닫힌 뒤에는 본문 종료 이벤트를 다시 받지 않는다.

자체 검증을 마쳤으며 Light MEDIUM의 별도 독립 검증 요청은 없었다. 작업지시자가 검증 결과 보고 뒤 대화에서 “승인”으로 구현 커밋 `ea6f18e13`을 최종 승인했다.

## 로컬 통합

작업지시자가 별도 대화에서 “통합”을 승인했다. `local/devel`의 병합 커밋 `e0fa95aef`는 승인된 트리와 비교해 기존 A2UI 검사 보정 보고서만 다르다. 통합 후 `browser/page-scope.cjs`와 `browser/hr-dept-user.cjs` 브라우저 검사 6건을 다시 실행해 통과했고, `graphify-out/`의 코드 그래프를 갱신했다.
