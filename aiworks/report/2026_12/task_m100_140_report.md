# #140 최종 결과보고서 — 관리자 메뉴 출력 인코딩 및 링크 검증

- Issue: [GitHub #140](https://github.com/NowOne/now-msa/issues/140) (상위 추적 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task140` · Worktree `../wt/task140/now-msa` · 기준 `ef23da5e5ee357f74dd2afdd50b27d3b98798499`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 위험도 `HIGH`
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `graphify`

## 1. 목표와 결과 요약

평가(`docs/evaluation/reports/projects/now-cm-cmm/2026-12-02.md`)에서 F-01로 확인된 관리자 메뉴 출력 인코딩 누락을 해결했다. `now-cm-cmm`의 메뉴 HTML 생성 지점에 문맥별 이스케이프와 링크 허용 정책을 적용했고, 계약을 회귀 테스트로 고정했다.

| 목표 | 결과 |
|---|---|
| 제목·HTML 속성 인코딩 | 달성. 요소 텍스트는 `escapeText`, 속성 값은 `escapeAttribute` 적용 |
| 링크 허용 정책과 안전한 대체값 | 달성. 내부 상대 경로만 허용하고 그 외는 `#`으로 대체 |
| 기존 메뉴 표시 유지 | 달성. 정상 제목·아이콘·번역 키·중첩 구조·링크 출력 유지 확인 |
| 회귀 테스트 | 달성. 신규 10건, 모듈 테스트 40건 통과·실패 0 |

## 2. 구현 내용

### 2.1 인코딩 유틸

`now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/HtmlEscapeUtil.java` (신규)

- `escapeText(String)`: `& < > " '` → `&amp; &lt; &gt; &quot; &#39;`. `null`·빈 값은 빈 문자열.
- `escapeAttribute(String)`: 위 문자에 더해 백틱과 슬래시를 변환. `null`·빈 값은 빈 문자열.
- 입력 문자열을 변경하지 않는다. `now-cm-cmm`에 Spring 의존성을 추가하지 않아 프레임워크 비의존 원칙을 유지했다.

### 2.2 링크 허용 정책

`AdminLTEPathNodeService.safeHref(String)` — 보호 확장 지점.

허용: 단일 `/`로 시작하고 `//`로 시작하지 않으며 제어문자·공백·`"`·`'`·`\`·`<`·`>`가 없는 경로.
거절 후 대체값: `#`. `javascript:`, `data:`, `vbscript:`, 스킴 절대 URL, 프로토콜 상대 URL이 모두 여기 포함된다.

### 2.3 적용 지점

- `AdminLTEPathNodeService.renderAdminLte`: `href`는 `getPath("adminLTE", ...)` 결과를 `safeHref`로 통과한 값, 아이콘·`data-i18n`은 속성 이스케이프, 제목은 텍스트 이스케이프. 기존에 확장 지점 결과를 무시하던 href 경로를 바로잡았다.
- `TreeUtil.renderHtml`: 제목 텍스트 이스케이프. 이 유틸은 링크 값을 만들지 않아 링크 정책은 적용하지 않는다.

## 3. 변경 파일과 커밋

| 파일 | 변경 | 커밋 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/HtmlEscapeUtil.java` | 신규 51줄 | `e6228db9d` |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/impl/AdminLTEPathNodeService.java` | +50/-12 | `e6228db9d` |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/TreeUtil.java` | +1/-1 | `e6228db9d` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/HtmlEscapeUtilTest.java` | 신규 39줄 | `e6228db9d` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/AdminLTEPathNodeServiceTest.java` | 신규 119줄 | `e6228db9d` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/TreeUtilTest.java` | +11 | `e6228db9d` |
| `aiworks/working/2026_12/task_m100_140_stage1.md` | 신규 | `e6228db9d` |
| `aiworks/working/2026_12/task_m100_140_stage2.md` | 신규 | `9e990e174` |
| `aiworks/working/2026_12/task_m100_140_stage3.md` | 신규 | Stage 3 커밋 |
| `aiworks/plans/2026_12/task_m100_140.md`, `aiworks/plans/2026_12/task_m100_140_impl.md`, `aiworks/todos/2026_12/todo_20261202.md` | 신규 | Stage 3 커밋 |

`now-cm-webui` 템플릿, `now-cm-webmvc` 소스, `now-am` 메뉴 저장 로직, DBML, 의존성 버전, 보안 설정 변경 없음.

## 4. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `:now-cm:now-cm-cmm:build --offline` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 6s`. `spotlessCheck`·`test` 포함 |
| `:now-cm:now-cm-cmm:test --offline --rerun-tasks` | PASS | 종료 코드 0. JUnit XML 10개 합계 **40건, 실패 0, 오류 0, 건너뜀 0** |
| `:now-cm:now-cm-webmvc:compileJava --offline` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 10s` |
| `:now-mvc-server:now-admin-mvc-server:compileJava --offline` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 33s`, 100개 태스크 |
| 직접 렌더 출력 확인 | PASS | 스크립트 제목 → `&lt;script&gt;…`, `javascript:` 경로 → `href="#"`, 정상 경로 → `href="/adm/test1?a=1&amp;b=2"`, 정상 아이콘·번역 키·중첩 구조 유지 |
| 회귀 기준선 | PASS | 기준선 30건 통과·실패 0 → 40건 통과·실패 0. 기존 30건 결과 불변 |
| 허용 파일 대조 | PASS | 소스 변경 6개 외 착수 전 미추적 문서 3개만 확인 |
| Graphify 갱신 | PASS | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 코드 0. 38405 노드·91733 엣지, `HtmlEscapeUtil` 반영 확인, HTML 미생성 |
| 관리자 서버 전체 테스트 | NOT_RUN | 부작용과 기존 기준선 실패가 있어 Batch 검증에서 제외 |
| `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, push·merge, Issue 조작, 운영 DDL | NOT_RUN | 금지 동작 |

## 5. 승인 이력

| 종류 | 범위 | 출처 |
|---|---|---|
| 수행계획서 v1 | 기본안과 §5 허용 파일 목록 | 작업지시자 "Batch 모드로 승인 (Stage 1~3 자동 진행)", 2026-12-02 |
| Batch 사전 일괄 승인 | Stage 1~3 | 같은 승인 |
| 구현계획서 v1 | Stage 1~3 소스 수정·로컬 검증·단계 커밋 | 같은 승인 |
| Stage 1 | 인코딩·링크 정책 구현과 테스트 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 2 | 소비 경로·회귀 검증 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 3 | 통합 검증·Graphify·보고 | 사전 일괄 승인(수행계획서 v1 §3) |
| 최종 보고서 | - | PENDING |
| 통합(merge·push)·Issue 종료 | - | PENDING |

직접 승인은 수행계획서·구현계획서 승인 1건이며, Stage 1~3은 사전 일괄 승인으로 처리했다.

## 6. 남은 위험·미검증

- **외부 소비자 영향**: `now-cm-cmm`은 외부 publish 대상이다. 정상 값 출력은 바이트 동일하고 거부된 값만 `#`으로 바뀌므로 정상 동작에는 영향이 없다. `render` 출력을 파싱에 신뢰하는 외부 소비자가 있다면 재검토가 필요하다.
- **동작 변경 1건**: `getPath`가 빈 문자열을 반환하면 `href="#"`이 된다(기존은 빈 `href`). 안전한 방향이며 테스트로 고정했다.
- **미검증**: 실제 브라우저 화면 확인, 관리자 서버 기동 후 화면 확인, 메뉴 데이터 쓰기 권한과 운영 배포 방어 정책, 전이 의존성 취약점 스캔, 외부 소비자 컴파일·배포 호환성. 운영 영향과 방어 정책은 코드 계약 검증으로 대체할 수 없다.
- **후속**: 상위 추적 이슈 #137의 하위 #138(DTO 변환·사용자 유형), #139(공개 의존성 계약), 그리고 F-05~F-08은 별도 작업으로 남았다.

## 7. 최종 판정

Stage 1~3의 수락 기준을 모두 충족했고 검증 실패·범위 이탈·미결 설계 결정이 없었다. **PASS**로 기록한다. 다만 운영 영향과 외부 소비자 영향은 미검증 항목으로 명시한다.

## 8. 다음 승인 요청

1. 최종 결과보고서 승인
2. `local/devel` 통합 및 `devel` push (별도 승인)
3. GitHub #140 종료 (별도 승인)
