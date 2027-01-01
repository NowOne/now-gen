# GitHub #91 · 시험용 카드 등록과 제거 후 미지원 기록 처리 검증

[NowOne/now-gen #91](https://github.com/NowOne/now-gen/issues/91) · [채팅 PRD](../../../docs/requirements/chat.md) · 2027-01-02

Windows, OpenJDK 25.0.1, Gradle 9.1.0, H2 2.4.240, Chrome에서 local/task91의 통합 직전 트리를 검증했다.

S13 / CHAT-05·08에서 시험용 확인 카드와 예·아니오 질문을 한 방에서 함께 표시하고 응답했습니다. 처리기와 A2UI 정의를 빼고 같은 DB로 재기동하자 기존 확인 카드와 미지원 버전은 안내만 표시됐습니다. 두 카드의 직접 응답과 미등록 전송은 400으로 거절됐고 DB와 알림은 바뀌지 않았습니다. 일반 문장과 원래 질문 응답은 정상 동작했습니다.

채팅 코어·공통 타임라인·운영 의존성은 변경하지 않았습니다. 두 기본 JAR에서 시험 확장이 제외되고 기본 표시 목록에는 YES_NO만 남았습니다.

20f9ec8에서는 시험 설정을 주어도 ACK가 등록되지 않았다. 시험 소스에만 ExtraCard와 과거 버전 자료를 추가했다. `gradlew :now-chat-host:probeJar :now-chat-host:bootJar :now-chat:bootJar`와 `node tools/verification/test/chat.cjs extension`으로 확인했다. 두 기본 JAR의 공통 라이브러리 6개가 동일했다. 별도 제품 카드는 추가하지 않았다.
