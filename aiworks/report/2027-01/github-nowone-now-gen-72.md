# [#72 · 입력기·모달·화면 순서에 맞춰 단축키 처리하기](https://github.com/NowOne/now-gen/issues/72)

2027-01-02 · [REQ-169](../../../docs/requirements/coverage.md#req-169) · local/task72 작업 트리

입력기·편집기와 모달을 우선하고 활성 위젯, 화면, 공통 순서로 키를 처리한다. 화면별 기본값, 도움말과 개인 변경·해제를 제공한다.

## 검증

Chrome에서 한글 조합 이벤트, OS 기본키와 추가 조합, 모달 격리, 업무 설정, 개인 재지정·새로고침·해제를 확인했다. 단위 시험 84건과 타입 및 빌드 검사를 통과했다.

검사 대상은 ui/runtime/test/shortcuts.mjs, ui/runtime/test/lifecycle.mjs이다.

## 적용 범위

개인 단축키는 사용자·회사·Client·화면별 세션 저장소에 한정한다. OS 조합은 Windows의 Chrome에서 이벤트로 검사했으며 macOS 실기기는 사용하지 않았다.
