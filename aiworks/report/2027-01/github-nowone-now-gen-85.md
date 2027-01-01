# GitHub #85 · 동시 방 개설과 전송 재시도에서 원본과 순번 보존

[NowOne/now-gen #85](https://github.com/NowOne/now-gen/issues/85) · [채팅 PRD](../../../docs/requirements/chat.md) · 2027-01-02

Windows, OpenJDK 25.0.1, Gradle 9.1.0, H2 2.4.240, Chrome에서 local/task85의 통합 직전 트리를 검증했다.

CHAT-01·02·06·07의 동시 쓰기를 H2 파일 DB와 Chrome에서 검증했습니다. S01은 두 직원의 동시 개설이 같은 방 1개와 참여자 2명으로 수렴했습니다. S02는 첫 응답 유실과 재시도, 동시 요청을 합쳐 100회에 원본 ID·순번 1개만 저장·표시했습니다. 내용 변경은 409, 새 ID의 동일 문장은 별도 저장됐습니다. 빈 입력, 본인·타사·명단 밖 상대는 거절했습니다.

S03은 두 발신자의 동시 요청 11개 중 1개를 DB 제약으로 롤백했습니다. 앞선 2개를 포함해 성공 ID 12개가 DB와 양쪽 화면에서 같은 순서였고 메시지·변경 순번과 커밋 알림도 각각 12였습니다. 시험용 계측과 강제 실패 조건은 별도 probe JAR에만 있습니다.

7d2cde3에서 동시 개설 시 유일 인덱스 충돌로 한 요청이 500이었다. 같은 쌍은 커밋까지 잠그고 응답을 잃은 입력은 방별로 원본 요청과 함께 보존한다. `gradlew :now-chat-host:probeJar` 후 UI의 node_modules를 NODE_PATH로 지정하고 `node tools/verification/test/chat.cjs writes`로 재현한다. 단일 JVM에서만 검사했다. 실제 프로세스 중단은 #87에서 다룬다.
