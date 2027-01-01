---
type: Reference
title: 관리자 화면
description: 관리자 화면 식별자와 화면 선언 및 A2UI 메시지 진입점.
tags:
  - admin
  - a2ui
---

# 관리자 화면

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

[화면 선언](../../ui/runtime/src/data/screens.json) · [A2UI 메시지](../../ui/runtime/src/data/surfaces.json)

## tree

- admin/adminTreeTest · 트리 · explore
- 작업 listWithPageHrGroup · 위젯 ExampleTree_HrGroup

## select-company

- admin/adminSelectCompany · 회사 선택 · select-company
- 작업 listWithPageCorpCompany · 위젯 List_CorpCompany

## test1

- admin/test1 · 관리자 메뉴 · explore
- 작업 listWithPageAmResource · 위젯 Navigation_AmResource

## index

- admin/adminIndex · 파일 업로드 · explore
- 작업 listWithPageFlmAttach · 위젯 Dashboard_FlmAttach

## corp-company

- admin/adminCorpCompany · 회사 · corp-company
- 작업 listWithPageCorpGroup · 위젯 SimpleTree_CorpGroup, Grid_CorpCompany, SelectGrid_CorpCompany, SelectTree_CorpGroup

## corp-company-view

- admin/adminCorpCompanyView · 회사 정보 · corp-company-view
- 작업 getCorpCompany · 위젯 View_CorpCompany

## corp-group

- admin/adminCorpGroup · 회사 그룹 · group-tree
- 작업 listWithPageCorpGroup · 위젯 Tree_CorpGroup

## corp-schema

- admin/adminCorpSchema · 회사 스키마 · corp-schema
- 작업 listWithPageCorpSchema · 위젯 Grid_CorpSchema, SelectGrid_CorpCompany

## share-config

- admin/adminShareConfig · 환경 설정 · share-config
- 작업 listWithPageShareGroup · 위젯 SimpleTree_ShareGroup, Grid_ShareConfig

## share-serverkey

- admin/adminShareServerKey · 서버 키 · share-serverkey
- 작업 listWithPageShareServerKey · 위젯 Grid_ShareServerKey

## share-code

- admin/adminShareCode · 공통 코드 · share-code
- 작업 listWithPageShareCode · 위젯 Grid_ShareCode

## share-ipfilter

- admin/adminShareIpFilter · IP 필터 · standard
- 작업 listWithPageShareIpFilter · 위젯 Grid_ShareIpFilter

## share-authcode

- admin/adminShareAuthCode · 인증 코드 · standard
- 작업 listWithPageShareAuthCode · 위젯 Grid_ShareAuthCode

## share-group

- admin/adminShareGroup · 공통 그룹 · group-tree
- 작업 listWithPageShareGroup · 위젯 Tree_ShareGroup

## share-history

- admin/adminShareHistory · 변경 이력 · share-history
- 작업 listWithPageShareHistory · 위젯 Grid_ShareHistory

## share-solidcache

- admin/adminShareSolidCache · 고정 캐시 · standard
- 작업 listWithPageShareSolidCache · 위젯 Grid_ShareSolidCache

## share-dbcache

- admin/adminShareDbCache · DB 캐시 · standard
- 작업 listWithPageShareDbCache · 위젯 Grid_ShareDbCache

## ct-client

- admin/adminCtClient · 클라이언트 · standard
- 작업 listWithPageCtClient · 위젯 Grid_CtClient

## hr-user

- admin/adminHrUser · 사용자 · hr-user
- 작업 listWithPageHrUser · 위젯 Grid_HrUser, InputGrid_ShareIpFilter, SelectGrid_ShareCode, InputGrid_HrUserMeta

## hr-dept

- admin/adminHrDept · 부서 · hr-dept
- 작업 listWithPageHrGroup · 위젯 Tree_HrGroup, InputGrid_HrGroupMeta

## hr-dept-user

