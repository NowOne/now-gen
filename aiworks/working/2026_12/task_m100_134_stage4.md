# #134 Stage 4 완료보고서 — 통합 회귀·샘플·최종 보고

- Issue: [GitHub #134](https://github.com/NowOne/now-msa/issues/134) — `[UI25D] Stage 8 — Visual Editor를 통한 Scene 저작`
- 실행 모드: Batch(수행계획서 v1 `mode: BATCH`, Stage 1~4 사전 일괄 승인)
- 브랜치: `local/task134`(Worktree `../wt/task134/now-msa`, 기준 `local/devel` @ `994f1e332`)

## 1. 변경 파일

| 파일 | 내용 |
|---|---|
| `now-mvc-server/now-admin-mvc-server/src/main/resources/ui25d/stage8-scene.json` | 신규 — 편집기 샘플 Scene(등록 컴포넌트·콘텐츠 창·transform·behavior). 작성용·실행용 서버 검증 통과 |
| `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/controller/Ui25dApiController.java` | `GET /adm/api/ui25d/scenes/stage7/raw` 추가 — Stage 7 발행 고정본(§16 원본 JSON) 원형 제공. 기존 stage1~4 매핑과 `Ui25dSceneDefinition` 계약은 불변 |
| `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/controller/Ui25dApiControllerTest.java` | 2건 추가 — 원본 제공 계약(no-store, `$.scene.projection.type`, `$.presets` 없음), 편집기 샘플의 작성용·실행용 검증 통과 |
| `now-cm/now-cm-webui/src/main/resources/templates/ui25d/test.html` | Stage 8 편집기 진입 링크(`/page/ui25d-editor`) |
| `now-mvc-server/now-admin-mvc-server/src/main/resources/config/cfg.template.mappings.xml` | `ttpl.page.ui25d-editor` → `ui25d/editor` 매핑 1줄 — **작업지시자 승인으로 허용 목록 밖 1줄 확장** |

## 2. Stage 7 fixture 응답 계약

- 기존 `stage1`~`stage4` 매핑은 `Ui25dSceneDefinition.Resolved`(Runtime 해석·평탄화 결과)를 반환한다. Stage 7 fixture는 CMS Revision에 저장된 **발행 고정본 원본(§16)** 이므로 같은 형태로 변환하면 발행본 정보가 소실된다.
- 따라서 별도 경로 `GET /adm/api/ui25d/scenes/stage7/raw` 에서 §16 원본 JSON을 그대로 반환한다(기존 `/adm/**` 인가 경로, GET + JSON + `no-store` 동일).
- `Ui25dSceneDefinition`·기존 매핑은 변경하지 않았다.

## 3. 관리자 진입 경로

- 라우트: `/page/ui25d-editor` (템플릿 매핑 `ttpl.page.ui25d-editor`). `DefaultPageTemplateHtmlHttpAction.checkUrlAccessible` 에 따라 로그인 필요.
- 진입 링크: 기존 UI25D 테스트 페이지(`/page/ui25d-test`) 우측 상단 `Scene 편집기` 버튼.
- XML 인가 설정·관리자 UI 구조 변경 없음.

## 4. 검증

| 검증 | 결과 | 종료 코드 |
|---|---|---|
| `node src/test/js/ui25d-stage{1..6}.test.cjs` | 59건 통과 | 0 |
| `node src/test/js/ui25d-stage8.test.cjs`, `ui25d-stage8-smoke.cjs` | 통과 | 0 |
| `./gradlew :now-cms:now-cms-cmm:test` | 56건 통과 | 0 |
| `./gradlew :now-cms:now-cms-service-default:test` | 318건 통과 | 0 |
| `./gradlew :now-cms:now-cms-graphql-service-default-controller:test` | 93건 통과 | 0 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test -x :now-cm:now-cm-webui:minifyJS` | 44건 중 41건 통과, 실패 3건(기존 기준선) | 1 |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 정상 종료 | 0 |

**기존 기준선 실패 3건**(작업 착수 시점 `local/devel` 에서 이미 실패, 본 작업과 무관):

1. `CmsTemplateRenderingTest.cmsPages_shouldRenderGridTreeAndCompoundFragments`
2. `SecurityConfigAuthorizationTest.addRolesUrls_shouldIncludeHiPatterns`
3. `SecurityConfigAuthorizationTest.getRolesUrls_shouldIncludeAllProtectedUrls`

신규 실패 0 · 기준선 초과 실패 0.

## 5. NOT_RUN

| 항목 | 사유 |
|---|---|
| 브라우저/CDP 스모크(Stage 0~6) | `UI25D_CDP_PORT`·`UI25D_TEST_ID`·`UI25D_TEST_PASSWORD` 미설정(Batch §8 제외) |
| 로그인 세션 실제 HTTP GraphQL 호출 | 동일 환경 제약 |
| WebUI 단독 Gradle 테스트 | `dist` 재생성 유발(`minifyJS` 제외 명령 사용) |
| `dist/` 재생성 | Batch §8 제외. `dist` 는 gitignore 대상이라 커밋 유입 불가 |

## 6. 위험·후속

- 회전(rotation) 편집 미제공 — Scene JSON 계약에 `rotation` 필드가 없음(설계서 §16·검증기·엔진 모두 미정의). 지원하려면 별도 설계 변경 필요.
- 관리자 서버에 미리보기 URL 계약이 없어 미리보기는 "저장본 재조회 후 편집기 내 런타임 렌더" 방식이다.
- Stage 9(AI)·Stage 10(멱등성 API) 인계.
