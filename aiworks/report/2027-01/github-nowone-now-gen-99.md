# GitHub #99 · 업무용 A2UI 카드로 결재 요청과 처리 결과 연동하기

[NowOne/now-gen #99](https://github.com/NowOne/now-gen/issues/99) · 2027-01-02 · [채팅 PRD](../../../docs/requirements/chat.md) · CHAT-04~08

업무 호스트의 공지 게시를 ApprovalService에 연결했습니다. 그룹 신청자와 지정 결재자에게만 내용을 표시하고 명시적인 확인을 거쳐 승인된 공지를 원본과 한 트랜잭션에서 게시합니다.

## 검증 결과

브라우저에서 응답 유실, 중복 신청, 두 창의 승인·반려 경쟁, 결재 상세에서 반려, 재접속, 열람·퇴장 차단을 확인했습니다. 결재 처리기 제거 후 같은 DB 재기동과 S13의 미지원 버전, 예·아니오 질문 및 일반 대화도 통과했습니다. 결재 애플리케이션 테스트 66건과 전체 아키텍처 검사도 통과했습니다.

검증 대상은 `local/task99`에서 이 보고서와 함께 커밋한 소스다. Windows · OpenJDK 25 · H2 · Chrome에서 [브라우저 시험](../../../tools/verification/test/chat.cjs) `p99`과 채팅 모듈 테스트, 모듈 배치 및 구성, [두 호스트의 독립 JAR 대조](../../../tools/verification/check-chat-artifacts.py), 문서 검사를 실행했다. 통합 SHA는 이슈 종료 댓글에 남긴다.

## 검증 범위

업무 호스트에서 now.chat.approval.company와 now.chat.approval.reviewer를 지정한 한 회사와 결재자, 그룹 공지 한 종류가 범위입니다. 결재 테이블과 now_desk_notice_draft가 필요합니다. 독립 앱은 결재 모듈 없이 유지했습니다.
