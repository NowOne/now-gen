# components/client 모듈

[색인](index.md) · [시작](../README.md) · atlas.py가 생성함

직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. 실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다.

## now-ct-api

[components/client/api](../../../components/client/api/build.gradle)
- **개선** · 앱과 URI, 사용자 연결을 재사용하고 경로 선택과 무효 앱 거부를 공통화한다. [REQ-090](../requirements/coverage.md#req-090) · [REQ-093](../requirements/coverage.md#req-093) · [REQ-094](../requirements/coverage.md#req-094) · [REQ-095](../requirements/coverage.md#req-095)
- 사용 api→now-cm-cmm, api→now-cm-event, api→now-cm-service, api→now-cm-repository
- 참조 common, common-impl, now-admin-mvc-server, now-ct-application, now-ct-graphql, now-ct-persistence-jpa
- 간접 소비자 now-ct-starter, security-impl, web-admin-impl, web-common, web-common-impl
- 구현 12개 [CtConst](../../../components/client/api/src/main/java/com/nowone/ct/cmm/constant/CtConst.java) · [CtClient](../../../components/client/api/src/main/java/com/nowone/ct/cmm/dto/CtClient.java) · [CtClientUri](../../../components/client/api/src/main/java/com/nowone/ct/cmm/dto/CtClientUri.java) · [CtClientUser](../../../components/client/api/src/main/java/com/nowone/ct/cmm/dto/CtClientUser.java) · [CtInterService](../../../components/client/api/src/main/java/com/nowone/ct/inter/CtInterService.java) · [CtModelInterService](../../../components/client/api/src/main/java/com/nowone/ct/inter/CtModelInterService.java) · [CtClientRepository](../../../components/client/api/src/main/java/com/nowone/ct/persistence/CtClientRepository.java) · [CtClientUriRepository](../../../components/client/api/src/main/java/com/nowone/ct/persistence/CtClientUriRepository.java) · [CtClientUserRepository](../../../components/client/api/src/main/java/com/nowone/ct/persistence/CtClientUserRepository.java) · [CtClientService](../../../components/client/api/src/main/java/com/nowone/ct/service/CtClientService.java) · [CtClientUriService](../../../components/client/api/src/main/java/com/nowone/ct/service/CtClientUriService.java) · [CtClientUserService](../../../components/client/api/src/main/java/com/nowone/ct/service/CtClientUserService.java)

## now-ct-application

[components/client/application](../../../components/client/application/build.gradle)
- **개선** · 앱과 URI, 사용자 연결을 재사용하고 경로 선택과 무효 앱 거부를 공통화한다. [REQ-090](../requirements/coverage.md#req-090) · [REQ-093](../requirements/coverage.md#req-093) · [REQ-094](../requirements/coverage.md#req-094) · [REQ-095](../requirements/coverage.md#req-095)
- 사용 api→now-cm-cache, api→now-cm-crypto, api→now-cm-event, api→now-ct-api
- 참조 now-ct-starter
- 간접 소비자 now-admin-mvc-server
- 구현 8개 [DefaultCtInterService](../../../components/client/application/src/main/java/com/nowone/ct/inter/impl/DefaultCtInterService.java) · [DefaultCtModelInterService](../../../components/client/application/src/main/java/com/nowone/ct/inter/impl/DefaultCtModelInterService.java) · [CtClientEventListener](../../../components/client/application/src/main/java/com/nowone/ct/service/event/CtClientEventListener.java) · [CtClientUriEventListener](../../../components/client/application/src/main/java/com/nowone/ct/service/event/CtClientUriEventListener.java) · [CtClientUserEventListener](../../../components/client/application/src/main/java/com/nowone/ct/service/event/CtClientUserEventListener.java) · [DefaultCtClientService](../../../components/client/application/src/main/java/com/nowone/ct/service/impl/DefaultCtClientService.java) · [DefaultCtClientUriService](../../../components/client/application/src/main/java/com/nowone/ct/service/impl/DefaultCtClientUriService.java) · [DefaultCtClientUserService](../../../components/client/application/src/main/java/com/nowone/ct/service/impl/DefaultCtClientUserService.java)
- 검사 3개 [DefaultCtInterServiceTest](../../../components/client/application/src/test/java/com/nowone/ct/inter/impl/DefaultCtInterServiceTest.java) · [CtEventRoutingTest](../../../components/client/application/src/test/java/com/nowone/ct/service/event/CtEventRoutingTest.java) · [DefaultCtClientServiceTest](../../../components/client/application/src/test/java/com/nowone/ct/service/impl/DefaultCtClientServiceTest.java)

## now-ct-graphql

[components/client/graphql](../../../components/client/graphql/build.gradle)
- **개선** · 앱과 URI, 사용자 연결을 재사용하고 경로 선택과 무효 앱 거부를 공통화한다. [REQ-090](../requirements/coverage.md#req-090) · [REQ-093](../requirements/coverage.md#req-093) · [REQ-094](../requirements/coverage.md#req-094) · [REQ-095](../requirements/coverage.md#req-095)
- 사용 api→now-cm-graphql-service, api→now-ct-api, api→now-cm-graphql-controller
- 참조 now-ct-starter
- 간접 소비자 now-admin-mvc-server
- 구현 7개 [CtClientMutationGqlController](../../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientMutationGqlController.java) · [CtClientQueryGqlController](../../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientQueryGqlController.java) · [CtClientUriMutationGqlController](../../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientUriMutationGqlController.java) · [CtClientUriQueryGqlController](../../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientUriQueryGqlController.java) · [CtClientUserMutationGqlController](../../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientUserMutationGqlController.java) · [CtClientUserQueryGqlController](../../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientUserQueryGqlController.java) · [CtCrudConfiguration](../../../components/client/graphql/src/main/java/com/nowone/ct/graphql/service/CtCrudConfiguration.java)

## now-ct-persistence-jpa

[components/client/persistence-jpa](../../../components/client/persistence-jpa/build.gradle)
- **개선** · 앱과 URI, 사용자 연결을 재사용하고 경로 선택과 무효 앱 거부를 공통화한다. [REQ-090](../requirements/coverage.md#req-090) · [REQ-093](../requirements/coverage.md#req-093) · [REQ-094](../requirements/coverage.md#req-094) · [REQ-095](../requirements/coverage.md#req-095)
- 사용 api→now-cm-data-jpa, api→now-ct-api, implementation→now-ct-persistence-jpa-entity
- 참조 now-ct-starter
- 간접 소비자 now-admin-mvc-server
- 구현 6개 [CtClientJPAdapterRepository](../../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/CtClientJPAdapterRepository.java) · [CtClientUriJPAdapterRepository](../../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/CtClientUriJPAdapterRepository.java) · [CtClientUserJPAdapterRepository](../../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/CtClientUserJPAdapterRepository.java) · [CtClientJPARepository](../../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/repository/CtClientJPARepository.java) · [CtClientUriJPARepository](../../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/repository/CtClientUriJPARepository.java) · [CtClientUserJPARepository](../../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/repository/CtClientUserJPARepository.java)

## now-ct-persistence-jpa-entity

[components/client/persistence-jpa/entity](../../../components/client/persistence-jpa/entity/build.gradle)
- **개선** · 앱과 URI, 사용자 연결을 재사용하고 경로 선택과 무효 앱 거부를 공통화한다. [REQ-090](../requirements/coverage.md#req-090) · [REQ-093](../requirements/coverage.md#req-093) · [REQ-094](../requirements/coverage.md#req-094) · [REQ-095](../requirements/coverage.md#req-095)
- 사용 implementation→now-cm-data-jpa
- 참조 now-ct-persistence-jpa
- 간접 소비자 now-admin-mvc-server, now-ct-starter
- 구현 3개 [CtClientEntity](../../../components/client/persistence-jpa/entity/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientEntity.java) · [CtClientUriEntity](../../../components/client/persistence-jpa/entity/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientUriEntity.java) · [CtClientUserEntity](../../../components/client/persistence-jpa/entity/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientUserEntity.java)

## now-ct-persistence-jpa-entity-schema

[components/client/persistence-jpa/entity-schema](../../../components/client/persistence-jpa/entity-schema/build.gradle)
- **개선** · 앱과 URI, 사용자 연결을 재사용하고 경로 선택과 무효 앱 거부를 공통화한다. [REQ-090](../requirements/coverage.md#req-090) · [REQ-093](../requirements/coverage.md#req-093) · [REQ-094](../requirements/coverage.md#req-094) · [REQ-095](../requirements/coverage.md#req-095)
- 사용 implementation→now-cm-data-jpa
- 참조 없음
- 간접 소비자 없음
- 구현 3개 [CtClientEntity](../../../components/client/persistence-jpa/entity-schema/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientEntity.java) · [CtClientUriEntity](../../../components/client/persistence-jpa/entity-schema/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientUriEntity.java) · [CtClientUserEntity](../../../components/client/persistence-jpa/entity-schema/src/main/java/com/nowone/ct/persistence/jpa/entity/CtClientUserEntity.java)

## now-ct-starter

[components/client/starter](../../../components/client/starter/build.gradle)
- **개선** · 앱과 URI, 사용자 연결을 재사용하고 경로 선택과 무효 앱 거부를 공통화한다. [REQ-090](../requirements/coverage.md#req-090) · [REQ-093](../requirements/coverage.md#req-093) · [REQ-094](../requirements/coverage.md#req-094) · [REQ-095](../requirements/coverage.md#req-095)
- 사용 runtimeOnly→now-ct-application, runtimeOnly→now-ct-persistence-jpa, runtimeOnly→now-ct-graphql
- 참조 now-admin-mvc-server
- 간접 소비자 없음
