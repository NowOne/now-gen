# Stage 1 완료 보고서 — #61 (task_m100_61)

| 항목 | 값 |
|---|---|
| 단계 | Stage 1 — 소스 변경 + 단위 테스트 + 영향 컨슈머 모듈 빌드 |
| 이슈 | #61 [COMMON] Graphql 이중 HTML 인코딩 버그 수정 (H-2) |
| 수행 계획서 | `aiworks/plans/task_m100_61.md` |
| 구현 계획서 | `aiworks/plans/task_m100_61_impl.md` |
| 작업 브랜치 | `local/task61` |
| 보고서 작성일 | 2026-10-06 |

## 1. 산출물

### 1.1 소스 변경

**파일 1**: `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/CmGraphQLException.java`

| 변경 사항 | Before | After |
|---|---|---|
| `getMessage()` | `return message != null ? Encode.forHtml(message) : "error!";` (인코딩) | `return unwrappedMessage();` (raw) |
| 신규 메소드 | — | `private String unwrappedMessage()` (unwrap 로직만) |
| import | `org.owasp.encoder.Encode` | (유지, `getExtensionsMap()`에서 사용) |

**파일 2**: `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java`

| 변경 사항 | Before | After |
|---|---|---|
| `getMessage(CmGraphQLException, Locale)` | 다국어 해석만, raw 반환 (그래서 호출자가 한 번 더 인코딩) | 다국어 해석 + `Encode.forHtml()` 1회 적용 후 반환 |
| `getGraphQLError()` L143 | `String message = Encode.forHtml(getMessage(gqe, locale));` (중첩 인코딩) | `String message = getMessage(gqe, locale);` (이미 인코딩됨) |

### 1.2 신규 단위 테스트

**파일**: `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/CmGraphQLExceptionTest.java` (신규, 5 케이스)

| TC | 입력 | 기대 결과 |
|---|---|---|
| 1 | `e == null` | `"error null!"` raw 반환 |
| 2 | CmException cause (메시지 `"hello <b>world</b>"`) | `"hello <b>world</b>"` raw 반환 (마크업 보존) |
| 3 | 비-CmException cause (`IllegalArgumentException("invalid <arg>")`) | `"invalid <arg>"` raw 반환 |
| 4 | CmException cause, `getMessage()==null` | errorId (`"COMMON_ERROR"`) raw 반환 |
| 5 | 비-CmException cause, `getMessage()==null` | `"error!"` raw 반환 |

### 1.3 보강 단위 테스트

**파일**: `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolverTest.java` (2 케이스 추가)

| TC | 입력 | 기대 결과 |
|---|---|---|
| H-2-1 | CmException + msgId (다국어 번역 `"로그인 필요"`) | `"로그인 필요"` (마크업 없어 인코딩 결과 동일) |
| H-2-2 | 비-CmException cause (`IllegalArgumentException("<b>oops</b>")`) | `"&lt;b&gt;oops&lt;/b&gt;"` (**1회** 인코딩, 이중 아님) |

**테스트 구현 전략**:
- `CmGraphQLException` 테스트는 익명 서브클래스로 `getMessage()` null 케이스 명시화
- `AbstractDataFetcherExceptionResolver` 테스트는 `MinimalResolver#exposedGetMessage`로 `protected getMessage()` 직접 호출
- `StaticMessageSource`로 다국어 stub (`error.not.login` → `로그인 필요`)
- 인코딩 단일 적용 검증: 입력 `<b>oops</b>` → 출력 `&lt;b&gt;oops&lt;/b&gt;`. 이중 인코딩 시 `&amp;lt;`가 나와야 하므로, `&lt;`로 끝나는지가 핵심.

## 2. 검증 결과

### 2.1 컴파일

```bash
$ ./gradlew :now-cm:now-cm-graphql:compileJava
BUILD SUCCESSFUL
```

### 2.2 테스트

```bash
$ ./gradlew :now-cm:now-cm-graphql:test
BUILD SUCCESSFUL
```

