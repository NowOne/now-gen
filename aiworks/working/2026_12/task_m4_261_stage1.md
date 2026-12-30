# #261 · m4 · local/task261 · 1단계

H2에 100~200을 등록하고 flush → clear → get을 실행하니 시작값이 null이었다. DirectGrantContractTest.roundTrip 95행에서 예상대로 실패했다. 테스트 컴파일과 Spotless는 통과했다. 운영 코드 변경 전이므로 그래프 갱신을 보류한다.

Full HIGH · Hyper-Waterfall과 Java 코딩 규칙, 테스트 우선 절차 적용. 2026-12-15 전체 승인 범위로 진행한다. 운영 DB와 생성기는 사용하지 않는다.
