# #327 M4-01 소속 GraphQL 조회 계약 단계 보고

- 기준 `3ff6a3640428112121d9b14e25cf7c5194951f58`, `local/task327`, BATCH.
- 실제 관리자 SDL에 GraphQL 문서 검증 및 선택 필드의 변수/결과 타입 생성. `codegen:check` 재생성 결과 일치.
- 부서 DEPT·ENABLED, 루트/자식 조건 및 소속 groupOid/jobOid, zero-based page/size, 안정 정렬. 소속 ID와 사용자 ID를 별도 유지하고 응답 소유 부서 및 총건수 검증.
- 실패 테스트 6건(계약 없음)에서 동일 테스트 GREEN 6/6. 패키지 전체 48/48, lint/typecheck/format PASS.
- 실제 #278 통합 JAR 기반 H2 격리 계약 검사 수행. 첫 시도 #322 마스킹 접두어 누락 확인(실제 ID 집합은 같은 기준으로 재대조).
- 실제 JAR probe 재실행 PASS (`build/327/run-6273752130452567617/root.json`): #322와 동일한 6개 해시, 4+2 페이지, joboid05 1개(b18df99c8a86), 미일치 0개, 전체 내림차순 6개, ACCESS_DENIED. Gradle 단일 검사 1/1.
- Graphify 갱신 PASS: 53,232 노드, 133,001 간선, 그래프 및 보고서 생성.
- 전체 도메인 quality stage PASS: quick/gate/boundaries/architecture. 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/17-46-29_all/2026-12-18_18-01-31_stage/evidence.json`.
