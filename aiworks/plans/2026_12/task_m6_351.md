---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_351.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 DB, 생성, 통합, 원격 변경, 삭제, 의존성 변경'
---
# #351 인증과 메뉴
## 1. 승인 범위
“#351 이슈 전체 작업 batch 모드로 진행해줘.” #348 통합 후 b5a4b93c9 기준 Full HIGH. 인증·인가와 신규 조회 계약. 기본 예산 적용.
1. now-ui/now-js/src/main.ts, application/start.ts, spa/department-users.ts, session/*.ts, examples/verify-session.mjs. 서버 모드에서 세션·CSRF 고정, 전환·만료·재로그인과 복제 시 이전 조회·초안 폐기. 401과 403 구분, 저장 재전송 금지.
2. 관리자 서버 controller/AdminMenuController.java와 대응 테스트, 위 클라이언트에서 허용 메뉴 경로별 원본 업무 검사. #335 불일치 시 해당 전환 보류, #336 계약 확인. docs/prd/now-msa/STATUS.md 갱신.
3. Vitest·브라우저 및 Gradle 계약 실패→통과, now-mvc-server HIGH baseline/stage/final/report, 타입·린트·빌드·문서·독립 검증. 두 탭과 허용·회수·직접 접근 대조. 승인 후 역순으로 단계 복구하고 기존 MVC 유지. 최종 aiworks/report/2026_12/task_m6_351_report.md.
