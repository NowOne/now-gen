# 기능별 이슈 초안

[로컬 기록 규칙](../agents/issue-tracker.md) · [분류 기준](../agents/triage-labels.md) · [도메인 용어](../agents/domain.md) · [공식 이슈 기준](../agents/hyper-waterfall/issue-provider.md)

번호는 각 폴더 안의 초안 순번이다. 실제 착수·재개 전에는 플랫폼과 저장소, 공식 이슈 번호를 확인한다. 초안의 상태와 현재 완료 여부는 다를 수 있다. 개인 재개 정보는 [상태 관리 규칙](../agents/hyper-waterfall/workflow-state-manager.md)에 따라 별도로 관리한다.

## 플랫폼 안정화와 V1.1.0 등록 기록

[당시 등록 순서](now-msa-1-0/README.md) · [진행 현황](../../docs/now-gen/requirements/README.md)

- 01 · [개인 설정 파일 없이 클라이언트 계약 시험 9건 실행](now-msa-1-0/issues/01-client-tests.md)
- 02 · [관리자 기본 컨텍스트와 이벤트 리스너 시험 설정 분리](now-msa-1-0/issues/02-admin-test-context.md)
- 03 · [macOS와 CI의 기본 임시 경로에서 생성기 미리보기 시험 재현](now-msa-1-0/issues/03-generator-temp-path.md)
- 04 · [HR이 없는 최소 서버에서 기본 계정 로그인과 보호된 조회 검증](now-msa-1-0/issues/04-minimal-login.md)
- 05 · [별도 소비 프로젝트에서 플랫폼 버전만으로 최소 서버 빌드·기동](now-msa-1-0/issues/05-independent-build.md)
- 06 · [두 회사의 동일 업무 키를 로그인부터 재조회까지 격리 검증](now-msa-1-0/issues/06-company-isolation.md)

## 인사 업무 규칙

[기능 PRD](now-hr-domain-rules/PRD.md)

- 01 · [표준 코드 정책 검증 경계 구현](now-hr-domain-rules/issues/01-standard-code-policy.md)
- 02 · [메타 검증 레지스트리 구현](now-hr-domain-rules/issues/02-meta-validation-registry.md)
- 03 · [대표 부서 지정 최소 경로 구현](now-hr-domain-rules/issues/03-representative-dept-assign.md)
- 04 · [대표 부서 변경 및 현재 대표 부서 유일성 구현](now-hr-domain-rules/issues/04-representative-dept-change-unique.md)
- 05 · [대표 부서 변경 이력 기록 구현](now-hr-domain-rules/issues/05-representative-dept-history.md)
- 06 · [orgYn=N 기간 모델 생성/수정 검증 구현](now-hr-domain-rules/issues/06-groupuser-period-model.md)
- 07 · [orgYn=N 기간 중복 방지 구현](now-hr-domain-rules/issues/07-groupuser-period-overlap.md)
- 08 · [orgYn=N 관계 종료와 OUT 전환 시 관계 정리 구현](now-hr-domain-rules/issues/08-groupuser-terminate-resigned-cleanup.md)
- 09 · [사용자 상태 전환 정책 레지스트리 구현](now-hr-domain-rules/issues/09-user-transition-registry.md)
- 10 · [EMPLOYEE 입사 확정 전환 구현](now-hr-domain-rules/issues/10-employee-admission-confirm.md)
- 11 · [CONTRACTOR 및 재입사 정책 구현](now-hr-domain-rules/issues/11-contractor-and-rehire-policy.md)
- 12 · [SYSTEM 계정 시스템 부서 가입 구현](now-hr-domain-rules/issues/12-system-account-department.md)
- 13 · [DEPT 계층 fullPath 최종 일관성 구현](now-hr-domain-rules/issues/13-dept-fullpath-eventual-consistency.md)
- 14 · [그룹 삭제/비활성화 정책 구현](now-hr-domain-rules/issues/14-group-lifecycle-policy.md)
- 15 · [GraphQL/API 통합 및 오류 코드 정규화](now-hr-domain-rules/issues/15-graphql-api-error-integration.md)

## CMS 후속 작업

[기능 PRD](cms-v14-followup/PRD.md)

- 01 · [운영 코드 마이그레이션 (`use_yn` → `item_status`, `AbstractEditEntity` → `AbstractEntity` 5종)](cms-v14-followup/issues/01-op-code-migration.md)
- 02 · [GenTest 13개 생성 (cms 도메인)](cms-v14-followup/issues/02-gentest-13tables.md)
- 03 · [ADR 6건 작성 (cms 도메인 결정 회고)](cms-v14-followup/issues/03-adr-6records.md)
- 04 · [`now_cms_cnt_media_ref` entity 현행화](cms-v14-followup/issues/04-media-ref-entity.md)
- 05 · [DB constraint 보강 (다국어 primary + 트리 순환방지)](cms-v14-followup/issues/05-db-constraints.md)

