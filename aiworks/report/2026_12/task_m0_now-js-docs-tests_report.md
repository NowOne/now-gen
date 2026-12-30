# now-js 문서·테스트 현행화 — Light / MEDIUM

관리자 화면은 제목과 도구 모음 없이 본문과 대화상자를 표시한다는 현재 동작에 맞춰 문서와 브라우저 검사를 수정했다. 전역 이름, 검증 모듈 번들, UI 클래스 계층과 A2UI 어댑터 예제도 현재 소스 기준으로 맞췄다. 프로덕션 소스, 공개 API, 빌드 설정과 데이터 계약은 변경하지 않았다.

- 검증: 개발·배포 미리보기와 실제 관리자 서버 56개 화면 E2E를 모두 통과했다.
- 승인·통합: 2026-12-26 작업지시자가 최초 결과와 후속 테스트 보정을 각각 최종 승인하고 로컬 통합했다. 원격 반영과 Worktree 정리는 하지 않았다.

## 작업 범위

- 작업 ID: `now-js-docs-tests` · 기준 `ef20522ae42e32769187164e502ba7e0ad8323b3`
- 작업 브랜치: `local/task-now-js-docs-tests`
- 최초 승인: 작업지시자가 문서·테스트만 수정하는 Light/MEDIUM 범위, 전용 Worktree, Node·브라우저·문서 검증과 단계 커밋을 승인했다.
- 위험도: 공유 브라우저 기대값과 여러 현행 개발 문서를 바꾸지만 운영 동작에는 영향이 없어 Light / MEDIUM으로 판정했다. 명시적 독립 검증 요청은 없었다.

## 수락 조건과 결과

| 조건 | 변경 위치와 기대값 | 결과 |
|---|---|---|
| AC-01 · 관리자 제목 제거 반영 | [페이지 가이드](../../../docs/manual/a2ui/page.md)는 도구 모음이 있는 관리자 화면에서 제목·도구 모음을 제외하고 본문·대화상자만 표시한다고 설명한다. [브라우저 검사](../../../scripts/test/nowjs-a2ui.test.cjs)는 JSON 적용 완료 후 제목 텍스트가 없고 본문이 남는지 확인한다. | 기존 검사는 `Express test` 제목을 기다려 시간 초과로 실패했다. 수정 후 대상 1/1, 개발 미리보기 12/12·생략 1, 배포 미리보기 13/13 통과 |
| AC-02 · 현재 구조와 예제 일치 | [WebUI 구조](../../../docs/architecture/webui.md)와 [생성 흐름](../../../docs/flows/webui.md)에 `window.nowJS`, `CmRemoteUI → CmRead`, `CmWubTree`, `nowjs.min.js` 검증 모듈과 `wubtree-options.js`를 반영한다. [커스텀](../../../docs/manual/webui/customize.md)과 [화면 구축](../../../docs/manual/webui/build-screen.md) 예제는 현재 경로, Express 모달, `ctx.createGrid`·`ctx.start`·`onClick`을 사용한다. | 문서 검사 `pages=236`, `links=6518`, `errors=0` |
| AC-03 · 회귀 없음 | 프로덕션 파일을 바꾸지 않고 UI 단위·템플릿·타입·빌드와 문서/도구 회귀를 유지한다. | UI 단위 273/273, 템플릿 3/3, 카탈로그·tsc·Vite build와 `check_workflow` 237/237 통과 |
| AC-04 · Full A2UI | `a2ui-isolation.test.cjs`는 JSDoc과 실행 import를 구분하고, 저장·복원 E2E는 관리자 공통 제목 부재를 확인한다. 독립 Studio 제목은 유지한다. | JS·Chrome 164/164, Spring A2UI 48/48, 실제 화면 `BROWSER 56 []` 통과 |

## 구현 검토

