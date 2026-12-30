# #134 최종 결과보고서 — UI25D Stage 8: Visual Editor를 통한 Scene 저작

- Issue: [GitHub #134](https://github.com/NowOne/now-msa/issues/134) — `[UI25D] Stage 8 — Visual Editor를 통한 Scene 저작`
- Provider/Project: `github` / `NowOne/now-msa` · Milestone: `V1.0.0`(`m100`)
- 작업 브랜치: `local/task134`(Worktree `../wt/task134/now-msa`, 기준 `local/devel` @ `994f1e332`)
- 실행 모드: **Batch**(수행계획서 v1 `mode: BATCH`, Stage 1~4 사전 일괄 승인)
- 설계 근거: [ui25d 설계서 v0.5](https://github.com/NowOne/now-msa/blob/377029af60b625b6a726d403483956a157fccf8a/docs/prd/ui25d/ui25d-design-v0.5.md) §2 · §16 · §18 · §24

## 1. 요약

기존 now-cms 저장·미리보기·발행 흐름(Stage 7) 위에 **Visual Editor 계층**을 얹었다. 엔진(`base/ui25d/core`·`scene`·`object`·`visual`·`content`·`interaction`)은 수정하지 않았고, 에디터는 `base/ui25d/editor/` 신규 모듈로만 구성했다. 서버는 Stage 7의 `CmsSceneValidator` 를 구조화 오류 API로 확장해 **검증 결과를 서버가 계산해 화면에 전달**한다(§22.1 서버 검증 원칙 준수).

- **에디터**: `cm.editor.model`(편집 문서 모델·왕복 직렬화) / `cm.editor.palette`(레지스트리 기반 컴포넌트 목록) / `cm.editor.canvas`(기존 렌더러·Object Factory·Camera 재사용) / `cm.editor.inspector`(속성 편집) / `cm.editor.errors`(서버 오류 경로 매핑·하이라이트) / `cm.editor.controller`(연결·저장·미리보기 액션) / `cm.editor.cms`(CMS 연동) + `pagejs/stage8.js` + `templates/ui25d/editor.html`
- **저장**: CMS GraphQL `cmsContent.edit`(`CmsContentInput`, `cntType='SCENE'`, `bodyFormat='JSON'`) — 서버가 작성용 검증을 수행하고 리비전을 생성한다.
- **미리보기**: 저장된 draft 리비전을 서버에서 다시 읽어(기존 `cmsContent`·`cmsContent.revisions` 조회) 편집기 런타임 모드로 렌더. 편집 화면과 같은 엔진·같은 본문이라 일치가 구성상 보장된다.
- **오류 계약**: `CmsSceneValidator.validateDetailed(sceneJson, runtime)` → `[{path, reason, code}]`. CMS GraphQL `cmsSceneValidation { validate(sceneJson, runtime) { path reason code } }` 로 노출되어 화면의 오류 패널이 **위치와 원인**을 표시하고 대상을 하이라이트한다. 저장 실패를 삼키지 않고 노출한다.

## 2. 자동 승인 Stage vs 직접 승인 항목

### 사전 일괄 승인(계획서 v1 §6 승인)으로 자동 진행한 Stage

| Stage | 커밋 | 내용 |
|---|---|---|
| 1 | `d0a581c63` | 에디터 기반(모델·팔레트·캔버스·인스펙터·오류 매핑·컨트롤러) + 템플릿 + pure-node 테스트 |
| 2 | `1341d5c79` | CMS 저장(`cmsContent.edit`)·저장본 미리보기·재열기 연동 |
| 3 | `d1d6687b2` | 서버 구조화 오류 API + CMS GraphQL 검증 쿼리 + 화면 오류 표시 |
| 4 | (본 커밋) | 편집기 샘플·Stage 7 원본 fixture 매핑·관리자 진입 경로·통합 회귀·최종 보고 |

각 Stage 는 검증 통과(종료 코드 0 또는 기준선 3건 외 실패 0)를 조건으로 §3.1.2 자동 진행 규칙에 따라 넘어갔다.

### 직접(명시적) 승인을 받은 항목

| 항목 | 승인 근거 |
|---|---|
| 수행계획서 v1(BATCH, Stage 1~4 + §5 허용 파일 + 예산 120분/30파일/6커밋) | 2026-12-01 작업지시자 "이 계획서를 batch 모드로 승인" |
| 구현계획서 v1(Stage 1~4 소스 수정·로컬 검증·단계 커밋) | 2026-12-01 작업지시자 "승인" |
| Stage 4 범위 확장 1줄(`cfg.template.mappings.xml` 템플릿 매핑) | 2026-12-01 작업지시자 "승인 — 매핑 1줄 추가" |

### 별도 승인 대기

- **최종 결과보고서 승인**(본 문서)
- 통합(`local/devel` merge)·`devel` push·Issue 종료 — 최종 승인 이후 별도 요청

## 3. 수락 기준별 충족 증거

**기준 1 — 비개발자 역할로 기존 Scene을 열어 사물·콘텐츠를 편집하고, 저장 후 다시 열었을 때 설정이 유지되며 Runtime 미리보기와 일치한다.**

- 편집·팔레트·인스펙터: `base/ui25d/editor/cm.editor.model.js`·`palette.js`·`inspector.js`, `templates/ui25d/editor.html` (Stage 1)
- 저장: `cmsContent.edit` 로 `cntType='SCENE'`·`bodyFormat='JSON'` 본문 저장 — `cm.editor.cms.js`, Stage 2
- 재열기 설정 유지: 서버가 저장한 리비전 본문을 `cmsContent`·`cmsContent.revisions` 로 읽어 `controller.load(savedCntBody, ...)` — Stage 2. 순수 node 테스트로 "저장 → 재조회 → 모델 상태 복원" 검증
- Runtime 미리보기 일치: 저장본을 서버에서 재조회해 **같은 엔진 모듈**로 렌더(편집 affordance 비활성) — Stage 2. 미저장 스냅샷 미리보기는 서버 계약상 불가이므로 저장 후 미리보기 방식으로 확정

**기준 2 — 알 수 없는 컴포넌트·필드와 잘못된 참조가 발행되지 않으며 오류의 위치와 원인을 화면에서 확인할 수 있다.**

- 서버 계산 오류: `CmsSceneValidator.validateDetailed` — 경로(`cntBody.objects[0].visual.asset` 형태)·원인·코드 반환 (Stage 3)
- 오류 미발행: 발행(Stage 7 `publishRevision`)·미리보기(`DefaultCmsPreviewTokenService.validate`)는 실행용 검증을 통과해야만 진행되므로 알 수 없는 컴포넌트·필드·잘못된 참조는 발행되지 않는다. 편집 화면은 `runtime=false`(작성용) 검증 결과를 저장 시 표시, `runtime=true`(실행용) 결과를 미리보기 시 표시
- 위치·원인 화면 표시: `cm.editor.errors.js` 가 서버 오류 경로를 편집 상태 경로로 매핑해 오류 패널 목록(경로·원인)과 하이라이트로 표시 — Stage 3. Stage 4 에디터 샘플은 서버 작성용·실행용 검증을 모두 통과함(`Ui25dApiControllerTest.editorSamplePassesAuthoringAndRuntimeValidation`)

## 4. 검증 명령·종료 코드

| 시점 | 명령 | 종료 코드 | 결과 |
|---|---|---|---|
| Stage 1 착수 기준선 | gradle 4모듈(`-x minifyJS`) | 1 | 기존 실패 3건(기준선), 그 외 통과 |
| Stage 1 최종 | node stage1~6 + stage8 | 0 | 59 + 7건 통과 |
| Stage 2 최종 | node + gradle 4모듈 | 0 / 1 | 70건 통과 / 기존 3건만 실패 |
| Stage 3 최종 | node + gradle 4모듈 | 0 / 1 | 72건 통과 / 기존 3건만 실패 (cmm 56·service-default 318·graphql-controller 93·admin 39/42) |
| Stage 4 최종 | node stage1~6 + stage8 | 0 | 전부 통과 |
| Stage 4 최종 | gradle 4모듈(`-x minifyJS`) | 1 | cmm 56·service-default 318·graphql-controller 93·admin 41/44 = 511건 중 기존 3건만 실패, 신규 실패 0 |
| Graphify | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 0 | 정상 종료 |
| 샘플 검증 | `Ui25dApiControllerTest.editorSamplePassesAuthoringAndRuntimeValidation` | 0 | 작성용·실행용 오류 목록 모두 빈 목록 |

## 5. NOT_RUN 목록

| 항목 | 사유 |
|---|---|
| 브라우저/CDP 스모크(Stage 0~6) | `UI25D_CDP_PORT`·`UI25D_TEST_ID`·`UI25D_TEST_PASSWORD` 미설정(Batch §8 제외) |
| 로그인 세션 실제 HTTP GraphQL 호출 | 동일 환경 제약 |
| WebUI 단존 Gradle 테스트 | `minifyJS` 유발 `dist` 재생성 회피 |
| `dist/` 재생성 | Batch §8 제외(gitignore 대상) |
| 실제 브라우저 수동 조작 검증 | 위 환경 제약. 순수 node 테스트로 편집·저장·오류 표시 로직 검증 |

## 6. 범위 조정 기록

1. **회전(rotation) 편집 미제공** — Scene JSON 계약에 `rotation` 필드가 없다(설계서 §16 예제는 `transform{x,y,z}`, `CmsSceneValidator.TRANSFORM_FIELDS={x,y,z,scale}`, 엔진 `cm.transform.js` 미지원). `transform.rotation` 추가는 새 계약 필드 생성이므로 별도 설계 과제로 인계. 대신 로드한 Scene의 미지의 transform 필드는 직렬화 시 그대로 보존한다(테스트로 검증).
2. **미리보기 계약** — 관리자 서버에 미리보기 렌더 URL 계약이 없다(`cmsPreviewToken.issue` 는 토큰만 반환, `POST /api/cms/preview/validate` 는 admin 서버가 의존하지 않는 모듈 소속). 따라서 미리보기는 "저장본 재조회 후 편집기 내 런타임 렌더" 방식이며 미저장 스냅샷 미리보기는 제공하지 않는다.
3. **Stage 7 fixture 제공 방식** — `stage1`~`stage4` 의 `Resolved` 형태와 달리 Stage 7은 §16 원본 JSON을 별도 경로(`/adm/api/ui25d/scenes/stage7/raw`)로 제공. 기존 계약은 불변.
4. **템플릿 매핑 1줄 범위 확장** — 관리자 진입 경로(`/page/ui25d-editor`)를 위해 `cfg.template.mappings.xml` 1줄 추가. 작업지시자 명시 승인.

## 7. 기준선 기존 실패 3건(본 작업과 무관)

`CmsTemplateRenderingTest.cmsPages_shouldRenderGridTreeAndCompoundFragments`, `SecurityConfigAuthorizationTest.addRolesUrls_shouldIncludeHiPatterns`, `SecurityConfigAuthorizationTest.getRolesUrls_shouldIncludeAllProtectedUrls` — 착수 시점 `local/devel` 에서 이미 실패하던 항목으로, 본 작업 범위 밖이라 수정하지 않았다. 별도 Issue 이관 권고.

## 8. Stage 9·10 인계

- Stage 9(AI): `CmsSceneValidator` 오류 경로·사유를 AI 보조 저작에 활용하는 경로.
- Stage 10(멱등성 API): 변경 API 도입 시 `Idempotency-Key` 계약(§22.3) 필요. 현재는 계약 정의만 유지.
- 회전 편집 지원 시: 설계서 §16 + `CmsSceneValidator` + 엔진 `cm.transform.js` 동시 변경이 필요한 별도 설계 과제.
