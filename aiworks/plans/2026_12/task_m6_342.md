---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_342.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 접근, 생성기 실행, 인증 정책·스키마·의존성 변경, 이슈 변경, push/merge'
---
# #342 S1 독립 SPA 빌드와 선택 배포

[GitHub #342](https://github.com/NowOne/now-msa/issues/342) · 마일스톤 6 · local/task342 · 선행 #339 종료 · 5d09c2096. 작업지시자의 전체 Batch 지시에 따라 기본 예산으로 계획·구현·검증·단계 커밋을 수행한다. 공통 WebJar와 관리자 GET 경계 변경으로 Full HIGH다.

## 1 허용 파일

- now-ui/now-js 아래 package.json, vite.config.js, spa.html, src/main.ts, src/main.js, src/app.ts, src/playground.js(동명 JS·TS 해석 충돌 분리), src/spa.css, src/spa/*.ts, README.md. 기존 src/main.js의 출력과 공개 경로를 유지한다.
- now-cm/now-cm-webui/nowjs-vite.gradle, now-mvc-server/now-admin-mvc-server 아래 AdminSpaController.java, AdminSpaControllerTest.java, NowJsViteJarTest.java. scripts/test/nowjs-spa*.cjs 및 docs/manual/webui/now-js-playground.md. AGENTS.md §5에 따라 docs/prd/now-msa/STATUS.md의 REQ-041 근거만 갱신한다.
- aiworks 아래 todos/2026_12/todo_20261219.md, plans/2026_12/task_m6_342.md와 _impl.md, working/2026_12/task_m6_342_stage1.md~stage3.md 및 task_m6_342_verify.md, report/2026_12/task_m6_342_report.md. 무시되는 상태·품질·그래프·빌드 산출물은 전용 트리 안에서 관리한다.

## 2 계획과 검사

1. S1-01. #app과 src/main.ts, 별도 dev:spa·build:spa. 고정 버전 새 설치, HTML·Manifest·해시 JS/CSS·동적 import와 네 빌드 혼용을 확인한다. 개발 서버 직접 새로고침·HMR과 프록시를 시험한다.
2. S1-02. nowJsSpa 명시 시에만 WebJar 및 등록 GET을 활성화한다. 기존 세션과 업무 권한을 적용한다. 누락 자산·미등록 GET·API·POST는 SPA에서 처리하지 않는다. 컨트롤러 테스트와 패키징 비교를 수행한다.
3. 통합. 실제 격리 H2 JAR과 Chrome으로 S1-01 쿠키·CSRF와 S1-02 루트/비루트 새로고침, 기존 MVC POST를 검증하고 재현 절차를 기록한다. 기본·선택·병행 비교와 옵션 해제 복원으로 마친다.

모든 단계에서 RED/GREEN 및 소비자 회귀, 변경 대조 후 커밋한다. python -B scripts/quality/waterfall.py baseline·stage·final·report --base 5d09c2096fd1ea403cd81926bd55bf532e4f92b1 --domain all --offline. 독립 verify FINAL은 누적 변경과 위 명령, 구현계획의 검사를 재검토한다. 원본 승인 범위를 넘는 계약·정책·게시 문서 라우팅은 별도 작업이다.
