---
type: Reference
title: HTTP 진입점
description: Spring MVC 컨트롤러와 메서드에 선언된 HTTP 경로 목록.
tags:
  - http
  - spring-mvc
---

# HTTP 진입점

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

클래스와 메서드에 나타나는 Spring MVC 매핑을 선언 순서대로 모았다. 상위 클래스, 설정값, 보안 필터와 동적으로 연결되는 경로는 실제 요청으로 확인한다.

## ChatAssistant

[ChatAssistant.java](../../adapters/integration/chat-web/src/main/java/com/nowone/web/chat/ChatAssistant.java)
- `RequestMapping "/api/assist"`
- `PostMapping `

## ChatController

[ChatController.java](../../adapters/integration/chat-web/src/main/java/com/nowone/web/chat/ChatController.java)
- `RequestMapping "/api"`
- `GetMapping "/home"`
- `GetMapping "/employees"`
- `PostMapping "/read"`
- `PostMapping "/company"`
- `PostMapping "/groups"`
- `PostMapping "/invite"`
- `PostMapping "/leave"`
- `PostMapping "/open"`
- `PostMapping "/interactions"`
- `PostMapping "/reaction"`
- `PostMapping "/forward"`
- `PostMapping "/send"`
- `GetMapping "/search"`
- `GetMapping "/history"`
- `PostMapping "/respond"`
- `GetMapping "/changes"`
- `PostMapping "/revise"`
- `GetMapping "/revisions"`
- `PostMapping "/alerts"`
- `GetMapping "/mentions"`
- `PostMapping "/retention"`
- `PostMapping "/work"`
- `GetMapping "/work"`
- `PostMapping "/work/finish"`

## ChatFiles

[ChatFiles.java](../../adapters/integration/chat-web/src/main/java/com/nowone/web/chat/ChatFiles.java)
- `RequestMapping "/api/attachment"`
- `PostMapping consumes = "application/octet-stream"`
- `GetMapping `

## ChatPush

[ChatPush.java](../../adapters/integration/chat-web/src/main/java/com/nowone/web/chat/ChatPush.java)
- `RequestMapping "/api/push"`
- `GetMapping `
- `PostMapping `
- `PostMapping "/open"`

## AbstractAdminHttpActionController

[AbstractAdminHttpActionController.java](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/controller/abst/AbstractAdminHttpActionController.java)
- `GetMapping value = "${url.admin.login:/mng/login}"`
- `RequestMapping value = "${url.admin.change.password:/adm/change/pw}", method = {RequestMethod.GET, RequestMethod.POST}`

## AbstractAdminTemplateController

[AbstractAdminTemplateController.java](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/controller/abst/AbstractAdminTemplateController.java)
- `GetMapping value = "${url.admin.tpl.url:/adm/**}"`
- `PostMapping value = "${url.admin.tpl.url:/adm/**}"`

## AbstractPageTemplateController

[AbstractPageTemplateController.java](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/controller/abst/AbstractPageTemplateController.java)
- `GetMapping value = "${url.page.tpl.url:/page/**}"`
- `PostMapping value = "${url.page.tpl.url:/page/**}"`

## DefaultHtmlActionController

[DefaultHtmlActionController.java](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/mvc/controller/DefaultHtmlActionController.java)
- `RequestMapping value = "/cm/{*cmd}", method = {RequestMethod.GET, RequestMethod.POST}`
- `RequestMapping value = "/hi/{*cmd}", method = {RequestMethod.GET, RequestMethod.POST}`

## DefaultRestActionController

[DefaultRestActionController.java](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/mvc/controller/DefaultRestActionController.java)
- `RequestMapping value = "/api/hi/{*cmd}", method = {RequestMethod.GET, RequestMethod.POST}`

## DefaultSnsHtmlActionController

[DefaultSnsHtmlActionController.java](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/mvc/controller/DefaultSnsHtmlActionController.java)
- `RequestMapping value = "/cm/sns/auth/{site}", method = {RequestMethod.GET, RequestMethod.POST}`
- `RequestMapping value = "/cm/sns/result/{site}", method = {RequestMethod.GET, RequestMethod.POST}`

## NoticeInboxController

[NoticeInboxController.java](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/notice/NoticeInboxController.java)
- `RequestMapping "/adm/api/notices"`
- `GetMapping `
- `GetMapping "/pending"`
- `PutMapping "/read"`
- `PutMapping "/confirm"`
- `GetMapping "/preferences"`
- `PutMapping "/preferences"`
- `GetMapping value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE`

## FileShares

