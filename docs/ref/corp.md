---
type: Reference
title: corp 기능별 진입점
description: 회사 도메인의 기능별 서비스와 API 및 저장 구조 진입점.
tags:
  - company
  - api
---

# corp 기능별 진입점

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

같은 이름의 원본을 연결했다. ★는 직접 선언된 서비스 메서드다. 상속·별칭·동적 호출은 본문 참조로 확인한다.

## CorpCompany

- 저장 [now_corp_company](db-corp.md#now_corp_company)
- [Query.corpCompany](../../components/company/graphql/src/main/resources/graphqlall/corp/corp.company.graphqls) `get(oid: String!): CorpCompany list(searchParam: SearchParam): [CorpCompany] listWithPage(searchParam: SearchParam): CorpCompanyResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.corpCompany](../../components/company/graphql/src/main/resources/graphqlall/corp/corp.company.graphqls) `add(input: CorpCompanyInput): CorpCompany edit(input: CorpCompanyInput): CorpCompany remove(oid: String!): CorpCompany`
- 구현 [CorpCompany](../../components/company/api/src/main/java/com/nowone/corp/cmm/dto/CorpCompany.java) · [CorpCompanyRepository](../../components/company/api/src/main/java/com/nowone/corp/persistence/CorpCompanyRepository.java) · [CorpCompanyService](../../components/company/api/src/main/java/com/nowone/corp/service/CorpCompanyService.java) · [DefaultCorpCompanyService](../../components/company/application/src/main/java/com/nowone/corp/service/impl/DefaultCorpCompanyService.java) · [CorpCompanyMutationGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpCompanyMutationGqlController.java) · [CorpCompanyQueryGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpCompanyQueryGqlController.java) · [CorpCompanyJPAdapterRepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpCompanyJPAdapterRepository.java) · [CorpCompanyJPARepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/repository/CorpCompanyJPARepository.java) · [CorpCrudConfiguration](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/service/CorpCrudConfiguration.java)
- ★ add, addAll, edit, remove, getById, getOid
- 이름이 겹치는 검사 [CorpCompanyEditTest](../../components/company/persistence-jpa/src/test/java/com/nowone/corp/persistence/jpa/CorpCompanyEditTest.java)

## CorpGroup

- 저장 [now_corp_group](db-corp.md#now_corp_group)
- [Query.corpGroup](../../components/company/graphql/src/main/resources/graphqlall/corp/corp.group.graphqls) `get(oid: String!): CorpGroup list(searchParam: SearchParam): [CorpGroup] listWithPage(searchParam: SearchParam): CorpGroupResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.corpGroup](../../components/company/graphql/src/main/resources/graphqlall/corp/corp.group.graphqls) `add(input: CorpGroupInput): CorpGroup edit(input: CorpGroupInput): CorpGroup remove(oid: String!): CorpGroup changeParentOrder(oid: String!, parentOid:String!, preOid:String): CorpGroup changeUseYn(oid: String!, useYn:String!): CorpGroup`
- 구현 [CorpGroup](../../components/company/api/src/main/java/com/nowone/corp/cmm/dto/CorpGroup.java) · [CorpGroupRepository](../../components/company/api/src/main/java/com/nowone/corp/persistence/CorpGroupRepository.java) · [CorpGroupService](../../components/company/api/src/main/java/com/nowone/corp/service/CorpGroupService.java) · [DefaultCorpGroupService](../../components/company/application/src/main/java/com/nowone/corp/service/impl/DefaultCorpGroupService.java) · [CorpGroupMutationGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpGroupMutationGqlController.java) · [CorpGroupQueryGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpGroupQueryGqlController.java) · [CorpGroupGqlService](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/service/CorpGroupGqlService.java) · [DefaultCorpGroupGqlService](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/service/impl/DefaultCorpGroupGqlService.java) · [CorpGroupJPAdapterRepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpGroupJPAdapterRepository.java) · [CorpGroupJPARepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/repository/CorpGroupJPARepository.java)
- ★ add, edit, remove, changeParentOrder, changeUseYn

## CorpSchema

- 저장 [now_corp_schema](db-corp.md#now_corp_schema)
- [Query.corpSchema](../../components/company/graphql/src/main/resources/graphqlall/corp/corp.schema.graphqls) `get(oid: String!): CorpSchema list(searchParam: SearchParam): [CorpSchema] listWithPage(searchParam: SearchParam): CorpSchemaResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.corpSchema](../../components/company/graphql/src/main/resources/graphqlall/corp/corp.schema.graphqls) `add(input: CorpSchemaInput): CorpSchema edit(input: CorpSchemaInput): CorpSchema remove(oid: String!): CorpSchema`
- 구현 [CorpSchema](../../components/company/api/src/main/java/com/nowone/corp/cmm/dto/CorpSchema.java) · [CorpSchemaRepository](../../components/company/api/src/main/java/com/nowone/corp/persistence/CorpSchemaRepository.java) · [CorpSchemaService](../../components/company/api/src/main/java/com/nowone/corp/service/CorpSchemaService.java) · [DefaultCorpSchemaService](../../components/company/application/src/main/java/com/nowone/corp/service/impl/DefaultCorpSchemaService.java) · [CorpSchemaMutationGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpSchemaMutationGqlController.java) · [CorpSchemaQueryGqlController](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/controller/CorpSchemaQueryGqlController.java) · [CorpSchemaJPAdapterRepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpSchemaJPAdapterRepository.java) · [CorpSchemaJPARepository](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/repository/CorpSchemaJPARepository.java) · [CorpCrudConfiguration](../../components/company/graphql/src/main/java/com/nowone/corp/graphql/service/CorpCrudConfiguration.java)
