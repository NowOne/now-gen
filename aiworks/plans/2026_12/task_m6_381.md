---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_381.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
---
# M6 전문 기능의 SPA 수명

[공식 #381](https://github.com/NowOne/now-msa/issues/381) · #373 및 #376 통합 기준 a3652bf82. 공통 UI와 권한 경계로 Full HIGH. 포괄 선승인으로 독립 통과 후 로컬 통합과 통합 검증 후 종료한다. 서버·스키마·운영·push·삭제 제외.

## 1. 한 단계의 범위

이 계획과 aiworks/report/2026_12/task_m6_381_report.md, now-ui/now-js의 src/app.ts, main.ts, spa.css, spa/admin.ts, spa/tools.ts, domains/flm·ui25d·management의 해당 화면, examples/verify-admin.mjs, scripts/test의 전용 브라우저 검사, 업무 전환 매뉴얼로 한정한다.

1. S13-01 서버 메뉴와 세션 증명 뒤 파일·임시 첨부 및 기존 CMS 편집 수명을 재사용한다. 원본과 파생 접근 거부, 취소와 재진입, 초안과 Revision 보존을 확인한다. M9-01b 확정 제외.
2. S13-02 등록된 장면과 편집기만 지연 진입하고 이탈하면 실행 환경을 폐기한다. 일반 화면 요청 0건, 재접속·재진입과 배포 목록을 확인한다. M9-03a~e는 소비자와 계약 확인 전 제외.
3. pnpm test 기준선, Chrome 메뉴 실패 후 구현, ko/en 390·1280 키보드·오류·중복 반복, 타입·린트·형식·빌드·소비자·실제 H2 JAR M9와 SPA 회귀 및 해시, 문서 검사, 독립 FINAL. 실제 제공 메뉴와 시험 메뉴를 구분한다. 복구는 등록 해제와 직전 정적 자산 복원이다.
