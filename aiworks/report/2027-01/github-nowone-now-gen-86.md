# GitHub #86 · 대화 이력 쿼리 범위 제한과 과거 스크롤 위치 유지

[NowOne/now-gen #86](https://github.com/NowOne/now-gen/issues/86) · [채팅 PRD](../../../docs/requirements/chat.md) · 2027-01-02

Windows, OpenJDK 25.0.1, Gradle 9.1.0, H2 2.4.240, Chrome에서 local/task86의 통합 직전 트리를 검증했다.

CHAT-03·06·07 / S14에서 한 방의 10만 건을 양 끝 순번으로 제한했습니다. 최신·중간·최초·재접속 각 50개 ID가 모두 일치했습니다. H2의 방·메시지 순번 유일 인덱스 탐색은 최신 구간에서 100,001회에서 51회로 줄었고 네 구간 모두 51회였습니다. 과거 스크롤과 새 전송 후 화면 102건이 연속이며 기준 행 위치가 유지됐습니다. 최초 기록에서는 추가 요청이 없었습니다.

e1e4c9f 기준. i7-1165G7, RAM 16 GiB, 한 방에서 두 직원이 홀짝으로 나누어 1~100000번을 저장했다. `gradlew :now-chat-host:probeJar` 후 [브라우저 환경](../../../docs/guide/run.md)에서 `node tools/verification/test/chat.cjs history` 및 `writes`를 실행한다. 구간마다 예열 2회 후 20회 브라우저 요청부터 JSON 반환까지 측정했다. 동등한 SQL의 EXPLAIN ANALYZE에서 PUBLIC.UKNV233O7XOEWNK0DRIOHNANOCM_INDEX_3에 room_oid 동등 조건과 message_seq 양쪽 범위를 확인했다.

|구간|기대와 실제 순번|탐색 수|중앙값 ms|p95 ms|
|---|---|---:|---:|---:|
|최신|99951~100000|51|32.17|54.42|
|중간|49951~50000|51|30.37|35.40|
|최초|1~50|51|25.14|28.43|
|재접속|75001~75050|51|22.76|26.83|

롤백으로 번호가 비지 않고 원문을 삭제하지 않는 1차 계약을 사용한다. 분산 처리량과 운영 DB 응답 시간은 측정하지 않았다.
