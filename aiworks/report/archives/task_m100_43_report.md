# task_m100_43 최종 결과 보고서

## 1. 작업 개요

- 이슈: `#43`
- 제목: now-am GraphQL 작업 단위 인가 정책
- 브랜치: `local/task43`
- 대상 프로젝트: `now-am`, `now-cm`, `now-mvc-server`, 인접 GraphQL/보안 모듈
- 최종 상태: 완료 보고 및 승인 요청

## 2. 작업 목적

`now-am` GraphQL 계층에서 작업 단위 인가 정책을 공통 GraphQL 진입점에 적용하고, `now-am` 권한 모델의 리소스 URL과 퍼미션 해시 기반 접근 판단 흐름을 테스트와 문서로 고정하는 것이 목적이었다.

## 3. 주요 변경 내용

### 3.1 GraphQL 작업 단위 인가 적용

- `GqlSchemaMappingAspect`를 추가하여 `@SchemaMapping` 메서드 호출 전 로그인 및 접근 권한을 검사하도록 했다.
- GraphQL 인가 경로는 `GQL:{typeName}.{field}` 형식으로 생성한다.
- 관리자 서버 `SecurityConfig`에서 `GqlSchemaMappingAspect` Bean을 등록하도록 했다.
- AOP 사용을 위해 `now-admin-mvc-server`에 `spring-aop`, `aspectjweaver` 의존성을 추가했다.

### 3.2 공통 접근 판단 계약 정리

- `CmAccessChecker` 공통 계약을 추가했다.
- `DefaultAmAccessChecker`에서 `AmResource`, `AmPermHash`, 사용자 퍼미션 목록 기반 접근 판단을 수행하도록 했다.
- 기존 `AmModelInterService#checkAccess` 책임은 제거하고, 역할/퍼미션/메뉴 조회 책임만 남겼다.
- HTTP 요청 단위 인가와 GraphQL 작업 단위 인가가 `CmAccessChecker`를 공유하도록 정리했다.

### 3.3 로그인 사용자 정보 계약 공통화

- `LoggedInfoInterService`를 `now-inter/common`에서 `now-cm-service`로 이동했다.
- GraphQL service 및 security 구현체가 이동된 `com.nowone.cm.service.LoggedInfoInterService`를 참조하도록 변경했다.

### 3.4 테스트 보완

다음 테스트를 추가했다.

- `DefaultAmAccessCheckerTest`
- `GqlSchemaMappingAspectTest`
- `AmResourceGqlControllerTest`

검증 범위:

- 접근 허용/거부 정책
- GraphQL 경로 생성
- 로그인 실패 및 접근 거부 예외 변환
- `AmResource` GraphQL controller delegation

## 4. 작성 문서

- `aiworks/plans/task_m100_43.md`
- `aiworks/plans/task_m100_43_impl.md`
- `aiworks/working/task_m100_43_stage1.md`
- `aiworks/working/task_m100_43_stage2.md`
- `aiworks/working/task_m100_43_stage3.md`
- `aiworks/working/task_m100_43_stage4.md`
- `aiworks/report/task_m100_43_report.md`
- `aiworks/todos/todo_20260620.md`

## 5. 단계별 요약

| 단계 | 내용 | 결과 |
|---|---|---|
| Stage 1 | 현행 변경사항 및 GraphQL 인가 적용 지점 인벤토리 | 완료 |
| Stage 2 | 테스트 시나리오 정의 및 기존 테스트 구조 확인 | 완료 |
| Stage 3 | 최소 구현 보완 및 테스트 작성 | 완료 |
| Stage 4 | 모듈 빌드 및 회귀 검증 | 완료 |
| Stage 5 | 최종 보고서 및 todo 상태 갱신 | 완료 |

## 6. 검증 결과

### 6.1 Stage 3 신규 테스트 검증

실행 명령:

```bash
./gradlew --rerun-tasks :now-am:now-am-inter-default:test :now-cm:now-cm-graphql-controller:test :now-am:now-am-graphql-service-default-controller:test
```

