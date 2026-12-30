# 구현 계획서 - 이중 HTML 인코딩 버그 수정 (H-2) — #61

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #61 |
| 수행 계획서 | `aiworks/plans/task_m100_61.md` |
| 작업 브랜치 | `local/task61` |
| 단계 수 | 2 |

## 2. 단계별 산출물

### Stage 1: 소스 변경 + 단위 테스트 + 컨슈머 빌드

**범위**

1. `CmGraphQLException.java` 수정
   - `getMessage()`에서 `Encode.forHtml()` 제거
   - `unwrappedMessage()` private 헬퍼 도입 (unwrap 로직 분리)
   - 부모 `GraphQLException#getMessage()`는 다국어/로케일 처리 없음

2. `AbstractDataFetcherExceptionResolver.java` 수정
   - `getMessage(CmGraphQLException, Locale)` 결과에 `Encode.forHtml()` 1회만 적용
   - `getGraphQLError()`의 `String message = Encode.forHtml(getMessage(gqe, locale));` → `String message = getMessage(gqe, locale);` 로 변경 (이미 인코딩됨)

3. 신규 단위 테스트: `now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/CmGraphQLExceptionTest.java`
   - TC1: `e = null` → "error null!" raw 반환
   - TC2: `e = CmException(msgId, msg)` → `cbs.getMessage()` raw 반환 (인코딩 없음)
   - TC3: `e = IllegalArgumentException("invalid <arg>")` → "invalid <arg>" raw 반환

4. 보강 단위 테스트: `AbstractDataFetcherExceptionResolverTest.java`
   - TC4: CmException + msgId (다국어 번역 있음) → `Encode.forHtml(messageSource.getMessage(...))` 1회 적용 결과
   - TC5: 비-CmException cause → `Encode.forHtml(gqe.getMessage())` 1회 적용 결과

5. 영향 컨슈머 모듈 빌드 ��증
   - `now-am`, `now-flm`, `now-hr`, `now-ct`, `now-login`, `now-share`, `now-sync` 7개 모듈
   - 시그니처 변경 없음 (메소드 시그니처는 동일, 동작만 변경)

**Before/After 코드 스케치**

```java
// CmGraphQLException.java Before (L46-61)
public String getMessage() {
    if (e == null) {
        return "error null!";
    }
    String message = null;
    if (e instanceof CmException) {
        CmException cbe = (CmException) e;
        message = cbe.getMessage() != null ? cbe.getMessage() : cbe.getErrorId();
    } else {
        message = e.getMessage() != null ? e.getMessage() : "error!";
    }
    return message != null ? Encode.forHtml(message) : "error!";  // ← 이중 인코딩 원인
}

// CmGraphQLException.java After
public String getMessage() {
    if (e == null) {
        return "error null!";
    }
    return unwrappedMessage();  // ← raw 반환
}

/**
 * Throwable에서 unwrap된 raw 메시지 추출. HTML 인코딩은 호출자가 담당.
 */
private String unwrappedMessage() {
    String message = null;
    if (e instanceof CmException) {
        CmException cbe = (CmException) e;
        message = cbe.getMessage() != null ? cbe.getMessage() : cbe.getErrorId();
    } else {
        message = e.getMessage() != null ? e.getMessage() : "error!";
    }
    return message != null ? message : "error!";
}
```

```java
// AbstractDataFetcherExceptionResolver.java Before (L101-132)
protected String getMessage(CmGraphQLException gqe, Locale locale) {
    Throwable t = gqe.getCause();
    if (!(t instanceof CmException)) {
        return gqe.getMessage();  // ← 이미 인코딩된 값을 반환
    }
    CmException cbs = (CmException) t;
    String msgId = cbs.getMsgId();
    if (msgId == null) {
        return gqe.getMessage();  // ← 이미 인코딩된 값
    }
    String msgNameId = cbs.getMsgNameId();
    String[] msgArgs = cbs.getMsgArgs();
    String msg = messageSource.getMessage(msgId, msgArgs, msgId, locale);
    if (msgId.equals(msg) && cbs.getMessage() != null) {
        msg = cbs.getMessage();  // ← raw
    }
    if (msgNameId != null) {
        String nameMsg = messageSource.getMessage(msgNameId, null, msgNameId, locale);
        msg = msg.replace("[" + msgNameId + "]", nameMsg);
    }
    return msg;  // ← raw
}

// After
protected String getMessage(CmGraphQLException gqe, Locale locale) {
    Throwable t = gqe.getCause();
    String rawMessage;
    if (!(t instanceof CmException)) {
        rawMessage = gqe.getMessage();  // ← 이제 raw
    } else {
        CmException cbs = (CmException) t;
        String msgId = cbs.getMsgId();
        if (msgId == null) {
            rawMessage = gqe.getMessage();  // ← 이제 raw
        } else {
            String msgNameId = cbs.getMsgNameId();
            String[] msgArgs = cbs.getMsgArgs();
            String msg = messageSource.getMessage(msgId, msgArgs, msgId, locale);
            if (msgId.equals(msg) && cbs.getMessage() != null) {
                msg = cbs.getMessage();
            }
            if (msgNameId != null) {
                String nameMsg = messageSource.getMessage(msgNameId, null, msgNameId, locale);
                msg = msg.replace("[" + msgNameId + "]", nameMsg);
            }
            rawMessage = msg;
        }
    }
    return Encode.forHtml(rawMessage);  // ← 인코딩 1회
}
```

