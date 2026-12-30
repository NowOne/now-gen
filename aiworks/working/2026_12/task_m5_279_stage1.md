# #279 1단계 — 초기화 검증 우회 제거

- 이슈 m5, local/task279, 최초 승인 범위 일치.
- 변경: DefaultPasswordInterService.initPassword는 `isValidCheck=false`인 자동 초기화에도 기존 검증기를 호출한다.
- TDD: rejectsShortGeneratedPasswordEvenWhenValidationFlagIsFalse. RED 1건 실패(예외 없이 저장 경로 진행), GREEN 기존 테스트 포함 3건 통과. Spotless 통과.
- 품질: now-inter,now-login stage quick/gate/boundaries PASS. 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/17-48-05_now-login_now-inter/2026-12-18_17-51-08_stage/evidence.json`.
- 자동 생성기의 기존 영숫자 전용 입력은 강화 정책을 만족하지 않을 수 있으므로 3단계에서 생성 흐름을 보완한다. 그래프 갱신은 프로덕션 변경 전체 완료 후 수행한다.
