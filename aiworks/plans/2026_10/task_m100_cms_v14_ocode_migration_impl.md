# now-cms v1.4 운영 코드 마이그레이션 — 구현 계획서 (Implementation Plan)

> **문서 종류**: 구현 계획서 (Implementation Plan)
> **대상 도메인**: `now-cms`
> **대상 DBML 버전**: v1.4 (2026-10-24 현행화)
> **작업지시자 승인**: 본 문서는 초안이며, 정식 트리거 시 이슈 번호/마일스톤 확정 + 작업지시자 승인 필요.

---

## 1. 목적 및 배경

`docs/db/dbml/cms.dbml` v1.4 (현행화 완료, 2026-10-24) 은 13개 테이블에 대해 다음 5가지 YAGNI 정리를 적용했다.

1. `now_cms_cnt_head` 제거 → `draft_rev_oid` / `live_rev_oid` 를 `now_cms_cnt` 로 통합.
2. `now_cms_cnt_pub_evt.pub_status` + `exec_status` 두 축 → 단일 `pub_status` 6단계로 통합.
3. 상태 컬럼 5종 → 4종 정리 (행 lifecycle + 도메인 워크플로우).
4. 모든 FK Ref 의 `cnt_oid` → `now_cms_cnt.oid` 로 단일화.
5. `comp_oid` cross-domain Ref 13개로 축소.

DBML 진실은 정리되었으나 **운영 코드(Entity/DTO/Service/Listener/Worker)** 는 구 모델에 머물러 있다. 본 구현 계획서는 운영 코드를 v1.4 진실에 맞춰 정렬하기 위한 단계별 작업을 정의한다.

---

## 2. 범위 (Scope)

### 2.1 In-Scope

| 작업 | 대상 | 산출물 |
| --- | --- | --- |
| DTO `useYn` 제거 | `now-cms-cmm/dto/*.java` 12종 DTO | DTO 필드 제거 + 영향 메서드 시그니처 갱신 |
| Entity `useYn` 제거 + `item_status` 매핑 | `now-cms-persistence-jpa/entity/*.java` 12종 | `@Enumerated(EnumType.STRING)` `item_status` 필드 추가, `useYn` 제거 |
| `AbstractEditEntity` → `AbstractEntity` 승격 | 5종 Entity (cnt/rev/pub_evt/route/review) | 상속 베이스 교체 + 7종 컬럼 일관성 |
| Service `useYn='Y'` → `itemStatus=ENABLED` | `now-cms-service-default/**/*.java` | 비즈니스 로직 갱신 |
| Worker cleanup 쿼리 | `CmsPreviewTokenCleanupWorker` | cleanup 조건 `use_yn='N' AND expire_time<=now` → `item_status='ENABLED' AND expire_time<=now` |
| Listener 일관성 | `CmsWebhookEventListener` 외 5종 | `useYn` 참조 일괄 제거 |
| DBML v1.4 외 변경 없음 | (별도 트리거) | 본 작업은 코드만 |

### 2.2 Out-of-Scope (별도 트리거)

- `now_cms_cnt_media_ref` entity 구현 — 표준 컬럼 적용은 완료, entity 구현만 후속.
- 다국어 primary DB constraint 추가.
- `now_cms_board` 권한 컬럼 + `now-am` 연동.
- GraphQL Subscription / RSocket 실시간 발행 알림.
- DBMS 마이그레이션 스크립트 (DBA 책임).

---

## 3. 영향받는 모듈/파일

| 모듈 | 변경 범위 |
| --- | --- |
| `now-cms-cmm` | 12종 DTO `useYn` 필드 제거 |
| `now-cms-persistence-jpa` | 12종 Entity — `useYn` 제거 + `item_status` 매핑 + `AbstractEntity` 승격 |
| `now-cms-persistence` | Repository 인터페이스 시그니처 (`isUse()` 등) |
| `now-cms-service-default` | Service 구현체 12종 + 3종 Worker + 5종 Listener |
| `now-cms-graphql-service-default` | GraphQL 응답 매핑 (`useYn` 노출 제거) |
| `now-cms-inter-default` | InterService 응답 매핑 |
| (공통) `now-cm` | `AbstractEditEntity` deprecation 정책 검토 |

---

## 4. 단계별 계획 (6단계)

