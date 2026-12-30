---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_376.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
---
# M6 업무별 SPA 진입

[공식 #376](https://github.com/NowOne/now-msa/issues/376) 2026-12-20 KST 조회. #373 통합 0e112d52a 기준. 사용자 포괄 사전 승인으로 전체 구현과 독립 통과 후 로컬 통합·종료. 서버·스키마·운영·push·삭제 제외. 세션·쓰기 경계로 Full HIGH.

## 1. 한 단계의 범위와 설계

이 계획, aiworks/report/2026_12/task_m6_376_report.md, now-ui/now-js의 vite.config.js, src/app.ts, playground.js, main.ts, spa.css, session/access.ts, application/start.ts, spa/admin.ts, examples/verify-admin.mjs와 업무 전환 매뉴얼에 한정한다. 기존 서버가 HR 대표·게시본만 반환하므로 메뉴를 추정하지 않는다. 확장 제품에서만 서버가 제공한 등록 경로와 해당 업무 세션을 대조한 뒤 선택 앱을 재사용한다. 제품 구성 해제와 기존 MVC로 복원한다.

- S12-01 HR 사용자·그룹·소속의 DEPT/VG 및 계정과 관계 ID를 대조한다.
- S12-02 AM 역할·메뉴·회수·재부여, 두 탭 삭제와 직접 접근을 대조한다. #335 불일치 경로는 보류한다.
- S12-03 회사·Client·로그인·공통의 세션 전 요청과 전 회사 잔류 0건, #336·337 미지원 동작 차단을 확인한다.
- S12-04 CMS 편집·게시·복원과 Revision, 최소 빌드 제외를 대조하고 #332·338 제한을 분리한다.

변경 전 pnpm test 176건. 브라우저 RED 후 구현, Chrome ko/en 390·1280 키보드·재진입·오류와 격리 JAR M8, HR·tenant·CMS 회귀, 제품별 해시, 단위·타입·린트·형식·빌드·문서 검사 후 독립 verify FINAL 및 통합 스모크. 서버 미제공 경로는 실제 결과와 시험 메뉴를 분리한다.
