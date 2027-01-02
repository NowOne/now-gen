---
type: Reference
title: 프런트엔드 구현과 테스트
description: UI 런타임과 카탈로그의 프런트엔드 구현 및 테스트 파일 경로.
tags:
  - frontend
  - testing
---

# 프런트엔드 구현과 테스트

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

ui/runtime과 ui/catalog 아래 경로로 찾는다. 등록 화면과 실제 URL은 [화면표](ui.md)를 사용한다.

## ui/catalog

[a2ui-admin.catalog.json](../../ui/catalog/a2ui-admin.catalog.json) · [a2ui-admin.express.catalog.json](../../ui/catalog/a2ui-admin.express.catalog.json)

## ui/runtime

[package.json](../../ui/runtime/package.json) · [tsconfig.json](../../ui/runtime/tsconfig.json) · [vite.config.ts](../../ui/runtime/vite.config.ts)

## ui/runtime/chat

[AlertsMenu.tsx](../../ui/runtime/chat/AlertsMenu.tsx) · [Approval.tsx](../../ui/runtime/chat/Approval.tsx) · [Assistant.tsx](../../ui/runtime/chat/Assistant.tsx) · [Attachment.tsx](../../ui/runtime/chat/Attachment.tsx) · [Card.tsx](../../ui/runtime/chat/Card.tsx) · [Composer.tsx](../../ui/runtime/chat/Composer.tsx) · [ConversationHeader.tsx](../../ui/runtime/chat/ConversationHeader.tsx) · [ConversationList.tsx](../../ui/runtime/chat/ConversationList.tsx) · [Employees.tsx](../../ui/runtime/chat/Employees.tsx) · [Interactions.tsx](../../ui/runtime/chat/Interactions.tsx) · [MessageRow.tsx](../../ui/runtime/chat/MessageRow.tsx) · [Push.tsx](../../ui/runtime/chat/Push.tsx) · [Retention.tsx](../../ui/runtime/chat/Retention.tsx) · [Search.tsx](../../ui/runtime/chat/Search.tsx) · [Timeline.tsx](../../ui/runtime/chat/Timeline.tsx) · [WorkCard.tsx](../../ui/runtime/chat/WorkCard.tsx) · [api.ts](../../ui/runtime/chat/api.ts) · [chat.css](../../ui/runtime/chat/chat.css) · [drafts.ts](../../ui/runtime/chat/drafts.ts) · [main.tsx](../../ui/runtime/chat/main.tsx) · [props.ts](../../ui/runtime/chat/props.ts) · [session.ts](../../ui/runtime/chat/session.ts) · [stream.ts](../../ui/runtime/chat/stream.ts) · [tsconfig.json](../../ui/runtime/chat/tsconfig.json) · [vite.config.ts](../../ui/runtime/chat/vite.config.ts)

## ui/runtime/chat/public

[chat-push.js](../../ui/runtime/chat/public/chat-push.js)

## ui/runtime/src

[EditableGrid.tsx](../../ui/runtime/src/EditableGrid.tsx) · [Grid.tsx](../../ui/runtime/src/Grid.tsx) · [Pagination.tsx](../../ui/runtime/src/Pagination.tsx) · [Panel.tsx](../../ui/runtime/src/Panel.tsx) · [auth.ts](../../ui/runtime/src/auth.ts) · [checklist.json](../../ui/runtime/src/checklist.json) · [contracts.ts](../../ui/runtime/src/contracts.ts) · [main.tsx](../../ui/runtime/src/main.tsx) · [pages.ts](../../ui/runtime/src/pages.ts) · [schema.ts](../../ui/runtime/src/schema.ts) · [ui.tsx](../../ui/runtime/src/ui.tsx)

## ui/runtime/src/data