- admin/adminHrDeptUser · 부서 사용자 · membership
- 작업 listWithPageHrGroup · 위젯 SimpleTree_HrGroup, Grid_HrGroupUser, SelectGrid_HrUser, ViewModal_HrUser

## hr-vugroup

- admin/adminHrVugroup · 가상 그룹 · group-tree
- 작업 listWithPageHrGroup · 위젯 Tree_HrGroup

## hr-vugroup-user

- admin/adminHrVugroupUser · 가상 그룹 사용자 · membership
- 작업 listWithPageHrGroup · 위젯 SimpleTree_HrGroup, Grid_HrGroupUser, SelectGrid_HrUser, ViewModal_HrUser

## hr-group

- admin/adminHrGroup · 그룹 · group-tree
- 작업 listWithPageHrGroup · 위젯 Tree_HrGroup, InputGrid_HrGroupMeta

## hr-group-user

- admin/adminHrGroupUser · 그룹 사용자 · membership
- 작업 listWithPageHrGroup · 위젯 SimpleTree_HrGroup, Grid_HrGroupUser, SelectGrid_HrUser, SelectGrid_ShareCode, ViewModal_HrUser

## am-role

- admin/adminAmRole · 역할 · am-role
- 작업 listWithPageShareGroup · 위젯 SimpleTree_ShareGroup, Grid_AmRole

## am-role-subject

- admin/adminAmRoleSubject · 역할 대상 · am-role-subject
- 작업 listWithPageShareGroup · 위젯 SimpleTree_ShareGroup, List_AmRole, Grid_AmRoleSubject, SelectGrid_HrUser, SelectTree_HrGroup

## am-role-perm

- admin/adminAmRolePerm · 역할 권한 · am-role-perm
- 작업 listWithPageShareGroup · 위젯 SimpleTree_ShareGroup, List_AmRole, Grid_AmRolePerm, SelectGrid_AmPerm

## am-perm

- admin/adminAmPerm · 권한 · standard
- 작업 listWithPageAmPerm · 위젯 Grid_AmPerm

## am-perm-subject

- admin/adminAmPermSubject · 권한 대상 · am-perm-subject
- 작업 listWithPageShareGroup · 위젯 SimpleTree_ShareGroup, List_AmPerm, Grid_AmPermSubject, SelectGrid_HrUser, SelectTree_HrGroup, InputGrid_AmPermSubjectCond

## am-resource

- admin/adminAmResource · 리소스 · am-resource
- 작업 listWithPageAmResource · 위젯 Grid_AmResource

## am-menu

- admin/adminAmMenu · 메뉴 · am-menu
- 작업 listWithPageAmResource · 위젯 Tree_AmResource

## am-menu-perm

- admin/adminAmMenuPerm · 메뉴 권한 · am-menu-perm
- 작업 listWithPageAmResource · 위젯 SimpleTree_AmResource, Grid_AmPermHashList, SelectGrid_AmPerm

## am-resource-perm

- admin/adminAmResourcePerm · 리소스 권한 · am-resource-perm
- 작업 listWithPageAmResource · 위젯 List_AmResource, Grid_AmPermHashList, SelectGrid_AmPerm

## am-entity-hash

- admin/adminAmEntityHash · 엔티티 해시 · standard
- 작업 listWithPageAmEntityHash · 위젯 Grid_AmEntityHash

## login-user-info

- admin/adminLoginUserInfo · 로그인 사용자 · login-user-info
- 작업 listWithPageLoginUserInfo · 위젯 Grid_LoginUserInfo, InputGrid_ShareIpFilter, SelectGrid_HrUser

## login-alk

- admin/adminLoginAlk · 자동 로그인 키 · standard
- 작업 listWithPageLoginAlk · 위젯 Grid_LoginAlk

## login-history

- admin/adminLoginHistory · 로그인 이력 · standard
- 작업 listWithPageLoginHistory · 위젯 Grid_LoginHistory

## login-inuser

- admin/adminLoginInUser · 접속 사용자 · standard
- 작업 listWithPageLoginInUser · 위젯 Grid_LoginInUser

