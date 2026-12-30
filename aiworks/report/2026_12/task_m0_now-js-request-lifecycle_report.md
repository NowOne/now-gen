# now-js A2UI 요청·응답 수명 관리 — 내부 작업 / Light MEDIUM

A2UI가 목록·상세 응답을 반영할 조건을 공통 원격 UI에 넘긴다. 공통 원격 UI는 요청별 로딩만 해제하고 조건을 확인한 뒤 응답을 가공한다. 성공·GraphQL 오류 처리 메서드의 A2UI 재정의를 제거했으며, 현재 HTTP 실패를 기존 오류 콜백으로 전달할 때도 이미 요청별 로딩을 처리했다는 인자를 보존한다.

- 승인: 다음 리팩토링 단계와 `local/task-now-js-request-lifecycle` Worktree 생성에 대한 작업지시자의 “진행”. 기준 커밋 `68f099844`.
- [REQ-173](../../../docs/prd/now-msa/ACCEPTANCE.md#req-173) 일부: 목록·상세에서 늦은 응답은 가공하거나 표시하지 않는다. 화면을 떠나도 전송한 저장 요청은 계속 처리하고 닫힌 화면에는 결과를 보내지 않는다. 이탈 보호와 입력 복원은 이번 범위에 포함하지 않는다.
- 변경 위치: [RequestScope](../../../now-ui/now-js/src/a2ui/pagejs/request-scope.js). 공통 원격 UI의 기존 `isCurrentItem`을 화면 수명 조건과 함께 사용하고, 401·403은 기존 처리 경로에 전달한다.

## 검증 근거

- [A2UI 조회 완료 회귀](../../../now-ui/now-js/test/js/a2ui-lifecycle.test.cjs): 기존 코드는 조회 성공 시 다른 작업의 수동 로딩까지 닫아 실패했다. 수정 후 성공, GraphQL 오류, HTTP 500, HTTP 403에서 수동 로딩을 유지하고 기존 콜백 결과가 그대로 전달됐다.
- 집중 검사 9건: 상위 선택과 캐시 적중으로 무효화한 응답, 뒤늦은 목록·상세 응답, 화면 종료 시 조회만 취소하고 저장 응답을 표시하지 않는 경로, 공통 UI 응답 조건 호출 횟수.
- `python -B scripts/worktree.py ui`: 전후 단위 테스트 각 273건과 템플릿 3건 통과. 카탈로그 대조, 타입 검사와 배포 빌드 통과.
- `browser/hr-dept-user.cjs`, `browser/page-scope.cjs`: 개발 서버와 배포 미리보기에서 각각 6건 통과. 이전 부서의 응답이 새 수정 폼에 반영되지 않고 재진입 및 종료 정리가 유지됐다.
- `python -B project-test e2e a2ui --offline`: 최종 번들을 새로 생성한 실제 관리자 서버에서 테스트 1건 통과, 건너뜀 0건. 화면 56개, 이전 부서의 지연 응답 무시와 재진입 시 중복 요청 방지를 `build/test-evidence/20261226-152117-412f2a21/summary.json`과 관리자 서버의 `build/a2ui-browser.log`에서 대조했다.
- `python -B scripts/check_workflow.py --base HEAD`: 문서 검사 오류 0건.

작업지시자가 검증 결과 보고 뒤 대화에서 “승인”으로 구현 커밋 `ab607280e`를 최종 승인했다.

## 로컬 통합

작업지시자의 별도 “통합” 승인으로 `local/devel`을 `f19012177`까지 fast-forward했다. 승인된 작업 트리와 내용이 일치한다. 통합 후 `a2ui-lifecycle.test.cjs`와 `browser/hr-dept-user.cjs`의 핵심 검사 7건을 재실행해 통과했고 `graphify-out/` 코드 그래프를 갱신했다.
