---
type: Reference
title: login 기능별 진입점
description: 인증 도메인의 기능별 서비스와 API 및 저장 구조 진입점.
tags:
  - identity
  - api
---

# login 기능별 진입점

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

같은 이름의 원본을 연결했다. ★는 직접 선언된 서비스 메서드다. 상속·별칭·동적 호출은 본문 참조로 확인한다.

## LoginAlk

- 저장 [now_login_alk](db-login.md#now_login_alk)
- [Query.loginAlk](../../components/identity/graphql/src/main/resources/graphqlall/login/login.alk.graphqls) `get(oid: String!): LoginAlk list(searchParam: SearchParam): [LoginAlk] listWithPage(searchParam: SearchParam): LoginAlkResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.loginAlk](../../components/identity/graphql/src/main/resources/graphqlall/login/login.alk.graphqls) `add(input: LoginAlkInput): LoginAlk edit(input: LoginAlkInput): LoginAlk remove(oid: String!): LoginAlk`
- 구현 [LoginAlk](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginAlk.java) · [LoginAlkRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginAlkRepository.java) · [LoginAlkService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginAlkService.java) · [DefaultLoginAlkService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginAlkService.java) · [LoginAlkMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginAlkMutationGqlController.java) · [LoginAlkQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginAlkQueryGqlController.java) · [LoginAlkJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginAlkJPAdapterRepository.java) · [LoginAlkJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginAlkJPARepository.java) · [LoginCrudConfiguration](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/LoginCrudConfiguration.java)
- ★ add, addIfAbsent, getByAlk
- 이름이 겹치는 검사 [DefaultLoginAlkServiceTest](../../components/identity/application/src/test/java/com/nowone/login/service/impl/DefaultLoginAlkServiceTest.java)

## LoginAuthenticate

- [Query.authenticate](../../components/identity/graphql/src/main/resources/graphqlall/login/login.scheme.graphqls) `authenticate(input: LoginRequest!): LoginResponse!`

## LoginConfig

- 저장 [now_login_config](db-login.md#now_login_config)
- [Query.loginConfig](../../components/identity/graphql/src/main/resources/graphqlall/login/login.config.graphqls) `get(oid: String!): LoginConfig list(searchParam: SearchParam): [LoginConfig] listWithPage(searchParam: SearchParam): LoginConfigResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.loginConfig](../../components/identity/graphql/src/main/resources/graphqlall/login/login.config.graphqls) `add(input: LoginConfigInput): LoginConfig edit(input: LoginConfigInput): LoginConfig remove(oid: String!): LoginConfig`
- 구현 [LoginConfig](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginConfig.java) · [LoginConfigRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginConfigRepository.java) · [LoginConfigService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginConfigService.java) · [DefaultLoginConfigService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginConfigService.java) · [LoginConfigMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginConfigMutationGqlController.java) · [LoginConfigQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginConfigQueryGqlController.java) · [LoginConfigJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginConfigJPAdapterRepository.java) · [LoginConfigJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginConfigJPARepository.java) · [LoginCrudConfiguration](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/LoginCrudConfiguration.java)
- ★ add, edit, remove

## LoginHistory

