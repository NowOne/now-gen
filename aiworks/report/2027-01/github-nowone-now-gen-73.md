# [#73 · 명령 팔레트에서 허용된 메뉴와 화면 동작 실행하기](https://github.com/NowOne/now-gen/issues/73)

2027-01-02 · [REQ-170](../../../docs/requirements/coverage.md#req-170) · local/task73 작업 트리

Ctrl 또는 Cmd+K로 허용된 메뉴와 현재 화면에서 등록된 버튼을 검색한다. 검색과 실행 직전에 회사·메뉴·동작을 재검사하고 기존 버튼의 입력·확인·결재 절차를 호출한다.

## 검증

MockMvc 8건, UI 단위 시험 84건, 빌드와 Chrome에서 공통코드 등록·권한 철회·결재 내역 열기와 별도 승인 확인을 검증했다.

검사 대상은 A2uiPageControllerTest, ui/runtime/test/palette.mjs, ui/runtime/test/approval.mjs이다.

## 적용 범위

현재 보이는 등록·수정·새로고침·등록된 업무 명령과 결재 상세가 대상이다. 서버 권한 검사기는 시험 대역이며 브라우저는 대체 응답을 사용했다. 장기 계획인 AI 연계는 포함하지 않는다.

## 2027-01-02 통합 독립 검증

실제 H2 관리자 서버에서 로그인 후 Ctrl+K로 허용된 등록 명령을 찾아 기존 공통코드 등록 폼을 여는 것을 확인했다. 결재 상세와 권한 철회는 별도 Chrome·서버 시험으로 확인했다.
