# #334 V1.1.0 · local/task334 · R1·R2 편집 수명 및 선택·재조회 정합성

최초 승인 범위의 app.ts·main.js와 HR 부서 사용자·선택창, Studio 권한 재확인을 변경했다. 화면 재생성 대신 세션·업무 조회를 확인하고 종료 시 진행 중인 검사를 폐기한다. 새 선택은 이전 요청을 취소하며 저장 후에는 적용 조건으로 현재 페이지를 다시 읽는다.

- hyper-waterfall, skill-router, tdd. 재현은 NODE_PATH의 playwright-core와 Node 24로 NOWJS_TEST_THROUGH=R1 또는 R2를 지정해 node aiworks/working/2026_12/task_m8_334/probe.cjs 실행.
- R1 RED 3건 입력 소실·저장 확인 중단·미확정 잠금 소실 → GREEN. R2 RED 2건 이전 선택 B 적용·미제출 J2 적용 → GREEN. 쓰기 자동 재전송 0회, 거부 시 잔류 행 0건. 모의 서버 결과다.
- 첫 기준선은 실행 도중 계획 파일이 추가돼 BLOCKED, 후보 고정 후 10-01-15_all baseline PASS. Windows CRLF 체크아웃에서 codegen:check 실패, 생성 없이 기존 Git LF로 작업 파일을 맞추고 내용 변경 0건 확인. pnpm codegen:check·typecheck·lint·format:check·test 97/97·build PASS. build/334/s1-*.log.
- R3 서버 조회 경로·테스트 추가 승인을 계획에 반영했다. 실 JAR·DB·권한과 Graphify는 최종 누적 검증에서 확인한다. 다음 R3에서 기존 HR HTML 의존성을 제거한다.

Full HIGH BATCH. 단계 범위 대조 및 전체 도메인 quick·gate 통과. 중간 독립 검증 대상 아님. 커밋 대조는 상태 파일에 기록한다.
검사 후보 fb3599d75e41566a926190333bea8a903c829955, 근거 aiworks\quiality\2026-12-19\hyper-waterfall\10-01-15_all\2026-12-19_10-07-13_stage\evidence.json
