---
type: Reference
title: "components/notice 모듈"
description: "components/notice 모듈의 현재 코드 색인."
tags: [code-index]
---

# components/notice 모듈

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. 실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다.

## now-notice-api

[components/notice/api](../../components/notice/api/build.gradle)
- **신규** · 알림 요청과 재시도·보관·확인·보고·양식 규칙을 소유하고 호스트에서 수신자 자격과 업무별 조건을 받는다. [REQ-061](../requirements/coverage.md#req-061) · [REQ-062](../requirements/coverage.md#req-062) · [REQ-063](../requirements/coverage.md#req-063) · [REQ-065](../requirements/coverage.md#req-065) · [REQ-066](../requirements/coverage.md#req-066) · [REQ-067](../requirements/coverage.md#req-067) · [REQ-068](../requirements/coverage.md#req-068) · [REQ-069](../requirements/coverage.md#req-069)
- 사용 없음
- 참조 now-admin-mvc-server, now-approval-application, now-cms-application, now-notice-application, now-notice-persistence-jpa, now-notice-starter, web-common-impl
- 간접 소비자 now-chat-host, now-cms-starter, now-content, now-hr-application, now-hr-starter
- 구현 6개 [NoticeAudience](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeAudience.java) · [NoticeCenter](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeCenter.java) · [NoticeRule](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeRule.java) · [NoticeTemplates](../../components/notice/api/src/main/java/com/nowone/cm/service/NoticeTemplates.java) · [NoticeRepository](../../components/notice/api/src/main/java/com/nowone/notice/persistence/NoticeRepository.java) · [NoticeTemplateRepository](../../components/notice/api/src/main/java/com/nowone/notice/persistence/NoticeTemplateRepository.java)

## now-notice-application

[components/notice/application](../../components/notice/application/build.gradle)
- **신규** · 알림 요청과 재시도·보관·확인·보고·양식 규칙을 소유하고 호스트에서 수신자 자격과 업무별 조건을 받는다. [REQ-061](../requirements/coverage.md#req-061) · [REQ-062](../requirements/coverage.md#req-062) · [REQ-063](../requirements/coverage.md#req-063) · [REQ-065](../requirements/coverage.md#req-065) · [REQ-066](../requirements/coverage.md#req-066) · [REQ-067](../requirements/coverage.md#req-067) · [REQ-068](../requirements/coverage.md#req-068) · [REQ-069](../requirements/coverage.md#req-069)
- 사용 api→now-notice-api, implementation→now-cm-cmm
- 참조 now-approval-application, now-notice-starter
- 간접 소비자 now-admin-mvc-server, now-chat-host, now-cms-application, now-cms-starter, now-content, now-hr-application, now-hr-starter
- 구현 3개 [DefaultNoticeCenter](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeCenter.java) · [DefaultNoticeTemplates](../../components/notice/application/src/main/java/com/nowone/notice/service/DefaultNoticeTemplates.java) · [NoticeWorker](../../components/notice/application/src/main/java/com/nowone/notice/service/NoticeWorker.java)

## now-notice-persistence-jpa

[components/notice/persistence-jpa](../../components/notice/persistence-jpa/build.gradle)
- **신규** · 알림 요청과 재시도·보관·확인·보고·양식 규칙을 소유하고 호스트에서 수신자 자격과 업무별 조건을 받는다. [REQ-061](../requirements/coverage.md#req-061) · [REQ-062](../requirements/coverage.md#req-062) · [REQ-063](../requirements/coverage.md#req-063) · [REQ-065](../requirements/coverage.md#req-065) · [REQ-066](../requirements/coverage.md#req-066) · [REQ-067](../requirements/coverage.md#req-067) · [REQ-068](../requirements/coverage.md#req-068) · [REQ-069](../requirements/coverage.md#req-069)
- 사용 api→now-notice-api, implementation→now-cm-cmm
- 참조 now-approval-application, now-notice-starter
- 간접 소비자 now-admin-mvc-server, now-chat-host, now-cms-application, now-cms-starter, now-content, now-hr-application, now-hr-starter
- 구현 7개 [JpaNoticeRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeRepository.java) · [JpaNoticeTemplateRepository](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/JpaNoticeTemplateRepository.java) · [NoticeAttemptEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeAttemptEntity.java) · [NoticeLockEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeLockEntity.java) · [NoticeMutedEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeMutedEntity.java) · [NoticeOutboxEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeOutboxEntity.java) · [NoticeTemplateEntity](../../components/notice/persistence-jpa/src/main/java/com/nowone/notice/persistence/jpa/NoticeTemplateEntity.java)

## now-notice-starter

[components/notice/starter](../../components/notice/starter/build.gradle)
- **신규** · 알림 요청과 재시도·보관·확인·보고·양식 규칙을 소유하고 호스트에서 수신자 자격과 업무별 조건을 받는다. [REQ-061](../requirements/coverage.md#req-061) · [REQ-062](../requirements/coverage.md#req-062) · [REQ-063](../requirements/coverage.md#req-063) · [REQ-065](../requirements/coverage.md#req-065) · [REQ-066](../requirements/coverage.md#req-066) · [REQ-067](../requirements/coverage.md#req-067) · [REQ-068](../requirements/coverage.md#req-068) · [REQ-069](../requirements/coverage.md#req-069)
- 사용 implementation→now-notice-api, implementation→now-notice-application, implementation→now-notice-persistence-jpa, implementation→now-cm-cmm
- 참조 now-admin-mvc-server
- 간접 소비자 없음
- 구현 2개 [NoticeAutoConfiguration](../../components/notice/starter/src/main/java/com/nowone/notice/starter/NoticeAutoConfiguration.java) · [NoticeWorkerProperties](../../components/notice/starter/src/main/java/com/nowone/notice/starter/NoticeWorkerProperties.java)
- 검사 5개 [JpaNoticeCenterTest](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeCenterTest.java) · [JpaNoticeProcessTest](../../components/notice/starter/src/test/java/com/nowone/notice/JpaNoticeProcessTest.java) · [NoticeJpaFixture](../../components/notice/starter/src/test/java/com/nowone/notice/NoticeJpaFixture.java) · [NoticeMigrationTest](../../components/notice/starter/src/test/java/com/nowone/notice/NoticeMigrationTest.java) · [NoticeStandaloneTest](../../components/notice/starter/src/test/java/com/nowone/notice/NoticeStandaloneTest.java)
