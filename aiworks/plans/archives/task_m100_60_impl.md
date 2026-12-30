# 구현 계획서 - Exception Resolver ��구성 (H-1) — #60

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #60 |
| 수행 계획서 | `aiworks/plans/task_m100_60.md` |
| 작업 브랜치 | `local/task60` |
| 단계 수 | 3 |

## 2. 단계별 산출물

### Stage 1: 추상 클래스 구조 변경 + 단위 테스트

**범위**
- `com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolver` 소스 수정
  - `extends DataFetcherExceptionResolverAdapter` 추가
  - `@Bean exceptionResolver()` 메소드 + `import org.springframework.context.annotation.Bean` 제거
  - `import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter` 추가
  - `import org.springframework.graphql.execution.DataFetcherExceptionResolver` 제거 (Adapter만 사용)
  - `protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env)` 메소드 추가
- 신규 단위 테스트: `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolverTest.java` (또는 적��한 위치)
  - TC1: `ex instanceof CmGraphQLException` → `log` 호출 + 기존 `getGraphQLError` 반환
  - TC2: `ex instanceof CmException` (CmGraphQLException이 아님) → `new CmGraphQLException(ex)` 래핑 후 동일 흐름
  - TC3: `ex`가 CmException이 아님 (예: `IllegalArgumentException`) → 동일하게 `new CmGraphQLException(ex)` 래핑
  - TC4 (선택): 반환된 `GraphQLError`의 extensions/message 검증
- `MessageSource` mock 처리: `ResourceBundleMessageSource` 또는 `StaticMessageSource`로 다국어 stub 제공

**Before/After 코드 스케치**

```java
// Before
public abstract class AbstractDataFetcherExceptionResolver {
    private final Logger logger = LoggerFactory.getLogger(getClass());
    protected final MessageSource messageSource;
    protected AbstractDataFetcherExceptionResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }
    // ... getLogMsg, log(Throwable), getMessage(...), getGraphQLError(...) 그대로 유지
    @Bean
    DataFetcherExceptionResolver exceptionResolver() {  // ← 제거
        return DataFetcherExceptionResolver.forSingleError((ex, env) -> { ... });
    }
}
```

```java
// After
@Slf4j
public abstract class AbstractDataFetcherExceptionResolver
        extends DataFetcherExceptionResolverAdapter {              // ← 추가
    private final Logger logger = LoggerFactory.getLogger(getClass());
    protected final MessageSource messageSource;
    protected AbstractDataFetcherExceptionResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }
    // ... getLogMsg, log(Throwable), getMessage(...), getGraphQLError(...) 그대로 유지

    @Override
    @Nullable
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
        CmGraphQLException gqe = (ex instanceof CmGraphQLException cge)
                ? cge
                : new CmGraphQLException(ex);
        log(gqe);
        return getGraphQLError(gqe, env);
    }
}
```

**완료 기준**
- [ ] `./gradlew :now-cm:now-cm-graphql:compileJava` 성공
- [ ] `./gradlew :now-cm:now-cm-graphql:test` 신규 테스트 3건 이상 통과
- [ ] 기존 `GqlSchemaMappingAspectTest`, `GqlBatchLoadHelperTest` 0건 실패
- [ ] `aiworks/working/task_m100_60_stage1.md` 작성

---

### Stage 2: 영향 받는 10+ 컨슈머 모듈 빌드 검증

**범위**
- 영향 모듈 전수 `build` 검증 (시그니처 변경 없음 확인)
  - `now-am/now-am-webmvc-server`
  - `now-flm/now-flm-webmvc-server`
  - `now-hr/now-hr-webmvc-server`
  - `now-corp/now-corp-webmvc-server`
  - `now-ct/now-ct-webmvc-server`
  - `now-login/now-login-webmvc-server`
  - `now-share/now-share-webmvc-server`
  - `now-sync/now-sync-webmvc-server`
  - `now-mvc-server/now-admin-mvc-server`
  - `now-mvc-server/now-admin-mvc-msa-server`
