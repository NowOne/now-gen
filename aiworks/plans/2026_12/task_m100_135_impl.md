# #135 구현계획서 v1 — UI25D Stage 9: AI Generator·AI NPC·A2UI 연동

> 수행계획서: [task_m100_135.md](task_m100_135.md) v1 — 2026-12-01 Batch 모드 승인(Stage 1~4 사전 일괄)
> 설계 근거: ui25d 설계서 v0.5 §19~20 · §22 · §24(Stage 9)

## 1. 전제와 규칙

- 엔진(`base/ui25d/core`, `scene`, `object`, `visual`, `content`, `interaction`, `editor` 등 **기존 모듈 수정 금지**) 위에 얹는 `base/ui25d/ai/` 계층만 신설한다.
- **외부 LLM API 연동 없음**(수행계획 §2-1). `AiProvider` 계약 + 로컬 결정론적 규칙 공급자로 검증하고 실제 연동은 별도 Issue 인계.
- **`now-cms` 서버 소스 수정 금지.** 생성 초안 검증은 기존 #134 검증 쿼리 `cmsSceneValidation.validate(sceneJson, runtime)`를 재사용하고, 저장·미리보기는 기존 `cmsContent.edit`·`cmsPreviewToken` 흐름을 재사용한다(신규 서버 경로 없음).
- AI NPC 추론 호출은 **기존 등록 API Registry ref(`stage3-object-summary`)만** 사용한다. `cm.api.registry.js`는 엔진 모듈이므로 수정하지 않으며, 실패·취소는 기존 파라미터 검증 오류·`AbortSignal`·timeout 경로로 유도해 검증한다.
- 신규 의존성(프레임워크·번들러·npm) 추가 금지. UI25D JS는 WebJar 정적 리소스로 직접 제공된다.
- 허용 목록 밖 파일·엔진 변경·새 의존성이 필요해지면 Batch 강제 중단(§3.1.4) 후 보고한다. 미결 설계 결정은 추정하지 않고 중단한다.

## 2. Stage 정의

### Stage 1 — AI Generator 계약과 로컬 결정론적 공급자

