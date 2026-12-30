# #136 Stage 2 — 클라이언트 동기화

`m100` · `local/task136` · 구현계획서 v1 §2 · 사전 일괄 승인.

전송·동기화를 분리하고 관리자 Stage 10 페이지를 연결했다. 한 번에 한 폴링만 실행하고, 리비전·방 세대·연결 세대로 오래된 응답을 버린다. 인증 거부에는 자동 재시도하지 않으며 이탈·종료 시 타이머와 요청을 정리한다. 서버 및 기존 보안 설정은 바꾸지 않았다.

`node --test now-cm/now-cm-webui/src/test/js/ui25d-stage10.test.cjs` 종료 0, 11건 통과. 로그 `.scratch/ui25d/136/stage2-node-targeted.log`. 실제 서버·두 세션, 전체 회귀 및 Graphify는 Stage 4 대상이다. 유지 신호가 업무 명령 기록을 소비하는 한계는 Stage 3에서 검토한다.
