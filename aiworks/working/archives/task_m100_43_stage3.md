# task_m100_43 Stage 3 완료 보고서

## 1. 단계 개요

- 이슈: `#43`
- 단계: Stage 3 - 최소 구현 보완 및 테스트 작성
- 대상: GraphQL 작업 단위 인가 정책 단위 테스트
- 선행 단계: `aiworks/working/task_m100_43_stage2.md`

## 2. 완료 내용

### 2.1 `DefaultAmAccessChecker` 접근 판단 테스트 추가

신규 테스트 파일을 추가했다.

- `now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java`

검증한 시나리오는 다음과 같다.

| 시나리오 | 기대 결과 |
|---|---|
| `userOid`가 비어 있음 | 거부 |
| `requestPath`가 비어 있음 | 거부 |
| 리소스가 없음 | 거부 |
| 리소스 `useYn != Y` | 거부 |
| 리소스 `permHashOid`가 공백 | 허용 |
| 사용자 퍼미션 목록이 비어 있음 | 거부 |
| 리소스 퍼미션 목록이 비어 있음 | 거부 |
| 사용자 퍼미션과 리소스 퍼미션 교집합 존재 | 허용 |
| 사용자 퍼미션과 리소스 퍼미션 교집합 없음 | 거부 |

### 2.2 `GqlSchemaMappingAspect` GraphQL 경로 및 예외 테스트 추가

신규 테스트 파일을 추가했다.

- `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspectTest.java`

검증한 시나리오는 다음과 같다.

| 시나리오 | 기대 결과 |
|---|---|
| 로그인하지 않은 사용자 | `CmGraphQLException`, `NOT_LOGIN` |
| 로그인했지만 접근 권한 없음 | `CmGraphQLException`, `ACCESS_DENIED` |
| 로그인 및 접근 허용 | 원래 resolver 진행 및 결과 반환 |
| class/method `@SchemaMapping` 존재 | `GQL:AmResourceMutation.addPermList` 경로로 접근 검사 |
| class/method annotation 없음 | class simple name 및 method name fallback 경로로 접근 검사 |

현재 구현은 annotation이 없을 때 fallback을 수행한다. annotation 속성이 비어 있는 경우의 별도 fallback은 현재 구현 정책이 아니므로 테스트에 포함하지 않았다.

### 2.3 `AmResource` GraphQL controller delegation 테스트 추가

신규 테스트 파일을 추가했다.

- `now-am/now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmResourceGqlControllerTest.java`

검증한 시나리오는 다음과 같다.

| 대상 | 기대 결과 |
|---|---|
| `listPerms` | `AmResourceGqlService#listPerms` 호출 |
| `changeParentOrder` | `AmResourceGqlService#changeParentOrder` 호출 |
| `changeUseYn` | `AmResourceGqlService#changeUseYn` 호출 |
| `addPermList` | `AmResourceGqlService#addPermList` 호출 |
| `removePerm` | `AmResourceGqlService#removePerm` 호출 |
| inherited `get` | 공통 Query service 호출 |
| inherited `add` | input을 DTO로 변환 후 공통 Mutation service 호출 |

## 3. 변경 파일

- `now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java`
- `now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspectTest.java`
- `now-am/now-am-graphql-service-default-controller/src/test/java/com/nowone/am/graphql/controller/AmResourceGqlControllerTest.java`

이번 단계에서 production code 또는 build 파일은 추가 수정하지 않았다.

## 4. 검증 결과

### 4.1 LSP 진단

다음 파일에 대해 LSP 진단을 시도했으나 Java LSP 서버가 즉시 종료되어 진단 결과를 얻지 못했다.

- `DefaultAmAccessCheckerTest.java`
- `GqlSchemaMappingAspectTest.java`
- `AmResourceGqlControllerTest.java`

따라서 이번 단계의 컴파일 검증은 Gradle 테스트 실행으로 대체했다.

### 4.2 Gradle 테스트

JDK 25 환경을 명시하기 위해 다음 설정으로 테스트를 실행했다.

```powershell
$env:JAVA_HOME='D:\project\java\jdk25'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
```

실행 명령:

```bash
./gradlew --rerun-tasks :now-am:now-am-inter-default:test :now-cm:now-cm-graphql-controller:test :now-am:now-am-graphql-service-default-controller:test
```

결과:

- BUILD SUCCESSFUL
- 35 actionable tasks executed
- `DefaultAmAccessCheckerTest`: 9 tests, failures 0, errors 0, skipped 0
- `GqlSchemaMappingAspectTest`: 5 tests, failures 0, errors 0, skipped 0
- `AmResourceGqlControllerTest`: 7 tests, failures 0, errors 0, skipped 0

## 5. 특이 사항

- 기본 셸 환경의 `JAVA_HOME`은 JDK 17을 가리키는 것으로 확인되었으나, 프로젝트는 JDK 25 toolchain을 요구한다. 검증 시 `JAVA_HOME=D:\project\java\jdk25`를 명시해 실행했다.
- Gradle 실행 중 native access 및 deprecated Gradle feature 경고가 출력되었지만 테스트 실패로 이어지지는 않았다.

## 6. Stage 3 결론

Stage 2에서 정의한 1차 테스트 대상과 `now-am` GraphQL controller delegation 테스트를 모두 추가했다. 접근 판단 정책, GraphQL 경로 생성 및 예외 변환, `AmResource` GraphQL 작업 단위 delegation이 테스트로 고정되었다.

## 7. 다음 단계 승인 요청

Stage 3 완료 결과 승인을 요청한다. 승인 후 Stage 4 - 모듈 빌드 및 회귀 검증을 진행한다.