[fields.json](../../ui/runtime/src/data/fields.json) · [operations.json](../../ui/runtime/src/data/operations.json) · [screens.json](../../ui/runtime/src/data/screens.json) · [sources.json](../../ui/runtime/src/data/sources.json) · [surfaces.json](../../ui/runtime/src/data/surfaces.json) · [templates.json](../../ui/runtime/src/data/templates.json)

## ui/runtime/src/domain

[Actions.tsx](../../ui/runtime/src/domain/Actions.tsx) · [ApprovalInbox.tsx](../../ui/runtime/src/domain/ApprovalInbox.tsx) · [ApprovalSettings.tsx](../../ui/runtime/src/domain/ApprovalSettings.tsx) · [Attachment.tsx](../../ui/runtime/src/domain/Attachment.tsx) · [BoardAccess.tsx](../../ui/runtime/src/domain/BoardAccess.tsx) · [BodyEditor.tsx](../../ui/runtime/src/domain/BodyEditor.tsx) · [Dashboard.tsx](../../ui/runtime/src/domain/Dashboard.tsx) · [DraftBar.tsx](../../ui/runtime/src/domain/DraftBar.tsx) · [Editor.tsx](../../ui/runtime/src/domain/Editor.tsx) · [EditorMedia.tsx](../../ui/runtime/src/domain/EditorMedia.tsx) · [Favorites.tsx](../../ui/runtime/src/domain/Favorites.tsx) · [MessageForm.tsx](../../ui/runtime/src/domain/MessageForm.tsx) · [NoticeInbox.tsx](../../ui/runtime/src/domain/NoticeInbox.tsx) · [NoticePreferences.tsx](../../ui/runtime/src/domain/NoticePreferences.tsx) · [Picker.tsx](../../ui/runtime/src/domain/Picker.tsx) · [Posts.tsx](../../ui/runtime/src/domain/Posts.tsx) · [PreferenceDialog.tsx](../../ui/runtime/src/domain/PreferenceDialog.tsx) · [Preview.tsx](../../ui/runtime/src/domain/Preview.tsx) · [ProfileForm.tsx](../../ui/runtime/src/domain/ProfileForm.tsx) · [Publication.tsx](../../ui/runtime/src/domain/Publication.tsx) · [Saved.tsx](../../ui/runtime/src/domain/Saved.tsx) · [ShortcutHelp.tsx](../../ui/runtime/src/domain/ShortcutHelp.tsx) · [SiteMenu.tsx](../../ui/runtime/src/domain/SiteMenu.tsx) · [ValidationPreview.tsx](../../ui/runtime/src/domain/ValidationPreview.tsx) · [VersionHistory.tsx](../../ui/runtime/src/domain/VersionHistory.tsx) · [ViewSettings.tsx](../../ui/runtime/src/domain/ViewSettings.tsx) · [Writing.tsx](../../ui/runtime/src/domain/Writing.tsx) · [cache.ts](../../ui/runtime/src/domain/cache.ts) · [catalog.ts](../../ui/runtime/src/domain/catalog.ts) · [composite.ts](../../ui/runtime/src/domain/composite.ts) · [conditions.ts](../../ui/runtime/src/domain/conditions.ts) · [dashboards.ts](../../ui/runtime/src/domain/dashboards.ts) · [editHistory.ts](../../ui/runtime/src/domain/editHistory.ts) · [eligibility.ts](../../ui/runtime/src/domain/eligibility.ts) · [formatters.ts](../../ui/runtime/src/domain/formatters.ts) · [grid.ts](../../ui/runtime/src/domain/grid.ts) · [input.ts](../../ui/runtime/src/domain/input.ts) · [lifecycle.ts](../../ui/runtime/src/domain/lifecycle.ts) · [palette.ts](../../ui/runtime/src/domain/palette.ts) · [policy.ts](../../ui/runtime/src/domain/policy.ts) · [preferences.ts](../../ui/runtime/src/domain/preferences.ts) · [recovery.ts](../../ui/runtime/src/domain/recovery.ts) · [relations.ts](../../ui/runtime/src/domain/relations.ts) · [settings.ts](../../ui/runtime/src/domain/settings.ts) · [shortcuts.ts](../../ui/runtime/src/domain/shortcuts.ts) · [steps.ts](../../ui/runtime/src/domain/steps.ts) · [studio.ts](../../ui/runtime/src/domain/studio.ts) · [studioCompiler.ts](../../ui/runtime/src/domain/studioCompiler.ts) · [useWidget.ts](../../ui/runtime/src/domain/useWidget.ts) · [views.ts](../../ui/runtime/src/domain/views.ts) · [widgetCatalog.ts](../../ui/runtime/src/domain/widgetCatalog.ts) · [widgetData.ts](../../ui/runtime/src/domain/widgetData.ts) · [widgetFailure.ts](../../ui/runtime/src/domain/widgetFailure.ts) · [widgetFilters.ts](../../ui/runtime/src/domain/widgetFilters.ts) · [widgetLayout.ts](../../ui/runtime/src/domain/widgetLayout.ts) · [widgetRefresh.ts](../../ui/runtime/src/domain/widgetRefresh.ts)

