# #133 Stage 4 완료 보고서 — 통합 회귀·보안 검증·샘플 실행

- Issue: [GitHub #133](https://github.com/NowOne/now-msa/issues/133) — `[UI25D] Stage 7 — now-cms 저장·리비전·미리보기·발행`
- Milestone: `m100`(V1.0.0) · 작업 브랜치: `local/task133`(Worktree `../wt/task133/now-msa`)
- Hyper-Waterfall 상태: `FINAL_REPORT_DRAFTED`(최종 승인 대기) · Batch 모드(Stage 1~4 사전 일괄 승인)
- 구현 근거: [구현계획서 v1 §2 Stage 4](../../plans/2026_12/task_m100_133_impl.md) · 설계서 v0.5 §16·§22
- 기준선: Stage 3 최종(5개 모듈 종료 코드 0, 510건 통과)

## 1. 변경 파일

| 파일 | 구분 | 내용 |
|---|---|---|
| `now-mvc-server/now-admin-mvc-server/src/main/resources/ui25d/stage7-scene.json` | 신규 | 발행 고정본을 대표하는 Stage 7 정적 Scene fixture(§16 구조, 참조 버전 고정) |
| `aiworks/report/2026_12/task_m100_133_report.md` | 신규 | 최종 결과보고서 |
| `aiworks/working/2026_12/task_m100_133_stage4.md` | 신규 | 본 보고서 |
| `aiworks/todos/2026_12/todo_20261201.md` | 수정 | #133 섹션 Stage 4 완료·최종 승인 대기 표기 |
| `graphify-out/graph.json`·`GRAPH_REPORT.md` | 갱신 | Graphify 증분 갱신(저장소 `.gitignore` 대상이라 커밋 불가, 워크트리 반영) |

### 샘플 fixture 설계와 범위 제약

- `stage7-scene.json` 은 **발행 리비전 본문(고정 원본)을 대표**한다: §16 통합 구조(schemaVersion/id/name/scene/assets/objects/windows/behaviors)와 참조 계약 버전 고정(`version` 필드)을 담았고, 기존 엔진 샘플 자산(`/webjars/.../ui25d/samples/marker.svg`)을 재사용한다.
- fixture 가 실제 발행 가능본임을 **`CmsSceneValidator.validateRuntime` 스크래치 실행으로 검증**했다(종료 결과: `RUNTIME VALIDATION PASS`). 1차 실행에서 `content.source`·`renderer` 의 `version` 필드가 허용 집합(§16 예제 기준)에 없어 거부된 것을 계약에 맞게 수정 후 통과했다 — 버전 고정은 asset·window·behavior·이벤트 참조에 적용한다.
- **범위 제약(엔진 변경 불필요, 연결은 인계)**: 기존 샘플 공급 관례는 `Ui25dApiController`(Java)가 `ui25d/stageN-scene.json` 을 읽어 `/adm/api/ui25d/scenes/stageN` 으로 노출한다. 이 Issue 의 허용 파일 목록(수행계획서 §5)은 `now-admin-mvc-server` 의 `resources/ui25d/**`·`graphqlall/cms/**` 만 포함하고 **Java 컨트롤러는 범위 밖**이다. 따라서 정적 fixture 추가까지만 수행하고, `/adm/api/ui25d/scenes/stage7` endpoint 연결과 관리자 화면 연동은 후속(WebUI 편집기 Stage 8) 인계 사항으로 기록한다. 엔진(`now-cm-webui`) 변경은 불필요하므로 Batch 중단 조건에 해당하지 않는다.

## 2. 통합 회귀 결과

```bash
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-persistence-jpa:test :now-cms:now-cms-graphql-service-default-controller:test :now-cms:now-cms-webmvc-server:test
```

| 시점 | 종료 코드 | 결과 |
|---|---|---|
| 기준선(Stage 3 최종) | 0 | 510건 통과 |
| Stage 4 최종 | 0 | cmm 52 · service-default 318 · persistence-jpa 36 · graphql-controller 89 · webmvc-server 15 = **510건, 실패 0, 스킵 0** (Stage 4 는 now-cms 소스 변경 없음 — 전 모듈 기준선 유지) |

신규 실패 0 · 기준선 초과 실패 0. WebUI `dist/*.min.js.map` 재생성 없음.

## 3. 보안 체크리스트(§22.1) — 저장·미리보기·발행 경로 증명 표

| 필수 항목 | 증명 테스트(Stage·클래스·메서드) |
|---|---|
| 저장 경로 서버 독립 검증(작성용 Schema — 알 수 없는 필드 거부·ID 유일·이름 공간) | Stage 1 `CmsSceneValidatorTest.최상위_알_수_없는_필드는_거부한다`·`Object_ID_중복은_거부한다`·`원형_오염_키는_차단한다`, `DefaultCmsContentServiceTest.SCENE_저장은_알_수_없는_필드가_있으면_거부한다`·`SCENE_초안_저장은_작성용_검증을_통과하고_JSON_포맷을_기본으로_쓴다` |
| 저장 경로 서버 독립 검증(실행용 Schema — REVIEW/PUBLISHED 대상 저장) | Stage 1 `DefaultCmsContentServiceTest.SCENE_리뷰_제출은_실행_가능한_정의만_허용한다`·`SCENE_리뷰_승인_발행은_실행용_검증을_통과해야_한다`·`SCENE_발행_전환도_실행용_검증을_적용한다` |
| 참조 계약(visual.asset→assets·behavior.ref→behaviors·openWindow target→windows) | Stage 1 `CmsSceneValidatorTest.정의되지_않은_asset_참조는_실행용에서_거부한다`·`정의되지_않은_window_대상_openWindow는_실행용에서_거부한다`·`image_visual은_asset이_없으면_실행용에서_거부한다`·`grid_layout은_행렬_수가_없으면_실행용에서_거부한다` |
| 미리보기 서버 독립 검증(실행 불가 정의 거부) | Stage 2 `CmsPreviewTokenIntegrationTest.SCENE_미리보기는_실행가능한_정의만_허용한다`·`SCENE_미리보기는_작업중_리비전_본문을_검증한다`(실DB) |
| 발행 재검증(실행용)·게시 실패 동작 | Stage 3 `CmsContentTransactionIntegrationTest.SCENE_실행_불가_정의는_발행에서_거부되고_기존_서비스본을_유지한다`(실DB), `DefaultCmsContentPubEventServiceTest.SCENE_실행_불가는_발행_실패로_FAILED를_기록한다`·`SCENE_실행_불가는_즉시_발행에서_그대로_실패한다` |
| 버전 고정·발행본 불변 | Stage 3 `CmsContentTransactionIntegrationTest.SCENE_발행은_통과본을_고정하고_라우트가_서비스한다`(라우트가 고정 본문을 바이트 그대로 서비스, 실DB) |
| 권한(미인가 차단 — 토큰 기반 공개 경로) | Stage 2 `DefaultCmsPreviewTokenServiceTest.변조된_토큰은_Scene_미리보기에서도_같은_오류로_거부한다`(본문 재검증 전 `ACCESS_DENIED`, `verify(never())` 증명), `CmsPreviewTokenIntegrationTest.만료_폐기_변조는_같은_오류로_거부된다` |
| 테넌트 격리(스키마 분리) | Stage 2 `CmsPreviewTokenIntegrationTest.다른_스키마에서_발급된_토큰은_거부된다`(별도 H2 스키마=타테넌트, 실DB), `DefaultCmsContentServiceTest.회사_값이_달라도_콘텐츠는_저장된다`(회사 값은 격리 조건 아님 원칙 고정) |
| 리뷰 독립성(자기리뷰 금지 등 기존 규칙의 SCENE 동일 적용) | 기존 `DefaultCmsContentServiceTest.작성자는_자기_콘텐츠를_승인할_수_없다` 등이 SCENE 저장 경로 확장 후에도 동일 통과(Stage 1~4 회귀) |

## 4. Graphify 갱신

- 명령: `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` → 종료 코드 **0**. 46,440 노드·117,155 엣지·2,346 커뮤니티 재구축, `graph.json`·`GRAPH_REPORT.md` 갱신. HTML(`graph.html`) 미생성·기존 파일 없음(저장소 정책 준수).
- `graphify-out/` 은 저장소 `.gitignore` 대상(추적 이력 없음)이므로 갱신분은 워크트리에만 반영하고 커밋하지 않는다.
- 부속 경고(기존 환경 요인, 본 작업 무관): `tree_sitter_sql` 미설치로 `.sql` 기여 없음, `pypdf` 미설치로 PDF 추출 생략.

## 5. 미실행 항목(NOT_RUN)

| 항목 | 사유 |
|---|---|
| WebUI `dist/` 재생성 | §8 검증 정책상 Batch 검증 제외 |
| 관리자 서버 부작용 테스트(기동·화면 E2E) | 동일 |
| `stage7-scene.json` 의 API endpoint 연결(`/adm/api/ui25d/scenes/stage7`) | 허용 파일 목록 밖(Java 컨트롤러) — Stage 8 인계 |
| `.min.js.map` 복원 | 이번 실행에서 재생성 자체가 없었음 |

## 6. 위험·인계 사항(Stage 8~10)

1. **Stage 8(WebUI 편집기) 인계**: stage7 샘플 endpoint 연결, 편집기의 저장·미리보기·발행 UI 호출 계약(서버 검증 오류 `DATA_VALIDATE_ERROR` + JSON 경로 인자 노출 방식 확정).
2. **Stage 9(AI) 인계**: 작성용 검증 통계(오류 JSON 경로)를 AI 피드백에 활용 가능 — `CmsSceneValidator` 예외 인자 형식 유지 필요.
3. **Stage 10(Network) 인계**: 멱등성(§22.3)은 계약 정의 수준으로 유지(본 Issue 미구현, §24.2 기준).
4. 미정의 컴포넌트 스키마(motion·animation 등)는 형태 검사에 그침 — 런타임 스키마 확정 시 `CmsSceneValidator` 허용 필드 집합 확장(별도 작업).
5. `schedule()` 예약 시점 미검증(발행 시점 재검증 규격 §22.2 유지) 및 어워커 FAILED 실DB 통합은 기존 `CmsPubEventWorkerIntegrationTest` 구성이 담당 — 본 Issue 회귀로 상태 머신 정상 확인.

## 7. 다음 단계

- 최종 결과보고서([task_m100_133_report.md](../../report/2026_12/task_m100_133_report.md)) 작성 완료 — **작업지시자 최종 승인 대기**. 승인 후 로컬 통합(`local/devel`)·`devel` push·Issue 종료는 별도 승인 대상이다.
