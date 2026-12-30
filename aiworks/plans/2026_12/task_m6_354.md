---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_354.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 DB, 소스 생성, 통합, 원격 변경, 삭제, 의존성 변경'
---
# #354 공통 UI와 공개 규격

## 1. 승인 범위

“#354 이슈 전체 작업 batch 모드로 진행해줘.” #345·#351 통합 후 6686545ee 기준 Full HIGH. 제품과 권한 경계에 기본 예산을 적용한다.

1. S5-01 now-ui/now-js/src/a2ui/registry*, widgets*, ui/form 및 ui/dialog의 index.ts, src/index.ts, examples/verify-widgets.mjs, scripts/export-a2ui-catalog.mjs와 docs/manual/a2ui/catalog/a2ui-admin.catalog.json. ID·태그·구현·속성 거부 경로, 공개 규격과 네 위젯 입력·선택·종료를 확인한다.
2. S5-02 같은 클라이언트의 a2ui/catalog*, studio*, ai*, document*, surface*, app.ts, 관리자 A2uiPageController와 A2uiPageStoreTest, now-cm-a2ui-service의 A2uiPageCatalog와 구현, docs/prd/now-msa/STATUS.md. 서버가 허용한 원본과 실행 규격의 교집합, 제품·기능·권한·버전 거부와 회사 전환을 확인한다.
3. 단계별 실패 재현 후 Vitest, 브라우저, 카탈로그 --check, 타입·린트·빌드, Gradle 계약, 문서, waterfall all HIGH 기준선·단계·최종·보고와 독립 검증을 수행한다. 별도 승인 후 역순으로 단계 커밋을 되돌려 카탈로그와 구현을 함께 복구한다. 최종 기록은 aiworks/report/2026_12/task_m6_354_report.md에 남긴다.
