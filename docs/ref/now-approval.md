---
type: Reference
title: "components/approval 모듈"
description: "components/approval 모듈의 현재 코드 색인."
tags: [code-index]
---

# components/approval 모듈

[색인](index.md) · [시작](../guide/README.md) · atlas.py가 생성함

직접 선언한 Gradle 프로젝트 의존성 기준이다. 테스트 범위도 포함한다. ‘참조’는 직접 소비자다. 실제 런타임 구성은 프로필과 전이 의존성에 따라 달라진다.

## now-approval-api

[components/approval/api](../../components/approval/api/build.gradle)
- **개선** · 회사별 결재 요청과 한 명의 결정을 기록하고 업무 적용은 등록한 연동부에 맡긴다. [REQ-141](../requirements/coverage.md#req-141)
- 사용 api→now-cm-service
- 참조 now-admin-mvc-server, now-approval-application, now-approval-persistence, now-chat-host, now-cms-approval, now-hr-approval
- 간접 소비자 now-approval-persistence-jpa, now-cms-application, now-cms-starter, now-content, now-hr-application, now-hr-starter
- 구현 4개 [ApprovalAdministration](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalAdministration.java) · [ApprovalJobs](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalJobs.java) · [ApprovalPlan](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalPlan.java) · [ApprovalService](../../components/approval/api/src/main/java/com/nowone/approval/inter/ApprovalService.java)

## now-approval-application

[components/approval/application](../../components/approval/application/build.gradle)
- **개선** · 회사별 결재 요청과 한 명의 결정을 기록하고 업무 적용은 등록한 연동부에 맡긴다. [REQ-141](../requirements/coverage.md#req-141)
- 사용 testImplementation→now-cm-multi-tenant, implementation→now-notice-api, testImplementation→now-notice-application, testImplementation→now-notice-persistence-jdbc, testImplementation→now-approval-persistence-jpa, api→now-approval-api, implementation→now-approval-persistence
- 참조 now-admin-mvc-server, now-chat-host, now-cms-application, now-hr-application
- 간접 소비자 now-cms-starter, now-content, now-hr-starter
- 구현 5개 [ApprovalLine](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalLine.java) · [ApprovalNotices](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalNotices.java) · [ApprovalRules](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalRules.java) · [ApprovalWorker](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/ApprovalWorker.java) · [DefaultApprovalService](../../components/approval/application/src/main/java/com/nowone/approval/service/impl/DefaultApprovalService.java)
- 검사 3개 [ApprovalIntegrationTest](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalIntegrationTest.java) · [ApprovalWorkerTest](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/ApprovalWorkerTest.java) · [DefaultApprovalServiceTest](../../components/approval/application/src/test/java/com/nowone/approval/service/impl/DefaultApprovalServiceTest.java)

## now-approval-persistence

[components/approval/persistence](../../components/approval/persistence/build.gradle)
- **개선** · 회사별 결재 요청과 한 명의 결정을 기록하고 업무 적용은 등록한 연동부에 맡긴다. [REQ-141](../requirements/coverage.md#req-141)
- 사용 api→now-approval-api
- 참조 now-approval-application, now-approval-persistence-jpa
- 간접 소비자 now-admin-mvc-server, now-chat-host, now-cms-application, now-cms-starter, now-content, now-hr-application, now-hr-starter
- 구현 2개 [ApprovalRepository](../../components/approval/persistence/src/main/java/com/nowone/approval/persistence/ApprovalRepository.java) · [Ledger](../../components/approval/persistence/src/main/java/com/nowone/approval/persistence/Ledger.java)

## now-approval-persistence-jpa

[components/approval/persistence-jpa](../../components/approval/persistence-jpa/build.gradle)
- **개선** · 회사별 결재 요청과 한 명의 결정을 기록하고 업무 적용은 등록한 연동부에 맡긴다. [REQ-141](../requirements/coverage.md#req-141)
- 사용 api→now-approval-persistence
- 참조 now-admin-mvc-server, now-approval-application, now-chat-host, now-cms-application, now-hr-application
- 간접 소비자 now-cms-starter, now-content, now-hr-starter
- 구현 8개 [ApprovalDecisionEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalDecisionEntity.java) · [ApprovalEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalEntity.java) · [ApprovalExecutionEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalExecutionEntity.java) · [ApprovalHistoryEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalHistoryEntity.java) · [ApprovalReviewerEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalReviewerEntity.java) · [ApprovalRuleEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalRuleEntity.java) · [ApprovalStepEntity](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/ApprovalStepEntity.java) · [JpaApprovalRepository](../../components/approval/persistence-jpa/src/main/java/com/nowone/approval/persistence/jpa/JpaApprovalRepository.java)
