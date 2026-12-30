# Stage 05 · 테스트·성능·빌드·운영

2026-12-12 회차 · 대상 `now-cm`의 명시적 Gradle 모듈 32개 · `local/devel@e26e1cea5cb3deafe58508c3d45ec4f566e34ecb` · PARTIAL

[구조 조사](../../01-project-discovery.md) · [아키텍처 평가](../../02-architecture-foundation.md) · [회차 진행표](../../README.md)

**27개 Java 모듈의 선택 테스트 214건과 WebUI 102건이 통과했다.** 같은 테스트의 재실행은 한 번만 집계했다. web-http-client는 테스트 클래스패스 문제로 실행 전 실패했다. 나머지 세 모듈(event-spring, security-cert-bc, token)은 해당 모듈 안에서 추적되는 Java *Test.java가 없어 직접 테스트를 실행하지 않았다. 전 모듈의 전체 스위트, 운영 배포 및 성능은 이 수치에 포함되지 않는다.

## 모듈별 근거

D는 테스트 검출력, E는 성능, I는 빌드·운영, M은 개발환경이다. I의 3은 기존 캐시가 있는 Windows 환경에서 선택 테스트가 빌드된 범위에만 적용한다. E는 부하 측정 근거가 없어 보류했다. 파일 수는 src/test의 *Test.java이며 추상 기반과 생성기 테스트를 포함한다. WebUI는 Node 테스트 파일을 셌다.

| 모듈 | D / E / I / M | 테스트 파일 수 | 검증 대상 → 통과 건수 | 추가 검증할 경계 |
|---|---|---|---|---|
| now-cm-action | 3 / HOLD / 3 / 3 | 3 | `AbstractActionRegistryTest` → 9 | 중복 등록·미등록 조회 |
| now-cm-cache | 3 / HOLD / 3 / 3 | 4 | `DefaultCmCacheTest` → 10 | 동시 로딩·무효화와 빈 결과 |
| now-cm-client | 3 / HOLD / 3 / 3 | 3 | `ClientSecretImportTest.installsDirectSecretWithoutAttemptingImport` → 1 | 설정 교체·외부 서비스 없이 재현 |
| now-cm-cmm | 3 / HOLD / 3 / 3 | 19 | `CmRequestContextTest` → 10 | 동일 스레드의 연속 요청·스코프 종료 |
| now-cm-crypto | 3 / HOLD / 3 / 3 | 6 | `DefaultAesGcmContractTest` → 9 | IV 직렬화·실패 시 버퍼 해제 |
| now-cm-crypto-bc | 3 / HOLD / 3 / 3 | 21 | `BouncyCastleGcmContractTest.matchesIndependentPublicAesGcmVector` → 1 | 다른 공급자와 결과 교차 검증 |
| now-cm-crypto-jasypt | 3 / HOLD / 3 / 3 | 2 | `JaspytLegacyCompatibilityTest` → 2 | 기존 암호문 읽기·동시 호출 지연 |
| now-cm-data | 3 / HOLD / 3 / 3 | 8 | `DefaultMapDataServiceTest` → 31 | 일괄 교체 시 중복 정책과 기존 상태 |
| now-cm-data-jpa | 3 / HOLD / 3 / 3 | 10 | `AbstractJPAAdapterAddAllTest` → 7 | 청크 경계의 flush·중간 실패 롤백 |
| now-cm-event | 3 / HOLD / 3 / 3 | 3 | `AbstractEventListenerRoutingTest` → 9 | null·미지원 종류·실제 리스너 실패 |
| now-cm-event-spring | 2 / HOLD / HOLD / 3 | 0 | 모듈 내 직접 테스트 미발견 | 리스너 실패와 트랜잭션 시점 |
| now-cm-gen | 3 / HOLD / 3 / 3 | 83 | `SourceGenerationPathTest` → 1 | 일반 테스트 태그 제외·경로 해석 |
| now-cm-graphql | 3 / HOLD / 3 / 3 | 3 | `CommonSchemaTest` → 2 | 지역화·상관 식별자·원인 없는 예외 |
| now-cm-graphql-controller | 3 / HOLD / 3 / 3 | 5 | `AbstractBaseQueryGqlControllerTest` → 10 | 허용·거부·등록되지 않은 경계 |
| now-cm-graphql-service | 3 / HOLD / 3 / 3 | 2 | `AbstractGqlServiceTest` → 7 | 원래 인자·오류·결과 보존 |
| now-cm-http-service | 3 / HOLD / 3 / 3 | 3 | `AbstractHttpLoginSuccessServiceTest` → 7 | 로그인 훅 순서·실패 시 이후 훅 생략 |
| now-cm-multi-tenant | 3 / HOLD / 3 / 3 | 3 | `SchemaMultiTenantConnectionProviderTest + SingleSchemaHibernateIntegrationTest` → 15 | 복귀·close 실패 및 풀 재대여 |
| now-cm-passwd | 3 / HOLD / 3 / 3 | 1 | `PasswordEncoderTest` → 39 | 기존 해시 검증과 신규 형식 저장 |
| now-cm-repository | 3 / HOLD / 3 / 3 | 1 | `CmRepositoryContractTest` → 1 | 구현별 이동·잠금 계약 |
| now-cm-restclient-service | 3 / HOLD / 3 / 3 | 2 | `AbstractTreeRestRepositoryTest` → 4 | 요청 변환·누락 응답·미지원 연산 |
| now-cm-security-cert-bc | 2 / HOLD / HOLD / 3 | 0 | 모듈 내 직접 테스트 미발견 | 유효 기간·CA 및 용도 확장 |
| now-cm-service | 3 / HOLD / 3 / 3 | 2 | `TreeMoveCapabilityTest` → 1 | 로컬·원격 이동 경계와 롤백 |
| now-cm-sns | 3 / HOLD / 3 / 3 | 8 | `SnsUserInfoImmutabilityTest` → 10 | 키 회전·검증기 갱신·의존 서비스 실패 |
| now-cm-token | 2 / HOLD / HOLD / 3 | 0 | 모듈 내 직접 테스트 미발견 | 알 수 없는 값·대소문자·호환 |
| now-cm-token-jwt | 3 / HOLD / 3 / 3 | 7 | `JwtKeyTest` → 16 | 독립 공급자 간 서명·검증 호환 |
| now-cm-validator | 3 / HOLD / 3 / 3 | 3 | `DtoValidationContractTest` → 4 | 순서·첫 실패·선택 입력 |
| now-cm-web | 3 / HOLD / 3 / 3 | 1 | `WebScriptCryptoContractTest.decryptsBrowserFieldsWithSessionBundle` → 1 | 번들 호환·오류 분류·버퍼 정리 |
| now-cm-web-http-client | 1 / HOLD / 1 / 2 | 3 | ClientRequestTest 실행 전 컴파일 실패 | 요청 맵 복사·타임아웃·연결 재사용 |
| now-cm-webmvc | 3 / HOLD / 3 / 3 | 8 | `CmRequestContextFilterTest` → 2 | 같은 스레드 연속 요청·비동기 인계 |
| now-cm-webmvc-boot | 3 / HOLD / 3 / 3 | 2 | `WebMessageBundleContractTest` → 4 | 잘못된 Bean 이름·공개 오류 형식 |
| now-cm-webmvc-upload | 3 / HOLD / 3 / 3 | 2 | `AbstractFileDownControllerTest.servesOriginalAndAttachmentAsDownloadsWithoutChangingTheirBytes` → 1 | 첨부·썸네일 응답·서비스 실패 |
| now-cm-webui | 3 / HOLD / HOLD / 3 | 9 | UI25d 9개 파일 → 102 | 리소스 해제·장면 교체와 브라우저 통합 |

