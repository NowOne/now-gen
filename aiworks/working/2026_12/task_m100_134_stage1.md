# #134 Stage 1 완료보고 — UI25D Scene 에디터 기반

- GitHub #134 · `m100` · `local/task134` · 기준 `994f1e332`. 수행·구현계획 v1, Batch Stage 1~4 사전 일괄 승인 중 Stage 1만 수행했다. 최종 승인·통합·Issue 종료는 별도다.
- 작업 유형: `NEW_FEATURE`, `TEST`; 전체 작업 위험도 `HIGH`. 설치된 Hyper-Waterfall과 Skill Router를 확인해 Batch 범위와 검증 게이트를 적용했다. Java 변경이 없어 Java 코딩 Skill은 적용하지 않았다. `now-cm`, `now-inter`, `now-mvc-server`의 `GLOSSARY.md`는 없었으며 DB 변경은 없다.

## 1. 변경 파일 및 범위 조정

| 파일 | 행 | 변경 |
|---|---:|---|
| `editor/cm.editor.model.js` | 133 | 작성용 JSON 로드·스냅샷·직렬화, 객체 추가·선택·삭제와 개별 속성 편집 |
| `editor/cm.editor.palette.js` | 47 | 기존 `CmRegistry`로 컴포넌트 등록·조회 및 종류 필터 제공 |
| `editor/cm.editor.canvas.js` | 124 | 엔진 Object Factory·Camera·Asset Manager로 배치 표시, 선택·오류 테두리 표시 |
| `editor/cm.editor.inspector.js` | 92 | Transform·visual·motion 및 기존 콘텐츠·Window 참조의 편집 폼 |
| `editor/cm.editor.errors.js` | 16 | 작성용 JSON 오류 경로를 객체 ID/필드 또는 Scene 대상으로 변환 |
| `editor/cm.editor.controller.js` | 196 | 화면 연결, 저장/미리보기 콜백과 CMS 요청 데이터 생성 |
| `pagejs/stage8.js` | 62 | Phaser 기반 페이지 초기화, 초기 예제, 종료 시 자원 정리 |
| `templates/ui25d/editor.html` | 62 | 기존 UI25D 레이아웃 위에 팔레트·캔버스·인스펙터·오류 패널 제공 |
| `ui25d-stage8.test.cjs` / `ui25d-stage8-smoke.cjs` | 115 / 160 | Node 모델·계약 단위 테스트, 스텁으로 에디터 전체 연결 확인 |

`editor/`, `pagejs/`는 WebJar의 `base/ui25d/`, 템플릿·테스트는 `now-cm-webui`의 `src/main/resources`, `src/test/js` 기준이다. 기존 엔진·서버·테스트는 수정하지 않았으며 의존성을 추가하지 않았다.

**범위 조정 — 회전 편집 미제공.** 설계서 v0.5 §16, `CmsSceneValidator` 작성용·실행용 허용 목록, 엔진 `CmTransform`에 `transform.rotation`이 없다. 지시에 따라 `x`, `y`, `z`, `scale`만 편집하고 알 수 없는 Transform 필드 및 중첩 값은 직렬화와 재로드에서 그대로 보존했다(Node 테스트 통과). 보존은 편집기 데이터 손실 방지이며 서버가 해당 필드를 허용한다는 의미는 아니다. 회전 지원은 설계서 §16, `CmsSceneValidator`, 엔진 Transform을 함께 다루는 후속 Issue에 인계한다.

## 2. 검증 — 착수 기준선과 Stage 1 종료

기준선은 소스 수정 없이 측정했다. 두 시점의 서버 검증에 동일 명령을 사용했다.

```sh
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-mvc-server:now-admin-mvc-server:test -x :now-cm:now-cm-webui:minifyJS
```

| Gradle 모듈 | 기준선 | 최종 |
|---|---:|---:|
| `now-cms-cmm` | 52/52 통과 | 52/52, UP-TO-DATE |
| `now-cms-service-default` | 318/318 통과 | 318/318, UP-TO-DATE |
| `now-cms-graphql-service-default-controller` | 89/89 통과 | 89/89, UP-TO-DATE |
| `now-admin-mvc-server` | 39/42 통과, 실패 3 | 39/42 통과, 같은 실패 3 |
| 명령 종료 코드 | `1` | `1` |

