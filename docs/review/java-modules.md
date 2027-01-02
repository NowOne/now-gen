---
type: Reference
title: "Java 모듈별 검토 지도"
description: "Java 모듈별 선언 수와 분기 및 중복 후보를 현재 소스 조회 경로와 함께 정리한다."
tags: [Java, 모듈, 탐색]
---
# Java 모듈별 검토 지도

[시작](../guide/README.md) · [작업별 구현 위치](../ref/index.md) · [분석 방법](../tools/java.py)

운영 파일 1,528개 · 메서드와 생성자 9,749개 · 동일 본문 후보 68개

JDK 25로 파싱한 선언 기준이다. 중첩 타입과 인터페이스를 포함하고 Lombok이 생성하는 멤버는 제외한다. 분기는 조건문, 반복, case, catch, 삼항식과 단락 평가 연산자 수다. 동일 본문은 최상위 문장 2개 이상이며 JDK가 출력한 본문 100자 이상이 같은 선언 수다. 같은 본문이라도 트랜잭션과 정책이 다를 수 있다. 수치만으로 통합하지 않는다.

`python -B -X utf8 docs/tools/java.py 'AbstractJPAAdapter#editExisting'`으로 현재 소스 경계를 확인한다. `--source`는 일치 메서드만, `--duplicates`는 동일 본문 위치를 출력한다. 전체 재검사에는 `--check`, 코드 변경 후 표와 로컬 색인 갱신에는 `--write`를 쓴다.

