# #133 최종 결과보고서 — UI25D Stage 7: now-cms 저장·리비전·미리보기·발행

- Issue: [GitHub #133](https://github.com/NowOne/now-msa/issues/133) — `[UI25D] Stage 7 — now-cms 저장·리비전·미리보기·발행`
- Provider/Project: `github` / `NowOne/now-msa` · Milestone: `V1.0.0`(`m100`)
- 작업 브랜치: `local/task133`(Worktree `../wt/task133/now-msa`, 기준 `local/devel` @ `f0a63951d`)
- 실행 모드: **Batch**(수행계획서 v1 `mode: BATCH`, Stage 1~4 사전 일괄 승인)
- 설계 근거: [ui25d 설계서 v0.5](https://github.com/NowOne/now-msa/blob/377029af60b625b6a726d403483956a157fccf8a/docs/prd/ui25d/ui25d-design-v0.5.md) §16·§18·§22·§24

## 1. 요약

기존 now-cms 모델(Content·Revision·Route·PreviewToken·PubEvent·Guard)을 재use해 `cnt_type='SCENE'` 콘텐츠의 저작·검증·미리보기·발행 경로를 서버에 통합했다. 신규 테이블·DBML 변경·신규 의존성은 **0건** 이다.

- **검증기**: `CmsSceneValidator`(now-cms-cmm) — 작성용(초안 허용)·실행용(완전) 2수준. 알 수 없는 필드 거부, 종류별 ID 이름 공간·유일성, `id/ref/type/version` 참조 계약, 허용 조합, 원형 오염 키 차단. 기존 `JsonUtil`(Gson) 재use.
- **저장**: `DefaultCmsContentService` — SCENE 저장 시 작성용 검증, 본문 포맷 JSON 강제(기본값 JSON).
- **미리보기**: `DefaultCmsPreviewTokenService.validate` — 토큰 검증 통과 후 SCENE 작업중 리비전 실행용 재검증, 실행 불가 정의 거부.
- **발행**: `DefaultCmsContentService.publishRevision`(라이브 전환 유일 지점)의 실행용 재검증 — 어워커 실패는 `PUBLISH_FAILED`→`FAILED` 로 종료, 기존 서비스중 리비전·본문 불변. 발행본은 저장된 리비전 본문이 고정 원본(참조 버전 포함)이며 `live_rev_oid` 가 정확히 지칭, 기존 Route `resolve`→`getLiveContent` 가 그대로 서비스한다.
- **샘플**: `ui25d/stage7-scene.json` — 발행 고정본 대표 fixture(실행용 검증 통과 확인). API 연결은 허용 목록 제약으로 Stage 8 인계.

## 2. 자동 승인 Stage vs 직접 승인 항목

### 사전 일괄 승인(계획서 v1 §6 승인)으로 자동 진행한 Stage

| Stage | 커밋 | 내용 |
|---|---|---|
| 1 | `d6b234cec` | SCENE 유형·`CmsSceneValidator`·저장·리비전 검증 통합(+기존 기준 실패 2건 계약 갱신) |
| 2 | `9c71500dc` | 미리보기 실행용 재검증·인가·테넌트(스키마) 격리 |
| 3 | `c1c2fccec` | 발행 재검증·버전 고정·Route 실행 증명(주요 소스 변경 0건) |
| 4 | (본 커밋) | 통합 회귀·보안 체크리스트·샘플 fixture·Graphify 갱신 |

각 Stage 은 검증 통과(종료 코드 0·신규 실패 0)를 조건으로 §3.1.2 자동 진행 규칙에 따라 넘어갔다.

### 직접(명시적) 승인을 받은 항목

| 항목 | 승인 근거 |
|---|---|
| 수행계획서 v1(BATCH, Stage 1~4 + §5 허용 파일 + 예산 120분/30파일/6커밋) | 2026-12-01 작업지시자 "이 계획서를 batch 모드로 승인" |
| 구현계획서 v1(Stage 1~4 소스 수정·로컬 검증·단계 커밋) | 2026-12-01 작업지시자 "승인" |

### 별도 승인 대기(본 보고서의 요청 사항)

- **최종 결과보고서 승인**(본 문서) — `approvals.final_report: PENDING`
- 통합(`local/devel` merge), `devel` push, PR/태그, Issue 종료 — 최종 승인 이후 별도 요청

## 3. 수락 기준별 충족 증거

**기준 1 — Scene 저장·리비전별 미리보기·승인·발행 후 기존 Route 실행, 발행 리비전과 참조 버전 고정**

- 저장: `DefaultCmsContentServiceTest.SCENE_초안_저장은_작성용_검증을_통과하고_JSON_포맷을_기본으로_쓴다`(Stage 1)
- 미리보기(리비전별 토큰): `CmsPreviewTokenIntegrationTest.유효한_토큰은_검증된다`·`SCENE_미리보기는_실행가능한_정의만_허용한다`(Stage 2, 실DB)
- 승인·발행: `CmsContentTransactionIntegrationTest.SCENE_발행은_통과본을_고정하고_라우트가_서비스한다`(Stage 3, 실DB) — `live_rev_oid` 갱신, 라우트가 고정 본문을 **바이트 그대로** 서비스(참조 `version` 필드가 본문에 남아 고정 원본이 된다 — 기본안 §2-2, 신규 컬럼 없음)
- Route 실행: 기존 `DefaultCmsRouteService.resolve` → `getLiveContent` 경로 재use(Stage 3 실DB 테스트로 증명)

**기준 2 — 실행 불가 정의는 미리보기·발행에서 거부, 미인가·타테넌트 차단, 초안·발행 상태·게시 실패 동작 검증**

- 실행 불가 정의 거부(미리보기): `CmsPreviewTokenIntegrationTest.SCENE_미리보기는_작업중_리비전_본문을_검증한다`(Stage 2, 실DB)
- 실행 불가 정의 거부(발행): `CmsContentTransactionIntegrationTest.SCENE_실행_불가_정의는_발행에서_거부되고_기존_서비스본을_유지한다`(Stage 3, 실DB)
- 미인가 차단: `DefaultCmsPreviewTokenServiceTest.변조된_토큰은_Scene_미리보기에서도_같은_오류로_거부한다`(Stage 2, 본문 재검증 전 `ACCESS_DENIED`·`verify(never())` 증명)
- 타테넌트 차단: `CmsPreviewTokenIntegrationTest.다른_스키마에서_발급된_토큰은_거부된다`(Stage 2, 별도 스키마=타테넌트 실DB) — `comp_oid` 격리 코드 없이 스키마 분리 원칙 유지
- 초안 상태: 작성용 검증 통과 불완전 초안 저장 허용(`CmsSceneValidatorTest.불완전_초안은_작성용_검증을_통과한다`)
- 게시 실패 동작: `DefaultCmsContentPubEventServiceTest.SCENE_실행_불가는_발행_실패로_FAILED를_기록한다`(Stage 3) — `pub_status='FAILED'`(`error_code='PUBLISH_FAILED'`), 기존 `live_rev_oid`·서비스중 리비전 유지

보안 체크리스트(§22.1) 전체 표는 [Stage 4 보고서 §3](../../working/2026_12/task_m100_133_stage4.md) 참조.

## 4. 검증 명령·종료 코드

| 시점 | 명령 | 종료 코드 | 결과 |
|---|---|---|---|
| Stage 1 기준선(착수) | 5개 모듈 테스트 | 1 | webmvc-server 기존 실패 2건(`FlmMediaValidatorTest`, #112 이후 낡은 단언) — 나머지 통과 |
| Stage 1 최종 | 〃 | 0 | 499건(기존 실패 2건 계약 갱신으로 해소) |
| Stage 2 최종 | 〃 | 0 | 506건 |
| Stage 3 최종 | 〃 | 0 | 510건 |
| Stage 4 최종(통합 회귀) | 〃 | 0 | 510건 — cmm 52 · service-default 318 · persistence-jpa 36 · graphql-controller 89 · webmvc-server 15, 실패 0 · 스킵 0 |
| Graphify 갱신 | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 0 | 46,440 노드·117,155 엣지, `graph.json`·`GRAPH_REPORT.md` 갱신(`graphify-out/` 은 `.gitignore` 대상 — 워크트리 반영만) |
| Stage 7 fixture 실행용 검증 | `CmsSceneValidator.validateRuntime` 스크래치 실행 | 0 | `RUNTIME VALIDATION PASS` |

## 5. 미실행(NOT_RUN) 목록

| 항목 | 사유 |
|---|---|
| WebUI `dist/` 재생성 | §8 검증 정책상 Batch 검증 제외 |
| 관리자 서버 부작용 테스트(기동·E2E) | 〃 |
| `stage7-scene.json` API endpoint 연결(`/adm/api/ui25d/scenes/stage7`) | 허용 파일 목록(§5) 밖의 Java 컨트롤러 — Stage 8 인계 |
| API Registry·멱등성(§22.3) 구현 | §24.2 기준상 계약 정의 수준만 유지 |

## 6. 변경 규모 요약

- 신규: `CmsSceneValidator`(약 800줄)·`CmsSceneValidatorTest`(17건)·`stage7-scene.json`·보고서 5부
- 수정: `CmsConst`(SCENE)·`DefaultCmsContentService`(저장·전이 검증 분기)·`DefaultCmsPreviewTokenService`(미리보기 재검증)·테스트 5종 확장·`FlmMediaValidatorTest`(기존 기준 실패 계약 갱신)
- 변경 없음: DBML·GraphQL 스키마·now-cm-webui 엔진·발행 이벤트 서비스(Stage 3 주요 소스 0건)
- 커밋 4건(d6b234cec·9c71500dc·c1c2fccec·Stage 4) — 예산(6커밋) 이내, push/merge 없음

## 7. 위험·후속 인계(Stage 8~10)

1. **Stage 8(WebUI 편집기)**: stage7 샘플 endpoint 연결, 편집기↔서버 검증 오류 계약(`DATA_VALIDATE_ERROR` + JSON 경로) 노출 방식 확정.
2. **Stage 9(AI)**: `CmsSceneValidator` 오류 경로 인자를 AI 작성 보조 피드백에 활용(인자 형식 유지 필요).
3. **Stage 10(Network)**: 멱등성 변경 API 구현(§22.3 계약만 존재).
4. 미정의 컴포넌트 스키마(motion 등) 확장·`schedule()` 예약 시점 미검증(발행 시점 재검증 규격 유지)·어워커 FAILED 실DB 통합은 기존 `CmsPubEventWorkerIntegrationTest` 구성이 담당.

## 8. 승인 요청

- 본 최종 결과보고서의 승인을 요청한다. 승인 시 로컬 통합(`local/devel`) 이후 `devel` push·Issue 종료 절차를 별도로 요청한다.