| 단계 | 작업 | 산출물 | 의존 |
| ---: | --- | --- | --- |
| 1 | `now-cms-cmm` 12종 DTO `useYn` 필드 제거 + 영향 inner class 정리 | DTO 컴파일 통과 | - |
| 2 | `now-cms-persistence-jpa` 12종 Entity: `useYn` 제거 + `item_status` 매핑 + 5종 `AbstractEntity` 승격 | Entity 컴파일 통과 + `@Enumerated` 검증 | 1 |
| 3 | `now-cms-persistence` Repository 인터페이스 시그니처 (`isUse()` 등) 갱신 | Repository 컴파일 통과 | 2 |
| 4 | `now-cms-service-default` 12종 Service + 3종 Worker + 5종 Listener 의 `useYn` 참조 일괄 제거 | Service 컴파일 통과 + 단위 테스트 통과 | 3 |
| 5 | `now-cms-graphql-service-default` + `now-cms-inter-default` 응답 매핑 (`useYn` 노출 제거) | GraphQL schema/스키마 정합성 | 4 |
| 6 | 통합 검증 (전체 빌드 + `@SpringBootTest` + 멀티테넌시 격리 테스트) | `./gradlew :now-cms:now-cms-webmvc-server:build` 통과 | 5 |

---

## 5. 위험 및 완화

| 위험 | 완화 |
| --- | --- |
| 운영 코드의 `useYn` 참조 누락 (4단계) | `grep -r "useYn" now-cms/` 로 누락 검출. 빌드 실패 + 누락 경고. |
| DTO 변경에 따른 GraphQL 스키마 호환성 | GraphQL schema introspection 테스트로 기존 클라이언트 호출 회귀 확인. |
| `AbstractEditEntity` 승격 시 7종 컬럼 사용 검증 | Entity 단위 테스트로 `insert_user`/`update_user`/`item_status`/`delete_*` 모두 매핑 확인. |
| `CmsContentHead` 제거에 따른 외부 API 회귀 | `Cms*InterService` 의 `headOid` 파라미터 제거 + 호출자 (다른 도메인) 마이그레이션 동시 진행. |
| Worker 의 `useYn` 조건 누락 시 cleanup 누락/과다 | cleanup 전후 row count 검증 + 단위 테스트로 SCHEDULED→FAILED row 정확히 처리 확인. |

---

## 6. 검증 계획

| 검증 | 명령/방법 |
| --- | --- |
| 빌드 | `./gradlew :now-cms:build` |
| 컴파일 | `./gradlew :now-cms:now-cms-cmm:compileJava` 등 단계별 |
| 단위 테스트 | `./gradlew :now-cms:test` |
| 통합 테스트 | `./gradlew :now-cms:now-cms-webmvc-server:bootRun` + GraphQL smoke test |
| 멀티테넌시 격리 | `comp_oid` 누락 시 0 row 반환 검증 (NFR-CMS-002) |
| 상태 전이 | `cnt_status` (DRAFT→REVIEW→PUBLISHED→ARCHIVED) + `pub_status` (SCHEDULED→RUNNING→PUBLISHED/FAILED) 시나리오 단위 테스트 |

---

## 7. 완료 기준 (Definition of Done)

- 13개 DBML 테이블 전부 운영 코드와 일치.
- `grep -r "useYn" now-cms/` 결과 0건.
- `grep -r "AbstractEditEntity" now-cms/` 결과 0건 (또는 의도적 사용 코멘트).
- `./gradlew :now-cms:build` 통과.
- GraphQL schema introspection 회귀 없음.
- `Cms*InterService` 7종 인터페이스의 `headOid` 파라미터 제거 (v1.4 head 흡수 반영).
- 멀티테넌시 격리 테스트 통과.

---

## 8. 후속 작업

- `now_cms_cnt_media_ref` entity 구현 (별도 트리거).
- 다국어 primary DB constraint 추가 검토.
- `now_cms_board` 권한 정책 + `now-am` 연동.
- GraphQL Subscription / RSocket 실시간 발행 알림.

---

## 9. 참고 문서

- [`docs/db/dbml/cms.dbml`](../../../docs/db/dbml/cms.dbml) v1.4 — **SSOT**
- [`docs/specs/now-cms/GLOSSARY.md`](../../../docs/specs/now-cms/GLOSSARY.md) §3.6 (상태 enum), §4 (약어)
- [`docs/specs/now-cms/03-Architecture.md`](../../../docs/specs/now-cms/03-Architecture.md) §2.5 (AD-CMS 결정), §7.4 (상태 정책)
- [`docs/specs/now-cms/04-Database-Design.md`](../../../docs/specs/now-cms/04-Database-Design.md) §5.4 (Entity 상속 베이스)
- [`now-cms/GLOSSARY.md`](../../../now-cms/GLOSSARY.md) §10 (OQ-CMS-004, OQ-CMS-005)
