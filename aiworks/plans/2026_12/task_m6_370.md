---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_370.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영, 서버·스키마·의존성 변경, 삭제, 원격 push'
---
# S10 부서 사용자 게시본 검증

[공식 #370](https://github.com/NowOne/now-msa/issues/370) 2026-12-20 15시 25분 KST 확인. #367 포함 2d49e47f9 기준. 업무 쓰기와 권한 때문에 Full HIGH. Batch §3 기본 예산 120분·35파일·6커밋.

## 1. 허용 파일과 순서

계획과 aiworks/report/2026_12/task_m6_370_report.md, now-ui/now-js의 src/app.ts의 사용자 상세 허용 목록, examples/verify-studio.mjs, src/main.ts의 게시본 재진입 입력 복원 분기, src/spa/published.ts, src/session/access.ts, src/domains/hr 부서 사용자 화면과 대응 테스트, examples/verify-publication.mjs, docs/reference/now-hr/membership.md와 PRD 현황에 한정한다.
S10-01은 AI 대역 초안 검증·게시 후 AI를 해제하고 S0 세 경로와 ID·페이지·정렬·상세·선택 해제·역전·재진입·열 재게시를 비교한다. 이후 S10-02는 격리 소속 추가·수정·해제와 거부·응답 유실 시 재조회, 감사와 요청 수, 복원 전후 계정·다른 관계 보존을 확인한다. 두 단계 모두 오류와 중복 0건, ko/en 390·1280px 키보드와 잘림 및 빌드 해시를 확인한다.

변경 전후 python -B project-test e2e hr 및 e2e a2ui, Vitest RED/GREEN과 전체 회귀, typecheck·lint·format:check·build·build:spa·게시 및 Studio Chrome 검사, 문서 검사와 독립 FINAL 후 통합 스모크. 실패 시 쓰기를 중지하고 저장 결과 확인 후 기존 화면 및 검증된 게시본으로 복귀한다.
