# Stage 01 · 프로젝트 구조 및 기준 조사

7개 업무 도메인이 공통 라이브러리와 도메인 간 계약을 사용하고, 관리 MVC 서버가 구현체를 하나의 Spring Boot 애플리케이션으로 조립한다. `settings.gradle`의 명시적 모듈은 122개다. Gradle 경로에 포함되는 구조적 상위 프로젝트 10개와 루트를 더하면 전체 프로젝트는 133개다. 각 모듈의 소유 경로와 양방향 의존성 목록을 아래에 기록했다.

## 평가 기준

| 항목 | 확인 결과 |
|---|---|
| 회차 · 일자 · 단계 · 대상 | 2026-12-12 (KST) · Stage 01 · `all` |
| 실제 저장소 · 브랜치 | `D:/nowworks/now-msa` · `local/devel` |
| 기준 커밋 | `e26e1cea5cb3deafe58508c3d45ec4f566e34ecb` |
| 시작 상태 | 미커밋 변경 없음. `git worktree list`에는 기본 체크아웃 1개 |
| 검토 수준 · 상태 | 구성 파일 전수 조사, 구현·운영 문서 표본 확인 · COMPLETED |
| JDK · 빌드 | Temurin 25.0.1, `D:/project/java/jdk25` · Java toolchain 25 · Gradle Wrapper 9.1.0 |
| 기술 스택 | Spring Boot 4.1.2, Spring Security 7.1.2, Spring Data JPA, Hibernate 7.4.1.Final, Spring GraphQL, Thymeleaf. 루트 `build.gradle`의 버전·공통 플러그인 선언 사용. Version Catalog 및 별도 convention plugin 미발견 |

## 적용 문서와 근거

| 문서·리소스 | 확인 결과 |
|---|---|
| 루트 및 하위 `AGENTS.md` | 루트의 승인·문서·생성 규칙, `now-cm`의 공통 라이브러리 범위, `now-inter`의 서비스 간 계약 규칙을 확인했다. |
| `aiworks/agents/evaluation/{README,00-evaluation-common,01-project-discovery}.md` | 전체 구조 조사와 진행 상태의 기준. 이전 회차 [Stage 01](../2026-12-02/01-project-discovery.md)의 발견 ID를 재사용하고 변경된 근거를 다시 확인했다. |
| `docs/manual/{architecture,module-structure,persistence-jpa-guide}.md` | 서비스·저장소 계약, JPA 어댑터, GraphQL 진입점과 서버 조립 규칙. 모듈 목록과 실구성 차이는 F-01-002에 기록했다. |
| `GLOSSARY-MAP.md`, `docs/specs/now-*/GLOSSARY.md`, `now-cms/GLOSSARY.md` | 도메인별 용어집 7종과 CMS 상태·경계 계약을 확인했다. CT는 DBML, 공통 기반과 관리 서버는 아키텍처 및 빌드 설정을 참조한다. |
| `docs/db/dbml/`, `docs/adr/` | DBML 9종(am, cms, corp, ct, flm, hr, login, share, sync). ADR은 HR의 조직·사용자 규칙과 Login의 인증·이벤트 경계를 다룬다. |
| `docs/manual/{multi-tenant,webui-architecture,source-generation-workflow}.md` | 단일 스키마 기본값과 테넌트별 전환, 화면 템플릿·스크립트 위치, DBML 기반 단일 엔티티 생성 절차를 확인했다. |
| `docs/manual/gradle.md`, `.agents/skills/hyper-waterfall/references/git-worktree.md` | 모듈별 빌드·테스트 명령 및 기본 체크아웃과 작업 브랜치의 역할을 확인했다. 운영 배포 절차의 실증 자료는 F-01-003에 기록했다. |
| `aiworks/agents/{domain,issue-tracker,issue-template,triage-labels}.md`, `aiworks/manual/document-policy.md` | 도메인 용어, 이슈 기록·분류, 문서 언어·보관 기준의 위치를 확인했다. |

## 논리적 도메인과 배포 단위

| 그룹 | 명시적 모듈 수 | 주요 책임 |
|---|---:|---|
| `now-am` | 11 | 역할·권한 및 접근 제어 |
| `now-cms` | 11 | 콘텐츠 관리·게시 |
| `now-corp` | 13 | 회사 정보 |
| `now-ct` | 13 | 회사별 클라이언트 |
| `now-hr` | 11 | 사용자·조직 그룹 |
| `now-login` | 13 | 로그인·인증 흐름 |
| `now-share` | 11 | 공유 정보·서비스 |
| `now-cm` | 32 | 공통 라이브러리·생성기·화면 리소스 |
| `now-inter` | 6 | 도메인 간 계약과 공통 구현 |
| `now-mvc-server` | 1 | 관리 서버 조립 |

실행 진입점은 `:now-mvc-server:now-admin-mvc-server`의 `com.nowone.NowAdminMvcServerApplication`이다. 이 모듈의 `build.gradle`은 Boot 플러그인과 `bootJar`를 구성하며 58개 내부 프로젝트에 직접 의존한다. 빌드 구성에서 식별한 실행 산출물은 관리 서버 JAR 하나다. 운영 인스턴스 수와 실제 배포 경로는 미확인이다.

## 전체 Gradle 프로젝트

실제 경로는 저장소 루트 기준이다. 근거 열의 파일은 해당 모듈의 `src/main` 아래 대표 소스·리소스 또는 빌드 선언이다. 업무 도메인의 WebMVC 모듈 7개와 `:now-inter:web-common`에는 Git이 추적하는 `src/main` 파일이 없어 빌드 선언으로 책임을 한정했다. 생성기 아래 샘플과 템플릿은 빌드 대상 집계에서 제외했다.

