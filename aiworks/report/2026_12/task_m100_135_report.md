# #135 최종 결과 — UI25D Stage 9: AI Generator·AI NPC·A2UI 연동

[GitHub #135](https://github.com/NowOne/now-msa/issues/135) · `m100` · `local/task135`(Worktree `../wt/task135/now-msa`) · 2026-12-01. [수행계획서 v1](../../plans/2026_12/task_m100_135.md)와 [구현계획서 v1](../../plans/2026_12/task_m100_135_impl.md)에 따라 Batch 작업 1~4단계를 구현하고 로컬 검증을 마쳤다. 최종 보고 승인을 기다린다.

## 구성 요약

- **AI Generator**(`ai/cm.ai.provider.js`·`cm.ai.schema.meta.js`·`cm.ai.generator.js`): `AiProvider` 공급자 계약 + 로컬 결정론적 규칙 공급자가 자연어를 5개 의도(create-scene·add-object·move-object·remove-object·add-behavior)로 해석해 등록 컴포넌트·Preset만으로 작성 문서를 생성·변경한다. 임의 JavaScript·표현식·미등록 컴포넌트·범위 밖 좌표는 거부한다(§19·§22.4). 생성 초안은 기존 #134 서버 검증 쿼리(`cmsSceneValidation.validate`, 작성용)로 검증하며 **검증 실패는 초안만 반환하고 저장·발행 상태를 변경하지 않는다**. 저장·미리보기는 Stage 8 에디터의 기존 `cmsContent.edit`·`cmsPreviewToken` 흐름을 재사용한다(서버 신규 경로 0건).
- **AI NPC**(`ai/cm.ai.npc.js`): 서버 작성 문서 계약상 이벤트 액션이 `{type,target}`만 허용함을 통합 회귀에서 확인하고, NPC 추론 호출을 **등록 Behavior 정의**(`behaviors`+`object.behavior`, Registry 외부 참조)로 표현한다. `stage9-npc-<objectId>` 관례에서 등록 API Registry ref(`stage3-object-summary`)만 호출하고 접두사·허용 대상을 사전 검증한다. 상태 머신(idle→calling→responding/aborted/failed→idle), 중복 트리거 차단, 취소·늦은 응답 무시, 실패 시 재시도 없음. **behavior 없는 실행은 Registry 접근 자체가 없다.**
- **A2UI**(`ai/cm.ai.a2ui.js`): 등록된 DOM 콘텐츠 유형(`bubble`)만 최소 HTML로 매핑하고 이중 방어(문자 이스케이프 + 최소 태그 화이트리스트)를 적용한다. 미등록 유형·canvas 백엔드·static 외 source·200자 초과·unknown 필드는 **#134 구조화 오류 형식으로 거부**하고 폴백 렌더·기존 표시 변경이 없다. `CmContentWindow`의 등록 화면 전용 계약을 우회(srcdoc·임의 URL)하지 않고 `attach(display)` 주입 계약으로 연결한다.
- **샘플·관리자 매핑**: `stage9-scene.json`(NPC behavior + bubble 콘텐츠)과 `GET /adm/api/ui25d/scenes/stage9`(원본·`no-store`) 추가. 컨트롤러 테스트 2건이 샘플의 서버 작성용·실행용 검증 통과를 증명한다.

## 수락 기준 대비 결과

| 기준 | 결과 |
| --- | --- |
| 자연어로 생성·변경한 장면이 기존 Schema·참조·인가 검증을 통과하고 CMS 미리보기에서 재현된다. 검증 실패는 기존 발행 상태를 바꾸지 않는다. | 달성. 생성 초안이 기존 #134 검증 쿼리(서버 `CmsSceneValidator` 작성용)를 통과하고(관리자 테스트 2건 증명), 스모크가 생성 문서 → CMS 저장본 `onPreview` → 문서 일치(미리보기 재현)를 검증한다. 검증 실패 분기는 저장 호출 0건·발행 상태 불변을 단위·스모크로 증명했다. |
| 생성된 일반 페이지가 AI 호출 없이 실행된다. | 달성. behavior가 없는 실행 경로에서 Registry query 호출 0건을 단위 테스트로 증명한다(매 프레임 호출 금지 구조적 보장). |
| NPC 실패·취소 검증 | 달성. 미등록 ref/파라미터·AbortSignal 취소·늦은 응답 무시·중복 트리거 차단 각 경로에서 상태가 idle로 복귀하고 재시도 없음. |
| A2UI의 미등록 유형·허용 범위 밖 데이터 거부 | 달성. 미등록 preset·canvas 백엔드·api source·빈 텍스트·200자 초과·unknown 필드가 구조화 오류로 거부되고 폴백 렌더가 없다. |

## 검증 결과

- **Node JS**: stage1~9 통합 **91/91** 통과(기존 70 + 신규 21), 스모크 5/5 종료 0.
- **Gradle**(`-x minifyJS`, `--offline`): CMS `56/56`·`318/318`·`93/93` 통과, 관리자 `43/46`(실패 3건은 #134 기준선과 동일한 작업지시자 지정 기존 실패). **신규 실패 0·기준선 초과 실패 0.**
- **Graphify**: 갱신 실행(`GRAPHIFY_VIZ_NODE_LIMIT=0`, HTML 미생성).
- 기존 엔진·에디터·ContentWindow·Registry·`now-cms/**` 서버 소스 수정 **0건**. 허용 목록 밖 변경 없음(§5·§6 준수).
- **환경 장애 해결(기록)**: JDK 25 `java` 실행자가 시스템 CP949로 @argfile을 읽어 한국어 사용자 경로가 깨지는 문제로 Gradle 테스트 실행자가 즉시 종료됐다(원본 저장소에서도 동일 → #135 무관). 실험으로 원인을 입증하고 `-Dorg.gradle.jvmargs=-Dfile.encoding=MS949` 데몬 옵션으로 해결했다.
- NOT_RUN: 실제 LLM API 호출(설계상 범위 밖 — `AiProvider` 계약 구현 대상), WebUI `dist` 재생성(Batch 검증 제외), 실브라우저 수동 조작(자동화 스모크로 대체), Edge·Safari·실기기·운영 환경.

## 커밋

| 작업 단계 | 산출물 | 커밋 |
| --- | --- | --- |
| 1 | [AI Generator 계약과 로컬 결정론적 공급자](../../working/2026_12/task_m100_135_stage1.md) | `00788e9db` |
| 2 | [AI NPC 등록 API 기반 추론 호출 계약](../../working/2026_12/task_m100_135_stage2.md) | `3324bd0a9` |
| 3 | [A2UI 등록 유형 HTML 어댑터와 거부 계약](../../working/2026_12/task_m100_135_stage3.md) | `35ae4626b` |
| 4 | [샘플·관리자 매핑·통합 회귀·Graphify](../../working/2026_12/task_m100_135_stage4.md) | 최종 보고 커밋 |

## 남긴 후속 과제(범위 밖 기록)

- 실제 LLM API 연동 — `AiProvider` 계약을 구현하는 별도 공급자(외부 시스템 연동이라 Batch 금지, 별도 Issue 권장). 병행해 @argfile CP949/UTF-8 인코딩 문제의 재발 방지 문서화(`docs/troubleshooting/`)도 제안한다.
- NPC behavior ref의 서버 측 구체적 스키마 검증(현재는 Registry 외부 참조로 형식만 검사), A2UI 추가 유형 매핑(`board`·`shelf`의 HTML 표현), Stage 10(네트워크·멀티플레이·협업·Quest).

**승인 요청:** 이 최종 결과보고서의 승인을 요청한다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
