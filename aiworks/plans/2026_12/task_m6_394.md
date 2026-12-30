---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_394.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# #394 신규 WebUI 실행 경로 독립

## 1. 승인과 범위

작업지시자의 #390~396 Batch 승인 및 #392 반영 후 재개 요청. local/task394의 기준은 9a950463d다. HIGH · Full. 공통 UI 실행과 의존성이 바뀐다. now-ui/now-js의 package.json, pnpm-lock.yaml, vite.config.js, src의 app.ts, main.ts, spa/admin.ts, spa/tools.ts, domains/ui25d 장면 모듈과 HTML, ui/file/adapters/uppy.ts, 대응 시험과 examples 검증, now-cm-webui의 templates/a2ui, ui25d/test, fragments/a2ui-classic 및 a2uilayout, scripts/test/nowjs-tools.cjs, scripts/test/nowjs-hr-fragment.cjs, scripts/test/nowjs-spa-browser.cjs 및 계획·보고서만 변경한다. #393의 FLM 폼과 스타일, Studio 구조는 유지한다.

## 2. 한 단계 구현 및 복구

#392 검증 PASS 후 관리자 브라우저에서 기존 JS와 전역 접근을 차단한다. RED에서 DataTables의 jQuery 탐색도 확인했다. Vite와 고정된 Uppy 패키지로 로딩을 격리하고 Scene은 등록된 API의 데이터만 읽어 표시한다. 신규 전체 문서와 기존 관리자 사이에는 전체 이동만 허용한다. 복구는 기존 MVC 문서로 재진입한다. DB·서버 계약 변경은 없다.

관리자 JAR의 신규 리소스 경로를 검증할 때 #391 이후 div#app 아래의 main 및 실제 HR CSS 응답을 확인한다. 파일명은 관리자 조합의 surface와 최소 조합의 style로 달라져 CSS 규칙과 적용값을 대조한다.

## 3. 수락 및 검사

공식 [#394](https://github.com/NowOne/now-msa/issues/394)를 최초 사전 점검에서 확인했다. 선행 [#392](https://github.com/NowOne/now-msa/issues/392) 검증 결과를 2026년 12월 20일 21시 26분 대조했다. 독립 검증자는 승인된 원문의 로컬 사본 aiworks/scratch/now-js-migration/issues/05-webui.md을 원본 작업 공간에서 확인한다.

- AC-01 · VITE_NOWJS_ADMIN=true로 앱과 SPA를 빌드하고 node examples/verify-admin.mjs --built로 배포 자산과 차단 요청을 대조한다.
- AC-02 · 같은 시험으로 첨부, 장면, 모달을 확인한다. node examples/verify-studio.mjs 및 node examples/verify-publication.mjs로 게시와 복귀를 검사한다.
- AC-03 · 관리자 실행 JAR의 NowJsViteJarTest.packagedSpaUsesRegisteredGet과 NOWJS_FRAGMENT_TEST=isolation으로 기존 뷰와 선택 문서를 비교한다. 사용자 문자열은 브라우저에서 텍스트와 자식 요소 수를 대조한다.
- 공통 · scripts/worktree.py waterfall baseline, stage, final을 all, HIGH, offline으로 실행한다. 공개 API와 DB는 유지한다. 최종 독립 검증은 verify로 한다.


관리자 산출물과 브라우저 요청, 기존 전역 접근 0건을 대조한다. 첨부 성공·취소·재시도, 장면 실행·종료, 모달, 게시와 재진입, 입력 텍스트 처리와 기존 관리자 회귀를 확인한다. 미지원 기능은 보류한다. Node 24.24.0, pnpm 10.34.10에서 python -B scripts/worktree.py ui 전후 비교, 도메인 회귀 및 독립 verify를 수행한다. 결과는 [최종 보고서](../../report/2026_12/task_m6_394_report.md)에 남긴다.