[FileShares.java](../../adapters/integration/web-common-impl/src/main/java/com/nowone/web/service/impl/FileShares.java)
- `PostMapping "/api/files/shares/{fileId}"`
- `DeleteMapping "/api/files/shares/{token}"`
- `GetMapping "/api/files/shares/{token}"`

## DefaultFileDownloadController

[DefaultFileDownloadController.java](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileDownloadController.java)
- `GetMapping "/api/files/download/{fileId}"`
- `GetMapping "/api/files/download/{fileId}/{selector}/{value}"`
- `GetMapping "/api/files/preview/{fileId}"`
- `GetMapping "/api/files/thumb/{fileId}"`
- `GetMapping "/api/files/view/{fileId}"`
- `GetMapping "/api/files/stream/{fileId}"`
- `GetMapping "/api/attach/view/{fileId}"`
- `GetMapping "/api/attach/download/{fileId}"`
- `GetMapping "/api/attach/list/{fileOid}"`
- `GetMapping "/api/attach/share/{fileId}"`
- `GetMapping "/api/attach/thumb/{fileId}"`
- `GetMapping "/api/attach/convert/{fileId}"`

## DefaultFileUploadController

[DefaultFileUploadController.java](../../adapters/storage/src/main/java/com/nowone/web/mvc/upload/controller/DefaultFileUploadController.java)
- `DeleteMapping value = {"/api/upload/remove/{itemOid}", "/api/upload/{itemOid}"}, produces = MediaType.APPLICATION_JSON_VALUE`
- `PostMapping value = "/api/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE`
- `PostMapping value = "/api/attach", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE`

## CmsNavigationController

[CmsNavigationController.java](../../components/content/starter/src/main/java/com/nowone/cms/site/CmsNavigationController.java)
- `RequestMapping "/adm/api/cms/navigation"`
- `PostMapping "/address"`
- `GetMapping `
- `PostMapping "/preview"`
- `PostMapping "/apply"`

## CmsPreviewController

[CmsPreviewController.java](../../components/content/starter/src/main/java/com/nowone/cms/site/CmsPreviewController.java)
- `RequestMapping "/adm/api/cms/preview"`
- `PostMapping "/published"`
- `PostMapping "/issue"`
- `PostMapping "/render"`
- `GetMapping "/file/{handle}/{id}"`

## CmsSiteController

[CmsSiteController.java](../../components/content/starter/src/main/java/com/nowone/cms/site/CmsSiteController.java)
- `GetMapping {"/site", "/site/", "/site/{section}", "/site/{section}/{*path}"}`

## HrAliasApprovalController

[HrAliasApprovalController.java](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrAliasApprovalController.java)
- `RequestMapping "/adm/api/hr/profile/alias-approvals"`
- `PostMapping `
- `GetMapping "/{oid}"`
- `PostMapping "/{oid}/decision"`

## HrFieldController

[HrFieldController.java](../../components/organization/approval/src/main/java/com/nowone/hr/approval/HrFieldController.java)
- `PostMapping "/adm/api/hr/field-approvals"`

## AccountController

[AccountController.java](../../platform/security/access/src/main/java/com/nowone/solutions/access/AccountController.java)
- `GetMapping "/api/me"`
- `GetMapping "/api/manage/status"`

## AbstractCmErrorController

[AbstractCmErrorController.java](../../platform/web/mvc/src/main/java/com/nowone/web/cm/controller/abst/AbstractCmErrorController.java)
- `RequestMapping value = "${url.error.redirect:/error/state}", method = {RequestMethod.POST, RequestMethod.GET}`
- `RequestMapping value = "${url.error.user.lock:/error/userlock}", method = {RequestMethod.POST, RequestMethod.GET}`
- `RequestMapping value = "${url.error:/error}", method = {RequestMethod.POST, RequestMethod.GET}`
- `RequestMapping value = "${url.error.access.denied:/error/denied}", method = {RequestMethod.POST, RequestMethod.GET}`

## AdminAccessPreviewController

[AdminAccessPreviewController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminAccessPreviewController.java)
- `PostMapping "/adm/api/access/preview"`

## AdminIndexController

[AdminIndexController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminIndexController.java)
- `GetMapping value = "${url.admin.index:/}"`

## AdminMessageController

[AdminMessageController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminMessageController.java)
- `GetMapping "/adm/api/messages/{language:ko|en}"`
- `PutMapping "/adm/api/messages/{language:ko|en}"`

## AdminProfileController

[AdminProfileController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminProfileController.java)
- `RequestMapping "/adm/api/profile"`
- `GetMapping `
- `PutMapping `
- `PostMapping "/contact/start"`
- `PostMapping "/contact/cancel"`
- `PostMapping "/contact/confirm"`

## AdminScheduleController

