# CMS V1.1.0 · GitHub #5 글 목록에서 공개 상태를 확인하고 바로 관리하기

[GitHub #5](https://github.com/NowOne/now-gen/issues/5) · [REQ-040.8 / AC-07](../../../docs/requirements/cms-v110.md) · 2026-12-31 · `local/task5` 작업 트리, 기준 커밋 `a85ba17`

관리자는 [글 목록](../../../ui/runtime/src/domain/Posts.tsx)에서 공개본과 수정본을 구별하고 예약 취소, 재시도, 게시 중단과 휴지통 이동을 처리한다. [사용 방법](../../../docs/design/business.md#예약과-게시-중단)을 갱신했다.

| 조건 | 확인 결과 |
|---|---|
| 첫 화면과 메뉴 | CMS 글 메뉴가 허용된 관리자에게 글 목록과 새 글 쓰기를 표시한다. 페이지는 종류 필터, 미디어는 파일 관리, 사이트 설정은 경로 관리로 연결했다. 기존 메뉴 권한을 적용하고 토큰과 웹훅은 CMS 고급 설정으로 분리했다. |
| 조회와 상태 | 제목과 게시판, 종류, 상태를 적용한 뒤 수정 시각과 ID 역순으로 페이지를 나눈다. 작성자 이름은 HR 연동으로 일괄 조회한다. 공개 판정은 방문자 사이트와 공유하고 #2의 발행 관리에서 명령 권한과 실패 안내를 가져온다. |
| 편집과 복사 | 제목으로 편집 후 검색어·게시판·두 번째 페이지를 유지했다. 예약된 글을 복사해 별도 비공개 초안으로 저장했다. 원본 ID·경로·예약·승인 값은 새 글 입력에 포함하지 않는다. 휴지통으로 옮긴 사본은 일반 검색에서 제외됐다. |
| 공개 변경 | 예약 취소 후 기존 공개본을 재조회했다. 목록에서 게시 중단과 확인을 누른 뒤 발행 보기에서 사라지고 공개 서비스도 값을 반환하지 않았다. 작업본과 이력은 남았다. |
| 권한과 접근성 | 조회 전용 응답에서 쓰기 버튼이 숨겨졌다. 서버 AM 검사에서 권한이 없는 사용자와 권한 회수 후의 명령을 거부했다. 320px에서 긴 제목, 작성자, 상태와 재시도 경로를 확인했다. |

## 검증 근거

- CMS API 62건, 애플리케이션 356건, GraphQL 106건, JPA 36건 통과. [목록 권한 시험](../../../components/content/graphql/src/test/java/com/nowone/cms/graphql/service/impl/DefaultCmsContentGqlServiceTest.java) 포함.
- [관리자 서버와 Chrome](../../../tools/verification/test/cms-publication.cjs) · H2에서 발행 관리, 권한, 편집, 첨부와 사이트 관련 12건 통과.
- [모바일과 키보드 시험](../../../ui/runtime/test/publication.mjs)은 고정 응답으로 검사했다. UI 단위 68건, Chrome 화면 56개, UI 빌드, A2UI 카탈로그, CMS Spotless와 문서 검사 통과.

## 적용 범위

관리자 `/adm/cms-content` · `admin/adminCmsContent` · `CmsContentQuery.posts`. CMS가 없는 구성과 글 메뉴 권한이 없는 사용자는 기존 첫 화면을 사용한다. 기존 논리 삭제를 사용하며 휴지통 복구는 [#10](https://github.com/NowOne/now-gen/issues/10) 범위다. 실운영 DB, 대규모 부하와 Native Image 배포는 시험하지 않았다. 후속 연계 검증은 [#12](https://github.com/NowOne/now-gen/issues/12)와 [#14](https://github.com/NowOne/now-gen/issues/14)에 남아 있다.
