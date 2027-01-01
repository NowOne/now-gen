---
type: Reference
title: "approval 저장 구조"
description: "approval 저장 구조의 현재 코드 색인."
tags: [code-index]
---

# approval 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_approval_decision

- [now-approval-persistence-jpa/ApprovalDecisionEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalDecisionEntity.java) · 스키마 미지정 · #oid!:String(50) actor_oid!:String(50) decision_type!:Status(16) decision_reason:String(500) decision_key!:String(64) request_version!:long decided_at!:long
  - `UniqueConstraint columnNames = {"reviewer_oid", "decision_key"}`
  - `UniqueConstraint columnNames = {"reviewer_oid", "actor_oid", "request_version"}`
  - `JoinColumn name = "reviewer_oid", nullable = false`

## now_approval_execution

- [now-approval-persistence-jpa/ApprovalExecutionEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalExecutionEntity.java) · 스키마 미지정 · #oid!:String(50) attempt_no!:int execution_key!:String(80) execution_mode!:String(16) execution_status!:String(16) scheduled_at:Long started_at:Long finished_at:Long result_ref:String(100) error_code:String(80)
  - `UniqueConstraint columnNames = {"request_oid", "attempt_no"}`
  - `Index columnList = "execution_status,scheduled_at"`
  - `JoinColumn name = "request_oid", nullable = false`

## now_approval_history

- [now-approval-persistence-jpa/ApprovalHistoryEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalHistoryEntity.java) · 스키마 미지정 · #oid!:String(50) event_no!:int event_type!:String(32) actor_oid:String(50) reference_oid:String(50) occurred_at!:long previous_state:String(32) next_state:String(32) event_reason:String(500)
  - `UniqueConstraint columnNames = {"request_oid", "event_no"}`
  - `JoinColumn name = "request_oid", nullable = false`

## now_approval_request

- [now-approval-persistence-jpa/ApprovalEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalEntity.java) · 스키마 미지정 · #oid!:String(50) action_name!:String(80) requester_oid!:String(50) request_key!:String(64) target_oid!:String(50) base_version!:String(80) rule_version:String(80) requested_at!:long approval_status!:Status(16) request_version!:long active_slot!:String(80) original_reviewer:String(50) edit_locked!:boolean rule_snapshot!:String evidence_value:String next_work_at:Long
  - `UniqueConstraint columnNames = {"action_name", "requester_oid", "request_key"}`
  - `UniqueConstraint columnNames = {"action_name", "target_oid", "active_slot"}`
  - `Index columnList = "next_work_at"`
  - `Index columnList = "requester_oid,approval_status,requested_at"`
  - `Index columnList = "action_name,target_oid,approval_status"`

## now_approval_reviewer

- [now-approval-persistence-jpa/ApprovalReviewerEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalReviewerEntity.java) · 스키마 미지정 · #oid!:String(50) user_oid!:String(50) assignment_status!:String(16) assigned_at!:long candidate_sources!:String
  - `UniqueConstraint columnNames = {"step_oid", "user_oid"}`
  - `Index columnList = "user_oid,assignment_status"`
  - `JoinColumn name = "step_oid", nullable = false`

## now_approval_rule

- [now-approval-persistence-jpa/ApprovalRuleEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalRuleEntity.java) · 스키마 미지정 · #oid:String(50) action_name!:String(80) revision_no!:long base_version!:String(80) rule_value:String changed_by!:String(50) changed_at!:long
  - `UniqueConstraint columnNames = {"action_name", "revision_no"}`

## now_approval_step

- [now-approval-persistence-jpa/ApprovalStepEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalStepEntity.java) · 스키마 미지정 · #oid!:String(50) step_no!:int approval_rule!:String(24) required_count:Integer rejection_rule!:String(24) step_status!:String(16) due_at:Long
  - `UniqueConstraint columnNames = {"request_oid", "step_no"}`
  - `JoinColumn name = "request_oid", nullable = false`
