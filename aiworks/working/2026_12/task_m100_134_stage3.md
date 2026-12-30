# #134 Stage 3 완료보고 — 서버 Scene 검증 오류 표시

- GitHub #134 · `m100` · `local/task134` · 선행 Stage 2 `1341d5c79`. 수행·구현계획 v1의 Batch 사전 일괄 승인 범위에서 수행했다. 최종 승인·통합·Issue 종료는 별도다.
- 작업 유형 `NEW_FEATURE`, `SECURITY`, `TEST`; 위험도 `HIGH`(공개 SDL·관리자 인가). Hyper-Waterfall·Skill Router와 Java 코딩 Skill을 적용했다. DBML 및 테넌트 스키마 규칙을 확인했으며 스키마·DB·의존성은 변경하지 않았다.

## 1. 변경 파일

| 파일 | 변경 후 행 | 변경 |
|---|---:|---|
| `CmsSceneValidator.java` | 885 | 동일 규칙으로 즉시 예외 또는 불변 오류 목록을 반환 |
| `CmsSceneValidatorTest.java` | 383 | 구조 오류, 배열 인덱스, 참조 오류, 모드별 요구사항·문법 오류 및 기존 예외 경로 확인 |
| `CmsSceneValidationQueryGqlController.java` | 61 | 관리자·요청 컨텍스트 확인 후 Scene 검증 호출 |
| `CmsSceneValidationQueryGqlControllerTest.java` | 202 | 실제 SDL·애너테이션으로 GraphQL 요청 실행, 정상·오류 목록, 미인가 요청 거부 검증 |
| `graphqlall/cms/cms.scenevalidation.graphqls` | 15 | 관리자 쿼리 및 오류 타입 |
| `editor/cm.editor.cms.js` | 91 | 검증 쿼리 호출, 응답 누락을 실패 처리 |
| `editor/cm.editor.errors.js` | 16 | 기존 `cntBody.` 경로는 표시용으로 보존하고 객체·필드 매핑에서만 제거 |
| `pagejs/stage8.js` | 73 | CMS 검증 함수가 기본 `onValidate` 훅으로 동작 |
| `ui25d-stage8.test.cjs`, `ui25d-stage8-smoke.cjs` | 230 / 283 | fetch 모킹으로 검증 요청, 오류 클릭·하이라이트, 저장 차단·저장본 검증 확인 |
| `aiworks/todos/2026_12/todo_20261201.md` | #134 1행 추가 | Stage 3 완료 기록 |

`editor/`, `pagejs/`는 WebJar `base/ui25d/` 아래다. 기존 엔진·저장 및 발행 서비스·Gradle 의존성 정의는 변경하지 않았다.

## 2. 서버 API·인가·등록 근거

`CmsSceneValidator.validateDetailed(String sceneJson, boolean runtime)`은 불변 `List<ValidationError>`를 반환한다. `ValidationError(String path, String reason, String code)`는 본문 경로·표시 원인·공통 오류 코드를 담는 Java record다. 오류는 경로별 최초 오류만 보관하며 JSON 파싱·차단 키 검사에서 후속 검증이 불가능하면 해당 오류만 반환한다. 기존 `validateAuthoring`, `validateRuntime`, `validate`는 호출 시 최초 오류에서 같은 `CmException` 코드와 경로를 반환한다.

```graphql
query ValidateScene($sceneJson: String!, $runtime: Boolean!) {
  cmsSceneValidation {
    validate(sceneJson: $sceneJson, runtime: $runtime) { path reason code }
  }
}
```

SDL은 `Query.cmsSceneValidation: CmsSceneValidationQuery`, `validate(...): [CmsSceneValidationError!]!`, `path/reason/code: String!`를 선언한다. 정상은 `[]`; 예: `[{ "path": "cntBody.objects[0].visual.asset", "reason": "정의되지 않은 Asset 참조입니다.", "code": "DATA_VALIDATE_ERROR" }]`. 문법 오류는 `cntBody` 및 `JSON_SYNTAX_ERROR`로 반환한다. GraphQL 실행 오류의 `path` 배열과 응답의 Scene 본문 경로는 별개다.

- **SDL 등록:** 관리자 `src/main/resources/application.yml`의 `spring.graphql.schema.locations: classpath:graphqlall/**/, classpath:graphqlcstm/**/`에 따라 Spring Boot `GraphQlAutoConfiguration`이 `.graphqls` 리소스를 스캔한다. `graphqlall/cms/cms.scenevalidation.graphqls`는 관리자 빌드 리소스에 복사됐고, `CmsGraphqlSchemaTest`의 CMS SDL 자동 조립도 통과했다.
- **리졸버 등록:** 관리자 `build.gradle`의 `now-cms-graphql-service-default-controller` 프로젝트 의존성과 `com.nowone.NowAdminMvcServerApplication`의 `@SpringBootApplication`으로 `@Controller`가 탐색된다. Spring Boot의 `AnnotatedControllerConfigurer`가 `@QueryMapping(name = "cmsSceneValidation")`, 클래스/메서드 `@SchemaMapping`을 자동 연결한다. 관리자 `GraphQlConfig`의 명시적 배선은 공통 스칼라이며, 별도 리졸버 등록 목록은 없다. `BdsHrWebServerApplicationTests.contextLoads` 통과 및 시작 로그의 스키마 검사에서 신규 타입·리졸버 미매핑 항목이 없음을 확인했다.
- **인가와 격리(§22.1):** 운영 관리자 `/graphql`의 `ADMIN` 역할 및 `SecurityConfig`가 설치한 `GqlSchemaMappingAspect`의 `GQL:CmsSceneValidationQuery.validate` 인가 흐름을 유지한다. 테스트 프로필에서 HTTP `/graphql`이 열려 있어도 리졸버가 기존 `CmsContentGraphQlInput.actor`로 로그인·신뢰된 요청 스키마를 확인하고 세션의 `ADMIN` 역할을 요구한다. 검증에는 본문과 모드만 필요하며, 사용자 입력으로 스키마를 선택하거나 DB·외부 URL을 조회하지 않는다.
- **편집기(§22.1):** 저장은 작성용(`runtime=false`), 저장본 미리보기는 실행용(`runtime=true`) 서버 검증을 호출한다. 응답 누락은 검증 통과로 간주하지 않는다. 저장 오류는 선택·하이라이트에 연결하고, 저장본 오류는 미저장 문서와 혼동하지 않도록 목록으로만 표시한다. 클라이언트는 서버 판단을 대체하지 않으며 기존 저장·발행 검증도 그대로다.

