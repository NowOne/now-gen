# CMS V1.1.0 · GitHub #16 자유게시판과 부서 게시판의 읽기·쓰기·댓글 권한 설정하기

[GitHub #16](https://github.com/NowOne/now-gen/issues/16) · [REQ-040.17](../../../docs/requirements/cms-v110.md) · REQ-009·011·013·088·089 · FR-CMS-018·019 · AC-04 · 2026-12-31 · `local/task16` 작업 트리, 기준 커밋 `f39bd43`

관리자는 [게시판 관리](../../../docs/design/business.md#사내-게시판-권한-설정)에서 읽을 사람을 정하고 글쓰기와 댓글·답글을 각각 허용할 수 있다. 사내 게시판은 등록한 담당자가 기존 AM 권한 범위에서 관리한다.

| 수락 조건 | 검증 결과 |
|---|---|
| 저장 전 확인과 재조회 | [관리자 Chrome 시험](../../../tools/verification/test/cms-staff-board.cjs)에서 부서 미선택 시 저장이 막히고, 부서명과 작성 범위가 표시됐다. 글쓰기만 허용한 부서 게시판을 저장하고 다시 열었다. 이어 자유게시판으로 바꿔 댓글·답글만 허용하고 같은 값이 복원됨을 확인했다. |
| 관리 권한과 게시판 분리 | [게시판 서비스 시험](../../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsBoardServiceTest.java)에서 대상과 쓰기 설정을 생략해도 저장되는 실패를 재현한 뒤 필수 검사를 추가했다. 다른 담당자의 수정·삭제, 유효하지 않은 부서, 공개 유형과의 전환, 사내 게시판 기본 지정을 거부했다. 다른 사내 게시판과 공개 기본 설정은 유지됐다. |
| 직원 판정 | [권한 시험](../../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsStaffAccessTest.java)에서 네 가지 조합을 글·댓글·답글마다 대조했다. 작성자는 로그인 계정에서 결정하고 타인 항목 변경을 거부했다. 회사 불일치, 비로그인, 퇴직, 소속 상실, 권한 회수와 HR 장애는 대역으로 확인했다. |
| 설정과 실제 판정 | [관리자 통합 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsStaffBoardTest.java)에서 화면이 저장한 결과를 같은 H2의 일반 직원 권한으로 대조했다. 직원 인증은 시험용 Spring Security 컨텍스트로 구성했다. 자유게시판은 읽기와 댓글·답글만 허용됐다. 부서 게시판으로 시험 조건을 바꾸고 주 소속 이동과 겸직 종료 직후의 열람 거부, 계정 비활성화 직후의 자유게시판 열람 거부를 확인했다. |
| 혼합 연결 차단 | [연결 시험](../../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentBoardServiceTest.java)에서 사내 글 이동과 혼합 연결을 거절하고 공개 게시판 사이의 연결을 유지했다. [사이트 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsSiteTest.java)에서 혼합 연결을 강제로 만든 뒤 공개 목록·검색·주소와 기존 파일 접근을 확인했다. |

## 검증과 제약

- CMS API 62건, 애플리케이션 368건, GraphQL 109건, JPA 36건과 HR 부서 시험 10건, 관리자 통합 시험 7건을 통과했다. 최초 회귀 시험에서 게시판 매핑 엔티티가 빠진 H2 구성과 주 소속에 겸직 종료일을 적용한 시험을 수정했다. 주 소속 이동과 겸직 종료를 분리해 재검증했다. 변경 Java 포맷, 컴포넌트 구조, A2UI 카탈로그, 문서 및 공백 검사도 통과했다.
- UI 단위 시험 75건, CMS 화면 매핑 2건과 Chrome 관리자 화면 56개를 통과했다. UI 빌드는 일부 번들이 500kB를 초과한다는 경고를 냈다.
- H2 2.5.252에서 [초기 스키마](../../../solutions/sample/src/main/resources/db/h2/V001__content.sql)에 공개 게시판을 추가한 뒤 [버전 2](../../../solutions/sample/src/main/resources/db/h2/V002__staff_board.sql)를 실행했다. 버전 1·2와 기존 행이 유지되고 새 열 세 개는 null이었다. 기존 설치는 스키마와 직원용 AM 자원을 적용해야 한다. 운영 DB, Native Image와 독립 앱 전체 재설치는 검증하지 않았다.
- 직원의 실제 메뉴·글은 [#17](https://github.com/NowOne/now-gen/issues/17), 댓글·답글은 [#18](https://github.com/NowOne/now-gen/issues/18)에서 연결한다. 계정별 브라우저 인수 시험과 장애 시 노출 검증은 [#11](https://github.com/NowOne/now-gen/issues/11)과 [#13](https://github.com/NowOne/now-gen/issues/13)에 남아 있다.
