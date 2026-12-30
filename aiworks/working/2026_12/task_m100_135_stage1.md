# #135 작업 1단계 완료 — AI Generator 계약과 로컬 결정론적 공급자

[GitHub #135](https://github.com/NowOne/now-msa/issues/135) · `m100` · `local/task135`(Worktree `../wt/task135/now-msa`) · [구현계획서 v1](../../plans/2026_12/task_m100_135_impl.md) §2 Stage 1. Batch 사전 일괄 승인(수행계획서 v1 §6)에 따라 자동 진행했다.

## 구현

`base/ui25d/ai/` 신규 모듈 3개(기존 엔진·에디터·CMS 수정 0건):

- `cm.ai.schema.meta.js` — 작성 문서 허용 메타 수집(Asset·형식·허용 URL), 읽기 전용
- `cm.ai.provider.js` — `AiProvider` 공급자 계약(외부 LLM 연동은 별도 구현이 이 계약을 구현)과 `LocalRuleProvider`(자연어 → 5개 의도: create-scene·add-object·move-object·remove-object·add-behavior). 스크립트성 지시문·미등록 컴포넌트·범위 밖 좌표 거부, 원본 미관련 필드 보존
- `cm.ai.generator.js` — `CmAiGenerator.draft()`: 생성 → 기존 #134 검증 계약(`onValidate({sceneJson, runtime:false})`) → 통과/실패 분기. **저장·발행 API 없음, 검증 실패 시 초안만 반환(발행 상태 불변)**

화면 연결: `pagejs/stage9.js` + `templates/ui25d/ai.html`(에디터 관례 준수, 진입 링크 `/page/ui25d-editor`는 `cfg.template.mappings.xml`에서 확인). 초안 자동 전달·저장은 하지 않고 화면에 명시했다.

## 검증 — 착수 기준선과 Stage 1 종료

Gradle 실행 환경 문제를 먼저 해결했다(원본 저장소에서도 동일 실패로 #135와 무관):

- 증상: 테스트 실행자 JVM이 `ClassNotFoundException: GradleWorkerMain`로 즉시 종료.
- 원인: JDK 25 `java` 실행자는 Windows 시스템 코드페이지(CP949)로 @argfile을 읽고 Gradle 데몬은 UTF-8으로 기록한다. 한국어 사용자 경로(`C:\Users\이원준\...`)가 깨져 `gradle-worker.jar`를 찾지 못한다. 실험으로 입증했다(UTF-8 argfile → CNFE, CP949 argfile → 클래스 로딩 성공).
- 해결: `-Dorg.gradle.jvmargs=-Dfile.encoding=MS949 -Xmx2g`로 데몬 실행자가 정상 구동했다. `now-ncf` 등 다른 브랜치의 대규모 삭제로 `local/devel`과 `devel`의 이력이 달라진 탓은 아니다(원본 저장소에서 동일 증상).

| 검증 | 기준선(착수 시, 소스 수정 전) | Stage 1 종료 |
| --- | --- | --- |
| Node stage1~8 `.test.cjs` | 70/70 통과 | 70/70 통과(변경 없음) |
| Node stage9 신규 | — | 11/11 통과, 스모크 종료 0 |
| `now-cms-cmm:test` | 56/56 통과 | 동일 명령 대조(§2 하단) |
| `now-cms-service-default:test` | 318/318 통과 | 동일 |
| `now-cms-graphql-service-default-controller:test` | 93/93 통과 | 동일 |
| `now-admin-mvc-server:test` | 41/44 통과, 실패 3 | 동일 |

- 관리자 실패 3건은 **#134 기준선과 동일한 작업지시자 지정 기존 실패다**: `CmsTemplateRenderingTest.cmsPages_shouldRenderGridTreeAndCompoundFragments`, `SecurityConfigAuthorizationTest.addRolesUrls_shouldIncludeHiPatterns`, `SecurityConfigAuthorizationTest.getRolesUrls_shouldIncludeAllProtectedUrls`. 신규·결과 변경·누락 테스트 0건.
- Gradle 명령: `./gradlew ... 4개 모듈:test -x :now-cm:now-cm-webui:minifyJS --offline`(minify 제외는 #134 관례 — 오프라인에서 closure-compiler jar 미캐시). 관리자 기존 실패로 빌드 종료 코드는 `1`이며 신규 실패 0건 기준 충족.
- 검증 로그: `.scratch/ui25d/135/`(`js-baseline.log`, `gradle-baseline4.log`, `cmm-ms949.log`, 인코딩 실험 `arg-utf8.txt`/`arg-949.txt`).
- NOT_RUN: 실제 LLM API 호출(범위 밖), WebUI `dist` 재생성(Batch 제외), 실브라우저 수동 조작(자동화 스모크로 대체), Graphify(Stage 4).

## 다음 단계 진입 판정(Batch §3.1.2)

1. 사전 일괄 승인 범위(Stage 1) 포함 ✓ 2. Stage 커밋 생성 예정 ✓ 3. 검증 종료 코드 — Node 전량 0, Gradle 신규 실패 0·기준선 초과 실패 0 ✓ 4. 변경 파일 허용 목록 내 ✓ 5. 강제 중단 조건 해당 없음 ✓

→ Stage 2(AI NPC 추론 호출 계약) 자동 진행.
