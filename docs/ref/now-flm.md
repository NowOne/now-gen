---
type: Reference
title: components/file 모듈
description: 파일 컴포넌트의 Gradle 모듈과 직접 의존 및 소비자 목록.
tags:
  - file
  - gradle
---

# components/file 모듈

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. 실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다.

## now-flm-api

[components/file/api](../../components/file/api/build.gradle)
- **개선** · 파일 권한과 참조 수명을 저장 매체에서 분리하고 선택 조립을 유지한다. [REQ-051](../requirements/coverage.md#req-051) · [REQ-057](../requirements/coverage.md#req-057)
- 사용 api→now-cm-cmm, api→now-cm-event, api→now-cm-service, api→now-cm-repository
- 참조 now-admin-mvc-server, now-flm-application, now-flm-graphql, now-flm-persistence-jpa, web-common-impl
- 간접 소비자 now-content, now-flm-starter
- 구현 21개 [FlmConst](../../components/file/api/src/main/java/com/nowone/flm/cmm/constant/FlmConst.java) · [FlmAttach](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmAttach.java) · [FlmFile](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFile.java) · [FlmFileAsset](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFileAsset.java) · [FlmFileFolder](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFileFolder.java) · [FlmFileItem](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFileItem.java) · [FlmAttachRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmAttachRepository.java) · [FlmFileAssetRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmFileAssetRepository.java) · [FlmFileFolderRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmFileFolderRepository.java) · [FlmFileItemRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmFileItemRepository.java) · [FlmFileRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmFileRepository.java) · [AttachmentDestruction](../../components/file/api/src/main/java/com/nowone/flm/service/AttachmentDestruction.java) · [AttachmentHold](../../components/file/api/src/main/java/com/nowone/flm/service/AttachmentHold.java) · [FlmArtifactRemoval](../../components/file/api/src/main/java/com/nowone/flm/service/FlmArtifactRemoval.java) · [FlmAttachService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmAttachService.java) · [FlmFileAssetService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmFileAssetService.java) · [FlmFileFolderService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmFileFolderService.java) · [FlmFileInterService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmFileInterService.java) · [FlmFileItemService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmFileItemService.java) · [FlmFileService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmFileService.java) · [FlmTemporaryCleanup](../../components/file/api/src/main/java/com/nowone/flm/service/FlmTemporaryCleanup.java)

## now-flm-application

[components/file/application](../../components/file/application/build.gradle)
- **개선** · 파일 권한과 참조 수명을 저장 매체에서 분리하고 선택 조립을 유지한다. [REQ-051](../requirements/coverage.md#req-051) · [REQ-057](../requirements/coverage.md#req-057)
- 사용 api→now-cm-event, api→now-share-api, api→now-flm-api
- 참조 now-content, now-flm-starter
- 간접 소비자 now-admin-mvc-server
- 구현 13개 [FlmAttachEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmAttachEventListener.java) · [FlmEventHistory](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmEventHistory.java) · [FlmFileAssetEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmFileAssetEventListener.java) · [FlmFileEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmFileEventListener.java) · [FlmFileFolderEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmFileFolderEventListener.java) · [FlmFileItemEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmFileItemEventListener.java) · [DefaultFlmAttachService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java) · [DefaultFlmFileAssetService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileAssetService.java) · [DefaultFlmFileFolderService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileFolderService.java) · [DefaultFlmFileInterService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileInterService.java) · [DefaultFlmFileItemService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileItemService.java) · [DefaultFlmFileService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileService.java) · [DefaultFlmTemporaryCleanup](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmTemporaryCleanup.java)
- 검사 3개 [FlmEventHistoryTest](../../components/file/application/src/test/java/com/nowone/flm/service/event/FlmEventHistoryTest.java) · [DefaultFlmFileInterServiceTest](../../components/file/application/src/test/java/com/nowone/flm/service/impl/DefaultFlmFileInterServiceTest.java) · [FlmUploadPolicyTest](../../components/file/application/src/test/java/com/nowone/flm/service/impl/FlmUploadPolicyTest.java)

## now-flm-graphql

[components/file/graphql](../../components/file/graphql/build.gradle)
- **개선** · 파일 권한과 참조 수명을 저장 매체에서 분리하고 선택 조립을 유지한다. [REQ-051](../requirements/coverage.md#req-051) · [REQ-057](../requirements/coverage.md#req-057)
- 사용 api→now-cm-graphql-service, api→now-flm-api, api→now-cm-graphql-controller
- 참조 now-flm-starter
- 간접 소비자 now-admin-mvc-server
- 구현 15개 [FlmAttachMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmAttachMutationGqlController.java) · [FlmAttachQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmAttachQueryGqlController.java) · [FlmFileAssetMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileAssetMutationGqlController.java) · [FlmFileAssetQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileAssetQueryGqlController.java) · [FlmFileFolderMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileFolderMutationGqlController.java) · [FlmFileFolderQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileFolderQueryGqlController.java) · [FlmFileItemMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileItemMutationGqlController.java) · [FlmFileItemQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileItemQueryGqlController.java) · [FlmFileMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileMutationGqlController.java) · [FlmFileQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileQueryGqlController.java) · [FlmCrudConfiguration](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/FlmCrudConfiguration.java) · [FlmFileFolderGqlService](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/FlmFileFolderGqlService.java) · [FlmFileGqlService](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/FlmFileGqlService.java) · [DefaultFlmFileFolderGqlService](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/impl/DefaultFlmFileFolderGqlService.java) · [DefaultFlmFileGqlService](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/impl/DefaultFlmFileGqlService.java)

## now-flm-persistence-jpa

[components/file/persistence-jpa](../../components/file/persistence-jpa/build.gradle)
- **개선** · 파일 권한과 참조 수명을 저장 매체에서 분리하고 선택 조립을 유지한다. [REQ-051](../requirements/coverage.md#req-051) · [REQ-057](../requirements/coverage.md#req-057)
- 사용 api→now-cm-data-jpa, api→now-flm-api
- 참조 now-content, now-flm-starter
- 간접 소비자 now-admin-mvc-server
- 구현 15개 [FlmAttachJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmAttachJPAdapterRepository.java) · [FlmFileAssetJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileAssetJPAdapterRepository.java) · [FlmFileFolderJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileFolderJPAdapterRepository.java) · [FlmFileItemJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileItemJPAdapterRepository.java) · [FlmFileJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileJPAdapterRepository.java) · [FlmAttachEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmAttachEntity.java) · [FlmFileAssetEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmFileAssetEntity.java) · [FlmFileEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmFileEntity.java) · [FlmFileFolderEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmFileFolderEntity.java) · [FlmFileItemEntity](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/entity/FlmFileItemEntity.java) · [FlmAttachJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmAttachJPARepository.java) · [FlmFileAssetJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmFileAssetJPARepository.java) · [FlmFileFolderJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmFileFolderJPARepository.java) · [FlmFileItemJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmFileItemJPARepository.java) · [FlmFileJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmFileJPARepository.java)

## now-flm-starter

[components/file/starter](../../components/file/starter/build.gradle)
- **개선** · 파일 권한과 참조 수명을 저장 매체에서 분리하고 선택 조립을 유지한다. [REQ-051](../requirements/coverage.md#req-051) · [REQ-057](../requirements/coverage.md#req-057)
- 사용 runtimeOnly→now-flm-application, runtimeOnly→now-flm-persistence-jpa, runtimeOnly→now-flm-graphql
- 참조 now-admin-mvc-server
- 간접 소비자 없음
