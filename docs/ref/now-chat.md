---
type: Reference
title: "components/chat 모듈"
description: "components/chat 모듈의 현재 코드 색인."
tags: [code-index]
---

# components/chat 모듈

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. 실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다.

## now-chat-api

[components/chat/api](../../components/chat/api/build.gradle)
- **신규** · CHAT-06~08의 채팅 계약과 업무 규칙을 분리하고 저장·전달·카드 구현을 조립한다. [REQ-003](../requirements/coverage.md#req-003) · [REQ-006](../requirements/coverage.md#req-006)
- 사용 없음
- 참조 now-chat-application, now-chat-host, now-chat-persistence-jpa, now-chat-starter, now-chat-web
- 간접 소비자 now-chat
- 구현 8개 [Chat](../../components/chat/api/src/main/java/com/nowone/chat/cmm/Chat.java) · [ChatRepository](../../components/chat/api/src/main/java/com/nowone/chat/persistence/ChatRepository.java) · [ChatCardHandler](../../components/chat/api/src/main/java/com/nowone/chat/service/ChatCardHandler.java) · [ChatException](../../components/chat/api/src/main/java/com/nowone/chat/service/ChatException.java) · [ChatIdentity](../../components/chat/api/src/main/java/com/nowone/chat/service/ChatIdentity.java) · [ChatNotifier](../../components/chat/api/src/main/java/com/nowone/chat/service/ChatNotifier.java) · [ChatService](../../components/chat/api/src/main/java/com/nowone/chat/service/ChatService.java) · [ChatWorkProvider](../../components/chat/api/src/main/java/com/nowone/chat/service/ChatWorkProvider.java)

## now-chat-application

[components/chat/application](../../components/chat/application/build.gradle)
- **신규** · CHAT-06~08의 채팅 계약과 업무 규칙을 분리하고 저장·전달·카드 구현을 조립한다. [REQ-003](../requirements/coverage.md#req-003) · [REQ-006](../requirements/coverage.md#req-006)
- 사용 implementation→now-chat-api
- 참조 now-chat-starter
- 간접 소비자 now-chat, now-chat-host
- 구현 2개 [DefaultChatService](../../components/chat/application/src/main/java/com/nowone/chat/service/impl/DefaultChatService.java) · [YesNoCardHandler](../../components/chat/application/src/main/java/com/nowone/chat/service/impl/YesNoCardHandler.java)
- 검사 1개 [DefaultChatServiceTest](../../components/chat/application/src/test/java/com/nowone/chat/service/impl/DefaultChatServiceTest.java)

## now-chat-persistence-jpa

[components/chat/persistence-jpa](../../components/chat/persistence-jpa/build.gradle)
- **신규** · CHAT-06~08의 채팅 계약과 업무 규칙을 분리하고 저장·전달·카드 구현을 조립한다. [REQ-003](../requirements/coverage.md#req-003) · [REQ-006](../requirements/coverage.md#req-006)
- 사용 implementation→now-chat-api, implementation→now-cm-multi-tenant
- 참조 now-chat-starter
- 간접 소비자 now-chat, now-chat-host
- 구현 14개 [ChatAttachmentEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatAttachmentEntity.java) · [ChatAuditEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatAuditEntity.java) · [ChatJpaConfiguration](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatJpaConfiguration.java) · [ChatMemberEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatMemberEntity.java) · [ChatMentionEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatMentionEntity.java) · [ChatMessageEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatMessageEntity.java) · [ChatPolicyEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatPolicyEntity.java) · [ChatPreferenceEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatPreferenceEntity.java) · [ChatReactionEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatReactionEntity.java) · [ChatResponseEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatResponseEntity.java) · [ChatRevisionEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatRevisionEntity.java) · [ChatRoomEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatRoomEntity.java) · [ChatWorkEntity](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/ChatWorkEntity.java) · [JpaChatRepository](../../components/chat/persistence-jpa/src/main/java/com/nowone/chat/persistence/jpa/JpaChatRepository.java)
- 검사 1개 [ChatSchemaTest](../../components/chat/persistence-jpa/src/test/java/com/nowone/chat/persistence/jpa/ChatSchemaTest.java)

## now-chat-starter

[components/chat/starter](../../components/chat/starter/build.gradle)
- **신규** · CHAT-06~08의 채팅 계약과 업무 규칙을 분리하고 저장·전달·카드 구현을 조립한다. [REQ-003](../requirements/coverage.md#req-003) · [REQ-006](../requirements/coverage.md#req-006)
- 사용 implementation→now-chat-api, implementation→now-chat-application, runtimeOnly→now-chat-persistence-jpa
- 참조 now-chat, now-chat-host
- 간접 소비자 없음
- 구현 1개 [ChatAutoConfiguration](../../components/chat/starter/src/main/java/com/nowone/chat/starter/ChatAutoConfiguration.java)
- 검사 1개 [ChatAutoConfigurationTest](../../components/chat/starter/src/test/java/com/nowone/chat/starter/ChatAutoConfigurationTest.java)
