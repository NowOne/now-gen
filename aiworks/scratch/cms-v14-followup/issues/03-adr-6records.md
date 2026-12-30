# 03: ADR 6건 작성 (cms 도메인 결정 회고)

Status: ready-for-agent

## Parent

`aiworks/scratch/cms-v14-followup/PRD.md`

## What to build

`docs/specs/now-cms/02-PRD.md` §7.6 에서 식별된 6건의 ADR 을 `now-cms/docs/adr/` 위치에 작성한다. v1.4 현행화에서 이미 적용된 핵심 결정들의 회고/문서화이며, 다른 도메인(`docs/adr/0001-now-hr-*.md` 형식)의 ADR 형식을 따른다.

## Acceptance criteria

- [ ] `now-cms/docs/adr/` 디렉토리 생성 + 6개 ADR 파일 작성.
- [ ] **ADR-CMS-001**: `now_cms_cnt_head` 제거 + lifecycle anchor 흡수. 단일 row 가 lifecycle + tenant anchor 의 이중 책임.
- [ ] **ADR-CMS-002**: `pub_status` + `exec_status` 두 축 → 단일 `pub_status` 6단계 통합. 워커 단계까지 단일 컬럼에서 추적.
- [ ] **ADR-CMS-003**: 상태 컬럼 5종 → 4종 정리. `use_yn` 제거, 도메인당 단일 컬럼 (`cnt_status` / `pub_status` / `webhook.status`).
- [ ] **ADR-CMS-004**: `now_cms_taxon` (분류) 와 `now_cms_board` (게시판) 별개 aggregate. 권한/관리자 정책이 게시판에서 독립 발전 가능.
- [ ] **ADR-CMS-005**: `cnt_*` 약어 유지 + GLOSSARY 명문화. 운영 코드/엔티티/리포지토리 마이그레이션 비용 막대.
- [ ] **ADR-CMS-006**: `comp_oid` cross-domain Ref 13개 (FK 미적용). application layer `CorpModelInterService` 검증.
- [ ] 각 ADR 의 형식은 `docs/adr/0001-now-hr-domain-boundaries.md` 와 같은 "Hard to reverse / Surprising without context / Real trade-off" 3요소 검토 + Status / Date / Deciders 섹션 포함.
- [ ] `02-PRD.md` §7.6 의 ADR 후보 표 갱신 (작성 완료 표시).

## Blocked by

None - can start immediately

## Comments
