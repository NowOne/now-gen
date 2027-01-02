---
type: Report
title: "제품 요구 검증표"
description: "제품 요구와 세부 수락 조건의 충족 판정을 구현 및 시험 근거와 함께 집계한다."
tags: [요구사항, 검증, 충족도]
---
# 제품 요구 검증표

[요구 색인](README.md) · [출시 기준](release.md)

제품 요구 181개 · 충족 173 · 부분 2 · 미구현 0 · 미검증 0 · 해당 없음 6

세부 조건 233개 · 충족 233 · 부분 0 · 미구현 0 · 미검증 0

| 출시 범위 | 요구 수 | 충족 | 부분 | 미구현 | 미검증 | 해당 없음 |
|---|---:|---:|---:|---:|---:|---:|
| 출시 | 120 | 119 | 1 | 0 | 0 | 0 |
| 후속 | 55 | 54 | 1 | 0 | 0 | 0 |
| 제외 | 6 | 0 | 0 | 0 | 0 | 6 |
| 전체 | 181 | 173 | 2 | 0 | 0 | 6 |

출시 완료율은 출시 대상 중 충족 비율이다. 후속은 소스를 대조해 일부 업무에만 구현된 경우도 부분으로 판정했다. 제외는 보류·철회한 요구로 구현 판정 대상에서 뺀다.

자동 실행기에 연결된 조건은 233개다. 연결은 관련 회귀 시험을 찾았다는 뜻이다. 브라우저·별도 스크립트·생성기 시험 등은 표의 근거를 함께 확인한다. 판정은 구현과 검증 범위에 대한 검토 결과다. 실행 시점의 통과 여부는 해당 실행 결과에서 확인한다.

조건별 판정이 다르면 요구 전체를 부분으로 집계한다. 개별 조건이 없는 66개 요구는 본문을 직접 대조한다.

수정할 때는 `tools/verification/contracts/coverage-*.jsonl`의 근거를 갱신하고 `python -B tools/verification/acceptance.py --write`로 이 문서와 실행 목록, PRD와 개발자 가이드를 함께 갱신한다.

<a id="req-001"></a>
## REQ-001 · 제품 방향 · 출시 · 충족

