---
mode: INTERACTIVE
---

# now-js 관리자 언어 선택과 A2UI 브라우저 회귀

사용자가 이슈 연결 없이 현재 `local/devel`에서 소스·문서·테스트 수정과 검증, 로컬 커밋을 승인했다. 기준은 `a3b8021bd`다. 모든 관리자 화면이 초기화 코드를 사용하므로 Full · HIGH로 진행한다.

| ID | 재현과 기대 결과 | 구현과 검사 |
|---|---|---|
| AC-01 | 세션 선택을 우선하고 브라우저가 ko 또는 한국어 지역 태그이면 한국어로 시작한다. 다른 언어는 영어로 시작한다. | web/i18n.js의 초기 언어 판정, test/i18n.test.mjs와 Chrome에서 검증 |
| AC-02 | 같은 언어 버튼을 다시 눌러도 선택은 저장하고 본문과 입력값을 유지한다. 실제 전환은 번역 설정 등록 후 본문을 한 번 갱신한다. | 클릭 처리에서 현재 언어와 비교하고 scripts/test/nowjs-i18n.test.cjs로 확인 |
| AC-03 | 관리자 개발자가 언어 선택과 번역 확인 방법, 개발·배포 모드 회귀 명령을 찾을 수 있다. | docs/architecture/now-js.md와 docs/manual/webui/now-js-playground.md의 예시와 링크 대조 |
| AC-04 | 전체 회귀에서 관리자 첫 진입 시 Vite가 AdminLTE 의존성을 뒤늦게 발견해 페이지를 다시 읽었다. 초기 진입에서 메뉴와 사이드바가 한 번에 동작해야 한다. | 개발 의존성 사전 최적화 목록에 admin-lte를 등록하고 page-bundle.test.mjs와 기존 layout 검사로 확인한다. |
| AC-05 | 미리보기에서 검사가 직접 가져오는 A2UI 모듈을 찾지 못해 16건이 실패했다. 개발 서버와 같은 단언으로 미리보기까지 검증한다. | browser/run.mjs에서 임시 폴더에 검사용 모듈을 따로 빌드하고 scripts/test/nowjs-browser.cjs에서 미리보기와 기존 화면이 같은 폴더를 사용한다. |

초기 단위 275건과 템플릿 3건, 빌드를 통과했다. 직접 호출하는 changeLanguage의 갱신 계약과 서버 요청 형식을 유지한다. 관리자 초기화와 브라우저 시험 준비에서 재현된 문제는 기존 동작 검사로 확인한다. 회귀 시 해당 변경 커밋을 되돌려 기존 언어 판정과 빌드 구성을 복구할 수 있다.

단위·템플릿·카탈로그·타입·빌드는 `python -B scripts/worktree.py ui`, 브라우저는 `pnpm test:browser`, 문서는 `python -B scripts/check-docs.py`로 검사한다. A2UI 본문 전환과 관리자 요청 횟수를 대조한다. 전체 변경의 독립 검증 후 [결과](../../report/2026_12/task_local_now-js-language_report.md)에 기록한다.
