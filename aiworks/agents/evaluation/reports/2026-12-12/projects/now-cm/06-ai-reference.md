# Stage 06 · AI 기준 코드 적합성 및 작업 통제

2026-12-12 회차 · 대상 `now-cm`의 명시적 Gradle 모듈 32개 · `local/devel@e26e1cea5cb3deafe58508c3d45ec4f566e34ecb` · COMPLETED

[구조 조사](../../01-project-discovery.md) · [아키텍처 평가](../../02-architecture-foundation.md) · [회차 진행표](../../README.md)

**재사용할 구현은 실행한 계약 테스트와 함께 고른다.** 액션 이름 등록, 검증기의 순서·실패 전파, DTO 위임, UI25d 리소스 해제는 책임과 기대 결과를 함께 찾을 수 있다. 저장 정책이 다른 어댑터, 호환용 암호 설정, 생성 템플릿은 그대로 복제할 때 다른 도메인으로 예상하지 않은 동작이 전파된다.

## 모듈별 판단

J는 AI 기준 코드 적합성, O는 AI 작업 통제다. 통제 점수는 관련 테스트·타입·태스크 수준의 국소적 근거다. 조직 전체의 CI 차단은 확인하지 못했다. 각 행의 판단은 모듈 전체 복제 허가와 구분한다.