| Gradle 경로 | 실제 경로 | 유형 및 책임 | 그룹 | 확인 파일 |
|---|---|---|---|---|
| `:` | `.` | 빌드 루트 / 공통 플러그인·버전 | 전체 | `build.gradle` |
| `:now-am` | `now-am` | 구조적 상위 / 하위 프로젝트 그룹 | now-am | `settings.gradle` |
| `:now-cm` | `now-cm` | 구조적 상위 / 하위 프로젝트 그룹 | now-cm | `settings.gradle` |
| `:now-cms` | `now-cms` | 구조적 상위 / 하위 프로젝트 그룹 | now-cms | `settings.gradle` |
| `:now-corp` | `now-corp` | 구조적 상위 / 하위 프로젝트 그룹 | now-corp | `settings.gradle` |
| `:now-ct` | `now-ct` | 구조적 상위 / 하위 프로젝트 그룹 | now-ct | `settings.gradle` |
| `:now-hr` | `now-hr` | 구조적 상위 / 하위 프로젝트 그룹 | now-hr | `settings.gradle` |
| `:now-inter` | `now-inter` | 구조적 상위 / 하위 프로젝트 그룹 | now-inter | `settings.gradle` |
| `:now-login` | `now-login` | 구조적 상위 / 하위 프로젝트 그룹 | now-login | `settings.gradle` |
| `:now-mvc-server` | `now-mvc-server` | 구조적 상위 / 하위 프로젝트 그룹 | now-mvc-server | `settings.gradle` |
| `:now-share` | `now-share` | 구조적 상위 / 하위 프로젝트 그룹 | now-share | `settings.gradle` |
| `:now-am:now-am-cmm` | `now-am/now-am-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | now-am | `AmConst.java` |
| `:now-am:now-am-graphql-service` | `now-am/now-am-graphql-service` | 도메인 계약 / GraphQL 서비스 | now-am | `AmEntityHashGqlService.java` |
| `:now-am:now-am-graphql-service-default` | `now-am/now-am-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | now-am | `DefaultAmEntityHashGqlService.java` |
| `:now-am:now-am-graphql-service-default-controller` | `now-am/now-am-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | now-am | `AmEntityHashMutationGqlController.java` |
| `:now-am:now-am-inter` | `now-am/now-am-inter` | 도메인 계약 / 타 도메인 공개 서비스 | now-am | `AmModelInterService.java` |
| `:now-am:now-am-inter-default` | `now-am/now-am-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | now-am | `DefaultAmAccessChecker.java` |
| `:now-am:now-am-persistence` | `now-am/now-am-persistence` | 도메인 계약 / 저장소 인터페이스 | now-am | `AmEntityHashRepository.java` |
| `:now-am:now-am-persistence-jpa` | `now-am/now-am-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | now-am | `AmEntityHashJPAdapterRepository.java` |
| `:now-am:now-am-service` | `now-am/now-am-service` | 도메인 계약 / 업무 서비스 | now-am | `AmCacheInvalidationService.java` |
| `:now-am:now-am-service-default` | `now-am/now-am-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | now-am | `AmEntityHashEventListener.java` |
| `:now-am:now-am-webmvc` | `now-am/now-am-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | now-am | `build.gradle` |
| `:now-cm:now-cm-action` | `now-cm/now-cm-action` | 공통 기반 / 공통 액션 계약 | now-cm | `CmAction.java` |
| `:now-cm:now-cm-cache` | `now-cm/now-cm-cache` | 공통 기반 / 캐시 추상화 | now-cm | `CmCache.java` |
| `:now-cm:now-cm-client` | `now-cm/now-cm-client` | 공통 기반 / 클라이언트 API 관리 | now-cm | `AbstractClientApiManager.java` |
| `:now-cm:now-cm-cmm` | `now-cm/now-cm-cmm` | 공통 유틸리티 / 공통 타입·유틸리티 | now-cm | `AuditLogEvent.java` |
| `:now-cm:now-cm-crypto` | `now-cm/now-cm-crypto` | 공통 기반 / 암호화 계약 | now-cm | `CryptoEnum.java` |
| `:now-cm:now-cm-crypto-bc` | `now-cm/now-cm-crypto-bc` | 공통 기반 / Bouncy Castle 암호화 구현 | now-cm | `BouncyCastleCryptoService.java` |
| `:now-cm:now-cm-crypto-jasypt` | `now-cm/now-cm-crypto-jasypt` | 공통 기반 / Jasypt 문자열 암호화 | now-cm | `JasyptStringEncryptor.java` |
| `:now-cm:now-cm-data` | `now-cm/now-cm-data` | 공통 기반 / 공통 데이터 모델·메타데이터 | now-cm | `EntityInfo.java` |
| `:now-cm:now-cm-data-jpa` | `now-cm/now-cm-data-jpa` | 공통 기반 / JPA 변환 및 어댑터 기반 | now-cm | `BooleanToStringConverter.java` |
| `:now-cm:now-cm-event` | `now-cm/now-cm-event` | 공통 기반 / 이벤트 발행·이력 계약 | now-cm | `EventHistoryService.java` |
| `:now-cm:now-cm-event-spring` | `now-cm/now-cm-event-spring` | 공통 기반 / Spring 이벤트 발행 구현 | now-cm | `SpringEventPublisher.java` |
| `:now-cm:now-cm-gen` | `now-cm/now-cm-gen` | 소스 생성기 / DBML 기반 초기 소스 생성 | now-cm | `FieldInfoJson.java` |
| `:now-cm:now-cm-graphql` | `now-cm/now-cm-graphql` | 공통 기반 / GraphQL 공통 타입·스키마 | now-cm | `GqlConst.java` |
| `:now-cm:now-cm-graphql-controller` | `now-cm/now-cm-graphql-controller` | 공통 기반 / GraphQL 공통 컨트롤러 | now-cm | `AbstractBaseMutationGqlController.java` |
| `:now-cm:now-cm-graphql-service` | `now-cm/now-cm-graphql-service` | 공통 기반 / GraphQL 공통 서비스 계약 | now-cm | `GqlService.java` |
| `:now-cm:now-cm-http-service` | `now-cm/now-cm-http-service` | 공통 기반 / HTTP 서비스 계약 | now-cm | `HttpLoggedInfoService.java` |
| `:now-cm:now-cm-multi-tenant` | `now-cm/now-cm-multi-tenant` | 공통 기반 / 테넌트 식별 및 스키마 연결 | now-cm | `SchemaCurrentTenantIdentifierResolver.java` |
| `:now-cm:now-cm-passwd` | `now-cm/now-cm-passwd` | 인증 및 인가 / 비밀번호 인코더 계약 | now-cm | `IPasswordEncoder.java` |
| `:now-cm:now-cm-repository` | `now-cm/now-cm-repository` | 공통 기반 / 저장소 공통 계약 | now-cm | `CmRepository.java` |
| `:now-cm:now-cm-restclient-service` | `now-cm/now-cm-restclient-service` | REST 및 외부 연동 / RestClient 호출 기반 | now-cm | `AbstractCmRestClient.java` |
| `:now-cm:now-cm-security-cert-bc` | `now-cm/now-cm-security-cert-bc` | 인증 및 인가 / 인증서 생성·처리 | now-cm | `BcSelfSignedCertificateService.java` |
| `:now-cm:now-cm-service` | `now-cm/now-cm-service` | 공통 기반 / 서비스·접근 검사 기반 | now-cm | `CmAccessChecker.java` |
| `:now-cm:now-cm-sns` | `now-cm/now-cm-sns` | REST 및 외부 연동 / 외부 소셜 인증 | now-cm | `OauthSnsAuthService.java` |
| `:now-cm:now-cm-token` | `now-cm/now-cm-token` | 공통 기반 / 토큰 모델·서비스 계약 | now-cm | `TokenResType.java` |
| `:now-cm:now-cm-token-jwt` | `now-cm/now-cm-token-jwt` | 인증 및 인가 / JWT·서명 키 처리 | now-cm | `JwkGenerator.java` |
| `:now-cm:now-cm-validator` | `now-cm/now-cm-validator` | 공통 유틸리티 / 공통 검증기 | now-cm | `CmValidator.java` |
| `:now-cm:now-cm-web` | `now-cm/now-cm-web` | 공통 기반 / 웹 요청·응답 추상화 | now-cm | `CmWebExchange.java` |
| `:now-cm:now-cm-web-http-client` | `now-cm/now-cm-web-http-client` | 공통 기반 / HTTP 클라이언트 요청·응답 | now-cm | `ClientRequest.java` |
| `:now-cm:now-cm-webmvc` | `now-cm/now-cm-webmvc` | 공통 기반 / MVC 공통 컨트롤러 | now-cm | `AbstractCmErrorController.java` |
| `:now-cm:now-cm-webmvc-boot` | `now-cm/now-cm-webmvc-boot` | 공통 기반 / Spring MVC 부트 설정 | now-cm | `AbstractCacheConfig.java` |
| `:now-cm:now-cm-webmvc-upload` | `now-cm/now-cm-webmvc-upload` | 공통 기반 / 파일 업로드·다운로드 | now-cm | `FileDownInfo.java` |
| `:now-cm:now-cm-webui` | `now-cm/now-cm-webui` | WebUI / 공통 Thymeleaf·JavaScript 리소스 | now-cm | `test.js` |
| `:now-cms:now-cms-cmm` | `now-cms/now-cms-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | now-cms | `CmsConst.java` |
| `:now-cms:now-cms-graphql-service` | `now-cms/now-cms-graphql-service` | 도메인 계약 / GraphQL 서비스 | now-cms | `CmsBoardGqlService.java` |
| `:now-cms:now-cms-graphql-service-default` | `now-cms/now-cms-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | now-cms | `DefaultCmsBoardGqlService.java` |
| `:now-cms:now-cms-graphql-service-default-controller` | `now-cms/now-cms-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | now-cms | `CmsBoardMutationGqlController.java` |
| `:now-cms:now-cms-inter` | `now-cms/now-cms-inter` | 도메인 계약 / 타 도메인 공개 서비스 | now-cms | `CmsContentInterService.java` |
| `:now-cms:now-cms-inter-default` | `now-cms/now-cms-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | now-cms | `DefaultCmsContentInterService.java` |
| `:now-cms:now-cms-persistence` | `now-cms/now-cms-persistence` | 도메인 계약 / 저장소 인터페이스 | now-cms | `CmsBoardRepository.java` |
| `:now-cms:now-cms-persistence-jpa` | `now-cms/now-cms-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | now-cms | `CmsBoardJPAdapterRepository.java` |
| `:now-cms:now-cms-service` | `now-cms/now-cms-service` | 도메인 계약 / 업무 서비스 | now-cms | `CmsBoardService.java` |
| `:now-cms:now-cms-service-default` | `now-cms/now-cms-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | now-cms | `CmsBoardEventListener.java` |
| `:now-cms:now-cms-webmvc` | `now-cms/now-cms-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | now-cms | `build.gradle` |
| `:now-corp:now-corp-cmm` | `now-corp/now-corp-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | now-corp | `CorpConst.java` |
| `:now-corp:now-corp-graphql-service` | `now-corp/now-corp-graphql-service` | 도메인 계약 / GraphQL 서비스 | now-corp | `CorpCompanyGqlService.java` |
| `:now-corp:now-corp-graphql-service-default` | `now-corp/now-corp-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | now-corp | `DefaultCorpCompanyGqlService.java` |
| `:now-corp:now-corp-graphql-service-default-controller` | `now-corp/now-corp-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | now-corp | `CorpCompanyMutationGqlController.java` |
| `:now-corp:now-corp-inter` | `now-corp/now-corp-inter` | 도메인 계약 / 타 도메인 공개 서비스 | now-corp | `CorpModelInterService.java` |
| `:now-corp:now-corp-inter-default` | `now-corp/now-corp-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | now-corp | `DefaultCorpModelInterService.java` |
| `:now-corp:now-corp-persistence` | `now-corp/now-corp-persistence` | 도메인 계약 / 저장소 인터페이스 | now-corp | `CorpCompanyRepository.java` |
| `:now-corp:now-corp-persistence-jpa` | `now-corp/now-corp-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | now-corp | `CorpCompanyJPAdapterRepository.java` |
| `:now-corp:now-corp-persistence-jpa-entity` | `now-corp/now-corp-persistence-jpa-entity` | Persistence 구현 / 기본 엔티티 매핑 | now-corp | `CorpCompanyEntity.java` |
| `:now-corp:now-corp-persistence-jpa-entity-schema` | `now-corp/now-corp-persistence-jpa-entity-schema` | Persistence 구현 / 스키마별 엔티티 매핑 | now-corp | `CorpCompanyEntity.java` |
| `:now-corp:now-corp-service` | `now-corp/now-corp-service` | 도메인 계약 / 업무 서비스 | now-corp | `CorpCompanyService.java` |
| `:now-corp:now-corp-service-default` | `now-corp/now-corp-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | now-corp | `DefaultCorpCompanyService.java` |
| `:now-corp:now-corp-webmvc` | `now-corp/now-corp-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | now-corp | `build.gradle` |
| `:now-ct:now-ct-cmm` | `now-ct/now-ct-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | now-ct | `CtConst.java` |
| `:now-ct:now-ct-graphql-service` | `now-ct/now-ct-graphql-service` | 도메인 계약 / GraphQL 서비스 | now-ct | `CtClientGqlService.java` |
| `:now-ct:now-ct-graphql-service-default` | `now-ct/now-ct-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | now-ct | `DefaultCtClientGqlService.java` |
| `:now-ct:now-ct-graphql-service-default-controller` | `now-ct/now-ct-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | now-ct | `CtClientMutationGqlController.java` |
| `:now-ct:now-ct-inter` | `now-ct/now-ct-inter` | 도메인 계약 / 타 도메인 공개 서비스 | now-ct | `CtInterService.java` |
| `:now-ct:now-ct-inter-default` | `now-ct/now-ct-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | now-ct | `DefaultCtInterService.java` |
| `:now-ct:now-ct-persistence` | `now-ct/now-ct-persistence` | 도메인 계약 / 저장소 인터페이스 | now-ct | `CtClientRepository.java` |
| `:now-ct:now-ct-persistence-jpa` | `now-ct/now-ct-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | now-ct | `CtClientJPAdapterRepository.java` |
| `:now-ct:now-ct-persistence-jpa-entity` | `now-ct/now-ct-persistence-jpa-entity` | Persistence 구현 / 기본 엔티티 매핑 | now-ct | `CtClientEntity.java` |
| `:now-ct:now-ct-persistence-jpa-entity-schema` | `now-ct/now-ct-persistence-jpa-entity-schema` | Persistence 구현 / 스키마별 엔티티 매핑 | now-ct | `CtClientEntity.java` |
| `:now-ct:now-ct-service` | `now-ct/now-ct-service` | 도메인 계약 / 업무 서비스 | now-ct | `CtClientService.java` |
| `:now-ct:now-ct-service-default` | `now-ct/now-ct-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | now-ct | `CtClientEventListener.java` |
| `:now-ct:now-ct-webmvc` | `now-ct/now-ct-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | now-ct | `build.gradle` |
| `:now-hr:now-hr-cmm` | `now-hr/now-hr-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | now-hr | `GroupType.java` |
| `:now-hr:now-hr-graphql-service` | `now-hr/now-hr-graphql-service` | 도메인 계약 / GraphQL 서비스 | now-hr | `HrGroupGqlService.java` |
| `:now-hr:now-hr-graphql-service-default` | `now-hr/now-hr-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | now-hr | `DefaultHrGroupGqlService.java` |
| `:now-hr:now-hr-graphql-service-default-controller` | `now-hr/now-hr-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | now-hr | `HrGroupMetaMutationGqlController.java` |
| `:now-hr:now-hr-inter` | `now-hr/now-hr-inter` | 도메인 계약 / 타 도메인 공개 서비스 | now-hr | `HrGroupInterService.java` |
| `:now-hr:now-hr-inter-default` | `now-hr/now-hr-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | now-hr | `DefaultHrGroupInterService.java` |
| `:now-hr:now-hr-persistence` | `now-hr/now-hr-persistence` | 도메인 계약 / 저장소 인터페이스 | now-hr | `HrGroupMetaRepository.java` |
| `:now-hr:now-hr-persistence-jpa` | `now-hr/now-hr-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | now-hr | `HrGroupJPAdapterRepository.java` |
| `:now-hr:now-hr-service` | `now-hr/now-hr-service` | 도메인 계약 / 업무 서비스 | now-hr | `HrGroupMetaService.java` |
| `:now-hr:now-hr-service-default` | `now-hr/now-hr-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | now-hr | `HrGroupEventListener.java` |
| `:now-hr:now-hr-webmvc` | `now-hr/now-hr-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | now-hr | `build.gradle` |
| `:now-inter:common` | `now-inter/common` | 공통 계약 / 로그인·사용자·공유 서비스 | now-inter | `AbstractLocalSolidCache.java` |
| `:now-inter:common-impl` | `now-inter/common-impl` | 공통 구현 / 계약 기본 구현 | now-inter | `DefaultPasswordGenCmAction.java` |
| `:now-inter:security-impl` | `now-inter/security-impl` | 인증·인가 / Spring Security 구성 | now-inter | `AbstractSecurityConfig.java` |
| `:now-inter:web-admin-impl` | `now-inter/web-admin-impl` | 관리 화면 / 공통 HTTP 액션 컨트롤러 | now-inter | `AbstractAdminHttpActionController.java` |
| `:now-inter:web-common` | `now-inter/web-common` | 웹 계약 / 공통 계약 및 데이터 모듈 노출 | now-inter | `build.gradle` |
| `:now-inter:web-common-impl` | `now-inter/web-common-impl` | 웹 구현 / 공통 MVC 컨트롤러·필터 | now-inter | `AbstractAjaxGqlController.java` |
| `:now-login:now-login-cmm` | `now-login/now-login-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | now-login | `LoginConst.java` |
| `:now-login:now-login-graphql-service` | `now-login/now-login-graphql-service` | 도메인 계약 / GraphQL 서비스 | now-login | `LoginAlkGqlService.java` |
| `:now-login:now-login-graphql-service-default` | `now-login/now-login-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | now-login | `DefaultLoginAlkGqlService.java` |
| `:now-login:now-login-graphql-service-default-controller` | `now-login/now-login-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | now-login | `LoginAlkMutationGqlController.java` |
| `:now-login:now-login-inter` | `now-login/now-login-inter` | 도메인 계약 / 타 도메인 공개 서비스 | now-login | `LoginConfigInterService.java` |
| `:now-login:now-login-inter-default` | `now-login/now-login-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | now-login | `DefaultLoginConfigInterService.java` |
| `:now-login:now-login-persistence` | `now-login/now-login-persistence` | 도메인 계약 / 저장소 인터페이스 | now-login | `LoginAlkRepository.java` |
| `:now-login:now-login-persistence-jpa` | `now-login/now-login-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | now-login | `LoginAlkJPAdapterRepository.java` |
| `:now-login:now-login-persistence-jpa-entity` | `now-login/now-login-persistence-jpa-entity` | Persistence 구현 / 기본 엔티티 매핑 | now-login | `LoginAlkEntity.java` |
| `:now-login:now-login-persistence-jpa-entity-schema` | `now-login/now-login-persistence-jpa-entity-schema` | Persistence 구현 / 스키마별 엔티티 매핑 | now-login | `LoginAlkEntity.java` |
| `:now-login:now-login-service` | `now-login/now-login-service` | 도메인 계약 / 업무 서비스 | now-login | `LoginAlkService.java` |
| `:now-login:now-login-service-default` | `now-login/now-login-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | now-login | `DefaultLoginAlkService.java` |
| `:now-login:now-login-webmvc` | `now-login/now-login-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | now-login | `build.gradle` |
| `:now-mvc-server:now-admin-mvc-server` | `now-mvc-server/now-admin-mvc-server` | 실행 서버 / 관리 도메인 조립 및 기동 | now-mvc-server | `NowAdminMvcServerApplication.java` |
| `:now-share:now-share-cmm` | `now-share/now-share-cmm` | 도메인 계약 / DTO·ID·입출력 타입 | now-share | `ShareConst.java` |
| `:now-share:now-share-graphql-service` | `now-share/now-share-graphql-service` | 도메인 계약 / GraphQL 서비스 | now-share | `ShareAuthCodeGqlService.java` |
| `:now-share:now-share-graphql-service-default` | `now-share/now-share-graphql-service-default` | 도메인 업무 구현 / GraphQL 요청 위임 | now-share | `DefaultShareAuthCodeGqlService.java` |
| `:now-share:now-share-graphql-service-default-controller` | `now-share/now-share-graphql-service-default-controller` | API 진입점 / GraphQL 컨트롤러 | now-share | `ShareAuthCodeMutationGqlController.java` |
| `:now-share:now-share-inter` | `now-share/now-share-inter` | 도메인 계약 / 타 도메인 공개 서비스 | now-share | `ShareAuthCodeInterService.java` |
| `:now-share:now-share-inter-default` | `now-share/now-share-inter-default` | 도메인 업무 구현 / 공개 서비스 구현 | now-share | `AbstractShareEventHistoryInterService.java` |
| `:now-share:now-share-persistence` | `now-share/now-share-persistence` | 도메인 계약 / 저장소 인터페이스 | now-share | `ShareAuthCodeRepository.java` |
| `:now-share:now-share-persistence-jpa` | `now-share/now-share-persistence-jpa` | Persistence 구현 / JPA 저장소·어댑터 | now-share | `ShareAuthCodeJPAdapterRepository.java` |
| `:now-share:now-share-service` | `now-share/now-share-service` | 도메인 계약 / 업무 서비스 | now-share | `ShareAuthCodeService.java` |
| `:now-share:now-share-service-default` | `now-share/now-share-service-default` | 도메인 업무 구현 / 서비스 기본 구현 | now-share | `ShareConfigEventListener.java` |
| `:now-share:now-share-webmvc` | `now-share/now-share-webmvc` | WebMVC 조립 / 웹·서비스 의존성 선언 | now-share | `build.gradle` |

