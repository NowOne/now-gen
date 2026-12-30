# PRD: now-cms v1.4 현행화 후속 작업

## 문제 정의

`docs/db/dbml/cms.dbml` v1.4 (2026-10-24 현행화) 는 13개 테이블에 대해 다음 5가지 YAGNI 정리를 적용해 진실을 정리했다.

1. `now_cms_cnt_head` 제거 → `draft_rev_oid`/`live_rev_oid` 를 `now_cms_cnt` 로 통합.
2. `now_cms_cnt_pub_evt.pub_status` + `exec_status` 두 축 → 단일 `pub_status` 6단계로 통합.
3. 상태 컬럼 5종 → 4종 정리 (행 lifecycle + 도메인 워크플로우).
4. 모든 FK Ref 의 `cnt_oid` → `now_cms_cnt.oid` 로 단일화.
5. `comp_oid` cross-domain Ref 13개로 축소.

DBML 진실은 정리되었으나 운영 코드(DTO/Entity/Service/Worker/Listener)는 구 모델에 머물러 있고, 13개 테이블 모두 GenTest 가 누락된 상태다. 또한 v1.4 의 핵심 결정이 ADR 로 기록되지 않았다.

## 해결 방안

DBML 진실과 운영 코드를 정렬하기 위해 wide refactor 패턴(expand–contract) 으로 점진적 마이그레이션을 수행한다. 동시에 GenTest 생성, ADR 작성, 현행화 미완료 항목(`now_cms_cnt_media_ref`) 처리, DB constraint 보강을 별도 트리거로 진행한다.

> 상세 진실: [`docs/specs/now-cms/02-PRD.md`](../../../docs/specs/now-cms/02-PRD.md) §7, [`docs/specs/now-cms/03-Architecture.md`](../../../docs/specs/now-cms/03-Architecture.md) v1.4, [`docs/specs/now-cms/04-Database-Design.md`](../../../docs/specs/now-cms/04-Database-Design.md) v1.4, [`docs/db/dbml/cms.dbml`](../../../docs/db/dbml/cms.dbml) v1.4, [`now-cms/GLOSSARY.md`](../../../now-cms/GLOSSARY.md) §10 (OQ-CMS-001~007).

## 구현 목표

1. 운영 코드의 `use_yn` 참조를 `item_status` 로 일괄 치환 (DTO / Entity / Service / Worker / Listener).
2. `AbstractEditEntity` 상속 5종 Entity 를 `AbstractEntity` 로 승격해 7종 표준 컬럼 일관성 확보.
3. cms 도메인 13개 테이블의 GenTest 를 생성해 DBML 진실과 자동화 도구 동기화.
4. v1.4 핵심 결정(head+cnt 통합, pub_status 단일축, 상태 4종, taxon/board 분리 등) 을 ADR 로 기록.
5. `now_cms_cnt_media_ref` entity 현행화로 콘텐츠-미디어 참조 운영화.
6. 다국어 primary 결정성과 트리 순환 참조를 DB constraint 로 보강.

## 에픽/목표 개요

| ID | 작업 | 등급 | blocker |
| --- | --- | --- | --- |
| 01 | 운영 코드 마이그레이션 (`use_yn` → `item_status`, `AbstractEditEntity` → `AbstractEntity` 5종) | Must | None |
| 02 | GenTest 13개 생성 (cms 도메인, dbml-gen 활용) | Must | 01 |
| 03 | ADR 6건 작성 (cms 도메인 결정 회고) | Should | None |
| 04 | `now_cms_cnt_media_ref` entity 현행화 | Should | 02 |
| 05 | DB constraint 보강 (다국어 primary + 트리 순환방지) | Could | None |

## 비범위 (Out of Scope)

- DB 마이그레이션 스크립트 자체 작성 (DBA 책임).
- `now_cms_board` 권한 정책 (`read_role_oid`/`write_role_oid`) + `now-am` 연동 (별도 트리거).
- GraphQL Subscription / RSocket 실시간 발행 알림 (별도 트리거).
- 다른 도메인(`now-corp`/`now-hr`/`now-flm`) 의 스키마 변경.
