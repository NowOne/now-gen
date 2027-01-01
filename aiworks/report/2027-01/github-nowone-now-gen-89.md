# GitHub #89 · 회사 전환과 구독 만료 시 채팅 접근 경계 적용

[NowOne/now-gen #89](https://github.com/NowOne/now-gen/issues/89) · [채팅 PRD](../../../docs/requirements/chat.md) · 2027-01-02

Windows, OpenJDK 25.0.1, Gradle 9.1.0, H2 2.4.240, Chrome에서 local/task89의 통합 직전 트리를 검증했다.

CHAT-01·04·05·06 / S09·S10을 통과했습니다. 최대 연결 한 개의 Hikari 풀에서 PUBLIC과 ZETA에 사용자·방 ID를 동일하게 두고 회사 전환을 왕복했습니다. 각 회사에서 카드 답은 예와 아니오로 분리됐고, 알림 순번은 각각 1·2·3이었습니다. 상대 회사의 기록 노출과 변경은 없었습니다.

미인증·비참여자의 기록·복구·전송·구독·응답, 회사·발신자 변조와 자기 카드·다른 방 응답을 거절했습니다. 거절 전후 DB와 이벤트가 일치했습니다. 세션 무효화 또는 참여 종료 후 기존 화면을 닫고 후속 신호와 본문을 차단했고 유효 참여자의 전송은 계속됐습니다.

ac21c92에는 회사 전환이 없었다. 다른 방 카드 응답 시 지연 로딩 참조로 500이 발생해 방과 원문을 함께 조회하도록 고쳤다. `gradlew :now-chat-host:probeJar` 후 [브라우저 환경](../../../docs/guide/run.md)에서 `node tools/verification/test/chat.cjs security`로 재현한다. 시험용 ZETA는 빈 테이블을 복사해 동일 방·참여 행을 넣었다. 제약 자체는 기본 스키마에서 별도 검증한다. 계정 및 회사 명단은 호스트 설정이며 외부 조직 동기화는 시험하지 않았다.
