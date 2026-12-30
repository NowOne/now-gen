# 전체 관리자 등록·수정 폼 공통 적용

관리자 A2UI 컨트롤러가 입력 폼을 초기화할 때 화면별 제목과 공통 구역, 필수 표시, 화면 폭별 배치를 적용한다. 복합 위젯은 각 자식의 입력을 처리하고 사용자 추가 정보 같은 카드형 입력은 부모 대화상자 안에서 작동한다. 격리 서버의 화면 순회는 렌더링을 검사하고 저장 결과는 대표 업무에서 검증했다.

## 검증 1회차 · FINAL

사용자는 대화에서 공식 이슈 번호 없이 전체 등록·수정 폼을 같은 디자인으로 적용하고 검사한 뒤 작업 브랜치에 커밋하도록 승인했다. [계획](../../../aiworks/plans/2026_12/task_m0_a2ui-all-forms.md)의 Full HIGH 대화형 작업으로 진행했다. 브랜치는 `local/task-a2ui-all-forms`이며 기준은 `566a4467245fee4c5bb9bcf1a5ff94e7d729c61d`다.

검증 대상 커밋은 `65f9714cd53489a41f283fd1f9f82708f9f0f1da`, 트리는 `d13d27e21fce57515c88af6d51be4304af5ee064`다. 작업 트리에서 검사 후 인덱스와 후보, 커밋 차이가 없음을 확인했다. `git diff --check`와 `python -B scripts/check-docs.py`가 통과했다. `allforms-docs.log`.

### 수락 조건

| ID | 동작과 확인 결과 | 근거 |
| --- | --- | --- |
| AC-01 | 단일 트리·그리드와 복합 컨트롤러의 등록·수정 폼이 시작할 때 한 번만 연결된다. 공통 코드의 기본 필터와 부서의 상위 경로도 유지된다. | [초기화](../../../now-ui/now-js/src/a2ui/pagejs/page-controllers.js) · [화면 순회](../../../now-ui/now-js/test/js/a2ui-e2e.cjs) |
| AC-02 | 사용자 등록과 수정에서 대상명, 필수값, 유형별 초기값을 확인했다. 사용자 메타 입력은 부모 모달 안에서 사용자 식별자를 받는다. 부서 메타에도 기본 정보가 한 번만 표시된다. 공통 코드와 부서에서 데스크톱 두 열, 375px 한 열과 저장 버튼 접근을 확인했다. | [사용자와 트리](../../../now-ui/now-js/browser/pagejs.cjs) · [화면 크기별 검사](../../../now-ui/now-js/test/js/a2ui-input-modal-e2e.cjs) |
| AC-03 | 필수값 누락 시 저장을 차단한다. 사용자 선택 후 Esc에서 취소를 거절하면 입력을 유지한다. 메뉴 이동 시 편집 창과 배경을 해제한다. 공통 코드와 부서의 등록·수정·재조회, 부서 소속의 등록·수정과 비활성화를 격리 H2에서 검사했다. | [선택 창 회귀](../../../now-ui/now-js/browser/hr-dept-user.cjs) · [입력과 취소 처리](../../../now-ui/now-js/src/a2ui/components/form/input-modal.js) |

### 검사 근거

작업 트리 루트의 실행 로그를 사용했다. 브라우저 검사는 설치된 Chrome과 기존 A2UI 도구의 NODE_PATH를 사용했다.

- 최초 사용자 제목이 ‘등록’으로만 표시됐고 부서 메타 그리드에서 공통 구역이 누락됐다. 선택 창에서 돌아온 뒤 Esc를 누르면 확인창이 뜨지 않았다. `allforms-red.log`, `allforms-red-inline.log`, `allforms-red-picker.log`에서 재현했다. 연결을 공통화하고 입력 모드를 새로 열 때 초기값을 기록한 뒤 사용자·소속 검사 5건이 통과했다. `allforms-focus.log`.
- 기준선 `base-forms.log`와 최종 `pnpm.cmd --dir now-ui/now-js test`, `test:templates`의 단위 277건과 템플릿 3건이 통과했다. `build --outDir ../../build/allforms-admin`에서 카탈로그, 타입 검사와 배포 빌드를 통과했다. `allforms-final-unit.log`, `allforms-final-templates.log`, `allforms-final-build.log`.
- 공통 모달 모듈의 직접 참조가 페이지 로딩 시점에 Bootstrap을 초기화해 화면 복구 검사에서 실패했다. 페이지 해제 중임을 모달 요소에 표시하고 해제 직후 지우도록 수정했다. `node --no-warnings --test --test-isolation=none --test-force-exit --test-reporter=spec "now-ui/now-js/test/js/a2ui*.test.cjs"` 166건 통과. `allforms-contract.log`, `allforms-final-contract.log`.
- 전체 UI 브라우저 병렬 실행 중 관리자 ready 검사 시간 초과로 실행을 중단했다. 같은 검사를 `node --test --test-name-pattern="관리자 ready" now-ui/now-js/browser/lifecycle.cjs`로 분리해 통과했다. `allforms-browser.log`, `allforms-ready.log`.
- 모달이 움직이는 동안 두 입력의 y좌표가 다른 시점에 측정돼 한 번 실패했다. 애니메이션 종료 대기를 좌표 측정 앞으로 옮겼다. 열 수, 위치, 화면 넘침과 버튼 접근 단언을 모두 유지했다. `allforms-server4.log`.