| 모듈 | J | O | AI 판정 | 참고할 범위·제한 | 대표 구현 | 관련 테스트 소스 |
|---|---|---|---|---|---|---|
| now-cm-action | 3 | 3 | 조건부 적합 | 레지스트리 입력 검증 | [AbstractActionRegistry.java](../../../../../../../now-cm/now-cm-action/src/main/java/com/nowone/cm/action/abst/AbstractActionRegistry.java) | [AbstractActionRegistryTest.java](../../../../../../../now-cm/now-cm-action/src/test/java/com/nowone/cm/action/abst/AbstractActionRegistryTest.java) |
| now-cm-cache | 3 | 3 | 조건부 적합 | 로컬 캐시로 범위 한정 | [AbstractBaseCaffeineCache.java](../../../../../../../now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/abst/AbstractBaseCaffeineCache.java) | [DefaultCmCacheTest.java](../../../../../../../now-cm/now-cm-cache/src/test/java/com/nowone/cm/cache/impl/DefaultCmCacheTest.java) |
| now-cm-client | 3 | 3 | 조건부 적합 | 독립적인 설정 수명 확인 후 사용 | [CmClientApiManager.java](../../../../../../../now-cm/now-cm-client/src/main/java/com/nowone/cm/client/CmClientApiManager.java) | [CmClientApiManagerTest.java](../../../../../../../now-cm/now-cm-client/src/test/java/com/nowone/cm/client/CmClientApiManagerTest.java) |
| now-cm-cmm | 3 | 3 | 조건부 적합 | 요청 문맥과 식별자 계약 | [CmRequestContext.java](../../../../../../../now-cm/now-cm-cmm/src/main/java/com/nowone/cm/context/CmRequestContext.java) | [CmRequestContextTest.java](../../../../../../../now-cm/now-cm-cmm/src/test/java/com/nowone/cm/context/CmRequestContextTest.java) |
| now-cm-crypto | 3 | 3 | 조건부 적합 | 키 소유권을 명시한 구현에 한정 | [InputSecretInitKeyService.java](../../../../../../../now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/key/impl/InputSecretInitKeyService.java) | [InputSecretInitKeyServiceIvContractTest.java](../../../../../../../now-cm/now-cm-crypto/src/test/java/com/nowone/cm/crypto/InputSecretInitKeyServiceIvContractTest.java) |
| now-cm-crypto-bc | 3 | 3 | 조건부 적합 | 공급자 상호운용 테스트 패턴 | [BouncyCastleCryptoService.java](../../../../../../../now-cm/now-cm-crypto-bc/src/main/java/com/nowone/cm/crypto/service/impl/BouncyCastleCryptoService.java) | [BouncyCastleGcmContractTest.java](../../../../../../../now-cm/now-cm-crypto-bc/src/test/java/com/nowone/cm/crypto/BouncyCastleGcmContractTest.java) |
| now-cm-crypto-jasypt | 3 | 3 | 조건부 적합 | 기존 형식 이관용 | [JasyptStringEncryptor.java](../../../../../../../now-cm/now-cm-crypto-jasypt/src/main/java/com/nowone/cm/crypto/jasypt/impl/JasyptStringEncryptor.java) | [JaspytLegacyCompatibilityTest.java](../../../../../../../now-cm/now-cm-crypto-jasypt/src/test/java/com/nowone/cm/crypto/jaspyt/JaspytLegacyCompatibilityTest.java) |
| now-cm-data | 2 | 3 | 개선 후 재평가 | 중복 정책을 명시한 뒤 사용 | [DefaultMapDataAdapter.java](../../../../../../../now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/impl/DefaultMapDataAdapter.java) | [DefaultMapDataServiceTest.java](../../../../../../../now-cm/now-cm-data/src/test/java/com/nowone/cm/data/service/DefaultMapDataServiceTest.java) |
| now-cm-data-jpa | 3 | 3 | 조건부 적합 | DB별 계약 테스트와 함께 사용 | [AbstractJPAAdapter.java](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java) | [AbstractJPAAdapterAddAllTest.java](../../../../../../../now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapterAddAllTest.java) |
| now-cm-event | 3 | 3 | 조건부 적합 | 기본 라우팅의 무시 정책 확인 | [AbstractEventListener.java](../../../../../../../now-cm/now-cm-event/src/main/java/com/nowone/cm/event/abst/AbstractEventListener.java) | [AbstractEventListenerRoutingTest.java](../../../../../../../now-cm/now-cm-event/src/test/java/com/nowone/cm/event/abst/AbstractEventListenerRoutingTest.java) |
| now-cm-event-spring | HOLD | 2 | 판단 보류 | 전달 보장이 별도로 있는 경우 | [SpringEventPublisher.java](../../../../../../../now-cm/now-cm-event-spring/src/main/java/com/nowone/cm/event/impl/SpringEventPublisher.java) | 직접 테스트 파일 미발견 |
| now-cm-gen | 2 | 2 | 개선 후 재평가 | 기존 코드 재생성 예시로 사용 제한 | [AbstractSourceGenTest.java](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractsourcegentest-e26e1cea5) | [SourceGenerationPathTest.java](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sourcegenerationpathtest-e26e1cea5) |
| now-cm-graphql | 3 | 3 | 조건부 적합 | 예외 응답 계약 테스트 | [AbstractDataFetcherExceptionResolver.java](../../../../../../../now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java) | [AbstractDataFetcherExceptionResolverTest.java](../../../../../../../now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolverTest.java) |
| now-cm-graphql-controller | 3 | 3 | 조건부 적합 | 서버 매핑 범위 확인 후 사용 | [GqlSchemaMappingAspect.java](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java) | [GqlSchemaMappingAspectTest.java](../../../../../../../now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspectTest.java) |
| now-cm-graphql-service | 3 | 3 | 조건부 적합 | 단순 위임 계약 | [AbstractGqlService.java](../../../../../../../now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractGqlService.java) | [AbstractGqlServiceTest.java](../../../../../../../now-cm/now-cm-graphql-service/src/test/java/com/nowone/cm/graphql/service/abst/AbstractGqlServiceTest.java) |
| now-cm-http-service | 3 | 3 | 조건부 적합 | HTTP 경계에서 검증 책임 명시 | [AbstractHttpParam.java](../../../../../../../now-cm/now-cm-http-service/src/main/java/com/nowone/web/cm/http/action/abst/AbstractHttpParam.java) | [AbstractHttpLoginSuccessServiceTest.java](../../../../../../../now-cm/now-cm-http-service/src/test/java/com/nowone/cm/http/service/abst/AbstractHttpLoginSuccessServiceTest.java) |
| now-cm-multi-tenant | 3 | 3 | 조건부 적합 | 두 회사 통합 검증 후 격리 기준 채택 | [SchemaMultiTenantConnectionProvider.java](../../../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java) | [SchemaMultiTenantConnectionProviderTest.java](../../../../../../../now-cm/now-cm-multi-tenant/src/test/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProviderTest.java) |
| now-cm-passwd | 2 | 3 | 개선 후 재평가 | 기본 조립을 신규 저장의 기준에서 제외 | [DefaultPasswordEncoderFactory.java](../../../../../../../now-cm/now-cm-passwd/src/main/java/com/nowone/cm/passwd/impl/DefaultPasswordEncoderFactory.java) | [PasswordEncoderTest.java](../../../../../../../now-cm/now-cm-passwd/src/test/java/com/nowone/cm/passwd/PasswordEncoderTest.java) |
| now-cm-repository | 3 | 3 | 조건부 적합 | 구현별 능력 표기 | [CmTreeRepository.java](../../../../../../../now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmTreeRepository.java) | [CmRepositoryContractTest.java](../../../../../../../now-cm/now-cm-repository/src/test/java/com/nowone/cm/persistence/CmRepositoryContractTest.java) |
| now-cm-restclient-service | 3 | 3 | 조건부 적합 | 원격에서 지원하는 연산만 참고 | [AbstractTreeRestRepository.java](../../../../../../../now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractTreeRestRepository.java) | [AbstractRestClientContractTest.java](../../../../../../../now-cm/now-cm-restclient-service/src/test/java/com/nowone/cm/restclient/AbstractRestClientContractTest.java) |
| now-cm-security-cert-bc | HOLD | 2 | 판단 보류 | 인증서 용도별 검증 후 사용 | [BcSelfSignedCertificateService.java](../../../../../../../now-cm/now-cm-security-cert-bc/src/main/java/com/nowone/cm/crypto/service/impl/BcSelfSignedCertificateService.java) | 직접 테스트 파일 미발견 |
| now-cm-service | 3 | 3 | 조건부 적합 | 로컬 트랜잭션 전제 명시 | [AbstractTreeService.java](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java) | [TreeMoveCapabilityTest.java](../../../../../../../now-cm/now-cm-service/src/test/java/com/nowone/cm/service/abst/TreeMoveCapabilityTest.java) |
| now-cm-sns | 3 | 3 | 조건부 적합 | 합성 공급자 테스트와 함께 적용 | [AbstractOIDCSnsAuthService.java](../../../../../../../now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/abst/AbstractOIDCSnsAuthService.java) | [OidcTokenValidationTest.java](../../../../../../../now-cm/now-cm-sns/src/test/java/com/nowone/cm/sns/service/abst/OidcTokenValidationTest.java) |
| now-cm-token | HOLD | 2 | 판단 보류 | 응답 유형 계약에 한정 | [TokenResType.java](../../../../../../../now-cm/now-cm-token/src/main/java/com/nowone/cm/token/constant/TokenResType.java) | 직접 테스트 파일 미발견 |
| now-cm-token-jwt | 3 | 3 | 조건부 적합 | 키와 클레임 정책을 명시한 경우 | [DefaultJwtTokenGenerator.java](../../../../../../../now-cm/now-cm-token-jwt/src/main/java/com/nowone/cm/token/jwt/impl/DefaultJwtTokenGenerator.java) | [JwtSignatureContractTest.java](../../../../../../../now-cm/now-cm-token-jwt/src/test/java/com/nowone/cm/token/jwt/JwtSignatureContractTest.java) |
| now-cm-validator | 3 | 3 | 조건부 적합 | 복합 검증기의 실패 전파 | [CmCompositeValidator.java](../../../../../../../now-cm/now-cm-validator/src/main/java/com/nowone/cm/dto/validator/impl/CmCompositeValidator.java) | [DtoValidationContractTest.java](../../../../../../../now-cm/now-cm-validator/src/test/java/com/nowone/cm/dto/validator/DtoValidationContractTest.java) |
| now-cm-web | 3 | 3 | 조건부 적합 | 웹 암호 계약 범위에 한정 | [AbstractWebScriptCrypto.java](../../../../../../../now-cm/now-cm-web/src/main/java/com/nowone/web/cm/service/abst/AbstractWebScriptCrypto.java) | [WebScriptCryptoContractTest.java](../../../../../../../now-cm/now-cm-web/src/test/java/com/nowone/web/cm/service/WebScriptCryptoContractTest.java) |
| now-cm-web-http-client | 2 | 2 | 개선 후 재평가 | 운영용 클라이언트 계약 확인 | [HttpUrlConnService.java](../../../../../../../now-cm/now-cm-web-http-client/src/main/java/com/nowone/cm/web/http/client/HttpUrlConnService.java) | [ClientRequestTest.java](../../../../../../../now-cm/now-cm-web-http-client/src/test/java/com/nowone/cm/web/http/client/ClientRequestTest.java) |
| now-cm-webmvc | 3 | 3 | 조건부 적합 | 필터 등록과 제외 범위 확인 | [CmRequestContextFilter.java](../../../../../../../now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilter.java) | [CmRequestContextFilterTest.java](../../../../../../../now-cm/now-cm-webmvc/src/test/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilterTest.java) |
| now-cm-webmvc-boot | 3 | 3 | 조건부 적합 | 실제 등록된 키만 예시로 사용 | [AbstractRoutingConfigSupport.java](../../../../../../../now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config/AbstractRoutingConfigSupport.java) | [WebMessageBundleContractTest.java](../../../../../../../now-cm/now-cm-webmvc-boot/src/test/java/com/nowone/web/mvc/spring/config/WebMessageBundleContractTest.java) |
| now-cm-webmvc-upload | 3 | 3 | 조건부 적합 | 소유권 확인이 연결된 경우 | [AbstractFileDownController.java](../../../../../../../now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownController.java) | [AbstractFileDownControllerTest.java](../../../../../../../now-cm/now-cm-webmvc-upload/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownControllerTest.java) |
| now-cm-webui | 3 | 3 | 조건부 적합 | UI 수명주기 패턴에 한정 | [cm.resource.scope.js](../../../../../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/ui25d/core/cm.resource.scope.js) | [ui25d-stage1.test.cjs](../../../../../../../now-cm/now-cm-webui/src/test/js/ui25d-stage1.test.cjs) |