작업지시자 지정 기준선 실패만 존재한다.

1. `CmsTemplateRenderingTest.cmsPages_shouldRenderGridTreeAndCompoundFragments` — ContentBoard 단언.
2. `SecurityConfigAuthorizationTest.addRolesUrls_shouldIncludeHiPatterns` — `/hi/**`, `/api/hi/**` 단언.
3. `SecurityConfigAuthorizationTest.getRolesUrls_shouldIncludeAllProtectedUrls` — `/hi/**`, `/api/hi/**` 단언.

테스트 ID별 결과 대조는 종료 코드 `0`이다. 신규·결과 변경·누락 테스트 0건, 스킵 0건. 네 모듈의 JUnit XML에서 `(모듈 경로, classname, name, 결과)`를 모아 정렬한 501개 행을 Python `json.dumps(..., ensure_ascii=False)`로 UTF-8 직렬화한 SHA-256 값은 두 시점 모두 `9ce0e0809c69a38cb8999440a0e976f3f57a2870c644b58760aa47b7340d939a`였다. 결과 문자열은 JUnit 태그 순서 `failure`, `error`, `skipped` 중 첫 일치 이름, 모두 없으면 `pass`다. 아래는 관리자 모듈의 테스트 ID 전수(클래스 이름은 패키지 생략, 결과 표기는 기준선과 최종 공통)다.

| 관리자 테스트 ID | 결과 |
|---|---|
| `CmsContentGraphQlContractTest.저장_입력은_리비전_본문과_SEO_9개_필드를_담는다()` | PASS |
| `CmsContentGraphQlContractTest.콘텐츠_저장_계약은_표준_추가와_수정과_삭제를_노출한다()` | PASS |
| `CmsContentGraphQlContractTest.컨트롤러의_스키마_매핑이_SDL_필드와_대응한다()` | PASS |
| `CmsContentGraphQlContractTest.리비전_직접_쓰기_컨트롤러는_제거되었다()` | PASS |
| `CmsContentGraphQlContractTest.리뷰_직접_쓰기_계약은_제거되었다()` | PASS |
| `CmsContentGraphQlContractTest.리뷰_직접_쓰기_컨트롤러는_제거되었다()` | PASS |
| `CmsContentGraphQlContractTest.구형_결합_저장_입력_타입은_제거되었다()` | PASS |
| `CmsContentGraphQlContractTest.리비전_직접_쓰기_계약은_제거되었다()` | PASS |
| `CmsContentGraphQlContractTest.리뷰_요청_입력은_콘텐츠_oid와_피드백만_담는다()` | PASS |
| `CmsContentGraphQlContractTest.리뷰_계약이_추가되었다()` | PASS |
| `CmsContentGraphQlContractTest.리비전_이력_조회_계약이_추가되었다()` | PASS |
| `BdsHrWebServerApplicationTests.contextLoads()` | PASS |
| `Ui25dApiControllerTest.rejectsInvalidInteractionReferences()` | PASS |
| `Ui25dApiControllerTest.servesRegisteredContentScenesWithoutChangingStageThree()` | PASS |
| `Ui25dApiControllerTest.servesAResolvedSpriteSample()` | PASS |
| `Ui25dApiControllerTest.returnsRegisteredInteractionScenes()` | PASS |
| `Ui25dApiControllerTest.rejectsUnsupportedContentCombinationsAndReferences()` | PASS |
| `Ui25dApiControllerTest.rejectsDuplicateAndUnregisteredOrMismatchedReferences()` | PASS |
| `Ui25dApiControllerTest.servesUncachedContentOnlyToCurrentAdministrator()` | PASS |
| `Ui25dApiControllerTest.checksReadRegistryRoleParametersAndMethod()` | PASS |
| `Ui25dApiControllerTest.rejectsInvalidSpriteFramesAndReferences()` | PASS |
| `Ui25dApiControllerTest.rejectsPathsOutsideTheSampleAndPresetCycles()` | PASS |
| `Ui25dApiControllerTest.rejectsMissingInvalidAndUnknownFields()` | PASS |
| `Ui25dApiControllerTest.servesOnlyTheResolvedSampleWithinTheRequestContext()` | PASS |
| `Ui25dApiControllerTest.resolvesInheritanceAndKeepsOriginalAndResultIndependent()` | PASS |
| `CmsGraphqlSchemaTest.cmsSchema_shouldAssembleFromPerEntityFiles()` | PASS |
| `CmsGraphqlSchemaTest.webuiQueries_shouldValidateAgainstCmsSchema()` | PASS |
| `CmsGraphqlSchemaTest.cmsSchema_shouldDeclareRootEntries()` | PASS |
| `CmsGraphqlSchemaTest.cmsSchema_shouldDeclareContentDomainOperations()` | PASS |
| `CmsMenuAccessTest.seededCmsMenus_shouldRequireGrantedScreenPermission()` | PASS |
| `CmsTemplateRenderingTest.cmsPages_shouldRenderGridTreeAndCompoundFragments()` | FAIL |
| `SecurityConfigAuthorizationTest.getPermitAllUrls_shouldIncludeServerAliveUrls()` | PASS |
| `SecurityConfigAuthorizationTest.getIgnoringUrlArray_shouldIncludeStaticResources()` | PASS |
| `SecurityConfigAuthorizationTest.addRolesUrls_shouldIncludeHiPatterns()` | FAIL |
| `SecurityConfigAuthorizationTest.protectedAndPermitAllUrls_shouldNotOverlap()` | PASS |
| `SecurityConfigAuthorizationTest.getRolesUrls_shouldIncludeAllProtectedUrls()` | FAIL |
| `SecurityConfigAuthorizationTest.getRolesUrls_shouldNotIncludeGraphQlUrlsInTestProfile()` | PASS |
| `SecurityConfigAuthorizationTest.getPermitAllUrls_shouldNotIncludeLoginUrls()` | PASS |
| `SecurityConfigAuthorizationTest.getCsrfIgnoringUrls_shouldIncludeGraphQlInTestProfile()` | PASS |
| `SecurityConfigAuthorizationTest.getPermitAllUrls_shouldIncludeGraphQlUrlsInTestProfile()` | PASS |
| `SecurityConfigAuthorizationTest.getRoles_shouldNotBeEmpty()` | PASS |
| `SecurityConfigAuthorizationTest.getRoles_shouldReturnOnlyAdmin()` | PASS |

