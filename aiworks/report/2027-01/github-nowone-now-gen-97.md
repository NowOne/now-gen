# GitHub #97 · 채팅에서 파일과 이미지 첨부·미리보기·다운로드 제공하기

[NowOne/now-gen #97](https://github.com/NowOne/now-gen/issues/97) · 2027-01-02 · [채팅 PRD](../../../docs/requirements/chat.md) · CHAT-02·03·06·08

첨부 선택·취소·재시도, 이미지 미리보기와 원본 내려받기를 지원합니다. 매 요청에서 회사와 마지막 가입 이후 원문 열람 자격을 확인합니다.

## 검증 결과

두 호스트의 1:1·그룹 대화에서 TXT와 PNG를 전송하고 크기·유형·검사 실패, 응답 유실 재시도, 원본 보존과 새로고침, 비참여·타사·퇴장·재가입 뒤 차단을 검증했습니다.

검증 대상은 `local/task97`에서 이 보고서와 함께 커밋한 소스다. Windows · OpenJDK 25 · H2 · Chrome에서 [브라우저 시험](../../../tools/verification/test/chat.cjs) `p97`과 채팅 모듈 테스트, 모듈 배치 및 구성, [두 호스트의 독립 JAR 대조](../../../tools/verification/check-chat-artifacts.py), 문서 검사를 실행했다. 통합 SHA는 이슈 종료 댓글에 남긴다.

## 검증 범위

1 MiB 이하 TXT, PNG, JPEG만 지원합니다. 기본 형식 검사와 호스트의 선택적 FileScanner를 사용합니다. 별도 바이러스 검사기는 연결하지 않았습니다. 파일 관리 서버가 없는 두 호스트에서는 메시지 키에 고정한 원본을 회사별 now_chat_attachment에 저장합니다. 해당 테이블이 필요합니다.
