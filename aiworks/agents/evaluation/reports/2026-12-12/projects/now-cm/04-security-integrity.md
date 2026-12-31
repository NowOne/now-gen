# Stage 04 · 보안 및 데이터 무결성

2026-12-12 회차 · 대상 `now-cm`의 명시적 Gradle 모듈 32개 · `local/devel@e26e1cea5cb3deafe58508c3d45ec4f566e34ecb` · PARTIAL

[구조 조사](../../01-project-discovery.md) · [아키텍처 평가](../../02-architecture-foundation.md) · [회차 진행표](../../README.md)

**우선 조치 대상은 비밀번호 저장 인코더의 서버 기본 조립이다.** 공통 모듈에 비용 조절이 가능한 PBKDF2 구현이 있지만 관리 서버가 구성하는 기본 인코더는 SHA-512다. 나머지 경계는 코드의 방어 동작과 운영 구성을 분리해 판정했다. 운영 서버·계정·공유 데이터에 대한 검증은 수행하지 않았다.

## 경계별 확인

| 흐름 | 보호 또는 실패 처리 | 판정과 후속 검증 |
|---|---|---|
| 인증 → 권한 확인 → GraphQL | GqlSchemaMappingAspect:55–76이 로그인과 주입된 접근 검사기의 결정을 확인한 뒤 위임한다. | 등록된 필드의 라이브러리 경로 확인. 서버 전체 매핑·역할별 적용은 HOLD. 이전 F-04-002의 전체 서버 판정은 승계하지 않는다. |
| 회사 결정 → 요청 → 연결 → 반납 | Stage 02의 회사 매핑·세션 저장 후 CmRequestContextFilter가 request scope에 바인딩한다. provider는 스키마 설정, 반납 시 기본값 복귀, finally에서 연결 닫기를 수행한다. 복귀·닫기 동시 실패는 원 예외를 유지한다. | F-02-005. 자동 정리 코드는 확인했다. 역할별 회사 선택과 실제 풀에서 두 회사 연속 재대여의 격리는 HOLD. |
| 파일 입력 → 서비스·응답 | AbstractFileUploadController에 최대 크기 설정이 있고 다운로드는 미리보기와 첨부 처리를 구분한다. | 이전 F-04-009의 크기 통제 부재 설명은 현행 코드와 다르다. 저장소 소유권·운영 설정은 shared 평가로 전달한다. |
| 데이터 변경 → 트랜잭션 | 서비스가 트리 저장소 능력을 먼저 검사하고 로컬 구현의 잠금을 사용한다. 원격 구현은 비지원 연산을 거부한다. | 로컬과 원격의 트랜잭션 범위를 호출자 계약에 명시한다. 중간 실패 후 DB 상태는 미검증이다. F-03-002의 인메모리 교체는 별도 위험이다. |
| 외부 호출 → 실패 처리 | 원격 저장소와 OIDC 구현은 외부 응답을 서비스 계약으로 변환한다. SNS에는 공급자 키 갱신·토큰 검증 테스트가 있다. | 원격 쓰기 타임아웃 시 서버의 처리 완료 여부, 재시도·멱등성은 소비 시스템에서 검증해야 한다. |
| 공급망·오류 공개 | F-01-001과 F-02-007의 빌드 설정이 공통 모듈에 적용된다. GraphQL에는 일반 오류의 지역화 및 원문 비노출 테스트가 있다. | 실제 배포된 SBOM, 외부 보안 권고와 적용 버전 대응, 운영 로깅은 미확인이다. 개별 CVE 판정은 보류한다. |

## 정식 발견과 방어 기준

**F-04-001 · 관리 서버의 비밀번호 저장 기본값**　High, R3, P1, OPEN. [이전 공통 평가](../../../2026-12-02/shared/04-security-integrity.md)의 ID를 재사용했다. 원인은 관리 서버 구성과 passwd 기본값의 결합이다. CryptoConfig:99–104가 DefaultPasswordEncoder를 하나만 팩토리에 전달하고 AbstractPasswordEncoder:24–38은 SHA-512를 기본으로 둔다. 반면 PBKDF2PasswordEncoder:37–38에는 반복 비용이 설정돼 있다. 기존 SHA 형식 검증이 필요한 경우가 있어 일괄 교체보다 신규 저장과 기존 검증을 분리해야 한다. 기본 경로는 코드에서 확신도 높음, 실제 배포에서 재정의했는지는 미확인이다. **완료 조건은 신규 계정의 저장 형식, 기존 계정 로그인, 재해시 및 롤백 호환을 합성 계정으로 검증하는 것**이다. 이 판단은 라이브러리 전체의 암호 기능에 대한 판정과 구별한다. [OWASP 비밀번호 저장 지침](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html)

## 모듈별 C·H 평가

C는 보안, H는 데이터 무결성이다. N/A는 표본의 직접 책임 밖, HOLD는 소비 서버·외부 시스템 또는 DB가 필요함을 뜻한다. 숫자는 확인한 직접 책임에만 부여한다. F-04-001 외의 운영 취약점을 확정한 행은 없다.

