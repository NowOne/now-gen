# #134 구현계획서 v1 — UI25D Stage 8: Visual Editor를 통한 Scene 저작

> 수행계획서: [task_m100_134.md](task_m100_134.md) v1 — 2026-12-01 Batch 모드 승인(Stage 1~4 사전 일괄)
> 설계 근거: ui25d 설계서 v0.5 §2 · §16 · §18 · §24 · §22.1(서버 검증 원칙)

## 1. 전제와 규칙

- 엔진(`base/ui25d/core`, `scene`, `object`, `visual`, `content`, `interaction` 등 **기존 모듈 수정 금지**) 위에 얹는 에디터 계층만 신설한다.
- 신규 의존성(프레임워크·번들러·npm) 추가 금지. UI25D JS는 WebJar 정적 리소스로 직접 제공된다(`base/ui25d/**`).
- 저장·검증·발행의 최종 방어선은 서버(Stage 7 `CmsSceneValidator`)다. 화면 검증은 보조이며 서버 검증을 대체하지 않는다.
- 관리자 GraphQL SDL 위치: `now-admin-mvc-server/src/main/resources/graphqlall/cms/*.graphqls`. CMS GraphQL 컨트롤러 위치: `now-cms/now-cms-graphql-service-default-controller/src/main/java/com/nowone/cms/graphql/controller/`.
- 허용 목록 밖 파일·엔진 변경·새 의존성이 필요해지면 Batch 강제 중단(§3.1.4) 후 보고한다. 미결 설계 결정은 추정하지 않고 중단한다.

## 2. Stage 정의

### Stage 1 — 에디터 기반(팔레트·캔버스·인스펙터·직렬화)

- 신규 `base/ui25d/editor/` 모듈(순수 ES 모듈, 기존 `base/ui25d` 스타일 준용):
  - `cm.editor.model.js` — 편집 문서 모델(Scene JSON ↔ 편집 상태), object 추가·삭제·속성 변경, `serialize()`/`load(sceneJson)` 왕복
  - `cm.editor.palette.js` — `cm.registry.js` 기반 등록 컴포넌트 목록·유형별 필터
  - `cm.editor.canvas.js` — 기존 렌더러·Object Factory·Camera를 재사용한 편집 캔버스(선택 오버레이 포함)
  - `cm.editor.inspector.js` — 선택 object의 Transform·visual/motion 속성 편집 폼 생성
  - `cm.editor.errors.js` — 서버 검증 오류(경로·원인) → 편집 상태 경로 매핑(하이라이트 대상 산출)
  - `cm.editor.controller.js` — 상태·팔레트·캔버스·인스펙터·오류 패널 연결, 저장/미리보기 액션
  - `pagejs/stage8.js` — 에디터 페이지 부트스트랩(기존 `pagejs/stage*.js` 관례 준수)
- 신규 템플릿 `now-cm-webui/src/main/resources/templates/ui25d/editor.html` — 팔레트·캔버스·인스펙터·오류 패널 레이아웃, `base/ui25d` 모듈 script 로딩(기존 `templates/ui25d/test.html` 관례 준수)
- 테스트: `now-cm-webui/src/test/js/ui25d-stage8.test.cjs` + `ui25d-stage8-smoke.cjs` — 편집→직렬화→재로드 왕복 일치, object 추가/삭제/속성 변경, 팔레트 구성, 오류 경로 매핑, 저장 payload 생성(Stage 2 계약과 1차 정의)
- 검증: node 실행 스크립트 종료 코드 0. 서버 소스 변경 없음.

### Stage 2 — CMS 저장·미리보기 연동

- 에디터 저장 액션 → CMS GraphQL `cmsContent.edit`(`CmsContentInput`, 본문 `cntBody`=Scene JSON, 포맷 JSON)로 저장. 기존 nowjs GraphQL 클라이언트 호출 패턴을 재사용하고, CMS GraphQL 엔드포인트 경로는 기존 코드·설정에서 **확인된 값만** 사용(추정 금지).
- 미저장 상태 미리보기: `cmsPreviewToken` 발급(`cntOid`·`cntPath`·`cntLocale`) 후 기존 미리보기 경로로 Runtime 미리보기 실행 → 편집 결과와 미리보기 일치 검증.
- 재열기: `cmsContent` / `cmsContent.revisions` 조회로 서버가 저장한 리비전 본문을 받아 `model.load()` → 설정 유지 확인.
- 테스트: JS 스모크(fetch 모킹)로 저장 payload·미리보기 토큰 발급·재로드 경로 검증, 서버 측 기존 계약 테스트는 변경 없음.

### Stage 3 — 오류 계약(서버 구조화 오류 + 화면 표시)