결과:

- BUILD SUCCESSFUL
- `DefaultAmAccessCheckerTest`: 9 tests, failures 0, errors 0, skipped 0
- `GqlSchemaMappingAspectTest`: 5 tests, failures 0, errors 0, skipped 0
- `AmResourceGqlControllerTest`: 7 tests, failures 0, errors 0, skipped 0

### 6.2 Stage 4 회귀 검증

최종 실행 명령:

```bash
./gradlew --rerun-tasks \
  :now-am:now-am-inter-default:test \
  :now-cm:now-cm-graphql-controller:test \
  :now-am:now-am-graphql-service-default-controller:test \
  :now-inter:security-impl:compileJava \
  :now-inter:web-admin-impl:compileJava \
  :now-mvc-server:now-admin-mvc-server:compileJava \
  :now-cms:now-cms-graphql-service-default:test \
  :now-cms:now-cms-graphql-service-default-controller:test \
  :now-login:now-login-graphql-service-default:compileJava \
  :now-share:now-share-graphql-service-default-controller:test
```

결과:

- BUILD SUCCESSFUL
- 135 actionable tasks executed
- `:now-mvc-server:now-admin-mvc-server:compileJava` 성공
- `:now-inter:security-impl:compileJava` 성공
- `:now-inter:web-admin-impl:compileJava` 성공
- `:now-login:now-login-graphql-service-default:compileJava` 성공
- `:now-share:now-share-graphql-service-default-controller:test`는 테스트 소스가 없어 `NO-SOURCE` 처리됨

주요 테스트 결과:

| 테스트 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `DefaultAmAccessCheckerTest` | 9 | 0 | 0 | 0 |
| `GqlSchemaMappingAspectTest` | 5 | 0 | 0 | 0 |
| `AmResourceGqlControllerTest` | 7 | 0 | 0 | 0 |
| `DefaultCmsContentGqlServiceTest` | 6 | 0 | 0 | 0 |
| `CmsContentTaxonMutationGqlControllerTest` | 4 | 0 | 0 | 0 |

## 7. 특이 사항

- 기본 셸 환경의 `JAVA_HOME`은 JDK 17을 가리키는 것으로 확인되어, 검증 시 `JAVA_HOME=D:\project\java\jdk25`를 명시했다.
- Java LSP는 여러 차례 초기화 실패 또는 즉시 종료되어 진단 결과를 얻지 못했다. Gradle compile/test로 대체 검증했다.
- `spring-boot-starter-aop`는 현재 저장소/버전 조합에서 resolve되지 않아 `spring-aop`, `aspectjweaver` 직접 의존성으로 대체했다.
- Gradle native access 경고, deprecated feature 경고, 일부 기존 deprecated/unchecked note가 출력되었으나 최종 빌드 실패로 이어지지 않았다.

## 8. 남은 위험 요소

- `@SchemaMapping` 전역 Aspect 적용으로 now-am 외 GraphQL resolver도 인가 대상이 된다. 현재 회귀 검증은 통과했으나 운영 데이터의 `AmResource.resUrl` 등록 정책이 함께 관리되어야 한다.
- nested field resolver까지 인가 대상이 될 수 있으므로, 향후 운영 리소스 등록 기준에서 query/mutation 작업과 field resolver 작업을 구분할 필요가 있다.
- `#42` HTTP 요청 단위 인가와 `#43` GraphQL 작업 단위 인가는 `CmAccessChecker`를 공유하므로, 후속 변경 시 두 범위를 문서에서 계속 구분해야 한다.

## 9. 결론

`now-am` GraphQL 작업 단위 인가 정책에 대한 문서화, 테스트 보완, 회귀 검증을 완료했다. 최종 회귀 검증이 성공했으며, 오늘 할일 문서의 `#43` 상태를 완료로 갱신했다.

## 10. 최종 승인 요청

본 최종 결과 보고서 승인 후 작업 완료 처리 및 후속 Git 절차를 진행할 수 있다.
