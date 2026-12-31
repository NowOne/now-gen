# Stage 03 · 세부 프로젝트 품질

2026-12-12 회차 · 대상 `now-cm`의 명시적 Gradle 모듈 32개 · `local/devel@e26e1cea5cb3deafe58508c3d45ec4f566e34ecb` · COMPLETED

[구조 조사](../../01-project-discovery.md) · [아키텍처 평가](../../02-architecture-foundation.md) · [회차 진행표](../../README.md)

공통 모듈은 등록, 조회, DTO 변환, 트리 연산의 계약을 분리한다. 대표 변경 시나리오에서 확인한 구체적인 차이는 로컬 맵의 중복 ID 처리다. 작업 시작 시 존재한 미추적 파일은 이번 회차의 01·02·README 세 파일이었다. 모듈별 직접 의존과 소비자 전수 목록은 구조 조사에 있다. 전용 업무 DBML과 now-cm 용어집은 없고, 공통 계약에는 now-cm/AGENTS.md와 도메인 지도·영속성·생성 매뉴얼이 적용된다.

## 모듈별 정적 평가

B는 코드 품질, F는 문서 일치, G는 유지보수성, K는 변경 안전성이다. 점수는 0–4이며, 대표 계약을 확인한 범위에 한정한다. F의 HOLD는 개별 모듈 문서와 구현의 독립 대조 근거 부족이다. 테스트 파일은 사례 설계 근거이고 이번 단계에서 실행한 결과는 아니다.

