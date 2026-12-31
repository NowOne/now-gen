# CMS V1.1.0 · GitHub #8 페이지와 게시판을 사이트 메뉴에 연결하고 주소 관리하기

[GitHub #8](https://github.com/NowOne/now-gen/issues/8) · [REQ-040.9](../../../docs/requirements/cms-v110.md) · FR-CMS-007·018·019 · REQ-088·089·115 · AC-04·08 · 2026-12-31 · `local/task8` 작업 트리, 기준 커밋 `0052978`

운영자는 글 편집기에서 주소를 정하고 **콘텐츠 경로 → 사이트 메뉴**에서 방문 순서를 미리 본 뒤 적용할 수 있다. [사용 방법과 설정](../../../docs/design/business.md#대표-주소와-사이트-메뉴)에 공개 범위와 저장 위치를 기록했다.

| 수락 조건 | 확인한 결과 |
|---|---|
| 주소 제안과 점유 | [편집기 시험](../../../tools/verification/test/cms-writing.cjs)에서 구현 전에는 대표 주소 입력란을 찾지 못했다. 변경 후 ‘새 공지’에 전체 주소가 표시됐고 이미 사용 중인 경로는 저장 전에 경고했다. [동시 등록 시험](../../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsRouteConcurrencyIntegrationTest.java)에서 같은 경로를 동시에 저장했을 때 한 건만 성공했다. |
| 저장한 링크 유지 | 제목 수정 시 경로가 유지됐다. 명시적으로 경로를 바꾸면 이전 주소 유지 안내가 보였고 두 주소 모두 변경한 제목을 표시했다. 대표 주소를 복사하고 익명 창에서 열었다. [공개 경로 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsSiteTest.java)에서 목록은 대표 주소만 사용하며 비활성 게시판과 중단된 콘텐츠는 직접 주소로 열리지 않았다. |
| 편집과 적용 | [메뉴 시험](../../../tools/verification/test/cms-navigation.cjs)에서 회사 소개 페이지와 게시판을 선택하고 이름·상위 메뉴·순서를 변경했다. 새 항목은 숨김이었고 순환 연결과 임의 관리자 URL, 미지정 게시판, 다른 회사의 대상 식별자를 거부했다. 미리보기만으로 방문 메뉴가 달라지지 않았다. |
| 공개와 접근 | Chrome 1400px와 360px에서 적용 직후 같은 순서로 방문했다. 메뉴를 숨긴 뒤 페이지가 200을 반환했고 게시 중단 뒤에는 메뉴에서 빠지며 페이지가 404를 반환했다. 두 회사의 같은 주소에 회사·스키마를 지정해 요청해도 설정한 회사의 글만 보였다. |
| 권한과 충돌 | [메뉴 권한 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsMenuAccessTest.java)으로 역할별 명령 허용과 거부를 확인했다. [적용 시험](../../../solutions/admin/src/test/java/com/nowone/cms/site/CmsNavigationAccessTest.java)에서 미리보기 후 회사 변경과 권한 회수는 403, 세션 불일치와 재사용, 오래된 버전은 409로 거절했다. 숨긴 상위 메뉴 아래의 항목도 보이지 않았다. |

## 검증과 범위

- CMS API 62건, 애플리케이션 356건, GraphQL 106건, JPA 36건, 관리자 통합·브라우저 16건이 통과했다. 첨부 설치·미설치와 미디어 발행, 임시 저장과 검토 흐름을 포함한다.
- 추가 점검에서 메뉴 적용 후 편집기를 다시 열 때 이전 순서가 잠시 표시돼 최신 목록을 읽은 뒤에만 편집하도록 수정했다. 메뉴·접근·공개 경로 재검사가 통과했다. 재게시 직후 ‘글 보기’가 변경 전 주소를 잠시 표시하는 실패도 확인했다. 주소 조회를 공개 리비전별로 분리하고 편집 중 기존 링크를 먼저 확인한 뒤 재게시하는 시험과 미디어 재게시 시험 2건이 통과했다.
- UI 단위 68건, Chrome 화면 56개, UI 빌드와 A2UI 카탈로그, 모듈 구조, 변경 Java 포맷, 문서·공백 검사를 통과했다. 일부 UI 번들은 500kB를 초과한다.
- 한국어 공개 사이트와 기존 게시판 구간을 사용한다. 이전 주소 유지는 같은 구간에서 대표 경로를 바꿀 때 적용된다. 회사별 메뉴는 기존 A2UI 파일 저장 방식을 사용하며 최대 200개 항목으로 제한했다. H2와 단일 서버의 로컬 파일에서 확인했다. 운영 DB, 다중 서버, 실기기와 Native Image는 이번 시험에 포함하지 않았다. 후속 연계 검증은 [#12](https://github.com/NowOne/now-gen/issues/12)와 [#15](https://github.com/NowOne/now-gen/issues/15)에서 진행한다.