- 신규 `base/ui25d/ai/` 모듈(순수 ES/IIFE 모듈, 기존 `base/ui25d` 스타일 준용):
  - `cm.ai.provider.js` — `AiProvider` 공급자 계약(`generate(request, signal)` → 구조화 생성 결과)과 **로컬 결정론적 규칙 공급자**. 자연어 지시문(한국어·영어 패턴 매칭)을 의도(`create-scene`/`add-object`/`move-object`/`add-content`/`add-behavior`/`remove-object`)로 해석해 **등록 컴포넌트·Preset만으로** Scene JSON 초안·변경본을 산출한다. 임의 JavaScript·표현식 평가·미등록 컴포넌트는 생성하지 않는다(§19·§22.4).
  - `cm.ai.schema.meta.js` — `cm.registry.js`(읽기 전용)에서 등록 컴포넌트·Preset 메타데이터를 수집해 공급자에게 허용 목록을 제공한다.
  - `cm.ai.generator.js` — 생성·변경 오케스트레이션: 현재 Scene JSON 유지 시 왕복 보존, 생성 결과 → 기존 `validateSceneDraft`(#134 `cm.editor.cms.js` 재사용, `runtime=false` 작성용) 검증, **검증 실패 시 초안 상태만 유지하고 기존 발행 상태·저장본을 변경하지 않음**, 성공 시 Stage 8 에디터(`cm.editor.model.js` `load()`)로 열어 확인·수정.
- 신규 `pagejs/stage9.js` + 템플릿 `templates/ui25d/ai.html`(기존 `editor.html` 관례 준수) — 프롬프트 입력·초안 미리보기·검증 결과 표시·에디터로 열기.
- 테스트: `ui25d-stage9.test.cjs` + `ui25d-stage9-smoke.cjs`(fetch 모킹) — 의도 해석·초안 생성·변경 왕복, 검증 통과/실패 분기(실패 시 발행 상태 불변), 미등록 컴포넌트 요구 지시문 거부.
- 검증: node 실행 종료 코드 0. 서버 소스 변경 없음.

### Stage 2 — AI NPC 추론 호출 계약

- `base/ui25d/ai/cm.ai.npc.js` — NPC Behavior 정의(Scene JSON 내 behavior 유형, `apiRef: 'stage3-object-summary'` 등 **등록 ref만** 허용)와 추론 호출 래퍼:
  - 트리거 시에만 `cm.api.registry.js`의 등록 ref로 조회를 호출한다(매 프레임 호출 금지, §23).
  - 실패·취소: 기존 Action 취소 계약(`cm.action.executor.js` 재사용)으로 전파 — 파라미터 검증 오류(미등록 조회), `AbortSignal` 취소, timeout 각 경로에서 캐릭터 상태를 호출 전 안정 상태로 복귀하고 재시도하지 않는다.
  - **AI 호출 없는 일반 실행**: behavior 트리거 없이 Scene을 실행하면 네트워크 호출 0건을 회귀로 증명한다.
- 테스트: `ui25d-stage9.test.cjs` NPC 케이스 확장 — 성공 대사 반영, 실패·취소 상태 복귀, 미트리거 실행 시 fetch 0건.
- 검증: node 실행 종료 코드 0. `Ui25dApiController`·`cm.api.registry.js` 변경 없음.

### Stage 3 — A2UI 어댑터

- `base/ui25d/ai/cm.ai.a2ui.js` — HTML UI 어댑터(§19):
  - **등록된 콘텐츠 유형만** HTML 매핑(기존 Content 렌더러·ContentWindow sandbox 재사용)해 창으로 표시한다.
  - 미등록 유형·허용 범위 밖 데이터(스키마 외 필드·한도 초과)는 **구조화 오류로 거부**하고 임의 렌더·폴백 렌더를 하지 않는다(§22.1 서버 검증 원칙의 클라이언트 보조).
- 테스트: 등록 유형 매핑 승인 케이스, 미등록 유형 거부, 범위 밖 데이터 거부, 거부 시 기존 표시 상태 유지.
- 검증: node 실행 종료 코드 0.

### Stage 4 — 통합 회귀·샘플·최종 보고

- Stage 9 샘플 Scene `now-admin-mvc-server/src/main/resources/ui25d/stage9-scene.json`(생성기·NPC behavior·A2UI 콘텐츠 포함) 추가 및 `Ui25dApiController`에 `GET /adm/api/ui25d/scenes/stage9` 매핑(기존 stage 매핑 관례 준수, + 컨트롤러 테스트).
- 통합 검증: `./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-mvc-server:now-admin-mvc-server:test` 종료 코드 0 · 신규 실패 0 · 기준선 초과 실패 0. JS 테스트·스모크 전체(stage1~9) 통과. CMS 미리보기 재현 스모크(fetch 모킹)로 "생성 장면이 미리보기에서 재현"을 증명.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 갱신.
- `aiworks/working/2026_12/task_m100_135_stage4.md`, 최종 `aiworks/report/2026_12/task_m100_135_report.md`(자동 승인 Stage vs 직접 승인 구분, 수락 기준별 증거, NOT_RUN, 실제 LLM 연동·Stage 10 인계) 작성.

## 3. 검증 명령과 회귀 기준선

| 시점 | 명령 | 기준 |
|---|---|---|
| Stage 1 착수 | 위 4개 gradle 모듈 테스트 + 기존 JS 테스트(stage1~8) | 기준선 기록(모듈별 결과·실패 목록) |
| 각 Stage 종료 | 해당 JS 테스트·스모크 | 종료 코드 0 · 신규 실패 0 |
| Stage 4 | §2 Stage 4 통합 + graphify | 종료 코드 0 · 신규 실패 0 · 기준선 초과 실패 0 |
| 미실행 | WebUI `dist/` 재생성, 실제 LLM API 호출, 실 브라우저 수동 조작 | §4 검증 정책상 제외 → "미실행" 명시 |

## 4. 롤백

- 롤백 단위 = Stage 커밋 1개. 실패 시 해당 Stage 커밋 revert. 미완료 Stage는 커밋하지 않고 중단 보고.

## 5. 허용 파일 목록 (수행계획서 §5와 동일)

`now-cm/now-cm-webui/src/main/resources/{META-INF/resources/webjars/nowjs/2.0.0/base/ui25d/ai/**, META-INF/resources/webjars/nowjs/2.0.0/base/ui25d/pagejs/stage9*.js, templates/ui25d/**, ../src/test/js/ui25d-stage9*.cjs}`, `now-mvc-server/now-admin-mvc-server/src/main/{java/com/nowone/web/mvc/controller/Ui25dApiController.java(+테스트), resources/ui25d/**}`, `aiworks/plans|working|report|todos`의 #135 문서, `.scratch/workflow/state/task_github_135.md`, `graphify-out/**`.

금지: `base/ui25d/core`·`scene`·`object`·`visual`·`content`·`interaction`·`editor` 등 기존 엔진·에디터 모듈 수정, `now-cms/**` 서버 소스 수정, `dist/` 커밋, 신규 의존성, 외부 LLM 연동, 파일 삭제·이동.

## 6. 승인 요청

- 구현계획서 v1과 Stage 1~4 소스 수정·로컬 검증·단계 커밋에 대한 승인을 요청한다(수행계획서 Batch 사전 일괄 승인과 별개).
- 승인 시 Stage 1~4를 자동 진행한다. 각 Stage는 검증 통과 후 다음 Stage로 자동 진행하고, 강제 중단 조건 발생 시 즉시 중단 후 보고한다. 최종 보고서 승인·통합(merge·push)·Issue 종료는 별도 승인 대상이다.
