---
type: Reference
title: ui/components 모듈
description: 공통 UI 컴포넌트 모듈의 Gradle 직접 의존과 소비자 목록.
tags:
  - ui
  - gradle
---

# ui/components 모듈

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. 실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다.

## now-chat-ui

[ui/chat](../../ui/chat/build.gradle)
- **신규** · CHAT-06~08의 채팅 계약과 업무 규칙을 분리하고 저장·전달·카드 구현을 조립한다. [REQ-003](../requirements/coverage.md#req-003) · [REQ-006](../requirements/coverage.md#req-006)
- 사용 없음
- 참조 now-chat, now-chat-host
- 간접 소비자 없음

## now-cm-webui

[ui/components](../../ui/components/build.gradle)
- **개선** · 화면 선언과 공통 실행기를 공유해 업무별 템플릿 중복을 없앤다. [REQ-041](../requirements/coverage.md#req-041) · [REQ-042](../requirements/coverage.md#req-042) · [REQ-043](../requirements/coverage.md#req-043) · [REQ-044](../requirements/coverage.md#req-044)
- 사용 없음
- 참조 now-admin-mvc-server
- 간접 소비자 없음