| 모듈 | 파일 | 선언 | 동일 본문 | 분기가 가장 많은 선언 |
|---|---:|---:|---:|---|
| [now-chat-web](../../adapters/integration/chat-web/build.gradle) | 12 | 74 | 0 | [ChatPush.register](../../adapters/integration/chat-web/src/main/java/com/nowone/web/chat/ChatPush.java#L62) · 18 |
| [common](../../adapters/integration/common/build.gradle) | 26 | 107 | 0 | [AjaxGqlDTO.getExtensionsMap](../../adapters/integration/common/src/main/java/com/nowone/common/dto/AjaxGqlDTO.java#L182) · 6 |
| [common-impl](../../adapters/integration/common-impl/build.gradle) | 31 | 147 | 1 | [PasswordCharacterPool.selectGroups](../../adapters/integration/common-impl/src/main/java/com/nowone/common/validator/impl/PasswordCharacterPool.java#L114) · 18 |
| [security-impl](../../adapters/integration/security-impl/build.gradle) | 20 | 172 | 1 | [SecurityAuthenticationProvider.authenticate](../../adapters/integration/security-impl/src/main/java/com/nowone/web/mvc/spring/security/SecurityAuthenticationProvider.java#L251) · 25 |
| [web-admin-impl](../../adapters/integration/web-admin-impl/build.gradle) | 7 | 28 | 7 | [DefaultAdminHttpModelService.getRequestInfo](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java#L75) · 8 |
| [web-common](../../adapters/integration/web-common/build.gradle) | 1 | 3 | 0 | [PasswordChange.decrypt](../../adapters/integration/web-common/src/main/java/com/nowone/web/http/action/PasswordChange.java#L21) · 1 |
| [web-common-impl](../../adapters/integration/web-common-impl/build.gradle) | 20 | 142 | 10 | [DefaultSnsResultHttpAction.handleCallback](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/http/action/impl/DefaultSnsResultHttpAction.java#L211) · 22 |
| [now-cm-event-spring](../../adapters/messaging/spring/build.gradle) | 1 | 2 | 0 | — |
| [now-cm-data-jpa](../../adapters/persistence/jpa/build.gradle) | 15 | 170 | 0 | [JpaCriteriaSupport.buildPredicate](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/support/JpaCriteriaSupport.java#L608) · 19 |
| [now-cm-multi-tenant](../../adapters/persistence/tenancy/build.gradle) | 2 | 14 | 0 | [SchemaMultiTenantConnectionProvider.releaseConnection](../../adapters/persistence/tenancy/src/main/java/com/nowone/cm/tenant/SchemaMultiTenantConnectionProvider.java#L65) · 7 |
| [now-cm-webmvc-upload](../../adapters/storage/build.gradle) | 19 | 110 | 0 | [FileUploadInfo.createThumbnail](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/FileUploadInfo.java#L415) · 12 |
| [now-approval-api](../../components/approval/api/build.gradle) | 4 | 51 | 0 | [ApprovalPlan.생성자](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java#L93) · 15 |
| [now-approval-application](../../components/approval/application/build.gradle) | 5 | 69 | 0 | [DefaultApprovalService.decide](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java#L285) · 25 |
| [now-approval-persistence](../../components/approval/persistence/build.gradle) | 2 | 20 | 0 | [Ledger.open](../../components/approval/persistence/src/main/java/com/nowone/approval/persistence/Ledger.java#L98) · 4 |
| [now-approval-persistence-jpa](../../components/approval/persistence-jpa/build.gradle) | 8 | 20 | 0 | [JpaApprovalRepository.save](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/JpaApprovalRepository.java#L256) · 13 |
| [now-am-api](../../components/authorization/api/build.gradle) | 35 | 182 | 0 | [AmRoleSubject.getTargetOid](../../components/authorization/api/src/main/java/com/nowone/am/cmm/dto/AmRoleSubject.java#L63) · 1 |
| [now-am-application](../../components/authorization/application/build.gradle) | 24 | 171 | 5 | [GqlAmAccessChecker.allows](../../components/authorization/application/src/main/java/com/nowone/am/inter/impl/GqlAmAccessChecker.java#L55) · 14 |
| [now-am-graphql](../../components/authorization/graphql/build.gradle) | 25 | 107 | 2 | — |
| [now-am-persistence-jpa](../../components/authorization/persistence-jpa/build.gradle) | 31 | 98 | 0 | [AmResourceJPAdapterRepository.updateToEntity](../../components/authorization/persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java#L156) · 18 |
| [now-am-starter](../../components/authorization/starter/build.gradle) | 1 | 10 | 0 | — |
| [now-chat-api](../../components/chat/api/build.gradle) | 7 | 75 | 0 | [Chat.생성자](../../components/chat/api/src/main/java/com/nowone/chat/cmm/Chat.java#L34) · 5 |
| [now-chat-application](../../components/chat/application/build.gradle) | 2 | 35 | 0 | [DefaultChatService.send](../../components/chat/application/src/main/java/com/nowone/chat/service/impl/DefaultChatService.java#L186) · 18 |
| [now-chat-persistence-jpa](../../components/chat/persistence-jpa/build.gradle) | 13 | 60 | 0 | [JpaChatRepository.retention](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/JpaChatRepository.java#L736) · 29 |
| [now-chat-starter](../../components/chat/starter/build.gradle) | 1 | 3 | 0 | — |
| [now-ct-api](../../components/client/api/build.gradle) | 12 | 59 | 0 | [CtClientUser.isYn](../../components/client/api/src/main/java/com/nowone/ct/cmm/dto/CtClientUser.java#L102) · 1 |
| [now-ct-application](../../components/client/application/build.gradle) | 8 | 43 | 0 | [DefaultCtClientService.add](../../components/client/application/src/main/java/com/nowone/ct/service/impl/DefaultCtClientService.java#L88) · 2 |
| [now-ct-graphql](../../components/client/graphql/build.gradle) | 7 | 27 | 0 | — |
| [now-ct-persistence-jpa](../../components/client/persistence-jpa/build.gradle) | 6 | 23 | 0 | [CtClientJPAdapterRepository.updateToEntity](../../components/client/persistence-jpa/src/main/java/com/nowone/ct/persistence/jpa/CtClientJPAdapterRepository.java#L143) · 31 |
| [now-ct-persistence-jpa-entity](../../components/client/persistence-jpa/entity/build.gradle) | 3 | 0 | 0 | — |
| [now-ct-persistence-jpa-entity-schema](../../components/client/persistence-jpa/entity-schema/build.gradle) | 3 | 0 | 0 | — |
| [now-ct-starter](../../components/client/starter/build.gradle) | 0 | 0 | 0 | — |
| [now-corp-api](../../components/company/api/build.gradle) | 11 | 51 | 0 | [CorpSchema.getTargetOid](../../components/company/api/src/main/java/com/nowone/corp/cmm/dto/CorpSchema.java#L63) · 1 |
| [now-corp-application](../../components/company/application/build.gradle) | 4 | 19 | 0 | [DefaultCorpModelInterService.getSchema](../../components/company/application/src/main/java/com/nowone/corp/inter/impl/DefaultCorpModelInterService.java#L93) · 4 |
| [now-corp-graphql](../../components/company/graphql/build.gradle) | 9 | 33 | 0 | — |
| [now-corp-persistence-jpa](../../components/company/persistence-jpa/build.gradle) | 6 | 31 | 0 | [CorpGroupJPAdapterRepository.updateToEntity](../../components/company/persistence-jpa/src/main/java/com/nowone/corp/persistence/jpa/CorpGroupJPAdapterRepository.java#L125) · 14 |
| [now-corp-persistence-jpa-entity](../../components/company/persistence-jpa/entity/build.gradle) | 3 | 0 | 0 | — |
| [now-corp-persistence-jpa-entity-schema](../../components/company/persistence-jpa/entity-schema/build.gradle) | 3 | 0 | 0 | — |
| [now-corp-starter](../../components/company/starter/build.gradle) | 0 | 0 | 0 | — |
| [now-cms-api](../../components/content/api/build.gradle) | 60 | 439 | 0 | [CmsSceneValidator.validateObject](../../components/content/api/src/main/java/com/nowone/cms/cmm/util/CmsSceneValidator.java#L448) · 18 |
| [now-cms-application](../../components/content/application/build.gradle) | 51 | 491 | 0 | [DefaultCmsStaffAccess.decide](../../components/content/application/src/main/java/com/nowone/cms/service/impl/DefaultCmsStaffAccess.java#L81) · 30 |
| [now-cms-approval](../../components/content/approval/build.gradle) | 2 | 32 | 0 | [CmsPublicationAction.validate](../../components/content/approval/src/main/java/com/nowone/cms/approval/CmsPublicationAction.java#L266) · 14 |
| [now-cms-graphql](../../components/content/graphql/build.gradle) | 53 | 334 | 14 | [DefaultCmsWritingService.compose](../../components/content/graphql/src/main/java/com/nowone/cms/graphql/service/impl/DefaultCmsWritingService.java#L186) · 62 |
| [now-cms-persistence-jpa](../../components/content/persistence-jpa/build.gradle) | 42 | 172 | 0 | [CmsContentRevisionJPAdapterRepository.updateToEntity](../../components/content/persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsContentRevisionJPAdapterRepository.java#L118) · 18 |
| [now-cms-starter](../../components/content/starter/build.gradle) | 9 | 80 | 0 | [CmsSiteController.render](../../components/content/starter/src/main/java/com/nowone/cms/site/CmsSiteController.java#L95) · 30 |
| [now-flm-api](../../components/file/api/build.gradle) | 21 | 108 | 0 | [AttachmentDestruction.permits](../../components/file/api/src/main/java/com/nowone/flm/service/AttachmentDestruction.java#L30) · 13 |
| [now-flm-application](../../components/file/application/build.gradle) | 13 | 91 | 0 | [DefaultFlmAttachService.saveItem](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java#L155) · 34 |
| [now-flm-graphql](../../components/file/graphql/build.gradle) | 15 | 55 | 0 | [FlmFileFolderMutationGqlController.inputToDTO](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileFolderMutationGqlController.java#L38) · 4 |
| [now-flm-persistence-jpa](../../components/file/persistence-jpa/build.gradle) | 15 | 47 | 0 | [FlmFileItemJPAdapterRepository.updateToEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileItemJPAdapterRepository.java#L146) · 29 |
| [now-flm-starter](../../components/file/starter/build.gradle) | 0 | 0 | 0 | — |
| [now-login-api](../../components/identity/api/build.gradle) | 20 | 126 | 0 | [LoginConst.isValid](../../components/identity/api/src/main/java/com/nowone/login/cmm/constant/LoginConst.java#L23) · 2 |
| [now-login-application](../../components/identity/application/build.gradle) | 9 | 63 | 2 | [DefaultLoginUserInfoService.edit](../../components/identity/application/src/main/java/com/nowone/login/service/impl/DefaultLoginUserInfoService.java#L292) · 8 |
| [now-login-graphql](../../components/identity/graphql/build.gradle) | 13 | 52 | 0 | [DefaultLoginUserInfoGqlService.initPassword](../../components/identity/graphql/src/main/java/com/nowone/login/graphql/service/impl/DefaultLoginUserInfoGqlService.java#L83) · 6 |
| [now-login-persistence-jpa](../../components/identity/persistence-jpa/build.gradle) | 10 | 46 | 0 | [LoginInUserJPAdapterRepository.updateToEntity](../../components/identity/persistence-jpa/src/main/java/com/nowone/login/persistence/jpa/LoginInUserJPAdapterRepository.java#L138) · 28 |
| [now-login-persistence-jpa-entity](../../components/identity/persistence-jpa/entity/build.gradle) | 5 | 0 | 0 | — |
| [now-login-persistence-jpa-entity-schema](../../components/identity/persistence-jpa/entity-schema/build.gradle) | 5 | 0 | 0 | — |
| [now-login-starter](../../components/identity/starter/build.gradle) | 0 | 0 | 0 | — |
| [now-notice-api](../../components/notice/api/build.gradle) | 6 | 43 | 0 | [NoticeCenter.생성자](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeCenter.java#L40) · 12 |
| [now-notice-application](../../components/notice/application/build.gradle) | 3 | 35 | 0 | [DefaultNoticeCenter.report](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java#L265) · 11 |
| [now-notice-persistence-jpa](../../components/notice/persistence-jpa/build.gradle) | 7 | 29 | 0 | [JpaNoticeRepository.setMuted](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java#L184) · 2 |
| [now-notice-starter](../../components/notice/starter/build.gradle) | 2 | 6 | 0 | [NoticeWorkerProperties.생성자](../../components/notice/starter/src/main/java/com/nowone/notice/starter/NoticeWorkerProperties.java#L13) · 2 |
| [now-hr-api](../../components/organization/api/build.gradle) | 25 | 144 | 0 | [HrFieldDefinitions.accepts](../../components/organization/api/src/main/java/com/nowone/hr/service/HrFieldDefinitions.java#L8) · 8 |
| [now-hr-application](../../components/organization/application/build.gradle) | 28 | 224 | 6 | [DefaultHrProfileService.save](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrProfileService.java#L137) · 22 |
| [now-hr-approval](../../components/organization/approval/build.gradle) | 9 | 52 | 0 | [HrAliasAction.original](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrAliasAction.java#L69) · 10 |
| [now-hr-graphql](../../components/organization/graphql/build.gradle) | 18 | 93 | 0 | [DefaultHrUserGqlService.processList](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/service/impl/DefaultHrUserGqlService.java#L56) · 7 |
| [now-hr-persistence-jpa](../../components/organization/persistence-jpa/build.gradle) | 16 | 78 | 0 | [HrUserJPAdapterRepository.updateToEntity](../../components/organization/persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java#L232) · 32 |
| [now-hr-starter](../../components/organization/starter/build.gradle) | 1 | 10 | 0 | — |
| [now-share-api](../../components/reference/api/build.gradle) | 42 | 214 | 0 | [ShareSetting.생성자](../../components/reference/api/src/main/java/com/nowone/share/cmm/dto/ShareSetting.java#L22) · 16 |
| [now-share-application](../../components/reference/application/build.gradle) | 31 | 180 | 2 | [DefaultShareCodeBatch.resolve](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeBatch.java#L103) · 23 |
| [now-share-graphql](../../components/reference/graphql/build.gradle) | 31 | 120 | 4 | [DefaultShareGroupGqlService.project](../../components/reference/graphql/src/main/java/com/nowone/share/graphql/service/impl/DefaultShareGroupGqlService.java#L107) · 15 |
| [now-share-persistence-jpa](../../components/reference/persistence-jpa/build.gradle) | 31 | 135 | 2 | [ShareGroupJPAdapterRepository.updateToEntity](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java#L161) · 14 |
| [now-share-starter](../../components/reference/starter/build.gradle) | 1 | 2 | 0 | — |
| [now-cm-batch](../../platform/batch/build.gradle) | 1 | 4 | 0 | [ChunkBatch.advance](../../platform/batch/src/main/java/com/nowone/cm/batch/ChunkBatch.java#L32) · 11 |
| [now-cm-cache](../../platform/cache/build.gradle) | 12 | 75 | 0 | [AbstractCmCacheManager.clear](../../platform/cache/src/main/java/com/nowone/cm/cache/abst/AbstractCmCacheManager.java#L96) · 3 |
| [now-cm-action](../../platform/core/action/build.gradle) | 13 | 37 | 0 | [AbstractActionRegistry.register](../../platform/core/action/src/main/java/com/nowone/cm/action/abst/AbstractActionRegistry.java#L20) · 4 |
| [now-cm-cmm](../../platform/core/base/build.gradle) | 74 | 694 | 2 | [Base64ClrUtil.decodeRaw](../../platform/core/base/src/main/java/com/nowone/cm/util/Base64ClrUtil.java#L109) · 16 |
| [now-cm-validator](../../platform/core/validation/build.gradle) | 19 | 72 | 0 | [ContinueCountValidator.check](../../platform/core/validation/src/main/java/com/nowone/cm/validate/impl/ContinueCountValidator.java#L32) · 4 |
| [now-cm-data](../../platform/data/model/build.gradle) | 18 | 235 | 0 | [SearchUtil.isWhere](../../platform/data/model/src/main/java/com/nowone/cm/data/search/SearchUtil.java#L255) · 39 |
| [now-cm-repository](../../platform/data/repository/build.gradle) | 3 | 25 | 0 | — |
| [now-cm-event](../../platform/event/build.gradle) | 6 | 19 | 0 | [AbstractEventListener.on](../../platform/event/src/main/java/com/nowone/cm/event/abst/AbstractEventListener.java#L37) · 5 |
| [now-cm-graphql-controller](../../platform/graphql/controller/build.gradle) | 6 | 34 | 0 | [AbstractBaseQueryGqlController.isDefaultEmpty](../../platform/graphql/controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseQueryGqlController.java#L90) · 12 |
| [now-cm-graphql](../../platform/graphql/schema/build.gradle) | 7 | 23 | 1 | [CmGraphQLException.getExtensionsMap](../../platform/graphql/schema/src/main/java/com/nowone/cm/graphql/exception/CmGraphQLException.java#L91) · 6 |
| [now-cm-graphql-service](../../platform/graphql/service/build.gradle) | 4 | 27 | 0 | [AbstractSolidCacheGqlService.get](../../platform/graphql/service/src/main/java/com/nowone/cm/graphql/service/abst/AbstractSolidCacheGqlService.java#L46) · 3 |
| [now-cm-scheduler](../../platform/scheduler/build.gradle) | 4 | 46 | 0 | [EmbeddedScheduler.install](../../platform/scheduler/src/main/java/com/nowone/cm/scheduler/EmbeddedScheduler.java#L177) · 15 |
| [now-cm-access](../../platform/security/access/build.gradle) | 3 | 9 | 0 | [SolutionAccounts.toUser](../../platform/security/access/src/main/java/com/nowone/solutions/access/SolutionAccounts.java#L37) · 5 |
| [now-cm-client](../../platform/security/client/build.gradle) | 6 | 142 | 0 | [ClientHttpApi.call](../../platform/security/client/src/main/java/com/nowone/cm/client/ClientHttpApi.java#L275) · 16 |
| [now-cm-crypto](../../platform/security/crypto/build.gradle) | 48 | 641 | 0 | [DefaultPortableKeyCryptor.hasLegacyStructure](../../platform/security/crypto/src/main/java/com/nowone/cm/crypto/service/impl/DefaultPortableKeyCryptor.java#L87) · 16 |
| [now-cm-crypto-bc](../../platform/security/crypto-bc/build.gradle) | 1 | 23 | 0 | [BouncyCastleCryptoService.doGCMBlockCipher](../../platform/security/crypto-bc/src/main/java/com/nowone/cm/crypto/service/impl/BouncyCastleCryptoService.java#L278) · 5 |
| [now-cm-crypto-jasypt](../../platform/security/crypto-jasypt/build.gradle) | 1 | 4 | 0 | [JasyptStringEncryptor.encrypt](../../platform/security/crypto-jasypt/src/main/java/com/nowone/cm/crypto/jasypt/impl/JasyptStringEncryptor.java#L34) · 1 |
| [login-support](../../platform/security/login-support/build.gradle) | 5 | 30 | 0 | [ConfigValues.getMap](../../platform/security/login-support/src/main/java/com/nowone/common/inter/ConfigValues.java#L98) · 2 |
| [now-cm-passwd](../../platform/security/passwd/build.gradle) | 9 | 55 | 0 | [PBKDF2PasswordEncoder.생성자](../../platform/security/passwd/src/main/java/com/nowone/cm/passwd/impl/PBKDF2PasswordEncoder.java#L51) · 7 |
| [now-cm-security-cert-bc](../../platform/security/security-cert-bc/build.gradle) | 1 | 7 | 0 | [BcSelfSignedCertificateService.validateArguments](../../platform/security/security-cert-bc/src/main/java/com/nowone/cm/crypto/service/impl/BcSelfSignedCertificateService.java#L311) · 6 |
| [now-cm-sns](../../platform/security/sns/build.gradle) | 19 | 172 | 0 | [MsOIDCSnsAuthService.init](../../platform/security/sns/src/main/java/com/nowone/cm/sns/service/impl/MsOIDCSnsAuthService.java#L152) · 13 |
| [now-cm-token](../../platform/security/token/build.gradle) | 1 | 4 | 0 | — |
| [now-cm-token-jwt](../../platform/security/token-jwt/build.gradle) | 10 | 74 | 2 | [JwtKey.parse](../../platform/security/token-jwt/src/main/java/com/nowone/cm/token/jwt/dto/JwtKey.java#L230) · 15 |
| [now-cm-service](../../platform/transaction/build.gradle) | 26 | 135 | 0 | [BulkWrite.apply](../../platform/transaction/src/main/java/com/nowone/cm/service/BulkWrite.java#L43) · 19 |
| [now-cm-a2ui-service](../../platform/web/a2ui/build.gradle) | 14 | 104 | 0 | [A2uiIndependentPage.validate](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/A2uiIndependentPage.java#L38) · 34 |
| [now-cm-web](../../platform/web/base/build.gradle) | 7 | 44 | 0 | [AbstractWebScriptCrypto.getKeyBundle](../../platform/web/base/src/main/java/com/nowone/web/cm/service/abst/AbstractWebScriptCrypto.java#L240) · 13 |
| [now-cm-webmvc-boot](../../platform/web/boot/build.gradle) | 9 | 43 | 0 | [AbstractGlobalExceptionHandler.applyErrorStatus](../../platform/web/boot/src/main/java/com/nowone/web/mvc/spring/exception/AbstractGlobalExceptionHandler.java#L116) · 6 |
| [now-cm-web-http-client](../../platform/web/http-client/build.gradle) | 2 | 58 | 0 | [HttpUrlConnService.buildHttpRequest](../../platform/web/http-client/src/main/java/com/nowone/cm/web/http/client/HttpUrlConnService.java#L114) · 11 |
| [now-cm-http-service](../../platform/web/http-service/build.gradle) | 10 | 49 | 0 | [AbstractHttpParam.bindAllowed](../../platform/web/http-service/src/main/java/com/nowone/web/cm/http/action/abst/AbstractHttpParam.java#L171) · 8 |
| [now-cm-webmvc](../../platform/web/mvc/build.gradle) | 46 | 378 | 7 | [HttpUtil.isValidIp](../../platform/web/mvc/src/main/java/com/nowone/web/mvc/cm/util/HttpUtil.java#L291) · 25 |
| [now-cm-restclient-service](../../platform/web/rest-client/build.gradle) | 10 | 96 | 0 | [AbstractRepositoryRestController.callByType](../../platform/web/rest-client/src/main/java/com/nowone/cm/restclient/controller/AbstractRepositoryRestController.java#L129) · 2 |
| [now-admin-mvc-server](../../solutions/admin/build.gradle) | 60 | 310 | 0 | [A2uiDraftController.apply](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java#L98) · 26 |
| [now-chat](../../solutions/chat/build.gradle) | 1 | 1 | 0 | — |
| [now-chat-host](../../solutions/chat-host/build.gradle) | 4 | 29 | 0 | [NoticeAction.prepare](../../solutions/chat-host/src/main/java/com/nowone/solutions/desk/notice/NoticeAction.java#L64) · 4 |
| [now-minimal](../../solutions/minimal/build.gradle) | 1 | 1 | 0 | — |
| [now-content](../../solutions/sample/build.gradle) | 5 | 16 | 0 | [DefaultSpaceService.find](../../solutions/sample/src/main/java/com/nowone/solutions/content/DefaultSpaceService.java#L72) · 8 |
| [now-cm-gen](../../tools/ai/build.gradle) | 80 | 367 | 0 | [SourceGenMain.run](../../tools/ai/src/main/java/com/nowone/cm/gen/source/SourceGenMain.java#L35) · 42 |
| [now-quality](../../tools/architecture/build.gradle) | 0 | 0 | 0 | — |
| [test-support](../../tools/verification/http/build.gradle) | 1 | 9 | 0 | [SolutionServer.request](../../tools/verification/http/src/main/java/com/nowone/solutions/access/SolutionServer.java#L77) · 1 |
| [now-chat-ui](../../ui/chat/build.gradle) | 0 | 0 | 0 | — |
| [now-cm-webui](../../ui/components/build.gradle) | 0 | 0 | 0 | — |
