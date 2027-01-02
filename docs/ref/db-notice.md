---
type: Reference
title: "notice 저장 구조"
description: "notice 저장 구조의 현재 코드 색인."
tags: [code-index]
---

# notice 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_notice_attempt

- [now-notice-persistence-jpa/NoticeAttemptEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeAttemptEntity.java) · 스키마 미지정 · #oid!:String(50) attempt_no!:int attempted_at!:long state!:String(16)
  - `UniqueConstraint columnNames = {"company_oid", "event_id", "recipient_oid", "attempt_no"}`
  - `JoinColumn name = "company_oid", referencedColumnName = "company_oid", nullable = false`
  - `JoinColumn name = "event_id", referencedColumnName = "event_id", nullable = false`
  - `JoinColumn name = "recipient_oid", referencedColumnName = "recipient_oid", nullable = false`

## now_notice_lock

- [now-notice-persistence-jpa/NoticeLockEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeLockEntity.java) · 스키마 미지정 · #oid!:String(50)

## now_notice_muted

- [now-notice-persistence-jpa/NoticeMutedEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeMutedEntity.java) · 스키마 미지정 · #oid!:String(50) company_oid!:String(50) recipient_oid!:String(50) importance!:String(12)
  - `UniqueConstraint columnNames = {"company_oid", "recipient_oid", "importance"}`

## now_notice_outbox

- [now-notice-persistence-jpa/NoticeOutboxEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeOutboxEntity.java) · 스키마 미지정 · #oid!:String(50) company_oid!:String(50) event_id!:String(128) recipient_oid!:String(50) importance!:String(12) title!:String(250) body!:String(2000) due_at!:long next_at!:long attempts!:int state!:String(16) delivered_at:Long ack_required!:boolean ack_due_at:Long read_at:Long ack_at:Long escalated_at:Long
  - `UniqueConstraint columnNames = {"company_oid", "event_id", "recipient_oid"}`
  - `Index columnList = "company_oid,state,next_at"`
  - `Index columnList = "company_oid,recipient_oid,state,delivered_at"`
  - `Index columnList = "company_oid,state,ack_required,ack_at,escalated_at,ack_due_at"`

## now_notice_template

- [now-notice-persistence-jpa/NoticeTemplateEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeTemplateEntity.java) · 스키마 미지정 · #oid!:String(50) company_oid!:String(50) event_type!:String(40) language_tag!:String(16) channel_name!:String(16) revision!:int title!:String(250) body!:String(2000)
  - `UniqueConstraint columnNames = {"company_oid", "event_type", "language_tag", "channel_name", "revision"}`
