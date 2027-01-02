# GitHub #94 · 실제 조직도와 직원 검색에서 대화 상대 선택하기

[NowOne/now-gen #94](https://github.com/NowOne/now-gen/issues/94) · 2027-01-02 · [채팅 PRD](../../../docs/requirements/chat.md) · CHAT-01·06·08

회사별 명단을 유지하면서 선택형 업무 호스트의 HR 조회와 React 직원 검색을 연결했습니다. 개설 시 대상 자격을 다시 확인합니다.

## 검증 결과

두 앱에서 p94가 통과했습니다. 부서·이름·사번과 동명이인을 구분했고, 결과 없음과 조회 오류를 구별해 재시도했습니다. 양쪽 동시 개설에서 방 ID와 이력이 일치했고 자기 자신·비활성·권한 밖 대상과 회사 전환 전 상대의 개설은 거절됐습니다. 전환한 회사에는 방이 남지 않았습니다.

검증 대상은 `local/task94`에서 이 보고서와 함께 커밋한 소스다. Windows · OpenJDK 25 · H2 · Chrome에서 [브라우저 시험](../../../tools/verification/test/chat.cjs) `p94`과 채팅 모듈 테스트, 모듈 배치 및 구성, [두 호스트의 독립 JAR 대조](../../../tools/verification/check-chat-artifacts.py), 문서 검사를 실행했다. 통합 SHA는 이슈 종료 댓글에 남긴다.

## 검증 범위

업무 호스트는 now.chat.hr=true, 직원 OID 계정과 회사별 HR 스키마를 전제로 합니다. 로컬 H2의 HR 시험 데이터로 확인했습니다.
