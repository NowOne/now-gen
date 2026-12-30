# #140 구현계획서 v1 — 관리자 메뉴 출력 인코딩 및 링크 검증

- 기준: [수행계획서 v1](task_m100_140.md) 및 Batch 블록(`approved_stages: 1-3`). 소스 수정·로컬 검증·단계 커밋은 승인 대기.
- 허용 파일과 예산은 수행계획서 §5 그대로 적용한다. `now-cm-cmm` 외 모듈의 소스는 변경하지 않는다.

## 1. Stage 1 — 출력 인코딩·링크 정책

- `com.nowone.cm.util.HtmlEscapeUtil`를 추가한다. API는 문맥을 명시하는 두 메서드로 제한한다.
  - `escapeText(String)`: 요소 텍스트용. `&` → `&amp;`, `<` → `&lt;`, `>` → `&gt;`, `"` → `&quot;`, `'` → `&#39;`. `null`은 빈 문자열을 반환한다.
  - `escapeAttribute(String)`: 속성 값용. 텍스트 대상 문자 뒤에 `/` 및 백틱을 포함해 속성 값 탈출을 막는다. `null`은 빈 문자열을 반환한다.
  - 입력 문자열은 변경하지 않는다. 처리 결과만 반환한다.
- `AdminLTEPathNodeService`에 링크 허용 목록 정책을 추가한다.
  - `protected String safeHref(String path)`: 허용 시 원본 상대 경로를, 거절 시 `"#"`을 반환한다. 확장 지점으로 열어 소비 측이 정책 조정이 가능하도록 한다.
  - 허용 조건: `null`이 아니고 공백이 아니며, `/`로 시작하고 `//`로 시작하지 않고, 제어문자·`"`·`'`·`\`·`<`·`>`를 포함하지 않는다.
  - 거절 대상: `javascript:`, `data:`, `vbscript:`, 스킴 있는 절대 URL, 프로토콜 상대 URL, 상대 경로가 아닌 값.
- `AdminLTEPathNodeService.renderAdminLte`의 값 결합 지점을 모두 정리한다.
  - `href`는 `getPath("adminLTE", cNode.getPath())` 결과를 `safeHref`로 통과한 값만 사용한다. 현재처럼 원본 값을 직접 넣지 않는다.
  - `icon`은 `escapeAttribute`로 인코딩한다. 기본값 `bi bi-circle`은 상수로 유지한다.
  - `title`은 `escapeText`로 인코딩한다.
  - `data-i18n` 값은 `escapeAttribute`로 인코딩한다.
  - 자식이 있는 노드와 경로가 없는 노드의 `href="#"` 폴백은 기존 동작대로 둔다.
- `TreeUtil.renderHtml`의 제목 결합도 `escapeText`를 사용한다. 이 유틸은 호출자가 없고 링크 값을 만들지 않으므로 링크 정책은 적용하지 않는다.
- **증거**: `HtmlEscapeUtilTest`가 문자별 변환과 `null`·빈 문자열을 단언한다. `AdminLTEPathNodeServiceTest`가 스크립트 포함 제목·따옴표 포함 아이콘·`javascript:` 경로·프로토콜 상대 URL·스킴 절대 URL·제어문자 경로의 대체값을 단언하고, 정상 제목·아이콘·번역 키·`/adm/...` 링크·중첩 구조 출력이 기존 기대와 일치함을 단언한다. `TreeUtilTest`에 `renderHtml` 제목 인코딩 단언을 추가한다. 기존 `TreeTest`는 출력 전용 테스트이므로 변경하지 않는다.

## 2. Stage 2 — 소비 경로·회귀 검증

- `now-cm-webmvc`의 `AbstractHttpModelService.getMenu` → `AbstractTemplateHttpService` → `adminlayout.html` `th:utext` 경로가 Stage 1 변경 후에도 동일하게 유지되는지 확인한다. 템플릿과 `now-cm-webmvc` 소스는 변경하지 않는다.
- `:now-cm:now-cm-cmm:compileJava`, `:now-cm:now-cm-webmvc:compileJava` 종료 코드 0을 확인한다.
- `:now-cm:now-cm-cmm:build --offline` 를 다시 실행해 Stage 1 단언과 기존 기준선이 함께 통과하는지 확인한다.
- 관리자 서버 전체 테스트는 부작용과 기존 기준선 실패가 있어 실행하지 않고 **미실행**으로 기록한다.
- 필요 시 허용 파일 목록 안에서만 보완한다. 목록 밖 수정이 필요하면 Stage 커밋 없이 `hold: BLOCKED`로 중단한다.

## 3. Stage 3 — 통합 검증·Graphify·보고

- `:now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` 최종 실행, 종료 코드 0과 테스트 XML 합계를 기록한다.
- 변경 파일이 수행계획서 §5 목록 이내인지 `git status`로 대조하고, 빌드 산출물(`build/`)이 추적 대상이 아님을 확인한다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행하고 `graphify-out/graph.json`·`GRAPH_REPORT.md`만 갱신됐는지 확인한다. HTML은 생성하지 않는다.
- `aiworks/working/2026_12/task_m100_140_stage{N}.md`와 `aiworks/report/2026_12/task_m100_140_report.md`를 작성한다. 최종 보고서에는 사전 일괄 승인된 Stage와 직접 승인 항목을 구분해 기록한다.
- 통합(merge·push)과 Issue 종료는 최종 승인 이후에만 수행한다.

## 검증 명령과 기준선

| 대상 | 명령 | 기준선 |
|---|---|---|
| `now-cm-cmm` | `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | `:now-cm:now-cm-cmm:test` 30건 통과·실패 0 |
| `now-cm-cmm` 컴파일 | `./gradlew :now-cm:now-cm-cmm:compileJava --offline` | 종료 코드 0 |
| `now-cm-webmvc` 컴파일 | `./gradlew :now-cm:now-cm-webmvc:compileJava --offline` | 종료 코드 0 |
| 금지 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB 접근 | 실행하지 않음 |

생성 테스트는 `now-cm-cmm`에 존재하지 않으며 모듈 `build.gradle`에 생성 훅이 없다. 실행 전 `now-cm-cmm`의 `*GenTest` 부재와 `build.gradle` 의존 구성을 재확인한다.

## 중단 기준

- 검증 명령 종료 코드 1, 신규 테스트 실패, 기준선 회귀 초과 실패
- 허용 파일 목록 밖 파일·모듈·공개 API 변경 필요
- 인코딩 정책·링크 허용 규칙에 대한 미결 설계 결정
- 실행 예산(120분·30파일·6커밋) 초과
- 사용자 미커밋 변경과의 충돌

발생 시 판단 없이 중단하고 사유를 기록한다. 대안 조안을 직접 적용하지 않는다.

## 승인 요청

이 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋 승인을 요청한다. 최종 보고, 통합(merge·push), Issue 종료는 각각 별도 승인 대상이다.
