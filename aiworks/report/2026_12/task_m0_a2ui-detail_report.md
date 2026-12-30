# 관리자 상세보기·입력 폼 통일

상세 제목과 수정 버튼은 파란색, 등록·수정 제목과 저장 버튼은 청록색으로 표시한다. 데스크톱에서는 제목 줄 52px, 하단 버튼 33px을 사용한다. 부서의 기본 보기에는 상위 경로, 이름, 상태, 부서 ID와 기본 정보가 나온다. 동기화 필드와 메타 데이터는 ‘추가 정보’에 모으고 등록·수정 기록은 ‘변경 이력’에 배치했다. 입력 폼은 기존 필수값과 저장 방식을 사용한다.

## 검증 1회차 · FINAL

### 1. 대상과 독립성

공식 번호 없는 내부 작업으로 사용자 대화에서 간소화한 상세보기와 청록색 등록·수정 폼, 검증과 작업 브랜치 커밋을 승인받았다. [적용 계획](../../../aiworks/plans/2026_12/task_m0_a2ui-detail.md)에 따라 Full HIGH 대화형으로 수행했다. 기준 커밋은 `0ea720b015890903510bb09159464429bf356ae5`, 브랜치는 `local/task-a2ui-detail`이다.

구현 커밋은 `382dc9d8d775ec87c4353c72192692febc78fe55`, 트리는 `c09f23a0f4e0fec6794c1886efcf422732b0dca9`다. `git rev-parse HEAD 'HEAD^{tree}' HEAD~2`로 확인한 분기점과 계획의 기준이 일치했다. 격리 작업 트리는 `D:/nowworks/wt/task-a2ui-detail/now-msa`다.

구현에 참여하지 않은 `/root/verify`가 2026-12-26 20:52:42부터 20:56:53까지 한국 시간 기준으로 검사했다. 시작과 종료에 분기점부터 19개 파일, 656줄 추가와 93줄 삭제를 대조했다. `git diff --check`, `git diff --cached --quiet`와 작업 파일 대조는 모두 종료 0이었다. 두 시점에 같은 HEAD와 트리를 확인했고 미추적 파일과 미커밋 변경은 0건이었다.

### 2. 수락 조건별 확인

| ID | 관찰 결과 | 확인 위치 |
| --- | --- | --- |
| AC-01 | 관리자 56개 화면을 열었다. 조회 필드가 있는 52개 화면의 상세 폼 62개에서 기본 정보 영역이 한 번씩 생성되고 그리드가 적용됨을 확인했다. 49개 화면의 입력 폼 55개에서도 같은 초기화와 배치 검사가 통과했다. 읽기 전용 소속 사용자 조회와 수정이 비활성화된 행에서는 수정 버튼을 숨겼다. 재조회와 화면 재진입 시 현재 항목의 정보만 표시했다. | [상세보기](../../../now-ui/now-js/src/a2ui/components/form/detail-modal.js) · [화면 전체 순회](../../../now-ui/now-js/test/js/a2ui-e2e.cjs) · [소속 사용자 검사](../../../now-ui/now-js/browser/hr-dept-user.cjs) |
| AC-02 | 이름과 상태, 키는 기존 상세 템플릿의 값으로 채웠다. 부서 상세에서 상위 조직명을 확인했고 소속 사용자와 하위 부서 목록은 표시하지 않았다. 부가 필드를 한곳으로 모으고 변경 이력은 조회마다 접었다. 읽기 전용 정보와 별도 소속 화면의 사용자 선택이 유지됐다. | [부서 어댑터](../../../now-ui/now-js/src/a2ui/adapters/hr-dept.js) · [공통 코드, 부서와 사용자](../../../now-ui/now-js/browser/pagejs.cjs) |
| AC-03 | 격리 DB에서 공통 코드와 부서를 등록한 다음 상세보기에서 수정으로 전환하고 저장 후 두 항목을 재조회했다. 제목 높이와 버튼 크기, 밝은 파란색과 청록색 구분, 375px에서 한 열 배치와 가로 넘침 여부, 저장 버튼 접근을 검사했다. | [서버 검사](../../../now-ui/now-js/test/js/a2ui-input-modal-e2e.cjs) · [공통 크기와 배색](../../../now-ui/now-js/src/a2ui/components/form/record-modal.css) |

