# GitHub #87 · 커밋 후 WebSocket 알림과 기기별 변경 복구

[NowOne/now-gen #87](https://github.com/NowOne/now-gen/issues/87) · [채팅 PRD](../../../docs/requirements/chat.md) · 2027-01-02

Windows, OpenJDK 25.0.1, Gradle 9.1.0, H2 2.4.240, Chrome에서 local/task87의 통합 직전 트리를 검증했다.

CHAT-02·04·07의 S04~S07을 통과했습니다. H2 파일 커밋 직후 첫 이벤트 수신기에서 JVM을 종료하고 같은 포트·DB로 재시작했습니다. 원본 ID 6067410e-d553-4021-b68f-26aec52eae67 한 행만 남았고 재시도 알림은 0건, 수신자는 자동 복구했습니다. 106번까지 복구 중 두 번째 페이지가 실패한 뒤 51부터 재개해 107까지 DB와 일치했습니다.

108·109 신호를 109·109·108로 전달하고 110을 버렸습니다. 3초 대조 주기로 추가 전송 없이 2,217ms 만에 복구됐습니다. 같은 직원의 세 창에서 표시 구간과 DB 순서가 일치했고 한 창 종료 후 남은 두 창이 111을 수신했습니다. 중단 시험에만 호스트 자동 재인증을 썼습니다. 일반 세션 만료 시 재로그인이 필요합니다.

c488794에서 실시간 연결 대기가 시간 초과됐다. `gradlew :now-chat-host:probeJar` 후 [브라우저 환경](../../../docs/guide/run.md)에서 `node tools/verification/test/chat.cjs recovery`와 `writes`를 실행했다. 즉시 종료 코드는 87이며 알림 전 커밋은 H2 WRITE_DELAY=0으로 확인했다. S01~S03도 통과했다. 복구 위치는 각 창이 현재 방에만 유지하고 재방문은 최근 기록의 스냅샷에서 시작한다. 여러 서버의 전파와 영속 세션은 검증하지 않았다.
