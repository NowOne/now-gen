---
type: Reference
title: "approval 기능별 진입점"
description: "approval 기능별 진입점의 현재 코드 색인."
tags: [code-index]
---

# approval 기능별 진입점

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

같은 이름의 원본을 연결했다. ★는 직접 선언된 서비스 메서드다. 상속·별칭·동적 호출은 본문 참조로 확인한다.

## Approval

- 저장 [now_approval_request](db-approval.md#now_approval_request)
- 구현 [ApprovalService](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalService.java) · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java) · [ApprovalRepository](../../components/approval/persistence/src/main/java/com/nowone/approval/persistence/ApprovalRepository.java)
- ★ settings, update, request, checkEditable, get, pendingDecision, decide, detail, inbox, withdraw, revoke, cancel, compensate, execute, external, recordResult, verifyScope, run
- 이름이 겹치는 검사 [ApprovalIntegrationTest](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalWorkerTest](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalWorkerTest.java) · [DefaultApprovalServiceTest](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/DefaultApprovalServiceTest.java) · [CmsApprovalIntegrationTest](../../components/content/application/src/test/java/com/nowone/cms/service/impl/CmsApprovalIntegrationTest.java) · [HrAliasApprovalIntegrationTest](../../components/organization/application/src/test/java/com/nowone/hr/service/impl/HrAliasApprovalIntegrationTest.java) · [ApprovalInboxControllerTest](../../solutions/admin/src/test/java/com/nowone/web/mvc/controller/ApprovalInboxControllerTest.java) · [ApprovalBrowserTestAction](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/ApprovalBrowserTestAction.java)

## ApprovalDecision

- 저장 [now_approval_decision](db-approval.md#now_approval_decision)

## ApprovalExecution

- 저장 [now_approval_execution](db-approval.md#now_approval_execution)

## ApprovalHistory

- 저장 [now_approval_history](db-approval.md#now_approval_history)

## ApprovalReviewer

- 저장 [now_approval_reviewer](db-approval.md#now_approval_reviewer)

## ApprovalRule

- 저장 [now_approval_rule](db-approval.md#now_approval_rule)

## ApprovalStep

- 저장 [now_approval_step](db-approval.md#now_approval_step)