- `now-cms-cmm` `CmsSceneValidator`: 기존 `validateAuthoring/validateRuntime`(void, 예외) **유지**하고, 구조화 오류를 반환하는 API를 추가(예: `validateDetailed(sceneJson, runtime)` → 경로·코드·원인 목록). 기존 호출자·테스트 영향 없음(호환 유지).
- 서버 노출: CMS GraphQL 검증 쿼리(`cms.scenevalidation` 또는 `cms.content` 확장 중 최소 변경 쪽) + 컨트롤러(`now-cms-graphql-service-default-controller`) + SDL(`graphqlall/cms/`). 화면은 서버가 계산한 오류를 **표시만** 한다.
- 화면: `cm.editor.errors.js`가 오류 경로를 편집 상태 경로로 매핑해 목록(경로·원인) 표시와 대상 하이라이트. 저장 시도 시 서버 오류를 받아 목록 갱신(무음 실패 금지).
- 테스트: `CmsSceneValidatorTest`에 구조화 오류 케이스(경로·원인) 추가, GraphQL 컨트롤러 테스트, JS 스모크(오류 표시·경로 매핑).
- Stage 7이 인계한 `Ui25dApiController` Stage 7 fixture 매핑(`GET /adm/api/ui25d/scenes/stage7`)은 본 Stage 또는 Stage 4에서 최소 추가한다(기존 stage1~4 매핑 관례 준수).

### Stage 4 — 통합 회귀·샘플·최종 보고

- 에디터용 샘플 Scene `now-admin-mvc-server/src/main/resources/ui25d/stage8-scene.json` 추가(등록 컴포넌트·콘텐츠 참조 포함) 및 관리자 페이지 연결.
- 통합 검증: `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-mvc-server:now-admin-mvc-server:test` 종료 코드 0 · 신규 실패 0 · 기준선 초과 실패 0. JS 스모크 전체(기존 stage1~7 + stage8) 통과.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 갱신.
- `aiworks/working/2026_12/task_m100_134_stage4.md`, 최종 `aiworks/report/2026_12/task_m100_134_report.md`(자동 승인 Stage vs 직접 승인 구분, 수락 기준별 증거, NOT_RUN, Stage 9/10 인계) 작성.

## 3. 검증 명령과 회귀 기준선

| 시점 | 명령 | 기준 |
|---|---|---|
| Stage 1 착수 | 위 4개 gradle 모듈 테스트 + 기존 JS 스모크 | 기준선 기록(모듈별 결과·실패 목록) |
| 각 Stage 종료 | 해당 모듈/JS 테스트 | 종료 코드 0 · 신규 실패 0 · 기준선 초과 실패 0 |
| Stage 4 | §2 Stage 4 통합 + graphify | 동일 |
| 미실행 | WebUI `dist/` 재생성, 브라우저 수동 조작 | §8 검증 정책상 제외 → "미실행" 명시 |

## 4. 롤백

- 롤백 단위 = Stage 커밋 1개. 실패 시 해당 Stage 커밋 revert. 미완료 Stage는 커밋하지 않고 중단 보고.

## 5. 허용 파일 목록 (수행계획서 §5와 동일)

`now-cm/now-cm-webui/src/main/resources/{META-INF/resources/webjars/nowjs/2.0.0/base/ui25d/editor/**, META-INF/resources/webjars/nowjs/2.0.0/base/ui25d/pagejs/stage8*.js, templates/ui25d/**, ../src/test/js/ui25d-stage8*.cjs}`, `now-cms/now-cms-cmm/src/**/CmsSceneValidator*.java`, `now-cms/now-cms-graphql-service-default-controller/src/**`, `now-mvc-server/now-admin-mvc-server/src/main/{java/com/nowone/web/mvc/controller/Ui25dApiController.java, resources/graphqlall/cms/*.graphqls, resources/ui25d/**}`, `aiworks/plans|working|report|todos`의 #134 문서, `.scratch/workflow/state/task_github_134.md`, `graphify-out/**`.

금지: `base/ui25d/core`·`scene`·`object`·`visual`·`content`·`interaction` 등 기존 엔진 모듈 수정, `dist/` 커밋, 신규 의존성, 파일 삭제·이동.

## 6. 승인 요청

- 구현계획서 v1과 Stage 1~4 소스 수정·로컬 검증·단계 커밋에 대한 승인을 요청한다(수행계획서 Batch 사전 일괄 승인과 별개).
- 승인 시 Stage 1~4를 자동 진행한다. 각 Stage는 검증 통과 후 다음 Stage로 자동 진행하고, 강제 중단 조건 발생 시 즉시 중단 후 보고한다. 최종 보고서 승인·통합(merge·push)·Issue 종료는 별도 승인 대상이다.
