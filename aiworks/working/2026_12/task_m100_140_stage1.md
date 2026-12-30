# #140 Stage 1 완료보고서 — 출력 인코딩·링크 정책

- Issue: [GitHub #140](https://github.com/NowOne/now-msa/issues/140) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task140` · Worktree `../wt/task140/now-msa` · 기준 `ef23da5e5ee357f74dd2afdd50b27d3b98798499`
- 상태: `STAGE_IMPLEMENTING` (Stage 1/3) · Batch 모드 · 사전 일괄 승인(수행계획서 v1 §3)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

수행계획서 §5 허용 목록 안에서만 변경했다.

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/HtmlEscapeUtil.java` | 신규 (51줄) | 요소 텍스트용 `escapeText`와 속성 값용 `escapeAttribute`. 순수 Java, 새 의존성 없음 |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/impl/AdminLTEPathNodeService.java` | 수정 (+50/-12) | `safeHref` 링크 허용 정책 추가, 제목·아이콘·번역 키·링크 인코딩 적용 |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/TreeUtil.java` | 수정 (+1/-1) | `renderHtml` 제목 이스케이프 적용 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/HtmlEscapeUtilTest.java` | 신규 (39줄) | 문자별 변환·null/빈 값·입력 불변 테스트 4건 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/AdminLTEPathNodeServiceTest.java` | 신규 (119줄) | 제목·아이콘·번역 키·링크 정책·중첩 구조 테스트 5건 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/TreeUtilTest.java` | 수정 (+11/-0) | `renderHtml` 제목 회귀 테스트 1건 추가 |

## 2. 구현 내용

### 2.1 인코딩

- `escapeText`는 `& < > " '`를 문자 참조로 변환한다. `escapeAttribute`는 여기에 백틱과 슬래시를 더 변환한다. 두 메서드 모두 `null`·빈 문자열을 빈 문자열로 처리하고 입력 문자열을 변경하지 않는다.
- `now-cm-cmm`에 Spring `HtmlUtils`를 도입하지 않고 모듈 내부 유틸로 처리해 프레임워크 비의존 원칙을 유지했다.

### 2.2 링크 허용 정책

`AdminLTEPathNodeService.safeHref(String)` 는 보호 확장 지점이며 다음을 거절하고 `"#"`을 반환한다.

- `null`, 공백 문자열
- `//`로 시작하는 프로토콜 상대 URL
- 스킴이 있는 절대 URL (`javascript:`, `data:`, `vbscript:`, `http://` 등)
- 제어문자, 공백 문자, `"`, `'`, `\`, `<`, `>` 포함 경로

허용된 상대 경로만 `href`에 넣고, 출력 시 속성 이스케이프 후 경로 구분자 슬래시만 원복해 기존 정상 출력 바이트를 유지한다.

### 2.3 기존 동작 유지

- 자식 노드가 있는 경우와 경로가 없는 경우의 `href="#"` 폴백은 기존과 동일하다.
- `getPath("adminLTE", ...)` 확장 지점 결과를 실제 링크 값에 사용한다. 기존에는 확장 지점 결과를 무시하고 원본 값을 그대로 출력했다.
- 상수 markup과 아이콘 기본값 `bi bi-circle`은 그대로다.

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s`. `spotlessJavaCheck`·`spotlessCheck`·`test` 통과 |
| 동일 명령 재실행 | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 5s` (UP-TO-DATE) |
| `./gradlew :now-cm:now-cm-cmm:test --offline --rerun-tasks` | PASS | 종료 코드 0, 8초. JUnit XML 합계 **40건, 실패 0, 오류 0, 건너뜀 0** |
| 회귀 기준선 대조 | PASS | 착수 기준선 30건 통과·실패 0. Stage 1 종료 시 40건 통과·실패 0. 신규 10건 추가(`AdminLTEPathNodeServiceTest` 5, `HtmlEscapeUtilTest` 4, `TreeUtilTest` 1)이고 기존 30건 결과가 동일하다 |
| 테스트 XML | PASS | `now-cm/now-cm-cmm/build/test-results/test/TEST-*.xml` 10개에서 합계 40건 확인 |
| 허용 범위 대조 | PASS | `git status --porcelain`에서 소스 변경 6개와 착수 전 미추적 문서 3개(계획서 2, 할 일 1)만 확인. `build/` 산출물은 미표시 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB 접근 미실행. `now-cm-cmm`에 `*GenTest`가 없고 생성 훅이 없음을 확인 |

## 4. 테스트가 고정하는 계약

- 제목 `<script> & "Title"` → `&lt;script&gt; &amp; &quot;Title&quot;`로 출력되고 원본 마크업이 남지 않는다.
- 아이콘 `bi bi-circle" onmouseover="x` → 따옴표가 `&quot;`로 바뀌어 새 속성이 열리지 않는다.
- 번역 키 `menu."title` → `data-i18n="menu.&quot;title"`로 인코딩된다.
- `javascript:alert(1)`, `data:text/plain,x`, `vbscript:msgbox(1)`, `//evil.example/x`, `http://evil.example/x`, 공백·탭·개행·DEL 포함 경로, `""` → 모두 `href="#"`로 대체된다.
- 정상 경로 `/adm/test1`은 `href="/adm/test1"`로 유지된다.
- `getPath` 확장 지점이 돌려준 경로만 출력되고 쿼리 구분자는 `&amp;`로 인코딩된다.
- 부모·자식 3개 구조, `href="#"` 2개, 정상 아이콘·번역 키·제목 출력이 유지된다.
- `TreeUtil.renderHtml`도 제목을 요소로 해석하지 않는다.

위 테스트는 변경 전 구현에서 실패하고 변경 후 통과함을 확인했다.

## 5. 위험·미해결·다음 단계

- 위험: `now-cm-cmm`은 외부 publish 대상이라 다른 저장소·배포물의 소비자에서 `render` 결과 문자열을 그대로 쓰는 경로가 있을 수 있다. 정상 값의 출력은 바이트 동일하고 거부된 값만 `#`으로 바뀌므로 정상 동작에는 영향이 없다. 외부 소비자가 `render` 출력을 신뢰해 파싱한다면 재검토가 필요하다.
- 미해결: `getPath`가 `null`을 반환하는 경우 `safeHref`는 `"#"`을 반환하며 기존 `path == null` 분기와 결과가 같다. `getPath`가 `""`를 반환하면 새 정책은 `"#"`을 반환하고 기존은 빈 `href`를 출력했다. 동작 변경이며 안전한 방향이다.
- 미실행: 관리자 서버 전체 테스트(부작용·기존 기준선 실패), 실제 브라우저 렌더링 확인.
- 다음 단계: Stage 2 — 소비 경로 확인, `:now-cm:now-cm-webmvc:compileJava` 검증, 모듈 빌드 재실행.

## 6. 승인 상태

Stage 1은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 오케스트레이터가 허용 파일 대조와 테스트 XML 합계를 직접 재검증했다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
