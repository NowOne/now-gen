---
type: Reference
title: flm 기능별 진입점
description: 파일 도메인의 기능별 서비스와 API 및 저장 구조 진입점.
tags:
  - file
  - api
---

# flm 기능별 진입점

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

같은 이름의 원본을 연결했다. ★는 직접 선언된 서비스 메서드다. 상속·별칭·동적 호출은 본문 참조로 확인한다.

## FlmAttach

- 저장 [now_flm_attach](db-flm.md#now_flm_attach)
- [Query.flmAttach](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.attach.graphqls) `get(oid: String!): FlmAttach list(searchParam: SearchParam): [FlmAttach] listWithPage(searchParam: SearchParam): FlmAttachResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.flmAttach](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.attach.graphqls) `add(input: FlmAttachInput): FlmAttach edit(input: FlmAttachInput): FlmAttach remove(oid: String!): FlmAttach`
- 구현 [FlmAttach](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmAttach.java) · [FlmAttachRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmAttachRepository.java) · [FlmAttachService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmAttachService.java) · [FlmAttachEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmAttachEventListener.java) · [DefaultFlmAttachService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmAttachService.java) · [FlmAttachMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmAttachMutationGqlController.java) · [FlmAttachQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmAttachQueryGqlController.java) · [FlmAttachJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmAttachJPAdapterRepository.java) · [FlmAttachJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmAttachJPARepository.java) · [FlmCrudConfiguration](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/FlmCrudConfiguration.java)
- ★ add, edit, remove, saveItem, activeItems, confirm, removeItem, getItem

## FlmFile

- 저장 [now_flm_file](db-flm.md#now_flm_file)
- [Query.flmFile](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.file.graphqls) `get(oid: String!): FlmFile list(searchParam: SearchParam): [FlmFile] listWithPage(searchParam: SearchParam): FlmFileResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.flmFile](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.file.graphqls) `add(input: FlmFileInput): FlmFile edit(input: FlmFileInput): FlmFile remove(oid: String!): FlmFile changeFolder(type: String!, folderOid: String!, fileIdList:[String]): [String]`
- 구현 [FlmFile](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFile.java) · [FlmFileRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmFileRepository.java) · [FlmFileService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmFileService.java) · [FlmFileEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmFileEventListener.java) · [DefaultFlmFileService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileService.java) · [FlmFileMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileMutationGqlController.java) · [FlmFileQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileQueryGqlController.java) · [FlmFileGqlService](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/FlmFileGqlService.java) · [DefaultFlmFileGqlService](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/impl/DefaultFlmFileGqlService.java) · [FlmFileJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileJPAdapterRepository.java) · [FlmFileJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmFileJPARepository.java)
- ★ add, edit, remove, saveFile, revision, changeFolder
- 이름이 겹치는 검사 [DefaultFlmFileInterServiceTest](../../components/file/application/src/test/java/com/nowone/flm/service/impl/DefaultFlmFileInterServiceTest.java)

## FlmFileAsset

- 저장 [now_flm_file_asset](db-flm.md#now_flm_file_asset)
- [Query.flmFileAsset](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.fileasset.graphqls) `get(oid: String!): FlmFileAsset list(searchParam: SearchParam): [FlmFileAsset] listWithPage(searchParam: SearchParam): FlmFileAssetResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.flmFileAsset](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.fileasset.graphqls) `add(input: FlmFileAssetInput): FlmFileAsset edit(input: FlmFileAssetInput): FlmFileAsset remove(oid: String!): FlmFileAsset`
- 구현 [FlmFileAsset](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFileAsset.java) · [FlmFileAssetRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmFileAssetRepository.java) · [FlmFileAssetService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmFileAssetService.java) · [FlmFileAssetEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmFileAssetEventListener.java) · [DefaultFlmFileAssetService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileAssetService.java) · [FlmFileAssetMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileAssetMutationGqlController.java) · [FlmFileAssetQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileAssetQueryGqlController.java) · [FlmFileAssetJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileAssetJPAdapterRepository.java) · [FlmFileAssetJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmFileAssetJPARepository.java) · [FlmCrudConfiguration](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/FlmCrudConfiguration.java)
- ★ add, edit, remove

## FlmFileFolder

- 저장 [now_flm_file_folder](db-flm.md#now_flm_file_folder)
- [Query.flmFileFolder](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.filefolder.graphqls) `get(oid: String!): FlmFileFolder list(searchParam: SearchParam): [FlmFileFolder] listWithPage(searchParam: SearchParam): FlmFileFolderResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.flmFileFolder](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.filefolder.graphqls) `add(input: FlmFileFolderInput): FlmFileFolder edit(input: FlmFileFolderInput): FlmFileFolder remove(oid: String!): FlmFileFolder changeParentOrder(oid: String!, parentOid:String!, preOid:String): FlmFileFolder changeUseYn(oid: String!, useYn:String!): FlmFileFolder`
- 구현 [FlmFileFolder](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFileFolder.java) · [FlmFileFolderRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmFileFolderRepository.java) · [FlmFileFolderService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmFileFolderService.java) · [FlmFileFolderEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmFileFolderEventListener.java) · [DefaultFlmFileFolderService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileFolderService.java) · [FlmFileFolderMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileFolderMutationGqlController.java) · [FlmFileFolderQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileFolderQueryGqlController.java) · [FlmFileFolderGqlService](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/FlmFileFolderGqlService.java) · [DefaultFlmFileFolderGqlService](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/impl/DefaultFlmFileFolderGqlService.java) · [FlmFileFolderJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileFolderJPAdapterRepository.java) · [FlmFileFolderJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmFileFolderJPARepository.java)
- ★ add, edit, remove, changeParentOrder, changeUseYn

## FlmFileItem

- 저장 [now_flm_file_item](db-flm.md#now_flm_file_item)
- [Query.flmFileItem](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.fileitem.graphqls) `get(oid: String!): FlmFileItem list(searchParam: SearchParam): [FlmFileItem] listWithPage(searchParam: SearchParam): FlmFileItemResult count(searchParam: SearchParam): Long countAll: Long`
- [Mutation.flmFileItem](../../components/file/graphql/src/main/resources/graphqlall/flm/flm.fileitem.graphqls) `add(input: FlmFileItemInput): FlmFileItem edit(input: FlmFileItemInput): FlmFileItem remove(oid: String!): FlmFileItem`
- 구현 [FlmFileItem](../../components/file/api/src/main/java/com/nowone/flm/cmm/dto/FlmFileItem.java) · [FlmFileItemRepository](../../components/file/api/src/main/java/com/nowone/flm/persistence/FlmFileItemRepository.java) · [FlmFileItemService](../../components/file/api/src/main/java/com/nowone/flm/service/FlmFileItemService.java) · [FlmFileItemEventListener](../../components/file/application/src/main/java/com/nowone/flm/service/event/FlmFileItemEventListener.java) · [DefaultFlmFileItemService](../../components/file/application/src/main/java/com/nowone/flm/service/impl/DefaultFlmFileItemService.java) · [FlmFileItemMutationGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileItemMutationGqlController.java) · [FlmFileItemQueryGqlController](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/controller/FlmFileItemQueryGqlController.java) · [FlmFileItemJPAdapterRepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/FlmFileItemJPAdapterRepository.java) · [FlmFileItemJPARepository](../../components/file/persistence-jpa/src/main/java/com/nowone/flm/persistence/jpa/repository/FlmFileItemJPARepository.java) · [FlmCrudConfiguration](../../components/file/graphql/src/main/java/com/nowone/flm/graphql/service/FlmCrudConfiguration.java)
- ★ add, edit, remove