## GraphQL 개선

[기능 PRD](now-cm-graphql-refactoring/PRD.md)

- 01 · [Exception Resolver 재구성 (H-1)](now-cm-graphql-refactoring/issues/01-exception-resolver-rework.md)
- 02 · [이중 HTML 인코딩 버그 수정 (H-2)](now-cm-graphql-refactoring/issues/02-double-html-encoding-fix.md)
- 03 · [GqlSchemaMappingAspect path/권한 캐싱 (H-3 + M-9)](now-cm-graphql-refactoring/issues/03-aspect-performance-cache.md)
- 04 · [graphql-java Deprecated API 제거 (H-4 + M-10)](now-cm-graphql-refactoring/issues/04-graphql-java-api-modernize.md)
- 05 · [GqlBatchLoadHelper 최적화/청킹/동시성 (H-5 + M-8 + M-11)](now-cm-graphql-refactoring/issues/05-batch-load-optimize.md)
- 06 · [매직 스트링 상수화 · 가독성 정리 (M-1 + M-5 + L-1 + L-3 + L-4 + L-5)](now-cm-graphql-refactoring/issues/06-constants-and-readability.md)
- 07 · [Aspect / log 정리 (M-2 + M-3 + M-4)](now-cm-graphql-refactoring/issues/07-aspect-exception-cleanup.md)
- 08 · [Controller / 메시지 / null-safety 정리 (M-6 + M-7 + L-2 + L-6 + L-7)](now-cm-graphql-refactoring/issues/08-controller-and-null-safety.md)

## HTTP 클라이언트 개선

[기능 PRD](now-cm-http-client-refactoring/PRD.md)

- 01 · [[COMMON] now-cm-web-http-client → java.net.http.HttpClient 마이그레이션 (H-1 + H-2 + H-5 + M-8)](now-cm-http-client-refactoring/issues/01-http-client-migration.md)

## 변경 이력과 복원

[기능 PRD](now-share-change-history-rollback/PRD.md)

- 01 · [Issue 01: now-share 변경 이력/롤백 정책 구현](now-share-change-history-rollback/issues/01-implement-change-history-rollback-policy.md)
- 02 · [ISSUE-now-share-01: 변경 이력 canonical 용어 계약 정리](now-share-change-history-rollback/issues/02-history-canonical-contract.md)
- 03 · [ISSUE-now-share-02: 이력 스냅샷 canonical JSON과 checksum 계산](now-share-change-history-rollback/issues/03-history-canonical-snapshot-checksum.md)
- 04 · [ISSUE-now-share-03: 무결성 의심 이력 조회 허용·롤백 금지](now-share-change-history-rollback/issues/04-integrity-suspect-history.md)
- 05 · [ISSUE-now-share-04: 롤백 정책 레지스트리 기본 뼈대](now-share-change-history-rollback/issues/05-rollback-policy-registry.md)
- 06 · [ISSUE-now-share-05: 정책 스냅샷 보존](now-share-change-history-rollback/issues/06-rollback-policy-snapshot.md)
- 07 · [ISSUE-now-share-06: ShareConfig 최신 이력 롤백](now-share-change-history-rollback/issues/07-share-config-latest-rollback.md)
- 08 · [ISSUE-now-share-07: ShareCode 최신 이력 롤백](now-share-change-history-rollback/issues/08-share-code-latest-rollback.md)
- 09 · [ISSUE-now-share-08: soft delete 롤백 충돌 검증](now-share-change-history-rollback/issues/09-soft-delete-rollback-conflict.md)
- 10 · [ISSUE-now-share-09: 롤백 실패 오류 코드와 payload 비노출](now-share-change-history-rollback/issues/10-rollback-error-payload-policy.md)
- 11 · [ISSUE-now-share-10: after-commit 후속 처리 연결](now-share-change-history-rollback/issues/11-after-commit-rollback-followup.md)

## 이벤트 리스너

- 01 · [Issue 01: now-share 도메인 이벤트 리스너 완성](now-share-event-listener-completion/issues/01-complete-now-share-event-listeners.md)
- 02 · [ISSUE-now-share-EV-01: ShareConfigEventListener 빈 등록 및 사소한 보강](now-share-event-listener-completion/issues/02-share-config-listener-bean-registration.md)
- 03 · [ISSUE-now-share-EV-02: ShareGroupEventListener 이벤트 이력 기록 도입](now-share-event-listener-completion/issues/03-share-group-listener-event-history.md)
- 04 · [ISSUE-now-share-EV-03: ShareGroupEventListener 캐시 무효화 및 하위 path 갱신 구현](now-share-event-listener-completion/issues/04-share-group-listener-cache-and-path.md)

[작업 기록](../records/README.md) · [작업 공간](../README.md)
