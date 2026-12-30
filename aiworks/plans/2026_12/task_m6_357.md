---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_357.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 접근, 서버·계약 변경, 생성, 원격 변경, 통합, 삭제'
---
# #357 문서 실행기

## 1. 승인 범위

“#357 이슈 전체 작업 batch 모드로 진행해줘.” #354 통합 후 44f3dcf17 기준 Full HIGH. 공통 UI 실행 경계와 권한 검사에 기본 예산을 적용한다. 다음 순서로 하나의 실행 후보를 만든다.

1. now-ui/now-js/src/a2ui의 document, protocol, renderer, surface, registry, widgets와 해당 테스트에서 기존 변환과 표준 JSON·Express 지원 부분을 재열기 비교한다. 원본 보존과 오류 위치를 확인한다.
2. 같은 모듈과 src/domains/hr/membership-preview.ts, src/app.ts, src/style.css, src/index.ts에서 등록 구현으로 두 배치·열·메시지를 실행한다. 사전 거부와 실패 시 해제를 확인한다.
3. 위 파일과 examples/verify-renderer.mjs, docs/prd/now-msa/STATUS.md에서 선택·해제·역전·권한·중복 실행을 검증한다. 기존 서비스만 주입하며 소속과 사용자의 키를 구분한다.
4. Vitest 실패 재현 후 전체 회귀, 타입, 린트, 앱·SPA·라이브러리, Chrome 두 폭과 언어, 문서와 waterfall scope, 독립 검증. 등록 Gradle 도메인 없음. 별도 승인 시 구현 커밋을 되돌려 기존 화면으로 복구한다. 결과는 aiworks/report/2026_12/task_m6_357_report.md에 기록한다.