- **충족** · 최소·업무 앱을 독립 구성하고 버전을 고정해 공급한다. 회사별 DB를 둔 독립 설치와 동일 관리자 인스턴스의 회사별 스키마 격리를 검증했다. 상용 SaaS 운영 규모는 측정하지 않았다.
- 모듈과 직접·간접 소비자 · [now-cm-multi-tenant](../ref/now-inter.md#now-cm-multi-tenant) · [now-content](../ref/solutions.md#now-content)
- 구현 · [settings.gradle](../../settings.gradle) · [settings.gradle](../../solutions/settings.gradle) · [ContentComponents](../../solutions/sample/src/main/java/com/nowone/solutions/content/ContentComponents.java) · [SchemaCurrentTenantIdentifierResolver](../../adapters/persistence/tenancy/src/main/java/com/nowone/cm/tenant/SchemaCurrentTenantIdentifierResolver.java)
- 검사 · [SolutionAssemblyTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SolutionAssemblyTest.java) · [ContentApplicationTest#separatesPublicAgencyAndEnterprise](../../solutions/sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java) · [CompanyIsolationTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java) · [CompanyBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyBrowserTest.java)


<a id="req-002"></a>
## REQ-002 · 공급 방식 · 출시 · 충족

**REQ-002.1** 별도 프로젝트에서 로컬 소스로 조립하고 같은 버전의 사설 Maven 의존성으로도 실행 JAR을 만든다.

- **충족** · 별도 소비 프로젝트 2개를 소스 복합 빌드와 격리 파일 Maven의 0.9.0-verify.1로 조립했다. 플랫폼 72개 좌표가 일치하며 각각 HR 로그인·재조회·차단을 통과했다. 외부 Nexus는 사용하지 않았다.
- 구현 · [settings.gradle](../../tools/verification/minimal-server-consumer/settings.gradle) · [staging.init.gradle](../../tools/verification/minimal-server-consumer/staging.init.gradle) · [build.gradle](../../tools/verification/minimal-server-consumer/build.gradle)
- 검사 · [check-hr-minimal-server.py](../../tools/verification/check-hr-minimal-server.py) · [SolutionAssemblyTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SolutionAssemblyTest.java)

**REQ-002.2** 로컬 플랫폼 경로를 제거해도 지정 버전으로 빌드·기동되며 플랫폼 수정이 없다.

- **충족** · 로컬 소스가 없는 별도 소비 빌드가 버전 지정 Maven 저장소를 참조한다.
- 구현 · [settings.gradle](../../solutions/settings.gradle)
- 검사 · [check-hr-minimal-server.py](../../tools/verification/check-hr-minimal-server.py)


<a id="req-003"></a>
## REQ-003 · 맞춤화 · 출시 · 충족

- **충족** · MVC 기본 구성과 솔루션 교체 구현, 화면 설정을 공통 소스와 분리했다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [now-minimal](../ref/solutions.md#now-minimal)
- 구현 · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [build.gradle](../../solutions/minimal/build.gradle)
- 검사 · [SolutionAssemblyTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SolutionAssemblyTest.java) · [SolutionAccountsTest#usesSolutionDirectory](../../platform/security/access/src/test/java/com/nowone/solutions/access/SolutionAccountsTest.java)


<a id="req-004"></a>
## REQ-004 · 대상 업무 · 출시 · 충족

- **충족** · 한 자료실 앱을 두 DB에 설치해 기관의 시민 민원 양식과 기업의 인사 자료를 등록했다. 읽기 전용 사용자와 반대 기관의 주소로 재조회해 노출 범위를 비교했다.
- 모듈과 직접·간접 소비자 · [now-content](../ref/solutions.md#now-content)
- 구현 · [modules.json](../../gradle/modules.json) · [DefaultSpaceService](../../solutions/sample/src/main/java/com/nowone/solutions/content/DefaultSpaceService.java) · [SpaceController](../../solutions/sample/src/main/java/com/nowone/solutions/content/SpaceController.java)
- 검사 · [ContentApplicationTest#separatesPublicAgencyAndEnterprise](../../solutions/sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java)


<a id="req-005"></a>
## REQ-005 · 대상 사용자 · 출시 · 충족

- **충족** · 아키텍트·플랫폼·솔루션 개발자의 조립과 구현 교체, 화면 개발자의 편집·복원, 운영자의 백업 복구, 관리자의 게시와 독자의 열람을 역할별 자동 시나리오로 검증했다. 실제 사용자 만족도와 장기 대상군은 측정하지 않았다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [now-content](../ref/solutions.md#now-content)
- 구현 · [now-gen.html](../manual/now-gen.html) · [ContentComponents](../../solutions/sample/src/main/java/com/nowone/solutions/content/ContentComponents.java) · [DefaultSpaceService](../../solutions/sample/src/main/java/com/nowone/solutions/content/DefaultSpaceService.java) · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java)
- 검사 · [SolutionAssemblyTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SolutionAssemblyTest.java) · [SolutionAccountsTest#usesSolutionDirectory](../../platform/security/access/src/test/java/com/nowone/solutions/access/SolutionAccountsTest.java) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [ContentApplicationTest#separatesPublicAgencyAndEnterprise](../../solutions/sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java) · [check-solution-runtime.py](../../tools/verification/check-solution-runtime.py)


<a id="req-006"></a>
## REQ-006 · 실행 구조 · 출시 · 충족

**REQ-006.1** 단일 서버에서 필요한 모듈을 실행 JAR 하나로 기동하고 업무를 조회한다.

- **충족** · 독립 실행 JAR의 로그인과 보호된 인사 조회를 확인한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [build.gradle](../../solutions/admin/build.gradle)
- 검사 · [check-hr-minimal-server.py](../../tools/verification/check-hr-minimal-server.py)

**REQ-006.2** 외부 브로커·Redis·컨테이너 없이 기본 요청이 성공하며 별도 서비스 호출을 강제하지 않는다.

- **충족** · 기본 프로필은 외부 브로커 없이 내장 H2로 동작한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [application.yml](../../solutions/admin/src/main/resources/application.yml)
- 검사 · [check-hr-minimal-server.py](../../tools/verification/check-hr-minimal-server.py)


<a id="req-007"></a>
## REQ-007 · 데이터 격리 · 출시 · 충족

**REQ-007.1** 단일 회사는 기본 스키마에서 조회하고 다중 회사는 같은 업무 키로 각자 다른 결과를 받는다.

- **충족** · 기본 스키마와 회사별 소속 데이터 및 메뉴 조회를 분리한다.
- 모듈과 직접·간접 소비자 · [now-cm-multi-tenant](../ref/now-inter.md#now-cm-multi-tenant)
- 구현 · [SchemaCurrentTenantIdentifierResolver](../../adapters/persistence/tenancy/src/main/java/com/nowone/cm/tenant/SchemaCurrentTenantIdentifierResolver.java)
- 검사 · [HrGroupUserQueryIntegrationTest#keepsMembershipPeriodsSeparateAcrossCompanySchemas](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java) · [CompanyIsolationTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java)

**REQ-007.2** 연결 풀과 캐시를 재사용해도 다른 회사의 응답·데이터가 섞이지 않는다.

- **충족** · 성공과 실패 후 연결 반환 및 회사별 반복 로그인을 검증한다.
- 모듈과 직접·간접 소비자 · [now-cm-multi-tenant](../ref/now-inter.md#now-cm-multi-tenant)
- 구현 · [SchemaMultiTenantConnectionProvider](../../adapters/persistence/tenancy/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java)
- 검사 · [CompanyPoolTest#reusesOneConnectionAfterSuccessAndFailure](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyPoolTest.java) · [CompanyIsolationTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java)


<a id="req-008"></a>
## REQ-008 · 모듈 선택 · 출시 · 충족

**REQ-008.1** Core·Essential과 필수 HR을 포함해 기동한다. 포함된 기능의 메뉴와 설정이 보인다.

- **충족** · 기본 구성에서 HR을 포함하고 관리자 화면과 HR 조회를 검증한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [build.gradle](../../solutions/admin/build.gradle)
- 검사 · [check-hr-minimal-server.py](../../tools/verification/check-hr-minimal-server.py)

**REQ-008.2** CMS 등 선택 기능을 제외한 구성에서 기동·로그인이 성공하며 제외한 기능의 메뉴와 설정이 사라진다.

- **충족** · CMS 제외 소비 JAR에서 기동·로그인 후 CMS 메뉴와 설정이 없는지, 기본 설정과 HR 조회가 가능한지 확인했다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [build.gradle](../../solutions/admin/build.gradle) · [ShareConfigDefinitions](../../components/reference/application/src/main/java/com/nowone/share/service/impl/ShareConfigDefinitions.java)
- 검사 · [check-hr-minimal-server.py](../../tools/verification/check-hr-minimal-server.py) · [CmsMenuAccessTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsMenuAccessTest.java)


<a id="req-009"></a>
## REQ-009 · 사용자 모델 · 출시 · 충족

**REQ-009.1** HR 포함 구성에서 기본 계정과 사람 없는 시스템 계정을 사용한다. 한 사람의 두 계정은 각자 부여된 역할로 동작한다.

- **충족** · 한 사람에 연결한 두 계정으로 각각 로그인해 서로 다른 역할을 확인했다. HR 미연결 시스템 계정도 인증했다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [DefaultAuthInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java) · [DefaultHrUserMetaService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java)
- 검사 · [HrLoginAccessTest#explicitlyStandaloneAccountUsesOnlyAccountStatus](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/HrLoginAccessTest.java) · [AccountBoundariesTest#separatesRolesForProfilesOfOnePerson](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccountBoundariesTest.java)

**REQ-009.2** 소속이나 프로필이 달라도 계정별 권한이 섞이지 않는다. HR에 연결된 계정은 HR 사용자 조회가 실패하면 인증을 거부한다.

- **충족** · 역할을 공유하지 않는 두 프로필을 비교하고, HR에 연결됐으나 사용자가 없으면 인증을 거절했다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [DefaultHrUserInfoInterService](../../components/organization/application/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java) · [DefaultAuthInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java) · [DefaultHrUserMetaService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java)
- 검사 · [HrLoginAccessTest#missingLinkedUserBlocksAuthentication](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/HrLoginAccessTest.java) · [AccountBoundariesTest#separatesRolesForProfilesOfOnePerson](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccountBoundariesTest.java)


<a id="req-010"></a>
## REQ-010 · 인증 수단 · 출시 · 충족

**REQ-010.1** 유효한 ID·비밀번호로 로그인하고 인증 확장 규약을 통해 시험용 인증 수단을 연결한다.

- **충족** · 기본 로그인과 선택형 인증 제공자의 테스트 연결 경로가 있다.
- 모듈과 직접·간접 소비자 · [common](../ref/now-inter.md#common) · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [AuthInterService](../../adapters/integration/common/src/main/java/com/nowone/common/inter/AuthInterService.java) · [SecurityAuthenticationProvider](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java)
- 검사 · [CompanyLoginTest#commonLoginRegistersBrowserConnection](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java) · [GoogleSsoDiscoveryTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/GoogleSsoDiscoveryTest.java)

**REQ-010.2** 잘못된 자격 증명이나 등록되지 않은 방식으로는 인증 상태가 생성되지 않는다.

- **충족** · 잘못된 비밀번호·미등록 방식·미연결 ALK를 거부한 뒤 로그인 성공 시각과 SID를 비교했다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultAuthInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java) · [DefaultSnsInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultSnsInterService.java)
- 검사 · [LoginFailureCleanupTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/LoginFailureCleanupTest.java) · [DefaultSnsInterServiceTest#rejectsBlankSubjectOrSiteBeforeHashOrDomainCalls](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultSnsInterServiceTest.java) · [AccountBoundariesTest#neverCreatesAuthenticationForRejectedMethods](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccountBoundariesTest.java) · [HrLoginAccessTest#rejectsUnknownMethodBeforeAccountLookup](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/HrLoginAccessTest.java)


<a id="req-011"></a>
## REQ-011 · 복합 권한 · 출시 · 충족

**REQ-011.1** 역할에 허용된 기능이 부여 전·후·회수 후에 각각 거부·허용·거부된다.

- **충족** · 동일 로그인에서 복원 역할 부여 전·후·회수 후 API와 화면을 거절·허용·거절한다.
- 모듈과 직접·간접 소비자 · [now-am-application](../ref/now-am.md#now-am-application)
- 구현 · [DefaultAmModelInterService](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java) · [GqlAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java)
- 검사 · [DefaultAmModelInterServiceRoleCalculationTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceRoleCalculationTest.java) · [DefaultAmModelInterServiceCacheInvalidationTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceCacheInvalidationTest.java) · [AmAuthorizationWiringTest#rechecksRoleAndMappedResourceAfterRevocation](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java)

**REQ-011.2** 다른 역할이 있는 사용자에게 회수한 역할의 권한이 남지 않는다. 화면과 API를 대조한다.

- **충족** · 다른 역할을 유지한 채 복원 권한만 제거하면 연결한 화면과 GraphQL이 모두 거절한다.
- 모듈과 직접·간접 소비자 · [now-am-application](../ref/now-am.md#now-am-application)
- 구현 · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [DefaultAmModelInterService](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java) · [GqlAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java)
- 검사 · [AmAuthorizationWiringTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java) · [DefaultAmAccessCheckerTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java) · [AmAuthorizationWiringTest#rechecksRoleAndMappedResourceAfterRevocation](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java)


<a id="req-012"></a>
## REQ-012 · 판정 순서 · 출시 · 충족

**REQ-012.1** 강제 차단과 허용, 개별 거부와 역할 허용이 겹치면 각각 거부한다. 명시적 허용만 있으면 허용한다.

- **충족** · 강제 차단과 개별 사용자 거부를 역할 허용보다 우선하고 허용 역할과 연결한 화면이 모두 유효한 경우에만 실행한다.
- 모듈과 직접·간접 소비자 · [now-am-api](../ref/now-am.md#now-am-api) · [now-am-application](../ref/now-am.md#now-am-application)
- 구현 · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [AmAccessRestriction](../../components/authorization/api/src/main/java/com/nowone/am/inter/AmAccessRestriction.java) · [GqlAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java)
- 검사 · [DefaultAmAccessCheckerTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java) · [AmAuthorizationWiringTest#appliesSolutionDenialBeforeAllow](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java) · [GqlAmAccessCheckerTest#deniesUndeclaredAndUnassignedOperations](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/GqlAmAccessCheckerTest.java)

**REQ-012.2** 미지정은 거부한다. 같은 주체·행위에서 관리자 모의 판정, 업무 확장 적용 결과, 실제 화면과 API가 일치한다.

- **충족** · 기본 설정에서 미등록 타입·필드를 거부하고 기존 GraphQL 업무의 선언 목록을 대조했다. 모의 판정과 화면·실제 API의 허용·업무 확장 차단이 일치한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-am-api](../ref/now-am.md#now-am-api) · [now-am-application](../ref/now-am.md#now-am-application) · [now-cms-starter](../ref/now-cms.md#now-cms-starter)
- 구현 · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [GqlAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java) · [AmAccessRestriction](../../components/authorization/api/src/main/java/com/nowone/am/inter/AmAccessRestriction.java) · [AdminAccessPreviewController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminAccessPreviewController.java) · [gql-access.properties](../../solutions/admin/src/main/resources/config/gql-access.properties) · [gql-access.properties](../../components/content/starter/src/main/resources/config/optional/gql-access.properties)
- 검사 · [AmAuthorizationWiringTest#missingResourceDeniesOrdinaryAccessButAllowedRoleCanInvokeGraphQl](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java) · [GqlAmAccessCheckerTest#deniesUndeclaredAndUnassignedOperations](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/GqlAmAccessCheckerTest.java) · [AmAuthorizationWiringTest#appliesSolutionDenialBeforeAllow](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java) · [AccessDecisionBoundaryTest#comparesPreviewWithRealMappings](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccessDecisionBoundaryTest.java) · [AccessDecisionBoundaryTest#restrictsPreviewToAuthorizedCompany](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccessDecisionBoundaryTest.java) · [GqlAmAccessCheckerTest#rejectsUnmappedByDefault](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/GqlAmAccessCheckerTest.java) · [GqlAmAccessCheckerTest#rechecksRequiredOperation](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/GqlAmAccessCheckerTest.java) · [ProtectedHistoryAccessTest#deniesOtherHistoryAndRollbackWithoutMutation](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ProtectedHistoryAccessTest.java)


<a id="req-013"></a>
## REQ-013 · 그룹 · 출시 · 충족

**REQ-013.1** 두 유형의 그룹 트리에 기간이 다른 소속을 등록해 각 기준일의 유효한 소속만 조회한다.

- **충족** · 부서와 가상 그룹의 기간 전환 시점을 구분한다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [HrGroupUserPeriodPolicy](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrGroupUserPeriodPolicy.java)
- 검사 · [HrGroupUserQueryIntegrationTest#switchesDepartmentAndVirtualGroupAtDifferentInstants](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java)

**REQ-013.2** 기간 시작 전·종료 후에는 제외되고 소속을 변경해도 이전 기간 이력이 남는다.

- **충족** · 반개구간 조회에서 비활성 이력은 보존한다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [HrGroupUserPeriodPolicy](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrGroupUserPeriodPolicy.java)
- 검사 · [HrGroupUserQueryIntegrationTest#appliesHalfOpenPeriodsAndKeepsDisabledHistory](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java) · [HrGroupUserHistoryIntegrationTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupUserHistoryIntegrationTest.java)


<a id="req-014"></a>
## REQ-014 · 회사 경계 · 출시 · 충족

**REQ-014.1** 같은 회사의 앱 A·B에 로그인하면 같은 회사 스키마에서 앱별 메뉴를 읽는다.

- **충족** · 동일 회사의 여러 Client에서 앱별 메뉴를 비교한다.
- 모듈과 직접·간접 소비자 · [now-corp-application](../ref/now-corp.md#now-corp-application) · [now-ct-application](../ref/now-ct.md#now-ct-application)
- 구현 · [DefaultCorpModelInterService](../../components/company/application/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java) · [DefaultCtInterService](../../components/client/application/src/main/java/com/nowone/ct/inter/impl/DefaultCtInterService.java)
- 검사 · [CompanyIsolationTest#separatesMenusAndContentOnRepeatedLogins](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java)

**REQ-014.2** 같은 앱에서 다른 회사 계정으로 접속하면 해당 회사 스키마로만 연결된다.

- **충족** · 같은 Client의 회사별 로그인 후 자기 회사의 공지를 확인한다.
- 모듈과 직접·간접 소비자 · [now-cm-multi-tenant](../ref/now-inter.md#now-cm-multi-tenant)
- 구현 · [SchemaCurrentTenantIdentifierResolver](../../adapters/persistence/tenancy/src/main/java/com/nowone/cm/tenant/SchemaCurrentTenantIdentifierResolver.java)
- 검사 · [CompanyBrowserTest#signsInWithoutCompanyAndReadsOwnNotice](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyBrowserTest.java) · [CompanyIsolationTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java)


<a id="req-015"></a>
## REQ-015 · 통합 로그인 · 출시 · 충족

**REQ-015.1** 회사 입력 없이 전역 ID로 로그인해 회사 OID 하나와 그 스키마를 확인한다.

- **충족** · 회사 입력 없이 로그인하고 스키마를 선택한다.
- 모듈과 직접·간접 소비자 · [now-corp-application](../ref/now-corp.md#now-corp-application)
- 구현 · [DefaultCorpModelInterService](../../components/company/application/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java)
- 검사 · [CompanyLoginTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java) · [CompanyBrowserTest#signsInWithoutCompanyAndReadsOwnNotice](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyBrowserTest.java)

**REQ-015.2** 중복 ID 등록과 매핑 누락 시 접근을 거부하고 기본 회사로 연결하지 않는다.

- **충족** · 중복 ID와 미매핑 회사의 기본 스키마 대체를 차단한다.
- 모듈과 직접·간접 소비자 · [now-corp-application](../ref/now-corp.md#now-corp-application)
- 구현 · [DefaultCorpModelInterService](../../components/company/application/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java)
- 검사 · [CompanyLoginTest#rejectsDuplicateLoginIdAcrossCompanies](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java) · [CompanyLoginTest#refusesDefaultSchemaForUnmappedCompany](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java)


<a id="req-016"></a>
## REQ-016 · 현행 대조 · 출시 · 충족

**REQ-016.1** 모듈별로 현재 구현과 요구를 비교해 유지·개선·신규·폐기 사유와 근거를 연결한다.

- **충족** · 92개 모듈의 유지·개선·신규 판단과 폐기한 계층의 근거를 요구와 연결한다. 미등록·중복·누락을 검사한다.
- 구현 · [req.py](../tools/req.py) · [module-decisions.jsonl](../../tools/verification/contracts/module-decisions.jsonl) · [atlas.py](../tools/atlas.py)
- 검사 · [check-docs.py](../../tools/verification/check-docs.py) · [test_docs_contracts.py#test_decisions_are_total_and_unique](../../tools/verification/test_docs_contracts.py)

**REQ-016.2** 관련 소비자와 회귀 시험을 추적할 수 있다. 확인하지 못한 경로는 미확인으로 남긴다.

- **충족** · Gradle 선언에서 직접·간접 소비자를 추적하고 요구별 시험과 미확인 실행 범위를 구분한다. 순환과 다중 경로를 중복 없이 산출한다.
- 구현 · [atlas.py](../tools/atlas.py) · [prove.py](../tools/prove.py) · [docs_contracts.py](../../tools/verification/docs_contracts.py)
- 검사 · [check-docs.py](../../tools/verification/check-docs.py) · [test_docs_contracts.py#test_transitive_consumers](../../tools/verification/test_docs_contracts.py)


<a id="req-017"></a>
## REQ-017 · ID 재사용 · 출시 · 충족

**REQ-017.1** 퇴직·탈퇴한 ID로 신규 가입을 시도하면 기본 정책이 차단한다.

- **충족** · 퇴직 ID의 예외 승인 없는 재등록을 차단한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultRetiredAccountRegistrationInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultRetiredAccountRegistrationInterService.java)
- 검사 · [SnsSignupTransactionTest#deniesRetiredIdWhenExceptionWasNotApproved](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SnsSignupTransactionTest.java)

**REQ-017.2** 재사용 예외가 허용된 구성에서 새 OID가 부여되고 옛 권한·이력을 새 계정이 승계하지 않는다.

- **충족** · 재사용 시 새 OID를 부여하고 기존 OID와 연결을 보존하며 다른 회사 승인을 거절한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultRetiredAccountRegistrationInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultRetiredAccountRegistrationInterService.java)
- 검사 · [SnsSignupTransactionTest#approvedReusePreservesOldOidAndLinks](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SnsSignupTransactionTest.java) · [SnsSignupTransactionTest#approvalDoesNotCrossCompany](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SnsSignupTransactionTest.java)


<a id="req-018"></a>
## REQ-018 · 사용자 상태 · 출시 · 충족

**REQ-018.1** 업무 사용자를 사용 불가로 전환하면 연결 계정의 로그인 가능 상태도 바뀐다.

- **충족** · 실제 인사 상태 전환에 따라 계정 접속 상태를 바꾼다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [HrLoginAccessListener](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/HrLoginAccessListener.java)
- 검사 · [SnsSignupTransactionTest#actualHrStatusTransitionSynchronizesLoginAccess](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SnsSignupTransactionTest.java)

**REQ-018.2** 동기화를 지연해도 로그인 때 원본을 재검사해 거부한다. 복직해도 별개 잠금은 유지한다.

- **충족** · 로그인 시 원본을 확인하고 복직 후에도 다른 잠금을 보존한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [DefaultAuthInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java) · [DefaultHrUserInfoInterService](../../components/organization/application/src/main/java/com/nowone/hr/inter/impl/DefaultHrUserInfoInterService.java)
- 검사 · [HrLoginAccessTest#eachRestrictionMustBeReleasedIndependently](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/HrLoginAccessTest.java) · [HrLoginAccessTest#reinstatementOnlyUpdatesHrAccess](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/HrLoginAccessTest.java)


<a id="req-019"></a>
## REQ-019 · 접속 차단 · 출시 · 충족

**REQ-019.1** 두 기기 접속 중 사용자를 비활성화하면 관련 접속이 모두 종료된다.

- **충족** · 계정 비활성화 직후 두 접속 모두 만료 처리한다.
- 모듈과 직접·간접 소비자 · [now-login-application](../ref/now-login.md#now-login-application)
- 구현 · [DefaultLoginUserInterService](../../components/identity/application/src/main/java/com/nowone/login/inter/impl/DefaultLoginUserInterService.java)
- 검사 · [SnsSignupTransactionTest#accountDisableImmediatelyExpiresBothConnections](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SnsSignupTransactionTest.java)

**REQ-019.2** 두 기기 모두 기존 인증 수단으로 보낸 다음 요청과 새 로그인이 거부된다. 접속 이력과 실제 요청을 비교한다.

- **충족** · 퇴직 후 기존 보호 요청과 새 로그인을 거부하고 접속 이력에서 종료를 확인한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultLoginSessionInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLoginSessionInterService.java) · [DefaultAuthInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java)
- 검사 · [check-hr-minimal-server.py](../../tools/verification/check-hr-minimal-server.py) · [SnsSignupTransactionTest#restoredHrStatusDoesNotLeaveSessionsActiveAndRollbackPreservesThem](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SnsSignupTransactionTest.java)


<a id="req-020"></a>
## REQ-020 · 동시 로그인 · 출시 · 충족

**REQ-020.1** 회사·계정·기기별 한도를 `login.duplicate.count.<device>`에서 우선 읽고 미설정 시 `login.duplicate.count`를 사용한다. USER와 ADMIN을 합산해 N번째를 허용하고 N+1번째는 `login.duplicate.exceed.method`에 따라 기존 접속 종료 또는 신규 거절한다.

- **충족** · 회사 스키마별 한도와 WEB·MOBILE 한도, 공통값 대체, 기존 접속 교체와 신규 거절을 검사한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultLoginInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLoginInterService.java)
- 검사 · [CompanyLoginTest#commonLoginUsesCompanySpecificLimits](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java) · [CompanyLoginTest#browserRegistrationUsesCommonDeviceLimit](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java)

**REQ-020.2** LoginSessionInterService.close(sid)로 특정 기기를 종료하면 해당 SID의 다음 검증이 거부되고, 다른 회사와 기기의 집계는 유지된다.

- **충족** · MOBILE SID 종료 뒤 다음 검증을 거부하고 같은 계정 WEB과 다른 회사 접속 및 수를 유지한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultLoginSessionInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLoginSessionInterService.java)
- 검사 · [CompanyLoginTest#httpLoginReplacesPreviousSid](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java) · [LoginSessionExpirationTest](../../components/identity/application/src/test/java/com/nowone/login/inter/impl/LoginSessionExpirationTest.java) · [CompanyLoginTest#browserRegistrationUsesCommonDeviceLimit](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java)


<a id="req-021"></a>
## REQ-021 · 세션 시간 · 출시 · 충족

**REQ-021.1** Client의 `max_age`, `next_age`를 우선 사용하고 미설정 시 `login.max.age`, `login.next.age`를 사용해 초기 만료 시각을 설정한다. 유효한 요청에서 마지막 갱신 후 60초가 지나면 `nextExpiredTime`을 갱신하며 `maxExpiredTime`을 초과할 수 없다.

- **충족** · Client 우선과 미설정 시 공통값 적용, 마지막 갱신 59,999·60,000·60,001ms의 갱신 여부와 최대 시각 유지까지 검사한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultLoginInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLoginInterService.java)
- 검사 · [CompanyLoginTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java) · [DefaultLoginInterServiceTest#renewsAtSixtySeconds](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultLoginInterServiceTest.java) · [CompanyLoginTest#commonLoginRegistersBrowserConnection](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java) · [CompanyLoginTest#browserRegistrationUsesCommonDeviceLimit](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java)

**REQ-021.2** 자동 조회·임시 저장·잠금 유지 요청에도 동일한 자동 갱신 정책을 적용한다. 유휴 또는 최대 만료 시각에 도달하면 다음 접속을 거부하고 해당 SID를 종료한다.

- **충족** · 같은 필터에 자동 조회·임시 저장·잠금 유지 경로를 전달해 60초 갱신과 최대 상한, 두 만료 시각의 접근 거절과 SID 종료를 확인했다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-login-application](../ref/now-login.md#now-login-application)
- 구현 · [DefaultLoginInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLoginInterService.java) · [DefaultLoginInUserService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginInUserService.java) · [SecurityConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java)
- 검사 · [LoginSessionExpirationTest](../../components/identity/application/src/test/java/com/nowone/login/inter/impl/LoginSessionExpirationTest.java) · [CompanyLoginTest#commonLoginRegistersBrowserConnection](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java) · [AccountBoundariesTest#appliesSessionLimitsToBackgroundRequests](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccountBoundariesTest.java)


<a id="req-022"></a>
## REQ-022 · 비밀번호 · 출시 · 충족

**REQ-022.1** 사용자 변경과 관리자 직접 입력에 플랫폼·회사·계정 유형 정책을 적용한다. `fixed`·`random`은 생성기가 강도를 책임진다.

- **충족** · 직접 입력의 회사별 정책과 자동 생성 분기를 비교한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-login-graphql](../ref/now-login.md#now-login-graphql)
- 구현 · [DefaultPasswordInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultPasswordInterService.java) · [DefaultLoginUserInfoGqlService](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlService.java)
- 검사 · [PasswordPolicyIntegrationTest#appliesPlatformAndTargetCompanyPoliciesBeforeDatabaseWrite](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/PasswordPolicyIntegrationTest.java) · [DefaultLoginUserInfoGqlServiceTest#skipsValidationForGeneratedPasswords](../../components/identity/graphql/src/test/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlServiceTest.java)

**REQ-022.2** 직접 입력이 정책을 위반하면 기존 해시를 유지한다. 자동 초기화는 계정과 회사를 확인하고 생성값을 정책 검사 없이 인코딩해 저장한다.

- **충족** · 잘못된 직접 입력 전에 거부하고 생성된 비밀번호는 별도 경로로 저장한다.
- 모듈과 직접·간접 소비자 · [now-login-graphql](../ref/now-login.md#now-login-graphql)
- 구현 · [DefaultLoginUserInfoGqlService](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlService.java)
- 검사 · [PasswordPolicyIntegrationTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/PasswordPolicyIntegrationTest.java) · [DefaultLoginUserInfoGqlServiceTest#validatesExplicitPasswordRegardlessOfMethod](../../components/identity/graphql/src/test/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlServiceTest.java)


<a id="req-023"></a>
## REQ-023 · 잠금 · 출시 · 충족

**REQ-023.1** 두 사유로 잠근 계정에서 하나만 해제하면 로그인할 수 없다.

- **충족** · HR 접근과 계정 잠금 한 가지씩 해제하는 순서에서 보호를 유지한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultAuthInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java)
- 검사 · [HrLoginAccessTest#eachRestrictionMustBeReleasedIndependently](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/HrLoginAccessTest.java)

**REQ-023.2** 남은 사유의 해제 조건까지 충족하고 다른 제한이 없을 때만 로그인이 성공한다.

- **충족** · 남은 잠금 조건을 모두 해제해야 접근할 수 있다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultAuthInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultAuthInterService.java)
- 검사 · [HrLoginAccessTest#eachRestrictionMustBeReleasedIndependently](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/HrLoginAccessTest.java)


<a id="req-024"></a>
## REQ-024 · MFA 기본 연동 인터페이스 · 후속 · 충족

- **충족** · 기존 TwoFactorInterService를 자체 업무와 Spring Security 소비자가 함께 사용한다. 계약 모듈의 독립 호출, 생성자 주입, 입력 누락과 검증 거절을 시험했다. 실제 인증 연동은 제외한다.
- 모듈과 직접·간접 소비자 · [common](../ref/now-inter.md#common) · [common-impl](../ref/now-inter.md#common-impl) · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [TwoFactorInterService](../../adapters/integration/common/src/main/java/com/nowone/common/inter/TwoFactorInterService.java) · [SecurityAuthenticationProvider](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java) · [SecurityConfig.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java) · [AlwaysTrueTwoFactorInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/AlwaysTrueTwoFactorInterService.java)
- 검사 · [TwoFactorInterServiceTest](../../adapters/integration/common/src/test/java/com/nowone/common/inter/TwoFactorInterServiceTest.java) · [SecurityMfaTest](../../adapters/integration/security-impl/src/test/java/com/nowone/web/mvc/spring/security/SecurityMfaTest.java) · [AuthenticationBoundaryTest](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/AuthenticationBoundaryTest.java) · [CompanyLoginTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyLoginTest.java)


<a id="req-025"></a>
## REQ-025 · 감사 · 출시 · 충족

**REQ-025.1** 접속·로그인·업무 변경·연계 이벤트를 구분해 공통 감사 항목과 업무별 추가 정보를 추적한다.

- **충족** · 접속 거절, 로그인, 업무, 연계 기록의 유형과 요청·세션 식별자를 확인했다. 로그인 확장값이 비어 있을 때만 요청 ID와 순번을 넣는다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cms-api](../ref/now-cms.md#now-cms-api) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [DefaultHttpLoginSuccessService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultHttpLoginSuccessService.java) · [DefaultEventHistoryService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java) · [DefaultLogDataInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLogDataInterService.java) · [CmsWebhookEvent](../../components/content/api/src/main/java/com/nowone/cms/cmm/dto/CmsWebhookEvent.java) · [SecurityConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java)
- 검사 · [DefaultLoginHistoryTest](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/http/action/impl/DefaultLoginHistoryTest.java) · [RegisteredEventListenerHistoryTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerHistoryTest.java) · [DefaultEventHistoryServiceTest#correlatesLoginBusinessAndIntegration](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultEventHistoryServiceTest.java) · [AccessDecisionBoundaryTest#deniesWhenMandatoryAuditFails](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccessDecisionBoundaryTest.java)

**REQ-025.2** 특정 이력만 읽을 수 있는 사용자가 다른 기록을 직접 요청해도 내용이 보이지 않는다.

- **충족** · 실제 관리자 GraphQL에서 변경 이력만 허용된 주체가 로그인 이력 직접 조회와 복원을 요청하면 ACCESS_DENIED로 거절되고 응답에 원문이 없다.
- 모듈과 직접·간접 소비자 · [now-am-application](../ref/now-am.md#now-am-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql)
- 구현 · [ShareHistoryQueryGqlController](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/controller/ShareHistoryQueryGqlController.java) · [GqlAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java)
- 검사 · [AmAuthorizationWiringTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java) · [AmAuthorizationWiringTest#separatesHistoryReadersAndRestoration](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java) · [GqlAmAccessCheckerTest#deniesUndeclaredAndUnassignedOperations](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/GqlAmAccessCheckerTest.java) · [ProtectedHistoryAccessTest#deniesOtherHistoryAndRollbackWithoutMutation](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ProtectedHistoryAccessTest.java)


<a id="req-026"></a>
## REQ-026 · 감사 실패 · 출시 · 충족

**REQ-026.1** 감사 저장 실패를 재현한다. MANDATORY는 업무 변경을 취소하고 접근 차단은 유지한다.

- **충족** · 필수 감사 실패 시 ID 해제·가입과 설정 변경을 취소한다. 거부 감사 저장이 실패해도 접근 차단을 유지한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DefaultRetiredAccountRegistrationInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultRetiredAccountRegistrationInterService.java) · [ShareConfigAudit](../../components/reference/application/src/main/java/com/nowone/share/service/event/ShareConfigAudit.java) · [SecurityConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java)
- 검사 · [SnsSignupTransactionTest#auditFailureRollsBackIdReleaseAndNewAccount](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/SnsSignupTransactionTest.java) · [ShareModelCacheIntegrationTest#rollsBackConfigurationOnMandatoryAuditFailure](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java) · [AccessDecisionBoundaryTest#deniesWhenMandatoryAuditFails](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccessDecisionBoundaryTest.java)

**REQ-026.2** IMPORTANT는 내구성 있는 대체 기록, NORMAL은 재시도, OPTIONAL은 로그를 확인한다.

- **충족** · 설정 변경 감사 장애에서 중요 사건의 대체 파일 강제 기록, 일반 사건 재시도, 선택 사건의 비밀값 없는 경고를 검사한다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [HrGroupUserHistoryRecorder](../../components/organization/application/src/main/java/com/nowone/hr/service/event/HrGroupUserHistoryRecorder.java) · [ShareConfigAudit](../../components/reference/application/src/main/java/com/nowone/share/service/event/ShareConfigAudit.java)
- 검사 · [HrGroupUserHistoryRecorderTest#retriesOnceAfterTransientFailure](../../components/organization/application/src/test/java/com/nowone/hr/service/event/HrGroupUserHistoryRecorderTest.java) · [ShareModelCacheIntegrationTest#routesAuditFailureByImportance](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)


<a id="req-027"></a>
## REQ-027 · 보존 · 후속 · 충족

- **충족** · 감사 이력의 이벤트 시각과 임시 첨부의 등록 시각을 회사·업무별 보존 기간과 비교한다. 만료 후 보관·익명화·파기 후보만 모의 판정하며 유효한 보존 명령과 초안 참조를 제외한다. H2에서 명령 발효·해제와 원본 보존을 검증했다.
- 모듈과 직접·간접 소비자 · [now-cm-data](../ref/now-cm.md#now-cm-data) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [now-flm-persistence-jpa](../ref/now-flm.md#now-flm-persistence-jpa) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [RetentionPolicy](../../platform/data/model/src/main/java/com/nowone/cm/data/retention/RetentionPolicy.java) · [DefaultShareHistoryService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java) · [DefaultFlmTemporaryCleanup](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmTemporaryCleanup.java) · [FlmFileItemJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileItemJPAdapterRepository.java)
- 검사 · [RetentionPolicyTest](../../platform/data/model/src/test/java/com/nowone/cm/data/retention/RetentionPolicyTest.java) · [ShareHistoryRollbackIntegrationTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareHistoryRollbackIntegrationTest.java) · [CmsAttachmentNoticeIntegrationTest#previewsTemporaryRetention](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java)


<a id="req-028"></a>
## REQ-028 · 삭제 · 출시 · 충족

**REQ-028.1** 대상 업무에 지정된 삭제 방식으로 처리한 뒤 목록·상세·보존 데이터를 비교한다.

- **충족** · 퇴직 시 이력과 연결을 보존한다. 프로필 해제는 목록에서 제외하고 비활성 행의 계정 FK와 기존 역할을 보존한다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [DefaultHrUserService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java) · [DefaultHrUserMetaService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java)
- 검사 · [HrUserLifecycleIntegrationTest#resignPreservesHistory](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [HrUserLifecycleIntegrationTest#rejectsDeletionOfExistingUser](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [AccountBoundariesTest#separatesRolesForProfilesOfOnePerson](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccountBoundariesTest.java)

**REQ-028.2** 허용하지 않은 물리 삭제는 거부한다. 익명화 대상은 원문이 남지 않고 복원 허용 여부가 정책과 맞는다.

- **충족** · 물리 삭제를 거절하고 PERSON_OID 연결의 식별값·표시명은 삭제 시 치환한다. 이력에는 원문을 남기지 않고 재활성화를 차단한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [DefaultHrUserService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java) · [DefaultHrUserMetaService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java) · [HistoryPayload](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/HistoryPayload.java)
- 검사 · [HrUserLifecycleIntegrationTest#rejectsRepositoryDeletion](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [HrUserLifecycleIntegrationTest#preservesReferencesOnRejectedDeletion](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [AccountBoundariesTest#separatesRolesForProfilesOfOnePerson](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AccountBoundariesTest.java) · [DefaultEventHistoryServiceTest#excludesPersonLinkFromHistory](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultEventHistoryServiceTest.java)


<a id="req-029"></a>
## REQ-029 · 영구 삭제 · 후속 · 충족

- **충족** · 임시 첨부 정리에서 자동·예약·승인·이중 승인·보류를 선택하고 회사·보존 명령·권한과 승인자를 파기 직전에 다시 확인한다. 보류와 파기 결과를 감사한다.
- 모듈과 직접·간접 소비자 · [now-cm-data](../ref/now-cm.md#now-cm-data) · [now-flm-api](../ref/now-flm.md#now-flm-api) · [now-flm-application](../ref/now-flm.md#now-flm-application)
- 구현 · [AttachmentDestruction](../../components/file/api/src/main/java/com/nowone/flm/service/AttachmentDestruction.java) · [DefaultFlmTemporaryCleanup](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmTemporaryCleanup.java) · [RetentionPolicy](../../platform/data/model/src/main/java/com/nowone/cm/data/retention/RetentionPolicy.java)
- 검사 · [CmsAttachmentNoticeIntegrationTest](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java)


<a id="req-030"></a>
## REQ-030 · 이력 복원 · 출시 · 충족

**REQ-030.1** ShareHistory에서 수정 전후 버전과 차이를 조회하고 허용된 버전으로 복원한다.

- **충족** · 이력 상세에서 이전·현재 버전과 변경 필드를 표시한다. 최신 HR 수정의 원본 검증 후 복원을 발행하고 커밋 후 HR 반영을 확인한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql)
- 구현 · [DefaultShareHistoryService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java) · [DefaultRollbackEventInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultRollbackEventInterService.java) · [ShareHistoryQueryGqlController](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/controller/ShareHistoryQueryGqlController.java) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [DefaultShareHistoryServiceTest#rollbackUsesCurrentRequestAndHashesTheNewEvent](../../components/reference/application/src/test/java/com/nowone/share/service/impl/DefaultShareHistoryServiceTest.java) · [DefaultShareHistoryServiceTest#reportsChangedFieldsWithoutValues](../../components/reference/application/src/test/java/com/nowone/share/service/impl/DefaultShareHistoryServiceTest.java) · [RegisteredEventListenerRollbackTest#restoresUserAfterHistoryCommit](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerRollbackTest.java) · [browser.mjs](../../ui/runtime/test/browser.mjs) · [ProtectedHistoryAccessTest#deniesOtherHistoryAndRollbackWithoutMutation](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ProtectedHistoryAccessTest.java)

**REQ-030.2** 기존 이력을 덮지 않고 새 버전이 생긴다. 복원 권한이 없으면 데이터와 이력이 바뀌지 않는다.

- **충족** · 직접 수정·삭제·위조 추가와 미인가 복원을 거절하고 변경 전후 데이터를 비교했다. 허용된 복원은 기존 기록을 보존하고 새 버전을 만든다.
- 모듈과 직접·간접 소비자 · [now-am-application](../ref/now-am.md#now-am-application) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareHistoryService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java) · [GqlAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java) · [ShareHistoryJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java) · [DefaultShareHistoryGqlService](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/service/impl/DefaultShareHistoryGqlService.java)
- 검사 · [ShareHistoryRollbackIntegrationTest#rollbackPersistsDistinctRequestKeysAndChecksums](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareHistoryRollbackIntegrationTest.java) · [DefaultShareHistoryServiceTest#rejectsRepeatedRollbackBeforeAllocatingSequence](../../components/reference/application/src/test/java/com/nowone/share/service/impl/DefaultShareHistoryServiceTest.java) · [AmAuthorizationWiringTest#separatesHistoryReadersAndRestoration](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java) · [DefaultShareHistoryServiceTest#refusesEditingOrDeletingAuditRecords](../../components/reference/application/src/test/java/com/nowone/share/service/impl/DefaultShareHistoryServiceTest.java) · [ProtectedHistoryAccessTest#deniesOtherHistoryAndRollbackWithoutMutation](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ProtectedHistoryAccessTest.java)


<a id="req-031"></a>
## REQ-031 · 기록 수준 · 출시 · 충족

**REQ-031.1** 기본 스냅샷과 NONE·SUMMARY·DIFF·HYBRID 설정에서 같은 변경을 수행해 저장된 상세 수준을 비교한다.

- **충족** · 같은 이벤트를 대상으로 기본 스냅샷과 NONE·SUMMARY·DIFF·HYBRID의 저장 유무와 상세 수준을 비교했다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultEventHistoryService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java) · [HistoryPayload](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/HistoryPayload.java)
- 검사 · [DefaultEventHistoryServiceTest#savesSerializedBeforeAndAfterDtosForEdit](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultEventHistoryServiceTest.java) · [DefaultEventHistoryServiceTest#appliesHistoryDetailByTarget](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultEventHistoryServiceTest.java)

**REQ-031.2** 원본 재구성이 불가능한 기록은 복원 불가로 표시하고 직접 복원 요청도 차단한다.

- **충족** · 원본이 빠진 이력에 복원 불가를 표시하고 직접 복원 시 저장과 발행을 거절한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DefaultRollbackEventInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultRollbackEventInterService.java) · [HistoryPayload](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/HistoryPayload.java) · [DefaultShareHistoryService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java)
- 검사 · [DefaultShareHistoryServiceTest#rejectsUnsupportedTargetBeforeInsert](../../components/reference/application/src/test/java/com/nowone/share/service/impl/DefaultShareHistoryServiceTest.java) · [DefaultShareHistoryServiceTest#rejectsIncompleteSnapshot](../../components/reference/application/src/test/java/com/nowone/share/service/impl/DefaultShareHistoryServiceTest.java) · [DefaultEventHistoryServiceTest#omitsRestrictedHistoryValues](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultEventHistoryServiceTest.java) · [DefaultEventHistoryServiceTest#appliesHistoryDetailByTarget](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultEventHistoryServiceTest.java) · [RegisteredEventListenerRollbackTest#rejectsInvalidBefore](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/event/RegisteredEventListenerRollbackTest.java)


<a id="req-032"></a>
## REQ-032 · 정보 등급 · 출시 · 충족

**REQ-032.1** 다섯 등급의 표본 필드로 역할별 노출·마스킹·암호화·검색·이력·AI 전달 결과를 정책표와 비교한다.

- **충족** · 다섯 등급 표본의 역할·표시 정책, 실제 저장 보호기 적용과 복호화, 연락처 동등 해시 검색, 이력·AI로 전달되는 필드를 대조했다. 수신자는 로컬 대역이다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-cmm](../ref/now-cm.md#now-cm-cmm) · [now-hr-persistence-jpa](../ref/now-hr.md#now-hr-persistence-jpa)
- 구현 · [HrUserJPAdapterRepository](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java) · [FieldGrade](../../platform/core/base/src/main/java/com/nowone/cm/constant/FieldGrade.java) · [GraphQlFieldPolicy](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicy.java)
- 검사 · [HrUserLifecycleIntegrationTest#retryMaskedWorkEmail](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [FieldGradeTest#checksGradeMatrix](../../platform/core/base/src/test/java/com/nowone/cm/constant/FieldGradeTest.java) · [GraphQlFieldPolicyTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicyTest.java) · [HrUserLifecycleIntegrationTest#findsUserByNormalizedContact](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [HrUserLifecycleIntegrationTest#rejectsProtectedSearchColumns](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [FieldGradeTest#restrictsOutboundCopies](../../platform/core/base/src/test/java/com/nowone/cm/constant/FieldGradeTest.java) · [StaticKeyCryptorIvContractTest#protectsStoredFieldsByGrade](../../platform/security/crypto-bc/src/test/java/com/nowone/cm/crypto/StaticKeyCryptorIvContractTest.java)

**REQ-032.2** 제한된 원문이 로그·오류 응답·이력·허용되지 않은 전달 경로에 남지 않는다.

- **충족** · 제한 필드의 인증 객체 문자열·오류·감사 원문·관리자 조회와 검색 노출을 차단했다. AI 수신 사본과 H2 웹훅 예약·기존 건 재전송의 차단을 로컬 포트로 검증했다. 실외부 발송은 하지 않았다.
- 모듈과 직접·간접 소비자 · [common](../ref/now-inter.md#common) · [common-impl](../ref/now-inter.md#common-impl) · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-cmm](../ref/now-cm.md#now-cm-cmm) · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-login-api](../ref/now-login.md#now-login-api) · [now-login-persistence-jpa](../ref/now-login.md#now-login-persistence-jpa) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DefaultShareHistoryService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java) · [HistoryPayload](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/HistoryPayload.java) · [FieldGrade](../../platform/core/base/src/main/java/com/nowone/cm/constant/FieldGrade.java) · [GraphQlFieldPolicy](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicy.java) · [AuthCheck](../../adapters/integration/common/src/main/java/com/nowone/common/dto/AuthCheck.java) · [LoginUserInfo](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginUserInfo.java) · [DefaultCmsWebhookEventService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsWebhookEventService.java) · [LoginUserInfoJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginUserInfoJPAdapterRepository.java)
- 검사 · [DefaultShareHistoryServiceTest#logsPublicationFailureWithoutUserData](../../components/reference/application/src/test/java/com/nowone/share/service/impl/DefaultShareHistoryServiceTest.java) · [DefaultEventHistoryServiceTest#omitsRestrictedHistoryValues](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultEventHistoryServiceTest.java) · [DefaultEventHistoryServiceTest#omitsDeliveryAndCredentials](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/DefaultEventHistoryServiceTest.java) · [HrLoginAccessTest#preventsAuthenticationLogDisclosure](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/HrLoginAccessTest.java) · [HrLoginAccessTest#hidesStoredAccountCredentials](../../adapters/integration/common-impl/src/test/java/com/nowone/common/service/impl/HrLoginAccessTest.java) · [GraphQlDataFetcherExceptionResolverContractTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/exception/GraphQlDataFetcherExceptionResolverContractTest.java) · [GraphQlFieldPolicyTest#protectsAccountCredentialsBeforeRoleChecks](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicyTest.java) · [ProtectedHistoryAccessTest#deniesOtherHistoryAndRollbackWithoutMutation](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ProtectedHistoryAccessTest.java) · [FieldGradeTest#restrictsOutboundCopies](../../platform/core/base/src/test/java/com/nowone/cm/constant/FieldGradeTest.java) · [CmsWebhookDeliveryIntegrationTest#preventsPrivateFieldsAtEnqueueAndDelivery](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsWebhookDeliveryIntegrationTest.java)


<a id="req-033"></a>
## REQ-033 · 정의 원본 · 출시 · 충족

**REQ-033.1** 표본 필드의 구조·의미·업무 규칙·표현·환경값이 각각 DBML·메타데이터·Java·화면·설정에서 결정된다.

- **충족** · grid.page-size 표본으로 저장 구조, 범위·기본값, Java 검증, 화면 편집, 회사별 변경값이 각 원본에서 결정됨을 확인했다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [hr.dbml](../../database/dbml/hr.dbml) · [HrUserValidator](../../components/organization/application/src/main/java/com/nowone/hr/service/validator/HrUserValidator.java) · [screens.json](../../ui/runtime/src/data/screens.json) · [share.dbml](../../database/dbml/share.dbml) · [config.json](../../components/reference/application/src/main/resources/META-INF/now/config.json) · [ShareSetting](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareSetting.java) · [fields.json](../../ui/runtime/src/data/fields.json) · [settings.ts](../../ui/runtime/src/domain/settings.ts) · [settings.ts](../../ui/runtime/tools/settings.ts)
- 검사 · [DbmlGenerationTest#mapsColumnsFromDbml](../../tools/ai/src/test/java/com/nowone/cm/gen/DbmlGenerationTest.java) · [settings.test.ts](../../ui/runtime/test/settings.test.ts) · [ShareSettingsIntegrationTest#readsModuleAndCompanyValues](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareSettingsIntegrationTest.java)

**REQ-033.2** 동일 제약을 여러 번 입력하지 않아도 화면과 서버가 일치한다. 충돌하는 정의를 검증에서 식별한다.

- **충족** · 서버가 전달한 범위로 화면 검증을 수행하고 DBML 길이·편집 제약·기본값·중복 키 충돌을 검출한다.
- 모듈과 직접·간접 소비자 · [now-cm-gen](../ref/now-misc.md#now-cm-gen) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DbmlParser](../../tools/ai/src/main/java/com/nowone/cm/gen/dbml/DbmlParser.java) · [share.dbml](../../database/dbml/share.dbml) · [config.json](../../components/reference/application/src/main/resources/META-INF/now/config.json) · [ShareSetting](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareSetting.java) · [fields.json](../../ui/runtime/src/data/fields.json) · [settings.ts](../../ui/runtime/src/domain/settings.ts) · [settings.ts](../../ui/runtime/tools/settings.ts)
- 검사 · [DbmlGenerationTest#keepsNonStringColumnConstraints](../../tools/ai/src/test/java/com/nowone/cm/gen/DbmlGenerationTest.java) · [settings.test.ts](../../ui/runtime/test/settings.test.ts) · [ShareModelCacheIntegrationTest#refusesInvalidTypedOverride](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)


<a id="req-034"></a>
## REQ-034 · 사용자 필드 · 후속 · 충족

- **충족** · 사용자·그룹 메타에 회사와 스키마별 허용 목록을 적용했다. 검토된 X_OFFICE는 기존 값을 그대로 읽는 정적 Workplace 모델로 전환할 수 있다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [HrFields](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrFields.java) · [DefaultHrGroupMetaService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupMetaService.java) · [DefaultHrUserMetaService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserMetaService.java) · [relations.ts](../../ui/runtime/src/domain/relations.ts)
- 검사 · [DefaultHrUserMetaServiceTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/DefaultHrUserMetaServiceTest.java) · [DefaultHrGroupMetaServiceTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupMetaServiceTest.java) · [HrMetaRemovalIntegrationTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrMetaRemovalIntegrationTest.java)


<a id="req-035"></a>
## REQ-035 · 필드 변경 · 후속 · 충족

- **충족** · HR 확장 필드의 추가·유형 변경·논리 삭제를 공통 결재함에 연결했다. 기준 버전과 저장 건수를 고정하고 폼·검색·이력 영향을 표시한다. 반영 전에 권한과 값 호환성을 다시 확인한다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-hr-approval](../ref/now-hr.md#now-hr-approval)
- 구현 · [HrFieldAction](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrFieldAction.java) · [HrFieldChangeEntity](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrFieldChangeEntity.java) · [HrFields](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrFields.java) · [HrFieldController](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrFieldController.java)
- 검사 · [HrAliasApprovalIntegrationTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) · [HrMetaRemovalIntegrationTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrMetaRemovalIntegrationTest.java)


<a id="req-036"></a>
## REQ-036 · 동적 모델 · 제외 · 해당 없음

- **해당 없음** · 동적 모델은 철회했다. 런타임에 업무를 정의하고 저장하는 모듈은 없고 선택 모듈은 의존성 설정과 Spring 빈 조립으로 구성한다.
- 모듈과 직접·간접 소비자 · [now-cm-gen](../ref/now-misc.md#now-cm-gen) · [now-cm-scheduler](../ref/now-cm.md#now-cm-scheduler)
- 검토 근거 · [SourceGenMain](../../tools/ai/src/main/java/com/nowone/cm/gen/source/SourceGenMain.java) · [EmbeddedScheduler](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/EmbeddedScheduler.java)


<a id="req-037"></a>
## REQ-037 · 생성 경계 · 출시 · 충족

**REQ-037.1** 빈 대상에 최초 생성한 업무를 수정한 뒤 동일 대상으로 재요청하면 충돌이 표시된다.

- **충족** · 기존 파일을 수정한 다음 같은 출력으로 요청하면 기록 전에 충돌을 거절한다.
- 모듈과 직접·간접 소비자 · [now-cm-gen](../ref/now-misc.md#now-cm-gen)
- 구현 · [OutputPlan](../../tools/ai/src/main/java/com/nowone/cm/gen/OutputPlan.java)
- 검사 · [ProjectGenerationTest#generatesOnlyRequestedLayers](../../tools/ai/src/test/java/com/nowone/cm/gen/ProjectGenerationTest.java) · [DbmlGenerationTest#detectsConflictsBeforeWriting](../../tools/ai/src/test/java/com/nowone/cm/gen/DbmlGenerationTest.java)

**REQ-037.2** 수정한 코드와 테스트의 내용이 보존되고 일반 빌드 전후에도 바뀌지 않는다.

- **충족** · 선택 범위별로 업무 DTO와 예제를 수정하고 재생성 거절 뒤 다시 컴파일·호출한다. 각 단계 전후 모든 출력 경로와 내용을 비교한다.
- 모듈과 직접·간접 소비자 · [now-cm-gen](../ref/now-misc.md#now-cm-gen)
- 구현 · [OutputPlan](../../tools/ai/src/main/java/com/nowone/cm/gen/OutputPlan.java) · [build.gradle](../../tools/ai/build.gradle)
- 검사 · [ProjectGenerationTest#generatesOnlyRequestedLayers](../../tools/ai/src/test/java/com/nowone/cm/gen/ProjectGenerationTest.java)


<a id="req-038"></a>
## REQ-038 · 생성 범위 · 출시 · 충족

**REQ-038.1** MODEL·PERSISTENCE·SERVICE·API·FULL별로 지정한 계층만 생성하고 예제와 테스트를 실행한다.

- **충족** · 다섯 범위를 임시로 생성하고 선택 계층을 비교한 뒤 예제 테스트를 컴파일해 실행한다.
- 모듈과 직접·간접 소비자 · [now-cm-gen](../ref/now-misc.md#now-cm-gen)
- 구현 · [GenerationScope](../../tools/ai/src/main/java/com/nowone/cm/gen/source/GenerationScope.java) · [SourceGenMain](../../tools/ai/src/main/java/com/nowone/cm/gen/source/SourceGenMain.java)
- 검사 · [ProjectGenerationTest#generatesOnlyRequestedLayers](../../tools/ai/src/test/java/com/nowone/cm/gen/ProjectGenerationTest.java)

**REQ-038.2** 선택 범위별 문서와 기계 판독 결과에서 생성 파일·누락 제약을 확인하고 제외 계층이 바뀌지 않는다.

- **충족** · 범위별 명세와 경고 및 실제 파일 경로를 비교하고 모호한 선택을 거절한다.
- 모듈과 직접·간접 소비자 · [now-cm-gen](../ref/now-misc.md#now-cm-gen)
- 구현 · [GenerationScope](../../tools/ai/src/main/java/com/nowone/cm/gen/source/GenerationScope.java) · [OutputPlan](../../tools/ai/src/main/java/com/nowone/cm/gen/OutputPlan.java)
- 검사 · [ProjectGenerationTest#generatesOnlyRequestedLayers](../../tools/ai/src/test/java/com/nowone/cm/gen/ProjectGenerationTest.java) · [ProjectGenerationTest#rejectsAmbiguousScope](../../tools/ai/src/test/java/com/nowone/cm/gen/ProjectGenerationTest.java)


<a id="req-039"></a>
## REQ-039 · 자동 검증 · 출시 · 충족

**REQ-039.1** 생성 미리보기에서 대상 파일과 누락 제약을 보여 주고 파일을 쓰지 않는다.

- **충족** · 미리보기에서 경로와 별도 제약 경고를 계산하고 출력 폴더 생성을 방지한다.
- 모듈과 직접·간접 소비자 · [now-cm-gen](../ref/now-misc.md#now-cm-gen)
- 구현 · [SourceGenMain](../../tools/ai/src/main/java/com/nowone/cm/gen/source/SourceGenMain.java) · [DbmlParser](../../tools/ai/src/main/java/com/nowone/cm/gen/dbml/DbmlParser.java) · [OutputPlan](../../tools/ai/src/main/java/com/nowone/cm/gen/OutputPlan.java)
- 검사 · [DbmlGenerationTest#previewsEveryDomainWithoutWriting](../../tools/ai/src/test/java/com/nowone/cm/gen/DbmlGenerationTest.java) · [ProjectGenerationTest#generatesOnlyRequestedLayers](../../tools/ai/src/test/java/com/nowone/cm/gen/ProjectGenerationTest.java)

**REQ-039.2** 일반 빌드·테스트 전후 업무 소스가 동일하다. 승인한 생성·AI 수정 범위 밖의 변경이 없다.

- **충족** · 임시 출력 전체의 경로와 내용을 재컴파일·테스트 전후 대조했다. 생성 태스크 없는 일반 assemble과 표적 테스트 전후 업무 소스 1,968개 파일의 차이도 없었다.
- 모듈과 직접·간접 소비자 · [now-cm-gen](../ref/now-misc.md#now-cm-gen)
- 구현 · [build.gradle](../../tools/ai/build.gradle) · [OutputPlan](../../tools/ai/src/main/java/com/nowone/cm/gen/OutputPlan.java)
- 검사 · [DbmlGenerationTest#detectsConflictsBeforeWriting](../../tools/ai/src/test/java/com/nowone/cm/gen/DbmlGenerationTest.java) · [ProjectGenerationTest#generatesOnlyRequestedLayers](../../tools/ai/src/test/java/com/nowone/cm/gen/ProjectGenerationTest.java)


<a id="req-040"></a>
## REQ-040 · CMS · 출시 · 충족

**REQ-040.1** CMS 기능별 재사용·보완·재구축·폐기 근거를 확인하고 편집자와 방문자가 같은 URL에서 초안·검토·발행을 비교한다.

- **충족** · 기존 라우트·검토 재사용과 복원 보완 근거를 명시했다. 같은 경로로 해석한 공개 본문과 편집 권한으로 조회한 작업본을 초안·검토·재발행 시점마다 비교했다.
- 모듈과 직접·간접 소비자 · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [DefaultCmsRouteService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsRouteService.java) · [business.md](../design/business.md)
- 검사 · [CmsContentGraphQlContractTest](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsContentGraphQlContractTest.java) · [CmsContentTransactionIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsContentTransactionIntegrationTest.java) · [CmsContentTransactionIntegrationTest#preservesPublicRouteUntilApprovalAndRestoresAsDraft](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsContentTransactionIntegrationTest.java)

**REQ-040.2** 발행 전은 종전 공개본, 발행 후는 새 공개본이다. 중복 발행은 한 번만 반영되고 복원 시 새 리비전과 기존 이력이 남는다.

- **충족** · 과거 리비전을 새 초안으로 복원하고 기존 공개본을 유지한 뒤 재승인한다. Chromium에서도 콘텐츠 편집 뒤 오래된 버전의 복원을 거절하고 첫 제목을 새 작업 리비전으로 복원해 재조회했다.
- 모듈과 직접·간접 소비자 · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-cms-graphql](../ref/now-cms.md#now-cms-graphql)
- 구현 · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [CmsContentMutationGqlController](../../components/content/graphql/src/main/java/com/nowone/cms/graphql/controller/CmsContentMutationGqlController.java)
- 검사 · [CmsContentTransactionIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsContentTransactionIntegrationTest.java) · [CmsContentTransactionIntegrationTest#preservesPublicRouteUntilApprovalAndRestoresAsDraft](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsContentTransactionIntegrationTest.java) · [CmsContentGraphQlContractTest](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsContentGraphQlContractTest.java) · [A2uiBrowserTest#exercisesAdminPagesInIsolatedBrowser](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) · [crud-cms.cjs](../../ui/runtime/test/js/crud-cms.cjs) · [restore-cms.graphql](../../tools/verification/test/restore-cms.graphql)


<a id="req-041"></a>
## REQ-041 · 화면 기술 · 출시 · 충족

**REQ-041.1** AI 서비스를 끈 상태에서 반응형 A2UI 목록을 조회하고 상세를 수정·저장·재조회한다.

- **충족** · 서버의 H2 업무 화면에서 AI 서비스를 요구하지 않고 수정과 재조회를 검증한다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [api.ts](../../ui/runtime/src/network/api.ts)
- 검사 · [A2uiBrowserTest#exercisesAdminPagesInIsolatedBrowser](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java)

**REQ-041.2** 화면 폭을 줄여도 필수 동작에 접근할 수 있고 선택 렌더러나 AI 연결을 강제하지 않는다.

- **충족** · Chromium에서 같은 공통 코드 편집창을 1280→320→1280으로 전환하며 폼 재배치와 두 번의 저장을 확인했다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [nowjs.css](../../ui/runtime/src/styles/nowjs.css) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)


<a id="req-042"></a>
## REQ-042 · Studio · 출시 · 충족

**REQ-042.1** 시각 편집과 JSON 편집에서 같은 화면을 저장·미리보기·게시한다. AI 입력을 켜면 같은 검증을 거친다.

- **충족** · 시각 제목 편집·JSON 편집·선택 AI 제안 JSON이 공통 검증과 저장·미리보기·게시를 거친다. 생성 호출은 기존 CLI에서 수행한다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [Saved.tsx](../../ui/runtime/src/domain/Saved.tsx) · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [studio.ts](../../ui/runtime/src/domain/studio.ts) · [studioCompiler.ts](../../ui/runtime/src/domain/studioCompiler.ts) · [DefaultA2uiPageCatalog](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java)
- 검사 · [A2uiPageStoreTest#separatesDraftAndLiveVersions](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [A2uiBrowserTest#exercisesAdminPagesInIsolatedBrowser](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [A2uiSurfaceContractTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiSurfaceContractTest.java)

**REQ-042.2** 잘못된 정의를 어느 입력에서 넣어도 게시되지 않고 기존 공개 화면은 유지된다.

- **충족** · 각 입력 경로에서 잘못된 바인딩을 게시 전에 거부하고 기존 공개본은 유지했다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [DefaultA2uiPageCatalog](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java) · [Saved.tsx](../../ui/runtime/src/domain/Saved.tsx) · [studio.ts](../../ui/runtime/src/domain/studio.ts) · [studioCompiler.ts](../../ui/runtime/src/domain/studioCompiler.ts)
- 검사 · [A2uiPageStoreTest#rejectsUnsupportedToolbar](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [A2uiPageStoreTest#separatesDraftAndLiveVersions](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [A2uiSurfaceContractTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiSurfaceContractTest.java)


<a id="req-042-1"></a>
## REQ-042-1 · 표현 형식 · 출시 · 충족

**REQ-042-1.1** 표준 A2UI 1.0 JSON 표본과 지원하는 공식 Express 입력의 변환 결과를 저장 후 다시 열어 데이터·이벤트·렌더링을 비교한다.

- **충족** · 지원하는 공식 Express와 표준 JSON을 같은 Surface로 변환해 저장 후 다시 열었을 때의 데이터와 이벤트, 렌더링을 대조했다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [a2ui-admin.express.md](../../ui/catalog/a2ui-admin.express.md) · [a2ui-admin.catalog.json](../../ui/catalog/a2ui-admin.catalog.json) · [Saved.tsx](../../ui/runtime/src/domain/Saved.tsx) · [studio.ts](../../ui/runtime/src/domain/studio.ts) · [studioCompiler.ts](../../ui/runtime/src/domain/studioCompiler.ts) · [DefaultA2uiPageCatalog](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java)
- 검사 · [A2uiPageStoreTest#validatesIndependentPage](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [A2uiSurfaceContractTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiSurfaceContractTest.java)

**REQ-042-1.2** 호환되지 않는 입력은 거부하고 기존 정의를 보존한다. JSON만 검증했다면 Express 호환 판정은 보류한다.

- **충족** · 변환할 수 없는 입력과 변조한 바인딩을 거부하고 저장한 화면과 기존 공개본을 유지했다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [DefaultA2uiPageCatalog](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java) · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [Saved.tsx](../../ui/runtime/src/domain/Saved.tsx) · [studio.ts](../../ui/runtime/src/domain/studio.ts) · [studioCompiler.ts](../../ui/runtime/src/domain/studioCompiler.ts)
- 검사 · [A2uiPageStoreTest#validatesBindingReferences](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [A2uiSurfaceContractTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiSurfaceContractTest.java)


<a id="req-043"></a>
## REQ-043 · 동작 · 출시 · 충족

**REQ-043.1** 표준 이벤트와 functionCall이 등록된 Action 하나로 연결되고 권한 있는 요청만 실행된다.

- **충족** · 표준 event·functionCall을 등록된 Action으로 연결해 OID만 전달한다. 권한이 있는 역할 변경만 서버에서 허용한다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [Actions.tsx](../../ui/runtime/src/domain/Actions.tsx) · [DefaultA2uiPageCatalog](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java) · [catalog.ts](../../ui/runtime/src/domain/catalog.ts) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [api.ts](../../ui/runtime/src/network/api.ts)
- 검사 · [contracts.test.ts](../../ui/runtime/test/contracts.test.ts) · [A2uiPageControllerTest#preservesAccessDecisions](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageControllerTest.java) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [browser.mjs](../../ui/runtime/test/browser.mjs) · [AmGraphQLAuthorizationTest#unauthorizedUser_shouldBeDeniedForRoleMutation](../../components/authorization/graphql/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java) · [AmGraphQLAuthorizationTest#authorizedUser_shouldAccessRoleMutation](../../components/authorization/graphql/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java)

**REQ-043.2** 미등록 동작과 직접 보낸 무권한 요청이 업무 데이터를 변경하지 않는다.

- **충족** · 미등록 및 읽기 전용 쓰기를 거부하고 직접 보낸 무권한 GraphQL 역할 변경도 업무 호출 전에 거절한다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [DefaultA2uiPageCatalog](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java) · [api.ts](../../ui/runtime/src/network/api.ts) · [catalog.ts](../../ui/runtime/src/domain/catalog.ts) · [Panel.tsx](../../ui/runtime/src/Panel.tsx)
- 검사 · [A2uiPageStoreTest#rejectsUnsupportedToolbar](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [A2uiPageControllerTest#rejectsUnmappedPages](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageControllerTest.java) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [browser.mjs](../../ui/runtime/test/browser.mjs) · [AmGraphQLAuthorizationTest#unauthorizedUser_shouldBeDeniedForRoleMutation](../../components/authorization/graphql/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java) · [AmGraphQLAuthorizationTest#authorizedUser_shouldAccessRoleMutation](../../components/authorization/graphql/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java)


<a id="req-044"></a>
## REQ-044 · 데이터 · 출시 · 충족

**REQ-044.1** GraphQL 공급자의 모델 입력·결과를 화면에 연결한다. 선택 설치한 REST·맞춤 공급자도 같은 계약을 확인한다.

- **충족** · GraphQL·REST 및 사용자 지정 공급자의 모델 입력, 목록과 건수를 연결하고 등록 해제 동작을 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [api.ts](../../ui/runtime/src/network/api.ts) · [sources.json](../../ui/runtime/src/data/sources.json) · [providers.ts](../../ui/runtime/src/network/providers.ts) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [DefaultA2uiPageCatalog](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java)
- 검사 · [A2uiBrowserTest#exercisesAdminPagesInIsolatedBrowser](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) · [contracts.test.ts](../../ui/runtime/test/contracts.test.ts) · [providers.test.ts](../../ui/runtime/test/providers.test.ts) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [A2uiSurfaceContractTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiSurfaceContractTest.java)

**REQ-044.2** 잘못된 필드 연결은 오류로 확인할 수 있고 이전 검색 결과를 새 응답으로 표시하지 않는다.

- **충족** · 잘못된 연결은 검증에서 거절한다. 공급자의 응답 형식이 잘못되면 이전 결과를 지운다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [DefaultA2uiPageCatalog](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java) · [api.ts](../../ui/runtime/src/network/api.ts) · [providers.ts](../../ui/runtime/src/network/providers.ts) · [Panel.tsx](../../ui/runtime/src/Panel.tsx)
- 검사 · [A2uiPageStoreTest#validatesBindingReferences](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [providers.test.ts](../../ui/runtime/test/providers.test.ts) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [A2uiSurfaceContractTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiSurfaceContractTest.java)


<a id="req-045"></a>
## REQ-045 · 개인화 · 출시 · 충족

**REQ-045.1** 같은 표시 항목에 플랫폼·솔루션·회사·역할·개인 값을 차례로 적용해 허용한 최종값을 확인한다.

- **충족** · 플랫폼·솔루션·회사·역할·개인 순서로 허용한 표시 항목을 병합한다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [FileA2uiPageRepository](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/FileA2uiPageRepository.java) · [views.ts](../../ui/runtime/src/domain/views.ts) · [ViewSettings.tsx](../../ui/runtime/src/domain/ViewSettings.tsx) · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java)
- 검사 · [A2uiPageStoreTest#reopensPublishedRouteAndSeparatesCompanies](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [views.test.ts](../../ui/runtime/test/views.test.ts) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts)

**REQ-045.2** 개인 설정으로 숨겨진 권한 제한 필드를 요청해도 서버 응답에 원문이 나오지 않는다.

- **충족** · 개인 보기와 별칭 및 fragment를 사용해도 미승인 필드의 데이터 조회는 실행되지 않으며 허용한 역할만 원문을 읽는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [DefaultA2uiPageCatalog](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java) · [GraphQlFieldPolicy](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicy.java) · [GraphQlConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/GraphQlConfig.java) · [views.ts](../../ui/runtime/src/domain/views.ts)
- 검사 · [A2uiPageStoreTest#filtersCatalogPerUser](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [A2uiPageStoreTest#readsOnlyAuthorizedPublication](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [GraphQlFieldPolicyTest#doesNotCallRestrictedFetcherForAliasesOrFragments](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicyTest.java) · [views.test.ts](../../ui/runtime/test/views.test.ts)


<a id="req-046"></a>
## REQ-046 · 보기 · 출시 · 충족

**REQ-046.1** 표준·공유·역할·개인 보기를 전환하고 허용된 개인 변경을 저장한 뒤 원래 보기로 복귀한다.

- **충족** · 표준·공유·역할·개인 보기를 전환하고 개인 보기 저장과 초기화 후 복귀를 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [Saved.tsx](../../ui/runtime/src/domain/Saved.tsx) · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [views.ts](../../ui/runtime/src/domain/views.ts) · [ViewSettings.tsx](../../ui/runtime/src/domain/ViewSettings.tsx) · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java)
- 검사 · [A2uiPageStoreTest#restoresWithoutOverwritingHistory](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [views.test.ts](../../ui/runtime/test/views.test.ts) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts)

**REQ-046.2** 다른 사용자나 공용 보기의 설정은 변경되지 않는다.

- **충족** · 개인 쓰기 대상을 사용자·회사·앱·화면별로 분리해 다른 사용자와 공용 보기를 유지했다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [FileA2uiPageRepository](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/FileA2uiPageRepository.java) · [views.ts](../../ui/runtime/src/domain/views.ts) · [ViewSettings.tsx](../../ui/runtime/src/domain/ViewSettings.tsx) · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java)
- 검사 · [A2uiPageStoreTest#reopensPublishedRouteAndSeparatesCompanies](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [views.test.ts](../../ui/runtime/test/views.test.ts) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts)


<a id="req-047"></a>
## REQ-047 · 반응형 · 출시 · 충족

**REQ-047.1** 좁은 화면과 넓은 화면에서 같은 폼을 열면 너비에 맞게 재배치되고 입력과 저장이 가능하다.

- **충족** · 데스크톱과 모바일에서 같은 입력의 초기값과 열 배치, 저장 후 재진입 조회 결과를 대조했다.
- 구현 · [nowjs.css](../../ui/runtime/src/styles/nowjs.css) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs) · [A2uiBrowserTest#exercisesAdminPagesInIsolatedBrowser](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)

**REQ-047.2** 기기별 정의가 없는 환경은 기본 배치를 쓰며 전환 중 필수 입력값을 잃지 않는다.

- **충족** · 공통 코드 편집 중 화면 폭을 양방향으로 전환해도 작성 중 입력이 유지된다.
- 구현 · [nowjs.css](../../ui/runtime/src/styles/nowjs.css) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)


<a id="req-048"></a>
## REQ-048 · 디자인 · 출시 · 충족

**REQ-048.1** 공통 디자인 토큰에서 색상·글꼴·간격을 바꾸면 기존 UI 라이브러리와 A2UI에 지정한 값이 적용된다.

- **충족** · 공통 색·글꼴·간격 토큰을 바꾸고 Radix 편집창과 A2UI 패널의 실제 색과 글꼴, 폼 간격 변화를 확인했다.
- 구현 · [nowjs.css](../../ui/runtime/src/styles/nowjs.css) · [pages.css](../../ui/runtime/src/styles/pages.css) · [ui.tsx](../../ui/runtime/src/ui.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx)
- 검사 · [assets.test.ts](../../ui/runtime/test/assets.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)

**REQ-048.2** 기본 테마로 돌아가면 이전 테마의 값이 남지 않는다.

- **충족** · Chromium에서 다크 테마로 전환 후 초기화하고 토큰 6개와 본문색, 패널 배경, 색상 체계가 원래 값으로 복원되는지 확인했다.
- 구현 · [nowjs.css](../../ui/runtime/src/styles/nowjs.css) · [PreferenceDialog.tsx](../../ui/runtime/src/domain/PreferenceDialog.tsx) · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-049"></a>
## REQ-049 · 현지화 · 출시 · 충족

**REQ-049.1** 언어와 지역을 바꾸면 같은 항목의 명칭과 숫자·날짜 표시가 목록과 폼에 일관되게 반영된다.

- **충족** · 영문과 de-DE 지역을 선택해 목록·편집창에서 98.765로 표시하고 원본 98765를 유지했다. 언어·용어와 날짜 전용 값, 자정·일광 절약 전환도 대조했다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [ui.tsx](../../ui/runtime/src/ui.tsx) · [preferences.ts](../../ui/runtime/src/domain/preferences.ts) · [messages.ts](../../ui/runtime/src/network/messages.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [PreferenceDialog.tsx](../../ui/runtime/src/domain/PreferenceDialog.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts)

**REQ-049.2** 다른 회사로 전환하면 종전 회사의 전용 용어가 남지 않는다.

- **충족** · 회사·언어별 변경분을 분리한다. 회사 전환 시 이전 용어를 지우고 변경분 삭제 시 원문을 복원한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareMessageService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareMessageService.java) · [ShareMessageJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareMessageJPAdapterRepository.java) · [AdminMessageController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminMessageController.java) · [messages.ts](../../ui/runtime/src/network/messages.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts)
- 검사 · [ShareMessageIntegrationTest#overridesOnlyChangedLabelsAndRestoresPerCompanyAndLanguage](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareMessageIntegrationTest.java) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-050"></a>
## REQ-050 · 접근성 · 출시 · 충족

**REQ-050.1** 키보드만으로 검색·편집·저장한다. 화면 읽기 프로그램으로 레이블과 오류를 식별한다.

- **충족** · Chromium 키보드 검색·편집·실패 후 저장을 확인했다. Guidepup 가상 화면 읽기 엔진의 발화 기록에 코드·이름의 레이블, 필수 입력 오류 및 잘못된 값 상태가 각각 포함됐다. VoiceOver·NVDA 실기 음성은 미측정이다.
- 구현 · [ui.tsx](../../ui/runtime/src/ui.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [reader.mjs](../../ui/runtime/test/reader.mjs)

**REQ-050.2** 자동 검사 결과와 실제 초점 이동을 비교해 모달 종료나 오류 후에도 다음 입력으로 이동할 수 있다.

- **충족** · 키보드로 메뉴 검색·등록·필수 오류 초점·Tab 이동·저장 실패 후 재시도·호출 버튼 초점 복귀를 검증했다.
- 구현 · [ui.tsx](../../ui/runtime/src/ui.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-051"></a>
## REQ-051 · 파일 모듈 · 출시 · 충족

**REQ-051.1** 기존 now-flm의 호환 범위와 복원 대상을 기록하고 설치한 CMS에서 첨부를 확정·다운로드한다.

- **충족** · Chromium CMS 등록에서 첨부를 전송하고 H2에 연결된 그룹을 확인했다. 같은 작성자의 실제 원본 다운로드가 제출한 바이트와 일치한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [DefaultCmsContentMediaRefService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentMediaRefService.java) · [DefaultFlmAttachService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java) · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [AdminFileAccessChecker](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminFileAccessChecker.java) · [DefaultFileDownloadController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileDownloadController.java) · [product-03.md](product-03.md) · [Attachment.tsx](../../ui/runtime/src/domain/Attachment.tsx) · [attachments.ts](../../ui/runtime/src/network/attachments.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [FileHttpContractTest#registeredFileCanBeDownloadedAndDeletedAcrossAuthenticatedRequests](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java) · [DefaultCmsContentMediaRefServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentMediaRefServiceTest.java) · [CmsAttachmentNoticeIntegrationTest#commitsAttachmentAndNoticeOnce](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java) · [CmsAttachmentBrowserTest#savesAndDownloadsWhenFileEndpointIsPresent](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsAttachmentBrowserTest.java) · [cms-attachments.cjs](../../tools/verification/test/cms-attachments.cjs)

**REQ-051.2** 미설치 시 첨부 기능이 숨겨지고 나머지 CMS 작업은 성공한다. 빈 응답이나 대역만으로 통과시키지 않는다.

- **충족** · 파일 모듈 없는 CMS에서 H2 등록·재조회와 첨부 요청 거절을 확인했다. 업로드 컨트롤러를 제외한 관리자도 Chromium에서 입력이 숨겨지고 첨부 호출 없이 등록·재조회한다.
- 모듈과 직접·간접 소비자 · [now-cm-webui](../ref/ui-components.md#now-cm-webui) · [now-cms-application](../ref/now-cms.md#now-cms-application) · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [DefaultCmsContentMediaRefService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentMediaRefService.java) · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java) · [Attachment.tsx](../../ui/runtime/src/domain/Attachment.tsx) · [admin.html](../../ui/components/src/main/resources/templates/a2ui/admin.html)
- 검사 · [DefaultCmsContentMediaRefServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentMediaRefServiceTest.java) · [CmsContentTransactionIntegrationTest#savesWithoutAttachmentModule](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsContentTransactionIntegrationTest.java) · [CmsAttachmentBrowserTest#savesWhenFileEndpointIsAbsent](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsAttachmentBrowserTest.java) · [cms-attachments.cjs](../../tools/verification/test/cms-attachments.cjs)


<a id="req-052"></a>
## REQ-052 · 저장소 · 출시 · 충족

**REQ-052.1** 로컬 저장소에 파일을 저장·조회하고 다운로드한 내용이 원본과 일치한다. 선택 저장소를 연결하면 같은 기준을 적용한다.

- **충족** · 로컬 HTTP 다운로드 바이트와 삭제를 확인했다. 같은 폴더를 다른 경로로 열어 상대 키 조회와 반복 삭제를 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [AbstractFileDownController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownController.java) · [FileSystemStorage](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/FileSystemStorage.java)
- 검사 · [FileHttpContractTest#registeredFileCanBeDownloadedAndDeletedAcrossAuthenticatedRequests](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java) · [FileSystemStorageTest#relativeKeyWorksAcrossMountPoints](../../adapters/storage/src/test/java/com/nowone/web/mvc/upload/FileSystemStorageTest.java)

**REQ-052.2** 저장 실패 시 존재하지 않는 파일이 확정되지 않는다. 선택 저장소 미설치로 기본 기동이 실패하지 않는다.

- **충족** · 원본이 없거나 크기가 다르면 일반 파일과 첨부 등록을 중단한다. 등록 실패 시 새 파일과 썸네일을 정리하고 원래 실패를 보존한다. 로컬 단독 기동을 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [AbstractFileUploadController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java) · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [FileSystemStorage](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/FileSystemStorage.java)
- 검사 · [AbstractFileUploadControllerTest#attachCompensatesRegistrationFailureWithoutLosingTheCause](../../adapters/storage/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadControllerTest.java) · [FileHttpContractTest#uploadIsAvailableWithHttpUploadProfile](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java) · [FileScanPolicyTest#rejectsMissingOrTruncatedFileBeforeRegistration](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/service/impl/FileScanPolicyTest.java) · [FileSystemStorageTest#rejectsForeignFilesAndLinkedDirectories](../../adapters/storage/src/test/java/com/nowone/web/mvc/upload/FileSystemStorageTest.java)


<a id="req-053"></a>
## REQ-053 · 버전 참조 · 후속 · 충족

- **충족** · 새 버전 등록 시 이전 항목을 보존한다. 최신·버전 번호·등록 시각별 원본 바이트, 권한 회수, 타사 문맥과 위험 판정 거절을 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [now-flm-api](../ref/now-flm.md#now-flm-api) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [DefaultFlmFileService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileService.java) · [FlmFileItem](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFileItem.java) · [DefaultFileDownloadController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileDownloadController.java) · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java)
- 검사 · [FlmUploadPolicyTest](../../components/file/application/src/test/java/com/nowone/flm/service/impl/FlmUploadPolicyTest.java) · [AttachmentConversionTest](../../adapters/storage/src/test/java/com/nowone/web/mvc/upload/controller/AttachmentConversionTest.java) · [FileScanPolicyTest](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/service/impl/FileScanPolicyTest.java)


<a id="req-054"></a>
## REQ-054 · 임시 파일 · 출시 · 충족

**REQ-054.1** TEMP 업로드 뒤 업무 저장 성공 시에만 연결된 첨부가 확정된다.

- **충족** · CMS와 첨부가 함께 커밋되고 작성자 위조·업무 롤백은 연결과 알림을 남기지 않는다. 취소한 빈 그룹과 확정된 그룹의 재사용도 거부한다.
- 모듈과 직접·간접 소비자 · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [now-flm-persistence-jpa](../ref/now-flm.md#now-flm-persistence-jpa) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [DefaultFlmAttachService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java) · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [FlmAttachJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmAttachJPAdapterRepository.java) · [AttachmentLink](../../platform/transaction/src/main/java/com/nowone/cm/service/AttachmentLink.java)
- 검사 · [AdminFileAccessCheckerTest#newTemporaryAttachmentRecordsOwnerAndUnscannedState](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AdminFileAccessCheckerTest.java) · [CmsAttachmentNoticeIntegrationTest#commitsAttachmentAndNoticeOnce](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java) · [CmsAttachmentNoticeIntegrationTest#cancelledUploadCannotBeConfirmed](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java)

**REQ-054.2** 저장 실패·취소·만료 후 임시 파일이 정리되고 첫 정리 실패 후 재시도해도 확정 파일은 유지된다.

- **충족** · 저장 실패 후 TEMP를 보존해 취소하거나 만료 정리한다. 물리 삭제 실패 후 같은 작업을 재실행하고, 확정 파일의 늦은 취소와 만료 처리를 차단한다. 회사별 정리 주기는 앱에서 지정한다.
- 모듈과 직접·간접 소비자 · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [now-flm-persistence-jpa](../ref/now-flm.md#now-flm-persistence-jpa) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [AbstractFileUploadController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadController.java) · [DefaultFlmTemporaryCleanup](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmTemporaryCleanup.java) · [FlmFileItemJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileItemJPAdapterRepository.java) · [DefaultFlmAttachService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java)
- 검사 · [FileHttpContractTest#disabledCancellationCanRetryAfterPartialPhysicalFailure](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java) · [FileHttpContractTest#uploadCancellationDoesNotDeleteLogicalFile](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java) · [CmsAttachmentNoticeIntegrationTest#commitsAttachmentAndNoticeOnce](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java) · [CmsAttachmentNoticeIntegrationTest#expiredUploadCanRetryPhysicalCleanup](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java) · [FlmUploadPolicyTest#lateCancellationCannotRemoveConfirmedAttachment](../../components/file/application/src/test/java/com/nowone/flm/service/impl/FlmUploadPolicyTest.java)


<a id="req-055"></a>
## REQ-055 · 중복 제거 · 후속 · 충족

- **충족** · 업로드 시 회사와 스키마 안에서만 바이트가 같은 원본을 하드 링크로 저장한다. 파일 식별자와 경로, 권한 및 삭제는 독립적이며 기본 설정은 꺼짐이다.
- 모듈과 직접·간접 소비자 · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [FileDeduplication](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/FileDeduplication.java) · [FileSystemStorage](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/FileSystemStorage.java)
- 검사 · [FileScanPolicyTest](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/service/impl/FileScanPolicyTest.java) · [FileSystemStorageTest](../../adapters/storage/src/test/java/com/nowone/web/mvc/upload/FileSystemStorageTest.java)


<a id="req-056"></a>
## REQ-056 · 파일 검사 · 출시 · 충족

**REQ-056.1** 검사 연동 시 정상·위험·미검사·판정 불가 결과를 나눠 상태와 허용 동작을 비교한다.

- **충족** · 서버 검사기로 원본을 판정하고 위험·판정 불가·장애는 등록 전에 차단한다. 검사기 미설치는 SKIPPED다.
- 모듈과 직접·간접 소비자 · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [FileScanner](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/FileScanner.java) · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [DefaultFlmFileService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileService.java) · [DefaultFlmAttachService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java)
- 검사 · [FileScanPolicyTest](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/service/impl/FileScanPolicyTest.java) · [FlmUploadPolicyTest](../../components/file/application/src/test/java/com/nowone/flm/service/impl/FlmUploadPolicyTest.java)

**REQ-056.2** 미검사와 판정 불가를 CLEAN으로 기록하지 않으며 검사 장애가 정상 판정으로 바뀌지 않는다.

- **충족** · 일반 파일의 무조건 CLEAN 처리를 제거했다. 첨부도 실제 정상 판정을 보존하며 미검사와 장애를 구분한다.
- 모듈과 직접·간접 소비자 · [now-flm-api](../ref/now-flm.md#now-flm-api) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [DefaultFlmFileService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileService.java) · [DefaultFlmAttachService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java) · [FlmFileItem](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFileItem.java)
- 검사 · [FileScanPolicyTest#trustedScannerAloneCanAssertClean](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/service/impl/FileScanPolicyTest.java) · [FileScanPolicyTest#rejectsUnsafeOrUnavailableScanner](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/service/impl/FileScanPolicyTest.java) · [FlmUploadPolicyTest](../../components/file/application/src/test/java/com/nowone/flm/service/impl/FlmUploadPolicyTest.java) · [FlmUploadPolicyTest#rejectsExternalScanVerdict](../../components/file/application/src/test/java/com/nowone/flm/service/impl/FlmUploadPolicyTest.java)


<a id="req-057"></a>
## REQ-057 · 파일 권한 · 출시 · 충족

**REQ-057.1** 업무 권한과 파일 정책을 조합해 목록·다운로드·미리보기·공유 각각의 허용 여부를 확인한다.

- **충족** · CMS 원문 소유자와 파일 작성자·메뉴를 조합해 목록·다운로드·보기·내부 공유 URL·썸네일·문서 변환을 허용하고, 회수 뒤에는 전부 차단한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [AdminFileAccessChecker](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminFileAccessChecker.java) · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [AttachmentReadAccess](../../platform/transaction/src/main/java/com/nowone/cm/service/AttachmentReadAccess.java) · [DefaultFileDownloadController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileDownloadController.java) · [FileAccessChecker](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/FileAccessChecker.java) · [DefaultFlmAttachService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java)
- 검사 · [AdminFileAccessCheckerTest#fileReadsRequireCurrentOwnerAndMenuAccess](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AdminFileAccessCheckerTest.java) · [FileHttpContractTest#negativeCheckerResultBlocksFileOperations](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java) · [CmsAttachmentNoticeIntegrationTest#commitsAttachmentAndNoticeOnce](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java) · [FileHttpContractTest#deniedOrIndeterminateObjectAccessDoesNotReachStorage](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java)

**REQ-057.2** 권한 회수 후 원본과 파생본 직접 주소로도 접근할 수 없다.

- **충족** · CMS 권한을 회수하거나 원문을 비활성화하면 원본과 기존 JPEG 및 변환 주소도 거부한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [AdminFileAccessChecker](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminFileAccessChecker.java) · [DefaultFileDownloadController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileDownloadController.java) · [AbstractFileDownController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownController.java) · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java)
- 검사 · [FileHttpContractTest#deniedOrIndeterminateObjectAccessDoesNotReachStorage](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java) · [CmsAttachmentNoticeIntegrationTest#commitsAttachmentAndNoticeOnce](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java)


<a id="req-058"></a>
## REQ-058 · 공유 · 후속 · 충족

- **충족** · 일반 파일의 현재 버전을 지정한 사내 사용자에게 공유한다. 외부 공유는 회사별 허용 정책이 있을 때만 발급·접근을 허용하며 발급자가 철회할 수 있다.
- 모듈과 직접·간접 소비자 · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [FileShares](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/FileShares.java) · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java)
- 검사 · [FileScanPolicyTest](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/service/impl/FileScanPolicyTest.java)


<a id="req-059"></a>
## REQ-059 · 파일 처리 한계 · 출시 · 충족

**REQ-059.1** 이미지 썸네일과 선택한 문서 변환 결과를 확인한다. 변환기를 빼도 기본 첨부가 동작한다.

- **충족** · 직접 생성한 JPEG 썸네일과 선택한 UTF-8 문서의 RTF 변환 결과를 읽어 대조했다. 변환기 없이 원본을 내려받을 수 있다.
- 모듈과 직접·간접 소비자 · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [FileUploadInfo](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/FileUploadInfo.java) · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [DocumentConverter](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/DocumentConverter.java) · [RtfDocumentConverter](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/RtfDocumentConverter.java) · [DefaultFileDownloadController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileDownloadController.java)
- 검사 · [AbstractFileUploadControllerTest](../../adapters/storage/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileUploadControllerTest.java) · [FileHttpContractTest#authorizedUploadWritesOnlyToTemporaryStorage](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/FileHttpContractTest.java) · [AbstractFileDownControllerTest#servesExistingGeneratedThumbnailAsJpeg](../../adapters/storage/src/test/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownControllerTest.java) · [AttachmentConversionTest#downloadWorksWithoutConverterAndRtfRoundTrips](../../adapters/storage/src/test/java/com/nowone/web/mvc/upload/controller/AttachmentConversionTest.java)

**REQ-059.2** 실행 작업과 산출물에서 텍스트·메타정보 추출, OCR, 내용 분석이 모두 제외된다.

- **충족** · 기본 웹 업로드는 본문 추출을 예약하지 않는다. 썸네일 외 분석기를 호출하지 않는다.
- 모듈과 직접·간접 소비자 · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [FileUploadInfo](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/FileUploadInfo.java) · [DefaultFileUploadService](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/DefaultFileUploadService.java) · [DefaultFlmFileService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileService.java)
- 검사 · [FlmUploadPolicyTest#unscannedFileRemainsSkipped](../../components/file/application/src/test/java/com/nowone/flm/service/impl/FlmUploadPolicyTest.java) · [FileScanPolicyTest#trustedScannerAloneCanAssertClean](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/service/impl/FileScanPolicyTest.java)


<a id="req-060"></a>
## REQ-060 · 변환 · 후속 · 충족

- **충족** · 논리 파일의 PDF 미리보기는 원본 권한과 버전을 변환 전후에 검사한다. 썸네일과 변환 응답은 저장을 금지한다.
- 모듈과 직접·간접 소비자 · [now-cm-webmvc-upload](../ref/now-inter.md#now-cm-webmvc-upload)
- 구현 · [DefaultFileDownloadController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileDownloadController.java) · [AbstractFileDownController](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/abst/AbstractFileDownController.java) · [DocumentConverter](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/DocumentConverter.java)
- 검사 · [AttachmentConversionTest](../../adapters/storage/src/test/java/com/nowone/web/mvc/upload/controller/AttachmentConversionTest.java)


<a id="req-061"></a>
## REQ-061 · 알림 · 출시 · 충족

**REQ-061.1** 앱 안에서 수신자가 실시간 알림을 받고 재접속 후 알림 센터에서 같은 항목을 조회한다.

- **충족** · 실제 Chromium이 루프백 관리자에 로그인한 뒤 SSE 연결 중 전달한 항목을 열고 재접속 후 같은 알림을 한 번만 조회했다.
- 모듈과 직접·간접 소비자 · [now-notice-api](../ref/now-notice.md#now-notice-api) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa) · [web-admin-impl](../ref/now-inter.md#web-admin-impl) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [NoticeCenter](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeCenter.java) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [NoticeInboxController](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/notice/NoticeInboxController.java) · [NoticeInbox.tsx](../../ui/runtime/src/domain/NoticeInbox.tsx) · [main.tsx](../../ui/runtime/src/main.tsx) · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java)
- 검사 · [JpaNoticeCenterTest#restartAndDuplicateDeliveryAreIsolated](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [NoticeIntegrationTest#onlyAuthenticatedRecipientCanRead](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/notice/NoticeIntegrationTest.java) · [NoticeDeliveryIntegrationTest#receivesAndReconnects](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/NoticeDeliveryIntegrationTest.java) · [notices.cjs](../../tools/verification/test/notices.cjs)

**REQ-061.2** 외부 채널이 없어도 내부 알림이 남고 다른 수신자에게 보이지 않는다.

- **충족** · 외부 채널 없이 회사와 수신자 키로 분리된 인박스에서 현재 수신 자격을 다시 확인한다.
- 모듈과 직접·간접 소비자 · [now-notice-api](../ref/now-notice.md#now-notice-api) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [NoticeCenter](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeCenter.java) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [NoticeInboxController](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/notice/NoticeInboxController.java)
- 검사 · [JpaNoticeCenterTest#restartAndDuplicateDeliveryAreIsolated](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [NoticeIntegrationTest#onlyAuthenticatedRecipientCanRead](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/notice/NoticeIntegrationTest.java)


<a id="req-062"></a>
## REQ-062 · 중요도 · 출시 · 충족

**REQ-062.1** CRITICAL·REQUIRED·NORMAL·OPTIONAL별로 허용된 설정을 바꾼 뒤 실제 수신 여부를 비교한다.

- **충족** · 중요도별 사용자 설정과 실제 발송 여부를 대조했다. 로그인한 브라우저에서 선택 알림을 해제하고 재접속 후에도 이 설정이 남았다.
- 모듈과 직접·간접 소비자 · [now-notice-api](../ref/now-notice.md#now-notice-api) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [NoticeCenter](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeCenter.java) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [NoticeInboxController](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/notice/NoticeInboxController.java) · [NoticePreferences.tsx](../../ui/runtime/src/domain/NoticePreferences.tsx)
- 검사 · [JpaNoticeCenterTest#mandatoryLevelsCannotBeDisabled](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [NoticeDeliveryIntegrationTest#receivesAndReconnects](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/NoticeDeliveryIntegrationTest.java) · [notices.cjs](../../tools/verification/test/notices.cjs)

**REQ-062.2** 개인이 필수 알림을 해제하려 해도 변경이 적용되지 않는다.

- **충족** · 개인이 필수 알림 수신 거부를 요청하면 변경 전에 거절한다.
- 모듈과 직접·간접 소비자 · [now-notice-api](../ref/now-notice.md#now-notice-api) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa)
- 구현 · [NoticeCenter](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeCenter.java) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java)
- 검사 · [JpaNoticeCenterTest#mandatoryLevelsCannotBeDisabled](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java)


<a id="req-063"></a>
## REQ-063 · 전달 · 출시 · 충족

**REQ-063.1** 업무 커밋과 함께 Outbox 레코드가 남으며 브로커 없이 재기동 후 발송된다.

- **충족** · 별도 JVM 세 개가 같은 임시 H2 파일을 차례로 열었다. 업무·요청 커밋 후 종료, 브로커 없는 기한 도달 시 복구 발송과 다음 기동의 중복 방지를 확인했다.
- 모듈과 직접·간접 소비자 · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa)
- 구현 · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [notice.sql](../../components/notice/persistence-jpa/src/main/resources/db/notice/notice.sql)
- 검사 · [JpaNoticeCenterTest#restartAndDuplicateDeliveryAreIsolated](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#rollbackDoesNotDeliver](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeProcessTest#resumesAfterProcessExit](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeProcessTest.java)

**REQ-063.2** 업무 롤백 시 발송되지 않는다. 같은 이벤트를 재전달해도 같은 수신자에게 중복 발송되지 않는다.

- **충족** · 롤백한 요청은 사라진다. 회사·이벤트·수신자 유일 키와 처리 전 잠금으로 중복 전달을 차단한다.
- 모듈과 직접·간접 소비자 · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa)
- 구현 · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java)
- 검사 · [JpaNoticeCenterTest#rollbackDoesNotDeliver](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#restartAndDuplicateDeliveryAreIsolated](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#concurrentRegistrationPreservesBothTransactions](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#competingWorkersDeliverOnlyOnce](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java)


<a id="req-064"></a>
## REQ-064 · 이벤트 처리 · 출시 · 충족

**REQ-064.1** now-cm-event의 동기·커밋 후·복구 가능한 비동기·Outbox 경로마다 처리 시점과 추적 식별자를 확인한다.

- **충족** · 콘텐츠·리비전의 동기 이벤트, 커밋 후 처리, Outbox와 발송 이력이 같은 추적 키로 연결된다. 독립 JVM에서 기한 이전 미발송과 복구 실행 시 같은 키 전달을 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-event](../ref/now-cm.md#now-cm-event) · [now-cm-event-spring](../ref/now-inter.md#now-cm-event-spring) · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-flm-application](../ref/now-flm.md#now-flm-application) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa)
- 구현 · [SpringEventPublisher](../../adapters/messaging/spring/src/main/java/com/nowone/cm/event/impl/SpringEventPublisher.java) · [FlmFileItemEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmFileItemEventListener.java) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [AbstractEvent](../../platform/event/src/main/java/com/nowone/cm/event/abst/AbstractEvent.java) · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java)
- 검사 · [AbstractEventListenerRoutingTest](../../platform/event/src/test/java/com/nowone/cm/event/abst/AbstractEventListenerRoutingTest.java) · [JpaNoticeCenterTest](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [CmsAttachmentNoticeIntegrationTest#commitsAttachmentAndNoticeOnce](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java) · [JpaNoticeProcessTest#resumesAfterProcessExit](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeProcessTest.java)

**REQ-064.2** 롤백한 업무의 커밋 후 처리는 실행되지 않는다. 복구 대상의 실패와 재시도 이력이 연결되고 결과는 한 번만 반영된다.

- **충족** · CMS 트랜잭션 롤백 후 미전달을 확인했다. 알림의 실패·재시도 결과를 같은 이벤트와 수신자의 시도별 행으로 보존하고, 이미 전달된 알림은 다시 전송하지 않는다.
- 모듈과 직접·간접 소비자 · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa)
- 구현 · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [DefaultCmsWebhookEventService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsWebhookEventService.java) · [notice.sql](../../components/notice/persistence-jpa/src/main/resources/db/notice/notice.sql)
- 검사 · [JpaNoticeCenterTest#rollbackDoesNotDeliver](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#retryRechecksAuthorityAndRecordsReason](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#retryLimitAndBoundary](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [CmsWebhookWorkerIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java) · [CmsAttachmentNoticeIntegrationTest#commitsAttachmentAndNoticeOnce](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java) · [JpaNoticeCenterTest#restartAndDuplicateDeliveryAreIsolated](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java)


<a id="req-065"></a>
## REQ-065 · 이벤트 내용 · 출시 · 충족

**REQ-065.1** 발생 시점의 최소 사실만 저장하고 발송 시 대상·권한·필요성을 재평가한다.

- **충족** · CMS는 첨부 리비전 식별자와 고정 안내 문구만 보관한다. 재시도와 조회 때 사용자 자격, 작성자, 원문·리비전 활성 상태와 필요성을 다시 확인하며 만료 시 OBSOLETE를 남긴다.
- 모듈과 직접·간접 소비자 · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-notice-api](../ref/now-notice.md#now-notice-api) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa)
- 구현 · [NoticeAudience](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeAudience.java) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [NoticeRule](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeRule.java) · [CmsAttachmentNoticeRule](../../components/content/application/src/main/java/com/nowone/cms/service/impl/CmsAttachmentNoticeRule.java) · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java)
- 검사 · [JpaNoticeCenterTest#retryRechecksAuthorityAndRecordsReason](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [CmsAttachmentNoticeIntegrationTest#obsoleteAttachmentIsSkippedOnRetry](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java) · [CmsAttachmentNoticeIntegrationTest#commitsAttachmentAndNoticeOnce](../../solutions/admin/src/test/java/com/nowone/cms/graphql/CmsAttachmentNoticeIntegrationTest.java)

**REQ-065.2** 첫 실패 뒤 권한을 회수하면 재시도에서 발송을 생략하고 사유를 추적할 수 있다.

- **충족** · 장애 후 재시도에서 수신 자격이 없어지면 INELIGIBLE을 기록하고 전송하지 않는다.
- 모듈과 직접·간접 소비자 · [now-notice-api](../ref/now-notice.md#now-notice-api) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa)
- 구현 · [NoticeAudience](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeAudience.java) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java)
- 검사 · [JpaNoticeCenterTest#retryRechecksAuthorityAndRecordsReason](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java)


<a id="req-066"></a>
## REQ-066 · 알림 양식 · 후속 · 충족

- **충족** · 기존 직접 알림을 유지하고 회사·언어·채널 양식과 변수 치환을 적용했다. H2에서 한 명에게만 시험 발송하고 이전 버전 복원 후 새 알림만 달라졌다. 회사·권한 위반은 저장과 발송 전에 거절했다.
- 모듈과 직접·간접 소비자 · [now-notice-api](../ref/now-notice.md#now-notice-api) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa)
- 구현 · [NoticeTemplates](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeTemplates.java) · [DefaultNoticeTemplates](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeTemplates.java) · [JpaNoticeTemplateRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeTemplateRepository.java) · [NoticeCenter](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeCenter.java) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java)
- 검사 · [JpaNoticeCenterTest](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeProcessTest](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeProcessTest.java)


<a id="req-067"></a>
## REQ-067 · 수신자 · 출시 · 충족

**REQ-067.1** 사용자·그룹·회사 수신 대상을 중복 지정해도 자격 있는 사람마다 한 건씩 도착한다.

- **충족** · HR 개인·그룹·회사 범위를 활성 사용자로 좁혀 중복을 제거하고 동일 이벤트를 한 번만 표시한다.
- 모듈과 직접·간접 소비자 · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [HrNoticeAudience](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/notice/HrNoticeAudience.java)
- 검사 · [JpaNoticeCenterTest#restartAndDuplicateDeliveryAreIsolated](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [NoticeIntegrationTest#groupAndCompanyTargetsAreScoped](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/notice/NoticeIntegrationTest.java)

**REQ-067.2** 다른 회사와 자격을 잃은 수신자에게는 발송되지 않는다.

- **충족** · 실제 관리자 HR과 H2에서 회사 문맥이 다르거나 발송 전에 퇴직한 사용자를 제외했다. 회사 정보가 없는 행은 해당 문맥이 바인딩된 경우만 허용한다.
- 모듈과 직접·간접 소비자 · [now-notice-api](../ref/now-notice.md#now-notice-api) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [NoticeAudience](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeAudience.java) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [HrNoticeAudience](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/notice/HrNoticeAudience.java)
- 검사 · [JpaNoticeCenterTest#restartAndDuplicateDeliveryAreIsolated](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#retryRechecksAuthorityAndRecordsReason](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [NoticeIntegrationTest#groupAndCompanyTargetsAreScoped](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/notice/NoticeIntegrationTest.java) · [NoticeDeliveryIntegrationTest#usesTenantScopedHrAndRechecksStatus](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/NoticeDeliveryIntegrationTest.java) · [NoticeIntegrationTest#scopedDirectoryRequiresMatchingContext](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/notice/NoticeIntegrationTest.java)


<a id="req-068"></a>
## REQ-068 · 확인 · 후속 · 충족

- **충족** · 목록 조회, 열람, 기한 내·후 확인을 분리했다. H2에서 미확인 건만 한 번 보고하고 권한 거부와 롤백 시 원본을 보존했다. 결재는 별도 승인 전까지 대기하며 Chrome에서 재접속을 확인했다.
- 모듈과 직접·간접 소비자 · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa) · [web-common-impl](../ref/now-inter.md#web-common-impl)
- 구현 · [notice.dbml](../../database/dbml/notice.dbml) · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [NoticeWorker](../../components/notice/application/src/main/java/com/nowone/notice/service/NoticeWorker.java) · [HrNoticeAudience](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/notice/HrNoticeAudience.java) · [ApprovalNotices](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalNotices.java) · [NoticeInboxController](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/notice/NoticeInboxController.java) · [NoticeInbox.tsx](../../ui/runtime/src/domain/NoticeInbox.tsx)
- 검사 · [JpaNoticeCenterTest#receiptBoundary](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#protectsReceipts](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#pagesPending](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#competingReports](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#confirmDuringReport](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [NoticeMigrationTest#existingRowsDoNotRequireAcknowledgement](../../components/notice/starter/src/test/java/com/nowone/notice/NoticeMigrationTest.java) · [NoticeStandaloneTest#reportsWithoutInbox](../../components/notice/starter/src/test/java/com/nowone/notice/NoticeStandaloneTest.java) · [NoticeIntegrationTest#supervisorMustBeAnActiveCompanyMember](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/notice/NoticeIntegrationTest.java) · [NoticeIntegrationTest#scopedReceiptCommands](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/notice/NoticeIntegrationTest.java) · [ApprovalIntegrationTest#acknowledgementDoesNotApprove](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [NoticeDeliveryIntegrationTest#receivesAndReconnects](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/NoticeDeliveryIntegrationTest.java)


<a id="req-069"></a>
## REQ-069 · 발송 시점 · 출시 · 충족

**REQ-069.1** 즉시 발송과 예약 발송을 구분하고 예약 시각 직전과 도달 시점을 비교한다.

- **충족** · 즉시 요청은 커밋 직후에, 예약 요청은 지정 시각부터 처리한다.
- 모듈과 직접·간접 소비자 · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa)
- 구현 · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java)
- 검사 · [JpaNoticeCenterTest#mandatoryLevelsCannotBeDisabled](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeCenterTest#restartAndDuplicateDeliveryAreIsolated](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java)

**REQ-069.2** 예약 전에는 전달되지 않고 같은 시각을 다시 처리해도 중복되지 않는다.

- **충족** · 예약 시각 직전에는 전달되지 않으며 같은 시각 재처리 시 중복을 막는다.
- 모듈과 직접·간접 소비자 · [now-notice-application](../ref/now-notice.md#now-notice-application) · [now-notice-persistence-jpa](../ref/now-notice.md#now-notice-persistence-jpa) · [now-notice-starter](../ref/now-notice.md#now-notice-starter)
- 구현 · [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [NoticeWorker](../../components/notice/application/src/main/java/com/nowone/notice/service/NoticeWorker.java) · [NoticeAutoConfiguration](../../components/notice/starter/src/main/java/com/nowone/notice/starter/NoticeAutoConfiguration.java)
- 검사 · [JpaNoticeCenterTest#restartAndDuplicateDeliveryAreIsolated](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [NoticeStandaloneTest#deliversWithoutHostActivity](../../components/notice/starter/src/test/java/com/nowone/notice/NoticeStandaloneTest.java)


<a id="req-070"></a>
## REQ-070 · 스케줄러 · 후속 · 부분

- **부분** · 1단계에서 내장 모듈 선택 설치, CMS 예약 발행 단일 트리거 전환과 복귀, 미등록 작업·스크립트·추가 인수 거부를 검증했다. 웹훅은 관리자 예약을 설정하지 않으면 기존 방식을 유지한다. 분산 실행과 외부 스케줄러 연동은 후속 범위다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-scheduler](../ref/now-cm.md#now-cm-scheduler) · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 검토 근거 · [JobScheduler](../../platform/transaction/src/main/java/com/nowone/cm/service/JobScheduler.java) · [EmbeddedScheduler](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/EmbeddedScheduler.java) · [CmsContentPubEventWorker](../../components/content/application/src/main/java/com/nowone/cms/service/worker/CmsContentPubEventWorker.java) · [CmsWebhookWorker](../../components/content/application/src/main/java/com/nowone/cms/service/worker/CmsWebhookWorker.java) · [build.gradle](../../solutions/admin/build.gradle)
- 검사 · [EmbeddedSchedulerTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/EmbeddedSchedulerTest.java) · [CmsSchedulerTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsSchedulerTest.java) · [CmsPubEventWorkerIntegrationTest#embeddedTriggerPublishesDueContent](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsPubEventWorkerIntegrationTest.java) · [CmsPubEventWorkerIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsPubEventWorkerIntegrationTest.java) · [CmsWebhookWorkerIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java)


<a id="req-071"></a>
## REQ-071 · 작업 정의 · 후속 · 충족

- **충족** · 개발자가 등록한 여섯 종류의 작업과 정수 인수만 예약한다. CMS 웹훅에서 회사·관리 권한, 저장·재시작·실제 실행, 미등록 작업·인수·스크립트 거절과 기존 예약 보존을 검증한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-scheduler](../ref/now-cm.md#now-cm-scheduler) · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [JobScheduler](../../platform/transaction/src/main/java/com/nowone/cm/service/JobScheduler.java) · [EmbeddedScheduler](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/EmbeddedScheduler.java) · [CmsWebhookWorker](../../components/content/application/src/main/java/com/nowone/cms/service/worker/CmsWebhookWorker.java) · [AdminScheduleController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminScheduleController.java)
- 검사 · [EmbeddedSchedulerTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/EmbeddedSchedulerTest.java) · [CmsWebhookWorkerIntegrationTest#waitsForAdminSchedule](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java) · [CmsWebhookWorkerIntegrationTest#restoresApprovedWebhook](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java) · [AdminScheduleControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminScheduleControllerTest.java) · [CmsSchedulerTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsSchedulerTest.java)


<a id="req-072"></a>
## REQ-072 · 누락 일정 · 후속 · 충족

- **충족** · 누락 세 회차에 대해 여섯 재개 방식별 실행 횟수와 대상 시각을 대조했다. 중복 선점·중단 후 복구·항목 실패·재시도 한도와 CMS 웹훅의 한 번 조회, 거절 시 보존 및 재기동 후 중복 방지를 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-scheduler](../ref/now-cm.md#now-cm-scheduler) · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [JobScheduler](../../platform/transaction/src/main/java/com/nowone/cm/service/JobScheduler.java) · [EmbeddedScheduler](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/EmbeddedScheduler.java) · [ResumeTrigger](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/ResumeTrigger.java) · [CmsWebhookWorker](../../components/content/application/src/main/java/com/nowone/cms/service/worker/CmsWebhookWorker.java)
- 검사 · [JobResumeTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobResumeTest.java) · [JobConcurrencyTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobConcurrencyTest.java) · [JobRetryTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobRetryTest.java) · [CmsWebhookWorkerIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java) · [CmsWebhookDeliveryIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsWebhookDeliveryIntegrationTest.java)


<a id="req-073"></a>
## REQ-073 · 동시 실행 · 후속 · 충족

- **충족** · 단일 JVM에서 회사·작업 조합을 기본으로 전역·회사·작업·업무 키별 선점을 검증했다. 두 실행자의 건너뛰기·대기·병합·병렬 처리, 대기 한도, 실패 후 해제, 재시작 및 예약 교체를 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-scheduler](../ref/now-cm.md#now-cm-scheduler) · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [JobScheduler](../../platform/transaction/src/main/java/com/nowone/cm/service/JobScheduler.java) · [EmbeddedScheduler](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/EmbeddedScheduler.java) · [JobClaims](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/JobClaims.java) · [CmsContentPubEventWorker](../../components/content/application/src/main/java/com/nowone/cms/service/worker/CmsContentPubEventWorker.java) · [DefaultCmsContentPubEventService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentPubEventService.java)
- 검사 · [JobConcurrencyTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobConcurrencyTest.java) · [EmbeddedSchedulerTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/EmbeddedSchedulerTest.java) · [CmsSchedulerTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsSchedulerTest.java) · [CmsPubEventWorkerIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsPubEventWorkerIntegrationTest.java) · [CmsWebhookWorkerIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java) · [AdminScheduleControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminScheduleControllerTest.java)


<a id="req-074"></a>
## REQ-074 · 실패 복구 · 후속 · 충족

- **충족** · 회차 예외와 개별 항목 실패를 분리했다. 중복 선점·부분 성공·웹훅 전송 중단과 워커 재시작·만료 회수·늦은 응답 무시 및 한도 내 지수 대기를 검증했다.
- 모듈과 직접·간접 소비자 · [now-cm-scheduler](../ref/now-cm.md#now-cm-scheduler) · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [JobRetry](../../platform/transaction/src/main/java/com/nowone/cm/service/JobRetry.java) · [JobRun](../../platform/transaction/src/main/java/com/nowone/cm/service/JobRun.java) · [EmbeddedScheduler](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/EmbeddedScheduler.java) · [RetryTrigger](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/RetryTrigger.java) · [CmsWebhookWorker](../../components/content/application/src/main/java/com/nowone/cms/service/worker/CmsWebhookWorker.java) · [DefaultCmsWebhookEventService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsWebhookEventService.java)
- 검사 · [JobRetryTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobRetryTest.java) · [JobConcurrencyTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobConcurrencyTest.java) · [DefaultCmsWebhookEventServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsWebhookEventServiceTest.java) · [CmsWebhookDeliveryIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsWebhookDeliveryIntegrationTest.java) · [CmsWebhookWorkerIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsWebhookWorkerIntegrationTest.java)


<a id="req-075"></a>
## REQ-075 · 배치 · 후속 · 충족

- **충족** · 예약 없는 공통 코드 다섯 행 중 두 행을 커밋한 뒤 40%에서 재개해 다섯 행을 한 번씩 저장했다. 타사·무권한 실행을 거절하고 예약에서 실패한 묶음만 재시도했다.
- 모듈과 직접·간접 소비자 · [now-cm-batch](../ref/now-cm.md#now-cm-batch) · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [BatchRunner](../../platform/transaction/src/main/java/com/nowone/cm/service/BatchRunner.java) · [ChunkBatch](../../platform/batch/src/main/java/com/nowone/cm/batch/ChunkBatch.java) · [BatchTransactions](../../platform/transaction/src/main/java/com/nowone/cm/service/BatchTransactions.java) · [DefaultShareCodeBatch](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeBatch.java)
- 검사 · [ShareCodeConcurrentOrderTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [JobConcurrencyTest](../../platform/scheduler/src/test/java/com/nowone/cm/scheduler/JobConcurrencyTest.java)


<a id="req-076"></a>
## REQ-076 · 처리 단위 · 후속 · 충족

- **충족** · 공통 코드 등록으로 여섯 처리 단위와 사전 검증을 확인했다. H2 제약으로 다섯 행 중 넷째 저장이 실패할 때 전체·두 행 묶음·개별 처리에서 각각 0·2·3행이 남았다. 검증 중 저장·발행 없이 타사·권한 없는 요청을 거절했다.
- 모듈과 직접·간접 소비자 · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [BatchTransactions](../../platform/transaction/src/main/java/com/nowone/cm/service/BatchTransactions.java) · [ShareCodeBatch](../../components/reference/api/src/main/java/com/nowone/share/service/ShareCodeBatch.java) · [DefaultShareCodeBatch](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeBatch.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java)
- 검사 · [ShareCodeConcurrentOrderTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeRowValidationTest](../../components/reference/graphql/src/test/java/com/nowone/share/graphql/controller/ShareCodeRowValidationTest.java)


<a id="req-077"></a>
## REQ-077 · 입출력 · 후속 · 충족

- **충족** · 공통 코드 양식과 XLSX·CSV·TSV 왕복에서 긴 정수와 앞자리 0을 보존한다. 필드 허용 목록과 배치 권한을 검사하고 오류 위치를 보고한다. 대체 배치로 사전 검증을 위임하며 권한 회수 후 조회를 차단한다. 사전 검증과 오류 입력은 저장하지 않는다.
- 모듈과 직접·간접 소비자 · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [CodeSheet](../../components/reference/application/src/main/java/com/nowone/share/service/impl/CodeSheet.java) · [TabularFile](../../components/reference/application/src/main/java/com/nowone/share/service/impl/TabularFile.java) · [AuthorizedCodeBatch](../../components/reference/application/src/main/java/com/nowone/share/service/impl/AuthorizedCodeBatch.java) · [DefaultShareCodeBatch](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeBatch.java) · [ShareCodeRules](../../components/reference/api/src/main/java/com/nowone/share/cmm/util/ShareCodeRules.java)
- 검사 · [CodeSheetContractTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/CodeSheetContractTest.java) · [ShareCodeConcurrentOrderTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)


<a id="req-078"></a>
## REQ-078 · 대상 식별 · 후속 · 충족

- **충족** · 공통 코드 OID와 유형·코드 복합 키로 다섯 모드의 저장과 검증을 확인했다. 입력 중복, 키 불일치, 버전 누락·충돌, 타사와 무권한 요청은 기존 행을 보존했다.
- 모듈과 직접·간접 소비자 · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [BulkWrite](../../platform/transaction/src/main/java/com/nowone/cm/service/BulkWrite.java) · [BatchTransactions](../../platform/transaction/src/main/java/com/nowone/cm/service/BatchTransactions.java) · [ShareCodeBatch](../../components/reference/api/src/main/java/com/nowone/share/service/ShareCodeBatch.java) · [DefaultShareCodeBatch](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeBatch.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java)
- 검사 · [ShareCodeConcurrentOrderTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)


<a id="req-079"></a>
## REQ-079 · 값 변경 · 출시 · 충족

**REQ-079.1** 기존 값이 있는 필드에서 누락·빈 입력은 보존, SET은 지정값, CLEAR는 제거, DEFAULT는 기본값으로 다시 조회된다.

- **충족** · 공통 코드 설명과 순서를 GraphQL·관리자 그리드에서 변경했다. 누락·빈 값 보존, 값 설정, 명시적 설명 제거와 기본 순서 복귀를 H2에서 재조회했다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [HrUserProfilePatch](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrUserProfilePatch.java) · [input.ts](../../ui/runtime/src/domain/input.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [ShareCode](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareCode.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java) · [share.code.graphqls](../../components/reference/graphql/src/main/resources/graphqlall/share/share.code.graphqls) · [ShareCodeRules](../../components/reference/api/src/main/java/com/nowone/share/cmm/util/ShareCodeRules.java)
- 검사 · [DefaultHrUserServiceTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java) · [HrGroupPartialEditIntegrationTest#commitsNameOnly](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java) · [share-code-changes.cjs](../../tools/verification/test/share-code-changes.cjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeConcurrentOrderTest#preservesBlankFieldsAndChecksLength](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeConcurrentOrderTest#appliesClearAndDefaultOnlyToAllowedFields](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)

**REQ-079.2** 허용되지 않은 CLEAR는 거부된다. 같은 변경 의도를 적용 대상 API·그리드와 설치된 입력 경로에서 비교한다.

- **충족** · 코드명 제거와 상충하는 변경 명령은 거절했다. 설명 제거와 순서 초기화는 동일한 H2를 쓰는 GraphQL과 Chromium 그리드에서 일치했다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultHrGroupService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java) · [input.ts](../../ui/runtime/src/domain/input.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [ShareCode](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareCode.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java) · [share.code.graphqls](../../components/reference/graphql/src/main/resources/graphqlall/share/share.code.graphqls) · [ShareCodeRules](../../components/reference/api/src/main/java/com/nowone/share/cmm/util/ShareCodeRules.java)
- 검사 · [HrGroupPartialEditIntegrationTest#rejectsGroupTypeChange](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java) · [HrGroupPartialEditIntegrationTest#rejectsRepresentativeStatusChange](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrGroupPartialEditIntegrationTest.java) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java) · [share-code-changes.cjs](../../tools/verification/test/share-code-changes.cjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeConcurrentOrderTest#preservesBlankFieldsAndChecksLength](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeConcurrentOrderTest#appliesClearAndDefaultOnlyToAllowedFields](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)


<a id="req-080"></a>
## REQ-080 · 동시 수정 · 출시 · 충족

**REQ-080.1** 같은 버전을 읽은 두 사용자가 차례로 저장하면 늦은 요청에 충돌과 비교 정보가 표시된다.

- **충족** · 공통 코드의 같은 버전을 읽은 뒤 다른 요청이 저장하면 관리자에 원본 변경과 비교 항목이 표시되며 편집 중인 값은 유지된다. 서버도 잠금 후 버전을 재검사한다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [ShareCode](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareCode.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java) · [share.code.graphqls](../../components/reference/graphql/src/main/resources/graphqlall/share/share.code.graphqls) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [policy.ts](../../ui/runtime/src/domain/policy.ts)
- 검사 · [A2uiPageStoreTest#rejectsChangesToUncheckedRevision](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java) · [share-code-changes.cjs](../../tools/verification/test/share-code-changes.cjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeConcurrentOrderTest#rejectsStaleVersionAndDoesNotOverwrite](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)

**REQ-080.2** 첫 저장을 보존한다. 병합·강제 반영을 제공하면 충돌 항목의 자동 병합을 막고 강제 권한과 감사를 확인한다.

- **충족** · 늦은 요청이 직접 GraphQL 변경을 시도해도 충돌을 반환하고 첫 저장을 H2에서 다시 확인했다. 공통 코드 편집에는 강제 덮어쓰기와 자동 병합을 제공하지 않는다.
- 모듈과 직접·간접 소비자 · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [DefaultCmsRouteService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsRouteService.java) · [ShareCode](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareCode.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java) · [share.code.graphqls](../../components/reference/graphql/src/main/resources/graphqlall/share/share.code.graphqls) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [policy.ts](../../ui/runtime/src/domain/policy.ts)
- 검사 · [A2uiPageStoreTest#restoresWithoutOverwritingHistory](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStoreTest.java) · [CmsRouteConcurrencyIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsRouteConcurrencyIntegrationTest.java) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java) · [share-code-changes.cjs](../../tools/verification/test/share-code-changes.cjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeConcurrentOrderTest#rejectsStaleVersionAndDoesNotOverwrite](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)


<a id="req-081"></a>
## REQ-081 · 버전 없는 입력 · 후속 · 충족

- **충족** · HR은 잠금 후 재조회해 본인 허용 필드와 관리자 상태 전환을 구분한다. 버전 없는 관리자 프로필 변경은 값별 승인이 필요하다. 공통 코드 외부 수정은 버전을 요구하고 내부 무버전 수정은 유형·표시명·사용 상태 중 하나로 제한한다. 선행 저장과 충돌하거나 원본을 확인할 수 없으면 기존 값을 보존하고 재조회를 안내한다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-hr-graphql](../ref/now-hr.md#now-hr-graphql) · [now-hr-persistence-jpa](../ref/now-hr.md#now-hr-persistence-jpa) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [HrUserMutationGqlController](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/controller/HrUserMutationGqlController.java) · [DefaultHrProfileService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java) · [DefaultHrUserService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java) · [HrUserJPAdapterRepository](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java) · [HrUserEntity](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/entity/HrUserEntity.java) · [ShareCodeMutationGqlController](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/controller/ShareCodeMutationGqlController.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)
- 검사 · [HrUserLifecycleIntegrationTest#preservesConcurrentRename](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [HrProfilePolicyTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrProfilePolicyTest.java) · [HrUserMutationGqlControllerTest](../../components/organization/graphql/src/test/java/com/nowone/hr/graphql/controller/HrUserMutationGqlControllerTest.java) · [DefaultHrUserServiceTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java) · [ShareCodeConcurrentOrderTest#preservesOriginalOnUntrustedEdit](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeConcurrentOrderTest#rejectsStaleVersionAndDoesNotOverwrite](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeRowValidationTest](../../components/reference/graphql/src/test/java/com/nowone/share/graphql/controller/ShareCodeRowValidationTest.java) · [WebMessageBundleContractTest](../../platform/web/boot/src/test/java/com/nowone/web/mvc/spring/config/WebMessageBundleContractTest.java)


<a id="req-082"></a>
## REQ-082 · 필드 소유권 · 제외 · 해당 없음

- **해당 없음** · 연계 필드 소유권 항목은 제품 1.0의 외부 연계 보류 대상이다.
- 검토 근거 · [release.md](release.md)


<a id="req-083"></a>
## REQ-083 · 외부 삭제 · 제외 · 해당 없음

- **해당 없음** · 외부 원본의 누락·삭제 구분 항목은 제품 1.0의 외부 연계 보류 대상이다.
- 검토 근거 · [release.md](release.md)


<a id="req-084"></a>
## REQ-084 · 외부 시스템 · 제외 · 해당 없음

- **해당 없음** · 외부 커넥터 모듈 항목은 제품 1.0의 외부 연계 보류 대상이다.
- 검토 근거 · [release.md](release.md)


<a id="req-085"></a>
## REQ-085 · 범용 변환 · 제외 · 해당 없음

- **해당 없음** · 외부 연계용 매핑·변환 엔진 항목은 제품 1.0의 외부 연계 보류 대상이다.
- 검토 근거 · [release.md](release.md)


<a id="req-086"></a>
## REQ-086 · 조건 검색 · 출시 · 충족

**REQ-086.1** 기존 SearchParam과 같은 조건을 중첩 AND·OR로 표현해 결과를 비교하고 저장한 검색을 다시 적용한다.

- **충족** · H2에서 평면 조건과 중첩 AND·OR, JSON 저장 후 복원한 목록과 건수가 일치한다. 저장소는 실행 앱에서 선택한다.
- 모듈과 직접·간접 소비자 · [now-cm-data](../ref/now-cm.md#now-cm-data) · [now-cm-data-jpa](../ref/now-inter.md#now-cm-data-jpa) · [now-cm-graphql](../ref/now-cm.md#now-cm-graphql)
- 구현 · [SearchParam](../../platform/data/model/src/main/java/com/nowone/cm/data/search/SearchParam.java) · [SearchInput](../../platform/data/model/src/main/java/com/nowone/cm/data/search/SearchInput.java) · [SearchGroup](../../platform/data/model/src/main/java/com/nowone/cm/data/search/SearchGroup.java) · [AbstractJPAAdapter](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java) · [AbstractLocalDataAdapter](../../platform/data/model/src/main/java/com/nowone/cm/data/persistence/abst/AbstractLocalDataAdapter.java) · [common.graphqls](../../platform/graphql/schema/src/main/resources/graphqlall/common.graphqls)
- 검사 · [JpaPageOffsetContractTest#savedNestedSearchMatchesFlatSql](../../adapters/persistence/jpa/src/test/java/com/nowone/cm/data/jpa/persistence/abst/JpaPageOffsetContractTest.java) · [AbstractBaseQueryGqlControllerTest#bindsNestedSearchWithoutLosingFilters](../../platform/graphql/controller/src/test/java/com/nowone/cm/graphql/controller/AbstractBaseQueryGqlControllerTest.java) · [RestSearchContractTest#rejectsEmptyDeepAndOversizedGroups](../../platform/data/model/src/test/java/com/nowone/cm/data/search/RestSearchContractTest.java)

**REQ-086.2** 필드 권한을 회수하면 저장 조건과 직접 입력 모두 제한 필드로 결과를 알아낼 수 없다.

- **충족** · 필드 허용 목록을 제공하는 앱에서 권한 회수 후 저장 검색과 직접 입력의 조건·정렬을 차단한다. REST와 GraphQL 모두 조회 전에 재검사한다.
- 모듈과 직접·간접 소비자 · [now-cm-data](../ref/now-cm.md#now-cm-data) · [now-cm-graphql-controller](../ref/now-cm.md#now-cm-graphql-controller) · [now-cm-restclient-service](../ref/now-cm.md#now-cm-restclient-service)
- 구현 · [SearchFieldPolicy](../../platform/data/model/src/main/java/com/nowone/cm/data/search/SearchFieldPolicy.java) · [AbstractBaseQueryGqlController](../../platform/graphql/controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseQueryGqlController.java) · [AbstractRepositoryRestController](../../platform/web/rest-client/src/main/java/com/nowone/cm/restclient/controller/AbstractRepositoryRestController.java)
- 검사 · [AbstractBaseQueryGqlControllerTest#rechecksDirectAndSavedFieldsAfterRevocation](../../platform/graphql/controller/src/test/java/com/nowone/cm/graphql/controller/AbstractBaseQueryGqlControllerTest.java) · [AbstractBaseQueryGqlControllerTest#requiredCompanyStaysOutsideUserDisjunction](../../platform/graphql/controller/src/test/java/com/nowone/cm/graphql/controller/AbstractBaseQueryGqlControllerTest.java) · [AbstractRestClientContractTest#rejectsForbiddenNestedFieldsOnAllSearchPaths](../../platform/web/rest-client/src/test/java/com/nowone/cm/restclient/AbstractRestClientContractTest.java)


<a id="req-087"></a>
## REQ-087 · 통합 검색 · 출시 · 충족

**REQ-087.1** 메뉴 검색에서 허용된 메뉴만 찾아 실행할 수 있고 검색어가 없거나 일치하지 않으면 결과를 구별한다.

- **충족** · 허용 메뉴 중 빈 검색과 일치 항목 없음, 검색 후 이동을 구분한다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)

**REQ-087.2** 권한 없는 메뉴가 검색되지 않고 파일 본문 추출이나 외부 검색 서비스 없이 동작한다.

- **충족** · 허용되지 않은 메뉴를 결과에서 제외하며 외부 본문 색인이 필요 없다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-088"></a>
## REQ-088 · 메뉴와 화면 · 출시 · 충족

**REQ-088.1** 같은 화면을 서로 다른 메뉴와 Client에 연결하고 각각 AmResource로 허용 여부를 확인한다.

- **충족** · 두 앱에 동일 URL을 연결했다. 한 앱에 메뉴가 여러 개라면 유일한 별도 호출 자원을 사용하고 모호하면 거부한다.
- 모듈과 직접·간접 소비자 · [now-am-application](../ref/now-am.md#now-am-application)
- 구현 · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [DefaultAmModelInterService](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java) · [DefaultAmResourceService](../../components/authorization/application/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java)
- 검사 · [DefaultAmAccessCheckerTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java) · [CmsMenuAccessTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsMenuAccessTest.java) · [CompanyIsolationTest#migratesVisibilityWithoutGrantingApi](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java) · [DefaultAmResourceServiceTest#sameScreenRequiresUnambiguousTarget](../../components/authorization/application/src/test/java/com/nowone/am/service/impl/DefaultAmResourceServiceTest.java)

**REQ-088.2** 한 메뉴의 권한을 바꿔도 다른 앱으로 자동 승계되지 않으며 직접 API 호출도 검사한다.

- **충족** · H2에서 첫 앱의 메뉴와 호출 권한을 회수한 뒤 공개 메뉴만 남고 직접 호출이 거부된다. 두 번째 앱의 메뉴와 호출 권한은 유지된다.
- 모듈과 직접·간접 소비자 · [now-am-api](../ref/now-am.md#now-am-api) · [now-am-application](../ref/now-am.md#now-am-application)
- 구현 · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [GqlAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java) · [AmMenuPolicy](../../components/authorization/api/src/main/java/com/nowone/am/inter/AmMenuPolicy.java)
- 검사 · [AmAuthorizationWiringTest#rechecksRoleAndMappedResourceAfterRevocation](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AmAuthorizationWiringTest.java) · [DefaultAmAccessCheckerTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java) · [DefaultAmModelInterServiceMenuCalculationTest#clientSwitchAndUserInvalidation](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceMenuCalculationTest.java) · [CompanyIsolationTest#migratesVisibilityWithoutGrantingApi](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java) · [DefaultAmAccessCheckerTest#samePathAcrossClients](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java)


<a id="req-089"></a>
## REQ-089 · 메뉴 기본값 · 출시 · 충족

**REQ-089.1** 새 메뉴는 비공개다. PUBLIC·AUTHENTICATED·PERMISSION·INHERIT·HIDDEN·CUSTOM별 노출과 실제 호출 결과를 대조한다.

- **충족** · 신규 비활성, 6개 노출 정책, 순환·고아·맞춤 조건 회수를 시험한다. 노출된 주소라도 실제 호출에는 유효한 권한을 요구한다.
- 모듈과 직접·간접 소비자 · [now-am-api](../ref/now-am.md#now-am-api) · [now-am-application](../ref/now-am.md#now-am-application)
- 구현 · [DefaultAmResourceService](../../components/authorization/application/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java) · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [AmMenuPolicy](../../components/authorization/api/src/main/java/com/nowone/am/inter/AmMenuPolicy.java) · [DefaultAmModelInterService](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java)
- 검사 · [DefaultAmResourceServiceTest#newMenuStartsHidden](../../components/authorization/application/src/test/java/com/nowone/am/service/impl/DefaultAmResourceServiceTest.java) · [DefaultAmAccessCheckerTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java) · [CompanyIsolationTest#migratesVisibilityWithoutGrantingApi](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java) · [DefaultAmModelInterServiceMenuCalculationTest#menuModesAcrossClients](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceMenuCalculationTest.java)

**REQ-089.2** 미지정 자원은 공개되지 않는다. 이전한 명시적 공개 메뉴와 기존 제한 메뉴의 접근 범위가 보존된다.

- **충족** · 명시한 공개와 그 자식만 익명에게 노출한다. 미지정·숨김 메뉴와 다른 앱의 메뉴는 제외하고 권한 해시가 있는 메뉴는 기존 권한으로 조회한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-am-application](../ref/now-am.md#now-am-application) · [now-am-persistence-jpa](../ref/now-am.md#now-am-persistence-jpa)
- 구현 · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [DefaultAmResourceService](../../components/authorization/application/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java) · [AmResourceJPAdapterRepository](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java) · [ClientConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java)
- 검사 · [DefaultAmAccessCheckerTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java) · [DefaultAmModelInterServiceMenuCalculationTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceMenuCalculationTest.java) · [CompanyIsolationTest#migratesVisibilityWithoutGrantingApi](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java) · [DefaultAmModelInterServiceMenuCalculationTest#unassignedCannotAppear](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceMenuCalculationTest.java)


<a id="req-090"></a>
## REQ-090 · 애플리케이션 · 출시 · 충족

**REQ-090.1** 동일 계정으로 앱 A·B를 번갈아 열어 CtClient와 URI·사용자·자원 연결에 맞는 메뉴·테마·배치를 확인한다.

- **충족** · 같은 계정의 기존 앱·추가 앱·기존 앱 순서로 메뉴와 밝은 기본 배치·어두운 축소 배치를 Chrome에서 확인했다. 시작 URI와 사용자 소속도 재판정한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-am-application](../ref/now-am.md#now-am-application)
- 구현 · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java) · [DefaultAmModelInterService](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java) · [ClientRules](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientRules.java) · [AdminSessionController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminSessionController.java) · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [ClientResolutionTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [DefaultAmModelInterServiceMenuCalculationTest#clientSwitchAndUserInvalidation](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceMenuCalculationTest.java) · [CompanyBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyBrowserTest.java) · [ClientNavigationTest#currentClientOrDefault](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientNavigationTest.java) · [company.cjs](../../tools/verification/test/company.cjs) · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts)

**REQ-090.2** 캐시가 채워진 뒤에도 이전 앱의 메뉴가 섞이지 않고 같은 사용자의 다른 앱 결과가 유지된다.

- **충족** · 같은 사용자로 A·B를 번갈아 조회하고 사용자 권한 무효화 후 두 앱의 결과를 다시 조회한다.
- 모듈과 직접·간접 소비자 · [now-am-application](../ref/now-am.md#now-am-application)
- 구현 · [DefaultAmModelInterService](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java) · [DefaultAmCacheInvalidationService](../../components/authorization/application/src/main/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationService.java)
- 검사 · [DefaultAmModelInterServiceMenuCalculationTest#clientSwitchAndUserInvalidation](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmModelInterServiceMenuCalculationTest.java) · [DefaultAmCacheInvalidationServiceTest](../../components/authorization/application/src/test/java/com/nowone/am/service/impl/DefaultAmCacheInvalidationServiceTest.java)


<a id="req-091"></a>
## REQ-091 · Client 접근 · 출시 · 충족

**REQ-091.1** 공개·인증 조건과 회사·사용자·그룹·역할·권한·맞춤 조건을 조합해 허용된 계정만 진입한다.

- **충족** · 공개 설정, 인증, CT 소속, 회사·사용자·그룹·역할·권한 교집합과 추가 조건을 검사한다. 미등록 조건은 거부한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java) · [DefaultClientCheckInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultClientCheckInterService.java) · [ClientRules](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientRules.java)
- 검사 · [ClientResolutionTest#defaultNeedsPermission](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [DefaultAmAccessCheckerTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java) · [ClientResolutionTest#publicAndCustomConditions](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [ClientResolutionTest#restrictsExistingSession](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)

**REQ-091.2** 소속 만료 또는 조건 회수 후 직접 링크와 API에서도 접근이 거부된다.

- **충족** · 활성 기간과 종료 시각을 경계로 겸직을 제외한다. 소속 회수 뒤 같은 세션의 프로필 조회·변경과 GraphQL을 차단하고 허용된 다른 앱의 접근은 유지한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-am-application](../ref/now-am.md#now-am-application) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java) · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [ClientConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java) · [ClientRules](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientRules.java) · [SecurityConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/SecurityConfig.java) · [DefaultHrGroupInterService](../../components/organization/application/src/main/java/com/nowone/hr/inter/impl/DefaultHrGroupInterService.java)
- 검사 · [ClientResolutionTest#deniesOutsideValidityPeriod](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [ClientResolutionTest#mappedClientWinsOrDenies](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [ClientResolutionTest#restrictsExistingSession](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [AdminClientAdmissionTest#rejectsProfileReadAndChangeAfterClientMembershipRevocation](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/AdminClientAdmissionTest.java) · [DefaultHrGroupInterServiceTest#admissionChecksMembershipBoundaries](../../components/organization/application/src/test/java/com/nowone/hr/inter/impl/DefaultHrGroupInterServiceTest.java)


<a id="req-092"></a>
## REQ-092 · 일반 로그인 · 출시 · 충족

**REQ-092.1** 일반 로그인은 요청한 Client의 시작 URL로 이동하고 주소만 없으면 시스템 기본 URL로 이동한다.

- **충족** · 현재 Client의 START를 사용하고 없으면 기본 주소를 쓴다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [ClientConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java) · [SecurityAuthenticationSuccessHandler](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationSuccessHandler.java)
- 검사 · [ClientNavigationTest#currentClientOrDefault](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientNavigationTest.java)

**REQ-092.2** 이전 앱을 다르게 설정해도 마지막 앱이나 선택 화면이 나오지 않는다. 명시한 업무 링크는 163번을 따른다.

- **충족** · 일반 로그인에서 A·B·A 순서로 요청의 앱을 바꿔도 직전 앱 설정을 사용하지 않는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [ClientConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java) · [SecurityAuthenticationSuccessHandler](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationSuccessHandler.java)
- 검사 · [ClientNavigationTest#currentClientOrDefault](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientNavigationTest.java)


<a id="req-093"></a>
## REQ-093 · Client 결정 · 출시 · 충족

**REQ-093.1** 도메인과 경로를 각각 바꿔 매핑된 Client를 식별하고 미매칭 요청에서 설정한 기본 Client를 사용한다.

- **충족** · 호스트와 경로 경계를 판정하고 매핑이 없을 때만 기본 설정을 사용한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [ClientConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java) · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java)
- 검사 · [ClientResolutionTest#matchesHostAndPathAtSegmentBoundaries](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [ClientResolutionTest#newKeyOnly](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)

**REQ-093.2** 테스트용 고정값 없이 인증·권한·메뉴가 같은 clientOid를 사용한다. 식별된 무효 앱은 95번을 따른다.

- **충족** · 요청의 Client 판정을 인증·AM·메뉴·SNS와 웹 GraphQL에서 공유한다. 명시한 앱이 매핑과 불일치하면 거부한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-am-application](../ref/now-am.md#now-am-application) · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [SecurityAuthenticationProvider](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java) · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java) · [ResourceMenuNodeInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/ResourceMenuNodeInterService.java) · [ClientConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java)
- 검사 · [ClientResolutionTest#mappedClientWinsOrDenies](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [ClientResolutionTest#newKeyOnly](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [CompanyBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyBrowserTest.java)


<a id="req-094"></a>
## REQ-094 · 기본 Client 설정 · 출시 · 충족

**REQ-094.1** `ssx.default.client.oid`에 client0002를 지정한다. → 요청이 client0002로 해석된다.

- **충족** · 새 키가 기본 앱을 지정한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [CommonBeanConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CommonBeanConfig.java) · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java)
- 검사 · [ClientResolutionTest#newKeyOnly](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)

**REQ-094.2** 신규·기존 키를 모두 생략한다. → client0001의 유효성과 권한을 검사한 후 사용한다.

- **충족** · 기본 앱의 존재·상태·사용 권한을 검사한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [CommonBeanConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CommonBeanConfig.java) · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java)
- 검사 · [ClientResolutionTest#defaultNeedsPermission](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)

**REQ-094.3** `cfg.server.settings.xml`에서만 지정값을 바꾸고 재기동한다. → 소스 수정 없이 새 설정이 반영된다.

- **충족** · XML만 바꾸고 컨텍스트를 재기동하면 설정이 반영된다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [CommonBeanConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CommonBeanConfig.java) · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java)
- 검사 · [ClientResolutionTest#reloadServerXml](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)

**REQ-094.4** 같은 요청 조건을 AM·GraphQL·SNS에 각각 적용한다. → 세 경로가 지정값과 생략 시 기본값을 동일하게 사용한다.

- **충족** · 새 키, 생략, 구 키, 충돌을 AM·SNS·웹 GraphQL·메뉴에 적용해 같은 OID가 조회되는지 검증한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [CommonBeanConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CommonBeanConfig.java) · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java) · [ClientConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java)
- 검사 · [ClientResolutionTest#newKeyOnly](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)

**REQ-094.5** 구 키 `default.client.oid`만 있는 경우와 두 키가 충돌하는 경우를 비교한다. → 구 키 단독은 `client0001`을 사용하고 충돌 시 새 키 값만 사용한다. 호환 기간은 없다.

- **충족** · 구 키만 있으면 기본값, 두 키가 있으면 새 키만 적용한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [CommonBeanConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CommonBeanConfig.java) · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java)
- 검사 · [ClientResolutionTest#newKeyOnly](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)

**REQ-094.6** 연관 회귀 시험과 매핑 우선·무효 앱 거부 사례를 실행한다. → 명시적 매핑이 기본값보다 우선하고 무효 앱을 기본값으로 우회하지 않는다. 기존 소비자 회귀가 없다.

- **충족** · 명시적 매핑에 권한이 없거나 비활성이면 기본값으로 우회하지 않는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [CommonBeanConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CommonBeanConfig.java) · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java)
- 검사 · [ClientResolutionTest#mappedClientWinsOrDenies](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)


<a id="req-095"></a>
## REQ-095 · 식별 실패 · 출시 · 충족

**REQ-095.1** 미등록·비활성·권한 없는 Client를 각각 지정하면 세 경우 모두 진입이 거부된다.

- **충족** · 미등록·비활성·권한 없는 앱에 진입할 수 없다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java)
- 검사 · [ClientResolutionTest#mappedClientWinsOrDenies](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)

**REQ-095.2** 유효한 기본 앱을 설정해도 우회하지 않는다. 매핑 자체가 없는 93번 사례만 기본값을 사용한다.

- **충족** · 무효 매핑 시 기본 앱을 조회하지 않는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [RequestClientResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/RequestClientResolver.java)
- 검사 · [ClientResolutionTest#mappedClientWinsOrDenies](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java) · [ClientResolutionTest#defaultNeedsPermission](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientResolutionTest.java)


<a id="req-096"></a>
## REQ-096 · 로그아웃 범위 · 출시 · 충족

**REQ-096.1** 두 접속에서 현재 세션 로그아웃은 한쪽만, 전체 로그아웃은 양쪽을 종료한다.

- **충족** · 독립된 두 세션에서 현재 접속과 전체 접속 종료를 구분한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl) · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [SecurityLogoutSuccessHandler](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityLogoutSuccessHandler.java) · [DefaultLoginInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLoginInterService.java)
- 검사 · [check-hr-minimal-server.py#check_logout_scopes](../../tools/verification/check-hr-minimal-server.py)

**REQ-096.2** 계정 비활성화 후에는 다른 기기의 기존 요청도 모두 거부된다.

- **충족** · 퇴직 처리 이후 두 기존 접속의 보호된 HR 조회와 재인증을 거부한다.
- 모듈과 직접·간접 소비자 · [common-impl](../ref/now-inter.md#common-impl)
- 구현 · [DefaultLoginInterService](../../adapters/integration/common-impl/src/main/java/com/nowone/common/service/impl/DefaultLoginInterService.java)
- 검사 · [check-hr-minimal-server.py#check_hr_deactivation](../../tools/verification/check-hr-minimal-server.py)


<a id="req-097"></a>
## REQ-097 · 로그아웃 이동 · 출시 · 충족

**REQ-097.1** 로그아웃 시 CtClientUri의 LOGOUT 주소로 이동하고 미설정 시 시스템 기본 경로를 사용한다.

- **충족** · 유효한 LOGOUT 경로 또는 기본 경로만 선택한다. 요청·세션이 임의로 지정한 URL을 무시한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [ClientConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/ClientConfig.java) · [SecurityLogoutSuccessHandler](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityLogoutSuccessHandler.java)
- 검사 · [ClientNavigationTest#logoutIgnoresUserDestination](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientNavigationTest.java) · [ClientNavigationTest#registeredLogoutForBrowserAndAjax](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientNavigationTest.java)

**REQ-097.2** AJAX에는 처리 결과와 허용된 이동 정보만 반환하며 임의 목적지로 보내지 않는다.

- **충족** · AJAX는 리디렉션 대신 이동 정보만 제공하고 외부 주소나 잘못된 경로는 거절한다.
- 모듈과 직접·간접 소비자 · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [ClientNavigation](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/ClientNavigation.java) · [SecurityLogoutSuccessHandler](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityLogoutSuccessHandler.java)
- 검사 · [ClientNavigationTest#registeredLogoutForBrowserAndAjax](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientNavigationTest.java) · [ClientNavigationTest#invalidPathFallsBackToLogin](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientNavigationTest.java)


<a id="req-098"></a>
## REQ-098 · 설정 우선순위 · 출시 · 충족

**REQ-098.1** 플랫폼·회사·Client·역할 또는 사용자 유형에 서로 다른 값을 지정해 허용된 편의 설정의 적용 순서를 확인한다.

- **충족** · 모듈·회사·Client·역할 또는 사용자 유형을 순서대로 적용한다. 호출자가 검증한 Client·대상별 값을 전달한다.
- 모듈과 직접·간접 소비자 · [now-share-api](../ref/now-share.md#now-share-api)
- 구현 · [ShareSetting](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareSetting.java) · [ShareConfigService](../../components/reference/api/src/main/java/com/nowone/share/service/ShareConfigService.java)
- 검사 · [ShareConfigDefinitionsTest#upgradesOnlyUnchangedDefaults](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareConfigDefinitionsTest.java) · [ShareSettingsIntegrationTest#readsModuleAndCompanyValues](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareSettingsIntegrationTest.java)

**REQ-098.2** 하위 보안 설정은 강화만 가능하며 약화 시도 뒤에도 상위 제한이 유효하다.

- **충족** · 최솟값·최댓값 정책에서 상위 제한의 약화를 방지하고 회사 변경 시 거절한다.
- 모듈과 직접·간접 소비자 · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [ShareSetting](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareSetting.java) · [DefaultShareConfigService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareConfigService.java)
- 검사 · [ShareConfigDefinitionsTest#preservesStricterLimits](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareConfigDefinitionsTest.java) · [ShareModelCacheIntegrationTest#protectsDefinitionAndOwnerAcrossGroups](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)


<a id="req-099"></a>
## REQ-099 · 설정 소유자 · 출시 · 충족

**REQ-099.1** XML·YAML 시작 설정과 소유 모듈별 운영 설정을 구분해 관리 화면에서 값과 출처를 확인한다.

- **충족** · 공개 시작값과 회사 변경값을 구분해 값과 출처를 표시하고 시작값 편집을 차단했다. LoginConfig·CtClient의 DB 출처와 환경 설정을 브라우저에서 확인했다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql)
- 구현 · [ShareConfigDefinitions](../../components/reference/application/src/main/java/com/nowone/share/service/impl/ShareConfigDefinitions.java) · [ShareSettingsGqlService](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/service/ShareSettingsGqlService.java) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [ShareConfigDefinitionsTest#protectsStartupOwner](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareConfigDefinitionsTest.java) · [settings.test.ts](../../ui/runtime/test/settings.test.ts) · [ShareSettingsIntegrationTest#readsModuleAndCompanyValues](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareSettingsIntegrationTest.java) · [browser.mjs](../../ui/runtime/test/browser.mjs)

**REQ-099.2** 운영 설정을 바꿔도 다른 소유자의 값이나 서버 시작 설정을 덮지 않는다.

- **충족** · 서버 시작 설정이나 타 소유자 키는 ShareConfig 등록을 거부한다. 기존 키 변경도 차단한다.
- 모듈과 직접·간접 소비자 · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [ShareSetting](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareSetting.java) · [DefaultShareConfigService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareConfigService.java)
- 검사 · [ShareConfigDefinitionsTest#protectsStartupOwner](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareConfigDefinitionsTest.java) · [ShareModelCacheIntegrationTest#protectsDefinitionAndOwnerAcrossGroups](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)


<a id="req-100"></a>
## REQ-100 · 기본값 · 출시 · 충족

**REQ-100.1** 초기에는 모듈 기본값을 읽고 관리자가 바꾼 항목만 DB에 저장한다.

- **충족** · 모듈 기본값은 DB에 넣지 않고 변경분만 저장한다. 삭제 시 기본값으로 되돌아간다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DefaultShareModelInterService](../../components/reference/application/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java) · [DefaultShareConfigService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareConfigService.java)
- 검사 · [ShareModelCacheIntegrationTest#usesModuleDefaultsUntilOverride](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java) · [ShareSettingsIntegrationTest#readsModuleAndCompanyValues](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareSettingsIntegrationTest.java)

**REQ-100.2** 기본값이 바뀐 버전으로 갱신해도 운영자 변경값은 유지되고 미변경 항목만 새 기본값을 쓴다.

- **충족** · 같은 키로 기본값과 화면 그룹을 바꿔 읽어도 기존 변경분이 우선하고 미변경 설정만 새 기본값을 쓴다.
- 모듈과 직접·간접 소비자 · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [ShareConfigDefinitions](../../components/reference/application/src/main/java/com/nowone/share/service/impl/ShareConfigDefinitions.java) · [ShareSetting](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareSetting.java)
- 검사 · [ShareConfigDefinitionsTest#upgradesOnlyUnchangedDefaults](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareConfigDefinitionsTest.java)


<a id="req-101"></a>
## REQ-101 · 설정 정의 · 출시 · 충족

**REQ-101.1** META-INF/now/config.json 정의 하나로 관리 UI의 형식 검사와 Java 접근 결과가 일치한다.

- **충족** · 실제 관리자 GraphQL에서 비로그인 거부 후 공개 정의·변경값·출처를 Java 조회와 비교한다. 편집기 검사와 서버 검사도 함께 검증한다.
- 모듈과 직접·간접 소비자 · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [ShareConfigDefinitions](../../components/reference/application/src/main/java/com/nowone/share/service/impl/ShareConfigDefinitions.java) · [ShareSetting](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareSetting.java) · [settings.ts](../../ui/runtime/src/domain/settings.ts) · [operations.json](../../ui/runtime/src/data/operations.json)
- 검사 · [settings.test.ts](../../ui/runtime/test/settings.test.ts) · [ShareModelCacheIntegrationTest#refusesInvalidTypedOverride](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java) · [ShareSettingsIntegrationTest#readsModuleAndCompanyValues](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareSettingsIntegrationTest.java)

**REQ-101.2** 잘못된 형식은 저장되지 않고 정의를 다시 읽어도 관리 중인 소스 파일이 바뀌지 않는다.

- **충족** · 메타데이터를 읽기만 하고 잘못된 값은 저장과 이벤트 발행 전에 거부한다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DefaultShareConfigService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareConfigService.java) · [ShareConfigDefinitions](../../components/reference/application/src/main/java/com/nowone/share/service/impl/ShareConfigDefinitions.java)
- 검사 · [ShareModelCacheIntegrationTest#refusesInvalidTypedOverride](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java) · [ShareConfigDefinitionsTest#distinguishesDuplicateAndMalformedKeys](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareConfigDefinitionsTest.java)


<a id="req-102"></a>
## REQ-102 · 설정 키 · 출시 · 충족

**REQ-102.1** 모듈 키와 ssx.default.* 공통 키를 등록하고 화면 그룹을 옮겨도 같은 키로 기존 값을 조회한다.

- **충족** · 모듈 키와 ssx.default 공통 키를 등록하고 화면 그룹 이동과 무관하게 기존 값을 읽는다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [config.json](../../components/reference/application/src/main/resources/META-INF/now/config.json) · [DefaultShareModelInterService](../../components/reference/application/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java)
- 검사 · [ShareModelCacheIntegrationTest#usesModuleDefaultsUntilOverride](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java) · [ShareConfigDefinitionsTest#upgradesOnlyUnchangedDefaults](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareConfigDefinitionsTest.java)

**REQ-102.2** 같은 키를 다른 설정에 중복 사용하거나 잘못된 형식으로 등록한 경우 검증에서 구분한다.

- **충족** · 정의 중복과 키 형식 오류를 구별하고 기존 등록 키를 다른 그룹에 중복 등록하는 요청도 거절한다.
- 모듈과 직접·간접 소비자 · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [ShareConfigDefinitions](../../components/reference/application/src/main/java/com/nowone/share/service/impl/ShareConfigDefinitions.java) · [ShareSetting](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareSetting.java) · [DefaultShareConfigService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareConfigService.java)
- 검사 · [ShareConfigDefinitionsTest#distinguishesDuplicateAndMalformedKeys](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareConfigDefinitionsTest.java) · [ShareModelCacheIntegrationTest#protectsDefinitionAndOwnerAcrossGroups](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)


<a id="req-103"></a>
## REQ-103 · 캐시 수명 · 출시 · 충족

**REQ-103.1** 로컬 만료를 예시로 5분으로 설정한다. 커밋 후 해당 항목이 갱신되고 롤백 후 이전 값이 유지된다.

- **충족** · 가상 시계로 Caffeine 5분의 직전·정각을 비교했다. 커밋된 설정·코드·IP만 다시 조회되며 롤백은 만료를 연장하지 않는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [CacheConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CacheConfig.java) · [DefaultShareModelInterService](../../components/reference/application/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java)
- 검사 · [ShareModelCacheIntegrationTest](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java) · [CacheConfigTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CacheConfigTest.java) · [ShareModelCacheIntegrationTest#fiveMinuteCommitAndRollback](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)

**REQ-103.2** 공유 캐시의 만료를 다르게 지정하면 공급자 설정을 따른다. 로컬 5분이 강제되지 않는다.

- **충족** · 캐시 공급자별 만료 설정과 양수 TTL 전달을 확인한다.
- 모듈과 직접·간접 소비자 · [common](../ref/now-inter.md#common) · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [CacheConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CacheConfig.java) · [AbstractSolidCache](../../adapters/integration/common/src/main/java/com/nowone/common/abst/AbstractSolidCache.java)
- 검사 · [ShareCacheTtlDelegationTest](../../components/reference/application/src/test/java/com/nowone/share/inter/impl/ShareCacheTtlDelegationTest.java) · [CacheConfigTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CacheConfigTest.java)


<a id="req-104"></a>
## REQ-104 · 캐시 구성 · 출시 · 충족

**REQ-104.1** Caffeine과 SolidCache 각각으로 저장·조회·무효화·만료를 확인한다.

- **충족** · 동일 시계에서 로컬 5분과 H2 공유 1분·10분을 구별해 조회·만료·삭제를 확인했다. 별도 공유 서버 없이 공급자별 수명 설정을 검증했다.
- 모듈과 직접·간접 소비자 · [common](../ref/now-inter.md#common) · [now-cm-cache](../ref/now-cm.md#now-cm-cache)
- 구현 · [DefaultCmCache](../../platform/cache/src/main/java/com/nowone/cm/cache/impl/DefaultCmCache.java) · [AbstractSolidCache](../../adapters/integration/common/src/main/java/com/nowone/common/abst/AbstractSolidCache.java)
- 검사 · [DefaultCmCacheTest](../../platform/cache/src/test/java/com/nowone/cm/cache/impl/DefaultCmCacheTest.java) · [ShareCacheTtlContractTest](../../components/reference/persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheTtlContractTest.java) · [ShareCacheTtlContractTest#localAndSharedLifetimes](../../components/reference/persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheTtlContractTest.java)

**REQ-104.2** 선택한 공유 또는 혼합 구성에서 항목별 만료 정책이 적용되고 미설치 공급자 연결을 요구하지 않는다.

- **충족** · 동일 시계에서 로컬 5분과 H2 공유 1분·10분을 구별해 조회·만료·삭제를 확인했다. 별도 공유 서버 없이 공급자별 수명 설정을 검증했다.
- 모듈과 직접·간접 소비자 · [common](../ref/now-inter.md#common) · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-cache](../ref/now-cm.md#now-cm-cache)
- 구현 · [CacheConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/CacheConfig.java) · [AbstractSolidCache](../../adapters/integration/common/src/main/java/com/nowone/common/abst/AbstractSolidCache.java) · [DefaultCmCache](../../platform/cache/src/main/java/com/nowone/cm/cache/impl/DefaultCmCache.java)
- 검사 · [CacheConfigTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CacheConfigTest.java) · [ShareCacheTtlDelegationTest](../../components/reference/application/src/test/java/com/nowone/share/inter/impl/ShareCacheTtlDelegationTest.java) · [ShareCacheTtlContractTest#localAndSharedLifetimes](../../components/reference/persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareCacheTtlContractTest.java)


<a id="req-105"></a>
## REQ-105 · 캐시 운영 · 후속 · 충족

- **충족** · 로그인한 회사 관리자만 자사 설정, 공통 IP, 분류별 공통 코드 캐시를 초기화하고 최근 처리 이력과 통계를 조회할 수 있다. 인증 키와 전체 삭제는 선택할 수 없다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [CacheOperations](../../components/reference/application/src/main/java/com/nowone/share/service/impl/CacheOperations.java) · [ShareModelCacheListener](../../components/reference/application/src/main/java/com/nowone/share/service/event/ShareModelCacheListener.java)
- 검사 · [CacheOperationsTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/CacheOperationsTest.java) · [ShareModelCacheIntegrationTest](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)


<a id="req-106"></a>
## REQ-106 · 코드 참조 · 출시 · 충족

**REQ-106.1** 운영 코드는 ShareCode OID로, 고정 코드는 enum 값으로 저장·조회한다.

- **충족** · 직위·직급·직책 OID와 고정 재직 상태 값을 별도로 저장·재조회하고 정의되지 않은 상태를 거부한다.
- 모듈과 직접·간접 소비자 · [now-cm-cmm](../ref/now-cm.md#now-cm-cmm) · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-hr-persistence-jpa](../ref/now-hr.md#now-hr-persistence-jpa)
- 구현 · [HrUserJPAdapterRepository](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java) · [HrUserTransitionPolicy](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrUserTransitionPolicy.java) · [UserStatusType](../../platform/core/base/src/main/java/com/nowone/cm/constant/UserStatusType.java) · [HrCodeReferences](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrCodeReferences.java)
- 검사 · [HrUserLifecycleIntegrationTest#preservesOldPositionButRejectsStaleSelection](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [DefaultHrUserServiceTest#add_shouldRejectUserStatusNotDefinedByUserStatusTypeBeforeSaving](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java)

**REQ-106.2** 표시명을 변경해도 기존 OID 참조가 같은 항목을 가리킨다.

- **충족** · 명칭 변경을 커밋하면 같은 OID로 새 명칭이 조회된다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [DefaultShareModelInterService](../../components/reference/application/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java)
- 검사 · [ShareModelCacheIntegrationTest#renamedDisabledCodeRemainsReadableButCannotBeSelected](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java)


<a id="req-107"></a>
## REQ-107 · 비활성 코드 · 출시 · 충족

**REQ-107.1** 코드를 비활성화하면 신규 선택 목록에서 빠지고 기존 데이터와 이력의 명칭은 유지된다.

- **충족** · 비활성화하면 선택 캐시에서 제외하고 기존 사용자와 소속 이력은 유형별 OID 조회로 명칭을 보완한다.
- 모듈과 직접·간접 소비자 · [now-hr-graphql](../ref/now-hr.md#now-hr-graphql) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DefaultShareModelInterService](../../components/reference/application/src/main/java/com/nowone/share/inter/impl/DefaultShareModelInterService.java) · [HrCodeLabels](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/service/impl/HrCodeLabels.java) · [DefaultHrUserGqlService](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlService.java) · [DefaultHrGroupUserGqlService](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlService.java)
- 검사 · [ShareModelCacheIntegrationTest#renamedDisabledCodeRemainsReadableButCannotBeSelected](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java) · [DefaultHrGroupUserGqlServiceTest#keepsDisabledJobNameInHistory](../../components/organization/graphql/src/test/java/com/nowone/hr/graphql/service/impl/DefaultHrGroupUserGqlServiceTest.java) · [DefaultHrUserGqlServiceTest#keepsDisabledPositionAndActiveGradeAndDutyInPage](../../components/organization/graphql/src/test/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlServiceTest.java)

**REQ-107.2** 기존 화면에서 뒤늦게 보낸 신규 지정 요청도 거부한다.

- **충족** · 업무 변경 트랜잭션에서 지정할 코드를 잠그고 최신 상태와 유형을 확인한다. 기존 참조 유지 외에 비활성 코드를 지정하면 저장 전에 거부한다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [ShareCodeInterService](../../components/reference/api/src/main/java/com/nowone/share/inter/ShareCodeInterService.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java) · [HrCodeReferences](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrCodeReferences.java) · [DefaultHrUserService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java) · [DefaultHrGroupUserService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)
- 검사 · [ShareModelCacheIntegrationTest#renamedDisabledCodeRemainsReadableButCannotBeSelected](../../components/reference/application/src/test/java/com/nowone/share/service/event/ShareModelCacheIntegrationTest.java) · [HrUserLifecycleIntegrationTest#preservesOldPositionButRejectsStaleSelection](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [DefaultHrGroupUserServiceTest#rejectsDisabledJobWithoutChangingMembership](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java)


<a id="req-108"></a>
## REQ-108 · 코드 배포 · 후속 · 충족

- **충족** · 모듈의 META-INF/nowone/codes.json에서 type, policy, code, name 배열을 읽는다. SYSTEM은 배포만, STANDARD는 운영 표시값 편집, EXTENDABLE은 추가와 추가분 삭제, USER는 일반 편집을 허용한다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [CodeCatalog](../../components/reference/application/src/main/java/com/nowone/share/service/impl/CodeCatalog.java) · [CodeDeployment](../../components/reference/application/src/main/java/com/nowone/share/service/impl/CodeDeployment.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java)
- 검사 · [ShareCodeConcurrentOrderTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)


<a id="req-109"></a>
## REQ-109 · 코드와 그룹 · 출시 · 충족

**REQ-109.1** 평면 분류를 ShareCode로, 부모·자식이 있는 분류를 ShareGroup으로 저장해 다시 조회한다.

- **충족** · 평면 코드의 유형별 순번 저장과 계층 그룹의 하위 트리 유지 및 재조회를 구분한다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java)
- 검사 · [ShareCodeConcurrentOrderTest#concurrentAddsReturnAndPersistDistinctOrders](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareGroupTreeIntegrationTest#movingRootToFrontAndAfterSiblingKeepsSubtrees](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java)

**REQ-109.2** 고유 규칙을 가진 별도 업무는 공통 코드 변경으로 해당 규칙이 우회되지 않는다.

- **충족** · 사용자 상태·입사 규칙은 HR이 직접 검증하며 직위·직급·직책 OID를 바꾸어도 상태가 변경되지 않는다.
- 모듈과 직접·간접 소비자 · [now-cm-cmm](../ref/now-cm.md#now-cm-cmm) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [HrUserTransitionPolicy](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrUserTransitionPolicy.java) · [HrCodeReferences](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrCodeReferences.java) · [UserStatusType](../../platform/core/base/src/main/java/com/nowone/cm/constant/UserStatusType.java)
- 검사 · [DefaultHrUserServiceTest#add_rejectsEmployeeAdmissionBypass](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java) · [DefaultHrUserServiceTest#add_shouldRejectUserStatusNotDefinedByUserStatusTypeBeforeSaving](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/DefaultHrUserServiceTest.java) · [HrUserLifecycleIntegrationTest#preservesOldPositionButRejectsStaleSelection](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java)


<a id="req-110"></a>
## REQ-110 · 계층 상태 · 출시 · 충족

**REQ-110.1** 상위 노드를 비활성화하면 하위 노드의 실효 사용이 제한되고 원래 itemStatus는 유지된다.

- **충족** · 공유 그룹의 활성 목록·건수와 공개·로그인 메뉴에서 조상이 비활성인 경로를 제외한다. 자손의 저장 상태는 변경하지 않는다. 조직은 기존 인사 상태 전파 규칙을 유지한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-am-application](../ref/now-am.md#now-am-application) · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java) · [ShareGroupJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java) · [AbstractTreeService](../../platform/transaction/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java) · [DefaultAmResourceService](../../components/authorization/application/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java) · [AmResourceEventListener](../../components/authorization/application/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java) · [db.query.common.xml](../../solutions/admin/src/main/resources/dbquery/db.query.common.xml)
- 검사 · [ShareGroupTreeIntegrationTest#preservesLocalStatusesAndAppliesAncestorStatusToActiveQueries](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java) · [CompanyIsolationTest#migratesVisibilityWithoutGrantingApi](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java)

**REQ-110.2** 다시 활성화해도 원래 비활성이던 자식은 활성화되지 않는다.

- **충족** · 상위 복원 시 원래 활성인 메뉴와 공유 그룹 자식이 다시 표시되고 원래 비활성인 손자는 비활성을 유지한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-am-application](../ref/now-am.md#now-am-application) · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java) · [ShareGroupJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java) · [AbstractTreeService](../../platform/transaction/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java) · [DefaultAmResourceService](../../components/authorization/application/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java) · [AmResourceEventListener](../../components/authorization/application/src/main/java/com/nowone/am/service/event/AmResourceEventListener.java) · [db.query.common.xml](../../solutions/admin/src/main/resources/dbquery/db.query.common.xml)
- 검사 · [ShareGroupTreeIntegrationTest#preservesLocalStatusesAndAppliesAncestorStatusToActiveQueries](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java) · [CompanyIsolationTest#migratesVisibilityWithoutGrantingApi](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java)


<a id="req-111"></a>
## REQ-111 · 이동 · 출시 · 충족

**REQ-111.1** 같은 유형 내 이동 후 대상과 모든 자손의 경로가 새 부모와 일치한다.

- **충족** · 상위 이동 후 대상과 자손 경로·깊이 및 동시 순서 변경을 검증한다.
- 모듈과 직접·간접 소비자 · [now-cm-service](../ref/now-cm.md#now-cm-service) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [AbstractTreeService](../../platform/transaction/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java) · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java)
- 검사 · [ShareGroupTreeIntegrationTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java) · [AbstractTreeServiceTest](../../platform/transaction/src/test/java/com/nowone/cm/service/abst/AbstractTreeServiceTest.java)

**REQ-111.2** 순환·다른 회사·허용하지 않은 유형 이동은 거부되고 기존 관계가 유지된다.

- **충족** · 순환·미등록·다른 유형의 부모를 거부하고 두 회사 스키마를 전환해 다른 회사의 부모로 이동할 수 없으며 기존 관계와 정렬이 유지됨을 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-multi-tenant](../ref/now-inter.md#now-cm-multi-tenant) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java) · [ShareGroupJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java) · [SchemaCurrentTenantIdentifierResolver](../../adapters/persistence/tenancy/src/main/java/com/nowone/cm/tenant/SchemaCurrentTenantIdentifierResolver.java)
- 검사 · [ShareGroupTreeIntegrationTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java) · [SchemaCurrentTenantIdentifierResolverTest](../../adapters/persistence/tenancy/src/test/java/com/nowone/cm/tenant/SchemaCurrentTenantIdentifierResolverTest.java) · [CompanyIsolationTest#rejectsCrossCompanyParent](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CompanyIsolationTest.java)


<a id="req-112"></a>
## REQ-112 · 삭제 · 출시 · 충족

**REQ-112.1** 자식 없는 노드와 비활성 자식만 있는 노드를 각각 삭제해 후자는 기본 거부됨을 확인한다.

- **충족** · 공유 그룹의 비활성 직계 자식도 부모 삭제를 차단한다. 자식 삭제 뒤 부모 삭제는 성공한다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java) · [ShareGroupJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java)
- 검사 · [ShareGroupTreeIntegrationTest#preventsOrphansEvenWhenOnlyChildIsDisabled](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java)

**REQ-112.2** 도메인별 대체 정책이 있으면 지정한 자식만 삭제·승격·이동되고 고아 노드가 남지 않는다.

- **충족** · 삭제 전 모든 직계 자식의 처리 계획을 검증한다. 삭제·승격·이동 후 부모와 경로를 확인하며 누락된 계획은 변경 전에 거부한다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application)
- 구현 · [DefaultHrGroupService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java) · [ShareGroupService](../../components/reference/api/src/main/java/com/nowone/share/service/ShareGroupService.java) · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java)
- 검사 · [DefaultHrGroupLifecyclePolicyTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupLifecyclePolicyTest.java) · [ShareGroupTreeIntegrationTest#resolvesEveryChildBeforeRemoval](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java)


<a id="req-113"></a>
## REQ-113 · 복원 · 후속 · 충족

- **충족** · 공통 그룹에 삭제 작업 식별자와 직전 상태를 기록한다. 원래 부모를 우선하고 삭제된 부모 대신 이동 권한이 있는 대체 위치를 사용한다. 같은 삭제 작업만 경로와 깊이를 다시 계산한다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java) · [ShareGroupJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java) · [ShareGroupEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareGroupEntity.java)
- 검사 · [ShareGroupTreeIntegrationTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java)


<a id="req-114"></a>
## REQ-114 · 조회 · 출시 · 충족

**REQ-114.1** 전체 조회 결과를 지연·깊이 제한·혼합·경로·하위 트리·페이지별 조회 결과와 같은 범위로 비교한다.

- **충족** · 공유 그룹의 전체 결과를 지연 자식 조회, 깊이 제한, 최초 깊이와 이후 하위 조회의 조합, 부분 경로, 하위 트리와 페이지에 대조했다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java) · [ShareGroupJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java)
- 검사 · [ShareGroupTreeIntegrationTest#readsConsistentPathsDepthChildrenAndLastPage](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java)

**REQ-114.2** 마지막 페이지와 자식 없는 노드에서 결과가 중복되거나 누락되지 않는다.

- **충족** · 공유 그룹의 활성 5건을 2건씩 조회해 마지막 페이지와 범위 밖 빈 페이지, 리프의 빈 자식 결과를 확인했다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareGroupService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java) · [ShareGroupJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java)
- 검사 · [ShareGroupTreeIntegrationTest#readsConsistentPathsDepthChildrenAndLastPage](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java)


<a id="req-115"></a>
## REQ-115 · 트리 권한 · 출시 · 충족

**REQ-115.1** 상위는 볼 수 없고 하위만 허용된 사용자로 자식 승격·경로 제한·하위 숨김과 적용한 맞춤 정책을 확인한다.

- **충족** · 가려진 부모 아래에서 자식 승격·경로 제한·하위 숨김과 솔루션의 표시 정책을 대조한다.
- 모듈과 직접·간접 소비자 · [now-am-application](../ref/now-am.md#now-am-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql)
- 구현 · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [ShareGroupVisibility](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/service/ShareGroupVisibility.java) · [DefaultShareGroupGqlService](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/service/impl/DefaultShareGroupGqlService.java)
- 검사 · [DefaultAmAccessCheckerTest](../../components/authorization/application/src/test/java/com/nowone/am/inter/impl/DefaultAmAccessCheckerTest.java) · [ShareGroupVisibilityTest#protectsEveryRead](../../components/reference/graphql/src/test/java/com/nowone/share/graphql/service/impl/ShareGroupVisibilityTest.java)

**REQ-115.2** 목록·검색·직접 조회에서 권한 없는 상위 노드의 상세정보를 읽을 수 없다.

- **충족** · 동일 정책을 목록·페이징·건수·검색·상세·수정에 적용해 비허용 부모의 정보와 원래 경로를 보호한다.
- 모듈과 직접·간접 소비자 · [now-am-application](../ref/now-am.md#now-am-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql)
- 구현 · [DefaultAmAccessChecker](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/DefaultAmAccessChecker.java) · [ShareGroupVisibility](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/service/ShareGroupVisibility.java) · [DefaultShareGroupGqlService](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/service/impl/DefaultShareGroupGqlService.java)
- 검사 · [AmGraphQLAuthorizationTest](../../components/authorization/graphql/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java) · [ShareGroupVisibilityTest#protectsEveryRead](../../components/reference/graphql/src/test/java/com/nowone/share/graphql/service/impl/ShareGroupVisibilityTest.java)


<a id="req-116"></a>
## REQ-116 · 그리드 공통화 · 출시 · 충족

**REQ-116.1** 같은 CmGrid 호출로 DataTables와 Tabulator에서 조회·선택·갱신하고 A2UI로 전달한 결과를 비교한다.

- **충족** · 공통 CmGrid에서 같은 행 선택·편집·저장·조회 후 값과 요청 본문을 DataTables와 Tabulator에서 비교했다.
- 구현 · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [grid.ts](../../ui/runtime/src/domain/grid.ts) · [Grid.tsx](../../ui/runtime/src/Grid.tsx) · [EditableGrid.tsx](../../ui/runtime/src/EditableGrid.tsx)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs)

**REQ-116.2** 구현을 바꾸거나 화면을 다시 열어도 이전 이벤트가 중복 처리되지 않는다.

- **충족** · Tabulator 화면에서 DataTables 화면으로 전환 후 돌아와도 한 번의 수정에 저장 및 재조회가 각 1회 발생한다.
- 구현 · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [grid.ts](../../ui/runtime/src/domain/grid.ts) · [Grid.tsx](../../ui/runtime/src/Grid.tsx) · [EditableGrid.tsx](../../ui/runtime/src/EditableGrid.tsx)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs)


<a id="req-117"></a>
## REQ-117 · 그리드 선택 · 출시 · 충족

**REQ-117.1** 기본 일반 목록은 DataTables, 편집 중심 화면은 Tabulator로 열린다.

- **충족** · 일반 Grid는 DataTables, 편집형 InputGrid는 Tabulator로 선택한다. 브라우저에서 두 엔진의 표 표시와 편집 창을 검사했다.
- 구현 · [grid.ts](../../ui/runtime/src/domain/grid.ts) · [Grid.tsx](../../ui/runtime/src/Grid.tsx) · [EditableGrid.tsx](../../ui/runtime/src/EditableGrid.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx)
- 검사 · [grid.test.ts](../../ui/runtime/test/grid.test.ts) · [browser.mjs](../../ui/runtime/test/browser.mjs)

**REQ-117.2** 화면·솔루션·유형 지정값을 순서대로 제거하면 다음 우선순위와 플랫폼 기본값이 적용된다.

- **충족** · 화면, 솔루션, 유형, 플랫폼 순으로 지정값을 제거하며 다음 엔진이 선택되는지 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-webui](../ref/ui-components.md#now-cm-webui) · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [grid.ts](../../ui/runtime/src/domain/grid.ts) · [Grid.tsx](../../ui/runtime/src/Grid.tsx) · [EditableGrid.tsx](../../ui/runtime/src/EditableGrid.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java) · [admin.html](../../ui/components/src/main/resources/templates/a2ui/admin.html)
- 검사 · [grid.test.ts](../../ui/runtime/test/grid.test.ts) · [browser.mjs](../../ui/runtime/test/browser.mjs)


<a id="req-118"></a>
## REQ-118 · 편집 방식 · 출시 · 충족

**REQ-118.1** 폼·모달에서 입력한 내용은 명시적으로 저장한 뒤 재조회하면 반영된다.

- **충족** · 입력 폼의 명시적 제출 뒤 목록 캐시를 무효화하고 실제 저장 결과를 재조회한다.
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx)
- 검사 · [A2uiBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java)

**REQ-118.2** 취소하거나 검증에 실패하면 서버 원본은 그대로다.

- **충족** · 필수값 오류에서 변경 API를 호출하지 않으며 확인을 취소하면 입력을 유지한다.
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [A2uiBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java)


<a id="req-119"></a>
## REQ-119 · 페이지 전환 · 출시 · 충족

**REQ-119.1** 편집 중 페이지를 바꿔 확인·차단·유지·자동 저장 정책별 이동 결과와 편집값을 확인한다.

- **충족** · 편집 중 페이지를 변경할 때 확인·차단·기존 편집 유지·저장 후 이동 정책을 각각 브라우저에서 검사했다.
- 모듈과 직접·간접 소비자 · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [grid.ts](../../ui/runtime/src/domain/grid.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [lifecycle.ts](../../ui/runtime/src/domain/lifecycle.ts) · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs)

**REQ-119.2** 이동 취소 또는 자동 저장 실패로 입력이 유실되지 않는다.

- **충족** · 확인을 취소하면 전송 없이 입력을 유지한다. 이동 중 저장 실패 응답 후 입력을 보존하고 성공 시에만 이동한다.
- 모듈과 직접·간접 소비자 · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [grid.ts](../../ui/runtime/src/domain/grid.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [lifecycle.ts](../../ui/runtime/src/domain/lifecycle.ts) · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs)


<a id="req-120"></a>
## REQ-120 · 다중 선택 · 후속 · 충족

- **충족** · 권한 13개 중 현재 페이지 10개와 검색 전체 13개를 분리했다. 제외한 한 건은 페이지 왕복 후에도 빠지고 저장 요청에는 12개만 포함됐다. 중간 조회 거부·타사 응답은 반영하지 않았다.
- 구현 · [Picker.tsx](../../ui/runtime/src/domain/Picker.tsx) · [policy.ts](../../ui/runtime/src/domain/policy.ts)
- 검사 · [pickerSelection.mjs](../../ui/runtime/test/pickerSelection.mjs) · [crud-admin.cjs](../../ui/runtime/test/js/crud-admin.cjs)


<a id="req-121"></a>
## REQ-121 · 일괄 동작 · 후속 · 충족

- **충족** · 메뉴·자원 그리드에서 선택한 권한을 일괄 등록한다. 서버가 같은 트랜잭션에서 모든 행의 사용 상태와 클라이언트를 다시 확인하고 화면은 최종 연결 목록과 대조한다.
- 모듈과 직접·간접 소비자 · [now-am-application](../ref/now-am.md#now-am-application) · [now-cm-service](../ref/now-cm.md#now-cm-service)
- 구현 · [DefaultAmResourceService](../../components/authorization/application/src/main/java/com/nowone/am/service/impl/DefaultAmResourceService.java) · [BatchTransactions](../../platform/transaction/src/main/java/com/nowone/cm/service/BatchTransactions.java) · [Actions.tsx](../../ui/runtime/src/domain/Actions.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [DefaultAmResourceServiceTest](../../components/authorization/application/src/test/java/com/nowone/am/service/impl/DefaultAmResourceServiceTest.java) · [pickerSelection.mjs](../../ui/runtime/test/pickerSelection.mjs)


<a id="req-122"></a>
## REQ-122 · 실행 자격 · 후속 · 충족

- **충족** · 메뉴·자원 권한 등록에서 선택한 대상을 저장 직전에 재조회한다. 유효 목록이 바뀌면 건수와 거절 사유를 표시하고 다시 확인받는다.
- 구현 · [eligibility.ts](../../ui/runtime/src/domain/eligibility.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [eligibility.test.ts](../../ui/runtime/test/eligibility.test.ts) · [pickerSelection.mjs](../../ui/runtime/test/pickerSelection.mjs)


<a id="req-123"></a>
## REQ-123 · 폼 · 출시 · 충족

**REQ-123.1** 같은 모델을 CmCrud와 A2UI의 자동·부분 맞춤·전용 폼으로 열어 저장 후 다시 읽는다.

- **충족** · 공통 코드 모델을 A2UI가 호출하는 공통 CmCrud의 자동·부분·전용 배치로 열었다. 배치별 저장과 재조회, 전용 배치에서 제외한 순서 값 보존을 브라우저에서 확인했다.
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [fields.json](../../ui/runtime/src/data/fields.json) · [Saved.tsx](../../ui/runtime/src/domain/Saved.tsx) · [input.ts](../../ui/runtime/src/domain/input.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs) · [A2uiBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)

**REQ-123.2** 화면을 맞춤 구성해도 공통 권한과 필수값 검증은 유지된다.

- **충족** · 자동·부분·전용 배치에서 필수 항목이 비면 저장되지 않는다. 숨김값을 표시하거나 작업을 추가하는 설정과 읽기 전용 변경을 거부한다. 별칭과 fragment도 서버에서 검사한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [api.ts](../../ui/runtime/src/network/api.ts) · [views.ts](../../ui/runtime/src/domain/views.ts) · [GraphQlFieldPolicy](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicy.java) · [input.ts](../../ui/runtime/src/domain/input.ts)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [templates.test.ts](../../ui/runtime/test/templates.test.ts) · [AmGraphQLAuthorizationTest](../../components/authorization/graphql/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java) · [GraphQlFieldPolicyTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicyTest.java) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)


<a id="req-124"></a>
## REQ-124 · 검증 · 출시 · 충족

**REQ-124.1** DBML과 도메인 제약의 유효 경계값은 통과하고 위반 입력은 화면에 해당 위치가 표시된다.

- **충족** · 공통 코드의 DBML 길이·필수·정렬 경계값을 서버와 화면에서 대조하고 잘못된 행과 열의 사유를 표시한다.
- 모듈과 직접·간접 소비자 · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql)
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [fields.json](../../ui/runtime/src/data/fields.json) · [input.ts](../../ui/runtime/src/domain/input.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [ShareCodeRules](../../components/reference/api/src/main/java/com/nowone/share/cmm/util/ShareCodeRules.java) · [ShareCodeMutationGqlController](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/controller/ShareCodeMutationGqlController.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ValidationPreview.tsx](../../ui/runtime/src/domain/ValidationPreview.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeConcurrentOrderTest#preservesBlankFieldsAndChecksLength](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeRowValidationTest#reportsAllCells](../../components/reference/graphql/src/test/java/com/nowone/share/graphql/controller/ShareCodeRowValidationTest.java)

**REQ-124.2** 화면 검사를 건너뛴 직접 요청도 서버에서 거부되어 원본이 바뀌지 않는다.

- **충족** · 직접 GraphQL로 보낸 길이 위반·오래된 수정값을 거부하고 다시 읽어 원본을 확인한다. 인사 상태 위반과 롤백을 함께 검사했다.
- 모듈과 직접·간접 소비자 · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [HrUserValidator](../../components/organization/application/src/main/java/com/nowone/hr/service/validator/HrUserValidator.java) · [ShareCodeRules](../../components/reference/api/src/main/java/com/nowone/share/cmm/util/ShareCodeRules.java) · [ShareCodeMutationGqlController](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/controller/ShareCodeMutationGqlController.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareCodeEntity.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)
- 검사 · [HrUserValidatorTest](../../components/organization/application/src/test/java/com/nowone/hr/service/validator/HrUserValidatorTest.java) · [HrUserRollbackFailureTest](../../components/organization/application/src/test/java/com/nowone/hr/service/event/HrUserRollbackFailureTest.java) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java) · [ShareCodeConcurrentOrderTest#rejectsStaleVersionAndDoesNotOverwrite](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)


<a id="req-125"></a>
## REQ-125 · 오류 수집 · 출시 · 충족

**REQ-125.1** 독립적인 여러 필드·행·열 오류를 한 번에 제출하면 각 위치와 사유가 함께 반환된다.

- **충족** · 여러 행의 독립된 오류를 행·열·필드·사유로 한꺼번에 반환하며 검증 요청만으로는 저장하지 않는다.
- 모듈과 직접·간접 소비자 · [now-cm-validator](../ref/now-cm.md#now-cm-validator) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql)
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [CmCompositeValidator](../../platform/core/validation/src/main/java/com/nowone/cm/dto/validator/impl/CmCompositeValidator.java) · [input.ts](../../ui/runtime/src/domain/input.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [ShareCodeRules](../../components/reference/api/src/main/java/com/nowone/share/cmm/util/ShareCodeRules.java) · [ShareCodeMutationGqlController](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/controller/ShareCodeMutationGqlController.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ValidationPreview.tsx](../../ui/runtime/src/domain/ValidationPreview.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [ValidatorContractTest](../../platform/core/validation/src/test/java/com/nowone/cm/validate/ValidatorContractTest.java) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeRowValidationTest#reportsAllCells](../../components/reference/graphql/src/test/java/com/nowone/share/graphql/controller/ShareCodeRowValidationTest.java) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java)

**REQ-125.2** 접근 거부·시스템 오류·한도 초과는 즉시 중단하고 이후 업무 처리가 실행되지 않는다.

- **충족** · 호출 권한·100행 제한과 시스템 예외를 검사한다. 101행 요청은 처리 전에 거부하고 예외 뒤 다음 행과 저장을 호출하지 않는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-share-api](../ref/now-share.md#now-share-api) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-graphql](../ref/now-share.md#now-share-graphql)
- 구현 · [api.ts](../../ui/runtime/src/network/api.ts) · [GraphQlFieldPolicy](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicy.java) · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [ShareCodeRules](../../components/reference/api/src/main/java/com/nowone/share/cmm/util/ShareCodeRules.java) · [ShareCodeMutationGqlController](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/controller/ShareCodeMutationGqlController.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java)
- 검사 · [templates.test.ts](../../ui/runtime/test/templates.test.ts) · [AmGraphQLAuthorizationTest](../../components/authorization/graphql/src/test/java/com/nowone/am/graphql/controller/AmGraphQLAuthorizationTest.java) · [GraphQlFieldPolicyTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicyTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeRowValidationTest#failsBeforeBusinessProcessing](../../components/reference/graphql/src/test/java/com/nowone/share/graphql/controller/ShareCodeRowValidationTest.java) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java)


<a id="req-126"></a>
## REQ-126 · 오류 안내 · 출시 · 충족

**REQ-126.1** 서버 기본 메시지와 화면 재정의 메시지를 각각 확인하고 errorId·correlationId로 원인 로그를 찾는다.

- **충족** · GraphQL 공개 오류의 기본 문구와 화면별 재정의, errorId·correlationId 표시 및 원본 로그 연결을 검증했다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [api.ts](../../ui/runtime/src/network/api.ts) · [GraphQlDataFetcherExceptionResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/exception/GraphQlDataFetcherExceptionResolver.java) · [publicError.ts](../../ui/runtime/src/network/publicError.ts)
- 검사 · [templates.test.ts](../../ui/runtime/test/templates.test.ts) · [GraphQlDataFetcherExceptionResolverContractTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/exception/GraphQlDataFetcherExceptionResolverContractTest.java) · [publicErrors.test.ts](../../ui/runtime/test/publicErrors.test.ts)

**REQ-126.2** 사용자 응답에 비밀값·내부 예외 상세가 노출되지 않는다.

- **충족** · GraphQL 처리 중 내부 예외, 비밀값과 dataMap을 공개 응답에서 제외한다. UI도 내부 예외와 암호 정보를 직접 표시하지 않는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [api.ts](../../ui/runtime/src/network/api.ts) · [GlobalErrorRestExceptionHandler](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/exception/GlobalErrorRestExceptionHandler.java) · [GraphQlDataFetcherExceptionResolver](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/exception/GraphQlDataFetcherExceptionResolver.java) · [publicError.ts](../../ui/runtime/src/network/publicError.ts)
- 검사 · [templates.test.ts](../../ui/runtime/test/templates.test.ts) · [GraphQlDataFetcherExceptionResolverContractTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/exception/GraphQlDataFetcherExceptionResolverContractTest.java) · [publicErrors.test.ts](../../ui/runtime/test/publicErrors.test.ts)


<a id="req-127"></a>
## REQ-127 · 메시지 관리 · 출시 · 충족

**REQ-127.1** 모듈 언어 JSON으로 서버와 화면에 같은 문구가 나오고 운영자가 바꾼 문구만 DB에 남는다.

- **충족** · 모듈 JSON의 등록된 공통 동작과 필드 문구를 서버와 UI에서 공유한다. H2에서 원문과 동일한 값은 저장하지 않는다. 미등록 화면 문구는 기존 번역을 유지한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-webui](../ref/ui-components.md#now-cm-webui) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareMessageService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareMessageService.java) · [ShareMessageJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareMessageJPAdapterRepository.java) · [AdminMessageController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminMessageController.java) · [messages.ts](../../ui/runtime/src/network/messages.ts) · [MessageForm.tsx](../../ui/runtime/src/domain/MessageForm.tsx) · [ko.json](../../ui/components/src/main/resources/META-INF/now/messages/ko.json) · [en.json](../../ui/components/src/main/resources/META-INF/now/messages/en.json)
- 검사 · [ShareMessageIntegrationTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareMessageIntegrationTest.java) · [AdminMessageControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminMessageControllerTest.java) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)

**REQ-127.2** 재정의를 제거하면 원본으로 돌아가며 다른 언어의 문구가 바뀌지 않는다.

- **충족** · 원문 복원과 원문 재입력 모두 해당 회사·언어·키만 삭제하며 다른 회사와 언어의 재정의는 유지된다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [DefaultShareMessageService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareMessageService.java) · [ShareMessageJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareMessageJPAdapterRepository.java) · [AdminMessageController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminMessageController.java) · [messages.ts](../../ui/runtime/src/network/messages.ts) · [MessageForm.tsx](../../ui/runtime/src/domain/MessageForm.tsx)
- 검사 · [ShareMessageIntegrationTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareMessageIntegrationTest.java) · [AdminMessageControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminMessageControllerTest.java) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-128"></a>
## REQ-128 · 언어 선택 · 출시 · 충족

**REQ-128.1** 로그인 전 세션·브라우저·Client·시스템, 로그인 후 세션·사용자·Client·회사·브라우저·기본값 순으로 설정을 하나씩 제거해 비교한다.

- **충족** · 로그인 전 세션·브라우저·Client·시스템, 로그인 후 세션·사용자·Client·회사·브라우저·시스템 순으로 지원 언어를 결정한다.
- 모듈과 직접·간접 소비자 · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java) · [preferences.ts](../../ui/runtime/src/domain/preferences.ts) · [auth.ts](../../ui/runtime/src/auth.ts) · [api.ts](../../ui/runtime/src/network/api.ts)
- 검사 · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts) · [templates.test.ts](../../ui/runtime/test/templates.test.ts)

**REQ-128.2** 상위 값이 없을 때만 다음 값이 적용되고 다른 사용자의 설정이 남지 않는다.

- **충족** · 개인 설정 키를 사용자·회사·Client로 분리한다. 지원하지 않는 값은 건너뛰고 세션이 끝나면 탭 선택을 해제한다.
- 구현 · [preferences.ts](../../ui/runtime/src/domain/preferences.ts) · [session.ts](../../ui/runtime/src/network/session.ts)
- 검사 · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-129"></a>
## REQ-129 · 날짜와 시간 · 출시 · 충족

**REQ-129.1** 같은 epoch 밀리초를 사용자·Client·회사·시스템 시간대 순으로 표시하고 다시 저장해 같은 시점인지 확인한다.

- **충족** · 시각 표시에서 사용자·Client·회사·시스템 시간대 순으로 선택한다. 날짜 변경 없는 편집은 원본 밀리초를 보존한다.
- 모듈과 직접·간접 소비자 · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java) · [preferences.ts](../../ui/runtime/src/domain/preferences.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts)
- 검사 · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts) · [policy.test.ts](../../ui/runtime/test/policy.test.ts)

**REQ-129.2** 자정 경계와 시간대 전환에도 업무 기준일과 날짜 전용 값이 하루씩 이동하지 않는다.

- **충족** · 자정과 일광절약 전환에 날짜 전용 값과 UTC 업무 일자를 보존한다. 원래 일자를 고치지 않으면 시각과 밀리초를 유지한다.
- 구현 · [preferences.ts](../../ui/runtime/src/domain/preferences.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts)
- 검사 · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts) · [policy.test.ts](../../ui/runtime/test/policy.test.ts) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts)


<a id="req-130"></a>
## REQ-130 · 표시 형식 · 후속 · 충족

- **충족** · 숫자·통화·일시·맞춤 형식과 설정 우선순위를 확인했다. 두 회사와 미인증 요청의 설정을 분리했고 표시를 바꿔도 편집 원본과 저장 요청, H2 정밀 소수 값이 같았다.
- 모듈과 직접·간접 소비자 · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [formatters.ts](../../ui/runtime/src/domain/formatters.ts) · [preferences.ts](../../ui/runtime/src/domain/preferences.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [DefaultAdminHttpModelService](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java)
- 검사 · [formatters.test.ts](../../ui/runtime/test/formatters.test.ts) · [formatterDisplay.mjs](../../ui/runtime/test/formatterDisplay.mjs) · [DefaultAdminHttpModelServiceTest](../../adapters/integration/web-admin-impl/src/test/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelServiceTest.java) · [AmountPrecisionIntegrationTest](../../adapters/persistence/jpa/src/test/java/com/nowone/cm/data/jpa/AmountPrecisionIntegrationTest.java)


<a id="req-131"></a>
## REQ-131 · 정밀도 · 후속 · 충족

- **충족** · 공통 BigDecimal 정책을 대표 정산 모델에 적용했다. 양수·음수 경계와 H2 DECIMAL(38,8) 왕복, 표시 자릿수 변경 후 원본 유지, 저장 범위 초과 및 타사·조회자 쓰기 거부를 검증했다. 기존 업무는 변경하지 않았다.
- 모듈과 직접·간접 소비자 · [now-cm-data](../ref/now-cm.md#now-cm-data)
- 구현 · [DecimalPolicy](../../platform/data/model/src/main/java/com/nowone/cm/data/decimal/DecimalPolicy.java)
- 검사 · [DecimalPolicyTest](../../platform/data/model/src/test/java/com/nowone/cm/data/decimal/DecimalPolicyTest.java) · [AmountPrecisionIntegrationTest](../../adapters/persistence/jpa/src/test/java/com/nowone/cm/data/jpa/AmountPrecisionIntegrationTest.java)


<a id="req-132"></a>
## REQ-132 · 정규화 · 출시 · 충족

**REQ-132.1** 허용된 입력만 규칙에 따라 정규화한 뒤 검증한 값이 저장된다.

- **충족** · 코드와 이름의 양끝 공백만 제거한다. 화면과 H2에서 길이 제한, 공백, 원문 설명과 저장된 값의 대조를 검증했다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [Actions.tsx](../../ui/runtime/src/domain/Actions.tsx) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [input.ts](../../ui/runtime/src/domain/input.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)
- 검사 · [policy.test.ts](../../ui/runtime/test/policy.test.ts) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java) · [share-code-changes.cjs](../../tools/verification/test/share-code-changes.cjs) · [ShareCodeConcurrentOrderTest#preservesBlankFieldsAndChecksLength](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)

**REQ-132.2** 공백이 있는 암호와 원문 보존 필드는 임의 변환하지 않는다.

- **충족** · 암호와 본문·설명은 공백을 보존한다. 편집 초안 저장소에서도 공백이 있는 본문을 재개방해 확인했다.
- 구현 · [Actions.tsx](../../ui/runtime/src/domain/Actions.tsx) · [auth.ts](../../ui/runtime/src/auth.ts) · [input.ts](../../ui/runtime/src/domain/input.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [policy.ts](../../ui/runtime/src/domain/policy.ts)
- 검사 · [templates.test.ts](../../ui/runtime/test/templates.test.ts) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java)


<a id="req-133"></a>
## REQ-133 · 기본값 · 출시 · 충족

**REQ-133.1** 신규 화면의 표시 초기값, 요청 누락 시 자동값, 서버 강제값을 다른 값으로 지정해 저장 결과를 비교한다.

- **충족** · 게시물의 기본 대표 여부, 요약 생략 시 본문으로부터 생성, 서버의 POST·HTML·소유자 강제 처리를 확인한다. 공통 코드는 순서 생략 시 유형별 다음 값이 DB에 남는다.
- 모듈과 직접·간접 소비자 · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [DefaultCmsContentBoardService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentBoardService.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)
- 검사 · [policy.test.ts](../../ui/runtime/test/policy.test.ts) · [DefaultCmsContentBoardServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentBoardServiceTest.java) · [ShareCodeConcurrentOrderTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts)

**REQ-133.2** 사용자 입력으로 서버 강제값을 바꾸지 못하며 명시한 일반 입력이 누락으로 처리되지 않는다.

- **충족** · 소유자·포맷·유형 조작값은 게시물 생성 인자에서 제외하며 서버가 값을 고정한다. 입력한 요약과 명시한 순번은 보존한다. 인사의 상태 직접 변경은 거부한다.
- 모듈과 직접·간접 소비자 · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [DefaultCmsContentBoardService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentBoardService.java) · [DefaultHrUserService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)
- 검사 · [policy.test.ts](../../ui/runtime/test/policy.test.ts) · [DefaultCmsContentBoardServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentBoardServiceTest.java) · [HrUserLifecycleIntegrationTest#rejectsItemStatusOverride](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [ShareCodeConcurrentOrderTest](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts)


<a id="req-134"></a>
## REQ-134 · 조건부 폼 · 후속 · 충족

- **충족** · 권한 주체를 속성으로 변경하면 선언한 두 값만 ATTR로 설정한다. 조건부 비활성·필수·숨김, 원본 보존, 계산 순서와 순환 거절 및 상세 접근 거부 시 편집 차단을 확인했다.
- 구현 · [conditions.ts](../../ui/runtime/src/domain/conditions.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [input.ts](../../ui/runtime/src/domain/input.ts)
- 검사 · [conditions.test.ts](../../ui/runtime/test/conditions.test.ts) · [conditionalForm.mjs](../../ui/runtime/test/conditionalForm.mjs)


<a id="req-135"></a>
## REQ-135 · 숨김·비활성 · 출시 · 충족

**REQ-135.1** 값이 있는 필드를 숨기거나 비활성화한 뒤 저장해 기존 값이 유지되는지 확인한다.

- **충족** · 읽기 전용과 숨김 값은 편집 전 원본을 사용한다. 소속 사용자 ID와 원본 키 변조를 무시하며 코드 설명은 빈 입력으로 지워지지 않는다.
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [input.ts](../../ui/runtime/src/domain/input.ts)
- 검사 · [policy.test.ts](../../ui/runtime/test/policy.test.ts) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)

**REQ-135.2** 명시적으로 허용된 초기화만 값을 지운다. 숨김만으로 삭제되지 않는다.

- **충족** · 코드 설명과 정렬 순서만 명시적으로 지우거나 초기화한다. 필드와 플래그의 동시 전송은 거부한다. 브라우저와 H2에서 원본 보존과 초기화를 확인했다.
- 모듈과 직접·간접 소비자 · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [input.ts](../../ui/runtime/src/domain/input.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)
- 검사 · [policy.test.ts](../../ui/runtime/test/policy.test.ts) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java) · [share-code-changes.cjs](../../tools/verification/test/share-code-changes.cjs) · [ShareCodeConcurrentOrderTest#preservesBlankFieldsAndChecksLength](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeConcurrentOrderTest#appliesClearAndDefaultOnlyToAllowedFields](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)


<a id="req-136"></a>
## REQ-136 · 복합 폼 · 출시 · 충족

**REQ-136.1** 상위 폼과 상세 그리드·트리를 수정해 독립·일괄·단계별·맞춤 저장의 확정 범위를 비교한다.

- **충족** · 독립 명령, 분류·콘텐츠 단일 저장, 설정으로 분리한 단계 저장, 게시판 작성·공개 전용 명령의 호출 범위를 비교했다. 분류 트리에서 상세 실패 후 연결만 다시 요청한다.
- 모듈과 직접·간접 소비자 · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [composite.ts](../../ui/runtime/src/domain/composite.ts) · [DefaultCmsContentTaxonService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentTaxonService.java) · [DefaultCmsContentBoardService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentBoardService.java)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs) · [A2uiBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) · [composite.test.ts](../../ui/runtime/test/composite.test.ts) · [draft.mjs](../../ui/runtime/test/draft.mjs) · [DefaultCmsContentBoardServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentBoardServiceTest.java) · [DefaultCmsContentTaxonServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentTaxonServiceTest.java)

**REQ-136.2** 상세 저장 실패 시 원자적 저장은 전부 취소되고 나머지는 지정한 경계 밖의 데이터가 바뀌지 않는다.

- **충족** · 관리자 앱과 H2에서 분류 연결·게시판 연결을 실제 DB 제약으로 실패시켰다. 전체 저장과 즉시 발행은 취소되고, 단계 저장은 원본과 리비전을 유지한 채 분류만 재시도했다. 독립 정렬 실패 시 이전 순서와 다른 게시물도 보존됐다.
- 모듈과 직접·간접 소비자 · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [composite.ts](../../ui/runtime/src/domain/composite.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [DefaultCmsContentTaxonService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentTaxonService.java) · [DefaultCmsContentBoardService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentBoardService.java)
- 검사 · [CmsContentTransactionIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsContentTransactionIntegrationTest.java) · [composite.test.ts](../../ui/runtime/test/composite.test.ts) · [draft.mjs](../../ui/runtime/test/draft.mjs) · [DefaultCmsContentBoardServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentBoardServiceTest.java) · [DefaultCmsContentTaxonServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentTaxonServiceTest.java) · [CmsEditorialIntegrationTest#rollsBackOnlyInsideTheChosenBoundary](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsEditorialIntegrationTest.java)


<a id="req-137"></a>
## REQ-137 · 임시 저장 · 출시 · 충족

**REQ-137.1** CMS 기존 초안으로 수동 저장과 설정한 자동 임시 저장을 재현하고 편집자가 다시 연다.

- **충족** · 인증한 Chromium에서 H2 기존 초안 리비전에 연결해 제목·본문을 수동 저장하고 새로 연 화면에서 복원했다. 같은 임시 저장 ID로 2초 자동 저장 후 다시 열어 v2를 복원했다. 업무 초안·공개본·발행 이력은 변하지 않았다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [DefaultCmsContentServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentServiceTest.java) · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs) · [CmsEditorialIntegrationTest#restoresManualAndAutomaticDraft](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsEditorialIntegrationTest.java) · [cms-editor-drafts.cjs](../../tools/verification/test/cms-editor-drafts.cjs)

**REQ-137.2** 자동 저장 해제 시 자동 초안이 생기지 않고 임시 저장이 공개본을 바꾸지 않는다.

- **충족** · 자동 간격 0이면 자동 저장 요청을 중단하고 서버도 자동 요청을 거부한다. 개인 작업 공간의 저장은 CMS 저장·발행 작업을 호출하지 않는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [CmsContentTransactionIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsContentTransactionIntegrationTest.java) · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs)


<a id="req-138"></a>
## REQ-138 · 초안 식별 · 출시 · 충족

**REQ-138.1** 신규 초안 둘은 다른 OID를 갖고 같은 사용자·같은 원본을 반복 수정하면 기본적으로 한 초안만 갱신된다.

- **충족** · 신규 둘의 ID는 다르며 같은 소유자와 업무 원본의 수정 초안은 같은 ID로 버전만 올라간다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs)

**REQ-138.2** 다른 사용자의 초안을 덮어쓰거나 조회하지 못한다.

- **충족** · 사용자·회사·Client마다 저장 공간을 분리하고 다른 주체의 조회·저장·복원과 권한이 회수된 복원을 거부한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs)


<a id="req-139"></a>
## REQ-139 · 복원 검증 · 출시 · 충족

**REQ-139.1** 화면·모델·업무 대상·원본·초안 버전이 호환되면 허용된 초안이 복원된다.

- **충족** · 화면·모델·스키마·대상·원본 버전·초안 버전과 현재 허용 필드를 비교한다. 호환되는 초안만 편집 창에 복원한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs)

**REQ-139.2** 원본 변경 또는 호환되지 않는 버전이면 충돌을 알리고 두 내용을 보존한다.

- **충족** · 다른 리비전의 초안 저장과 복원은 거절한다. 최신 원본을 다시 연 경우 변경을 알리고 기존 입력과 별도 임시 저장본을 유지한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx)
- 검사 · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs)


<a id="req-140"></a>
## REQ-140 · 단계형 입력 · 후속 · 충족

- **충족** · A2UI의 공통 CRUD 폼에 조건 분기, 단계별 검증, 중단 및 재개를 추가했다. 현재 분기만 복원하고 빠진 단계의 값은 원래대로 보존한다.
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [steps.ts](../../ui/runtime/src/domain/steps.ts) · [input.ts](../../ui/runtime/src/domain/input.ts)
- 검사 · [steps.mjs](../../ui/runtime/test/steps.mjs) · [conditionalForm.mjs](../../ui/runtime/test/conditionalForm.mjs)


<a id="req-141"></a>
## REQ-141 · 범위 · 후속 · 충족

- **충족** · HR 별칭 변경과 CMS 발행을 공통 요청·결정에 연결했다. 회사별 스키마 격리와 권한 거절, HR 반려 시 기존 값 유지 및 CMS 심사 회귀를 확인했다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-approval-persistence-jpa](../ref/now-approval.md#now-approval-persistence-jpa) · [now-cms-application](../ref/now-cms.md#now-cms-application) · [now-cms-approval](../ref/now-cms.md#now-cms-approval) · [now-hr-api](../ref/now-hr.md#now-hr-api) · [now-hr-approval](../ref/now-hr.md#now-hr-approval)
- 구현 · [ApprovalService](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalService.java) · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [JpaApprovalRepository](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/JpaApprovalRepository.java) · [HrAliasApprovalController](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrAliasApprovalController.java) · [HrAliasAction](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrAliasAction.java) · [HrProfileApproval](../../components/organization/api/src/main/java/com/nowone/hr/service/HrProfileApproval.java) · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java) · [ApprovalStepEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalStepEntity.java) · [ApprovalReviewerEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalReviewerEntity.java) · [ApprovalDecisionEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalDecisionEntity.java) · [ApprovalHistoryEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalHistoryEntity.java) · [ApprovalExecutionEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalExecutionEntity.java) · [HrProfileChangeEntity](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrProfileChangeEntity.java) · [CmsPublicationAction](../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsPublicationAction.java)
- 검사 · [DefaultApprovalServiceTest](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/DefaultApprovalServiceTest.java) · [HrAliasApprovalIntegrationTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) · [HrProfilePolicyTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrProfilePolicyTest.java) · [DefaultCmsContentServiceTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/DefaultCmsContentServiceTest.java) · [CmsPubEventWorkerIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/worker/CmsPubEventWorkerIntegrationTest.java) · [ApprovalIntegrationTest#isolatedSchemas](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [HrAliasApprovalIntegrationTest#commonInbox](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) · [HrAliasApprovalIntegrationTest#rejectionLeavesProfileUnchanged](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#inboxPublication](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)


<a id="req-142"></a>
## REQ-142 · 대상 버전 · 후속 · 충족

- **충족** · 요청 버전과 변경 단위를 고정하고 편집 잠금을 검사한다. HR 원본 변경, CMS 예약 변경 및 회수 후 재상신 시 이전 결정으로 새 작업본을 반영하지 않았다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-approval-persistence-jpa](../ref/now-approval.md#now-approval-persistence-jpa) · [now-cms-approval](../ref/now-cms.md#now-cms-approval) · [now-hr-approval](../ref/now-hr.md#now-hr-approval)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalPlan](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java) · [JpaApprovalRepository](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/JpaApprovalRepository.java) · [HrAliasAction](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrAliasAction.java) · [CmsPublicationAction](../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsPublicationAction.java)
- 검사 · [ApprovalIntegrationTest#restrictsOverridesAndFields](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [HrAliasApprovalIntegrationTest#rejectsStaleProfile](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#scheduleChanged](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#changedDraftRequiresANewDecision](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)


<a id="req-143"></a>
## REQ-143 · 승인자 · 후속 · 충족

- **충족** · 사용자·역할·그룹·관리자 후보를 해석하고 결정 시 소속과 권한을 다시 확인했다. 자기 승인은 차단하며 게시판 즉시 발행 예외를 일반 심사에 적용하지 않는다.
- 모듈과 직접·간접 소비자 · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-cms-application](../ref/now-cms.md#now-cms-application)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalLine](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalLine.java) · [DefaultCmsContentService](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsContentService.java)
- 검사 · [ApprovalIntegrationTest#checksGroupsAndAuthority](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [DefaultApprovalServiceTest#requiresDifferentReviewer](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/DefaultApprovalServiceTest.java) · [CmsApprovalIntegrationTest#legacyReview](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)


<a id="req-144"></a>
## REQ-144 · 승인 충족 · 후속 · 충족

- **충족** · 한 명·전원·지정 인원·그룹별·비율·사용자 정의 정족수의 경계를 확인했다. 동일인의 중복 결정과 CMS 연속 단계 재전송으로 표가 늘지 않았다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalLine](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalLine.java) · [ApprovalPlan](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java)
- 검사 · [ApprovalIntegrationTest#thresholds](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#sequentialAndParallel](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#checksGroupsAndAuthority](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#duplicateDecisionCannotAdvanceNextStep](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)


<a id="req-145"></a>
## REQ-145 · 반려 · 후속 · 충족

- **충족** · 한 명 반려·승인 불가·반려 수·거부권·사용자 정의 조건을 구분한다. 사유 누락을 거부하고 재신청에 이전 표가 이월되지 않음을 확인했다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalLine](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalLine.java) · [ApprovalPlan](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java)
- 검사 · [ApprovalIntegrationTest#rejectsAndRestarts](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#legacyReview](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)


<a id="req-146"></a>
## REQ-146 · 기한 · 후속 · 충족

- **충족** · 결재 기한 만료·통지·상위 보고·재배정을 처리한다. 반복 실행 시 자동 승인 및 중복 보고가 없고 재배정 후 기존 후보의 결정과 상세 조회를 차단했다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalWorker](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalWorker.java) · [ApprovalNotices](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalNotices.java) · [ApprovalJobs](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalJobs.java)
- 검사 · [ApprovalIntegrationTest#deadlines](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#failedReassignments](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#retriesPendingNotice](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#commonNotifications](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java)


<a id="req-147"></a>
## REQ-147 · 승인과 반영 · 후속 · 충족

- **충족** · 승인 상태와 실행 시도를 분리했다. 즉시 반영 실패는 함께 롤백하고 지연 실행 및 CMS 예약 발행 실패는 승인 결과를 유지해 재시도 시 한 번만 반영했다.
- 모듈과 직접·간접 소비자 · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-cms-approval](../ref/now-cms.md#now-cms-approval)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalWorker](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalWorker.java) · [CmsPublicationAction](../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsPublicationAction.java)
- 검사 · [ApprovalIntegrationTest#rollsBackAtomic](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#retriesWithoutVotingAgain](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#acceptsOnlyCurrentCallback](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#scheduledRetry](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)


<a id="req-148"></a>
## REQ-148 · 취소 · 후속 · 충족

- **충족** · 회수·철회·실행 취소·보상의 처리 시점과 주체를 구분했다. 취소·보상 반복 호출 시 중복 반영이 없고 CMS 예약 취소가 원장과 맞는지 확인했다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-cms-approval](../ref/now-cms.md#now-cms-approval)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalService](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalService.java) · [CmsPublicationAction](../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsPublicationAction.java)
- 검사 · [ApprovalIntegrationTest#distinctEndStates](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#cancelScheduled](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)


<a id="req-149"></a>
## REQ-149 · 승인함 · 후속 · 충족

- **충족** · 공통 결재함에서 업무별 요약·미리보기와 업무가 제공한 상세 링크를 표시한다. 열람권 회수 시 목록에서 제외하고 직접 상세 조회도 거부했다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-approval-application](../ref/now-approval.md#now-approval-application)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalInboxController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/ApprovalInboxController.java) · [ApprovalInbox.tsx](../../ui/runtime/src/domain/ApprovalInbox.tsx)
- 검사 · [ApprovalIntegrationTest#sharedInbox](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#inboxAndEvidence](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalInboxControllerTest#requiresMenu](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/ApprovalInboxControllerTest.java) · [approval.mjs](../../ui/runtime/test/approval.mjs)


<a id="req-150"></a>
## REQ-150 · 증빙 · 후속 · 충족

- **충족** · 절차 이력과 업무 증빙을 구분한다. 참조·요약·스냅샷·차이별 저장 범위와 회사 및 열람 권한별 접근 제한을 확인했다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-approval-persistence-jpa](../ref/now-approval.md#now-approval-persistence-jpa)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalPlan](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java) · [ApprovalHistoryEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalHistoryEntity.java) · [JpaApprovalRepository](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/JpaApprovalRepository.java)
- 검사 · [ApprovalIntegrationTest#inboxAndEvidence](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#isolatedSchemas](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java)


<a id="req-151"></a>
## REQ-151 · 변경 대기 · 후속 · 충족

- **충족** · HR 변경안과 CMS 작업본을 운영 원본에서 분리했다. 대기·반려·회수 시 기존 값을 보존하고 최종 승인한 작업본만 발행했다.
- 모듈과 직접·간접 소비자 · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-cms-approval](../ref/now-cms.md#now-cms-approval) · [now-hr-approval](../ref/now-hr.md#now-hr-approval)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [HrAliasAction](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrAliasAction.java) · [CmsPublicationAction](../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsPublicationAction.java)
- 검사 · [HrAliasApprovalIntegrationTest#requestKeepsOriginal](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) · [HrAliasApprovalIntegrationTest#rejectionLeavesProfileUnchanged](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#withdrawal](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#twoSteps](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)


<a id="req-152"></a>
## REQ-152 · 중복 요청 · 후속 · 충족

- **충족** · 반영 대기까지 같은 변경 단위의 요청을 제한한다. 동시 신청 시 한 건만 커밋됐고 명시한 독립 필드의 병행만 허용됐다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-approval-persistence-jpa](../ref/now-approval.md#now-approval-persistence-jpa)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [JpaApprovalRepository](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/JpaApprovalRepository.java) · [ApprovalPlan](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java)
- 검사 · [ApprovalIntegrationTest#concurrentRequests](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#restrictsOverridesAndFields](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#scheduledOnce](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java)


<a id="req-153"></a>
## REQ-153 · 적용 정책 · 후속 · 충족

- **충족** · 동작별 승인 유형 5종과 회사별 허용 범위를 적용했다. HR 필수 별칭의 직접 수정과 CMS 공식 콘텐츠의 필수 승인 해제를 차단하고 허용된 면제만 적용했다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application) · [now-cms-approval](../ref/now-cms.md#now-cms-approval) · [now-hr-approval](../ref/now-hr.md#now-hr-approval)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalRules](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalRules.java) · [ApprovalPlan](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java) · [HrAliasAction](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrAliasAction.java) · [CmsPublicationAction](../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsPublicationAction.java)
- 검사 · [ApprovalIntegrationTest#restrictsOverridesAndFields](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#managedRequirement](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#permitsConfiguredBypass](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [HrAliasApprovalIntegrationTest#rejectsBypass](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) · [CmsApprovalIntegrationTest#twoSteps](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java)


<a id="req-154"></a>
## REQ-154 · 정책 변경 · 후속 · 충족

- **충족** · 요청 당시 규칙 버전을 보존한다. 실행 직전 강제 규칙·원본·신청자 및 결재자 권한 변경 시 반영을 막고 차단 사유를 기록했다.
- 모듈과 직접·간접 소비자 · [now-approval-api](../ref/now-approval.md#now-approval-api) · [now-approval-application](../ref/now-approval.md#now-approval-application)
- 구현 · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalRules](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalRules.java) · [ApprovalPlan](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java)
- 검사 · [ApprovalIntegrationTest#blocksChanges](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalIntegrationTest#obsoleteSettings](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java)


<a id="req-155"></a>
## REQ-155 · 대시보드 · 후속 · 충족

- **충족** · 관리자 메뉴에서 업무 현황과 나의 업무를 전환하고 A2UI Studio로 크기와 위치를 편집한다. 공통·솔루션·회사·Client·역할별 기본 배치 위에 개인 변경분을 적용한다. 지표·바로가기·공지·일정·목록과 상태 분포를 제공하며 결재 대기와 알림은 현재 사용자의 업무 API를 사용한다.
- 모듈과 직접·간접 소비자 · [now-cm-webui](../ref/ui-components.md#now-cm-webui) · [web-admin-impl](../ref/now-inter.md#web-admin-impl)
- 구현 · [dashboards.ts](../../ui/runtime/src/domain/dashboards.ts) · [Dashboard.tsx](../../ui/runtime/src/domain/Dashboard.tsx) · [widgetData.ts](../../ui/runtime/src/domain/widgetData.ts) · [widgetCatalog.ts](../../ui/runtime/src/domain/widgetCatalog.ts) · [dashboard.css](../../ui/runtime/src/styles/dashboard.css) · [DefaultAdminHttpModelService.java](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java) · [admin.html](../../ui/components/src/main/resources/templates/a2ui/admin.html)
- 검사 · [widgets.test.ts](../../ui/runtime/test/widgets.test.ts) · [dashboard.mjs](../../ui/runtime/test/dashboard.mjs) · [a2ui-e2e.cjs](../../ui/runtime/test/js/a2ui-e2e.cjs) · [DefaultAdminHttpModelServiceTest](../../adapters/integration/web-admin-impl/src/test/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelServiceTest.java) · [A2uiBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) · [AdminStateControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminStateControllerTest.java) · [ApprovalInboxControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/ApprovalInboxControllerTest.java)


<a id="req-156"></a>
## REQ-156 · 위젯 정의 · 후속 · 충족

- **충족** · 관리자 메뉴의 대시보드에서 A2UI Studio로 등록된 지표·목록 위젯을 선택하고 재사용할 수 있다. 개발자는 컴포넌트·데이터 원본·동작·포매터를 지정한다. 기존 카탈로그와 회사·계정·Client를 확인하고 등록되지 않은 참조와 중복을 거절한다.
- 구현 · [widgetCatalog.ts](../../ui/runtime/src/domain/widgetCatalog.ts) · [widgetData.ts](../../ui/runtime/src/domain/widgetData.ts) · [Dashboard.tsx](../../ui/runtime/src/domain/Dashboard.tsx) · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [widgets.test.ts](../../ui/runtime/test/widgets.test.ts) · [dashboard.mjs](../../ui/runtime/test/dashboard.mjs)


<a id="req-157"></a>
## REQ-157 · 기본 배치 · 후속 · 충족

- **충족** · 대시보드에서 부서 목록은 고정하고 사용자 수는 필수로 표시한다. 기본 위젯은 숨길 수 있고 선택 위젯은 추가할 수 있다. 허용된 기본 배치에 개인 변경분만 병합하고 충돌은 다음 빈칸으로 옮긴다. 편집 화면에서 개별·전체 복원 후 저장한다.
- 구현 · [widgetLayout.ts](../../ui/runtime/src/domain/widgetLayout.ts) · [Dashboard.tsx](../../ui/runtime/src/domain/Dashboard.tsx) · [widgetCatalog.ts](../../ui/runtime/src/domain/widgetCatalog.ts) · [dashboard.css](../../ui/runtime/src/styles/dashboard.css)
- 검사 · [widgets.test.ts](../../ui/runtime/test/widgets.test.ts) · [dashboard.mjs](../../ui/runtime/test/dashboard.mjs)


<a id="req-158"></a>
## REQ-158 · 갱신 · 후속 · 충족

- **충족** · 위젯마다 최초 표시·수동·주기 갱신과 주제별 이벤트를 연결한다. 비가시 위젯과 숨은 탭의 타이머를 멈추고 진행 중인 중복 요청을 막는다. 마지막 성공 시각과 최소 간격을 관리한다.
- 구현 · [widgetRefresh.ts](../../ui/runtime/src/domain/widgetRefresh.ts) · [useWidget.ts](../../ui/runtime/src/domain/useWidget.ts) · [widgetCatalog.ts](../../ui/runtime/src/domain/widgetCatalog.ts) · [Dashboard.tsx](../../ui/runtime/src/domain/Dashboard.tsx)
- 검사 · [widgets.test.ts](../../ui/runtime/test/widgets.test.ts) · [dashboard.mjs](../../ui/runtime/test/dashboard.mjs)


<a id="req-159"></a>
## REQ-159 · 조회 실패 · 후속 · 충족

- **충족** · 위젯마다 이전 결과 제거·유지·기한부 유지·개발자 지정 만료를 선택한다. 실패와 마지막 성공 시각을 표시하고 세 번의 점진적 재시도 이후에는 수동 성공으로 자동 갱신을 재개한다. 권한과 세션을 확인할 수 없는 응답에는 이전 값을 표시하지 않는다.
- 구현 · [widgetFailure.ts](../../ui/runtime/src/domain/widgetFailure.ts) · [widgetRefresh.ts](../../ui/runtime/src/domain/widgetRefresh.ts) · [useWidget.ts](../../ui/runtime/src/domain/useWidget.ts) · [Dashboard.tsx](../../ui/runtime/src/domain/Dashboard.tsx) · [api.ts](../../ui/runtime/src/network/api.ts)
- 검사 · [widgets.test.ts](../../ui/runtime/test/widgets.test.ts) · [dashboard.mjs](../../ui/runtime/test/dashboard.mjs)


<a id="req-160"></a>
## REQ-160 · 조건 연결 · 후속 · 충족

- **충족** · 대시보드에서 공통 사용자 이름을 선택한 원본에만 매핑한다. 선택한 부서의 ID와 사용자 이름을 소속 조회에 결합하며 검색 조건이 달라진 가지에서만 선택을 해제한다. 순환·중복·잘못된 참조와 고정 조건 변경을 차단한다.
- 구현 · [widgetFilters.ts](../../ui/runtime/src/domain/widgetFilters.ts) · [widgetData.ts](../../ui/runtime/src/domain/widgetData.ts) · [widgetCatalog.ts](../../ui/runtime/src/domain/widgetCatalog.ts) · [Dashboard.tsx](../../ui/runtime/src/domain/Dashboard.tsx)
- 검사 · [widgets.test.ts](../../ui/runtime/test/widgets.test.ts) · [dashboard.mjs](../../ui/runtime/test/dashboard.mjs)


<a id="req-161"></a>
## REQ-161 · 화면 이동 · 출시 · 충족

**REQ-161.1** Action Catalog에 등록한 메뉴·페이지·모달·새 탭·패널·인라인·단계별 이동과 맞춤 동작에서 허용한 조건만 전달한다.

- **충족** · 등록된 여덟 이동 방식의 인수 허용 목록과 해제 동작을 시험했다. 브라우저에서는 허용 메뉴, 검색 결과, 모달, 새 탭, 단계, 인라인 트리와 관련 패널이 원본 행의 다른 값을 전달하지 않음을 검증했다. 맞춤 확장 동작의 인수는 단위 시험으로 확인했다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [Actions.tsx](../../ui/runtime/src/domain/Actions.tsx) · [catalog.ts](../../ui/runtime/src/domain/catalog.ts) · [views.ts](../../ui/runtime/src/domain/views.ts)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [navigation.mjs](../../ui/runtime/test/navigation.mjs)

**REQ-161.2** 복귀하면 관련 데이터가 갱신되고 허용되지 않은 인수는 전달되지 않는다.

- **충족** · 등록한 경로로만 이동하고 URL에 임의로 추가된 조건은 버린다. 모달·관련 창의 복귀 시 목록과 선택 데이터를 재조회하며 탭에서 돌아오면 권한을 다시 확인한다.
- 구현 · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [main.tsx](../../ui/runtime/src/main.tsx) · [catalog.ts](../../ui/runtime/src/domain/catalog.ts) · [views.ts](../../ui/runtime/src/domain/views.ts)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs) · [A2uiBrowserTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [navigation.mjs](../../ui/runtime/test/navigation.mjs) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-162"></a>
## REQ-162 · 상태 전달 · 출시 · 충족

**REQ-162.1** AUTO에서 공개 인수와 탭 상태를 분리하고 민감하거나 큰 값은 URL에 원문 없이 서버 임시 참조로 복원한다.

- **충족** · 주 목록의 검색 상태 다시 열기에서 페이지 번호만 URL에 두고 크기와 임시 참조는 탭 이력으로 분리한다. 긴 검색어는 서버에 전달한 후 1회 복원하고 이전 이력에서 제거한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [searchState.ts](../../ui/runtime/src/network/searchState.ts) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [AdminStateController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminStateController.java)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [AdminStateControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminStateControllerTest.java)

**REQ-162.2** 소유자·회사·Client 불일치, 만료·허용 횟수 초과 또는 로그아웃 후 참조는 거부된다.

- **충족** · 세션과 소유자·회사·Client·화면·권한을 다시 확인한다. 5분 만료와 재사용, 재로그인 및 과도한 요청을 거부한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [AdminStateController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminStateController.java)
- 검사 · [AdminStateControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminStateControllerTest.java)


<a id="req-163"></a>
## REQ-163 · 로그인 이후 · 출시 · 충족

**REQ-163.1** 필수 인증·암호 변경 후 허용된 업무 링크, 재인증 전 화면, 앱 시작 주소, 기본 주소 순으로 각각 앞 후보를 제거하며 확인한다.

- **충족** · 비밀번호 변경, 원래 허용된 GET 경로, 재인증 전 화면, Client 시작 화면, 시스템 기본 화면 순서로 권한을 재확인하며 대체한다.
- 모듈과 직접·간접 소비자 · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [PageRequestCache](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/PageRequestCache.java) · [SecurityAuthenticationSuccessHandler](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationSuccessHandler.java)
- 검사 · [ClientNavigationTest#originalThenResumeThenStartChecksAccessAndConsumesOnce](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientNavigationTest.java) · [AbstractHttpLoginSuccessServiceTest](../../platform/web/http-service/src/test/java/com/nowone/cm/http/service/abst/AbstractHttpLoginSuccessServiceTest.java)

**REQ-163.2** 만료·권한 회수 링크와 소비한 일회성 요청은 재사용하지 않는다. 저장·삭제·승인은 자동 재전송하지 않는다.

- **충족** · 경로만 5분간 저장한다. 만료·권한 회수·이미 소비한 경로와 POST는 재사용하지 않고 로그인 뒤 저장 명령을 자동 재전송하지 않는다.
- 모듈과 직접·간접 소비자 · [security-impl](../ref/now-inter.md#security-impl)
- 구현 · [PageRequestCache](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/PageRequestCache.java) · [SecurityAuthenticationSuccessHandler](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationSuccessHandler.java) · [session.ts](../../ui/runtime/src/network/session.ts)
- 검사 · [ClientNavigationTest#originalThenResumeThenStartChecksAccessAndConsumesOnce](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ClientNavigationTest.java) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-164"></a>
## REQ-164 · 만료와 복원 · 출시 · 충족

**REQ-164.1** 만료 전 안내 후 기존 화면을 가리고 동일 사용자·회사·Client 재인증 시 권한과 버전을 다시 확인한다.

- **충족** · 브라우저 시계를 가속해 만료 안내와 화면 잠금을 확인했다. 재로그인 시 새 세대·접근 권한·사용자·회사·Client·원본 버전을 재검사한다. 브라우저는 서버 응답 대역을 사용하며 서버 권한 판정은 별도 시험했다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [session.ts](../../ui/runtime/src/network/session.ts) · [AdminSessionController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminSessionController.java) · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [recovery.ts](../../ui/runtime/src/domain/recovery.ts) · [relogin.ts](../../ui/runtime/src/network/relogin.ts)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [AdminSessionControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminSessionControllerTest.java) · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs) · [resume.test.ts](../../ui/runtime/test/resume.test.ts) · [recovery.mjs](../../ui/runtime/test/recovery.mjs)

**REQ-164.2** NONE·MEMORY·DRAFT·AUTO·CUSTOM별 허용 입력만 복원한다. 다른 계정·회사·앱의 값과 비밀값은 복원하지 않는다.

- **충족** · NONE·DRAFT는 메모리 복사를 생략하고 DRAFT는 서버 초안을 사용한다. MEMORY·AUTO·CUSTOM 허용 입력만 5분 이내 한 번 복원한다. 비밀값과 다른 주체·앱·원본의 값을 거부하고 저장 명령을 재전송하지 않는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [session.ts](../../ui/runtime/src/network/session.ts) · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [recovery.ts](../../ui/runtime/src/domain/recovery.ts) · [relogin.ts](../../ui/runtime/src/network/relogin.ts)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs) · [resume.test.ts](../../ui/runtime/test/resume.test.ts) · [recovery.mjs](../../ui/runtime/test/recovery.mjs) · [AdminSessionControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminSessionControllerTest.java)


<a id="req-165"></a>
## REQ-165 · 브라우저 탭 · 출시 · 충족

**REQ-165.1** 같은 세션의 두 탭에서 인증·만료·연장·로그아웃·권한 변경은 동기화하고 검색·입력·이동은 독립적으로 유지한다.

- **충족** · 두 탭에서 로그인·만료·401·403·특정 화면 권한과 로그인 세대 변경을 확인했다. 포커스가 없는 탭도 서버에서 자기 권한을 다시 검사한다. 두 탭 시험에는 응답 대역을 사용했다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [session.ts](../../ui/runtime/src/network/session.ts) · [api.ts](../../ui/runtime/src/network/api.ts)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)

**REQ-165.2** 탭 간 메시지에 토큰과 개인정보가 없다. 출처가 다르면 서버 확인으로 만료와 권한 회수를 반영한다.

- **충족** · 신호는 changed·renewed·expired만 사용하고 수신한 신호는 재전파하지 않는다. localhost와 127.0.0.1의 서로 다른 출처에서는 무효화가 직접 전달되지 않고 복귀 시 서버 응답으로 권한 회수를 반영한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [session.ts](../../ui/runtime/src/network/session.ts) · [AdminSessionController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminSessionController.java)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [AdminSessionControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminSessionControllerTest.java)


<a id="req-166"></a>
## REQ-166 · 중복 편집 · 출시 · 충족

**REQ-166.1** 두 편집자가 같은 버전을 열어도 장시간 DB 잠금 없이 작업하고 저장 때마다 버전을 확인한다.

- **충족** · 공통 코드의 편집 중에는 잠그지 않고 수정 시 서버가 행 잠금을 얻은 후 updateTime을 비교한다. 생략한 직접 API 요청도 거부한다. 화면 정의와 개인 초안 저장소도 저장마다 리비전을 검사한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [Saved.tsx](../../ui/runtime/src/domain/Saved.tsx) · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [input.ts](../../ui/runtime/src/domain/input.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)
- 검사 · [FileA2uiPageRepositoryTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/FileA2uiPageRepositoryTest.java) · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java) · [share-code-changes.cjs](../../tools/verification/test/share-code-changes.cjs) · [ShareCodeConcurrentOrderTest#preservesBlankFieldsAndChecksLength](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeConcurrentOrderTest#rejectsStaleVersionAndDoesNotOverwrite](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeRowValidationTest#rejectsMissingEditVersion](../../components/reference/graphql/src/test/java/com/nowone/share/graphql/controller/ShareCodeRowValidationTest.java)

**REQ-166.2** 첫 저장 뒤 이전 버전으로 저장하면 충돌을 알리고 먼저 저장된 값이 남는다.

- **충족** · 같은 버전의 코드 수정에서 늦은 요청은 409로 거부한다. 먼저 저장한 값을 H2로 재조회하며 편집 화면은 변경 필드와 버전을 알려주고 입력을 보존한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service) · [now-share-application](../ref/now-share.md#now-share-application) · [now-share-persistence-jpa](../ref/now-share.md#now-share-persistence-jpa)
- 구현 · [Saved.tsx](../../ui/runtime/src/domain/Saved.tsx) · [DefaultA2uiPageService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageService.java) · [A2uiDraftController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java) · [DefaultA2uiDraftService](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiDraftService.java) · [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [input.ts](../../ui/runtime/src/domain/input.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [DefaultShareCodeService](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java) · [ShareCodeJPAdapterRepository](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)
- 검사 · [FileA2uiPageRepositoryTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/FileA2uiPageRepositoryTest.java) · [A2uiDraftServiceTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java) · [A2uiDraftControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftControllerTest.java) · [draft.mjs](../../ui/runtime/test/draft.mjs) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [ShareCodeBrowserTest#appliesChangesAndKeepsFirstWriter](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ShareCodeBrowserTest.java) · [share-code-changes.cjs](../../tools/verification/test/share-code-changes.cjs) · [ShareCodeConcurrentOrderTest#preservesBlankFieldsAndChecksLength](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java) · [ShareCodeConcurrentOrderTest#rejectsStaleVersionAndDoesNotOverwrite](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)


<a id="req-167"></a>
## REQ-167 · 이탈 보호 · 출시 · 충족

**REQ-167.1** 폼·그리드·트리·첨부 변경 후 이동하면 기본 확인이 뜨고 원복·저장 성공 뒤에는 사라진다.

- **충족** · 폼, 그리드, 그룹 트리 편집과 CMS 파일 선택 직후 이탈 보호를 확인했다. 취소 시 입력과 파일이 남고 원복 또는 저장 성공 뒤 경고가 해제된다.
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [lifecycle.ts](../../ui/runtime/src/domain/lifecycle.ts) · [Actions.tsx](../../ui/runtime/src/domain/Actions.tsx) · [main.tsx](../../ui/runtime/src/main.tsx) · [Attachment.tsx](../../ui/runtime/src/domain/Attachment.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [draft.mjs](../../ui/runtime/test/draft.mjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)

**REQ-167.2** 저장 실패·이동 취소 시 입력이 남는다. 정책을 바꿔도 강제 로그아웃을 막지 않는다.

- **충족** · 닫기 취소와 저장 오류 시 값을 유지한다. 다른 탭에서 로그아웃하면 이탈 확인을 해제하고 내용을 폐기한다.
- 구현 · [lifecycle.ts](../../ui/runtime/src/domain/lifecycle.ts) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [main.tsx](../../ui/runtime/src/main.tsx) · [session.ts](../../ui/runtime/src/network/session.ts)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-168"></a>
## REQ-168 · 실행 취소 · 후속 · 충족

- **충족** · 기본 원상 복구를 유지하고 A2UI 폼에서 명시한 일반 입력만 한 단계 또는 여러 단계로 취소·재실행한다. 한 번의 붙여넣기는 한 작업으로 기록하고 비밀값은 제외한다.
- 구현 · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [editHistory.ts](../../ui/runtime/src/domain/editHistory.ts) · [input.ts](../../ui/runtime/src/domain/input.ts)
- 검사 · [editHistory.test.ts](../../ui/runtime/test/editHistory.test.ts) · [formEditing.mjs](../../ui/runtime/test/formEditing.mjs)


<a id="req-169"></a>
## REQ-169 · 단축키 · 후속 · 충족

- **충족** · 입력기·편집기와 모달을 우선하고 활성 위젯, 화면, 공통 순서로 키를 처리한다. 화면별 기본값, 도움말과 개인 변경·해제를 제공한다.
- 구현 · [shortcuts.ts](../../ui/runtime/src/domain/shortcuts.ts) · [ShortcutHelp.tsx](../../ui/runtime/src/domain/ShortcutHelp.tsx) · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [shortcuts.mjs](../../ui/runtime/test/shortcuts.mjs) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-170"></a>
## REQ-170 · 명령 팔레트 · 후속 · 충족

- **충족** · Ctrl 또는 Cmd+K로 허용된 메뉴와 현재 화면에서 등록된 버튼을 검색한다. 검색과 실행 직전에 회사·메뉴·동작을 재검사하고 기존 버튼의 입력·확인·결재 절차를 호출한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server)
- 구현 · [A2uiPageController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageController.java) · [palette.ts](../../ui/runtime/src/domain/palette.ts) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [ApprovalInbox.tsx](../../ui/runtime/src/domain/ApprovalInbox.tsx) · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [A2uiPageControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/a2ui/A2uiPageControllerTest.java) · [palette.mjs](../../ui/runtime/test/palette.mjs) · [approval.mjs](../../ui/runtime/test/approval.mjs)


<a id="req-171"></a>
## REQ-171 · 즐겨찾기 · 후속 · 충족

- **충족** · 관리자 메뉴와 화면의 즐겨찾기 및 최근 방문을 사용자·회사·Client별 서버 저장소에서 관리한다. 조회와 수정 시 권한을 다시 검사하며 고정·순서 이동·삭제와 방문 기록 해제를 제공한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-cm-a2ui-service](../ref/now-cm.md#now-cm-a2ui-service)
- 구현 · [DefaultA2uiFavorites](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiFavorites.java) · [FavoritesController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/FavoritesController.java) · [Favorites.tsx](../../ui/runtime/src/domain/Favorites.tsx) · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [A2uiFavoritesTest](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiFavoritesTest.java) · [AdminStateControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminStateControllerTest.java) · [favorites.mjs](../../ui/runtime/test/favorites.mjs)


<a id="req-172"></a>
## REQ-172 · 최종 화면 방식 · 출시 · 충족

**REQ-172.1** 메뉴를 연속 선택해도 pushPage가 현재 업무 화면을 전환하고 내부 탭은 늘어나지 않는다.

- **충족** · 56개 등록 화면을 같은 업무 영역에서 순차 전환하며 이전 Surface를 교체한다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs)

**REQ-172.2** 브라우저 새 탭은 허용하며 앱 내부 분할 화면과 다중 창은 생성하지 않는다.

- **충족** · 메뉴를 마우스 가운데 버튼으로 열어 별도 브라우저 탭에 표시하고, 기존 화면을 유지하며 양쪽 모두 내부 탭이 없음을 확인했다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs)


<a id="req-173"></a>
## REQ-173 · 생명주기 단순화 · 출시 · 충족

**REQ-173.1** 화면 진입과 종료를 반복해 해제된 화면의 요청과 이벤트가 정리되는지 확인한다.

- **충족** · 화면 전환 시 기존 요청을 취소하고 편집 종료 시 이탈 감시를 해제한다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [lifecycle.ts](../../ui/runtime/src/domain/lifecycle.ts)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)

**REQ-173.2** 늦게 도착한 응답이 새 화면을 덮지 않고 재진입 시 이벤트가 한 번만 처리된다. 이탈 보호와 복원도 동작한다.

- **충족** · 조회 응답을 보류한 상태에서 메뉴를 전환해 이전 요청 취소를 관찰하고 늦은 응답이 현재 화면을 바꾸지 않음을 검증했다. 재진입 후 저장 1회와 편집 보호·검색 조건 복원을 확인했다.
- 구현 · [main.tsx](../../ui/runtime/src/main.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [lifecycle.ts](../../ui/runtime/src/domain/lifecycle.ts) · [searchState.ts](../../ui/runtime/src/network/searchState.ts)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-174"></a>
## REQ-174 · 중복 탭 정책 · 제외 · 해당 없음

- **해당 없음** · 내부 탭 중복 정책은 철회되었다. 현재 작업 영역을 하나만 사용한다.
- 검토 근거 · [main.tsx](../../ui/runtime/src/main.tsx)
- 검사 · [browser.mjs](../../ui/runtime/test/browser.mjs)


<a id="req-175"></a>
## REQ-175 · 환경설정 · 출시 · 충족

**REQ-175.1** 설치된 모듈의 프로필·보안·화면·언어·알림 등 설정이 한 화면에 나타나고 개인화 초기화가 적용된다.

- **충족** · 설치된 프로필·보안·언어·지역·시간대·테마와 알림을 함께 표시하며 개인 설정 초기화와 선택 알림 전환을 확인했다. 필수·긴급 알림은 변경할 수 없다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [PreferenceDialog.tsx](../../ui/runtime/src/domain/PreferenceDialog.tsx) · [preferences.ts](../../ui/runtime/src/domain/preferences.ts) · [ProfileForm.tsx](../../ui/runtime/src/domain/ProfileForm.tsx) · [profile.ts](../../ui/runtime/src/network/profile.ts) · [AdminProfileController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminProfileController.java) · [DefaultHrProfileService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java) · [NoticePreferences.tsx](../../ui/runtime/src/domain/NoticePreferences.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)

**REQ-175.2** 선택 모듈을 빼면 해당 항목만 사라지고 나머지 설정은 저장된다.

- **충족** · 알림 또는 프로필 제공자가 없으면 해당 영역만 빠진다. 나머지 설정의 저장과 초기화를 검증했다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [PreferenceDialog.tsx](../../ui/runtime/src/domain/PreferenceDialog.tsx) · [preferences.ts](../../ui/runtime/src/domain/preferences.ts) · [ProfileForm.tsx](../../ui/runtime/src/domain/ProfileForm.tsx) · [profile.ts](../../ui/runtime/src/network/profile.ts) · [AdminProfileController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminProfileController.java) · [DefaultHrProfileService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java) · [NoticePreferences.tsx](../../ui/runtime/src/domain/NoticePreferences.tsx)
- 검사 · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [responsive.mjs](../../ui/runtime/test/responsive.mjs)


<a id="req-176"></a>
## REQ-176 · 프로필 수정 · 출시 · 충족

**REQ-176.1** 회사별로 본인·관리자 수정 필드와 승인 대상을 바꿔 허용된 값만 반영되는지 확인한다.

- **충족** · 회사별 본인·관리자 수정 범위와 승인 여부를 확인한다. 관리자 프로필의 23개 정책 적용 필드에서 허용되지 않거나 승인값과 다른 변경을 저장하지 않는다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-hr-application](../ref/now-hr.md#now-hr-application) · [now-hr-graphql](../ref/now-hr.md#now-hr-graphql)
- 구현 · [ProfileForm.tsx](../../ui/runtime/src/domain/ProfileForm.tsx) · [profile.ts](../../ui/runtime/src/network/profile.ts) · [AdminProfileController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminProfileController.java) · [DefaultHrProfileService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java) · [DefaultHrUserGqlService](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlService.java)
- 검사 · [HrProfilePolicyTest#appliesCompanyApprovalBeforeSaving](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrProfilePolicyTest.java) · [DefaultHrUserGqlServiceTest#editsThroughProfilePolicy](../../components/organization/graphql/src/test/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlServiceTest.java) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [HrProfilePolicyTest#checksEveryAdditionalAdminFieldBeforeSaving](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrProfilePolicyTest.java) · [HrProfilePolicyTest#requiresApprovalForTheExactAdminChange](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrProfilePolicyTest.java)

**REQ-176.2** 기본 정책에서 본인이 ID·소속·상태를 직접 보내도 바뀌지 않는다. 승인 대상은 승인 전 반영되지 않는다.

- **충족** · 본인의 식별자·소속·상태 변경과 승인 전 요청을 거부하고 승인된 값만 저장한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [ProfileForm.tsx](../../ui/runtime/src/domain/ProfileForm.tsx) · [profile.ts](../../ui/runtime/src/network/profile.ts) · [AdminProfileController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminProfileController.java) · [DefaultHrProfileService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java)
- 검사 · [HrProfilePolicyTest#deniesIdentityStatusAndOrganizationChanges](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrProfilePolicyTest.java) · [HrProfilePolicyTest#appliesCompanyApprovalBeforeSaving](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrProfilePolicyTest.java)


<a id="req-177"></a>
## REQ-177 · 연락처 인증 · 출시 · 충족

**REQ-177.1** 새 연락처가 인증되면 필수 용도의 값을 교체한다. 취소·만료 전후에는 기존 값이 유지된다.

- **충족** · 선택 공급자 HrContactVerification을 시험 대역으로 연결했다. 인증 완료 후에만 교체하고 취소·만료·다른 계정 요청은 거부한다. 외부 발송은 수행하지 않았다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-hr-api](../ref/now-hr.md#now-hr-api) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [DefaultHrProfileService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java) · [HrContactVerification](../../components/organization/api/src/main/java/com/nowone/hr/service/HrContactVerification.java) · [AdminProfileController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminProfileController.java) · [DefaultHrUserService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java) · [HrContactPolicy](../../components/organization/api/src/main/java/com/nowone/hr/service/HrContactPolicy.java)
- 검사 · [HrProfilePolicyTest#requiresVerificationBeforeContactSwap](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrProfilePolicyTest.java) · [HrUserLifecycleIntegrationTest#changesOnlyAfterContactProof](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [AdminProfileControllerTest#cancelsBeforeChangingContact](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminProfileControllerTest.java) · [AdminProfileControllerTest#rejectsExpiredOrForeignRequest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminProfileControllerTest.java) · [AdminProfileControllerTest#consumesContactRequestOnce](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminProfileControllerTest.java)

**REQ-177.2** 과거 인증 여부가 새 값에 승계되지 않는다. 발송 모듈이 없을 때 미인증 일반 연락처 외 필수 용도 변경은 거부한다.

- **충족** · 기존 인증 상태를 새 값에 복사하지 않는다. 발송 공급자가 없으면 인증 필수 용도의 변경을 거부하고 일반 연락처는 미인증으로 저장한다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-hr-api](../ref/now-hr.md#now-hr-api) · [now-hr-application](../ref/now-hr.md#now-hr-application)
- 구현 · [DefaultHrProfileService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java) · [HrContactVerification](../../components/organization/api/src/main/java/com/nowone/hr/service/HrContactVerification.java) · [AdminProfileController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminProfileController.java) · [DefaultHrUserService](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java) · [HrContactPolicy](../../components/organization/api/src/main/java/com/nowone/hr/service/HrContactPolicy.java)
- 검사 · [HrUserLifecycleIntegrationTest#ignoresUntrustedContactVerification](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [HrUserLifecycleIntegrationTest#protectsVerifiedContactUntilProof](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java) · [AdminProfileControllerTest#rejectsMissingProvider](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/AdminProfileControllerTest.java) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs)


<a id="req-178"></a>
## REQ-178 · 배포 · 출시 · 충족

**REQ-178.1** 별도 CMS 프로젝트에서 플랫폼 수정 없이 고정 버전으로 실행 JAR을 빌드·배포하고 외부 설정과 DB 이력을 확인한다.

- **충족** · 플랫폼 경로가 없는 독립 프로젝트를 검증 버전 0.9.0-verify.1에 고정해 조립했다. 외부 설정으로 빈 H2에 이행 후 버전·시각·기존 행을 재확인했다. 운영 배포는 하지 않았다.
- 모듈과 직접·간접 소비자 · [now-content](../ref/solutions.md#now-content)
- 구현 · [build.gradle](../../solutions/sample/build.gradle) · [settings.gradle](../../solutions/settings.gradle) · [V001__content.sql](../../solutions/sample/src/main/resources/db/h2/V001__content.sql)
- 검사 · [ContentApplicationTest](../../solutions/sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java) · [ContentApplicationTest#separatesPublicAgencyAndEnterprise](../../solutions/sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java) · [check-solution-runtime.py](../../tools/verification/check-solution-runtime.py)

**REQ-178.2** 요청 ID로 장애를 추적하고 호환 데이터와 이전 버전을 복구한 뒤 로그인과 CMS 재조회가 성공한다.

- **충족** · 독립 JAR에서 409 요청 ID와 로그를 대조하고 파일 H2 백업을 다른 경로로 복구했다. 작업 초기에 만든 이전 JAR로 재인증·스키마 검증·기존 자료 재조회와 중복 거부를 확인했다.
- 모듈과 직접·간접 소비자 · [now-cm-access](../ref/now-cm.md#now-cm-access) · [now-content](../ref/solutions.md#now-content)
- 구현 · [SolutionAccess](../../platform/security/access/src/main/java/com/nowone/solutions/access/SolutionAccess.java) · [build.gradle](../../solutions/sample/build.gradle)
- 검사 · [ContentApplicationTest](../../solutions/sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java) · [check-solution-runtime.py](../../tools/verification/check-solution-runtime.py)


<a id="req-179"></a>
## REQ-179 · 품질 · 출시 · 충족

**REQ-179.2** 해당 품질 항목별로 부하 조건과 관찰값을 남기고 성능 목표 미달과 측정 불가를 구분한다.

- **충족** · 단일 JVM·격리 H2의 HR 단건 및 20건 목록을 동시 1·4로 측정하고 p95·초당 처리량·실패 수를 목표와 비교한다. 운영 DB·분산·장기 부하는 미측정으로 구분한다.
- 구현 · [release.md](release.md)
- 검사 · [TreeAssemblyPerformanceTest](../../platform/core/base/src/test/java/com/nowone/cm/tree/TreeAssemblyPerformanceTest.java) · [check-hr-minimal-server.py#measure_hr](../../tools/verification/check-hr-minimal-server.py)


<a id="req-180"></a>
## REQ-180 · 개발 순서 · 출시 · 부분

- **부분** · 고정 후보의 독립 조립과 PostgreSQL 시험 배포·이전 버전 복귀를 확인했다. verify.26은 AI 모의시험과 Android 검증을 포함한 CMS AC-01~12를 충족했다. 플랫폼 1.0 최종 판정이 남았다.
- 모듈과 직접·간접 소비자 · [now-admin-mvc-server](../ref/now-mvc-server.md#now-admin-mvc-server) · [now-content](../ref/solutions.md#now-content)
- 검토 근거 · [build.gradle](../../solutions/admin/build.gradle) · [build.gradle](../../solutions/sample/build.gradle)
- 검사 · [ContentApplicationTest](../../solutions/sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java) · [CmsContentTransactionIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsContentTransactionIntegrationTest.java) · [check-solution-runtime.py](../../tools/verification/check-solution-runtime.py)
