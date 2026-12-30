# #324 · M1-01 JS·TS 검사 환경 통합

- 기준: local/task324, Full HIGH BATCH, 최초 승인 범위 이내. Node 24.24.0과 pnpm 10.34.10을 임시 격리 설치했다. JS 원본 화면과 GraphQL 경로는 보존했다.
- 선행 #323: 통합 기준 제품과 같은 현재·이전 JAR을 macOS에서 재빌드했다(현재 ea5329a6bbd7, 이전 357f0da0991a). 네 기존 자산과 설정 해시 동일. 격리 RollbackTest 1/1, run-5920390562658082396에서 현재→이전→현재 조회·거부·두 탭·자산·기존 저장 문서 복원 통과. 원 이슈 상태와 종료 승인에는 손대지 않았다.
- RED: `pnpm test src/sample-consumer.test.ts`에서 초기 빈 응답과 6개 기존 JS 응답 비교가 AssertionError로 실패했다. GREEN: 같은 테스트 1/1, 고정 입력 전체·joboid05·미일치에서 기존 결과 동일. 기존 JS 테스트에 필수 AbortSignal을 명시하고 제외를 제거했다.
- TypeScript 타입 오류 주입 시 TS2345, ESLint TypeScript 미사용 변수 주입 시 @typescript-eslint/no-unused-vars 실패. 임시 입력 복구 후 typecheck/lint/format/test/build 5종 통과, JS+TS 테스트 2/2. 기존 버전을 유지하며 TypeScript ESLint 8.57.1만 신규 개발 의존성으로 추가했다.
- 품질 baseline all PASS 1115/0/0, stage all quick/gate/boundaries/architecture PASS. 근거: aiworks/quiality/2026-12-18/hyper-waterfall/10-14-31_all/2026-12-18_10-19-04_stage/evidence.json. 독립 FINAL은 전체 이슈 구현 후 수행한다.
- 변경 범위와 승인 일치, Graphify는 누적 제품 변경 후 갱신한다. 다음 단계는 M1-02 공개 진입점과 실제 소비 예제다.