## 대표 사례와 적용 조건

| 분류 | 구현·제약 | 적용 또는 해제 조건 |
|---|---|---|
| 권장 | AbstractActionRegistry의 중복 이름 거부, CmCompositeValidator의 첫 실패 전파 | 같은 이름·실패 계약이 있는 새 구현에서 단위 테스트를 함께 사용한다. |
| 조건부 권장 | SchemaMultiTenantConnectionProvider의 복귀·close 실패 처리 | 단일 스키마 테스트에는 실행 근거가 있다. 두 회사와 실제 인증 경계까지 요구되면 별도 통합 검증이 필요하다. |
| 개선 후 사용 | DefaultMapDataAdapter의 replace, web-http-client의 테스트 환경 | F-03-002의 중복 정책 고정, F-05-014의 테스트 컴파일 복구 후 재평가한다. |
| 참고 제외 | 관리 서버의 기존 비밀번호 저장 기본값을 신규 가입의 예제로 복제 | F-04-001의 비용 조절형 저장·기존 계정 호환 검증 뒤 새 조립 예시를 선정한다. |
| 조건부 권장 | UI25d 리소스 스코프의 해제 순서와 중복 해제 방지 | Node 테스트의 수명주기 계약 범위에 적용한다. 실제 브라우저·서버 인가에는 별도 증거가 필요하다. |

