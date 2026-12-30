# 02: GenTest 13개 생성 (cms 도메인)

Status: ready-for-agent

## Parent

`aiworks/scratch/cms-v14-followup/PRD.md`

## What to build

`docs/db/dbml/cms.dbml` v1.4 의 13개 테이블에 대한 GenTest 를 생성한다. 현재 `AbstractCmsGenTest` 와 `CmsProjectGenTest` 만 존재하고 테이블별 GenTest 는 모두 부재한다. 다른 도메인 패턴(`AmRoleGenTest`, `CorpCompanyGenTest`, `HrUserGenTest` 등)을 따라 13개 테이블에 대해 `{도메인 약어}{테이블 엔티티명}GenTest.java` 형식으로 작성한다.

각 GenTest 안의 `EntityInfo` / `FieldInfo` 선언은 `node scripts/dbml-sync.mjs diff --file cms.dbml` 출력의 매핑 정보를 그대로 활용한다. `AbstractEntity` 상속 컬럼(`item_status` / `delete_user` / `delete_time` / `insert_*` / `update_*`)은 GenTest 에 포함하지 않는다 (정상).

## Acceptance criteria

- [ ] 13개 테이블에 대해 GenTest 작성: `now_cms_cnt` / `now_cms_cnt_rev` / `now_cms_cnt_pub_evt` / `now_cms_route` / `now_cms_preview_token` / `now_cms_cnt_media_ref` / `now_cms_taxon` / `now_cms_cnt_taxon` / `now_cms_webhook` / `now_cms_webhook_event` / `now_cms_content_review` / `now_cms_board` / `now_cms_cnt_board`.
- [ ] 위치: `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/cms/mvc/{테이블별}GenTest.java`.
- [ ] 각 GenTest 가 다른 도메인 패턴(`AmRoleGenTest` 등)과 동일한 `AbstractSourceGenTest` / `AbstractCmsGenTest` 상속 구조 사용.
- [ ] `node scripts/dbml-sync.mjs diff --file cms.dbml --root D:\now_works\now-msa` 실행 시 "no GenTest - create one" 결과 0건.
- [ ] `node scripts/dbml-sync.mjs changed --file cms.dbml --root D:\now_works\now-msa` 실행 시 baseline 대비 변경분 0건 (정상 상태).
- [ ] `:now-cm:now-cm-gen:test --tests 'com.nowone.cm.gen.source.cms.mvc.*'` 통과.

## Blocked by

- `01-op-code-migration.md` (운영 코드의 `useYn`/`itemStatus` 진실이 안정된 후 GenTest 가 이를 정확히 반영)

## Comments