| Gradle 모듈 (:now-cm 하위) | B | F | G | K | 확인한 동작·제약 | 근거 |
|---|---|---|---|---|---|---|
| now-cm-action | 3 | HOLD | 3 | 3 | 이름·액션 검증 후 레지스트리에 등록하고 중복 이름을 거부한다. | [AbstractActionRegistry.java](../../../../../../../now-cm/now-cm-action/src/main/java/com/nowone/cm/action/abst/AbstractActionRegistry.java) |
| now-cm-cache | 3 | HOLD | 3 | 3 | 로컬 Caffeine의 키별 로딩과 만료·용량 기본값을 캡슐화한다. | [AbstractBaseCaffeineCache.java](../../../../../../../now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/abst/AbstractBaseCaffeineCache.java) |
| now-cm-client | 3 | HOLD | 3 | 3 | 싱글턴 관리자와 이름별 API 설정 수명이 결합된다. | [CmClientApiManager.java](../../../../../../../now-cm/now-cm-client/src/main/java/com/nowone/cm/client/CmClientApiManager.java) |
| now-cm-cmm | 3 | 3 | 3 | 3 | 요청별 식별자와 원자적 순번을 공통 타입에 둔다. | [CmRequestContext.java](../../../../../../../now-cm/now-cm-cmm/src/main/java/com/nowone/cm/context/CmRequestContext.java) |
| now-cm-crypto | 3 | HOLD | 3 | 3 | 입력 키·IV와 서비스 구현을 분리하고 실패 시 버퍼 정리를 시험한다. | [InputSecretInitKeyService.java](../../../../../../../now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/key/impl/InputSecretInitKeyService.java) |
| now-cm-crypto-bc | 3 | HOLD | 3 | 3 | 공급자별 알고리즘을 한 서비스로 묶고 독립 벡터와 비교한다. | [BouncyCastleCryptoService.java](../../../../../../../now-cm/now-cm-crypto-bc/src/main/java/com/nowone/cm/crypto/service/impl/BouncyCastleCryptoService.java) |
| now-cm-crypto-jasypt | 3 | 3 | 3 | 3 | 동기화된 문자열 변환기가 주입된 암호 구현으로 위임한다. | [JasyptStringEncryptor.java](../../../../../../../now-cm/now-cm-crypto-jasypt/src/main/java/com/nowone/cm/crypto/jasypt/impl/JasyptStringEncryptor.java) |
| now-cm-data | 2 | HOLD | 3 | 2 | 개별 추가는 중복 키를 거부하고 일괄 교체는 마지막 값을 남긴다. | [DefaultMapDataAdapter.java](../../../../../../../now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/impl/DefaultMapDataAdapter.java) |
| now-cm-data-jpa | 3 | 3 | 3 | 3 | 공통 JPA 어댑터가 조회·변환 및 일괄 추가를 제공한다. | [AbstractJPAAdapter.java](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java) |
| now-cm-event | 3 | HOLD | 3 | 3 | 이벤트 종류별 콜백을 분리하고 지원하지 않는 종류는 무시한다. | [AbstractEventListener.java](../../../../../../../now-cm/now-cm-event/src/main/java/com/nowone/cm/event/abst/AbstractEventListener.java) |
| now-cm-event-spring | 3 | HOLD | 3 | 2 | Spring 발행기에 위임하는 얇은 어댑터다. | [SpringEventPublisher.java](../../../../../../../now-cm/now-cm-event-spring/src/main/java/com/nowone/cm/event/impl/SpringEventPublisher.java) |
| now-cm-gen | 3 | 3 | 2 | 3 | 엔티티 생성 테스트는 체크아웃 경로를 찾아 템플릿을 사용한다. | [AbstractSourceGenTest.java](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractsourcegentest-e26e1cea5) |
| now-cm-graphql | 3 | HOLD | 3 | 3 | 공개 오류 메시지와 내부 예외 처리 경로를 구분한다. | [AbstractDataFetcherExceptionResolver.java](../../../../../../../now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java) |
| now-cm-graphql-controller | 3 | HOLD | 3 | 3 | 공통 Aspect가 로그인·인가 검사 후 서비스로 위임한다. | [GqlSchemaMappingAspect.java](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java) |
| now-cm-graphql-service | 3 | HOLD | 3 | 3 | 얇은 GraphQL 서비스가 DTO와 식별자를 업무 서비스에 전달한다. | [AbstractGqlService.java](../../../../../../../now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractGqlService.java) |
| now-cm-http-service | 3 | HOLD | 3 | 3 | 서블릿 요청 파라미터와 로그인 훅을 추상화한다. | [AbstractHttpParam.java](../../../../../../../now-cm/now-cm-http-service/src/main/java/com/nowone/web/cm/http/action/abst/AbstractHttpParam.java) |
| now-cm-multi-tenant | 3 | 3 | 3 | 3 | 스키마 선택과 연결 반납을 한 provider에서 처리한다. | [SchemaMultiTenantConnectionProvider.java](../../../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java) |
| now-cm-passwd | 3 | HOLD | 3 | 3 | 팩토리가 등록된 인코더와 저장 형식의 호환을 관리한다. | [DefaultPasswordEncoderFactory.java](../../../../../../../now-cm/now-cm-passwd/src/main/java/com/nowone/cm/passwd/impl/DefaultPasswordEncoderFactory.java) |
| now-cm-repository | 3 | 3 | 3 | 3 | 트리 저장소가 이동 가능 여부와 잠금 연산을 계약으로 노출한다. | [CmTreeRepository.java](../../../../../../../now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmTreeRepository.java) |
| now-cm-restclient-service | 3 | 3 | 3 | 3 | 공통 저장 계약을 HTTP 요청으로 변환하고 불가능한 트리 연산을 거부한다. | [AbstractTreeRestRepository.java](../../../../../../../now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractTreeRestRepository.java) |
| now-cm-security-cert-bc | 3 | HOLD | 3 | 2 | 발급 입력을 검증하고 생성한 인증서의 서명을 자체 확인한다. | [BcSelfSignedCertificateService.java](../../../../../../../now-cm/now-cm-security-cert-bc/src/main/java/com/nowone/cm/crypto/service/impl/BcSelfSignedCertificateService.java) |
| now-cm-service | 3 | 3 | 3 | 3 | 트리 서비스가 이동 전에 저장소 능력·부모 잠금 계약을 사용한다. | [AbstractTreeService.java](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java) |
| now-cm-sns | 3 | HOLD | 3 | 3 | OIDC 설정과 검증기 상태를 구성하고 공급자별 구현으로 분리한다. | [AbstractOIDCSnsAuthService.java](../../../../../../../now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/abst/AbstractOIDCSnsAuthService.java) |
| now-cm-token | 3 | HOLD | 3 | 2 | 응답 유형 문자열을 열거형으로 변환하며 미등록 값은 예외 처리한다. | [TokenResType.java](../../../../../../../now-cm/now-cm-token/src/main/java/com/nowone/cm/token/constant/TokenResType.java) |
| now-cm-token-jwt | 3 | HOLD | 3 | 3 | JWT 헤더와 내용 모델을 변환하고 서명 계약 테스트를 갖춘다. | [DefaultJwtTokenGenerator.java](../../../../../../../now-cm/now-cm-token-jwt/src/main/java/com/nowone/cm/token/jwt/impl/DefaultJwtTokenGenerator.java) |
| now-cm-validator | 3 | HOLD | 3 | 3 | 복합 검증기는 등록 순서대로 위임하고 첫 예외를 전파한다. | [CmCompositeValidator.java](../../../../../../../now-cm/now-cm-validator/src/main/java/com/nowone/cm/dto/validator/impl/CmCompositeValidator.java) |
| now-cm-web | 3 | HOLD | 3 | 3 | 브라우저 필드 암호화와 복호화의 중간 객체를 정리한다. | [AbstractWebScriptCrypto.java](../../../../../../../now-cm/now-cm-web/src/main/java/com/nowone/web/cm/service/abst/AbstractWebScriptCrypto.java) |
| now-cm-web-http-client | 3 | HOLD | 3 | 3 | HTTP 요청 구성과 타임아웃을 공통 경로로 관리한다. | [HttpUrlConnService.java](../../../../../../../now-cm/now-cm-web-http-client/src/main/java/com/nowone/cm/web/http/client/HttpUrlConnService.java) |
| now-cm-webmvc | 3 | HOLD | 3 | 3 | 요청 스코프에서 필터 체인을 실행하고 문맥을 정리한다. | [CmRequestContextFilter.java](../../../../../../../now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilter.java) |
| now-cm-webmvc-boot | 3 | HOLD | 3 | 3 | 이름에 맞는 Bean을 선택하고 누락 이름은 명시적으로 거부한다. | [AbstractRoutingConfigSupport.java](../../../../../../../now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config/AbstractRoutingConfigSupport.java) |
| now-cm-webmvc-upload | 3 | HOLD | 3 | 3 | 다운로드 원본·미리보기 응답의 미디어 정책을 분리한다. | [AbstractFileDownController.java](../../../../../../../now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownController.java) |
| now-cm-webui | 3 | 3 | 3 | 3 | UI25d 리소스 스코프는 해제 순서·중복 해제를 테스트한다. | [cm.resource.scope.js](../../../../../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/ui25d/core/cm.resource.scope.js) |

