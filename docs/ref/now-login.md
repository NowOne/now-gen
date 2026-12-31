---
type: Reference
title: components/identity 모듈
description: 인증 컴포넌트의 Gradle 모듈과 직접 의존 및 소비자 목록.
tags:
  - identity
  - gradle
---

# components/identity 모듈

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. 실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다.

## now-login-api

[components/identity/api](../../components/identity/api/build.gradle)
- **개선** · 계정과 접속의 수명을 인사 정보와 분리해 독립 계정도 지원한다. [REQ-009](../requirements/coverage.md#req-009) · [REQ-010](../requirements/coverage.md#req-010) · [REQ-019](../requirements/coverage.md#req-019) · [REQ-020](../requirements/coverage.md#req-020) · [REQ-021](../requirements/coverage.md#req-021)
- 사용 api→now-cm-cmm, api→now-cm-event, api→now-cm-service, api→now-cm-repository
- 참조 common, common-impl, now-login-application, now-login-graphql, now-login-persistence-jpa, web-common-impl
- 간접 소비자 now-admin-mvc-server, now-login-starter, security-impl, web-admin-impl, web-common
- 구현 20개 [LoginConst](../../components/identity/api/src/main/java/com/nowone/login/cmm/constant/LoginConst.java) · [LoginAlk](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginAlk.java) · [LoginConfig](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginConfig.java) · [LoginHistory](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginHistory.java) · [LoginInUser](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginInUser.java) · [LoginUserInfo](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginUserInfo.java) · [LoginConfigInterService](../../components/identity/api/src/main/java/com/nowone/login/inter/LoginConfigInterService.java) · [LoginHistoryInterService](../../components/identity/api/src/main/java/com/nowone/login/inter/LoginHistoryInterService.java) · [LoginInfoInterService](../../components/identity/api/src/main/java/com/nowone/login/inter/LoginInfoInterService.java) · [LoginUserInterService](../../components/identity/api/src/main/java/com/nowone/login/inter/LoginUserInterService.java) · [LoginAlkRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginAlkRepository.java) · [LoginConfigRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginConfigRepository.java) · [LoginHistoryRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginHistoryRepository.java) · [LoginInUserRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginInUserRepository.java) · [LoginUserInfoRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginUserInfoRepository.java) · [LoginAlkService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginAlkService.java) · [LoginConfigService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginConfigService.java) · [LoginHistoryService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginHistoryService.java) · [LoginInUserService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginInUserService.java) · [LoginUserInfoService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginUserInfoService.java)

## now-login-application

[components/identity/application](../../components/identity/application/build.gradle)
- **개선** · 계정과 접속의 수명을 인사 정보와 분리해 독립 계정도 지원한다. [REQ-009](../requirements/coverage.md#req-009) · [REQ-010](../requirements/coverage.md#req-010) · [REQ-019](../requirements/coverage.md#req-019) · [REQ-020](../requirements/coverage.md#req-020) · [REQ-021](../requirements/coverage.md#req-021)
- 사용 api→now-cm-passwd, api→now-login-api, api→now-cm-cache
- 참조 now-login-starter
- 간접 소비자 now-admin-mvc-server
- 구현 9개 [DefaultLoginConfigInterService](../../components/identity/application/src/main/java/com/nowone/login/inter/impl/DefaultLoginConfigInterService.java) · [DefaultLoginHistoryInterService](../../components/identity/application/src/main/java/com/nowone/login/inter/impl/DefaultLoginHistoryInterService.java) · [DefaultLoginInfoInterService](../../components/identity/application/src/main/java/com/nowone/login/inter/impl/DefaultLoginInfoInterService.java) · [DefaultLoginUserInterService](../../components/identity/application/src/main/java/com/nowone/login/inter/impl/DefaultLoginUserInterService.java) · [DefaultLoginAlkService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginAlkService.java) · [DefaultLoginConfigService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginConfigService.java) · [DefaultLoginHistoryService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginHistoryService.java) · [DefaultLoginInUserService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginInUserService.java) · [DefaultLoginUserInfoService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginUserInfoService.java)
- 검사 4개 [DefaultLoginUserInterServiceTest](../../components/identity/application/src/test/java/com/nowone/login/inter/impl/DefaultLoginUserInterServiceTest.java) · [LoginSessionExpirationTest](../../components/identity/application/src/test/java/com/nowone/login/inter/impl/LoginSessionExpirationTest.java) · [DefaultLoginAlkServiceTest](../../components/identity/application/src/test/java/com/nowone/login/service/impl/DefaultLoginAlkServiceTest.java) · [DefaultLoginUserInfoServiceTest](../../components/identity/application/src/test/java/com/nowone/login/service/impl/DefaultLoginUserInfoServiceTest.java)

## now-login-graphql

[components/identity/graphql](../../components/identity/graphql/build.gradle)
- **개선** · 계정과 접속의 수명을 인사 정보와 분리해 독립 계정도 지원한다. [REQ-009](../requirements/coverage.md#req-009) · [REQ-010](../requirements/coverage.md#req-010) · [REQ-019](../requirements/coverage.md#req-019) · [REQ-020](../requirements/coverage.md#req-020) · [REQ-021](../requirements/coverage.md#req-021)
- 사용 api→now-cm-graphql-service, api→now-login-api, api→now-cm-crypto, api→now-cm-action, api→now-cm-graphql-controller, implementation→login-support
- 참조 now-login-starter
- 간접 소비자 now-admin-mvc-server
- 구현 13개 [LoginAlkMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginAlkMutationGqlController.java) · [LoginAlkQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginAlkQueryGqlController.java) · [LoginConfigMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginConfigMutationGqlController.java) · [LoginConfigQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginConfigQueryGqlController.java) · [LoginHistoryMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginHistoryMutationGqlController.java) · [LoginHistoryQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginHistoryQueryGqlController.java) · [LoginInUserMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginInUserMutationGqlController.java) · [LoginInUserQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginInUserQueryGqlController.java) · [LoginUserInfoMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginUserInfoMutationGqlController.java) · [LoginUserInfoQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginUserInfoQueryGqlController.java) · [LoginCrudConfiguration](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/LoginCrudConfiguration.java) · [LoginUserInfoGqlService](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/LoginUserInfoGqlService.java) · [DefaultLoginUserInfoGqlService](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlService.java)
- 검사 1개 [DefaultLoginUserInfoGqlServiceTest](../../components/identity/graphql/src/test/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlServiceTest.java)

## now-login-persistence-jpa

[components/identity/persistence-jpa](../../components/identity/persistence-jpa/build.gradle)
- **개선** · 계정과 접속의 수명을 인사 정보와 분리해 독립 계정도 지원한다. [REQ-009](../requirements/coverage.md#req-009) · [REQ-010](../requirements/coverage.md#req-010) · [REQ-019](../requirements/coverage.md#req-019) · [REQ-020](../requirements/coverage.md#req-020) · [REQ-021](../requirements/coverage.md#req-021)
- 사용 api→now-cm-data-jpa, api→now-login-api, implementation→now-login-persistence-jpa-entity
- 참조 now-login-starter
- 간접 소비자 now-admin-mvc-server
- 구현 10개 [LoginAlkJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginAlkJPAdapterRepository.java) · [LoginConfigJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginConfigJPAdapterRepository.java) · [LoginHistoryJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginHistoryJPAdapterRepository.java) · [LoginInUserJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginInUserJPAdapterRepository.java) · [LoginUserInfoJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginUserInfoJPAdapterRepository.java) · [LoginAlkJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginAlkJPARepository.java) · [LoginConfigJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginConfigJPARepository.java) · [LoginHistoryJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginHistoryJPARepository.java) · [LoginInUserJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginInUserJPARepository.java) · [LoginUserInfoJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginUserInfoJPARepository.java)

## now-login-persistence-jpa-entity

[components/identity/persistence-jpa/entity](../../components/identity/persistence-jpa/entity/build.gradle)
- **개선** · 계정과 접속의 수명을 인사 정보와 분리해 독립 계정도 지원한다. [REQ-009](../requirements/coverage.md#req-009) · [REQ-010](../requirements/coverage.md#req-010) · [REQ-019](../requirements/coverage.md#req-019) · [REQ-020](../requirements/coverage.md#req-020) · [REQ-021](../requirements/coverage.md#req-021)
- 사용 implementation→now-cm-data-jpa
- 참조 now-login-persistence-jpa
- 간접 소비자 now-admin-mvc-server, now-login-starter
- 구현 5개 [LoginAlkEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginAlkEntity.java) · [LoginConfigEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginConfigEntity.java) · [LoginHistoryEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginHistoryEntity.java) · [LoginInUserEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginInUserEntity.java) · [LoginUserInfoEntity](../../components/identity/persistence-jpa/entity/src/main/java/com/nowone/login/persistence/jpa/entity/LoginUserInfoEntity.java)

## now-login-persistence-jpa-entity-schema

[components/identity/persistence-jpa/entity-schema](../../components/identity/persistence-jpa/entity-schema/build.gradle)
- **개선** · 계정과 접속의 수명을 인사 정보와 분리해 독립 계정도 지원한다. [REQ-009](../requirements/coverage.md#req-009) · [REQ-010](../requirements/coverage.md#req-010) · [REQ-019](../requirements/coverage.md#req-019) · [REQ-020](../requirements/coverage.md#req-020) · [REQ-021](../requirements/coverage.md#req-021)
- 사용 implementation→now-cm-data-jpa
- 참조 없음
- 간접 소비자 없음
- 구현 5개 [LoginAlkEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginAlkEntity.java) · [LoginConfigEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginConfigEntity.java) · [LoginHistoryEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginHistoryEntity.java) · [LoginInUserEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginInUserEntity.java) · [LoginUserInfoEntity](../../components/identity/persistence-jpa/entity-schema/src/main/java/com/nowone/login/persistence/jpa/entity/LoginUserInfoEntity.java)

## now-login-starter

[components/identity/starter](../../components/identity/starter/build.gradle)
- **개선** · 계정과 접속의 수명을 인사 정보와 분리해 독립 계정도 지원한다. [REQ-009](../requirements/coverage.md#req-009) · [REQ-010](../requirements/coverage.md#req-010) · [REQ-019](../requirements/coverage.md#req-019) · [REQ-020](../requirements/coverage.md#req-020) · [REQ-021](../requirements/coverage.md#req-021)
- 사용 runtimeOnly→now-login-application, runtimeOnly→now-login-persistence-jpa, runtimeOnly→now-login-graphql
- 참조 now-admin-mvc-server
- 간접 소비자 없음