- 제목 제거는 모든 JSON 화면의 제목을 무조건 삭제한다는 뜻이 아니다. `bind.js`의 현재 조건인 **도구 모음이 있는 관리자 화면**으로 문서 범위를 한정했다.
- 브라우저 검사는 제목 부재만 즉시 확인하지 않고 `[role=status]`의 `적용했습니다.`를 먼저 기다린다. 이후 `a2ui-basic-text`가 0개이고 surface에 자식이 남는지 함께 확인해 적용 전 통과나 본문 삭제를 성공으로 오인하지 않는다.
- Core 격리 검사는 블록·줄 주석을 제외한 실행 코드의 import만 확인한다. `membership-context.js`라는 JSDoc 타입 경로를 존재하지 않는 실행 파일로 오인하지 않는다.
- 저장·복원 E2E는 `a2ui-basic-text` 제목 부재와 기존 JSON·이력·권한·본문 검증을 함께 유지한다. 복원은 `pageinfo`의 revision·저장 JSON과 그리드를, 재로드는 편집기의 저장 JSON과 트리를 대조한다. `공통 코드`처럼 업무 그리드 라벨과 같은 문자열은 공통 제목 부재 판정에 사용하지 않는다.
- 예제는 현재 `cms-content-actions.js`, `hr-dept.js`, `page-events.js`의 공개 사용 방식을 따른다. 별도 Thymeleaf 화면이나 jQuery 이벤트 등록은 추가하지 않는다.
- 최종 diff에서 테스트의 기존 오류·CSP 위반 단언과 JSON 검증은 유지했으며, 문서 이력과 historical 자료는 바꾸지 않았다.

## 검증 근거

모두 기준 커밋에서 만든 전용 Worktree에서 실행했다. `NODE_PATH`는 기존 `build/a2ui-tools/node_modules`, `CHROME_PATH`는 설치된 Chrome, 문서 검사의 `PYTHONPATH`는 기존 `build/docs-tools`로 지정했다.

| 명령 | 종료 코드와 관찰 결과 |
|---|---|
| `python -B scripts/worktree.py ui --install` | 변경 전 종료 0. 단위 273/273, 템플릿 3/3, 카탈로그·tsc·Vite build 통과 |
| `python -B scripts/check-docs.py` | 변경 전 종료 0, 문서 오류 0. 첫 실행은 `graphql` 모듈 경로 누락이어서 기존 문서 도구를 `PYTHONPATH`에 지정해 재실행 |
| `pnpm --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership` | 변경 전 개발 검사 11/12 통과·1 실패·1 생략. 실패는 제목 대기 시간 초과. 배포 검사는 진행하지 않음 |
| 대상 Express 브라우저 검사 | 변경 전 1/1 실패: `getByText('Express test')` 시간 초과. 수정 후 1/1 통과 |
| `python -B scripts/worktree.py ui` | 최종 종료 0. 단위 273/273, 템플릿 3/3, 카탈로그·tsc·Vite build 통과 |
| 최종 영향 브라우저 검사 | 종료 0. 개발 12/12·생략 1, 배포 13/13·생략 0. 기존 개발 전용 생략은 배포에서 실행돼 통과 |
| `python -B scripts/check-docs.py` | 최종 종료 0, `pages=236 links=6518 errors=0` |
| `python -B scripts/check_workflow.py --base ef20522ae42e32769187164e502ba7e0ad8323b3` | 종료 0. selector 7, runner 22, workflow 13, contracts 10, quality 127, reports 58, 총 237건 OK. 문서 검사 오류 0 |
| `git diff --check` | 종료 0, 공백 오류 없음 |
| 최종 코드 리뷰 | PASS. 구현 미참여 검토자 `ses_d4f786cc6ffeq237VUfUoMUy5O`가 제목 제거 조건, 문서·예제의 소스 일치, 테스트 단언 유지와 범위를 확인 |
| `node --test now-ui/now-js/test/js/a2ui-isolation.test.cjs` | 수정 전 1/1 실패: JSDoc `membership-context.js`를 실행 import로 오인. 주석 제외 후 1/1 통과 |
| `A2uiBrowserTest` 단독 검사 | 저장 화면 제목 기대값 수정 전 시간 초과와 동명 라벨 오인을 확인. 최종 1/1, 실패·오류·생략 0 |
| `./scripts/test-a2ui.ps1 -Full -Offline` | 최초 JS 163/164로 중단. 격리 수정 후 JS 164/164였으나 서버 48건 중 1건 실패. 저장·복원 기대값 보정 후 최종 JS 164/164, Spring 48/48, `BROWSER 56 []` |
| 변경 4개 파일 `node --check`와 `git diff --check` | 모두 종료 0 |
| 후속 코드 리뷰 | PASS. 검토자 `ses_d4f786cc6ffeq237VUfUoMUy5O`의 복원·재로드 검증 약화 지적을 반영해 `pageinfo` revision·저장 JSON·그리드와 편집기 저장 JSON·트리 대조를 보강한 뒤 재검토 PASS |

