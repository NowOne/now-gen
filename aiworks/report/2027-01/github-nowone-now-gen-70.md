# [#70 · 폼과 편집기에서 실행 취소·다시 실행 지원하기](https://github.com/NowOne/now-gen/issues/70)

2027-01-02 · [REQ-168](../../../docs/requirements/coverage.md#req-168) · local/task70 작업 트리

기본 원상 복구를 유지하고 A2UI 폼에서 명시한 일반 입력만 한 단계 또는 여러 단계로 취소·재실행한다. 한 번의 붙여넣기는 한 작업으로 기록하고 비밀값은 제외한다.

## 검증

단위 시험 84건과 카탈로그·타입·빌드 검사를 통과했다. Chrome에서 공통코드의 일괄 문자열 입력, 두 단계 한도, 새 분기, 저장 후 재조회, 회사 변경 후 복원 차단을 확인했다.

검사 대상은 ui/runtime/test/editHistory.test.ts, ui/runtime/test/formEditing.mjs이다.

## 적용 범위

서버의 form.history에서 지정한 필드만 탭의 편집 중 메모리에 저장한다. 최대 50단계, 한 상태당 64 KiB이며 저장 후에는 기존 변경 이력을 사용한다. 브라우저 시험은 GraphQL 응답을 대체했다.
