# 05: DB constraint 보강 (다국어 primary + 트리 순환방지)

Status: ready-for-agent

## Parent

`aiworks/scratch/cms-v14-followup/PRD.md`

## What to build

DBML v1.4 에서 application layer 검증으로 남겨둔 두 가지 제약을 DB constraint 로 보강해 운영 부담을 해소한다.

1. **다국어 primary 결정성**: `now_cms_route` 에서 같은 `(comp_oid, cnt_oid, cnt_locale)` 내에서 `primary_yn='Y'` 가 1건임을 강제. PostgreSQL `EXCLUDE` 또는 partial unique index 활용 검토.
2. **트리 순환 참조 방지**: `now_cms_taxon.parent_oid` / `now_cms_board.parent_oid` 의 자기참조 트리에서 순환 참조 방지. PostgreSQL 의 경우 `EXCLUDE USING gist (parent_oid WITH =, oid WITH =) WHERE parent_oid IS NOT NULL` 형태 또는 trigger 방식.

## Acceptance criteria

- [ ] `docs/db/dbml/cms.dbml` 에 두 가지 제약 조건 추가 (DBML syntax 검토 후).
- [ ] **다국어 primary 결정성**: 동일 `(comp_oid, cnt_oid, cnt_locale)` 내 `primary_yn='Y'` 2건 이상 insert 시 DB reject.
- [ ] **다국어 primary 마이그레이션**: 기존 primary 2건 row 가 있다면 운영 정리 정책 (어느 한 건을 primary 로 강제) + 마이그레이션 스크립트.
- [ ] **트리 순환방지 (taxon)**: 순환 참조 (자기 자신을 부모 지정 또는 후손을 부모 지정) 시 DB reject.
- [ ] **트리 순환방지 (board)**: 동일 검증.
- [ ] application layer 의 기존 순환방지 검증 로직 제거 또는 DB constraint 실패 시 fallback 정책 명문화.
- [ ] DB 마이그레이션 스크립트 작성 (PostgreSQL + H2 모드 분기 검토).
- [ ] 멀티테넌시 격리 테스트 + 제약 위반 시 통합 테스트 통과.

## Blocked by

None - can start immediately (단, ADR-CMS-006 의 cross-domain Ref 정책과 정합성 검토 후 진행 권장)

## Comments
