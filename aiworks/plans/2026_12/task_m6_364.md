---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_364.md §1'
  budget: {max_minutes: 120, max_files: 35, max_commits: 6}
  forbidden: '운영 접근, 서버·스키마·의존성 변경, 삭제, 원격 변경과 통합'
---
# A2UI Studio 공통 문서 편집과 게시

2026-12-20 12:33 KST에 확인한 [#364](https://github.com/NowOne/now-msa/issues/364) 전체와 P4 누적·UI 수집 요청. #361 포함 417de965c에서 시작한다. 공통 편집기와 게시 경계에 영향이 있어 Full HIGH다. Batch 기본 예산을 사용한다.

## 1. 허용 파일과 설계

이 계획과 aiworks/report/2026_12/task_m6_364_report.md, docs/prd/now-msa/STATUS.md, now-ui/now-js 아래 src/a2ui/studio{,-panel,-visual,-transport,.test}.ts, src/app.ts, src/style.css, src/domains/hr/messages/{ko,en}.json, examples/verify-studio.mjs에 한정한다.
한 단계에서 먼저 S8-01의 JSON 원문을 기준으로 허용된 속성과 관계를 편집하고 동일 검증기의 오류를 표시한다. 이어 S8-02에서 편집 세대와 응답 수명을 대조하며 기존 회사 세션·관리 API와 읽기 전용 Surface를 쓴다. 충돌 시 초안을 보존하고 사용자가 선택한 호환 버전만 복원한다. 승인 후 단계 커밋 단위로 복구한다.

## 2. 수락 조건 8건과 검사

1. 두 번 왕복해도 열·배치·ID·연결과 미저장 값이 유지된다.
2. 중복 ID·금지 필드·잘못된 연결 위치가 일치한다.
3. 편집 재진입의 중복 이벤트와 콘솔 오류가 없다.
4. 편집 후 재검증 전 게시, 미리보기 업무 쓰기·자동 게시가 없다.
5. 두 세션 충돌, 조회자 차단, 호환 이력 복원과 종료 후 응답을 확인한다.
6. 미리보기 재진입의 중복 이벤트와 콘솔 오류가 없다.
7. 왕복 게시 후 배치·필드·조회·이벤트가 일치한다.
8. 공통 후보 회귀와 근거를 연결하고 보류 사유를 밝힌다.

Vitest 기준선과 실패→통과, tsc·lint·Prettier, 선택 앱과 SPA 빌드 해시, Chrome 모의 API ko/en 390·1280 키보드·잘림 검사, 문서 검사와 독립 FINAL을 수행한다. 고정 후보에서 checks.py로 vitest·build·browser를 필수 수집하고 report_preview.py로 반영한다. P4는 최종 승인 요청 때 마친다.