- `pnpm.cmd --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership actions`의 개발 모드에서 15건이 통과했다. 미리보기 전용 1건은 개발에서 생략했다. 부서 소속 시나리오는 업무 화면을 열기 전 최초 이동이 6초를 초과해 `test:browser dev membership`으로 분리하고 2건 모두 통과했다. `test:browser preview`로 같은 6개 묶음 17건이 전부 통과했다. `allforms-related.log`, `allforms-dev-again.log`, `allforms-preview.log`.
- `python -B project-test e2e a2ui --offline`의 1건이 실패·생략 없이 통과했다. 관리자 56개 화면을 순회해 입력 요소가 생성된 49개 화면의 폼 55개에서 공통 클래스, 단일 구역, 그리드 배치를 확인했다. 서버 재시작 후 접근 제어와 재진입도 통과했다. `allforms-server5.log`, `build/test-evidence/20261226-190300-f8cb3ae9/summary.json`, `now-mvc-server/now-admin-mvc-server/build/a2ui-browser.log`, `a2ui-reopened.log`. 실행 당시 HEAD는 기준 커밋이며 후보 트리 `d13d27e21fce57515c88af6d51be4304af5ee064`에서 실행했다.

### 영향과 복구

필드와 검증기는 기존 컨트롤러가 생성한 요소를 계속 사용한다. [공통 폼 사용법](../../../docs/manual/a2ui/page.md)에 화면에서 지정할 수 있는 옵션을 기록했다. 검색과 선택은 별도 컨트롤러를 사용하며 데이터 계약과 권한 판단은 기존 업무에서 처리한다. 회귀 시 구현 커밋을 되돌리고 관리자 번들을 재빌드하면 이전 공통 코드·부서 연결 방식으로 복구할 수 있다.

### 독립 검증 결과

구현에 참여하지 않은 `/root/verify`가 2026-12-26 19:11:33~19:15:12 KST에 Windows의 격리 작업 트리에서 FINAL 1회차를 검증했다. 판정은 **PASS**다.

- 검증 전후 `git rev-parse HEAD 'HEAD^{tree}' HEAD~1`, `git diff --check HEAD~1 'HEAD^{tree}'`, 인덱스와 작업 파일 대조, 미추적 파일 검사를 직접 수행했다. 동일한 커밋과 트리에서 변경 13파일, 217줄 추가와 48줄 삭제, 대기 변경 0건을 확인했다.
- 검증자는 `node --test --test-concurrency=1 --test-force-exit now-ui/now-js/browser/hr-dept-user.cjs now-ui/now-js/browser/pagejs.cjs`를 Chrome에서 직접 실행했다. 51.196초에 5건 통과, 실패와 생략 0건, 종료 0이다. 사용자 선택 복귀와 변경 거절, 이전 소속 응답 차단, 공통 코드 재진입, 사용자 저장, 부서 트리와 메타를 확인했다.
- 기준선, 최초 실패, 수정 후 검사, 계약·빌드, 개발·미리보기, 서버, 재시작과 문서 검사 원본을 대조했다. AC-01에서 서버 편집 폼 수를 직접 집계했다. AC-02에서 모바일 좌표 검사를 유지했고 AC-03에서 페이지 해제와 사용자 취소 처리를 확인했다. 기존 저장 경로와 권한, 요청 계약이 유지되고 세 조건 모두 통과했다. 검증 결과는 위 구현 트리에 해당한다.

## 최종 승인과 로컬 통합

| 승인자 | 대상 | 버전 | 범위 | 근거 | 승인 시각 |
| --- | --- | --- | --- | --- | --- |
| 작업지시자 | 관리자 A2UI 전체 등록·수정 폼과 검증 기록 | `43a5d7224` | 최종 승인과 `local/devel` 로컬 통합 | 기준 브랜치 통합에 대한 최종 승인 요청에 대화에서 “승인”으로 응답 | 메시지의 정확한 시각은 확인할 수 없음 |

1. 독립 검증 후 승인 커밋까지의 변경은 이 보고서와 진행 현황 두 파일이다. 통합 직전 원본과 작업 브랜치에 미커밋 변경이 없었다.
2. 작업 분기 후 기준 브랜치에 로그인과 언어 설정 관련 두 커밋이 추가됐다. `b12a8b3e0`에 승인본을 병합한 커밋은 `ab4be2ae5`다. `git merge-tree`의 예상 트리와 통합 트리 `56c0958daa78cc17c7aa441a998bec6eac563001`가 일치한다. 승인한 A2UI 구현과 브라우저 검사는 동일하고 서버 테스트 두 파일과 진행 문서에서 양쪽 추가 내용을 유지했다.
3. 원본 저장소에서 `pnpm.cmd --dir now-ui/now-js test` 279건과 `test:templates` 3건을 통과했다. `build/forms-integrated-unit.log`, `build/forms-integrated-templates.log`.
4. `python -B project-test e2e a2ui --offline`가 격리 서버에서 1건 통과했다. 관리자 56개 화면 순회 중 49개 화면의 입력 폼 55개를 집계했다. 사용자별 언어 우선순위와 영어 열 제목, 선택 언어 복원, 공통 코드와 하위 부서의 등록·수정·재조회, 모바일 저장 버튼과 서버 재시작 후 접근 제한을 확인했다. `build/test-evidence/20261226-192348-354722d1/summary.json`, 관리자 빌드의 `a2ui-browser.log`, `a2ui-reopened.log`에 기록했다.
5. `pnpm.cmd --dir now-ui/now-js test:browser dev pagejs membership`에서 사용자·부서·공통 코드와 소속 처리 5건이 통과했다. 실패와 생략은 0건이다. `build/forms-integrated-browser.log`에서 확인할 수 있다.
