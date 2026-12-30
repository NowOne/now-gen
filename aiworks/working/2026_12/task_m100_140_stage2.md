# #140 Stage 2 완료보고서 — 소비 경로·회귀 검증

- Issue: [GitHub #140](https://github.com/NowOne/now-msa/issues/140) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task140` · Worktree `../wt/task140/now-msa` · Stage 1 커밋 `e6228db9d`
- 상태: `STAGE_IMPLEMENTING` (Stage 2/3) · Batch 사전 일괄 승인 범위
- 선택된 Skill: `hyper-waterfall`, `skill-router` — 소비 경로 회귀와 컴파일 영향 검증

## 1. 변경 범위

소스 변경 없음. Stage 2는 검증 단계다. 허용 목록 밖 파일은 건드리지 않았다.

| 파일 | 변경 |
|---|---|
| `aiworks/working/2026_12/task_m100_140_stage2.md` | 신규 (본 보고서) |

## 2. 소비 경로 확인

메뉴 HTML이 관리자 화면까지 전달되는 경로는 Stage 1 변경으로 유지된다.

| 단계 | 위치 | 확인 결과 |
|---|---|---|
| 렌더링 | `now-cm-cmm` `AdminLTEPathNodeService.render` | Stage 1 인코딩 적용. 값 결합 지점만 바뀌고 구조·공백은 동일 |
| 모델 전달 | `now-cm-webmvc` `AbstractHttpModelService.getMenu` → `AbstractTemplateHttpService` `model.addAttribute("navMenu", ...)` | 소스 변경 없음. `th:utext` 경로 유지 |
| 화면 | `now-cm-webui` `templates/fragments/adminlayout.html:132` `th:utext="${navMenu}"` | 소스·템플릿 변경 없음 |
| 데이터 원천 | `now-am` `DefaultAmModelInterService.listMenus` → `CmPathNode`(title/icon/i18n/path) | 소스 변경 없음. 저장 값이 인코딩된 뒤 렌더링되는 흐름 확인 |

`th:utext`는 원본 HTML을 그대로 출력하므로 인코딩은 서버 렌더링 단계에서만 유효하다. 이번 변경은 그 단계에 정확히 적용되며, 템플릿을 `th:text`로 바꾸는 것은 메뉴 구조를 문자열이 아닌 데이터로 옮기는 별도 작업이므로 범위 밖으로 남겼다.

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-webmvc:compileJava --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 10s`, 10개 태스크(9 executed, 1 up-to-date) |
| `./gradlew :now-mvc-server:now-admin-mvc-server:compileJava --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 33s`, 100개 태스크(90 executed, 10 up-to-date). 메뉴 소비 서버가 실제로 컴파일된다 |
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` 재실행 | PASS | 종료 코드 0. Stage 1 단언과 기준선이 함께 통과 |
| 직접 렌더 출력 확인 | PASS | `now-cm-cmm` 빌드 산출물에 임시 프로그램을 연결해 실제 출력 확인(임시 파일은 저장소 밖에 생성 후 삭제). `<script>alert(1)</script>` 제목 → `&lt;script&gt;alert(1)&lt;/script&gt;`, `javascript:alert(1)` 경로 → `href="#"`, 정상 경로 → `href="/adm/test1?a=1&amp;b=2"`, 정상 아이콘·번역 키·중첩 구조 유지 |
| 회귀 기준선 대조 | PASS | `:now-cm:now-cm-cmm:test` 40건 통과·실패 0 (기준선 30건 + 신규 10건) |
| 허용 범위 대조 | PASS | `git status --porcelain`에서 Stage 1 커밋 이후 미추적 문서 3개(계획서 2, 할 일 1)만 확인. 소스·설정·템플릿 변경 없음 |
| 관리자 서버 전체 테스트 | NOT_RUN | 부작용과 기존 기준선 실패가 있어 이 작업의 검증 기준으로 사용하지 않음. 수행계획서 §4에 사전 명시 |

## 4. 위험·미해결·다음 단계

- 위험: `now-cm-cmm`이 외부 publish 대상이라 다른 저장소의 소비자가 `render` 결과 문자열을 그대로 쓰는 경로가 있을 수 있다. 정상 값 출력은 바이트 동일하고 거부된 값만 `#`으로 바뀌므로 정상 동작에는 영향이 없다. 외부 소비자가 `render` 출력을 파싱에 신뢰한다면 재검토가 필요하다.
- 미해결: 실제 브라우저 화면 확인과 관리자 서버 기동 검증은 미실행이다. 서버 기동은 부작용이 있어 Batch 검증에서 제외했다.
- 동작 변경 기록: `getPath`가 빈 문자열을 반환하면 새 정책은 `href="#"`을 만들고 기존은 빈 `href`를 출력했다. 안전한 방향의 변경이며 테스트로 고정했다.
- 다음 단계: Stage 3 — 통합 검증(모듈 빌드·회귀·Graphify 갱신), 최종 결과보고서 작성.

## 5. 승인 상태

Stage 2는 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