| 항목 | 값 |
|---|---|
| 전체 테스트 | 10 (CmGraphQLExceptionTest 5 + AbstractDataFetcherExceptionResolverTest 5) |
| 성공 | 10 |
| 실패 | 0 |
| 스킵 | 0 |
| 소요 | 0.305s |

### 2.3 Spotless

```bash
$ ./gradlew :now-cm:now-cm-graphql:spotlessJavaCheck
BUILD SUCCESSFUL
```

### 2.4 영향 컨슈머 모듈 빌드

| 모듈 | 결과 |
|---|---|
| `now-am:now-am-webmvc-server` | ✅ SUCCESS |
| `now-flm:now-flm-webmvc-server` | ✅ SUCCESS |
| `now-hr:now-hr-webmvc-server` | ✅ SUCCESS |
| `now-ct:now-ct-webmvc-server` | ✅ SUCCESS |
| `now-login:now-login-webmvc-server` | ✅ SUCCESS |
| `now-share:now-share-webmvc-server` | ✅ SUCCESS |
| `now-sync:now-sync-webmvc-server` | ✅ SUCCESS |

7/7 SUCCESS. 시그니처 변경 없음 확인.

### 2.5 응답 동작 변화 (이론적 검증)

| 입력 (cause) | Before (이중 인코딩) | After (단일 인코딩) |
|---|---|---|
| CmException(메시지 `"<b>bold</b>"`) | `&amp;lt;b&amp;gt;bold&amp;lt;/b&amp;gt;` | `&lt;b&gt;bold&lt;/b&gt;` |
| `IllegalArgumentException("<script>")` | `&amp;lt;script&amp;gt;` | `&lt;script&gt;` |
| 다국어 `"<필수>"` | `&amp;lt;필수&amp;gt;` | `&lt;필수&gt;` |

→ 이중 인코딩 제거. 클라이언트가 `decodeURIComponent`/HTML decode 적용 시 정상 렌더링.

## 3. 회귀 검증

| 항목 | 결과 |
|---|---|
| `:now-cm:now-cm-graphql:test` | 10/10 SUCCESS |
| 기존 `:now-cm-graphql-controller` (Stage 2 #60) | 7개 컨슈머 `build` SUCCESS |
| `extensions.message` 키 형식 | 유지 (단일 인코딩) |
| 응답 스키마 | 변경 없음 (key/value 구조 동일) |

## 4. 특이사항

1. **`getExtensionsMap()` L85의 `Encode.forHtml(cbe.getMessage())`**: 결과적으로 `getGraphQLError()`의 `extMap.put("message", message)`로 덮어써지므로 동작 영향 없음. 본 PR 범위 외 (사용자 승인: 메시지 키 값 형식 유지). 후속 정리 이슈로 분리 가능.

2. **하위 호환**: `extensions.message` 키는 여전히 `Encode.forHtml()` 1회 적용된 값. 클라이언트가 `&amp;lt;` (이중)을 기대했다면 깨질 수 있으나, 이 자체가 버그였으므로 의도된 동작 변화.

3. **다국어 + HTML 마크업 동시 사용**: `<b>${필드명}</b>` 같은 메시지가 번역 키에 포함된 경우, 번역 결과에 `<b>`가 있으면 인코딩되어 `&lt;b&gt;필드명&lt;/b&gt;`가 된다. 만약 마크업을 살리고 싶다면 메시지 키를 다국어와 분리해야 함. 본 PR 범위 외.

4. **신규 테스트 5건 중 3건은 H-2 외 동작 보강**: TC1 (e==null), TC4-5 (fallback 분기) — 기존 코드의 행동 명세 보존 검증.

## 5. 다음 단계

- **Stage 2**: 최종 보고서 작성 + todo 갱신. **마지막 커밋 직전** 작업지시자 승인 요청.

## 6. 커밋

| 항목 | 값 |
|---|---|
| 커밋 해시 | (Stage 1 종료 시점에 기재) |
| 커밋 메시지 | `[task_m100_61 stage1] CmGraphQLException·Resolver 인코딩 책임 단일화` |
| 변경 파일 | 4 (소스 2, 테스트 1 신규 + 1 보강) |