## login-config

- admin/adminLoginConfig · 로그인 설정 · standard
- 작업 listWithPageLoginConfig · 위젯 Grid_LoginConfig

## flm-attach

- admin/adminFlmAttach · 첨부 파일 · flm-attach
- 작업 listWithPageFlmAttach · 위젯 Grid_FlmAttach, GridModal_FlmFileItem, Upload_FlmAttach

## flm-file-folder

- admin/adminFlmFileFolder · 파일 폴더 · flm-file-folder
- 작업 listWithPageFlmFileFolder · 위젯 Tree_FlmFileFolder

## flm-file-manager

- admin/adminFlmFileManager · 파일 관리 · flm-file-manager
- 작업 listWithPageFlmFileFolder · 위젯 Folder_FlmFileFolder, Grid_FlmFile, SelectTree_FlmFileFolder, Upload_FlmFile

## cms-content

- admin/adminCmsContent · 글 · cms-content
- 작업 listCmsPosts · 위젯 Grid_CmsContent, GridModal_CmsContentRevision, GridModal_CmsContentReview, GridModal_CmsContentPubEvent

## cms-board

- admin/adminCmsBoard · 게시판 · cms-board
- 작업 listWithPageCmsBoard · 위젯 Tree_CmsBoard

## cms-content-board

- admin/adminCmsContentBoard · 게시판 글 · cms-content-board
- 작업 listWithPageCmsBoard · 위젯 SimpleTree_CmsBoard, Grid_CmsContentBoard

## cms-content-media-ref

- admin/adminCmsContentMediaRef · 콘텐츠 미디어 · standard
- 작업 listWithPageCmsContentMediaRef · 위젯 Grid_CmsContentMediaRef

## cms-content-pub-event

- admin/adminCmsContentPubEvent · 발행 이벤트 · standard
- 작업 listWithPageCmsContentPubEvent · 위젯 Grid_CmsContentPubEvent

## cms-content-review

- admin/adminCmsContentReview · 콘텐츠 검토 · standard
- 작업 listWithPageCmsContentReview · 위젯 Grid_CmsContentReview

## cms-content-revision

- admin/adminCmsContentRevision · 콘텐츠 버전 · standard
- 작업 listWithPageCmsContentRevision · 위젯 Grid_CmsContentRevision

## cms-preview-token

- admin/adminCmsPreviewToken · 미리보기 토큰 · standard
- 작업 listWithPageCmsPreviewToken · 위젯 Grid_CmsPreviewToken

## cms-content-taxon

- admin/adminCmsContentTaxon · 콘텐츠 분류 · cms-content-taxon
- 작업 listWithPageCmsTaxon · 위젯 SimpleTree_CmsTaxon, Grid_CmsContent, GridModal_CmsContentRevision, GridModal_CmsContentReview, GridModal_CmsContentTaxon, Connect_CmsContentTaxon

## cms-route

- admin/adminCmsRoute · 콘텐츠 경로 · standard
- 작업 listWithPageCmsRoute · 위젯 Grid_CmsRoute

## cms-taxon

- admin/adminCmsTaxon · 분류 · standard
- 작업 listWithPageCmsTaxon · 위젯 Tree_CmsTaxon

## cms-webhook

- admin/adminCmsWebhook · 웹훅 · standard
- 작업 listWithPageCmsWebhook · 위젯 Grid_CmsWebhook

## cms-webhook-event

- admin/adminCmsWebhookEvent · 웹훅 이벤트 · standard
- 작업 listWithPageCmsWebhookEvent · 위젯 Grid_CmsWebhookEvent

## approval-inbox

- admin/adminApprovalInbox · 결재함 · approval-inbox
- 작업 approvalInbox · 위젯 Grid_ApprovalInbox

## approval-settings

- admin/adminApprovalSettings · 결재 설정 · approval-settings
- 작업 approvalSettings · 위젯 Grid_ApprovalSettings
