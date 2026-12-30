# #134 Stage 2 완료보고 — CMS 저장·재열기·저장본 미리보기

- GitHub #134 · 마일스톤 `m100` · `local/task134` · 선행 Stage 1 `d0a581c63`. 수행·구현계획 v1의 Batch 사전 일괄 승인 범위에서 수행했다. 최종 승인·통합·Issue 종료는 별도다.
- 작업 유형은 `NEW_FEATURE`, `TEST`, 전체 작업 위험도는 `HIGH`. Hyper-Waterfall·Skill Router의 설치 문서에 따라 Batch 범위와 검증 게이트를 적용했다. Java 변경이 없어 Java 코딩 Skill은 적용하지 않았다.

## 1. 범위 조정 및 변경 파일

관리자 서버에는 토큰으로 열 수 있는 draft 렌더링 URL이 없다. `cmsPreviewToken.issue`는 토큰과 범위·만료만 반환하고, `now-cms-webmvc-server`의 `CmsPreviewTokenValidateController`는 `POST /api/cms/preview/validate`에서 검증 메타데이터만 반환한다. `now-admin-mvc-server`는 그 모듈에 의존하지 않으며 일반 `DefaultCmsRouteService.resolve()`는 발행본을 읽는다. 이 계약 공백을 확인해 착수를 보류한 뒤, 작업지시자 지시에 따라 **기존 CMS GraphQL에서 마지막 저장 draft를 조회해 관리자 에디터 안에서 읽기 전용으로 렌더링**하도록 범위를 조정했다. 토큰 사전 발급은 참고용으로만 가능하며 이 구현에서는 발급·표시하지 않는다.

| 파일 | 변경 |
|---|---|
| `editor/cm.editor.cms.js` | nowJS GraphQL 브라우저 클라이언트 어댑터. CMS 저장·재열기·저장본 미리보기 조회 및 오류 전달 |
| `editor/cm.editor.controller.js` | 저장 이후 다음 수정의 `draftRevOid` 갱신, 재열기, 읽기 전용 모드 전환·복귀, Stage 3 검증 훅 |
| `editor/cm.editor.canvas.js` | 편집과 같은 엔진 렌더 경로를 재사용하되 읽기 전용에서는 선택·하이라이트를 끔 |
| `pagejs/stage8.js`, `templates/ui25d/editor.html` | 기존 클라이언트를 어댑터에 연결하고 CMS 콘텐츠 OID 열기·저장본 미리보기·편집 복귀를 제공 |
| `ui25d-stage8.test.cjs`, `ui25d-stage8-smoke.cjs` | fetch 모킹으로 CSRF·요청·응답, draft 포인터, 편집값 재열기, 읽기 전용 렌더링 및 오류 표시 검증 |
| `aiworks/todos/2026_12/todo_20261201.md` | #134 Stage 2 완료 기록 |

`editor/`, `pagejs/`는 WebJar `base/ui25d/`, 템플릿·테스트는 `now-cm-webui`의 `src/main/resources`, `src/test/js` 기준이다. 기존 엔진·서버·의존성은 변경하지 않았다.

## 2. 확인한 서버 계약

- **전송**: `POST <nowJS baseUrl>/graphql`. WebJar `base/gql/gql.cm.js`의 `nowJS.gql.getQueryUrl()`과 `nowJS.gql.call()`을 그대로 사용한다. 두 함수가 URL, 브라우저 세션, CSRF 메타 헤더(`_csrf_header`/`_csrf`), 설정된 암호화를 담당한다. `base/pagejs/server.value.js`가 `baseUrl`을 설정하며 관리자 서버 `src/main/resources/application.yml`의 `spring.graphql.http.path`는 `/graphql`이다.
- **SDL 근거 경로**: `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/`. 컨트롤러 근거 경로: `now-cms/now-cms-graphql-service-default-controller/src/main/java/com/nowone/cms/graphql/controller/`.

| 용도 | 호출 및 요청·응답 필드 | 코드 근거 |
|---|---|---|
| 저장 | `mutation editSceneDraft($input: CmsContentInput!)` → `cmsContent.edit(input: $input) { oid draftRevOid }`. `input`: `oid`, `cntTitle`, `cntType: "SCENE"`, `bodyFormat: "JSON"`, `cntBody`(직렬화한 Scene), 기존 `draftRevOid`; 기존 값이 전달되면 `cntSummary`, `metaJson`, `seoTitle`, `seoDescription`, `canonicalUrl`, `robots`, `ogImageMediaOid`, `changeNote`. | `cms.content.graphqls`; `CmsContentMutationGqlController.edit()`; `CmsContentGraphQlInput.updateCommand()`; `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/dto/CmsContent.java`의 `Input`. 서버가 회사·소유자·감사 값을 설정한다. |
| 재열기·미리보기 | `query loadSceneDraft($oid: String!)` → `cmsContent.get(oid: $oid) { oid cntType draftRevOid }` 및 `cmsContent.revisions(cntOid: $oid) { oid cntOid cntTitle cntSummary bodyFormat cntBody metaJson seoTitle seoDescription canonicalUrl robots ogImageMediaOid changeNote }`. `cntOid`와 `draftRevOid`가 일치하는 이력만 사용한다. | `cms.content.graphqls`의 `get`/`revisions`, `cms.contentrevision.graphqls`의 `CmsContentRevision.cntBody`; `CmsContentQueryGqlController`의 `revisions()` 및 `DefaultCmsContentService.listRevisions()` → `DefaultCmsContentRevisionService.listByContent()`. |