[AdminScheduleController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminScheduleController.java)
- `GetMapping "/adm/api/scheduler/jobs"`
- `PutMapping "/adm/api/scheduler/jobs/{name}"`

## AdminSessionController

[AdminSessionController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminSessionController.java)
- `GetMapping "/adm/api/session"`

## AdminStateController

[AdminStateController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminStateController.java)
- `PostMapping "/adm/api/state"`
- `PostMapping "/adm/api/state/consume"`

## ApprovalInboxController

[ApprovalInboxController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/ApprovalInboxController.java)
- `RequestMapping "/adm/api/approval"`
- `PostMapping "/list"`
- `PostMapping "/detail"`
- `PostMapping "/command"`

## ApprovalSettingsController

[ApprovalSettingsController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/ApprovalSettingsController.java)
- `RequestMapping "/adm/api/approval/settings"`
- `PostMapping "/list"`
- `PostMapping "/save"`

## CmApiTestController

[CmApiTestController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/CmApiTestController.java)
- `RequestMapping "/api/tree"`
- `GetMapping "/root"`
- `GetMapping "/children"`

## EditorFileController

[EditorFileController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/EditorFileController.java)
- `GetMapping "/adm/api/cms/media"`
- `GetMapping "/adm/api/cms/media/{id}"`
- `GetMapping "/adm/api/cms/media/{id}/thumb"`

## FileHttpBrowseController

[FileHttpBrowseController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/FileHttpBrowseController.java)
- `GetMapping "/api/files/folders"`
- `GetMapping "/api/files/list"`
- `GetMapping "/api/files/meta/{fileId}"`

## StaffFileController

[StaffFileController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/StaffFileController.java)
- `RequestMapping "/staff/boards"`
- `PostMapping value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE`
- `GetMapping "/file"`

## TreeTestApiControlller

[TreeTestApiControlller.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/TreeTestApiControlller.java)
- `PostMapping value = "${url.tree.test:/api/tree/test}"`

## A2uiDraftController

[A2uiDraftController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java)
- `PostMapping "/adm/api/drafts/{action:list|save|restore}"`

## A2uiPageController

[A2uiPageController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageController.java)
- `PostMapping "/adm/api/a2ui/commands"`
- `GetMapping "/adm/api/a2ui/catalog"`
- `GetMapping "/adm/api/a2ui/manage"`
- `GetMapping "/adm/api/a2ui/pages/{slug}/published"`
- `GetMapping "/adm/api/a2ui/pages"`
- `GetMapping "/adm/api/a2ui/pages/{slug}/history"`
- `GetMapping "/adm/api/a2ui/pages/{slug}/history/{revision}"`
- `PostMapping "/adm/api/a2ui/pages/{slug}/restore/{revision}"`
- `PostMapping value = "/adm/api/a2ui/validate", consumes = MediaType.APPLICATION_JSON_VALUE`
- `PostMapping "/adm/api/a2ui/pages/{slug}/unpublish"`
- `PostMapping "/adm/api/a2ui/pages/{slug}/copy/{target}"`
- `PostMapping value = "/adm/api/a2ui/pages/{slug}", consumes = MediaType.APPLICATION_JSON_VALUE`
- `GetMapping {"/adm", "/adm/", "/adm/{route}", "/adm/a2ui/{slug}"}`
- `PostMapping {"/adm", "/adm/", "/adm/{route}", "/adm/a2ui/{slug}"}`
- `PostMapping value = "/adm/api/a2ui/pageinfo", produces = MediaType.APPLICATION_JSON_VALUE`

## FavoritesController

[FavoritesController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/FavoritesController.java)
- `PostMapping "/adm/api/a2ui/favorites"`

## StaffBoardController

[StaffBoardController.java](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/StaffBoardController.java)
- `RequestMapping "/staff/boards"`
- `GetMapping `
- `GetMapping "/app.js"`
- `GetMapping "/app.css"`
- `GetMapping "/csrf"`
- `GetMapping "/menu"`
- `GetMapping "/list"`
- `GetMapping "/post"`
- `PostMapping "/save"`
- `PostMapping "/remove"`
- `GetMapping "/comments"`
- `PostMapping "/comment"`
- `PostMapping "/remove-comment"`

## NoticeApproval

[NoticeApproval.java](../../solutions/chat-host/src/main/java/com/nowone/solutions/desk/notice/NoticeApproval.java)
- `RequestMapping "/api/approval"`
- `PostMapping `
- `GetMapping `
- `PostMapping "/decision"`

## SpaceController

[SpaceController.java](../../solutions/sample/src/main/java/com/nowone/solutions/content/SpaceController.java)
- `PostMapping "/api/manage/spaces"`
- `GetMapping "/api/spaces/{oid}"`
