# [#74 · 사용자·회사·Client별 즐겨찾기와 최근 방문 관리하기](https://github.com/NowOne/now-gen/issues/74)

2027-01-02 · [REQ-171](../../../docs/requirements/coverage.md#req-171) · local/task74 작업 트리

관리자 메뉴와 화면의 즐겨찾기 및 최근 방문을 사용자·회사·Client별 서버 저장소에서 관리한다. 조회와 수정 시 권한을 다시 검사하며 고정·순서 이동·삭제와 방문 기록 해제를 제공한다.

## 검증

A2UI 시험 5건과 관리자 컨트롤러 12건에서 재접속 후 순서·고정, 격리, 권한 회수, 한도 및 기록 해제를 검증했다. UI 84건과 빌드, Chrome에서 추가·고정·새로고침·삭제·거절을 확인했다.

검사 대상은 A2uiFavoritesTest, AdminStateControllerTest, ui/runtime/test/favorites.mjs이다.

## 적용 범위

기본 화면 참조만 저장한다. 즐겨찾기 50개와 최근 방문 20개가 한도다. 기록 해제 시 최근 방문을 비우며 이 개인 저장소는 이전 버전을 남기지 않는다. Chrome 응답은 대체했고 서버 저장은 임시 디렉터리에서 검증했다.