## ui/runtime/src/network

[api.ts](../../ui/runtime/src/network/api.ts) · [attachments.ts](../../ui/runtime/src/network/attachments.ts) · [envelope.ts](../../ui/runtime/src/network/envelope.ts) · [messages.ts](../../ui/runtime/src/network/messages.ts) · [profile.ts](../../ui/runtime/src/network/profile.ts) · [providers.ts](../../ui/runtime/src/network/providers.ts) · [publicError.ts](../../ui/runtime/src/network/publicError.ts) · [refreshRecords.ts](../../ui/runtime/src/network/refreshRecords.ts) · [relogin.ts](../../ui/runtime/src/network/relogin.ts) · [searchState.ts](../../ui/runtime/src/network/searchState.ts) · [session.ts](../../ui/runtime/src/network/session.ts)

## ui/runtime/src/styles

[approval-settings.css](../../ui/runtime/src/styles/approval-settings.css) · [approval.css](../../ui/runtime/src/styles/approval.css) · [auth.css](../../ui/runtime/src/styles/auth.css) · [dashboard.css](../../ui/runtime/src/styles/dashboard.css) · [nowjs.css](../../ui/runtime/src/styles/nowjs.css) · [pages.css](../../ui/runtime/src/styles/pages.css) · [records.css](../../ui/runtime/src/styles/records.css)

## ui/runtime/test

