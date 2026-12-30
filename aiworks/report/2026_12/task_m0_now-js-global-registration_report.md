# now-js UI 설정 전역 등록과 내부 구현 분리 — 내부 작업 / Light MEDIUM

[UI 설정 저장소](../../../now-ui/now-js/src/lib/web/info.js)와 필드·렌더러는 필요한 동작을 전달받아 실행한다. 가져오거나 저장소를 만들 때 `globalThis.nowJS`를 등록하지 않으며, 인스턴스마다 설정과 선택 목록을 따로 보관한다. [웹 등록부](../../../now-ui/now-js/src/lib/now.web.lib.js)는 기존 전역 이름과 호출 계약을 유지하며 사이트의 현재 재정의를 조회한다.

- 최초 승인: 대화에서 작업지시자가 `nowJS.info` 설정·필드·렌더러 분리와 `local/task-now-js-global-registration` Worktree 생성을 승인했다. 기준 커밋은 `dbe38d7d1`이다.
- [REQ-041](../../../docs/prd/now-msa/ACCEPTANCE.md#req-41)·[REQ-123](../../../docs/prd/now-msa/ACCEPTANCE.md#req-123) 관련 기존 화면 동작을 대조했다. 설정은 동기 조회하고 사용 시점에 등록한다. 사이트에서 접근자를 바꾼 경우 즉시 등록 경로를 유지한다.
- 분리 범위는 UI 설정, 선택 옵션·필드, 표시 렌더러다. 다른 전역 네임스페이스와 인증·전송·저장소 설정은 변경 대상에 포함하지 않았다.

## 검증 근거

- [독립 설정 저장소](../../../now-ui/now-js/test/info-isolation.test.mjs): 기존 구현은 모듈을 가져올 때 전역을 만들어 실패했다. 수정 후 별도 저장소의 설정, 옵션, 번역·시간 표시를 다르게 공급해 각각의 결과와 전역 미등록을 확인했다.
- [사이트 재정의](../../../now-ui/now-js/test/override.test.mjs): 기존 전역 이름, 현재 메서드 조회, 이미 만든 표시 함수의 재정의 반영, 사용자 설정 접근자로 교체했을 때 지연 등록 전환을 확인했다.
