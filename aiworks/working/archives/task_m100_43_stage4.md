# task_m100_43 Stage 4 완료 보고서

## 1. 단계 개요

- 이슈: `#43`
- 단계: Stage 4 - 모듈 빌드 및 회귀 검증
- 대상: GraphQL 작업 단위 인가 정책 관련 모듈 및 인접 회귀 모듈
- 선행 단계: `aiworks/working/task_m100_43_stage3.md`

## 2. 수행 내용

### 2.1 회귀 검증 대상

다음 모듈을 대상으로 컴파일 및 테스트를 실행했다.

| 모듈 | 검증 목적 |
|---|---|
| `:now-am:now-am-inter-default:test` | `DefaultAmAccessChecker` 정책 테스트 |
| `:now-cm:now-cm-graphql-controller:test` | `GqlSchemaMappingAspect` 및 공통 GraphQL controller 테스트 |
| `:now-am:now-am-graphql-service-default-controller:test` | `AmResource` GraphQL controller delegation 테스트 |
| `:now-inter:security-impl:compileJava` | 이동된 `LoggedInfoInterService` import 및 보안 구현 컴파일 확인 |
| `:now-inter:web-admin-impl:compileJava` | HTTP template 접근 판단의 `CmAccessChecker` 의존 컴파일 확인 |
| `:now-mvc-server:now-admin-mvc-server:compileJava` | `GqlSchemaMappingAspect` Bean 등록 및 관리자 서버 조립 컴파일 확인 |
| `:now-cms:now-cms-graphql-service-default:test` | `LoggedInfoInterService` 패키지 이동에 따른 기존 GraphQL service 테스트 회귀 확인 |
| `:now-cms:now-cms-graphql-service-default-controller:test` | 공통 Query 메서드 인자 변경에 따른 기존 controller 테스트 회귀 확인 |
| `:now-login:now-login-graphql-service-default:compileJava` | `LoggedInfoInterService` 패키지 이동 영향 확인 |
| `:now-share:now-share-graphql-service-default-controller:test` | 공통 Query 메서드 인자 변경 영향 확인 |

### 2.2 발견된 빌드 이슈 및 조치

첫 번째 Stage 4 회귀 검증에서 다음 오류가 발생했다.

```text
Could not find org.springframework.boot:spring-boot-starter-aop:.
Required by: project ':now-mvc-server:now-admin-mvc-server'
```

신규 추가된 `spring-boot-starter-aop` 의존성이 버전 없이 해석되어 실패했다. 이후 명시 버전을 적용했으나, 현재 저장소/버전 조합에서는 다음 오류가 이어졌다.

```text
Could not find org.springframework.boot:spring-boot-starter-aop:4.1.0.
```

이에 따라 unavailable starter를 제거하고, 프로젝트에서 이미 사용하는 버전 속성에 맞춰 직접 AOP 의존성으로 교체했다.

변경 파일:

- `now-mvc-server/now-admin-mvc-server/build.gradle`

변경 내용:

```gradle
implementation "org.springframework:spring-aop:${springVersion}"
implementation "org.aspectj:aspectjweaver:${aspectjVersion}"
```

이 변경 후 `:now-mvc-server:now-admin-mvc-server:compileJava`가 성공했다.

## 3. 최종 검증 명령

JDK 25 환경을 명시하기 위해 다음 설정으로 실행했다.

```powershell
$env:JAVA_HOME='D:\project\java\jdk25'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
```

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

## 4. 최종 검증 결과

- BUILD SUCCESSFUL
- 135 actionable tasks executed
- `:now-mvc-server:now-admin-mvc-server:compileJava` 성공
- `:now-inter:security-impl:compileJava` 성공
- `:now-inter:web-admin-impl:compileJava` 성공
- `:now-login:now-login-graphql-service-default:compileJava` 성공
- `:now-share:now-share-graphql-service-default-controller:test`는 테스트 소스가 없어 `NO-SOURCE` 처리됨

주요 테스트 결과는 다음과 같다.

| 테스트 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `DefaultAmAccessCheckerTest` | 9 | 0 | 0 | 0 |
| `GqlSchemaMappingAspectTest` | 5 | 0 | 0 | 0 |
| `AmResourceGqlControllerTest` | 7 | 0 | 0 | 0 |
| `DefaultCmsContentGqlServiceTest` | 6 | 0 | 0 | 0 |
| `CmsContentTaxonMutationGqlControllerTest` | 4 | 0 | 0 | 0 |

## 5. LSP 진단

다음 주요 Java 파일에 대해 LSP 진단을 재시도했다.

- `SecurityConfig.java`
- `GqlSchemaMappingAspect.java`
- `DefaultAmAccessChecker.java`
- `CmAccessChecker.java`

하지만 Java LSP 서버가 즉시 종료되거나 초기화 timeout이 발생해 진단 결과를 얻지 못했다. 이번 단계에서는 Gradle 컴파일과 테스트 성공으로 대체 검증했다.

## 6. 경고 및 참고 사항

- Gradle 실행 중 native access 경고가 출력되었다.
- Gradle deprecated feature 경고가 출력되었다.
- `CustomSimpleJpaRepository.java`의 deprecated API 사용 note가 출력되었다.
- `AjaxGqlParam.java`의 unchecked/unsafe operations note가 출력되었다.
- 위 항목들은 이번 Stage 4 작업으로 새롭게 발생한 실패는 아니며, 최종 빌드 실패로 이어지지 않았다.

## 7. Stage 4 결론

GraphQL 작업 단위 인가 정책과 관련된 테스트 모듈 및 인접 회귀 모듈의 컴파일/테스트 검증을 완료했다. `spring-boot-starter-aop` 의존성 문제는 직접 `spring-aop`, `aspectjweaver` 의존성으로 교체하여 해결했고, 최종 회귀 검증은 성공했다.

## 8. 다음 단계 승인 요청

Stage 4 완료 결과 승인을 요청한다. 승인 후 Stage 5 - 최종 문서화 및 todo 상태 갱신을 진행한다.
