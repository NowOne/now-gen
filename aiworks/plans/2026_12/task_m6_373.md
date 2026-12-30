---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_373.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
---
# 교육관리 HR 확장 실증

[공식 #373](https://github.com/NowOne/now-msa/issues/373)과 #370 반영 a5eb4573e 기준. 솔루션 예제 내부의 무쓰기 UI 조합으로 Standard MEDIUM. 최초 포괄 승인과 검증 후 조건부 통합·종료 적용. Batch 기본 120분·35파일·6커밋.

## 1. 범위와 순서

계획과 aiworks/report/2026_12/task_m6_373_report.md, now-ui/now-js/examples/web/src 내 modules.ts, extensions/hr, custom, 교육관리 문서와 진입점, examples/verify-training.mjs에 한정한다. 공통 원본·서버·스키마·의존성·운영·push·삭제 제외.

단일 단계에서 S11-01 제품 등록과 화면 DOM으로 기본·거부 0개, 허용 1개, 선택 전 잠금, 사용자·관계 ID 분리, 누락 ID와 JSON 재배치 시 동일 JS를 확인한다. 이후 S11-02 고정 경로와 선택 Plugin의 재설치·왕복·해제, 복수 교체와 계약 오류, 원본 복귀를 검증한다. 기본 조합으로 복원한다.

변경 전 단위 및 소비자 기준선, 각 항목 브라우저 RED와 GREEN, ko/en 390·1280 키보드·잘림·오류 검사, 단위·소비자·타입·린트·형식·선택 앱 및 SPA 빌드와 해시·문서 검사 후 독립 FINAL과 통합 재검사.