## 생성 단계와 규칙 강제

**F-06-001 · 생성 템플릿 주입 이름과 Java 규칙의 차이**　Medium, R4, P1, OPEN. Java 규칙은 타입 이름의 첫 글자를 소문자로 한 주입 이름을 요구한다. `now-cm/now-cm-gen/src/main/resources/template/service_default.txt:30,36,41`와 `tree_service_default.txt:30`은 도메인별 저장소 타입에 공통 이름 repository를 사용한다. 생성된 코드는 컴파일될 수 있어 형식 검사만으로 차이가 드러나지 않는다. 템플릿 본문의 정적 확신도는 높으며 신규 도메인 생성물에만 전파되는 범위다. 기존 수동 소스는 별도로 관리한다. 템플릿과 규칙 중 의도한 기준을 일치시키고, 파일을 쓰지 않는 대표 엔티티 렌더링 대조로 주입 시그니처를 검증한다.

| 규칙 | 강제 방식과 검출 한계 |
|---|---|
| DBML → 생성 입력 → 템플릿 → 초기 소스 | DBML은 데이터 기준, GenTest는 생성 입력, 이후 변경은 수동 관리다. compileTestJava는 타입을 확인하며 DBML 의미와의 일치는 별도 대조해야 한다. |
| 생성 승인·덮어쓰기 | 일반 Gradle test는 source-generation 태그를 제외한다. 전용 태스크의 단일 대상 검사와 체크아웃 경로 테스트가 있다. IDE 직접 실행과 결과물 검토는 승인·수동 리뷰 범위다. |
| 도메인 내부 구현 의존·중복 공통 구현 | settings.gradle·모듈 의존과 수동 리뷰. Stage 02 비순환 판정은 아키텍처 위반의 자동 차단 근거가 아니다. |
| 인가·테넌트·무결성 | Aspect, provider, DTO별 회귀 근거가 있다. 누락된 서버 등록이나 DBML 제약은 모듈 단위 테스트만으로 검출하기 어렵다. |
| GraphQL·REST 호환 | 선택된 질의/응답 및 원격 미지원 연산을 테스트로 확인할 수 있다. 이전 버전의 모든 클라이언트 호환은 미확인이다. |
| 형식·승인·의존성 | Spotless는 형식을, Java 컴파일은 타입을 검사한다. 의미가 다른 테스트 삭제·단언 약화, 문서 미갱신·승인 외 의존성 변경은 별도 리뷰가 필요하다. |
| CI 차단 | F-06-005의 범위를 재검토했다. 모듈 테스트 및 scripts/consumer-compile-check가 있으므로 자동 검증 일부는 존재한다. 이 규칙들이 merge 전 필수인지 외부 CI 증거가 없다. PARTIAL. |

## 변경 시나리오와 인수인계

- **로컬 맵 교체 계약**. [03 품질](03-project-quality.md)의 F-03-002와 [05 실행 기록](05-test-operation.md)에서 시작한다. 변경 시 생성자·replace의 중복 정책을 맞추고, add와의 차이 및 실패 후 상태를 같이 검증한다. 단건 추가 테스트만 확인하면 일괄 입력의 차이를 놓친다.
- **새 도메인 생성**. DBML, 소스 생성 매뉴얼, 대상 템플릿, 저장소 주입 규칙을 차례로 본다. 생성기 테스트를 일반 검증으로 실행하면 소스 쓰기 위험이 있다. 이번 회차에서 확인한 것은 무쓰기 경로 테스트이며 엔티티 생성은 실행하지 않았다.
- **문서 개선**. 기존 module-structure.md에는 조립 전용 모듈의 실제 예를, source-generation-workflow.md에는 템플릿 무쓰기 대조 위치를 연결한다. now-cm/AGENTS.md에는 공통 규칙을 복사하는 대신 이 매뉴얼과 모듈별 대표 테스트로 가는 링크를 두는 편이 적합하다.
