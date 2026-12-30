# 부서 사용자 화면의 구조·타입·회귀 안내 — Light / MEDIUM

부서 사용자 화면은 구조를 재배치하지 않고, 등록부에서 페이지·Express·공유 어댑터로 바로 이동하는 경로를 문서화했다. `membership` 어댑터에 실제 사용 범위의 타입 검사와 재방문 회귀 테스트를 추가했다. 화면 동작, 뷰 ID, 공개 API와 빌드 방식은 그대로다.

- 내부 작업: `now-js-membership` · 기준 `7384df6d1`
- 작업 브랜치: `local/task-now-js-membership`
- 최초 승인: 사용자가 화면 변경 경로·국소 타입 검사·기존 회귀 검토 범위와 새 Worktree 생성을 승인했다.
- 최종 승인 대기. 커밋·통합·원격 반영은 하지 않았다.

## 수락 조건과 결과

| 조건 | 반영 | 결과 |
|---|---|---|
| AC-01 · 변경 경로 | [페이지 작성 가이드](../../../docs/manual/a2ui/page.md)에서 `admin/adminHrDeptUser` 등록부, 페이지 정의·Express·공유 MembershipPage·어댑터와 테스트의 위치를 연결 | 문서 검사 오류 0 |
| AC-02 · 타입 경계 | `membership.js`에 `@ts-check` 적용. 로컬 `membership-context.d.ts`는 실제 `CmWubTree`·`CmDataTable`·`CmViewModal` 및 요청 수명 계약을 재사용 | `tsc --noEmit`과 Vite 빌드 통과, 코드 리뷰 PASS |
| AC-03 · 동작 보존 | `ctx.requests.begin('JOB')`의 기존 수명 규칙은 유지하면서 이전 보기의 직무 응답이 재방문 후 보기에 반영되지 않음을 명시 | 관련 브라우저 8건, UI 단위 273건, 템플릿 3건 통과 |
| AC-04 · 공유 소비자 | `hr-dept-user`, `hr-group-user`, `hr-vugroup-user`의 기존 경로별 필드·동작 검사를 유지 | 부서 전환·지연 목록 응답·공유 화면 회귀 통과. 실제 서버 전체 E2E는 미실행 |

## 동작·계약 검토

- `MembershipPage`는 선택한 트리의 `oid`를 조회 조건과 신규 소속의 `groupOid`로 전달한다.
- 어댑터의 `ctx.requests.cancel`로 그룹 변경 시 기존 목록·상세 조회를 무효화하고, `ctx.signal`로 사용자 상세 클릭을 정리한다.
- DOM 타입 단언은 `createCompound`의 대상 검증, 위임 이벤트의 `currentTarget`, `select` 요소 계약에 근거한다. `any`와 새 런타임 분기를 추가하지 않았다.
- 기존 부서 A→B, 지연 목록 응답 및 그룹별 필드 검사가 있어 중복 테스트는 추가하지 않았다.

### 추가 테스트의 기준 결과

`A2UI 부서별 사용자 재방문 시 이전 화면의 직무 응답을 폐기한다`는 기존 구현에서도 통과하는 **기존 동작 보존 테스트**다. 버그 수정의 RED가 아니며, 별도로 확인한 기존 수명 계약을 회귀에서 보호한다. 기존 구현에서 새 테스트만 실행한 결과 1/1 통과했다.

구현자 초기 기준 실행은 기본 Chromium 미설치로 1통과/2실패했고, Chrome 지정 실행은 러너 자식 정리 문제가 있었다. 최종 후보에서 같은 Chrome·Playwright 환경으로 8/8 재실행했다. 초기 기준의 환경 실패를 기능 성공으로 집계하지 않는다.

## 최종 검증

모두 최종 `membership.js`와 신규 타입 선언이 포함된 후보에서 확인했다.

| 검사 | 결과 | 원본 |
|---|---|---|
| `python -B scripts/worktree.py ui` | 종료 0. 단위 273/273, 템플릿 3/3, 카탈로그·tsc·Vite build 통과 | `%LOCALAPPDATA%/Temp/opencode/membership-ui-restored.log` |
| 관련 브라우저 8건 | 종료 0. 8/8, 실패·건너뜀 0 | `%LOCALAPPDATA%/Temp/opencode/membership-focused-restored.log` |
| `python -B scripts/check-docs.py` (`PYTHONPATH`에 기존 `build/docs-tools` 지정) | 종료 0, 문서 오류 0 | 직접 실행 결과 |
| `git diff --check` | 종료 0 | 직접 실행 결과 |
| 코드 리뷰 | PASS. 실제 compound 타입, DOM 단언, 동작 순서 및 테스트 보존 목적 확인. `any` 없음 | 독립 검토 `ses_d50162742ffef5Vof3QX1xJLeO` |

브라우저 명령은 `NODE_PATH`를 기존 Playwright 설치 경로로, `CHROME_PATH`를 `C:/Program Files/Google/Chrome/Application/chrome.exe`로 설정했다.

```powershell
node --test --test-isolation=none --test-force-exit '--test-name-pattern=A2UI 부서별 사용자|부서 전환|부서 변경과 신규 등록|이전 부서 연결|트리 연결|17개' scripts/test/nowjs-grid.test.cjs now-ui/now-js/browser/hr-dept-user.cjs now-ui/now-js/test/js/a2ui-integrity.test.cjs now-ui/now-js/test/js/a2ui-binding.test.cjs
```

## 미검증과 한계

- 실제 관리자 서버의 전체 56화면 E2E는 실행하지 않았다. 타입·DOM 테스트 및 브라우저 대역과 기존 로컬 회귀는 통과했다.
- `MembershipContext`는 모든 화면의 공용 완전 타입이 아니라 이 어댑터가 사용하는 기능만 선언한다. 다른 어댑터로 범위를 넓힐 때는 각각의 실제 사용 계약을 확인한다.
- 독립 리뷰 중 타입 변경 복원 과정을 다시 대조해 최종 후보에 포함됨을 확인하고 전체 표준 검사와 브라우저 검사를 다시 수행했다.
- REQ-041의 전체 완료 판정은 변경하지 않는다. 이 결과는 화면 탐색성과 보존 테스트 개선에 한정한다.
- Graphify는 아래 통합 시 한 번 갱신했다.

## 로컬 통합

2026-12-26 승인으로 구현 커밋 `56bdef156`을 `local/devel`에 fast-forward 통합했다. `node --test now-ui/now-js/test/a2ui.test.mjs now-ui/now-js/test/page-bundle.test.mjs`를 원본에서 실행해 7/7 통과했다. `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`도 성공했다. 원격 push·Worktree 삭제는 하지 않았다.

승인 — 2026-12-26 작업지시자가 검증 결과에 대한 “승인”을 확인했다. 로컬 통합 결과는 아래에 기록한다.