저장 성공 응답의 `draftRevOid`는 편집 문서와 별도로 갱신한다. 미리보기는 서버 `cntBody`를 다시 조회하고, 편집 버퍼를 저장하거나 덮어쓰지 않은 채 동일 투영·Camera·Object Factory 렌더 경로로 넘긴다. 미리보기에서는 선택·하이라이트·편집 컨트롤을 끄고, 복귀하면 편집 버퍼가 그대로 유지된다. 반면 **저장본 열기**는 편집 버퍼를 저장본으로 교체한다.

## 3. 검증

Node 스크립트는 작업 트리 루트에서 각 파일을 `node now-cm/now-cm-webui/src/test/js/<파일>`로 직접 실행했다.

| 대상 | Stage 1 최종 | Stage 2 최종 | Stage 2 종료 코드 |
|---|---:|---:|---:|
| `ui25d-stage1.test.cjs` ~ `ui25d-stage6.test.cjs` (순서대로) | 9/10/7/4/16/13 | 9/10/7/4/16/13 | 각각 `0` |
| `ui25d-stage8.test.cjs` | 6 | 9 | `0` |
| `ui25d-stage8-smoke.cjs` | 1 | 2 | `0` |
| 합계 | 66 | 70 | 전부 통과 |

```sh
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-mvc-server:now-admin-mvc-server:test -x :now-cm:now-cm-webui:minifyJS
```

Gradle 종료 코드 `1`: Stage 1 착수 기준선과 동일하게 CMS 3개 모듈 `52/52`, `318/318`, `89/89`, 관리자 `39/42` 통과. 기존 실패는 다음 세 건뿐이다.

1. `CmsTemplateRenderingTest.cmsPages_shouldRenderGridTreeAndCompoundFragments`
2. `SecurityConfigAuthorizationTest.addRolesUrls_shouldIncludeHiPatterns`
3. `SecurityConfigAuthorizationTest.getRolesUrls_shouldIncludeAllProtectedUrls`

기준선 대비 `(모듈, classname, name, 결과)` 501건을 Stage 1 보고서 방식으로 대조했다. SHA-256 `9ce0e0809c69a38cb8999440a0e976f3f57a2870c644b58760aa47b7340d939a` 일치, 비교 종료 코드 `0`. 신규·변경·누락 0건, 스킵 0건이다.

`GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 코드 `0`, HTML 미생성. `git diff --cached --check`와 `git status --short --branch --untracked-files=all`로 허용 파일과 `dist` 미포함을 확인했다.

## 4. 미실행(NOT_RUN) 및 한계

- 기존 Stage 0~6 CDP 스모크와 실제 브라우저 수동 검증·CMS 네트워크 호출은 환경 미제공으로 NOT_RUN. 신규 테스트는 순수 Node와 fetch·DOM·Phaser 스텁만 사용했다.
- `dist` 재생성 및 독립 `:now-cm:now-cm-webui:test`는 Batch §8 부작용 제외로 NOT_RUN. `dist`는 작업 트리에서 생성되지 않았고 Git에 포함되지 않았다.
- 공개 미리보기 URL을 제공하는 관리자 서버 계약과 미저장 스냅샷을 서버에서 미리보는 계약은 없다. 따라서 외부 링크를 열지 않으며, 이번 미리보기는 현재 엔진 경로가 지원하는 화면 내 오브젝트 배치까지 검증했다. 프리셋·행동·콘텐츠 전체 실행 및 실제 관리자 페이지 진입 경로는 후속 단계에서 검증한다.

## 5. Stage 3 인계 — 구조화 검증 오류

- `mountStage8(..., { onValidate })`에 서버 검증 호출을 연결한다. 훅은 `{ sceneJson: string, runtime: boolean }`을 받아 `Promise<Array<{ path: string, reason: string }>>`을 반환한다. 저장은 편집 문서(`runtime=false`), 미리보기는 서버에서 읽은 저장본(`runtime=true`)을 검증하며, 빈 목록이면 액션을 계속한다.
- `path`는 **작성용 Scene JSON 경로**이며 GraphQL 실행 경로 배열과 다르다. 예: `[{ path: "objects[1].visual.asset", reason: "등록되지 않은 참조" }]`. `$.` 접두사는 선택이고 배열 인덱스는 0부터 시작한다. 저장 오류는 문서의 객체·필드와 연결한다. 저장본 검증 오류는 미저장 문서에 잘못 표시하지 않도록 목록에만 표시하고 미리보기 진입을 막는다.
- 기존 mutation 실패 메시지는 상태 영역에 표시되며 원본 GraphQL `errors`는 예외의 `graphqlErrors`에 유지한다. 서버 구조화 목록이 없는 현재에는 임의 위치를 추정하지 않는다.
