# A2UI 공통 입력 모달 · 공통 코드와 부서

공통 코드와 부서의 등록·수정 모달에 대상명, 필수 표시, 데스크톱 두 열과 모바일 한 열을 적용했다. 부서 ID는 수정 시 읽기 전용이며 상위 경로는 현재 트리에서 읽는다. 코드 유형은 검색 조건에서 이어받는다. 테스트용 H2에서 두 화면의 저장과 재조회를 확인했다. 검증 범위는 [작업 계획](../../../aiworks/plans/2026_12/task_m0_a2ui-input-form.md)의 두 화면이다.

## 검증 1회차 · FINAL

- 대상은 사용자 대화에서 번호 없는 내부 작업으로 승인한 now-msa의 공통 코드와 부서 등록·수정, 공용화, 검사와 작업 브랜치 커밋이다. Full HIGH 대화형으로 진행했다. 작업 브랜치는 `local/task-a2ui-input-form`이다.
- 기준 커밋은 `b0638d7914a26c937c1db656050cbc8e07f1e1aa`이다. 계획과 프로젝트 규칙은 검증 커밋에서 대조한다.
- 검증 HEAD 260760315fd7f804a86460d32acdc2c7c1908f98 · 트리 0243646bd5c222eaecbf348cdb1f50b1738f3e5e

### 수락 조건과 회귀

| ID | 확인한 결과 | 근거 |
| --- | --- | --- |
| AC-01 | 두 업무 어댑터만 선택해서 사용한다. 그리드와 트리가 만든 실제 필드와 검증기, 저장 콜백을 재사용한다. 부서 메타와 사용자 폼 회귀를 대조했다. | [공통 모달](../../../now-ui/now-js/src/a2ui/components/form/input-modal.js) · [어댑터 사용법](../../../docs/manual/a2ui/page.md) |
| AC-02 | 두 화면의 등록·수정 제목과 ID 동작을 확인했다. 1280px에서 두 열, 375px에서 한 열로 배치하고 저장 버튼에 접근했다. | [화면 동작](../../../now-ui/now-js/browser/pagejs.cjs) · [실서버 레이아웃 검사](../../../now-ui/now-js/test/js/a2ui-input-modal-e2e.cjs) |
| AC-03 | 필수값 누락 시 저장을 막고, 취소 확인에서 계속 입력하면 작성값을 보존했다. 격리한 H2에서 공통 코드와 하위 부서를 등록하고 수정한 값을 각각 목록과 재방문한 트리에서 확인했다. | [관리자 E2E](../../../now-ui/now-js/test/js/a2ui-e2e.cjs) |

### 검사 요약

Windows에서 변경 전후 같은 Worktree를 사용했다. 원본 로그 경로는 작업 폴더 기준이다.

- `python -B scripts/worktree.py ui` 기준선과 후보 모두 단위 277건, 템플릿 3건 통과. 카탈로그와 타입 검사, Vite 빌드 성공. `ui-baseline.log`, `forms-final-ui.log`. `scripts/quality/checks.py`의 Vitest 파서는 이 패키지의 Node 테스트 출력을 인식하지 못해 일반 실행 결과로 확인했다.
- `pnpm.cmd --dir now-ui/now-js test:browser dev pagejs` 변경 전 공통 코드·부서 제목 2건 실패. 변경 후 개발 및 배포 미리보기 각각 3건 통과. `forms-red.log`, `checked-pagejs.log`.
- `pnpm.cmd --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership` 개발 13건 통과, 미리보기 전용 재진입 검사 1건 생략. 미리보기 14건 통과. `forms-browser.log`.
- `python -B project-test e2e a2ui --offline` 서버 1건 통과. 관리자 56개 화면, 등록·수정·저장·재조회, 모바일 배치, 서버 재기동까지 확인했다. 앞선 검사에서 필수 유형을 비우거나 첫 페이지에서만 생성 항목을 찾던 테스트를 고쳤다. 원본은 `build/test-evidence/20261226-175232-d65e0f8c/summary.json`, `now-mvc-server/now-admin-mvc-server/build/a2ui-browser.log`와 같은 폴더의 `code-add-*.png`, `dept-edit-*.png`다.
- `python -B scripts/worktree.py gradle :now-cm:now-cm-webui:buildNowJsAdmin --offline --rerun-tasks` 성공. `forms-admin-rerun.log`. `python -B scripts/check-docs.py` 오류 0건. `forms-doc2.log`.
- 공통 스타일은 지정한 모달 아래에만 적용한다. 두 어댑터의 연결을 해제하면 기존 형태로 돌아간다. 별도 스키마 변경과 운영 데이터 이관이 필요하지 않다.

### 독립 검증과 승인

- 구현에 참여하지 않은 `/root/verify` 세션이 2026-12-26 17:57~17:58 KST에 별도 Worktree에서 FINAL 1회차를 수행했다. 프로젝트 검증 규칙과 승인된 시안의 필수값·읽기 전용·피드백·경로 및 사용자 범위를 대조했다.
- 검증자는 시작과 종료 시점의 HEAD·인덱스·작업 트리 일치, 13개 파일의 전체 변경, `git diff --check`, 기존 단언과 영향 범위를 대조했다. 개발 브라우저의 pagejs 3건을 독립적으로 다시 실행해 종료 코드 0, 실패와 생략 0건을 확인했다. 나머지는 앞의 원본 실행 기록을 직접 확인했다. 서버 실행 당시 작업 브랜치의 부모 커밋이 요약에 기록되어 있어 새 두 시나리오의 실행 출력과 실제 후보 테스트를 대조했다.
- 판정 PASS

## 최종 승인과 로컬 통합

| 승인자 | 대상 | 버전 | 범위 | 근거 | 승인 시각 |
| --- | --- | --- | --- | --- | --- |
| 작업지시자 | 공통 코드와 부서의 A2UI 등록·수정 모달 및 검증 보고서 | `ce7cbcfbc` | 최종 승인과 `local/devel` 로컬 통합 | 이 작업의 사용자 대화 원문 “최종 승인할게. local/devel에 통합해 줘.” | 대화 메시지의 정확한 시각은 확인할 수 없음 |

1. 승인 직전 구현 커밋과 보고서 커밋을 비교했다. 검증 후 차이는 결과보고서와 진행 현황 두 파일이다. `local/devel`은 작업 기준과 일치했고 양쪽 작업 트리가 깨끗했다.
2. `git merge --ff-only ce7cbcfbc`로 통합했다. 통합 직후 트리 `9f357c7e2851bd6abc1817de994c89cb38b9aca5`가 승인된 트리와 일치했다.
3. 원본 저장소에서 `pnpm.cmd --dir now-ui/now-js test:browser dev pagejs`를 실행해 공통 코드와 부서, 사용자 브라우저 검사 3건이 통과했다. 실패와 생략은 0건이다. `python -B scripts/worktree.py gradle :now-cm:now-cm-webui:buildNowJsAdmin --offline --rerun-tasks`로 관리자 번들을 다시 빌드했고 두 태스크가 모두 실행됐다. 실행 기록은 원본의 `build/a2ui-input-integration-browser.log`와 `build/a2ui-input-integration-build.log`에 있다.
