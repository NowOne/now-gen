# GitHub #96 · 그룹 대화방 개설·초대·퇴장 지원하기

[NowOne/now-gen #96](https://github.com/NowOne/now-gen/issues/96) · 2027-01-02 · [채팅 PRD](../../../docs/requirements/chat.md) · CHAT-01~04·06·07

그룹 개설·참여자 확인·동시 초대·본인 퇴장을 추가했습니다. 1:1 방과 분리하고 마지막 가입 이후의 원문과 응답만 표시합니다.

## 검증 결과

두 호스트에서 4명으로 개설 재시도, 동시 초대, 타사·비참여자 거부, 퇴장·재가입 전후 기록과 수신, 재접속 순서와 미확인 건수, 과거 카드 응답 차단을 확인했습니다.

검증 대상은 `local/task96`에서 이 보고서와 함께 커밋한 소스다. Windows · OpenJDK 25 · H2 · Chrome에서 [브라우저 시험](../../../tools/verification/test/chat.cjs) `p96`과 채팅 모듈 테스트, 모듈 배치 및 구성, [두 호스트의 독립 JAR 대조](../../../tools/verification/check-chat-artifacts.py), 문서 검사를 실행했다. 통합 SHA는 이슈 종료 댓글에 남긴다.

## 검증 범위

기존 회사별 참여자 테이블에 visible_after, joined_change를 기본값 0으로 추가해야 합니다. 검색·첨부 권한은 #98·#97에서 별도로 시험합니다.
