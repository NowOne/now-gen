# GitHub #92 · 3인 시험 방의 동일 메시지 처리와 비참여자 차단 검증

[NowOne/now-gen #92](https://github.com/NowOne/now-gen/issues/92) · [채팅 PRD](../../../docs/requirements/chat.md) · 2027-01-02

Windows, OpenJDK 25.0.1, Gradle 9.1.0, H2 2.4.240, Chrome에서 local/task92의 통합 직전 트리를 검증했다.

S15 / CHAT-01·02·06·08에서 세 참여자가 같은 요청 ID로 한 건씩 전송했습니다. 모두 동일한 세 원문과 순서, 1·2·3 신호를 수신했습니다. 같은 회사 비참여자에게 목록·본문·변경·전송·구독을 허용하지 않았고 거절 전후 저장 행·순번·이벤트가 같았습니다. 화면은 한 명만 선택하며 복수 상대 개설 두 형식 모두 400이었습니다. S01~S03 재시험도 통과했습니다.

3인 자료는 시험 JAR의 DB 준비 코드에만 추가했습니다. 운영 개설 API와 코어·웹·UI는 바뀌지 않았습니다.

184cda8에는 3인 자료 준비 경로가 없어 404였다. `gradlew :now-chat-host:probeJar` 후 [브라우저 환경](../../../docs/guide/run.md)에서 `node tools/verification/test/chat.cjs trio`와 `writes`를 실행했다. 참여자 셋의 발신자와 메시지 ID를 DB와 비교했다. 운영 그룹방 개설은 지원 범위 밖이다.
