# CMS 편집 화면 미리보기 · GitHub #4

2026-12-31 · [NowOne/now-gen #4](https://github.com/NowOne/now-gen/issues/4) · [REQ-040.5](../../../docs/requirements/cms-v110.md) · 선행 [#3](github-nowone-now-gen-3.md)

관리자 콘텐츠(`/adm/cms-content`, `admin/adminCmsContent`)와 게시판 글(`/adm/cms-content-board`, `admin/adminCmsContentBoard`)의 등록·수정 창에 [미리보기](../../../ui/runtime/src/domain/Preview.tsx)를 연결했다. 저장 없이 방문자용 본문을 표시하므로 신규 글에도 임의의 공개 주소나 리비전을 만들지 않는다. [동작과 유효기간](../../../docs/design/business.md#같은-공개-주소에서-편집본과-서비스본-비교하기)을 참고한다.

## 수락 조건별 확인 결과

249846a 기준 편집 창에는 미리보기 버튼이 없어 Chrome 시험이 실패했다. 이 보고서를 포함하는 local/task4 작업 트리에서 [실제 브라우저](../../../tools/verification/test/cms-preview.cjs)와 [H2 재조회](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsSiteTest.java)로 확인했다.

| 확인 항목 | 관찰 결과 |
|---|---|
| 한 번의 조작과 미발행 표시 | 기존 콘텐츠, 신규 페이지, 게시판 수정에서 버튼 한 번으로 작업본을 열었다. 미발행 안내와 화면 폭 선택을 제공하고 토큰·내부 식별자를 본문에 표시하지 않았다. |
| 같은 서식과 편집 복귀 | 긴 한글 제목, 표가 포함된 본문과 스타일을 익명 화면과 대조했다. 1280·768·320px 전환 후 입력, 본문 선택 영역, 초점과 편집 창의 스크롤 위치를 유지했다. |
| 공개본 보존 | 다른 창의 익명 방문자가 같은 경로를 다시 열어도 수정 전 내용만 보였다. 콘텐츠 2건, 리비전 4건, 발행 이력 1건과 종전 공개 포인터가 그대로였다. |
| 실패와 재시도 | 모의 403에서 편집 권한 안내가 나오고 입력을 유지했다. 다시 눌러 신규 페이지 원고를 열었다. |
| 접근 제한 | 실제 서버에서 다른 게시판, 잘못된 경로, 사용한 토큰, 폐기한 토큰을 거부했다. 비로그인 창에서 표시 주소와 요청으로 본문을 열 수 없었다. 응답에 no-store와 noindex를 확인했다. |
| 회사·권한 변경과 만료 | [접근 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsPreviewAccessTest.java)에서 로그인과 권한 판정은 시험 대역으로 바꾸고 실제 서비스와 H2를 사용했다. 발급 후 회사 변경, 수정 권한 회수와 DB 만료 시각 경과를 각각 거부했다. |

OpenJDK 25와 Chrome에서 관리자 CMS·A2UI 시험 84건 통과, 실패·건너뜀 0건이었다. 관리자 화면 56개에 실패가 없었다. UI 단위 시험 68건, 빌드, A2UI 카탈로그 대조, 변경 모듈 Spotless와 문서·색인 검사도 통과했다.

## 남은 범위

같은 세션에서 여러 탭이 동시에 미리보기를 발급하면 마지막 요청만 표시할 수 있다. 파일 원본·첨부 접근은 #7, 설치 후 전체 흐름은 #11, 실기기 사용성과 운영 권한 변경은 #12·#13에서 확인한다. 이번 시험은 로컬 Chrome에서 수행했으며 운영 배포와 Native Image 실행은 포함하지 않았다.
