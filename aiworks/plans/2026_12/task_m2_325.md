---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m2_325.md §3'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge · 소스 생성 · 서버/API 변경'
---

# #325 M2 공통 기반과 실제 전송 수행계획

## 1. 목표 및 승인

[#320](https://github.com/NowOne/now-msa/issues/320), [#325](https://github.com/NowOne/now-msa/issues/325) OPEN, 댓글 각 0건 확인. #324 CLOSED 및 통합 89b60d8aa 확인. 작업지시자 요청 “그럼 #320과 #325 이슈의 본문과 코멘트를 확인하고 #325를 BATCH 모드로 진행해줘.”로 최초 승인. Full HIGH, 기준 d06594bb53881549d914a913d179e8c696056e2d. 최종 승인 전 병합·이슈 종료 보류.

## 2. 단계

1. M2-01 값의 0·빈 값·누락 및 수명 종료 후 구독 0, 재진입 이벤트 한 번. 기존 소비 예제 회귀.
2. M2-02 실제 기존 세션/CSRF, HTTP 및 GraphQL 오류 분류, 누락·부분 오류·정상 빈 목록·취소·역순 응답. 제한 계정의 기존 500 원인과 직접 API 인가 확인. 서버 변경 필요 시 승인 범위 확인.
3. M2-03 회사·사용자·업무별 캐시 키, 만료 및 오염/접근 불가 복구, 삭제 범위, 테마/인증 유지.
4. M2-04 ko/en 실제 공통·HR 키/치환 및 코드 표시, 필터·선택 중 언어 변경, 원본/선택 ID 유지.

## 3. 허용 변경 경로

- `now-ui/now-js/src/` 내 표본·core/network/storage/i18n 및 해당 테스트, `examples/` 소비 예제, README.
- `aiworks/working/2026_12/task_m2_325/` 격리 검증 스크립트, 관련 단계 보고·독립 검증·최종 보고, 작업 계획·상태·TODO 및 REQ-041 진행 기록.
- 기존 base/dist/js, 서버 및 DB 변경 제외. Graphify 갱신은 승인된 출력만 허용.

## 4. 검증·복원

- 각 단계 RED/GREEN, pnpm 검사·빌드·소비; 격리 H2 실제 JAR 및 #322 제어 계정과 직접 HTTP/GraphQL 검사, HR 회귀. 기밀 원문 기록 금지; 모의/실제 결과 구분.
- 전체 품질 baseline/stage/final/report, 문서·Graphify. 독립 FINAL `aiworks/working/2026_12/task_m2_325_verify.md`.
- 단계 커밋 단위 복원, 선택 플래그 해제, 신규 업무 캐시만 정리.
