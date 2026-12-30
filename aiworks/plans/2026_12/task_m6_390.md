---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_390.md §1'
  budget:
    max_minutes: 240
    max_files: 90
    max_commits: 12
  forbidden: '운영 변경, 원격 변경, 통합, 제품 변경'
---

# [#390](https://github.com/NowOne/now-msa/issues/390) 회귀 기준선과 시험 분리

2026-12-20 작업지시자가 #390~396 Batch와 시험 이동을 승인했다. #390 파일 35→45 승인 후 자원 2배 승인으로 위 상한을 적용한다. Standard MEDIUM이며 검사 누락과 배포 오염이 주요 위험이다. #384 통합 3e8e3cf32에서 시작한다.

## 1. 허용 파일

- now-ui/now-js의 src 하위 시험 29개와 대응 test 경로, test/fixtures 및 test/helpers, 검사 설정(tsconfig.json, eslint.config.js, package.json)
- 공식 이슈의 CI 경로 보정은 scripts/quality의 impact.py, gate.py, test_impact.py에서 이동 시험의 UI 분류와 변경 감지를 유지한다.
- scripts/test/nowjs-spa-browser.cjs 및 nowjs 회귀 검사 스크립트, docs/architecture/now-js.md, docs/manual/webui의 now-js-migration.md와 now-js-playground.md, docs/prd/now-msa/STATUS.md
- 이 계획 및 aiworks/report/2026_12/task_m6_390_report.md. 제품·라우팅·서버·스키마는 유지한다.

## 2. 순서와 판정

1. P0-1 · AC-01 동일한 격리 H2 관리자와 Chrome에서 기존 관리자·SPA·선택 앱의 연구소 6건, joboid05 1건, 불일치 0건을 비교한다. 소속 ID 마스킹, 최초·반복 요청과 크기·시간, 메뉴·쓰기·키보드·모바일·언어·테마·회사 변경을 기록한다. JAR과 자산 해시를 build/390에 보관한다. AC-02 고정/로컬/렌더러 HTML 13/3/1, DOM 생성 156, 외부 import 18을 재집계하고 신규 위반을 차단한다.
2. P0-2 · AC-03 이동 전 29파일 176건의 이름·단언을 보존하고 상대 경로와 검사 설정, 문서 링크를 맞춘다. 원본 정규화 대조 및 Vitest JSON 비교로 누락·중복·skip·단언 약화가 없어야 한다. AC-04 시험 전용 타입 오류 검출 후 제거한다. 제품 참조와 앱·SPA·라이브러리·패키지 유입 0건을 확인한다.

Node 24.24.0과 pnpm 10.34.10에서 python -B scripts/worktree.py ui 및 python -B scripts/check-docs.py, 격리 NowJsViteJarTest, git diff --check를 실행한다. 단계별 후보 트리 대조 후 verify로 누적 FINAL 판정을 받는다. 복원 시 P0-2 이동과 설정을 함께 되돌려 P0-1 근거를 보존한다. #391은 최종 승인과 통합 후 진행한다.
