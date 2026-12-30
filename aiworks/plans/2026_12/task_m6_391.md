---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_391.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '서버·라우팅·계약 변경, 통합, 원격 변경과 운영 작업'
---

# [#391](https://github.com/NowOne/now-msa/issues/391) HR 화면 구조 분리

2026-12-20 작업지시자의 #390 통합 후 #391 Batch 계속 지시를 적용한다. #390 통합 cd47cfa5b에서 UI 29파일 176건 통과. 외부 계약을 유지하는 Standard MEDIUM 리팩토링이다. 로컬 HTML 선택자 누락, 접근성 이름과 초점 손실, 중복 저장이 위험이다.

## 1. 허용 파일

- now-ui/now-js/src 안의 main.ts, spa.css, 셸 HTML, department-users.html과 JS, playground.js, spa의 department-users.ts와 published.ts, domains/hr의 department-users.ts, user-picker.ts, membership-editor.ts 및 공통 화면·배치·대화상자 HTML과 로컬 템플릿 모듈
- now-ui/now-js/test 안의 구조 검사와 기준 fixture, scripts/test/nowjs-hr-baseline.cjs와 nowjs-spa-browser.cjs
- 이 계획과 aiworks/report/2026_12/task_m6_391_report.md

## 2. 한 단계로 구현하고 검증

기존 표본 HTML에 부서 검색·목록의 단일 원본을 둔다. 배치와 대화상자, SPA 셸은 정적 HTML로 옮긴다. 표시 여부는 CSS와 hidden으로, 선택·상태·수명 주기는 기존 모듈로 관리한다. 소속·사용자·직무 식별자와 DEPT·ENABLED 필터를 변경하지 않는다. 실패 시 이 단계 전체를 되돌리고 기존 화면 선택을 유지한다.

- AC-01 · 같은 H2 시드와 Chrome에서 연구소 6행, joboid05 1행, 불일치 0행, 선택·취소·수정·재조회 소속 ID를 대조한다. 최초 진입과 재진입·해제 시 요청을 구분한다.
- AC-02 · 취소 후 초점 복귀, 저장 1회, 읽기 전용, 콘솔 오류, 언어·테마와 회사 전환을 검사한다.
- AC-03 · 대상 고정 마크업 및 스타일 직접 대입 0건. Node 24.24.0과 pnpm 10.34.10에서 python -B scripts/worktree.py ui, build:sample, 소비자·관리자·실행 JAR 검사와 python -B scripts/check-docs.py를 수행한다.

구현 후 후보와 커밋 트리를 대조하고 verify의 독립 FINAL 판정을 받는다. #392는 별도 최종 승인과 통합 이후다.
