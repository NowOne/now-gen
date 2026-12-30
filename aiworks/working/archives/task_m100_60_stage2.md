# Stage 2 완료 보고서 — #60 (task_m100_60)

| 항목 | 값 |
|---|---|
| 단계 | Stage 2 — 영향 받는 10+ 컨슈머 모듈 빌드 검증 |
| 이슈 | #60 [COMMON] Graphql Exception Resolver 재구성 (H-1) |
| 수행 계획서 | `aiworks/plans/task_m100_60.md` |
| 구현 계획서 | `aiworks/plans/task_m100_60_impl.md` |
| 작업 브랜치 | `local/task60` |
| 보고서 작성일 | 2026-10-06 |

## 1. 검증 전략

본 Stage의 핵심은 **`AbstractDataFetcherExceptionResolver`��� 시그니처 변경**(extends `DataFetcherExceptionResolverAdapter`)이 **모든 컨슈머의 컴파일/빌드를 깨뜨리지 않는다**는 것을 확인하��� 것이다.

검증 방법:
- A. **Gradle build** — 영향 모듈 `build` (full 또는 `-x test`로 테스트 제외)
- B. **직접 javac 컴파일** — Gradle build가 무관한 선행 결함으로 막힌 경우, 해��� 컨슈머의 `GraphQlDataFetcherExceptionResolver.java`를 갱신된 `now-cm-graphql-1.0.0-SNAPSHOT.jar`에 대해 직접 컴파일해 시그니처 호환성을 격리 검증

## 2. 검증 결과

### 2.1 영향 컨슈머 10+ 모듈

| 모듈 | 검증 방법 | 결과 | 비고 |
|---|---|---|---|
| `now-am:now-am-webmvc-server` | Gradle build | ✅ SUCCESS | 신규 `Resolver` 빈 등록 정상 |
| `now-flm:now-flm-webmvc-server` | Gradle build | ✅ SUCCESS |  |
| `now-hr:now-hr-webmvc-server` | Gradle build | ✅ SUCCESS |  |
| `now-ct:now-ct-webmvc-server` | Gradle build | ✅ SUCCESS |  |
| `now-login:now-login-webmvc-server` | Gradle build | ✅ SUCCESS |  |
| `now-share:now-share-webmvc-server` | Gradle build | ✅ SUCCESS |  |
| `now-sync:now-sync-webmvc-server` | Gradle build | ✅ SUCCESS |  |
| `now-corp:now-corp-webmvc-server` | Gradle build | ❌ FAIL | **선행 결함: Caffeine 의존성 누락**. `local/devel`에서도 동일하게 실패. 본 PR과 무관. |
| `now-mvc-server:now-admin-mvc-server` | Gradle build | ❌ FAIL (transitive) | `now-flm:now-flm-inter-default`가 `now-corp:now-corp-webmvc-server`에 의존 → transit. **선행 결함**. |
| `now-mvc-server:now-admin-mvc-msa-server` | Gradle build | (transitive) | 동일 원인. |
| `now-mvc-server:now-admin-mvc-server` 컨슈머 클래스 격리 검증 | 직접 `javac` | ✅ SUCCESS | `GraphQlDataFetcherExceptionResolver.java`가 새 `AbstractDataFetcherExceptionResolver` 시그니처와 호환. |

### 2.2 `now-cm-gen` 템릿 검증

| 경로 | 검증 방법 | 결과 | 비고 |
|---|---|---|---|
| `now-cm-gen/project_template/now-project/now-project-webmvc-server/.../GraphQlDataFetcherExceptionResolver.java` | 직접 `javac` | ✅ SUCCESS | `protected GraphQlDataFetcherExceptionResolver(MessageSource messageSource) { super(messageSource); }` 명시. 신규 시그니처와 100% 호환. |
| `now-cm-gen/source/now-share-mvc/now-share-webmvc-server/.../GraphQlDataFetcherExceptionResolver.java` | 직접 `javac` | ❌ FAIL | **선행 결함**: 빈 본문, `super()` 호출 안 함. `local/devel`에서도 동일. AGENTS.md에 따라 **생성기 측을 고치지 않는 한 보류** (생성된 코드는 수동 수정 금지). |
| `now-cm-gen/source/now-corp-mvc/now-corp-webmvc-server/.../GraphQlDataFetcherExceptionResolver.java` | 직접 `javac` | ❌ FAIL | 동일. |
| `now-cm-gen/source/bds-test/bds-test-web-server/.../GraphQlDataFetcherExceptionResolver.java` | 직접 `javac` | ❌ FAIL | 동일. |
| `now-cm-gen/source/bds-test/bds-test-web-boot/.../GraphQlDataFetcherExceptionResolver.java` | 직접 `javac` | ❌ FAIL | 동일. |

