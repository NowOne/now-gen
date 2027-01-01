# GitHub #90 · 이벤트 전달 구현 교체 전후 동일한 저장과 복구 검증

[NowOne/now-gen #90](https://github.com/NowOne/now-gen/issues/90) · [채팅 PRD](../../../docs/requirements/chat.md) · 2027-01-02

Windows, OpenJDK 25.0.1, Gradle 9.1.0, H2 2.4.240, Chrome에서 local/task90의 통합 직전 트리를 검증했다.

S12 / CHAT-06~08에서 기본 Spring 이벤트와 시험용 직접 전달 구현을 각각 하나씩 선택해 S01~S07을 실행했습니다. 두 구성 모두 성공 요청 12개가 DB와 양쪽 화면 순서에 일치했고 롤백한 한 건의 행·증분·신호가 없었습니다. 재시작 뒤 원본 한 건, 중간 실패 뒤 107번까지 복구했습니다. 실제 Chrome에서 110번 신호를 버린 뒤 직접 전달 2,275ms, Spring 2,310ms에 복구됐습니다.

코어·저장소·웹·UI 변경은 없으며 두 기본 앱 JAR에서 시험 구현이 제외됐습니다. 운영 브로커는 사용하지 않았습니다.

6c4c2ac에서 교체를 요청해도 chatNotifier만 존재해 실패했다. [시험](../../../tools/verification/test/chat.cjs)의 swap 모드를 `gradlew :now-chat-host:probeJar :now-chat-host:bootJar :now-chat:bootJar` 후 `node tools/verification/test/chat.cjs swap`으로 실행했다. directNotifier와 chatNotifier를 각각 단일 빈으로 확인했다. 매 시험에서 별도 DB에 생성된 UUID는 해당 실행의 성공 응답 집합과 비교했고 공통 요청 ID 집합, 연속 순번과 저장 수가 일치했다. 두 호스트의 1.0.0 채팅 라이브러리 6개가 바이트 단위로 같았다. 변경은 시험 호스트의 test 소스, 브라우저 시험과 색인·보고서다.