## F-05-014 · HTTP 클라이언트 모듈 테스트 컴파일 실패

**Medium · R2 · P1 · OPEN · 실행 확인, 확신도 높음.** 대상은 `now-cm-web-http-client`다. 모듈 build.gradle:24는 SLF4J API를 compileOnly로 두지만 테스트 소스 DevInsecureHttpClientFactory.java:10–11,59도 Logger와 LoggerFactory를 참조한다. Gradle이 compileTestJava에서 이 타입을 해석하지 못해 선택한 ClientRequestTest까지 실행되지 않았다. 운영 코드 컴파일과 다른 모듈 테스트는 진행됐다. 기존 캐시 모듈의 테스트 런타임 사례와 원인 모듈·실패 단계가 달라 별도 ID를 발급했다. 테스트 컴파일 클래스패스에 필요한 API를 명시한 뒤 동일 필터가 실행되고 일반 테스트도 통과하는지 확인한다.

## 실행·미실행 기록

| 실행 | 결과와 해석 |
|---|---|
| Gradle 9.1.0, Temurin 25.0.1, 오프라인·선택 클래스·강제 재실행 | 첫 묶음 10개 모듈 성공. 둘째 묶음은 --continue로 17개 모듈 완료, 1개 컴파일 실패, 전체 종료 코드 1. XML의 tests/failures/errors/skipped를 대조했다. |
| H2·Hikari 단일 스키마 | provider 모의 연결 테스트 14개를 재실행하고 실제 기본 스키마 커밋·롤백·연결 반납 통합 테스트 1개를 추가해 15개 통과. 두 회사 간 격리와 운영 DB 동작은 미확인이다. |
| Node v26.15.0 | UI25d 상태·리소스·작성기 사례 102건 통과, 실패·제외 0. 브라우저와 서버를 함께 기동하지 않았다. |
| JShell 로컬 합성 입력 | 첫 시도는 Windows preferences 접근 제한으로 중단. 허용된 재실행에서 F-03-002를 확인했다. 같은 키로 값 1·2를 replace하면 조회값은 2, 단건 add는 IllegalStateException이었다. |
| 생성·운영 및 성능 | gen 모듈에서는 경로 계산 테스트만 실행했다. 생성, 배포, 외부 DB 쓰기는 수행하지 않았다. Gradle 10 비호환 deprecated 기능 경고가 있었다. 원인 태스크별 분류는 남는다. |