| 모듈 | C | H | 확인한 경계 또는 남은 검증 | 증거 |
|---|---|---|---|---|
| now-cm-action | N/A | N/A | 등록 주체가 허용한 액션 집합을 결정한다. | [AbstractActionRegistry.java](../../../../../../../now-cm/now-cm-action/src/main/java/com/nowone/cm/action/abst/AbstractActionRegistry.java) |
| now-cm-cache | N/A | HOLD | 무효화 예외를 기록하고 반환하므로 소비자가 실패 여부를 판별할 수 있는지 확인한다. | [AbstractBaseCaffeineCache.java](../../../../../../../now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/abst/AbstractBaseCaffeineCache.java) |
| now-cm-client | HOLD | N/A | 키 및 설정의 최초 등록·교체 권한은 호출 경계에서 확인한다. | [CmClientApiManager.java](../../../../../../../now-cm/now-cm-client/src/main/java/com/nowone/cm/client/CmClientApiManager.java) |
| now-cm-cmm | N/A | N/A | 컨텍스트를 읽는 코드는 요청 밖의 기본값과 구분해야 한다. | [CmRequestContext.java](../../../../../../../now-cm/now-cm-cmm/src/main/java/com/nowone/cm/context/CmRequestContext.java) |
| now-cm-crypto | HOLD | N/A | 키 획득·보관·회전은 소비자의 주입 설정도 점검해야 한다. | [InputSecretInitKeyService.java](../../../../../../../now-cm/now-cm-crypto/src/main/java/com/nowone/cm/crypto/key/impl/InputSecretInitKeyService.java) |
| now-cm-crypto-bc | HOLD | N/A | 지원 알고리즘·모드의 범위와 실제 선택 정책을 구분한다. | [BouncyCastleCryptoService.java](../../../../../../../now-cm/now-cm-crypto-bc/src/main/java/com/nowone/cm/crypto/service/impl/BouncyCastleCryptoService.java) |
| now-cm-crypto-jasypt | HOLD | N/A | 레거시 암호문 호환과 신규 쓰기 정책을 각각 결정한다. | [JasyptStringEncryptor.java](../../../../../../../now-cm/now-cm-crypto-jasypt/src/main/java/com/nowone/cm/crypto/jasypt/impl/JasyptStringEncryptor.java) |
| now-cm-data | N/A | 2 | 중복 키에 의해 입력 건수와 저장 건수가 달라질 수 있다. | [DefaultMapDataAdapter.java](../../../../../../../now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/impl/DefaultMapDataAdapter.java) |
| now-cm-data-jpa | N/A | HOLD | DB 롤백과 유일 제약은 실제 매핑·DB에서 확인해야 한다. | [AbstractJPAAdapter.java](../../../../../../../now-cm/now-cm-data-jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java) |
| now-cm-event | N/A | HOLD | 처리를 생략해도 되는 이벤트와 필수 이력 이벤트를 소비자가 구분해야 한다. | [AbstractEventListener.java](../../../../../../../now-cm/now-cm-event/src/main/java/com/nowone/cm/event/abst/AbstractEventListener.java) |
| now-cm-event-spring | N/A | HOLD | 발행만으로 커밋 이후 전달·재시도를 보장할 수 없다. | [SpringEventPublisher.java](../../../../../../../now-cm/now-cm-event-spring/src/main/java/com/nowone/cm/event/impl/SpringEventPublisher.java) |
| now-cm-gen | N/A | N/A | 생성 경로와 쓰기 승인, 기존 파일 소유권이 경계다. | [AbstractSourceGenTest.java](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractsourcegentest-e26e1cea5) |
| now-cm-graphql | HOLD | N/A | 서버가 실제 설치한 resolver와 응답·로그 마스킹은 별도 확인한다. | [AbstractDataFetcherExceptionResolver.java](../../../../../../../now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java) |
| now-cm-graphql-controller | HOLD | N/A | 필드 매핑 범위와 주입한 권한 검사기의 정책이 유효해야 한다. | [GqlSchemaMappingAspect.java](../../../../../../../now-cm/now-cm-graphql-controller/src/main/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspect.java) |
| now-cm-graphql-service | N/A | N/A | 데이터 접근 통제는 호출자와 업무 서비스 계약에 의존한다. | [AbstractGqlService.java](../../../../../../../now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractGqlService.java) |
| now-cm-http-service | N/A | N/A | 요청 파라미터는 소비 액션에서 검증해야 한다. | [AbstractHttpParam.java](../../../../../../../now-cm/now-cm-http-service/src/main/java/com/nowone/web/cm/http/action/abst/AbstractHttpParam.java) |
| now-cm-multi-tenant | HOLD | HOLD | 스키마 복귀 실패 후 풀 재사용·회사 권한은 소비 서버에서 검증해야 한다. | [SchemaMultiTenantConnectionProvider.java](../../../../../../../now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java) |
| now-cm-passwd | 1 | N/A | 관리 서버 기본 인코더 선택이 비밀번호 저장 강도를 결정한다. | [DefaultPasswordEncoderFactory.java](../../../../../../../now-cm/now-cm-passwd/src/main/java/com/nowone/cm/passwd/impl/DefaultPasswordEncoderFactory.java) |
| now-cm-repository | N/A | N/A | 로컬 트랜잭션에 필요한 잠금은 원격 구현에서 유지되지 않는다. | [CmTreeRepository.java](../../../../../../../now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmTreeRepository.java) |
| now-cm-restclient-service | N/A | 2 | 원격 실패·재시도에서 중복 쓰기와 로컬 트랜잭션 의미가 달라진다. | [AbstractTreeRestRepository.java](../../../../../../../now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractTreeRestRepository.java) |
| now-cm-security-cert-bc | HOLD | N/A | 자체 검증과 소비자의 신뢰 체인·키 사용 정책은 별도다. | [BcSelfSignedCertificateService.java](../../../../../../../now-cm/now-cm-security-cert-bc/src/main/java/com/nowone/cm/crypto/service/impl/BcSelfSignedCertificateService.java) |
| now-cm-service | N/A | HOLD | 지원하지 않는 저장소에서 부분 갱신 전에 종료해야 한다. | [AbstractTreeService.java](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java) |
| now-cm-sns | HOLD | N/A | 키 교체와 발급자 정책·실패 처리는 공급자 구성에 종속된다. | [AbstractOIDCSnsAuthService.java](../../../../../../../now-cm/now-cm-sns/src/main/java/com/nowone/cm/sns/service/abst/AbstractOIDCSnsAuthService.java) |
| now-cm-token | N/A | N/A | 열거형 선택과 토큰의 검증·인가는 서로 다른 책임이다. | [TokenResType.java](../../../../../../../now-cm/now-cm-token/src/main/java/com/nowone/cm/token/constant/TokenResType.java) |
| now-cm-token-jwt | HOLD | N/A | 서명 검증과 서비스별 발급자·대상·만료 정책을 함께 확인한다. | [DefaultJwtTokenGenerator.java](../../../../../../../now-cm/now-cm-token-jwt/src/main/java/com/nowone/cm/token/jwt/impl/DefaultJwtTokenGenerator.java) |
| now-cm-validator | N/A | N/A | 등록자가 빠뜨린 업무 조건은 검증 체인에 포함되지 않는다. | [CmCompositeValidator.java](../../../../../../../now-cm/now-cm-validator/src/main/java/com/nowone/cm/dto/validator/impl/CmCompositeValidator.java) |
| now-cm-web | HOLD | N/A | 세션 번들과 브라우저 데이터 형식의 일치를 확인한다. | [AbstractWebScriptCrypto.java](../../../../../../../now-cm/now-cm-web/src/main/java/com/nowone/web/cm/service/abst/AbstractWebScriptCrypto.java) |
| now-cm-web-http-client | HOLD | N/A | 외부 서비스와 인증서 신뢰 정책을 소비 환경에서 확인한다. | [HttpUrlConnService.java](../../../../../../../now-cm/now-cm-web-http-client/src/main/java/com/nowone/cm/web/http/client/HttpUrlConnService.java) |
| now-cm-webmvc | HOLD | N/A | 제외 URL·비동기 경계 및 서버의 필터 순서가 결과에 영향을 준다. | [CmRequestContextFilter.java](../../../../../../../now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/filter/impl/CmRequestContextFilter.java) |
| now-cm-webmvc-boot | HOLD | N/A | 오류 응답 advice의 적용 대상은 관리 서버가 정한다. | [AbstractRoutingConfigSupport.java](../../../../../../../now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config/AbstractRoutingConfigSupport.java) |
| now-cm-webmvc-upload | HOLD | HOLD | 파일 소유권과 저장소의 승인 정책은 구현체 책임이다. | [AbstractFileDownController.java](../../../../../../../now-cm/now-cm-webmvc-upload/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownController.java) |
| now-cm-webui | HOLD | N/A | 클라이언트 표시 제어와 서버 권한 검사를 각각 확인한다. | [cm.resource.scope.js](../../../../../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/ui25d/core/cm.resource.scope.js) |

## 재검증 순서

1. P1 · 신규 저장 인코더와 레거시 검증 분리를 확인한다. [PasswordEncoderTest.java](../../../../../../../now-cm/now-cm-passwd/src/test/java/com/nowone/cm/passwd/PasswordEncoderTest.java)
2. P1 · 다른 회사의 데이터가 있는 테스트 DB와 실제 연결 풀에서 요청 간 선택·반납·복귀 실패를 확인한다. 현재 provider 테스트는 모의 연결에서 실패 순서를 다룬다. [SchemaMultiTenantConnectionProviderTest.java](../../../../../../../now-cm/now-cm-multi-tenant/src/test/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProviderTest.java)
3. P2 · 허용·거부 필드, 객체 소유권, 업로드 저장 실패와 부분 결과, 원격 쓰기 응답 유실 시 중복 처리 여부를 서버 계약 테스트로 연결한다. 공통 Aspect 단위 테스트와 설정만으로 운영 통제를 확정할 수 없다. [GqlSchemaMappingAspectTest.java](../../../../../../../now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspectTest.java)
