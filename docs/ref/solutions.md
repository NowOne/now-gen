---
type: Reference
title: solutions/minimal · solutions/sample 모듈
description: 최소 실행 앱과 예제 앱 모듈의 Gradle 직접 의존 및 소비자 목록.
tags:
  - solutions
  - gradle
---

# solutions/chat · solutions/chat-host · solutions/minimal · solutions/sample 모듈

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. 실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다.

## now-chat

[solutions/chat](../../solutions/chat/build.gradle)
- **신규** · CHAT-06~08의 채팅 계약과 업무 규칙을 분리하고 저장·전달·카드 구현을 조립한다. [REQ-003](../requirements/coverage.md#req-003) · [REQ-006](../requirements/coverage.md#req-006)
- 사용 implementation→now-chat-web, runtimeOnly→now-chat-ui, runtimeOnly→now-chat-starter
- 참조 없음
- 간접 소비자 없음
- 구현 1개 [ChatApplication](../../solutions/chat/src/main/java/com/nowone/solutions/chat/ChatApplication.java)

## now-chat-host

[solutions/chat-host](../../solutions/chat-host/build.gradle)
- **신규** · CHAT-06~08의 채팅 계약과 업무 규칙을 분리하고 저장·전달·카드 구현을 조립한다. [REQ-003](../requirements/coverage.md#req-003) · [REQ-006](../requirements/coverage.md#req-006)
- 사용 implementation→now-chat-web, implementation→now-approval-api, runtimeOnly→now-approval-application, runtimeOnly→now-approval-persistence-jpa, implementation→now-chat-api, runtimeOnly→now-chat-ui, runtimeOnly→now-chat-starter
- 참조 없음
- 간접 소비자 없음
- 구현 4개 [DeskApplication](../../solutions/chat-host/src/main/java/com/nowone/solutions/desk/DeskApplication.java) · [ChatNoticeDraftEntity](../../solutions/chat-host/src/main/java/com/nowone/solutions/desk/notice/ChatNoticeDraftEntity.java) · [NoticeAction](../../solutions/chat-host/src/main/java/com/nowone/solutions/desk/notice/NoticeAction.java) · [NoticeApproval](../../solutions/chat-host/src/main/java/com/nowone/solutions/desk/notice/NoticeApproval.java)
- 검사 6개 [ChatProbe](../../solutions/chat-host/src/test/java/com/nowone/solutions/desk/ChatProbe.java) · [DirectDelivery](../../solutions/chat-host/src/test/java/com/nowone/solutions/desk/DirectDelivery.java) · [ExtraCard](../../solutions/chat-host/src/test/java/com/nowone/solutions/desk/ExtraCard.java) · [OptionalNoticeIntegrationTest](../../solutions/chat-host/src/test/java/com/nowone/solutions/desk/OptionalNoticeIntegrationTest.java) · [PushProbe](../../solutions/chat-host/src/test/java/com/nowone/solutions/desk/PushProbe.java) · [ResumeLogin](../../solutions/chat-host/src/test/java/com/nowone/solutions/desk/ResumeLogin.java)

## now-minimal

[solutions/minimal](../../solutions/minimal/build.gradle)
- **신규** · 저장소 밖에서 최소 앱과 자료실을 조립하고 동일한 HTTP 계약을 확인한다. [REQ-001](../requirements/coverage.md#req-001) · [REQ-002](../requirements/coverage.md#req-002) · [REQ-004](../requirements/coverage.md#req-004) · [REQ-178](../requirements/coverage.md#req-178)
- 사용 implementation→now-cm-access, testImplementation→test-support
- 참조 없음
- 간접 소비자 없음
- 구현 1개 [MinimalApplication](../../solutions/minimal/src/main/java/com/nowone/solutions/minimal/MinimalApplication.java)
- 검사 1개 [MinimalApplicationTest](../../solutions/minimal/src/test/java/com/nowone/solutions/minimal/MinimalApplicationTest.java)

## now-content

[solutions/sample](../../solutions/sample/build.gradle)
- **신규** · 저장소 밖에서 최소 앱과 자료실을 조립하고 동일한 HTTP 계약을 확인한다. [REQ-001](../requirements/coverage.md#req-001) · [REQ-002](../requirements/coverage.md#req-002) · [REQ-004](../requirements/coverage.md#req-004) · [REQ-178](../requirements/coverage.md#req-178)
- 사용 implementation→now-cm-access, implementation→now-cm-event-spring, implementation→now-cms-api, runtimeOnly→now-cms-application, runtimeOnly→now-cms-persistence-jpa, implementation→now-flm-application, implementation→now-flm-persistence-jpa, testImplementation→test-support
- 참조 없음
- 간접 소비자 없음
- 구현 5개 [ContentApplication](../../solutions/sample/src/main/java/com/nowone/solutions/content/ContentApplication.java) · [ContentComponents](../../solutions/sample/src/main/java/com/nowone/solutions/content/ContentComponents.java) · [DefaultSpaceService](../../solutions/sample/src/main/java/com/nowone/solutions/content/DefaultSpaceService.java) · [SpaceController](../../solutions/sample/src/main/java/com/nowone/solutions/content/SpaceController.java) · [SpaceService](../../solutions/sample/src/main/java/com/nowone/solutions/content/SpaceService.java)
- 검사 1개 [ContentApplicationTest](../../solutions/sample/src/test/java/com/nowone/solutions/content/ContentApplicationTest.java)
