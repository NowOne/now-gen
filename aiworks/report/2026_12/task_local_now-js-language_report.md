---
mode: INTERACTIVE
---

# now-js 관리자 언어 선택과 A2UI 브라우저 검증

관리자 화면에서 현재 언어를 다시 선택하면 탭에 선택값을 저장하고 입력 중인 폼을 유지한다. [계획](../../plans/2026_12/task_local_now-js-language.md)에 따라 브라우저에서 한국어를 판정하는 범위도 넓혔다.

| 항목 | 수정 전 | 수정 후 |
|---|---|---|
| AC-01 | 세션이 비어 있고 브라우저 언어가 `ko`이면 `en`으로 시작했다. | [언어 초기화 시험](../../../now-ui/now-js/test/i18n.test.mjs)에서 한국어 기본 태그와 지역 태그를 확인했다. `kok-IN`은 영어로 열리고 세션에서 고른 영어가 브라우저의 한국어보다 우선했다. |
| AC-02 | 한국어 화면에서 한국어를 다시 누르면 본문 갱신 대역이 입력란을 제거했다. | [Chrome 회귀 시험](../../../scripts/test/nowjs-i18n.test.cjs)에서 선택값 `ko`와 입력값 `작성 중`이 남았다. 영어 전환 때 검증 문구가 바뀐 뒤 화면을 한 번 갱신했다. |
| AC-03 | 관리자 언어 재선택과 본문 갱신 조건이 문서에 빠져 있었다. | [초기화 순서](../../../docs/architecture/now-js.md#i18n)와 [관리자 실습](../../../docs/manual/webui/now-js-playground.md#브라우저-검증)에 선택 순서와 검사 방법을 기록했다. |
| AC-04 | 개발 서버에서 처음 관리자 화면을 열 때 AdminLTE가 최적화되면서 페이지를 다시 읽고 `history.state` 초기화 대기가 6초를 넘었다. | [Vite 설정 검사](../../../now-ui/now-js/test/page-bundle.test.mjs)에서 사전 등록을 확인했다. 캐시 재생성 후 [관리자 전환 검사](../../../scripts/test/nowjs-layout.test.cjs)에서 메뉴 펼침과 사이드바 토글을 확인했다. |
| AC-05 | 미리보기에서는 `/src/a2ui/`를 사용한 모듈 요청이 실패해 기존 시험 16건이 중단됐다. | [브라우저 실행기](../../../now-ui/now-js/browser/run.mjs)가 임시 빌드에 검사용 진입점을 추가한다. 아코디언 4건으로 원본 대조, 두 가지 펼침 설정과 저장을 확인했다. |

## 독립 검증 1회차 · FINAL PASS

구현에 참여하지 않은 `/root/verify`가 local/devel에서 12개 파일의 차이와 위의 수락 조건 5개를 대조했다. Windows에서 2026년 12월 26일 17시 16분에 검증을 마쳤다. 검증 전후 같은 후보를 확인했고 `git diff --check`를 통과했다.

- 기준 커밋 `a3b8021bd4df2a56c6578833f522fe002fa24aa2`
- 구현 커밋 `3ebc7e030a95e3d09f3814129928033281fa0b9f`
- 검증 트리 `330f6b07b975e98c015c75489a8a6ab52d88a8fe`

검증자가 직접 실행한 `node --test now-ui/now-js/test/i18n.test.mjs now-ui/now-js/test/page-bundle.test.mjs`의 7건과 `pnpm test:browser preview i18n accordion`의 10건이 통과했다. 언어 재선택 시 입력 유지, 언어 전환, 관리자 초기 의존성, 페이지별 번들 분리와 아코디언 동작을 확인했다. 아래 전체 회귀와 A2UI 계약, 문서 검사는 실행 원본과 대조했다.

Windows 샌드박스에서 임시 Git 복제가 차단돼 로컬에서 `python -B scripts/check_workflow.py --base HEAD`를 다시 실행했다. 구현 커밋 직전 검사 선택 7건, 실행 도구 22건, 워크플로 13건, 문서 계약 10건, 품질 127건, 보고서 58건이 통과했다. 원본은 `build/js-workflow-verified.log`에 있다.

## 최종 승인

2026년 12월 26일 작업지시자가 이 대화에서 “응, 최종 승인할게.”라고 승인했다. 검증한 구현과 승인 대상 사이의 차이는 이 보고서에 추가한 독립 검증 기록 14줄이다. 승인 시점에 인덱스와 작업 트리가 일치했다.

`FINAL_APPROVED 7bf0ceb586edcd7042f80295340bfb2644d6f152`

## 검사 범위

Windows에서 Node.js와 Chrome을 사용했다. [브라우저 준비](../../../docs/manual/webui/now-js-playground.md#브라우저-검증)에 따라 `NODE_PATH`와 `CHROME_PATH`를 지정했다. 첫 실행에서 Playwright가 기본 실행 파일을 찾지 못해 설치된 Chrome 경로를 설정했다. 중복 실행 중이던 예비 검사를 중단하고 아래 두 명령으로 전체를 다시 확인했다.

| 명령 | 결과 | 원본 |
|---|---|---|
| `pnpm test:browser dev` | 102건 통과, 미리보기 전용 화면 재진입 1건 제외 | `build/js-browser-dev.log` |
| `pnpm test:browser preview` | 화면 재진입을 포함한 103건 통과. 첫 검사에서 모듈을 읽지 못한 16건도 모두 통과 | `build/js-preview-verified.log` |
| `python -B scripts/check-docs.py` | 문서 236건, 오류 0건 | `build/js-docs-verified.log` |

기준 커밋에서 `python -B scripts/worktree.py ui`로 단위 275건과 템플릿 3건, 빌드를 확인했다. 수정 후 단위 277건과 템플릿 3건이 통과했다. 카탈로그 대조, 타입 검사와 Vite 빌드도 성공했다. 실행 기록은 로컬 `build/js-baseline.log`와 `build/js-ui-verified.log`에 있다.

- `node --disallow-code-generation-from-strings --test scripts/test/nowjs-templates.test.mjs`로 서버 템플릿과 UI 호환성 7건을 확인했다.
- `now-ui/now-js/test/js`의 `a2ui-contract.test.cjs`와 `a2ui-response-contract.test.cjs`에서 14건이 통과했다. 카탈로그 응답과 잘못된 조회·변경 응답 처리를 확인했다.
- Chrome을 지정한 첫 개발 검사에서 101건이 통과했다. AdminLTE 초기화 1건이 실패하고 미리보기 전용 1건은 제외됐다. 설정 변경 뒤 Vite가 캐시를 다시 만들었고 관리자 전환이 통과했다. 이때 별도 빌드와 함께 실행한 동기 스크립트 검사 하나가 40초를 초과해 두 환경을 다시 검사했다.

관리자 본문 요청은 Chrome에서 응답을 대체해 확인했다. 이번 범위는 브라우저에서 선택한 언어와 세션 복원이다. 실제 서버의 계정별 언어 설정은 별도 검증 대상이다.
