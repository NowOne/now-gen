# #135 작업 4단계 완료 — 샘플·관리자 매핑·통합 회귀·Graphify

[GitHub #135](https://github.com/NowOne/now-msa/issues/135) · `m100` · `local/task135`(Worktree `../wt/task135/now-msa`) · [구현계획서 v1](../../plans/2026_12/task_m100_135_impl.md) §2 Stage 4. Batch 사전 일괄 승인에 따라 자동 진행했다.

## 구현

- `now-admin-mvc-server/src/main/resources/ui25d/stage9-scene.json`(신규) — 생성기 문서 골격 + NPC behavior object(`behavior.ref: stage9-npc-stage-marker` + 최상위 `behaviors` 정의) + A2UI `bubble` static 콘텐츠.
- `Ui25dApiController` — `GET /adm/api/ui25d/scenes/stage9` 원본(`JsonNode`, `no-store`) 매핑 추가(기존 stage7 관례).
- `Ui25dApiControllerTest` — stage9 라우트 보존 검증 + 샘플이 기존 `CmsSceneValidator` 작성용·실행용 검증을 모두 통과하는 검증 2건 추가.
- `ui25d-stage9-smoke.cjs` — 생성 문서 → CMS 저장본 `onPreview` → 문서 일치(미리보기 재현) 케이스 추가.

## 회귀 과정 기록 — NPC 표현의 서버 계약 부합 수정

첫 통합 회귀에서 `aiSamplePassesAuthoringAndRuntimeValidation`이 실패했다. **서버 작성 문서 계약(§16.1)은 이벤트 액션에 `{type, target}`만 허용**하므로 `events.click`의 `requestApi`(`ref`,`params`)가 거부됐다. 이벤트 액션이 아닌 **등록 Behavior 정의**로 전환했다(`stage7` 샘플의 `behaviors`+`object.behavior` 관례 재사용 — behaviors ref는 Registry 외부 참조라 서버가 로컬 검증 제외, §22와 부합):

- 샘플·`cm.ai.provider.js`(add-behavior가 `behavior` 참조 + `behaviors` 정의 생성)·`cm.ai.npc.js`(`stage9-npc-<objectId>` 관례에서 등록 API 호출 파생, 접두사·허용 대상 `stage-marker`/`walker` 사전 검증)·JS 테스트 갱신.
- 컨트롤러 테스트의 응답 단언을 `behavior.ref`/`behaviors[0].ref`로 갱신.
- `now-cms/**`·`cm.api.registry.js`·엔진 모듈 수정 0건(전 과정 유지).

## 검증 결과

| 검증 | 결과 |
| --- | --- |
| Gradle 4개 모듈(`-x minifyJS`, `--offline`, MS949 데몬 옵션) | CMS `56/56`·`318/318`·`93/93` 통과. 관리자 `43/46` — 실패 3건은 #134 기준선과 동일한 작업지시자 지정 기존 실패(`CmsTemplateRendering` 1 + `SecurityConfigAuthorization` 2). **신규 실패 0·기준선 초과 실패 0·stage9 신규 테스트 2건 통과**. `gradle-final2.log` |
| Node JS 전체(stage1~9) | **91/91** 통과(stage1~8 70 + stage9 21). 스모크 5/5 종료 0. `js-final2.log` |
| Gradle 실행 환경 | JDK 25 실행자가 시스템 CP949로 @argfile을 읽어 한국어 사용자 경로가 깨지는 문제를 Stage 1에서 해결(`-Dorg.gradle.jvmargs=-Dfile.encoding=MS949`). 원본 저장소에서도 동일 증상 재현 → #135 변경 무관 |
| Graphify 갱신 | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0. 43,762 노드·68,324 엣지·3,603 커뮤니티, `graph.html` 미생성. `graphify.log` |
| NOT_RUN | 실제 LLM API 호출(범위 밖), WebUI `dist` 재생성, 실브라우저 수동 조작 |

## 다음 단계

최종 결과보고서(`aiworks/report/2026_12/task_m100_135_report.md`) 작성 후 작업지시자 최종 승인을 요청한다. 통합(merge·push)·Issue 종료는 별도 승인 대상이다.
