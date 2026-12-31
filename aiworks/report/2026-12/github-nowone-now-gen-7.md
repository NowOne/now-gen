# CMS V1.1.0 · GitHub #7 본문 이미지·대표 이미지·첨부를 편집기에서 선택하고 공개 범위 지키기

[GitHub #7](https://github.com/NowOne/now-gen/issues/7) · [REQ-040.4 / AC-09](../../../docs/requirements/cms-v110.md) · 2026-12-31 · `local/task7` 작업 트리, 기준 커밋 `25f5b36`

운영자는 [글 편집기](../../../ui/runtime/src/domain/EditorMedia.tsx)에서 파일 ID를 입력하지 않고 사진과 첨부를 선택한다. [설치 및 사용 안내](../../../docs/design/web.md#cms-사진과-자료-공개)와 관리자 API 색인을 갱신했다.

| 조건 | 동작과 검증 근거 |
|---|---|
| 파일 선택과 재사용 | HTML 본문에서 이미지 붙여넣기·끌어놓기·파일 선택을 지원한다. 파일명과 썸네일로 본인에게 허용된 첨부 이미지를 찾는다. 두 사진을 넣고 한 장을 대표로 재사용했다. 대체 텍스트와 너비는 복원 후에도 같았다. |
| 중단과 재시도 | [실제 파일 시험](../../../tools/verification/test/cms-media.cjs)에서 서버 저장 직후 브라우저 응답을 끊고 같은 식별자로 재전송했다. 사진 세 장과 PDF 한 건의 확정 그룹이 총 네 건임을 확인했다. 이름과 크기, 진행 상태와 오류를 표시하고 업로드 취소·재시도를 제공한다. |
| 초안 보호 | 48KiB 이상 PNG 두 장과 PDF를 올리고 10초 자동 저장 후 편집기를 닫았다. 복원한 HTML에는 미디어 참조만 있고 원본 데이터와 미리보기 주소는 없었다. [정리 시험](../../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java)은 보호 조건을 직접 설정해 만료 정리가 보류되고 보호 해제 후 실패한 물리 정리를 재시도하는지 확인한다. |
| 미리보기 | 브라우저에서 본문 사진·대표 이미지·첨부 바이트를 원본과 대조하고 다른 세션과 토큰 폐기 뒤의 직접 요청을 거부했다. [권한 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsPreviewAccessTest.java)은 파일 응답을 대역으로 두고 회사 변경·권한 회수·토큰 만료를 확인한다. |
| 리비전과 공개 | 공개 허용은 기본으로 꺼져 있다. [공개 파일 처리](../../../components/content/starter/src/main/java/com/nowone/cms/site/SiteFiles.java)는 방문자용 경로 판정을 통과한 현재 리비전에 공개 연결된 원본과 썸네일만 반환한다. 대표 이미지 교체 중 기존 공개본이 유지되고 재게시 후 예전 주소는 차단됐다. 비공개 연결, 경로 불일치, 중단한 글과 회수한 참조의 주소는 거절했다. 다른 글에서 공유하는 연결은 유지됐다. |
| 선택 설치 | [첨부 시험](../../../tools/verification/test/cms-attachments.cjs)에서 파일 기능을 켜면 작성자가 원본을 내려받았다. 기능을 끄면 파일 입력과 미디어 메뉴가 사라지고 원본 데이터 입력은 거부됐다. 기존 텍스트 글 작성·게시와 공식 글 검토 흐름도 확인했다. |

## 검증 결과

- CMS 애플리케이션 356건, GraphQL 106건, 파일 애플리케이션 11건, A2UI 서비스 4건 통과.
- 관리자 시험 42건 중 40건이 첫 회귀 검사에서 통과했다. 두 회사의 시험용 스키마에 미디어 참조 테이블이 없어 실패한 1건은 테이블과 타사 파일 요청 거절 검사를 추가한 뒤 통과했다. 최종 재검사에서 회사 격리, 사진과 PDF, 파일 기능 설치·미설치 총 4건이 통과했다. 시험용 NAS 마운트가 없어 NAS 왕복 1건은 실행하지 않았다.
- UI 단위 68건과 Chrome 56개 화면, 편집기 초안 재검사, UI 빌드, A2UI 카탈로그, 컴포넌트 구조, 변경한 Java 파일 포맷, 문서 및 공백 검사 통과. UI 빌드에서 일부 번들이 500kB를 넘는 경고가 있었다.

## 적용 범위

기존 로컬 파일 저장소, H2와 Chrome을 사용했다. 공개 허용은 한 리비전의 사진과 첨부에 함께 적용한다. 본문 사진은 여러 장, 대표 이미지와 일반 첨부는 각각 한 건이다. 운영 DB, 실제 NAS, Native Image 배포는 검증하지 않았다. 검색 화면은 [#9](https://github.com/NowOne/now-gen/issues/9)에서 같은 공개 판정을 사용해야 한다. 후속 연계 검증은 [#12](https://github.com/NowOne/now-gen/issues/12), [#13](https://github.com/NowOne/now-gen/issues/13), [#15](https://github.com/NowOne/now-gen/issues/15)에 남아 있다.