```java
// AbstractDataFetcherExceptionResolver.java Before (L143)
String message = Encode.forHtml(getMessage(gqe, locale));  // ← 중첩 인코딩

// After
String message = getMessage(gqe, locale);  // ← 이미 인코딩됨
```

**완료 기준**

- [ ] `./gradlew :now-cm:now-cm-graphql:compileJava` 성공
- [ ] `./gradlew :now-cm:now-cm-graphql:test` 모든 테스트 통과 (신규 2케이스 + 기존 3케이스)
- [ ] 영향 7개 컨��머 모듈 `build` SUCCESS
- [ ] `aiworks/working/task_m100_61_stage1.md` 작성

---

### Stage 2: 최종 보고서 + todo 갱신 + merge 준비

**범위**

- `aiworks/working/task_m100_61_stage2.md` 작성 (최종 단계 보고서)
- `aiworks/report/task_m100_61_report.md` 작성 (최종 결과 보고서)
- `aiworks/todos/todo_20261006.md` 상태 갱신: "진행 중" → "구현 완료·merge 대���"
- `git status` 확인 → 미커밋 0건
- merge/close는 작업지시자 별도 승인 대기

**완료 기준**

- [ ] `aiworks/working/task_m100_61_stage2.md` 작성
- [ ] `aiworks/report/task_m100_61_report.md` 작성
- [ ] `aiworks/todos/todo_20261006.md` 상태 갱신
- [ ] `git status --short` 0건
- [ ] **마지막 커밋 직전** 작업지시자 승인 요청 (사용자 명시 지시)

---

## 3. 단계별 산출물 체크리스트

| 단계 | 산출물 | 위치 | 승인 필요 |
|---|---|---|---|
| 1 | 소스 변경 | `now-cm/now-cm-graphql/.../CmGraphQLException.java` | ✅ (사용자 사전 승인) |
| 1 | 소스 변경 | `now-cm/now-cm-graphql/.../AbstractDataFetcherExceptionResolver.java` | ✅ |
| 1 | 신규 테스트 | `now-cm/now-cm-graphql/src/test/.../CmGraphQLExceptionTest.java` | ✅ |
| 1 | 보강 테스트 | `now-cm/now-cm-graphql/src/test/.../AbstractDataFetcherExceptionResolverTest.java` | ✅ |
| 1 | 단계별 보고서 | `aiworks/working/task_m100_61_stage1.md` | ✅ |
| 2 | 최종 보고서 | `aiworks/report/task_m100_61_report.md` | ✅ |
| 2 | todo 갱신 | `aiworks/todos/todo_20261006.md` | ✅ |
| **Last** | **마지막 커밋 (Stage 2 산출물 일괄)** | `local/task61` | ⚠️ **명시적 승인 필요** |

## 4. 단계별 commit 메시지 규약

```
[Stage 1] task_m100_61 stage1: CmGraphQLException·Resolver 인코딩 책임 단일화
- CmGraphQLException.getMessage() raw 반환, unwrappedMessage() 헬퍼 도입
- AbstractDataFetcherExceptionResolver.getMessage() Encode.forHtml 1회 적용
- getGraphQLError() 중첩 인코딩 제거
- CmGraphQLExceptionTest 신규 추가 (3 케이스)
- AbstractDataFetcherExceptionResolverTest 보강 (2 케이스)
- 영향 7개 컨슈머 모듈 build SUCCESS
```

```
[Stage 2] task_m100_61 stage2: 최��� 보고서·todo 갱신
- aiworks/report/task_m100_61_report.md
- aiworks/working/task_m100_61_stage2.md
- aiworks/todos/todo_20261006.md 상태 갱신
```

> Stage 2 커밋이 **마지막 커밋**. 사용자의 "마지막 git commit은 승인 필요" 지시에 따라 commit 직전 추가 승인 요청.

## 5. 단계별 보고서 템플릿

각 단계 종료 시 `aiworks/working/task_m100_61_stage{N}.md` 작성. 템플릿:

```markdown
# Stage {N} 완료 보고서 — #61 (task_m100_61)

| 항목 | 값 |
|---|---|
| 단계 | Stage {N} |
| 작업 | (단계 요약) |
| 산출물 | (커밋 해시·파일 목록) |
| 검증 | (gradlew 명령 + 결과) |
| 회귀 | (기존 테스트 0건 실패) |
| 특이사항 | (있으면) |
```

---

**작성일**: 2026-10-06

**작성자**: AI Agent

**상태**: 사용자 승인 (2단계, AC 2케이스, 하위 호환 유지)