### 3. 실행과 회귀 비교

실행 기록은 격리된 작업 트리를 기준으로 한다. Node 26.15.0과 pnpm 10.34.10, Chrome을 사용했다. 서버 실행 당시 HEAD는 실패 테스트를 고정한 첫 커밋이다. 실행 전후에 인덱스와 작업 파일을 후보 트리에 대조했다.

- `python -B scripts/worktree.py ui --install` 기준선에서 단위 279건, 템플릿 3건과 번들 통과. 원본은 `detail-base.log`다. 최초 사용자 상세의 대표 이름을 찾을 수 없고 공통 코드의 요약 구역은 0건이었다. `detail-red.log`, `detail-red-all.log`에서 확인했다.
- 첫 화면 검사에서 갱신 요청이 완료되기 전에 이전 제목이 표시됐다. 응답의 새 이름까지 기다린 다음 같은 단언으로 재검증했다. 격리 서버의 첫 상세 → 수정 확인에서는 모바일로 전환하고 닫은 메뉴의 수정 항목을 직접 누르면 카탈로그가 수신을 거부했다. `detail-e2e1.log`부터 `detail-e2e4.log`와 브라우저 동작 추적에서 닫기 완료 후에도 수정 창이 열리지 않는 현상을 확인했다. [기존 동작 검증](../../../now-ui/now-js/src/a2ui/catalog/crud.actions.js)에서 허용한 행 메뉴와 해당 행의 단일 수정 버튼을 확인하도록 바꿨다. `detail-e2e5.log`부터 수정·저장·재조회가 통과했다.
- 클립보드 성공과 접근 거부, 닫기·재조회, 수정 비활성화 재현을 추가했다. `detail-done-focus.log`에서는 비활성 행에서 편집 버튼이 한 개 보였다. 기존 행에서 사용 가능한 경우에만 편집 버튼을 푸터에 붙여 `detail-guarded.log`에서 5건이 통과했다.
- `pnpm.cmd --dir now-ui/now-js test`, `test:templates`는 279건·3건 통과했다. 카탈로그 검사, 타입 검사와 Vite 빌드를 완료했다. A2UI 계약 검사는 `node --no-warnings --test --test-isolation=none --test-force-exit --test-reporter=spec "now-ui/now-js/test/js/a2ui*.test.cjs"`로 166건 실행했다. 원본은 `detail-latest-unit.log`, `detail-latest-templates.log`, `detail-release-build.log`, `detail-release-contract.log`다.
- `pnpm.cmd --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership ported`의 개발 환경에서 16건을 통과했다. 배포 미리보기 전용 재진입 검사 1건을 미리보기에서 실행해 17건 모두 통과했다. 테스트별 원본은 `detail-fresh-consumers.log`에 있다. 마지막 수정 버튼 표시와 코드 복사 검사는 `node --test --test-concurrency=1 --test-force-exit now-ui/now-js/browser/hr-dept-user.cjs now-ui/now-js/browser/pagejs.cjs`로 실행했다.
- 품질 도메인 범위 검사에서 등록한 Java 모듈은 없었다. UI·A2UI 계약, 서버 배포와 관리자 화면을 별도로 실행했다. 문서 1차 검사의 오류 수는 `detail-docs-initial.log`에서 0건이었다.
- `python -B project-test e2e a2ui --offline`으로 격리된 H2에서 실행했다. `detail-H2-final.log`와 `build/test-evidence/20261226-204541-4201158d/summary.json`에 통과 1건, 실패와 미실행 0건을 기록했다. `now-mvc-server/now-admin-mvc-server/build/a2ui-browser.log`에서 화면 56개와 오류 목록 0건, `DETAILS`와 `EDITORS`의 각 위젯 수를 집계했다. 재시작 후 목록과 접근 제한은 `a2ui-reopened.log`에서 확인했다. 데스크톱과 모바일의 실제 화면은 같은 폴더에 `grid-detail-*`, `tree-detail-*`, `code-add-*`, `dept-edit-*` PNG로 남겼다.
- 계획과 실패 사례 커밋은 `5f2a2368e`다. 커밋 직전 `git write-tree`로 고정한 트리와 구현 커밋의 트리가 같았다. 기준부터 후보까지 `git diff --check`를 실행했다. 인덱스와 작업 파일에도 차이가 없었다.