## 자체 발견과 의존 위험

**F-03-002 · 일괄 교체의 중복 ID 처리**　now-cm-data, B·K, Medium, R2, P2, OPEN. 12월 2일 모듈 보고서의 [DATA-01](../../../projects/now-cm/now-cm-data/2026-12-02.md)을 현재 회차의 표준 ID와 연결했다. 동일 원인 한 건이다. DefaultMapDataAdapter의 copyById(58–68행)는 같은 키에 put을 반복하고, replace(71–75행)는 그 결과로 기존 맵을 교체한다. add(87–94행)는 중복을 거부한다. 같은 입력이라도 일괄 경로에서는 앞선 값이 사라진다. 정적 확신도 높음. 업무 서버에서 실제로 해당 일괄 입력을 쓰는지는 미확인이다. 기존 데이터를 먼저 비우기 전에 대체 맵을 작성하는 방식은 보존할 강점이다. 중복 거부 또는 마지막 값 우선 중 공개 계약을 정하고 반환 데이터·오류 시 기존 상태를 테스트해야 한다. [DefaultMapDataAdapter.java](../../../../../../../now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/impl/DefaultMapDataAdapter.java) · [DefaultMapDataServiceTest.java](../../../../../../../now-cm/now-cm-data/src/test/java/com/nowone/cm/data/service/DefaultMapDataServiceTest.java)

| 문서 또는 기존 발견 | 대조 결과와 개선 기준 |
|---|---|
| JPA 영속성 가이드 | JPA 어댑터의 DTO 변환과 서비스의 저장소 위임은 표본에서 일치한다. 도메인 DB의 제약은 별도 검증이 필요하다. |
| F-02-002 · 모듈 구조 | REST 트리 저장소는 원격 잠금 및 루트 이동을 명시적으로 거부한다. 로컬과 원격을 교체할 때 구현별 지원 범위를 기술해야 한다. |
| F-02-009 · 생성 매뉴얼 | Gradle의 생성 태그 분리와 경로 탐색은 일치한다. 템플릿 변경은 여러 도메인의 다음 생성물에 전파된다. |
| WebUI 가이드 | 공통 자원 위치와 UI25d 자원 스코프를 확인했다. 활성 서버 SDL과 도메인 사본 차이는 소비 서버 발견 F-02-003으로 관리한다. |

## 변경 시나리오와 개선 순서

1. 맵 교체 정책 변경 시 단건 추가, 초기 적재, 일괄 교체의 중복·null·빈 입력을 함께 대조한다. 합성 입력으로 실패 전후 상태를 비교하면 DATA-01의 완료 조건을 검증할 수 있다.
2. 트리 이동 계약을 바꾸면 repository → service → JPA·REST 어댑터를 함께 확인한다. 로컬 저장소의 잠금과 REST의 사전 거부가 각각 대표 사례다. [CmTreeRepository.java](../../../../../../../now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmTreeRepository.java) · [AbstractTreeService.java](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java) · [AbstractTreeRestRepository.java](../../../../../../../now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractTreeRestRepository.java)
3. 생성기·DTO 변경은 현재 모듈 컴파일만으로 검증이 끝나지 않는다. 신규 생성물의 형식과 기존 소비자의 직렬화·스키마 호환을 확인한다. Stage 04에는 저장소·권한 경계를, Stage 05에는 중복 키 및 트리 연산의 회귀 검출 여부를 전달한다.
