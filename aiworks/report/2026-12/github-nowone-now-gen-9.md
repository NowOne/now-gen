# CMS V1.1.0 · GitHub #9 방문자 검색과 검색·공유용 제목 및 이미지 적용하기

[GitHub #9](https://github.com/NowOne/now-gen/issues/9) · [REQ-040.10](../../../docs/requirements/cms-v110.md) · REQ-086·087 · AC-04·08 · 2026-12-31 · `local/task9` 작업 트리, 기준 커밋 `c035324`

방문자는 공개된 글과 페이지를 제목이나 요약으로 찾을 수 있다. 관리자는 **검색·공유 고급 설정 (SEO)**에서 공유 카드를 미리 보고 게시할 수 있다. [사용 안내](../../../docs/design/business.md#방문자-검색과-공유-정보)에 기본값과 공개 범위를 기록했다.

| 수락 조건 | 검증 근거 |
|---|---|
| 검색과 이동 | 구현 전 `/site/search`에 요청해 404를 확인했다. [사이트 시험](../../../tools/verification/test/cms-site.cjs)에서 1280px와 320px로 15건을 검색해 12건과 3건으로 나눠 보고 상세에서 뒤로 이동했다. 검색어와 2쪽이 유지됐고 일반 페이지도 검색됐다. 검색 전에는 입력 안내, 일치하지 않으면 0건과 결과 없음 안내가 나왔다. |
| 공개 범위 | [공개 조회 시험](../../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsSiteTest.java)에서 제목·요약 대소문자, 더하기 기호와 퍼센트 기호를 확인했다. 다른 회사, 미발행·검토 중인 수정본, 비공개 게시판 연결, 삭제와 공개 중단은 결과와 건수에서 제외됐다. 미리 열어 둔 검색과 상세에 다시 요청해 수정 내용과 중단 상태를 확인했다. |
| 대표 주소 | 기존 주소도 현재 대표 경로를 안내한다. 독립 검토 후 공지와 뉴스에 동시에 연결한 글에서 검색 링크가 편집기의 주소 선택과 달라지는 실패를 재현했다. [경로 조회](../../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsRouteJPAdapterRepository.java)에서 한 페이지의 게시판 연결을 함께 조회하고 사이트 순서로 선택하도록 수정했다. 검색은 한 건이며 뉴스 상세에서도 공지의 대표 주소가 표시됐다. |
| 공유 정보 | [글 작성 시험](../../../tools/verification/test/cms-writing.cjs)에서 글 제목을 기본으로 미리 본 다음 SEO 제목과 설명, 정규 URL과 로봇 지시를 입력하고 게시했다. 실제 문서 제목과 설명, canonical, robots, Open Graph 값을 확인했다. 글 본문의 제목은 그대로 유지됐다. [미리보기 시험](../../../tools/verification/test/cms-preview.cjs)에서 미리보기는 noindex이며 공유 태그가 없었다. |
| 이미지 | [미디어 시험](../../../tools/verification/test/cms-media.cjs)에서 비공개 대표 이미지는 공유 카드와 공개 메타데이터에서 제외됐다. 게시한 대표 이미지의 실제 URL과 og:image를 대조했다. 재게시 후 새 파일로 변경되고 참조 회수 후 다시 열면 이미지 태그와 파일 접근이 사라졌다. |

## 검증과 제약

- CMS API 62건, 애플리케이션 356건, GraphQL 106건, JPA 36건과 관리자 통합·브라우저 14건이 모두 통과했다.
- UI 단위 68건과 Chrome 관리자 화면 56개, UI 빌드, A2UI 카탈로그, 컴포넌트 구조, 변경 Java 포맷, 문서·공백 검사를 통과했다. 첫 브라우저 검사에서 홈 이동이 5초를 넘겼다. 제한을 바꾸지 않고 단독 재실행해 통과했다. UI 빌드는 일부 번들이 500kB를 초과한다는 경고를 냈다.
- 기존 한국어 사이트에서 100자 이내의 제목·요약 부분 일치 검색을 제공한다. 공유 이미지는 글의 대표 이미지를 사용한다. 외부 검색 서비스와 첨부 본문 추출은 사용하지 않는다. H2와 로컬 Chrome에서 검증했으며 외부 서비스의 저장 사본, 운영 DB와 Native Image는 검증하지 않았다. 검색 한 요청 안에서 게시판 상태가 동시에 바뀔 때 건수와 목록의 일치 여부는 검증하지 않았다. 장애 복구와 대량 검색 성능은 [#13](https://github.com/NowOne/now-gen/issues/13)과 [#14](https://github.com/NowOne/now-gen/issues/14)에서 검증한다.