대표 업무는 데스크톱 1280×800과 모바일 375×667에서 확인했다. 데스크톱에서 제목과 단추 높이는 각각 52px과 33px이었다. 모바일에서는 복사 버튼이 키와 같은 줄에 있었고 상세 항목이 한 열로 바뀌었다.

### 4. 결함과 재검증

모바일 수정 전환과 비활성 항목의 수정 버튼은 위 회귀 검사에서 수정 후 통과했다. 최종 후보의 첫 서버 검사에서 공통 코드와 부서 저장은 통과했으나 관리자 화면 전환 중 `/adm`에서 `Ajax 오류 undefined`가 1회 기록됐다. 원본은 `detail-candidate-server.log`와 `detail-failure-browser.log`다. 같은 트리를 단독으로 재실행할 때 기존 오류 단언과 전체 검사, 재시작 검사가 모두 통과했다. 일시적 오류의 원인은 특정하지 못했다.

### 5. 적용 범위와 복구

[A2UI 시작 경로](../../../now-ui/now-js/src/a2ui/pagejs/page-controllers.js)에서 기존 초기화 뒤 상세와 입력 폼에만 공통 배치를 연결한다. 기존 값 요소를 재배치하므로 텍스트 변환과 HTML 정제, 필드 설정을 재사용한다. 수정 권한과 저장 요청은 기존 행 메뉴와 검증기가 처리한다. 회귀가 생기면 구현 커밋을 되돌리고 관리자 번들을 다시 빌드해 등록·수정 폼만 연결하던 이전 버전으로 복원한다. 전체 순회에서 폼의 생성과 배치를 대조하고 실제 수정과 저장은 대표 업무에 한해 검사했다.

### 6. 회차 판정

- 검증 HEAD `382dc9d8d775ec87c4353c72192692febc78fe55` · 트리 `c09f23a0f4e0fec6794c1886efcf422732b0dca9`
- 판정 PASS

독립 검증자가 AC-01부터 AC-03까지 모두 통과로 판정했다. 기존 단언, 원본 실행 기록과 서버 화면 캡처를 대조하고 상세와 입력 폼 수를 직접 집계했다. 위 브라우저 핵심 검사를 독립 실행해 33.317초에 5건 모두 통과했고 실패·생략은 0건, 종료 코드는 0이었다. 공통 코드 수정 및 재조회와 비활성 행의 수정 차단, 부서별 소속 전환과 지연 응답 차단, 읽기 전용 사용자 상세와 선택 복귀를 포함한다. 개발 환경에서 생략한 조건은 `scripts/test/nowjs-page-bundle.test.cjs`와 배포 미리보기 원본으로 대조했다.

## 최종 승인과 로컬 통합

작업지시자가 대화에서 보고서 커밋 `01083ca95`를 최종 승인하고 `local/devel` 통합을 요청했다. 검증한 구현 커밋 이후의 변경은 결과보고서와 진행 현황 두 파일이다. 원본 저장소에서 `9266a3e14`와 승인본을 병합해 `46484d5a0`를 만들었다. 분기점부터 각 부모까지의 변경을 반대편 부모부터 병합 결과까지의 `git diff --binary --no-renames`와 대조해 양쪽 모두 바이트 단위로 일치함을 확인했다.

분기 후 들어온 카탈로그 내보내기와 화면 번들 수집 최적화의 영향을 확인하기 위해 통합본에서 `python -B scripts/worktree.py ui`를 실행했다. 단위 279건과 템플릿 3건, 카탈로그 대조, 타입 검사, Vite 빌드가 통과했다. A2UI 계약 검사 166건도 통과했다. 첫 브라우저 실행에서 부서별 사용자 화면을 열기 전 초기 페이지의 네트워크 대기가 6초를 초과했다. 같은 코드와 시간 제한으로 브라우저 검사를 단독 재실행해 공통 코드·부서·사용자 5건이 모두 통과했다. 원본은 저장소 루트의 `build/detail-merge-ui.log`, `build/detail-merge-browser.log`, `build/detail-merge-browser-retry.log`, `build/detail-merge-contracts.log`에 있다. 이전 격리 서버 검사는 병합 결과의 폼 코드와 서버 계약이 승인본과 같아 3절의 결과를 재사용했다.
