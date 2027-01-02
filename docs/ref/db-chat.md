---
type: Reference
title: "chat 저장 구조"
description: "chat 저장 구조의 현재 코드 색인."
tags: [code-index]
---

# chat 저장 구조

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

`!`는 nullable=false, `#`는 @Id, 괄호는 명시한 길이다. 상속 필드는 직접 선언 뒤에 표시한다. 실제 제약과 정밀도는 원본과 DB에서 대조한다.

## now_chat_attachment

- [now-chat-persistence-jpa/ChatAttachmentEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatAttachmentEntity.java) · 스키마 미지정 · #message_oid:String(50) file_name!:String(200) media_type!:String(64) —!:byte[]
  - `JoinColumn name = "message_oid"`

## now_chat_audit

- [now-chat-persistence-jpa/ChatAuditEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatAuditEntity.java) · 스키마 미지정 · #—:String(50) —!:String(50) —!:String(50) acted_at!:long —!:String(16) target_scope!:String(200) —!:int

## now_chat_card_response

- [now-chat-persistence-jpa/ChatResponseEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatResponseEntity.java) · 스키마 미지정 · #oid!:String(50) responder_oid!:String(50) response_value!:String(128) change_seq!:long
  - `UniqueConstraint columnNames = {"message_oid", "responder_oid"}`
  - `UniqueConstraint columnNames = {"room_oid", "change_seq"}`
  - `JoinColumn name = "room_oid", referencedColumnName = "room_oid", nullable = false`
  - `JoinColumn name = "message_oid", referencedColumnName = "oid", nullable = false`
  - `JoinColumn name = "room_oid", referencedColumnName = "room_oid", insertable = false, updatable = false`
  - `JoinColumn name = "responder_oid", referencedColumnName = "user_oid", insertable = false, updatable = false`

## now_chat_mention

- [now-chat-persistence-jpa/ChatMentionEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatMentionEntity.java) · 스키마 미지정 · #—:String(50) user_oid!:String(50)
  - `UniqueConstraint columnNames = {"message_oid", "user_oid"}`
  - `JoinColumn name = "message_oid", nullable = false`

## now_chat_message

- [now-chat-persistence-jpa/ChatMessageEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatMessageEntity.java) · 스키마 미지정 · #oid!:String(50) sender_oid!:String(50) request_id!:String(128) message_seq!:long change_seq!:long content_type!:String(64) content_version!:int sent_at:Long reply_to:String(50) forwarded_from:String(50) body!:String
  - `UniqueConstraint columnNames = {"room_oid", "message_seq"}`
  - `UniqueConstraint columnNames = {"room_oid", "change_seq"}`
  - `UniqueConstraint columnNames = {"room_oid", "sender_oid", "request_id"}`
  - `UniqueConstraint columnNames = {"room_oid", "oid"}`
  - `JoinColumn name = "room_oid", nullable = false`
  - `JoinColumn name = "room_oid", referencedColumnName = "room_oid", insertable = false, updatable = false`
  - `JoinColumn name = "sender_oid", referencedColumnName = "user_oid", insertable = false, updatable = false`

## now_chat_policy

- [now-chat-persistence-jpa/ChatPolicyEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatPolicyEntity.java) · 스키마 미지정 · #—:String(50) keep_days!:int include_files!:boolean —!:String(50)

## now_chat_preference

- [now-chat-persistence-jpa/ChatPreferenceEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatPreferenceEntity.java) · 스키마 미지정 · #—:String(50) user_oid!:String(50) target_oid!:String(50) alert_mode!:String(16)
  - `UniqueConstraint columnNames = {"user_oid", "target_oid"}`

## now_chat_reaction

- [now-chat-persistence-jpa/ChatReactionEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatReactionEntity.java) · 스키마 미지정 · #oid!:String(50) user_oid!:String(50)
  - `UniqueConstraint columnNames = {"message_oid", "user_oid"}`
  - `JoinColumn name = "message_oid", nullable = false`

## now_chat_revision

- [now-chat-persistence-jpa/ChatRevisionEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatRevisionEntity.java) · 스키마 미지정 · #—:String(50) room_oid!:String(50) request_id!:String(128) —!:String(50) changed_at!:long —!:String(12) previous_seq!:long next_seq!:long —:String
  - `UniqueConstraint columnNames = {"message_oid", "request_id"}`
  - `UniqueConstraint columnNames = {"room_oid", "previous_seq"}`
  - `JoinColumn name = "message_oid", nullable = false`

## now_chat_room

- [now-chat-persistence-jpa/ChatRoomEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatRoomEntity.java) · 스키마 미지정 · #oid!:String(50) room_type!:String(32) direct_first:String(50) direct_second:String(50) message_seq!:long change_seq!:long
  - `UniqueConstraint columnNames = {"direct_first", "direct_second"}`

## now_chat_room_member

- [now-chat-persistence-jpa/ChatMemberEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatMemberEntity.java) · 스키마 미지정 · #oid!:String(50) user_oid!:String(50) joined_at!:long left_at:Long read_seq!:long visible_after!:long joined_change!:long
  - `UniqueConstraint columnNames = {"room_oid", "user_oid"}`
  - `Index columnList = "user_oid,room_oid"`
  - `JoinColumn name = "room_oid", nullable = false`

## now_chat_work

- [now-chat-persistence-jpa/ChatWorkEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatWorkEntity.java) · 스키마 미지정 · #—:String(50) room_oid!:String(50) —!:String(50) request_id!:String(128) —!:String(16) —!:String(500) —!:String(3000) due_at!:long —!:boolean
  - `UniqueConstraint columnNames = {"room_oid", "creator", "request_id"}`

## now_desk_notice_draft

- [now-chat-host/ChatNoticeDraftEntity](../../solutions/chat-host/src/main/java/com/nowone/solutions/desk/notice/ChatNoticeDraftEntity.java) · 스키마 미지정 · #oid:String(50) room_oid!:String(50) body!:String(1000)
