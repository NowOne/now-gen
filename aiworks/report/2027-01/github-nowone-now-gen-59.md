# [#59 · 일괄 실행 자격을 판정하고 유효 대상 확인받기](https://github.com/NowOne/now-gen/issues/59)

2027-01-02 · [REQ-122](../../../docs/requirements/coverage.md#req-122) · local/task59 작업 트리

메뉴·자원 권한 등록에서 선택한 대상을 저장 직전에 재조회한다. 유효 목록이 바뀌면 건수와 거절 사유를 표시하고 다시 확인받는다.

## 검증

전체 충족, 유효 대상만, 기본 확인, 추가 조건의 네 정책을 비교했다. Chrome에서 13건 중 한 건을 제외한 뒤 한 건의 권한을 회수했다. 첫 저장 요청을 막고 재확인한 11건만 전송·재조회했다.

검사 대상은 ui/runtime/test/eligibility.test.ts, ui/runtime/test/pickerSelection.mjs이다.

## 적용 범위

브라우저의 GraphQL 응답은 모의했다. 서버 자체의 권한 검사는 유지한다.
