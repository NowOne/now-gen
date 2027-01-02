# GitHub #95 · 읽음 표시와 방별 미확인 메시지 건수 동기화하기

[NowOne/now-gen #95](https://github.com/NowOne/now-gen/issues/95) · 2027-01-02 · [채팅 PRD](../../../docs/requirements/chat.md) · CHAT-02·04·06·07

회사·사용자·방별 읽은 위치를 저장하고 미확인 건수와 1:1 상대 읽음 상태를 표시합니다. 브라우저 수신 복구 순번은 따로 유지합니다.

## 검증 결과

두 호스트의 p95에서 상대 원문 두 건만 집계됐습니다. 본인 전송과 재시도, 카드 답 변경은 추가되지 않았습니다. 숨긴 화면은 미확인을 유지했고 활성 화면에서 끝까지 확인한 뒤 상대방의 읽음 표시가 바뀌었습니다. 역순 읽음과 새로고침에서도 위치 2를 유지하고 비참여자·타사·범위 초과 요청을 거절했습니다.

검증 대상은 `local/task95`에서 이 보고서와 함께 커밋한 소스다. Windows · OpenJDK 25 · H2 · Chrome에서 [브라우저 시험](../../../tools/verification/test/chat.cjs) `p95`과 채팅 모듈 테스트, 모듈 배치 및 구성, [두 호스트의 독립 JAR 대조](../../../tools/verification/check-chat-artifacts.py), 문서 검사를 실행했다. 통합 SHA는 이슈 종료 댓글에 남긴다.

## 검증 범위

기존 회사 스키마에는 now_chat_room_member.read_seq BIGINT DEFAULT 0 NOT NULL 추가가 필요합니다. 빈 H2 스키마에서 검증했으며 운영 DB를 변경하지 않았습니다.