## 프로젝트 의존성

122개 명시적 모듈의 빌드 파일에서 주석을 제외한 내부 `project(...)` 선언을 추출했다. 구성 종류와 무관하게 같은 방향의 중복 선언을 합친 결과 356쌍이다. 소비 프로젝트는 같은 표의 직접 의존을 역방향으로 집계했다. 테스트·컴파일 전용 선언도 포함하므로 런타임 클래스패스는 별도 검증이 필요하다.

| 프로젝트 | 직접 의존 프로젝트 | 직접 소비 프로젝트 |
|---|---|---|
| `:` | — | — |
| `:now-am` | — | — |
| `:now-cm` | — | — |
| `:now-cms` | — | — |
| `:now-corp` | — | — |
| `:now-ct` | — | — |
| `:now-hr` | — | — |
| `:now-inter` | — | — |
| `:now-login` | — | — |
| `:now-mvc-server` | — | — |
| `:now-share` | — | — |
| `:now-am:now-am-cmm` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-event` | `:now-am:now-am-inter`, `:now-am:now-am-persistence`, `:now-am:now-am-service`, `:now-inter:common` |
| `:now-am:now-am-graphql-service` | `:now-am:now-am-service`, `:now-cm:now-cm-graphql-service` | `:now-am:now-am-graphql-service-default`, `:now-am:now-am-graphql-service-default-controller` |
| `:now-am:now-am-graphql-service-default` | `:now-am:now-am-graphql-service`, `:now-share:now-share-inter` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-am:now-am-graphql-service-default-controller` | `:now-am:now-am-graphql-service`, `:now-cm:now-cm-graphql-controller` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-am:now-am-inter` | `:now-am:now-am-cmm` | `:now-am:now-am-inter-default`, `:now-inter:common-impl`, `:now-inter:web-admin-impl`, `:now-inter:web-common-impl` |
| `:now-am:now-am-inter-default` | `:now-am:now-am-inter`, `:now-am:now-am-service`, `:now-cm:now-cm-cache` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-am:now-am-persistence` | `:now-am:now-am-cmm`, `:now-cm:now-cm-repository` | `:now-am:now-am-persistence-jpa`, `:now-am:now-am-service-default` |
| `:now-am:now-am-persistence-jpa` | `:now-am:now-am-persistence`, `:now-cm:now-cm-data-jpa`, `:now-hr:now-hr-persistence-jpa` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-am:now-am-service` | `:now-am:now-am-cmm`, `:now-cm:now-cm-service` | `:now-am:now-am-graphql-service`, `:now-am:now-am-inter-default`, `:now-am:now-am-service-default`, `:now-am:now-am-webmvc` |
| `:now-am:now-am-service-default` | `:now-am:now-am-persistence`, `:now-am:now-am-service`, `:now-cm:now-cm-cache`, `:now-cm:now-cm-event`, `:now-hr:now-hr-inter`, `:now-share:now-share-inter` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-am:now-am-webmvc` | `:now-am:now-am-service`, `:now-cm:now-cm-data`, `:now-cm:now-cm-webmvc` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-action` | `:now-cm:now-cm-cmm` | `:now-cm:now-cm-http-service`, `:now-cm:now-cm-webmvc-upload`, `:now-inter:common`, `:now-login:now-login-graphql-service-default` |
| `:now-cm:now-cm-cache` | — | `:now-am:now-am-inter-default`, `:now-am:now-am-service-default`, `:now-cm:now-cm-webmvc-boot`, `:now-corp:now-corp-inter-default`, `:now-corp:now-corp-service-default`, `:now-ct:now-ct-inter-default`, `:now-ct:now-ct-service-default`, `:now-hr:now-hr-inter-default`, `:now-hr:now-hr-service-default`, `:now-inter:common`, `:now-inter:common-impl`, `:now-login:now-login-inter-default`, `:now-share:now-share-inter-default`, `:now-share:now-share-service-default` |
| `:now-cm:now-cm-client` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-crypto-bc`, `:now-cm:now-cm-token-jwt`, `:now-cm:now-cm-web-http-client` | — |
| `:now-cm:now-cm-cmm` | — | `:now-am:now-am-cmm`, `:now-cm:now-cm-action`, `:now-cm:now-cm-client`, `:now-cm:now-cm-crypto`, `:now-cm:now-cm-crypto-bc`, `:now-cm:now-cm-crypto-jasypt`, `:now-cm:now-cm-data`, `:now-cm:now-cm-gen`, `:now-cm:now-cm-graphql`, `:now-cm:now-cm-graphql-controller`, `:now-cm:now-cm-graphql-service`, `:now-cm:now-cm-http-service`, `:now-cm:now-cm-multi-tenant`, `:now-cm:now-cm-passwd`, `:now-cm:now-cm-security-cert-bc`, `:now-cm:now-cm-sns`, `:now-cm:now-cm-token-jwt`, `:now-cm:now-cm-validator`, `:now-cm:now-cm-webmvc-upload`, `:now-cms:now-cms-cmm`, `:now-cms:now-cms-inter`, `:now-corp:now-corp-cmm`, `:now-ct:now-ct-cmm`, `:now-hr:now-hr-cmm`, `:now-inter:common`, `:now-login:now-login-cmm`, `:now-share:now-share-cmm`, `:now-share:now-share-inter` |
| `:now-cm:now-cm-crypto` | `:now-cm:now-cm-cmm` | `:now-cm:now-cm-crypto-bc`, `:now-cm:now-cm-crypto-jasypt`, `:now-cm:now-cm-graphql`, `:now-cm:now-cm-passwd`, `:now-cm:now-cm-security-cert-bc`, `:now-cm:now-cm-token-jwt`, `:now-cm:now-cm-web`, `:now-corp:now-corp-service-default`, `:now-ct:now-ct-service-default`, `:now-hr:now-hr-inter-default`, `:now-hr:now-hr-persistence-jpa`, `:now-inter:common`, `:now-inter:security-impl`, `:now-login:now-login-graphql-service-default`, `:now-share:now-share-service-default` |
| `:now-cm:now-cm-crypto-bc` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-crypto`, `:now-cm:now-cm-web-http-client` | `:now-cm:now-cm-client`, `:now-cm:now-cm-crypto-jasypt`, `:now-cm:now-cm-token-jwt`, `:now-cm:now-cm-web`, `:now-cm:now-cm-webmvc`, `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-crypto-jasypt` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-crypto`, `:now-cm:now-cm-crypto-bc` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-data` | `:now-cm:now-cm-cmm` | `:now-am:now-am-webmvc`, `:now-cm:now-cm-data-jpa`, `:now-cm:now-cm-gen`, `:now-cm:now-cm-graphql-controller`, `:now-cm:now-cm-graphql-service`, `:now-cm:now-cm-repository`, `:now-cm:now-cm-restclient-service`, `:now-cm:now-cm-service`, `:now-cms:now-cms-inter`, `:now-cms:now-cms-webmvc`, `:now-corp:now-corp-webmvc`, `:now-ct:now-ct-webmvc`, `:now-hr:now-hr-webmvc`, `:now-inter:common`, `:now-inter:web-common`, `:now-login:now-login-webmvc`, `:now-share:now-share-webmvc` |
| `:now-cm:now-cm-data-jpa` | `:now-cm:now-cm-data`, `:now-cm:now-cm-repository` | `:now-am:now-am-persistence-jpa`, `:now-cms:now-cms-persistence-jpa`, `:now-corp:now-corp-persistence-jpa`, `:now-corp:now-corp-persistence-jpa-entity`, `:now-corp:now-corp-persistence-jpa-entity-schema`, `:now-ct:now-ct-persistence-jpa`, `:now-ct:now-ct-persistence-jpa-entity`, `:now-ct:now-ct-persistence-jpa-entity-schema`, `:now-hr:now-hr-persistence-jpa`, `:now-login:now-login-persistence-jpa`, `:now-login:now-login-persistence-jpa-entity`, `:now-login:now-login-persistence-jpa-entity-schema`, `:now-share:now-share-persistence-jpa` |
| `:now-cm:now-cm-event` | — | `:now-am:now-am-cmm`, `:now-am:now-am-service-default`, `:now-cm:now-cm-event-spring`, `:now-cm:now-cm-http-service`, `:now-cms:now-cms-cmm`, `:now-cms:now-cms-inter`, `:now-cms:now-cms-service-default`, `:now-corp:now-corp-cmm`, `:now-corp:now-corp-service-default`, `:now-ct:now-ct-cmm`, `:now-ct:now-ct-service-default`, `:now-hr:now-hr-cmm`, `:now-login:now-login-cmm`, `:now-share:now-share-cmm`, `:now-share:now-share-inter` |
| `:now-cm:now-cm-event-spring` | `:now-cm:now-cm-event` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-gen` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-data` | — |
| `:now-cm:now-cm-graphql` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-crypto` | `:now-cm:now-cm-graphql-controller`, `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-graphql-controller` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-data`, `:now-cm:now-cm-graphql`, `:now-cm:now-cm-graphql-service` | `:now-am:now-am-graphql-service-default-controller`, `:now-cms:now-cms-graphql-service-default-controller`, `:now-corp:now-corp-graphql-service-default-controller`, `:now-ct:now-ct-graphql-service-default-controller`, `:now-hr:now-hr-graphql-service-default-controller`, `:now-login:now-login-graphql-service-default-controller`, `:now-mvc-server:now-admin-mvc-server`, `:now-share:now-share-graphql-service-default-controller` |
| `:now-cm:now-cm-graphql-service` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-data`, `:now-cm:now-cm-service` | `:now-am:now-am-graphql-service`, `:now-cm:now-cm-graphql-controller`, `:now-cms:now-cms-graphql-service`, `:now-corp:now-corp-graphql-service`, `:now-ct:now-ct-graphql-service`, `:now-hr:now-hr-graphql-service`, `:now-login:now-login-graphql-service`, `:now-mvc-server:now-admin-mvc-server`, `:now-share:now-share-graphql-service` |
| `:now-cm:now-cm-http-service` | `:now-cm:now-cm-action`, `:now-cm:now-cm-cmm`, `:now-cm:now-cm-event` | `:now-cm:now-cm-webmvc` |
| `:now-cm:now-cm-multi-tenant` | `:now-cm:now-cm-cmm` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-passwd` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-crypto` | `:now-inter:common-impl`, `:now-inter:security-impl`, `:now-login:now-login-service-default` |
| `:now-cm:now-cm-repository` | `:now-cm:now-cm-data` | `:now-am:now-am-persistence`, `:now-cm:now-cm-data-jpa`, `:now-cm:now-cm-restclient-service`, `:now-cm:now-cm-service`, `:now-cms:now-cms-persistence`, `:now-corp:now-corp-persistence`, `:now-ct:now-ct-persistence`, `:now-hr:now-hr-persistence`, `:now-login:now-login-persistence`, `:now-share:now-share-persistence` |
| `:now-cm:now-cm-restclient-service` | `:now-cm:now-cm-data`, `:now-cm:now-cm-repository`, `:now-cm:now-cm-service` | — |
| `:now-cm:now-cm-security-cert-bc` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-crypto` | — |
| `:now-cm:now-cm-service` | `:now-cm:now-cm-data`, `:now-cm:now-cm-repository` | `:now-am:now-am-service`, `:now-cm:now-cm-graphql-service`, `:now-cm:now-cm-restclient-service`, `:now-cm:now-cm-webmvc`, `:now-cms:now-cms-service`, `:now-corp:now-corp-service`, `:now-ct:now-ct-service`, `:now-hr:now-hr-service`, `:now-inter:common-impl`, `:now-inter:security-impl`, `:now-inter:web-admin-impl`, `:now-inter:web-common-impl`, `:now-login:now-login-service`, `:now-share:now-share-service` |
| `:now-cm:now-cm-sns` | `:now-cm:now-cm-cmm` | `:now-inter:common-impl`, `:now-inter:web-common-impl`, `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-token` | — | `:now-cm:now-cm-token-jwt` |
| `:now-cm:now-cm-token-jwt` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-crypto`, `:now-cm:now-cm-crypto-bc`, `:now-cm:now-cm-token` | `:now-cm:now-cm-client` |
| `:now-cm:now-cm-validator` | `:now-cm:now-cm-cmm` | `:now-hr:now-hr-service-default`, `:now-inter:common`, `:now-inter:common-impl` |
| `:now-cm:now-cm-web` | `:now-cm:now-cm-crypto`, `:now-cm:now-cm-crypto-bc` | `:now-cm:now-cm-webmvc` |
| `:now-cm:now-cm-web-http-client` | — | `:now-cm:now-cm-client`, `:now-cm:now-cm-crypto-bc` |
| `:now-cm:now-cm-webmvc` | `:now-cm:now-cm-crypto-bc`, `:now-cm:now-cm-http-service`, `:now-cm:now-cm-service`, `:now-cm:now-cm-web` | `:now-am:now-am-webmvc`, `:now-cm:now-cm-webmvc-boot`, `:now-cms:now-cms-webmvc`, `:now-corp:now-corp-webmvc`, `:now-ct:now-ct-webmvc`, `:now-hr:now-hr-webmvc`, `:now-inter:security-impl`, `:now-inter:web-admin-impl`, `:now-inter:web-common-impl`, `:now-login:now-login-webmvc`, `:now-mvc-server:now-admin-mvc-server`, `:now-share:now-share-webmvc` |
| `:now-cm:now-cm-webmvc-boot` | `:now-cm:now-cm-cache`, `:now-cm:now-cm-webmvc` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-webmvc-upload` | `:now-cm:now-cm-action`, `:now-cm:now-cm-cmm` | `:now-inter:web-common-impl`, `:now-mvc-server:now-admin-mvc-server` |
| `:now-cm:now-cm-webui` | — | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cms:now-cms-cmm` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-event` | `:now-cms:now-cms-inter`, `:now-cms:now-cms-persistence`, `:now-cms:now-cms-service` |
| `:now-cms:now-cms-graphql-service` | `:now-cm:now-cm-graphql-service`, `:now-cms:now-cms-service` | `:now-cms:now-cms-graphql-service-default`, `:now-cms:now-cms-graphql-service-default-controller` |
| `:now-cms:now-cms-graphql-service-default` | `:now-cms:now-cms-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cms:now-cms-graphql-service-default-controller` | `:now-cm:now-cm-graphql-controller`, `:now-cms:now-cms-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cms:now-cms-inter` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-data`, `:now-cm:now-cm-event`, `:now-cms:now-cms-cmm` | `:now-cms:now-cms-inter-default` |
| `:now-cms:now-cms-inter-default` | `:now-cms:now-cms-inter`, `:now-cms:now-cms-service` | — |
| `:now-cms:now-cms-persistence` | `:now-cm:now-cm-repository`, `:now-cms:now-cms-cmm` | `:now-cms:now-cms-persistence-jpa`, `:now-cms:now-cms-service-default` |
| `:now-cms:now-cms-persistence-jpa` | `:now-cm:now-cm-data-jpa`, `:now-cms:now-cms-persistence` | `:now-cms:now-cms-service-default`, `:now-mvc-server:now-admin-mvc-server` |
| `:now-cms:now-cms-service` | `:now-cm:now-cm-service`, `:now-cms:now-cms-cmm` | `:now-cms:now-cms-graphql-service`, `:now-cms:now-cms-inter-default`, `:now-cms:now-cms-service-default`, `:now-cms:now-cms-webmvc` |
| `:now-cms:now-cms-service-default` | `:now-cm:now-cm-event`, `:now-cms:now-cms-persistence`, `:now-cms:now-cms-persistence-jpa`, `:now-cms:now-cms-service`, `:now-inter:common` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-cms:now-cms-webmvc` | `:now-cm:now-cm-data`, `:now-cm:now-cm-webmvc`, `:now-cms:now-cms-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-corp:now-corp-cmm` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-event` | `:now-corp:now-corp-inter`, `:now-corp:now-corp-persistence`, `:now-corp:now-corp-service`, `:now-inter:common` |
| `:now-corp:now-corp-graphql-service` | `:now-cm:now-cm-graphql-service`, `:now-corp:now-corp-service` | `:now-corp:now-corp-graphql-service-default`, `:now-corp:now-corp-graphql-service-default-controller` |
| `:now-corp:now-corp-graphql-service-default` | `:now-corp:now-corp-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-corp:now-corp-graphql-service-default-controller` | `:now-cm:now-cm-graphql-controller`, `:now-corp:now-corp-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-corp:now-corp-inter` | `:now-corp:now-corp-cmm` | `:now-corp:now-corp-inter-default`, `:now-inter:common-impl`, `:now-inter:web-admin-impl` |
| `:now-corp:now-corp-inter-default` | `:now-cm:now-cm-cache`, `:now-corp:now-corp-inter`, `:now-corp:now-corp-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-corp:now-corp-persistence` | `:now-cm:now-cm-repository`, `:now-corp:now-corp-cmm` | `:now-corp:now-corp-persistence-jpa`, `:now-corp:now-corp-service-default` |
| `:now-corp:now-corp-persistence-jpa` | `:now-cm:now-cm-data-jpa`, `:now-corp:now-corp-persistence`, `:now-corp:now-corp-persistence-jpa-entity` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-corp:now-corp-persistence-jpa-entity` | `:now-cm:now-cm-data-jpa` | `:now-corp:now-corp-persistence-jpa` |
| `:now-corp:now-corp-persistence-jpa-entity-schema` | `:now-cm:now-cm-data-jpa` | — |
| `:now-corp:now-corp-service` | `:now-cm:now-cm-service`, `:now-corp:now-corp-cmm` | `:now-corp:now-corp-graphql-service`, `:now-corp:now-corp-inter-default`, `:now-corp:now-corp-service-default`, `:now-corp:now-corp-webmvc` |
| `:now-corp:now-corp-service-default` | `:now-cm:now-cm-cache`, `:now-cm:now-cm-crypto`, `:now-cm:now-cm-event`, `:now-corp:now-corp-persistence`, `:now-corp:now-corp-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-corp:now-corp-webmvc` | `:now-cm:now-cm-data`, `:now-cm:now-cm-webmvc`, `:now-corp:now-corp-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-ct:now-ct-cmm` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-event` | `:now-ct:now-ct-inter`, `:now-ct:now-ct-persistence`, `:now-ct:now-ct-service`, `:now-inter:common` |
| `:now-ct:now-ct-graphql-service` | `:now-cm:now-cm-graphql-service`, `:now-ct:now-ct-service` | `:now-ct:now-ct-graphql-service-default`, `:now-ct:now-ct-graphql-service-default-controller` |
| `:now-ct:now-ct-graphql-service-default` | `:now-ct:now-ct-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-ct:now-ct-graphql-service-default-controller` | `:now-cm:now-cm-graphql-controller`, `:now-ct:now-ct-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-ct:now-ct-inter` | `:now-ct:now-ct-cmm` | `:now-ct:now-ct-inter-default`, `:now-inter:common-impl` |
| `:now-ct:now-ct-inter-default` | `:now-cm:now-cm-cache`, `:now-ct:now-ct-inter`, `:now-ct:now-ct-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-ct:now-ct-persistence` | `:now-cm:now-cm-repository`, `:now-ct:now-ct-cmm` | `:now-ct:now-ct-persistence-jpa`, `:now-ct:now-ct-service-default` |
| `:now-ct:now-ct-persistence-jpa` | `:now-cm:now-cm-data-jpa`, `:now-ct:now-ct-persistence`, `:now-ct:now-ct-persistence-jpa-entity` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-ct:now-ct-persistence-jpa-entity` | `:now-cm:now-cm-data-jpa` | `:now-ct:now-ct-persistence-jpa` |
| `:now-ct:now-ct-persistence-jpa-entity-schema` | `:now-cm:now-cm-data-jpa` | — |
| `:now-ct:now-ct-service` | `:now-cm:now-cm-service`, `:now-ct:now-ct-cmm` | `:now-ct:now-ct-graphql-service`, `:now-ct:now-ct-inter-default`, `:now-ct:now-ct-service-default`, `:now-ct:now-ct-webmvc` |
| `:now-ct:now-ct-service-default` | `:now-cm:now-cm-cache`, `:now-cm:now-cm-crypto`, `:now-cm:now-cm-event`, `:now-ct:now-ct-persistence`, `:now-ct:now-ct-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-ct:now-ct-webmvc` | `:now-cm:now-cm-data`, `:now-cm:now-cm-webmvc`, `:now-ct:now-ct-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-hr:now-hr-cmm` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-event` | `:now-hr:now-hr-inter`, `:now-hr:now-hr-persistence`, `:now-hr:now-hr-service`, `:now-inter:common` |
| `:now-hr:now-hr-graphql-service` | `:now-cm:now-cm-graphql-service`, `:now-hr:now-hr-service` | `:now-hr:now-hr-graphql-service-default`, `:now-hr:now-hr-graphql-service-default-controller` |
| `:now-hr:now-hr-graphql-service-default` | `:now-hr:now-hr-graphql-service`, `:now-share:now-share-inter` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-hr:now-hr-graphql-service-default-controller` | `:now-cm:now-cm-graphql-controller`, `:now-hr:now-hr-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-hr:now-hr-inter` | `:now-hr:now-hr-cmm` | `:now-am:now-am-service-default`, `:now-hr:now-hr-inter-default`, `:now-inter:common-impl` |
| `:now-hr:now-hr-inter-default` | `:now-cm:now-cm-cache`, `:now-cm:now-cm-crypto`, `:now-hr:now-hr-inter`, `:now-hr:now-hr-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-hr:now-hr-persistence` | `:now-cm:now-cm-repository`, `:now-hr:now-hr-cmm` | `:now-hr:now-hr-persistence-jpa`, `:now-hr:now-hr-service-default` |
| `:now-hr:now-hr-persistence-jpa` | `:now-cm:now-cm-crypto`, `:now-cm:now-cm-data-jpa`, `:now-hr:now-hr-persistence` | `:now-am:now-am-persistence-jpa`, `:now-mvc-server:now-admin-mvc-server` |
| `:now-hr:now-hr-service` | `:now-cm:now-cm-service`, `:now-hr:now-hr-cmm` | `:now-hr:now-hr-graphql-service`, `:now-hr:now-hr-inter-default`, `:now-hr:now-hr-service-default`, `:now-hr:now-hr-webmvc` |
| `:now-hr:now-hr-service-default` | `:now-cm:now-cm-cache`, `:now-cm:now-cm-validator`, `:now-hr:now-hr-persistence`, `:now-hr:now-hr-service`, `:now-share:now-share-inter` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-hr:now-hr-webmvc` | `:now-cm:now-cm-data`, `:now-cm:now-cm-webmvc`, `:now-hr:now-hr-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-inter:common` | `:now-am:now-am-cmm`, `:now-cm:now-cm-action`, `:now-cm:now-cm-cache`, `:now-cm:now-cm-cmm`, `:now-cm:now-cm-crypto`, `:now-cm:now-cm-data`, `:now-cm:now-cm-validator`, `:now-corp:now-corp-cmm`, `:now-ct:now-ct-cmm`, `:now-hr:now-hr-cmm`, `:now-login:now-login-cmm`, `:now-share:now-share-inter` | `:now-cms:now-cms-service-default`, `:now-inter:common-impl`, `:now-inter:security-impl`, `:now-inter:web-admin-impl`, `:now-inter:web-common`, `:now-inter:web-common-impl`, `:now-login:now-login-graphql-service-default`, `:now-share:now-share-service-default` |
| `:now-inter:common-impl` | `:now-am:now-am-inter`, `:now-cm:now-cm-cache`, `:now-cm:now-cm-passwd`, `:now-cm:now-cm-service`, `:now-cm:now-cm-sns`, `:now-cm:now-cm-validator`, `:now-corp:now-corp-inter`, `:now-ct:now-ct-inter`, `:now-hr:now-hr-inter`, `:now-inter:common`, `:now-login:now-login-inter` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-inter:security-impl` | `:now-cm:now-cm-crypto`, `:now-cm:now-cm-passwd`, `:now-cm:now-cm-service`, `:now-cm:now-cm-webmvc`, `:now-inter:common`, `:now-inter:web-common` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-inter:web-admin-impl` | `:now-am:now-am-inter`, `:now-cm:now-cm-service`, `:now-cm:now-cm-webmvc`, `:now-corp:now-corp-inter`, `:now-inter:common`, `:now-inter:web-common` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-inter:web-common` | `:now-cm:now-cm-data`, `:now-inter:common` | `:now-inter:security-impl`, `:now-inter:web-admin-impl`, `:now-inter:web-common-impl`, `:now-mvc-server:now-admin-mvc-server` |
| `:now-inter:web-common-impl` | `:now-am:now-am-inter`, `:now-cm:now-cm-service`, `:now-cm:now-cm-sns`, `:now-cm:now-cm-webmvc`, `:now-cm:now-cm-webmvc-upload`, `:now-inter:common`, `:now-inter:web-common`, `:now-login:now-login-inter` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-login:now-login-cmm` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-event` | `:now-inter:common`, `:now-login:now-login-inter`, `:now-login:now-login-persistence`, `:now-login:now-login-service` |
| `:now-login:now-login-graphql-service` | `:now-cm:now-cm-graphql-service`, `:now-login:now-login-service` | `:now-login:now-login-graphql-service-default`, `:now-login:now-login-graphql-service-default-controller` |
| `:now-login:now-login-graphql-service-default` | `:now-cm:now-cm-action`, `:now-cm:now-cm-crypto`, `:now-inter:common`, `:now-login:now-login-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-login:now-login-graphql-service-default-controller` | `:now-cm:now-cm-graphql-controller`, `:now-login:now-login-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-login:now-login-inter` | `:now-login:now-login-cmm` | `:now-inter:common-impl`, `:now-inter:web-common-impl`, `:now-login:now-login-inter-default` |
| `:now-login:now-login-inter-default` | `:now-cm:now-cm-cache`, `:now-login:now-login-inter`, `:now-login:now-login-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-login:now-login-persistence` | `:now-cm:now-cm-repository`, `:now-login:now-login-cmm` | `:now-login:now-login-persistence-jpa`, `:now-login:now-login-service-default` |
| `:now-login:now-login-persistence-jpa` | `:now-cm:now-cm-data-jpa`, `:now-login:now-login-persistence`, `:now-login:now-login-persistence-jpa-entity` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-login:now-login-persistence-jpa-entity` | `:now-cm:now-cm-data-jpa` | `:now-login:now-login-persistence-jpa` |
| `:now-login:now-login-persistence-jpa-entity-schema` | `:now-cm:now-cm-data-jpa` | — |
| `:now-login:now-login-service` | `:now-cm:now-cm-service`, `:now-login:now-login-cmm` | `:now-login:now-login-graphql-service`, `:now-login:now-login-inter-default`, `:now-login:now-login-service-default`, `:now-login:now-login-webmvc` |
| `:now-login:now-login-service-default` | `:now-cm:now-cm-passwd`, `:now-login:now-login-persistence`, `:now-login:now-login-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-login:now-login-webmvc` | `:now-cm:now-cm-data`, `:now-cm:now-cm-webmvc`, `:now-login:now-login-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-mvc-server:now-admin-mvc-server` | `:now-am:now-am-graphql-service-default`, `:now-am:now-am-graphql-service-default-controller`, `:now-am:now-am-inter-default`, `:now-am:now-am-persistence-jpa`, `:now-am:now-am-service-default`, `:now-am:now-am-webmvc`, `:now-cm:now-cm-crypto-bc`, `:now-cm:now-cm-crypto-jasypt`, `:now-cm:now-cm-event-spring`, `:now-cm:now-cm-graphql`, `:now-cm:now-cm-graphql-controller`, `:now-cm:now-cm-graphql-service`, `:now-cm:now-cm-multi-tenant`, `:now-cm:now-cm-sns`, `:now-cm:now-cm-webmvc`, `:now-cm:now-cm-webmvc-boot`, `:now-cm:now-cm-webmvc-upload`, `:now-cm:now-cm-webui`, `:now-cms:now-cms-graphql-service-default`, `:now-cms:now-cms-graphql-service-default-controller`, `:now-cms:now-cms-persistence-jpa`, `:now-cms:now-cms-service-default`, `:now-cms:now-cms-webmvc`, `:now-corp:now-corp-graphql-service-default`, `:now-corp:now-corp-graphql-service-default-controller`, `:now-corp:now-corp-inter-default`, `:now-corp:now-corp-persistence-jpa`, `:now-corp:now-corp-service-default`, `:now-corp:now-corp-webmvc`, `:now-ct:now-ct-graphql-service-default`, `:now-ct:now-ct-graphql-service-default-controller`, `:now-ct:now-ct-inter-default`, `:now-ct:now-ct-persistence-jpa`, `:now-ct:now-ct-service-default`, `:now-ct:now-ct-webmvc`, `:now-hr:now-hr-graphql-service-default`, `:now-hr:now-hr-graphql-service-default-controller`, `:now-hr:now-hr-inter-default`, `:now-hr:now-hr-persistence-jpa`, `:now-hr:now-hr-service-default`, `:now-hr:now-hr-webmvc`, `:now-inter:common-impl`, `:now-inter:security-impl`, `:now-inter:web-admin-impl`, `:now-inter:web-common`, `:now-inter:web-common-impl`, `:now-login:now-login-graphql-service-default`, `:now-login:now-login-graphql-service-default-controller`, `:now-login:now-login-inter-default`, `:now-login:now-login-persistence-jpa`, `:now-login:now-login-service-default`, `:now-login:now-login-webmvc`, `:now-share:now-share-graphql-service-default`, `:now-share:now-share-graphql-service-default-controller`, `:now-share:now-share-inter-default`, `:now-share:now-share-persistence-jpa`, `:now-share:now-share-service-default`, `:now-share:now-share-webmvc` | — |
| `:now-share:now-share-cmm` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-event` | `:now-share:now-share-inter`, `:now-share:now-share-persistence`, `:now-share:now-share-service` |
| `:now-share:now-share-graphql-service` | `:now-cm:now-cm-graphql-service`, `:now-share:now-share-service` | `:now-share:now-share-graphql-service-default`, `:now-share:now-share-graphql-service-default-controller` |
| `:now-share:now-share-graphql-service-default` | `:now-share:now-share-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-share:now-share-graphql-service-default-controller` | `:now-cm:now-cm-graphql-controller`, `:now-share:now-share-graphql-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-share:now-share-inter` | `:now-cm:now-cm-cmm`, `:now-cm:now-cm-event`, `:now-share:now-share-cmm` | `:now-am:now-am-graphql-service-default`, `:now-am:now-am-service-default`, `:now-hr:now-hr-graphql-service-default`, `:now-hr:now-hr-service-default`, `:now-inter:common`, `:now-share:now-share-inter-default` |
| `:now-share:now-share-inter-default` | `:now-cm:now-cm-cache`, `:now-share:now-share-inter`, `:now-share:now-share-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-share:now-share-persistence` | `:now-cm:now-cm-repository`, `:now-share:now-share-cmm` | `:now-share:now-share-persistence-jpa`, `:now-share:now-share-service-default` |
| `:now-share:now-share-persistence-jpa` | `:now-cm:now-cm-data-jpa`, `:now-share:now-share-persistence` | `:now-mvc-server:now-admin-mvc-server`, `:now-share:now-share-service-default` |
| `:now-share:now-share-service` | `:now-cm:now-cm-service`, `:now-share:now-share-cmm` | `:now-share:now-share-graphql-service`, `:now-share:now-share-inter-default`, `:now-share:now-share-service-default`, `:now-share:now-share-webmvc` |
| `:now-share:now-share-service-default` | `:now-cm:now-cm-cache`, `:now-cm:now-cm-crypto`, `:now-inter:common`, `:now-share:now-share-persistence`, `:now-share:now-share-persistence-jpa`, `:now-share:now-share-service` | `:now-mvc-server:now-admin-mvc-server` |
| `:now-share:now-share-webmvc` | `:now-cm:now-cm-data`, `:now-cm:now-cm-webmvc`, `:now-share:now-share-service` | `:now-mvc-server:now-admin-mvc-server` |

## 시스템 경계

| 경계 | 구현에서 확인한 진입점 | 후속 확인 |
|---|---|---|
| REST·외부 연동 | `now-cm-webmvc-upload/DefaultFileUploadController`, `now-cm-restclient-service/AbstractCmRestClient`, `now-cm-sns/OauthSnsAuthService` | 요청 검증, 외부 서비스 설정과 실패 처리 |
| GraphQL | 도메인별 `graphql-service-default-controller`, 관리 서버 `application.yml:42–50`의 `graphqlall`·`graphqlcstm` | 스키마 필드와 실제 등록 컨트롤러 대응 |
| WebUI | `now-cm-webui/src/main/resources/templates`, `META-INF/resources/webjars/nowjs/2.0.0/base` | 서버 뷰 매핑과 UI 번들 조립 |
| 인증·인가 | `now-inter/security-impl`의 `AbstractSecurityConfig`, 관리 서버 `SecurityConfig`, Login·AM 계약 | 필터와 도메인 검사 적용 범위 |
| 테넌트·데이터 접근 | `SchemaCurrentTenantIdentifierResolver`, `SchemaMultiTenantConnectionProvider`, 도메인 JPA 어댑터 및 corp·ct·login의 entity/schema 모듈 | 활성 프로필별 연결과 스키마 격리 |
| 이벤트·비동기 | `SpringEventPublisher`, AM·CMS·Share 이벤트 리스너, 관리 서버 `AsyncConfig` | 트랜잭션 및 비동기 전달 경계 |
| 배치 | CMS `CmsContentPubEventWorker.java:42` 및 `CmsWebhookWorker.java:29`의 `@Scheduled` | 두 선언의 기본 지연은 각각 60초다. 운영 환경의 스케줄러 활성화·실행 여부는 미확인이다. |
| 소스 생성 | `now-cm-gen`의 `SourceGenMain`, `SourceGenerator`, 생성기 테스트 | 생성 태그 제외와 전용 태스크의 분리 설정을 확인했다. |

## 주요 발견과 개선 순서

이전 회차의 발견 4건을 현재 파일과 대조했다. 신규 ID는 발급하지 않았다. 심각도는 기존 판정을 바탕으로 현재 확인 가능한 영향 범위를 표시한다.

| ID | 원인 | 발견 | 심각도 | 복제 위험 | 우선순위 | 현재 상태 |
|---|---|---|---|---|---|---|
| F-01-001 | 루트 빌드 | 게시 자격증명 속성의 저장 위치 | Medium (잠재) | R0 | P1 | PARTIAL |
| F-01-002 | 모듈 구조 문서 | 필수 모듈 설명과 실제 조립 방식의 차이 | Medium | R3 | P1 | PARTIAL |
| F-01-003 | 저장소 운영 | 빌드 절차는 문서화됐고 CI·배포 증거는 부족 | Medium (검증 공백) | R0 | P2 | PARTIAL |
| F-01-004 | FLM·Sync 설계 | DBML·GraphQL 스키마와 구현 범위 | Low (검증 공백) | R2 | P3 | RECHECK |

**F-01-001**　`gradle.properties:3–4`에 테스트 표지가 있는 사용자·비밀번호 값이 있고 `build.gradle:280–290`의 Maven 게시 설정이 이 속성을 참조한다. `a5b6ebfb8`에서 값이 교체됐다. 실제 접근 가능성·과거 값의 폐기 여부는 미확인이다. 운영 자격증명 주입 위치와 이전 값의 폐기를 담당자가 확인하면 재판정한다.

**F-01-002**　`docs/architecture/module-structure.md:45`는 `persistence-rest`, `persistence-rest-controller`, `webserver`를 필수로 든다. `settings.gradle`에는 세 접미사의 모듈이 없으며 7개 업무 도메인은 관리 서버에서 조립된다. `GLOSSARY-MAP.md`의 현재 용어집 경로는 정정됐다. 필수 표와 예시를 구분하고 7개 도메인을 대조하면 신규 모듈 생성 시 잘못된 전제를 줄일 수 있다.

**F-01-003**　`docs/manual/gradle.md:11–109`가 대상 모듈의 검증 명령을 제공한다. 추적 파일에서 GitHub Actions, GitLab CI, Jenkinsfile 또는 Dockerfile을 찾지 못했다. 외부 CI와 운영 배포의 존재·성공 여부는 미확인이다. 관리 서버 산출물과 파이프라인·배포 절차의 연결을 확인한 뒤 재판정한다.

**F-01-004**　`docs/db/dbml/{flm,sync}.dbml`과 관리 서버 `graphqlall/{flm,sync}/`가 존재한다. `settings.gradle`에는 대응하는 도메인 프로젝트가 없다. 스키마만으로 기능 제공 여부를 판단하기 어렵다. 도메인의 예정·운영 상태와 실제 필드 처리 주체를 확인한다.

## 검증 환경과 실행 기록

| 검증 대상 | 이번 회차 결과 |
|---|---|
| 정적 조사 | `git rev-parse`, `git status`, `git worktree list`, 이전 기준과 `git diff`, 추적 파일 및 본문 검색으로 설정·진입점·프로필을 확인했다. Graphify 보고서를 참고하고 개수와 의존성은 현재 빌드 파일에서 산출했다. |
| 실행 환경 | `java -version`으로 기본 JVM을 확인했다. `GRADLE_USER_HOME` 환경변수는 미설정이며 기본 경로 `C:/Users/nowon/.gradle`에 캐시가 있다. Wrapper 실행 및 의존성 해석은 미검증이다. |
| 모듈별 검증 | 승인 후 Windows에서 `.\gradlew.bat <프로젝트>:compileJava <프로젝트>:compileTestJava` 또는 지정한 일반 테스트를 사용할 수 있다. WebUI 번들 생성이 필요한 배포 검증은 매뉴얼의 별도 명령을 따른다. |
| 일반 테스트·생성 테스트 | `now-cm-gen/build.gradle:39–53`은 일반 테스트에서 생성 태그를 제외하고 전용 `generateSources`에 대상 선택을 요구한다. `src/test`의 `*GenTest.java`는 81개다. 이번 단계의 빌드·테스트·생성 실행 횟수는 0회다. |
| DB와 외부 서비스 | 관리 서버 기본 `test` 그룹은 `test-db`를 선택한다. H2 메모리 DB 고정 이름, 초기 SQL, `ddl-auto: create`가 설정돼 있다. 테스트 간 격리, 외부 인증 서비스 연결, 운영 DB·시크릿 주입은 실행 검증 전이다. |

## 후속 평가 전달

| 우선순위 | 평가 작업 | 필요한 확인 |
|---|---|---|
| 1 | Stage 02 · 전체 및 공통 기반 | `now-cm`의 서비스·저장소·테넌트 계약, `:now-inter:common`의 직접 의존 12개, 관리 서버의 직접 의존 58개를 기준으로 계층과 조립 방향을 확인한다. |
| 2 | Stage 04·05 · 공통 환경 | F-01-001의 게시 설정과 F-01-003의 외부 CI·배포 근거를 확인한다. 테스트 DB 격리와 CMS 워커의 활성화 조건을 점검한다. |
| 3 | 도메인별 Stage 03 이후 | F-01-002의 문서 예시를 실제 모듈 목록과 비교하고 F-01-004의 FLM·Sync 소유 범위를 확인한다. |

단계별 품질 점수는 후속 평가에서 부여한다. 이번 회차의 진행 상태와 프로젝트별 차기 평가 경로는 [회차 README](README.md)에 있다.
