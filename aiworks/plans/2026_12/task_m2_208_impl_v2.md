# #208 구현계획서 v2 — 세션 계약 복원, 본문 상한 검증

[구현계획서 v1](task_m2_208_impl.md)의 본문 상한 설계와 검증 명령을 유지한다. [수행계획서 v2](task_m2_208_v2.md)에 따라 v1 §1의 세션 변경은 복구 대상으로 전환하고 Stage 3의 세션 생성 저감 검증은 제외한다.

1. Stage 2 커밋 전 `git diff --exit-code 4c32cfac4 -- <CmRequestContextFilter.java> <CmRequestContextFilterTest.java>`로 세션 소스 및 테스트가 기준과 같은지 확인한다. Stage 1 테스트는 기준 커밋에 존재하지 않았으며 복구 이후 최종 테스트 수에 포함하지 않는다.
2. Stage 2는 승인된 본문 바이트·기존 오류 계약 테스트, Spotless, Graphify를 통과해야 한다. Stage 3에서는 기존 11건과 신규 본문 계약 전체를 다시 확인한다.
3. 세션 생성 및 이력 DB의 계약, 서버 필터 배선, API, 외부 운영 상태는 변경하지 않는다. 이슈 수정·통합·push·Issue 종료는 승인 범위 밖이다.