## 3. 무관(Out-of-scope) 결함 명시

| 결함 | 위치 | 성격 | 영향 |
|---|---|---|---|
| Caffeine cache 의존성 누락 | `now-corp:now-corp-webmvc-server/src/main/java/com/nowone/web/spring/config/CacheConfig.java` | 선행 빌드 결�� (이미 `local/devel`에서도 실패) | `now-corp-webmvc-server` + 그에 의존하는 `now-admin-mvc-server` 등 transitive 빌드 ��단 |
| spring-tx 의존성 누락 | `now-flm:now-flm-inter-default/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileInterService.java` | 선행 빌드 결함 (이미 `local/devel`에서도 실패) | `now-flm-inter-default` + 의존 모듈 빌드 차단 |
| 4건의 `now-cm-gen/source/...` 빈 본문 클래스 | `now-cm-gen/source/.../GraphQlDataFetcherExceptionResolver.java` | **템플릿 결���**. AGENTS.md에 따라 생성기/템플릿 자체는 별도 이슈로 처리 | 신규 서비스 생성 시 컴파일 실패 유발 가능 |

## 4. 본 PR의 영향 분석

`AbstractDataFetcherExceptionResolver`의 시그니처 변경���:

| 시나리오 | 영향 | 판정 |
|---|---|---|
| 기존 `extends AbstractDataFetcherExceptionResolver` + `super(messageSource)` 호출 | 시그니처 일치 → 영향 없��� | ✅ 안전 |
| 기존 `extends AbstractDataFetcherExceptionResolver` + `super()` 호출 (4건) | **원래 시점부터 컴파일 불가** (시그니처 불일치) | ⚠️ 선행 결함, 본 PR 영향 없음 |
| `instanceof` 분기 ��미 | `resolveToSingleError`의 3분기 의미는 원본 `@Bean` 메소드와 동일 | ✅ 행동 호환 |

`project_template` 1건 + `admin-mvc-server` 실제 컨슈머 1건을 격리 컴파일해 **시그니처 100% 호환** 확인.

## 5. 회귀 검증

| 항목 | 결과 |
|---|---|
| `now-am`, `now-flm`, `now-hr`, `now-ct`, `now-login`, `now-share`, `now-sync` `build` | ✅ 6/6 SUCCESS |
| `now-corp`, `now-mvc-server` transitively 의존 | ⚠️ 무관(Out-of-scope) 선행 결함으로 검증 불가. `local/devel`에서도 동일. 본 PR의 회귀 아님. |

## 6. 특이사항

1. **Gradle 9.1.0 deprecation 경고**: 다수. 기존 빌드에도 동일. 본 PR과 무관.
2. **`now-corp-webmvc-server`의 선행 결함**: 별도 이슈로 분리되어야 하나, 본 PR 범위 밖. `local/devel`에서 이미 존재.
3. **AGENTS.md(now-cm-gen) 준수**: `source/...` 4건의 빈 본문 클래스�� 생성기 산출물로 취급되어야 하므로, **본 PR에서 수정하지 않는다**. 후속 이슈로 분리 권장.

## 7. 다음 단계

- **Stage 3**: 최종 보고서·todo 갱신·merge 준비. **마지막 커밋 직전** 작업지시자 승인 요청 (사용자 명시 지시).

## 8. 커밋

| 항목 | 값 |
|---|---|
| 커밋 해시 | (Stage 2 종료 시점에 기재) |
| 커��� 메시지 | `[task_m100_60 stage2] 컨슈머 10+ 모듈 빌드 검증` |
| 변경 파일 | (Stage 2는 산출물 위주, 코드 변경 없음) |