## 3. 검증 결과

최초 Gradle(종료 코드 `1`)은 GraphQL 컨트롤러 모듈에서 `AnnotatedControllerConfigurer` 실행에 필요한 Spring Web `ControllerAdviceBean`이 없는 신규 테스트 실패로 관리자 모듈 전에 중단했다. 재개 승인 후 이 테스트만 기존 `CmsContentPubEventGqlControllerTest`와 `CmsPreviewTokenGqlControllerTest`의 실제 SDL 조립 방식(`UnExecutableSchemaGenerator`) 및 명시적 `GraphQLCodeRegistry` 배선으로 바꿨다. 테스트의 배선 좌표·인자는 실제 애너테이션에서 읽으며, 운영 자동 등록 자체의 근거는 위 관리자 부팅 및 설정이다. 의존성 변경은 없다.

```sh
./gradlew :now-cms:now-cms-cmm:test :now-cms:now-cms-service-default:test :now-cms:now-cms-graphql-service-default-controller:test :now-mvc-server:now-admin-mvc-server:test -x :now-cm:now-cm-webui:minifyJS
```

| Gradle 모듈 | Stage 1/2 기준 | Stage 3 전체 재실행 |
|---|---:|---:|
| `now-cms-cmm` | 52/52 | 56/56 |
| `now-cms-service-default` | 318/318 | 318/318 |
| `now-cms-graphql-service-default-controller` | 89/89 | 93/93 |
| `now-admin-mvc-server` | 39/42 | 39/42 |
| 합계 / 명령 종료 코드 | 498/501 / `1` | 506/509 / `1` |

동일 기존 실패 3건: `CmsTemplateRenderingTest.cmsPages_shouldRenderGridTreeAndCompoundFragments`, `SecurityConfigAuthorizationTest.addRolesUrls_shouldIncludeHiPatterns`, `SecurityConfigAuthorizationTest.getRolesUrls_shouldIncludeAllProtectedUrls`. 두 신규 적용 테스트 클래스의 추가 테스트 8건만 따로 비교했고 모두 통과했다. 이를 제외한 `(모듈, classname, name, 결과)` 501건 SHA-256은 기준선과 동일한 `9ce0e0809c69a38cb8999440a0e976f3f57a2870c644b58760aa47b7340d939a`, 비교 종료 코드 `0`. 신규 실패·기존 결과 변경·누락 0건, 스킵 0건.

| Node (`node now-cm/now-cm-webui/src/test/js/<파일>` 개별 실행) | Stage 2 → Stage 3 통과 | 종료 코드 |
|---|---:|---:|
| `ui25d-stage1.test.cjs` ~ `ui25d-stage6.test.cjs` | 각각 9/10/7/4/16/13 → 동일 | 각각 `0` |
| `ui25d-stage8.test.cjs` | 9 → 11 | `0` |
| `ui25d-stage8-smoke.cjs` | 2 → 2 | `0` |
| 합계 | 70 → 72 | 전부 통과 |

- 저장소 지정 Palantir Java Format: `./gradlew :now-cms:now-cms-cmm:spotlessJava :now-cms:now-cms-graphql-service-default-controller:spotlessJava "-PspotlessIdeHook=<수정 Java 4개의 절대경로 목록>"`과 테스트 한 파일 재적용, 앞선 `--dry-run` 포함 종료 코드 `0`. 대상 외 수정 없음.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`, `git diff --check`, `git diff --cached --check` 종료 코드 `0`. `graph.html` 및 `dist` 미생성.

## 4. 미실행(NOT_RUN) 및 Stage 4 인계

- 기존 Stage 0~6 CDP 스모크, 브라우저 로그인 세션을 통한 실제 GraphQL 호출은 환경 미제공으로 NOT_RUN. 이 단계에서는 GraphQL Java 실행·인가 단위 테스트·관리자 컨텍스트 부팅과 Node 스텁을 사용했다.
- WebUI `dist` 재생성 및 독립 WebUI Gradle `test`는 Batch §8 부작용 제외로 NOT_RUN. Graphify 산출물·`.scratch`는 커밋에 포함하지 않았다.
- 기존 검증 규칙을 진단에 재사용했으며, 외부 Registry·URL에 대한 런타임 정책을 추가하지 않았다. 미지원 속성 및 미해결 참조의 Runtime 렌더링 한계는 Stage 2와 동일하다.
- Stage 4는 에디터 샘플과 관리자 진입 경로, `GET /adm/api/ui25d/scenes/stage7` fixture 매핑, 전체 회귀 및 최종 보고를 담당한다.
