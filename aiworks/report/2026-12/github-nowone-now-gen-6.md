# CMS V1.1.0 · GitHub #6 제목과 본문에 집중하는 편집 화면과 초안 복원 제공하기

[GitHub #6](https://github.com/NowOne/now-gen/issues/6) · [REQ-040.3 / AC-07·10](../../../docs/requirements/cms-v110.md) · 2026-12-31 · `local/task6` 작업 트리, 기준 커밋 `b53ba40`

운영자는 [글 편집기](../../../ui/runtime/src/domain/Writing.tsx)에서 제목과 본문을 작성하고 중단한 초안을 복원한다. [사용 방법과 설치 설정](../../../docs/design/web.md#cms-편집-내용-임시-저장)을 갱신했다.

| 수락 조건 | 확인 결과 |
|---|---|
| 작성과 공개 | [관리자와 방문자 시험](../../../tools/verification/test/cms-writing.cjs)에서 기본 게시판을 확인하고 제목·본문만 입력해 게시했다. 공개 링크에서 제목과 본문을 대조하고 계속 편집으로 돌아왔다. 사이트 공개 경로가 확인될 때만 글 보기와 주소 복사를 표시한다. |
| 서식과 호환성 | Chrome에서 소제목·강조·목록·링크·표·구분선과 실행 취소·다시 실행을 확인했다. HTML·텍스트·마크다운·JSON을 열고 원문이 그대로인지 대조했다. |
| 검토 | [두 계정 시험](../../../tools/verification/test/cms-publication.cjs)에서 공식 페이지를 제출하고 다른 담당자가 반려했다. 작성자가 반려 의견을 확인하고 내용을 수정해 다시 요청한 뒤 다른 담당자가 승인했다. |
| 저장과 복원 | CMS 설치 기본 간격 10초를 확인했다. [설정 재정의 시험](../../../tools/verification/test/cms-editor-drafts.cjs)에서 수동 저장과 2초 자동 저장을 복원했다. [고정 응답 시험](../../../ui/runtime/test/draft.mjs)에서 자동 저장 꺼짐, 실패 후 재시도, 이탈 취소, 이전 버전 충돌과 파일 참조 복원을 확인했다. 세션 만료 시 공통 탭 메모리의 사용자·회사·클라이언트와 버전 확인을 적용한다. |
| 크기와 파일 | [공통 초안 시험](../../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java)에서 긴 한글 본문과 분류·이미지·첨부 참조를 포함한 JSON 65,535·65,536바이트는 복원했고 65,537바이트는 거부했다. 화면은 초과한 입력을 유지하고 줄이거나 작업본으로 저장하는 방법을 안내했다. |
| 키보드와 모바일 | 제목과 본문을 비우면 첫 오류로 초점이 이동했다. Enter로 제출하고 360px과 1,440px을 전환해도 본문이 유지됐다. SEO와 변경 이력은 펼칠 때 확인한다. |

## 검증 근거

- GraphQL 106건, A2UI 서비스 4건, 관리자 서버 14건 통과. 관리자 시험은 일회용 H2와 Chrome을 사용했다.
- UI 단위 68건, 브라우저 화면 56개, UI 빌드, A2UI 카탈로그, 문서와 공백 검사 통과.

## 남은 범위

첨부는 파일 원본 없이 참조만 복원한다. 파일을 다시 선택하거나 참조를 해제해야 한다. 실제 파일 선택·복원 권한과 방문자 표시 검증은 [#7](https://github.com/NowOne/now-gen/issues/7), 후속 연계 검증은 [#12](https://github.com/NowOne/now-gen/issues/12)와 [#13](https://github.com/NowOne/now-gen/issues/13)에서 수행한다. 운영 DB와 Native Image 배포는 시험하지 않았다.