[approval.mjs](../../ui/runtime/test/approval.mjs) · [approvalSettings.mjs](../../ui/runtime/test/approvalSettings.mjs) · [assets.test.ts](../../ui/runtime/test/assets.test.ts) · [boardAccess.test.ts](../../ui/runtime/test/boardAccess.test.ts) · [browser.mjs](../../ui/runtime/test/browser.mjs) · [compare.mjs](../../ui/runtime/test/compare.mjs) · [compare.test.mjs](../../ui/runtime/test/compare.test.mjs) · [composite.test.ts](../../ui/runtime/test/composite.test.ts) · [conditionalForm.mjs](../../ui/runtime/test/conditionalForm.mjs) · [conditions.test.ts](../../ui/runtime/test/conditions.test.ts) · [contracts.test.ts](../../ui/runtime/test/contracts.test.ts) · [coverage-report.mjs](../../ui/runtime/test/coverage-report.mjs) · [dashboard.mjs](../../ui/runtime/test/dashboard.mjs) · [direct-screen.mjs](../../ui/runtime/test/direct-screen.mjs) · [draft.mjs](../../ui/runtime/test/draft.mjs) · [editHistory.test.ts](../../ui/runtime/test/editHistory.test.ts) · [eligibility.test.ts](../../ui/runtime/test/eligibility.test.ts) · [favorites.mjs](../../ui/runtime/test/favorites.mjs) · [formEditing.mjs](../../ui/runtime/test/formEditing.mjs) · [formatterDisplay.mjs](../../ui/runtime/test/formatterDisplay.mjs) · [formatters.test.ts](../../ui/runtime/test/formatters.test.ts) · [grid.test.ts](../../ui/runtime/test/grid.test.ts) · [inputs.test.ts](../../ui/runtime/test/inputs.test.ts) · [intent.test.mjs](../../ui/runtime/test/intent.test.mjs) · [lifecycle.mjs](../../ui/runtime/test/lifecycle.mjs) · [navigation.mjs](../../ui/runtime/test/navigation.mjs) · [palette.mjs](../../ui/runtime/test/palette.mjs) · [pickerSelection.mjs](../../ui/runtime/test/pickerSelection.mjs) · [policy.test.ts](../../ui/runtime/test/policy.test.ts) · [preferences.test.ts](../../ui/runtime/test/preferences.test.ts) · [providers.test.ts](../../ui/runtime/test/providers.test.ts) · [publicErrors.test.ts](../../ui/runtime/test/publicErrors.test.ts) · [publication.mjs](../../ui/runtime/test/publication.mjs) · [reader.mjs](../../ui/runtime/test/reader.mjs) · [real-ai.mjs](../../ui/runtime/test/real-ai.mjs) · [recovery.mjs](../../ui/runtime/test/recovery.mjs) · [refreshRecords.test.ts](../../ui/runtime/test/refreshRecords.test.ts) · [responsive.mjs](../../ui/runtime/test/responsive.mjs) · [resume.test.ts](../../ui/runtime/test/resume.test.ts) · [routes.json](../../ui/runtime/test/routes.json) · [settings.test.ts](../../ui/runtime/test/settings.test.ts) · [shortcuts.mjs](../../ui/runtime/test/shortcuts.mjs) · [steps.mjs](../../ui/runtime/test/steps.mjs) · [studio.mjs](../../ui/runtime/test/studio.mjs) · [studio.test.ts](../../ui/runtime/test/studio.test.ts) · [templates.test.ts](../../ui/runtime/test/templates.test.ts) · [versionHistory.test.ts](../../ui/runtime/test/versionHistory.test.ts) · [views.test.ts](../../ui/runtime/test/views.test.ts) · [widgets.test.ts](../../ui/runtime/test/widgets.test.ts)

## ui/runtime/test/fixtures/a2ui

[hr-dept-user.page.json](../../ui/runtime/test/fixtures/a2ui/hr-dept-user.page.json) · [independent.page.json](../../ui/runtime/test/fixtures/a2ui/independent.page.json) · [workspace.page.json](../../ui/runtime/test/fixtures/a2ui/workspace.page.json)

## ui/runtime/test/js

[a2ui-e2e.cjs](../../ui/runtime/test/js/a2ui-e2e.cjs) · [a2ui-files.cjs](../../ui/runtime/test/js/a2ui-files.cjs) · [a2ui-fixture.mjs](../../ui/runtime/test/js/a2ui-fixture.mjs) · [a2ui-workflows.cjs](../../ui/runtime/test/js/a2ui-workflows.cjs) · [crud-admin.cjs](../../ui/runtime/test/js/crud-admin.cjs) · [crud-cms.cjs](../../ui/runtime/test/js/crud-cms.cjs) · [crud-h2.cjs](../../ui/runtime/test/js/crud-h2.cjs) · [model-server.cjs](../../ui/runtime/test/js/model-server.cjs)

## ui/runtime/tools

[ai.mjs](../../ui/runtime/tools/ai.mjs) · [compile.mjs](../../ui/runtime/tools/compile.mjs) · [mappings.mjs](../../ui/runtime/tools/mappings.mjs) · [screen.mjs](../../ui/runtime/tools/screen.mjs) · [settings.ts](../../ui/runtime/tools/settings.ts) · [verify.mjs](../../ui/runtime/tools/verify.mjs)
