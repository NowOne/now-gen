---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m1_324.md §3'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge · 소스 생성 · 기존 의존성 버전 변경'
---

# #324 · M1 개발 기반과 선택 빌드 수행계획

## 1. 목표 및 승인

[상위 #320](https://github.com/NowOne/now-msa/issues/320)과 [#324](https://github.com/NowOne/now-msa/issues/324)는 OPEN이고 조회 당시 댓글 각 0건, #324 담당 NowOne, GitHub 마일스톤 V1.1.0이다. 최초 요청 “그럼 #320과 #324 이슈의 본문과 코멘트를 확인하고 #324를 BATCH 모드로 진행해줘.”에 따라 Full HIGH(공개 패키지 계약·배포 자산 변경)로 수행한다. 기준은 `5d786c1a0c131ba90246ca6821da3757d3476f5c`이며 이슈의 최신 문서 링크와 일치한다. 기본 예산은 120분·35파일·6커밋이다. 최종 승인, 병합, 이슈 종료는 이후 확인한다.

- 선행: #323의 현재·이전 JAR과 복원 통합 결과 확인. 통합 커밋은 있으나 통합 재검사 결과 미기록이며 이슈 OPEN. 기준선 재확인 후 첫 구현에 착수한다.
- 수락: M1-01 JS+TS 공존 및 동일 고정 표본 응답, 의도적 타입 오류 검출, 기존 제외 목록 확대 없음. M1-02 최소 공개 경로·타입·깨끗한 소비자 성공 및 미공개 경로 실패, README/AI 안내. M1-03 기존 선택 표본 보존과 별도 dist/app Manifest·CSS/JS, 기본→선택→기본 JAR 격리/Context Path, 기존 네 JS 해시 동일.
- REQ-041의 신규 화면 기반에 해당하며 기존 표본 회귀를 유지한다. 요구 전체 완료 표시는 최종 승인 전 금지. [수락 조건](../../../docs/prd/now-msa/ACCEPTANCE.md#req-41).
- 독립 FINAL에 원 이슈·댓글·변경 전체 및 실제 JAR을 전달한다.

## 2. 단계

1. M1-01: 도구 고정, 설치/검사 기준선, 실패 테스트 후 JS+TS 검사 및 소비 동작 검증. 기존 표본은 보존한다.
2. M1-02: 공개 진입점 및 선언과 실제 독립 소비 예제, 미공개 경로 실패, 개발 문서 및 Playground 확인.
3. M1-03: 별도 앱 선택 빌드 및 Gradle 생성 자산, 실제 JAR 기본→선택→기본과 Context Path 검사. 기존 표본·기본 관리자·A2UI 조회 회귀와 자산 해시 대조.

## 3. 허용 변경 경로

- `now-ui/now-js/package.json`, `pnpm-lock.yaml`, `tsconfig.json`, `tsconfig.lib.json`, `eslint.config.js`, `.prettierignore`, `.gitignore`, `vite.config.js`, `index.html`, `README.md`, `AGENTS.md`, `src/`의 공개 진입점·타입 예제·관련 테스트와 선택 앱 진입점, `examples/`의 실제 소비 예제 (신규 TypeScript lint 도구는 필요 시 추가하며 기존 버전 유지).
- `now-cm/now-cm-webui/nowjs-vite.gradle`, `now-cm/now-cm-webui/build.gradle`, 선택 분기에 필요한 `templates/admin/adminHrDeptUser.html`, `scripts/test/nowjs-vite.cjs`, `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/config/NowJsViteJarTest.java`의 빌드·검증에 한정한 변경.
- `docs/manual/webui/now-js-playground.md`, `docs/architecture/now-js.md`, `docs/prd/now-msa/STATUS.md`의 실제 구현 근거, `aiworks/todos/2026_12/todo_20261218.md`, 해당 이슈의 수행·구현계획, 단계/독립/최종 보고 및 상태 파일, 격리 JAR 비교 검증 도구 `aiworks/working/2026_12/task_m1_324/compare_jars.py`. Graphify 승인 출력 루트와 빌드 출력은 정책을 따른다.
- 범위 밖 서버·DB·Schema·운영 배포, 업무 데이터 쓰기 및 기존 base/dist/js 원본 삭제·수정은 제외한다.

## 4. 기준선·검증과 복원

- Node 24.24.0, pnpm 10.34.10 잠금 설치, `pnpm typecheck/lint/format:check/test/build`를 각각 실제 실행. 의도적으로 TS 입력 타입 오류와 잘못된 내부 import를 주입한 뒤 복구하고 동일 검사 통과를 기록.
- 기존 #323 복원 검사 및 기본/선택 JAR 검사, `python -B project-test e2e hr` 등 직접 소비자 회귀. 기존 A2UI 전체 회귀의 매핑 실패는 별도 비교하며 필수 검사의 누락/실패를 통과 처리하지 않는다.
- 품질 실행기 적용 범위를 확인하고 baseline/stage/final/report를 수행한다. Graphify와 문서 검사를 적용한다. 독립 검증 보고서 `aiworks/working/2026_12/task_m1_324_verify.md`.
- Stage 커밋 단위 복원. 기본 플래그 구성으로 돌아가 기존 4개 JS·자산, 기존 및 A2UI 화면과 권한 확인.
