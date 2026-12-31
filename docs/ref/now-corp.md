---
type: Reference
title: components/company 모듈
description: 회사 컴포넌트의 Gradle 모듈과 직접 의존 및 소비자 목록.
tags:
  - company
  - gradle
---

# components/company 모듈

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. 실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다.

## now-corp-api

[components/company/api](../../components/company/api/build.gradle)
- **유지** · 회사와 스키마 매핑을 독립 계약으로 둬 조직 조회에서 물리 DB 선택을 분리한다. [REQ-007](../requirements/coverage.md#req-007) · [REQ-014](../requirements/coverage.md#req-014)
- 사용 api→now-cm-cmm, api→now-cm-event, api→now-cm-service, api→now-cm-repository
- 참조 common, common-impl, now-cms-starter, now-corp-application, now-corp-graphql, now-corp-persistence-jpa, web-admin-impl
- 간접 소비자 now-admin-mvc-server, now-corp-starter, security-impl, web-common, web-common-impl
- 구현 11개 [CorpConst](../../components/company/api/src/main/java/com/nowone/corp/cmm/constant/CorpConst.java) · [CorpCompany](../../components/company/api/src/main/java/com/nowone/corp/cmm/dto/CorpCompany.java) · [CorpGroup](../../components/company/api/src/main/java/com/nowone/corp/cmm/dto/CorpGroup.java) · [CorpSchema](../../components/company/api/src/main/java/com/nowone/corp/cmm/dto/CorpSchema.java) · [CorpModelInterService](../../components/company/api/src/main/java/com/nowone/corp/inter/CorpModelInterService.java) · [CorpCompanyRepository](../../components/company/api/src/main/java/com/nowone/corp/persistence/CorpCompanyRepository.java) · [CorpGroupRepository](../../components/company/api/src/main/java/com/nowone/corp/persistence/CorpGroupRepository.java) · [CorpSchemaRepository](../../components/company/api/src/main/java/com/nowone/corp/persistence/CorpSchemaRepository.java) · [CorpCompanyService](../../components/company/api/src/main/java/com/nowone/corp/service/CorpCompanyService.java) · [CorpGroupService](../../components/company/api/src/main/java/com/nowone/corp/service/CorpGroupService.java) · [CorpSchemaService](../../components/company/api/src/main/java/com/nowone/corp/service/CorpSchemaService.java)

## now-corp-application

[components/company/application](../../components/company/application/build.gradle)
- **유지** · 회사와 스키마 매핑을 독립 계약으로 둬 조직 조회에서 물리 DB 선택을 분리한다. [REQ-007](../requirements/coverage.md#req-007) · [REQ-014](../requirements/coverage.md#req-014)
- 사용 api→now-cm-cache, api→now-cm-crypto, api→now-cm-event, api→now-corp-api
- 참조 now-corp-starter
- 간접 소비자 now-admin-mvc-server
- 구현 4개 [DefaultCorpModelInterService](../../components/company/application/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java) · [DefaultCorpCompanyService](../../components/company/application/src/main/java/com/nowone/corp/service/impl/DefaultCorpCompanyService.java) · [DefaultCorpGroupService](../../components/company/application/src/main/java/com/nowone/corp/service/impl/DefaultCorpGroupService.java) · [DefaultCorpSchemaService](../../components/company/application/src/main/java/com/nowone/corp/service/impl/DefaultCorpSchemaService.java)
- 검사 1개 [DefaultCorpModelInterServiceTest](../../components/company/application/src/test/java/com/nowone/corp/inter/impl/DefaultCorpModelInterServiceTest.java)

## now-corp-graphql

[components/company/graphql](../../components/company/graphql/build.gradle)
- **유지** · 회사와 스키마 매핑을 독립 계약으로 둬 조직 조회에서 물리 DB 선택을 분리한다. [REQ-007](../requirements/coverage.md#req-007) · [REQ-014](../requirements/coverage.md#req-014)
- 사용 api→now-cm-graphql-service, api→now-corp-api, api→now-cm-graphql-controller
- 참조 now-corp-starter
- 간접 소비자 now-admin-mvc-server
- 구현 9개 [CorpCompanyMutationGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpCompanyMutationGqlController.java) · [CorpCompanyQueryGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpCompanyQueryGqlController.java) · [CorpGroupMutationGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpGroupMutationGqlController.java) · [CorpGroupQueryGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpGroupQueryGqlController.java) · [CorpSchemaMutationGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpSchemaMutationGqlController.java) · [CorpSchemaQueryGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpSchemaQueryGqlController.java) · [CorpCrudConfiguration](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/service/CorpCrudConfiguration.java) · [CorpGroupGqlService](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/service/CorpGroupGqlService.java) · [DefaultCorpGroupGqlService](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/service/impl/DefaultCorpGroupGqlService.java)

## now-corp-persistence-jpa

[components/company/persistence-jpa](../../components/company/persistence-jpa/build.gradle)
- **유지** · 회사와 스키마 매핑을 독립 계약으로 둬 조직 조회에서 물리 DB 선택을 분리한다. [REQ-007](../requirements/coverage.md#req-007) · [REQ-014](../requirements/coverage.md#req-014)
- 사용 api→now-cm-data-jpa, api→now-corp-api, implementation→now-corp-persistence-jpa-entity
- 참조 now-corp-starter
- 간접 소비자 now-admin-mvc-server
- 구현 6개 [CorpCompanyJPAdapterRepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpCompanyJPAdapterRepository.java) · [CorpGroupJPAdapterRepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpGroupJPAdapterRepository.java) · [CorpSchemaJPAdapterRepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpSchemaJPAdapterRepository.java) · [CorpCompanyJPARepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/repository/CorpCompanyJPARepository.java) · [CorpGroupJPARepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/repository/CorpGroupJPARepository.java) · [CorpSchemaJPARepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/repository/CorpSchemaJPARepository.java)
- 검사 1개 [CorpCompanyEditTest](../../components/company/persistence-jpa/src/test/java/com/nowone/corp/persistence/jpa/CorpCompanyEditTest.java)

## now-corp-persistence-jpa-entity

[components/company/persistence-jpa/entity](../../components/company/persistence-jpa/entity/build.gradle)
- **유지** · 회사와 스키마 매핑을 독립 계약으로 둬 조직 조회에서 물리 DB 선택을 분리한다. [REQ-007](../requirements/coverage.md#req-007) · [REQ-014](../requirements/coverage.md#req-014)
- 사용 implementation→now-cm-data-jpa
- 참조 now-corp-persistence-jpa
- 간접 소비자 now-admin-mvc-server, now-corp-starter
- 구현 3개 [CorpCompanyEntity](../../components/company/persistence-jpa/entity/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpCompanyEntity.java) · [CorpGroupEntity](../../components/company/persistence-jpa/entity/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpGroupEntity.java) · [CorpSchemaEntity](../../components/company/persistence-jpa/entity/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpSchemaEntity.java)

## now-corp-persistence-jpa-entity-schema

[components/company/persistence-jpa/entity-schema](../../components/company/persistence-jpa/entity-schema/build.gradle)
- **유지** · 회사와 스키마 매핑을 독립 계약으로 둬 조직 조회에서 물리 DB 선택을 분리한다. [REQ-007](../requirements/coverage.md#req-007) · [REQ-014](../requirements/coverage.md#req-014)
- 사용 implementation→now-cm-data-jpa
- 참조 없음
- 간접 소비자 없음
- 구현 3개 [CorpCompanyEntity](../../components/company/persistence-jpa/entity-schema/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpCompanyEntity.java) · [CorpGroupEntity](../../components/company/persistence-jpa/entity-schema/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpGroupEntity.java) · [CorpSchemaEntity](../../components/company/persistence-jpa/entity-schema/src/main/java/com/nowone/corp/persistence/jpa/entity/CorpSchemaEntity.java)

## now-corp-starter

[components/company/starter](../../components/company/starter/build.gradle)
- **유지** · 회사와 스키마 매핑을 독립 계약으로 둬 조직 조회에서 물리 DB 선택을 분리한다. [REQ-007](../requirements/coverage.md#req-007) · [REQ-014](../requirements/coverage.md#req-014)
- 사용 runtimeOnly→now-corp-application, runtimeOnly→now-corp-persistence-jpa, runtimeOnly→now-corp-graphql
- 참조 now-admin-mvc-server
- 간접 소비자 없음