## 재현 명령

저장소 루트 Windows PowerShell 기준이다. 캐시가 채워진 Gradle User Home이 필요하다. Gradle은 모듈 build/와 로컬 캐시에 쓰며 테스트 XML은 다음 실행에서 교체될 수 있다. 이 회차는 기본 체크아웃에서 수행했다. 새 캐시나 다른 OS의 재현성은 확인하지 않았다.

```powershell
.\gradlew.bat --offline --console=plain --continue :now-cm:now-cm-action:test --tests '*AbstractActionRegistryTest' --rerun :now-cm:now-cm-cache:test --tests '*DefaultCmCacheTest' --rerun :now-cm:now-cm-cmm:test --tests '*CmRequestContextTest' --rerun :now-cm:now-cm-data:test --tests '*DefaultMapDataServiceTest' --rerun :now-cm:now-cm-event:test --tests '*AbstractEventListenerRoutingTest' --rerun :now-cm:now-cm-graphql-service:test --tests '*AbstractGqlServiceTest' --rerun :now-cm:now-cm-multi-tenant:test --tests '*SchemaMultiTenantConnectionProviderTest' --rerun :now-cm:now-cm-service:test --tests '*TreeMoveCapabilityTest' --rerun :now-cm:now-cm-validator:test --tests '*DtoValidationContractTest' --rerun :now-cm:now-cm-webmvc-boot:test --tests '*WebMessageBundleContractTest' --rerun
.\gradlew.bat --offline --console=plain --continue :now-cm:now-cm-client:test --tests '*ClientSecretImportTest.installsDirectSecretWithoutAttemptingImport' --rerun :now-cm:now-cm-crypto:test --tests '*DefaultAesGcmContractTest' --rerun :now-cm:now-cm-crypto-bc:test --tests '*BouncyCastleGcmContractTest.matchesIndependentPublicAesGcmVector' --rerun :now-cm:now-cm-crypto-jasypt:test --tests '*JaspytLegacyCompatibilityTest' --rerun :now-cm:now-cm-data-jpa:test --tests '*AbstractJPAAdapterAddAllTest' --rerun :now-cm:now-cm-gen:test --tests '*SourceGenerationPathTest' --rerun :now-cm:now-cm-graphql:test --tests '*CommonSchemaTest' --rerun :now-cm:now-cm-graphql-controller:test --tests '*AbstractBaseQueryGqlControllerTest' --rerun :now-cm:now-cm-http-service:test --tests '*AbstractHttpLoginSuccessServiceTest' --rerun :now-cm:now-cm-passwd:test --tests '*PasswordEncoderTest' --rerun :now-cm:now-cm-repository:test --tests '*CmRepositoryContractTest' --rerun :now-cm:now-cm-restclient-service:test --tests '*AbstractTreeRestRepositoryTest' --rerun :now-cm:now-cm-sns:test --tests '*SnsUserInfoImmutabilityTest' --rerun :now-cm:now-cm-token-jwt:test --tests '*JwtKeyTest' --rerun :now-cm:now-cm-web:test --tests '*WebScriptCryptoContractTest.decryptsBrowserFieldsWithSessionBundle' --rerun :now-cm:now-cm-web-http-client:test --tests '*ClientRequestTest' --rerun :now-cm:now-cm-webmvc:test --tests '*CmRequestContextFilterTest' --rerun :now-cm:now-cm-webmvc-upload:test --tests '*AbstractFileDownControllerTest.servesOriginalAndAttachmentAsDownloadsWithoutChangingTheirBytes' --rerun
.\gradlew.bat --offline --console=plain :now-cm:now-cm-multi-tenant:test --tests '*SchemaMultiTenantConnectionProviderTest' --tests '*SingleSchemaHibernateIntegrationTest' --rerun
node --test now-cm/now-cm-webui/src/test/js/ui25d-stage*.test.cjs
```

## 운영·성능 판단

- **테스트 공백 F-05-002 (기존)**. 단일 스키마의 트랜잭션과 풀 반환, 캐시 기본 동작에는 실행 근거가 생겼다. 회사 전환 후 다른 요청의 스키마, 원격 저장 실패 후 재시도, 직접 테스트가 없는 3개 모듈은 남는다. 공통 전체의 해소 여부는 shared 범위에서 재평가한다.
- **성능**. GqlBatchLoadHelper에는 자식 수·조회 상한이 있다. 한도 전후의 SQL 수, 페이지 크기별 p95와 메모리 사용량을 같은 데이터로 비교해야 한다. JPA 일괄 처리의 단위 테스트는 flush 분할을 다루며 실제 처리량과 풀 대기시간은 측정하지 않았다.
- **운영 재현성**. F-01-003의 외부 CI·배포 증거 및 F-02-007의 버전 예외가 남는다. 기존 로컬 캐시 성공은 새 환경에서의 의존성 조달 근거가 아니다. 공통 라이브러리만으로 관리 서버 운영 승인을 판정할 수 없다.
