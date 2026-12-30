# 구현 계획서 - graphql-java Deprecated API 제거 (H-4 + M-10) — #63

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #63 |
| 수행 계획서 | `aiworks/plans/task_m100_63.md` |
| 작업 브랜치 | `local/task63` |
| 단계 수 | 2 |

## 2. 단계별 산출물

### Stage 1: 소스 변경 + 단위 테스트 + 컨슈머 빌드

**범위**

1. `CmGraphQLException.java` 수정
   - `extends GraphQLException` → `extends RuntimeException implements GraphQLError`
   - import 정리
   - `getLocations()`, `getErrorType()`, `getPath()` 오버라이드 추가
   - `getMessage()` 시그니처 유지 (raw 반환)
   - `getExtensions()` 유지
   - `super(e)` 호출은 RuntimeException 시그니처 사용 (정상 동작)
   - Javadoc 갱신

2. `CmGraphQlMsgXssException.java` 삭제
   - 사용처 0건 확인 완료
   - 파일 전체 삭제 (git rm)

3. 보강 단위 테스트: `CmGraphQLExceptionTest.java`
   - TC6: `instanceof GraphQLError` true 확인
   - TC7: `getErrorType()` returns non-null `ErrorClassification`
   - TC8: `getExtensions()` returns the extensions map (CmException 기반 키들)
   - TC9 (선택): `getLocations()` null 허용

4. 영향 컨슈머 7+ 모듈 `build -x test` 검증

**Before/After 코드 스케치**

```java
// CmGraphQLException.java Before
import graphql.GraphQLException;

public class CmGraphQLException extends GraphQLException {
    protected Throwable e;
    public CmGraphQLException(Throwable e) {
        super(e);
        this.e = e;
    }
    public String getMessage() { ... }
    public Map<String, Object> getExtensionsMap() { ... }
    public Map<String, Object> getExtensions() { ... }
}

// CmGraphQLException.java After
import graphql.GraphQLError;
import graphql.ErrorClassification;
import graphql.ErrorType;
import graphql.language.SourceLocation;
import java.util.List;

public class CmGraphQLException extends RuntimeException implements GraphQLError {
    private static final long serialVersionUID = 1L;

    protected Throwable e;

    public CmGraphQLException(Throwable e) {
        super(e);  // RuntimeException(Throwable) - ���상 동작
        this.e = e;
    }

    @Override
    public String getMessage() {
        if (e == null) return "error null!";
        return unwrappedMessage();
    }

    // unwrappedMessage, getExtensionsMap, getExtensions 유지

    @Override
    public List<SourceLocation> getLocations() {
        return null;  // 위치 정보 없음
    }

    @Override
    public List<Object> getPath() {
        return null;  // 경로 정보 없음
    }

    @Override
    public ErrorClassification getErrorType() {
        return ErrorType.DataFetchingException;
    }
}
```

**CmGraphQlMsgXssException.java**: 완전 삭제.

**완료 기준**

- [ ] `./gradlew :now-cm:now-cm-graphql:compileJava` 성공 (deprecation 경고 0건)
- [ ] `./gradlew :now-cm:now-cm-graphql:test` 모든 테스트 통과 (기존 5 + 신규 3-4)
- [ ] `find ... -name "CmGraphQlMsgXssException.java"` 결과 0건
- [ ] 7+ 컨슈머 모듈 `build` SUCCESS
- [ ] `aiworks/working/task_m100_63_stage1.md` 작성

---

### Stage 2: 최종 보고서 + todo 갱신

**범위**

- `aiworks/working/task_m100_63_stage2.md` 작성
- `aiworks/report/task_m100_63_report.md` 작성
- `aiworks/todos/todo_20261006.md` 상태 ���신
- `git status` 확인 → 미커밋 0건
- merge/close는 작업지시자 별도 승인 대기

**완료 기준**

- [ ] `aiworks/working/task_m100_63_stage2.md` 작성
- [ ] `aiworks/report/task_m100_63_report.md` 작성
- [ ] `aiworks/todos/todo_20261006.md` 상태 갱신
- [ ] `git status --short` 0건
- [ ] **마지막 커밋 직전** 작업지시자 승인 요청

---

## 3. 단계별 산출물 체크리스트

| 단계 | 산출물 | 위치 | 승인 필요 |
|---|---|---|---|
| 1 | 소스 변경 | `now-cm/now-cm-graphql/.../CmGraphQLException.java` | ✅ |
| 1 | 클래스 삭제 | `now-cm/now-cm-graphql/.../CmGraphQlMsgXssException.java` | ✅ |
| 1 | 보강 테스트 | `now-cm/now-cm-graphql/src/test/.../CmGraphQLExceptionTest.java` | ✅ |
| 1 | 단계별 보고서 | `aiworks/working/task_m100_63_stage1.md` | ✅ |
| 2 | 최종 보고서 | `aiworks/report/task_m100_63_report.md` | ✅ |
| 2 | todo 갱신 | `aiworks/todos/todo_20261006.md` | ✅ |
| **Last** | **마지막 커밋** | `local/task63` | ⚠️ 명시적 승인 필요 |

## 4. 단계별 commit 메시지 규약

```
[Stage 1] task_m100_63 stage1: graphql-java Deprecated API 제거
- CmGraphQLException: extends GraphQLException → extends RuntimeException implements GraphQLError
- getLocations/getErrorType/getPath 오버라이드 명시
- CmGraphQlMsgXssException: 삭제 (사용처 0건)
- CmGraphQLExceptionTest 보강 (3-4 케이스: GraphQLError 인터페이스 검증)
- 영향 7+ 모듈 build SUCCESS
```

```
[Stage 2] task_m100_63 stage2: 최종 보고서·todo 갱신
- aiworks/report/task_m100_63_report.md
- aiworks/working/task_m100_63_stage2.md
- aiworks/todos/todo_20261006.md 상태 갱신
```

> Stage 2 커���이 **마지막 커밋**. commit 직전 추가 승인 요청.

## 5. 단계별 보고서 템플릿

```markdown
# Stage {N} 완료 보고서 — #63 (task_m100_63)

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

**상태**: 사용자 승인 (2단계, AC 3-4케이스)