`project-test changed --plan`은 공유 `scripts/test/` 경로 변경 때문에 전 도메인 품질과 HR·CMS·A2UI 서버 검사를 추천했다. 실제 변경은 프로덕션·실행기 계약이 아닌 브라우저 기대값과 문서이므로 최초에는 Light 범위의 영향 검사와 `check_workflow` runner 검사를 선택했다. 후속 승인으로 Full A2UI의 Java·실제 서버 E2E까지 실행해 모두 통과했다.

Graphify는 테스트·문서만 변경하고 프로덕션 구조가 그대로이므로 갱신을 생략한다. PRD 기능 동작과 완료 판정은 바뀌지 않아 PRD 상태도 변경하지 않았다.

## 승인과 로컬 통합

- 최초 승인 — 작업지시자가 문서·테스트 현행화와 검증 범위를 승인했다.
- 최종 승인 — 2026-12-26 작업지시자가 `ff77bdcf90ad54f2845df0bed5f03aa40d5dfc1c`의 결과에 “승인 및 로컬 통합”으로 승인했다.
- 로컬 통합 — 원본 저장소 `local/devel`을 `ef20522ae`에서 `ff77bdcf9`로 fast-forward했다. 통합 트리 `c490c7ded337c8d0a5d9b4a0f81c13fca3fda861`은 검증 후보와 일치한다.
- 통합 스모크 — Node 검사 7/7과 문서 검사 오류 0을 확인했다. 브라우저 대상 검사는 다른 Node 검사와 병렬 실행할 때 초기 `page.goto`가 6초로 시간 초과했고, 종료 후 같은 명령을 단독 재실행해 1/1 통과했다.
- 원격 반영·Worktree 정리 — 승인 범위에 없으므로 수행하지 않았다. `local/task-now-js-docs-tests`와 해당 Worktree는 유지한다.

## 후속 Full E2E 승인

- 추가 승인 — 작업지시자가 JSDoc과 실행 import를 구분하는 테스트 수정, Full 재실행, 결과 기록·커밋·로컬 통합을 승인했다.
- 재개 기준 — 기존 Worktree를 `6cc365ea4`로 fast-forward한 뒤 같은 보고서에 후속 변경을 누적한다.
- 후속 결과 — 테스트 4개 파일만 변경했고 Full A2UI 164건과 Spring 48건, 실제 관리자 56개 화면이 모두 통과했다.
- 후속 최종 승인 — 2026-12-26 작업지시자가 `e0bddb1118062f02de4862fafc6ee5a574334c2b`의 결과를 승인했다.
- 후속 로컬 통합 — 작업지시자의 “통합” 승인으로 원본 저장소 `local/devel`을 `6cc365ea4`에서 `e0bddb111`로 fast-forward했다. 통합 트리 `afb161c85a5d087817e8fd7c2c5c174382bb654b`은 최종 검증 후보와 일치한다.
- 후속 통합 스모크 — 격리 검사 1/1과 `A2uiBrowserTest` 1/1이 통과했다. 실패·오류·생략 0이다.
- 후속 원격 반영·Worktree 정리 — 수행하지 않았으며 기존 Worktree는 유지한다.