- 저장 [now_login_history](db-login.md#now_login_history)
- [Query.loginHistory](../../components/identity/graphql/src/main/resources/graphqlall/login/login.history.graphqls) `get(oid: String!): LoginHistory list(searchParam: SearchParam): [LoginHistory] listWithPage(searchParam: SearchParam): LoginHistoryResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.loginHistory](../../components/identity/graphql/src/main/resources/graphqlall/login/login.history.graphqls) `add(input: LoginHistoryInput): LoginHistory edit(input: LoginHistoryInput): LoginHistory remove(oid: String!): LoginHistory`
- 구현 [LoginHistory](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginHistory.java) · [LoginHistoryRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginHistoryRepository.java) · [LoginHistoryService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginHistoryService.java) · [DefaultLoginHistoryService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginHistoryService.java) · [LoginHistoryMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginHistoryMutationGqlController.java) · [LoginHistoryQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginHistoryQueryGqlController.java) · [LoginHistoryJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginHistoryJPAdapterRepository.java) · [LoginHistoryJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginHistoryJPARepository.java) · [LoginCrudConfiguration](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/LoginCrudConfiguration.java)
- ★ add
- 이름이 겹치는 검사 [DefaultLoginHistoryTest](../../adapters/integration/web-common-impl/src/test/java/com/nowone/web/http/action/impl/DefaultLoginHistoryTest.java)

## LoginInUser

- 저장 [now_login_in_user](db-login.md#now_login_in_user)
- [Query.loginInUser](../../components/identity/graphql/src/main/resources/graphqlall/login/login.inuser.graphqls) `get(oid: String!): LoginInUser list(searchParam: SearchParam): [LoginInUser] listWithPage(searchParam: SearchParam): LoginInUserResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.loginInUser](../../components/identity/graphql/src/main/resources/graphqlall/login/login.inuser.graphqls) `add(input: LoginInUserInput): LoginInUser edit(input: LoginInUserInput): LoginInUser remove(oid: String!): LoginInUser`
- 구현 [LoginInUser](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginInUser.java) · [LoginInUserRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginInUserRepository.java) · [LoginInUserService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginInUserService.java) · [DefaultLoginInUserService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginInUserService.java) · [LoginInUserMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginInUserMutationGqlController.java) · [LoginInUserQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginInUserQueryGqlController.java) · [LoginInUserJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginInUserJPAdapterRepository.java) · [LoginInUserJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginInUserJPARepository.java) · [LoginCrudConfiguration](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/LoginCrudConfiguration.java)
- ★ add, changeNextExpiredTime, expire, expireAll, listValid

## LoginUserInfo

- 저장 [now_login_user_info](db-login.md#now_login_user_info)
- [Query.loginUserInfo](../../components/identity/graphql/src/main/resources/graphqlall/login/login.userinfo.graphqls) `get(oid: String!): LoginUserInfo list(searchParam: SearchParam): [LoginUserInfo] listWithPage(searchParam: SearchParam): LoginUserInfoResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.loginUserInfo](../../components/identity/graphql/src/main/resources/graphqlall/login/login.userinfo.graphqls) `add(input: LoginUserInfoInput): LoginUserInfo edit(input: LoginUserInfoInput): LoginUserInfo remove(oid: String!): LoginUserInfo unlock(oid: String!): String initPassword(oid: String!, newPassword: String): String`
- 구현 [LoginUserInfo](../../components/identity/api/src/main/java/com/nowone/login/cmm/dto/LoginUserInfo.java) · [LoginUserInfoRepository](../../components/identity/api/src/main/java/com/nowone/login/persistence/LoginUserInfoRepository.java) · [LoginUserInfoService](../../components/identity/api/src/main/java/com/nowone/login/service/LoginUserInfoService.java) · [DefaultLoginUserInfoService](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginUserInfoService.java) · [LoginUserInfoMutationGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginUserInfoMutationGqlController.java) · [LoginUserInfoQueryGqlController](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/controller/LoginUserInfoQueryGqlController.java) · [LoginUserInfoGqlService](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/LoginUserInfoGqlService.java) · [DefaultLoginUserInfoGqlService](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlService.java) · [LoginUserInfoJPAdapterRepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginUserInfoJPAdapterRepository.java) · [LoginUserInfoJPARepository](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/repository/LoginUserInfoJPARepository.java)
- ★ add, getByLoginId, plusLoggedCount, lock, unlock, delayChangePassword, changePassword, initPassword, releaseRetiredLoginId, getOid, changeLoginStatus, edit, lockAccount
- 이름이 겹치는 검사 [DefaultLoginUserInfoServiceTest](../../components/identity/application/src/test/java/com/nowone/login/service/impl/DefaultLoginUserInfoServiceTest.java) · [DefaultLoginUserInfoGqlServiceTest](../../components/identity/graphql/src/test/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlServiceTest.java)
