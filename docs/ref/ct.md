---
type: Reference
title: ct 기능별 진입점
description: 클라이언트 도메인의 기능별 서비스와 API 및 저장 구조 진입점.
tags:
  - client
  - api
---

# ct 기능별 진입점

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

같은 이름의 원본을 연결했다. ★는 직접 선언된 서비스 메서드다. 상속·별칭·동적 호출은 본문 참조로 확인한다.

## CtClient

- 저장 [now_ct_client](db-ct.md#now_ct_client)
- [Query.ctClient](../../components/client/graphql/src/main/resources/graphqlall/ct/ct.client.graphqls) `get(oid: String!): CtClient list(searchParam: SearchParam): [CtClient] listWithPage(searchParam: SearchParam): CtClientResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.ctClient](../../components/client/graphql/src/main/resources/graphqlall/ct/ct.client.graphqls) `add(input: CtClientInput): CtClient edit(input: CtClientInput): CtClient remove(oid: String!): CtClient`
- 구현 [CtClient](../../components/client/api/src/main/java/com/nowone/ct/cmm/dto/CtClient.java) · [CtClientRepository](../../components/client/api/src/main/java/com/nowone/ct/persistence/CtClientRepository.java) · [CtClientService](../../components/client/api/src/main/java/com/nowone/ct/service/CtClientService.java) · [CtClientEventListener](../../components/client/application/src/main/java/com/nowone/ct/service/event/CtClientEventListener.java) · [DefaultCtClientService](../../components/client/application/src/main/java/com/nowone/ct/service/impl/DefaultCtClientService.java) · [CtClientMutationGqlController](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientMutationGqlController.java) · [CtClientQueryGqlController](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientQueryGqlController.java) · [CtClientJPAdapterRepository](../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/CtClientJPAdapterRepository.java) · [CtClientJPARepository](../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/repository/CtClientJPARepository.java) · [CtCrudConfiguration](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/service/CtCrudConfiguration.java)
- ★ add, edit, remove, getById, changeSecret, portableClientSecret, getOid
- 이름이 겹치는 검사 [DefaultCtClientServiceTest](../../components/client/application/src/test/java/com/nowone/ct/service/impl/DefaultCtClientServiceTest.java)

## CtClientUri

- 저장 [now_ct_client_uri](db-ct.md#now_ct_client_uri)
- [Query.ctClientUri](../../components/client/graphql/src/main/resources/graphqlall/ct/ct.clienturi.graphqls) `get(oid: String!): CtClientUri list(searchParam: SearchParam): [CtClientUri] listWithPage(searchParam: SearchParam): CtClientUriResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.ctClientUri](../../components/client/graphql/src/main/resources/graphqlall/ct/ct.clienturi.graphqls) `add(input: CtClientUriInput): CtClientUri edit(input: CtClientUriInput): CtClientUri remove(oid: String!): CtClientUri`
- 구현 [CtClientUri](../../components/client/api/src/main/java/com/nowone/ct/cmm/dto/CtClientUri.java) · [CtClientUriRepository](../../components/client/api/src/main/java/com/nowone/ct/persistence/CtClientUriRepository.java) · [CtClientUriService](../../components/client/api/src/main/java/com/nowone/ct/service/CtClientUriService.java) · [CtClientUriEventListener](../../components/client/application/src/main/java/com/nowone/ct/service/event/CtClientUriEventListener.java) · [DefaultCtClientUriService](../../components/client/application/src/main/java/com/nowone/ct/service/impl/DefaultCtClientUriService.java) · [CtClientUriMutationGqlController](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientUriMutationGqlController.java) · [CtClientUriQueryGqlController](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientUriQueryGqlController.java) · [CtClientUriJPAdapterRepository](../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/CtClientUriJPAdapterRepository.java) · [CtClientUriJPARepository](../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/repository/CtClientUriJPARepository.java) · [CtCrudConfiguration](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/service/CtCrudConfiguration.java)
- ★ add, edit, remove, get

## CtClientUser

- 저장 [now_ct_client_user](db-ct.md#now_ct_client_user)
- [Query.ctClientUser](../../components/client/graphql/src/main/resources/graphqlall/ct/ct.clientuser.graphqls) `get(oid: String!): CtClientUser list(searchParam: SearchParam): [CtClientUser] listWithPage(searchParam: SearchParam): CtClientUserResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.ctClientUser](../../components/client/graphql/src/main/resources/graphqlall/ct/ct.clientuser.graphqls) `add(input: CtClientUserInput): CtClientUser edit(input: CtClientUserInput): CtClientUser remove(oid: String!): CtClientUser`
- 구현 [CtClientUser](../../components/client/api/src/main/java/com/nowone/ct/cmm/dto/CtClientUser.java) · [CtClientUserRepository](../../components/client/api/src/main/java/com/nowone/ct/persistence/CtClientUserRepository.java) · [CtClientUserService](../../components/client/api/src/main/java/com/nowone/ct/service/CtClientUserService.java) · [CtClientUserEventListener](../../components/client/application/src/main/java/com/nowone/ct/service/event/CtClientUserEventListener.java) · [DefaultCtClientUserService](../../components/client/application/src/main/java/com/nowone/ct/service/impl/DefaultCtClientUserService.java) · [CtClientUserMutationGqlController](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientUserMutationGqlController.java) · [CtClientUserQueryGqlController](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/controller/CtClientUserQueryGqlController.java) · [CtClientUserJPAdapterRepository](../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/CtClientUserJPAdapterRepository.java) · [CtClientUserJPARepository](../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/repository/CtClientUserJPARepository.java) · [CtCrudConfiguration](../../components/client/graphql/src/main/java/com/nowone/ct/graphql/service/CtCrudConfiguration.java)
- ★ add, edit, remove, get