### Node 스크립트 분류 및 결과

표의 실행 명령은 작업 트리 루트에서 각각 `node now-cm/now-cm-webui/src/test/js/<파일>`이다.

| 파일 | 분류 | 기준선 종료 코드 / 통과 수 | 최종 종료 코드 / 통과 수 |
|---|---|---|---|
| `ui25d-stage1.test.cjs` | pure Node | `0` / 9 | `0` / 9 |
| `ui25d-stage2.test.cjs` | pure Node | `0` / 10 | `0` / 10 |
| `ui25d-stage3.test.cjs` | pure Node | `0` / 7 | `0` / 7 |
| `ui25d-stage4.test.cjs` | pure Node | `0` / 4 | `0` / 4 |
| `ui25d-stage5.test.cjs` | pure Node | `0` / 16 | `0` / 16 |
| `ui25d-stage6.test.cjs` | pure Node | `0` / 13 | `0` / 13 |
| `ui25d-stage8.test.cjs` | pure Node | 신규 | `0` / 6 |
| `ui25d-stage8-smoke.cjs` | pure Node, DOM·Phaser 스텁 | 신규 | `0` / 1 |
| `ui25d-stage0-smoke.cjs` | 관리자 서버·브라우저/CDP | NOT_RUN | NOT_RUN |
| `ui25d-stage1-smoke.cjs` | 관리자 서버·브라우저/CDP | NOT_RUN | NOT_RUN |
| `ui25d-stage2-smoke.cjs` | 관리자 서버·브라우저/CDP | NOT_RUN | NOT_RUN |
| `ui25d-stage3-smoke.cjs` | 관리자 서버·브라우저/CDP | NOT_RUN | NOT_RUN |
| `ui25d-stage4-smoke.cjs` | 관리자 서버·브라우저/CDP | NOT_RUN | NOT_RUN |
| `ui25d-stage5-smoke.cjs` | 관리자 서버·브라우저/CDP | NOT_RUN | NOT_RUN |
| `ui25d-stage6-smoke.cjs` | 관리자 서버·브라우저/CDP | NOT_RUN | NOT_RUN |

`GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 코드 `0`: `graph.json`·`GRAPH_REPORT.md` 갱신, HTML 미생성. SQL·PDF 추출 의존성 미설치 경고는 있었으나 추가 설치하지 않았다. `graphify-out/`는 Git 무시 경로다.

## 3. 미실행 및 잔여 위험

- 기존 CDP 스모크 및 실제 브라우저 조작: NOT_RUN. 로컬 관리자 서버·격리 탭·`UI25D_CDP_PORT`/`UI25D_TEST_ID`/`UI25D_TEST_PASSWORD` 환경 미제공(Batch §8). 에디터 스모크는 네트워크 없이 DOM·Phaser 스텁으로 실행했다.
- WebUI `dist` 재생성(`minifyJS`): NOT_RUN(Batch §8). `cd9caffa1`의 무시 규칙을 `git check-ignore`로 확인했고 작업 트리에 `dist`가 생성되거나 `git status`에 나타나지 않았다. WebUI 단독 `:now-cm:now-cm-webui:test`도 직접 실행하면 `processResources`가 `minifyJS`를 호출하므로 NOT_RUN(JVM 테스트 소스 없음).
- 페이지 서버 라우팅, CMS 호출, 실제 서버 오류 및 Runtime 미리보기는 이 단계 범위가 아니다. 캔버스는 이미지·스프라이트의 배치를 보여주고 미지원/미해결 렌더링은 대체 표식으로 표시한다. 프리셋·콘텐츠·동작의 실제 해석과 미리보기 일치는 후속 단계에서 검증한다.
- 객체 편집은 고유한 비어 있지 않은 ID가 전제다. 객체 삭제나 참조 편집 시 다른 정의를 자동 고치지 않으며 서버 검증을 대체하지 않는다.

## 4. Stage 2·3 인계 — 훅 및 오류 계약

- `mountStage8(root, { engine, Phaser, sceneJson, context, onSave, onPreview })`. 현재 브라우저 기본 부트스트랩에는 훅이 없어 버튼이 비활성이다. 훅은 동기 또는 Promise 반환이 가능하며 거부/예외는 상태 영역에 표시된다. 에디터는 URL·GraphQL·저장 호출을 자체 실행하지 않는다.
- `onSave({ input })`: `cmsContent.edit` 변수로 넘긴다. `input`은 `oid`, `cntTitle`, `cntType: 'SCENE'`, `bodyFormat: 'JSON'`, 최신 직렬화 문자열 `cntBody`, 그리고 `context`에서 전달된 `draftRevOid`·`cntSummary` 및 리비전 메타데이터만 포함한다. 기존 `draftRevOid`가 있는 경우 반드시 컨텍스트에 포함하고 성공 응답의 최신 리비전 ID로 교체한다. 재열기는 `controller.load(savedCntBody, nextContext)`로 연결한다. 서비스중 포인터·감사·소유권 값은 요청에 넣지 않는다.
- `onPreview({ cntOid, cntLocale, cntPath, sceneJson })`: `cntOid`는 컨텍스트 `oid`다. 앞 세 값만 기존 토큰 발급에 전달한다. `sceneJson`은 현재 미저장 상태의 사본이지 토큰 발급 입력이 아니다. 기존 미리보기 경로가 저장된 리비전을 읽는 경우 미저장 스냅샷을 그대로 읽는다고 가정하지 말고 Stage 2에서 일치 여부를 검증한다.
- `controller.setErrors([{ path, reason }])`: 서버 작성용 경로 예 `objects[1].visual.asset`(`$.` 접두사 선택). 해당 객체·속성이 있으면 캔버스와 인스펙터를 표시하고 그 외에는 Scene 오류로 목록에 표시한다. Stage 3에서는 오류를 계산한 시점과 문서 버전이 같을 때만 반영한다.