- `now-cm/now-cm-gen/project_template/.../GraphQlDataFetcherExceptionResolver` 빌드
- `now-cm/now-cm-gen/source/now-corp-mvc/.../GraphQlDataFetcherExceptionResolver` 빌드
- `now-cm/now-cm-gen/source/now-share-mvc/.../GraphQlDataFetcherExceptionResolver` 빌드
- `now-cm/now-cm-gen/source/bds-test/.../GraphQlDataFetcherExceptionResolver` × 2 빌드
- 빌드 실패 시 원인 분석 → 최소 침습 패치 적용 (시그니처 유지 원칙)

**완료 기준**
- [ ] 10+ 컨슈머 모듈 `build` 성공
- [ ] now-cm-gen 템플릿 5+ 위치 `build` 성공
- [ ] `aiworks/working/task_m100_60_stage2.md` 작성
- [ ] 빌드 로그 발췌 보고서 첨부

---

### Stage 3: 매뉴얼·��종 보고서·todo 갱신·merge 준비

**범위**
- `aiworks/working/task_m100_60_stage3.md` 작성 (최종 단계 보고서)
- `aiworks/report/task_m100_60_report.md` 작성 (최종 결과 보고서)
- `aiworks/todos/todo_20261006.md` 상태 갱신: "진행 중" → "구현 완료" (merge/close는 별도 승인)
- `git status` 확인 → 미커밋 파일 0건
- merge/close는 작업지시자 별도 승인 대기

**완료 기준**
- [ ] `aiworks/working/task_m100_60_stage3.md` 작성
- [ ] `aiworks/report/task_m100_60_report.md` 작성
- [ ] `aiworks/todos/todo_20261006.md` 상태 갱신
- [ ] `git status --short` 0건
- [ ] **마지막 커밋 직전** 작업지시자 승인 요청 (사용자 명시 지시)

---

## 3. 단계별 산출물 ��크리스트

| 단계 | 산출물 | 위치 | 승인 필요 |
|---|---|---|---|
| 1 | 소스 변경 | `now-cm/now-cm-graphql/.../AbstractDataFetcherExceptionResolver.java` | ✅ (사용자 사전 승인) |
| 1 | 신규 테스트 | `now-cm/now-cm-graphql/src/test/.../AbstractDataFetcherExceptionResolverTest.java` | ✅ |
| 1 | 단계별 보고서 | `aiworks/working/task_m100_60_stage1.md` | ✅ |
| 2 | 빌드 검증 로그 | (보고서 인라인) | ✅ |
| 2 | 단계별 보고서 | `aiworks/working/task_m100_60_stage2.md` | ✅ |
| 3 | 최종 보고서 | `aiworks/report/task_m100_60_report.md` | ✅ |
| 3 | todo 갱신 | `aiworks/todos/todo_20261006.md` | ✅ |
| **Last** | **마지막 커밋 (Stage 3 산출물 일괄)** | `local/task60` | ⚠️ **명시적 승인 필요** |

## 4. 단계별 commit 메시지 규약

```
[Stage 1] task_m100_60 stage1: AbstractDataFetcherExceptionResolver 구조 변경
- @Bean exceptionResolver 제거
- DataFetcherExceptionResolverAdapter 상속
- resolveToSingleError 표준 훅 구현
- AbstractDataFetcherExceptionResolverTest 신규 추가
```

```
[Stage 2] task_m100_60 stage2: 컨슈머 10+ 모듈 빌드 검증
- 영향 모듈 전수 build 성공 확인
- now-cm-gen 템플릿 빌드 검증
```

```
[Stage 3] task_m100_60 stage3: 최종 보고서·todo 갱신
- aiworks/report/task_m100_60_report.md
- aiworks/working/task_m100_60_stage3.md
- aiworks/todos/todo_20261006.md 상태 갱신
```
> Stage 3 커밋이 **마지막 커밋**. 사용자의 "��지막 git commit은 승인 필요" 지시에 따라 commit 직전 추가 승인 요청.

## 5. 단계별 보고서 템���릿

각 단계 종료 시 `aiworks/working/task_m100_60_stage{N}.md` 작성. 템플릿:

```markdown
# Stage {N} 완료 보고서 ��� #60 (task_m100_60)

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

**상태**: 사용자 사�� 일괄 승인
