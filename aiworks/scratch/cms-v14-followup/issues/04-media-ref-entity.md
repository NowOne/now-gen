# 04: `now_cms_cnt_media_ref` entity 현행화

Status: ready-for-agent

## Parent

`aiworks/scratch/cms-v14-followup/PRD.md`

## What to build

DBML v1.4 에 정의된 `now_cms_cnt_media_ref` 테이블 (14 컬럼, 현행화 미대상) 의 entity / Repository / Service / GraphQL / GenTest 를 작성한다. 본문(`cnt_body`) 내 미디어 참조 위치(`field_key`) 별로 미디어 OID(`media_oid`)를 매핑한다. DBML 표준 컬럼은 이미 적용되어 있으므로 운영 코드만 보강한다.

## Acceptance criteria

- [ ] `CmsContentMediaRefEntity` 작성 (`AbstractEntity` 상속, 7종 표준 컬럼).
- [ ] `CmsContentMediaRefRepository` (interface) + `CmsContentMediaRefJPAdapterRepository` + `CmsContentMediaRefJPARepository` 작성.
- [ ] `CmsContentMediaRefService` (interface) + `DefaultCmsContentMediaRefService` (impl, 트랜잭션 + 이벤트 발행).
- [ ] `CmsContentMediaRefInterService` (다른 도메인 노출 인터페이스) + `DefaultCmsContentMediaRefInterService` (impl).
- [ ] `CmsContentMediaRefGqlService` (interface) + `DefaultCmsContentMediaRefGqlService` (impl) + Query/Mutation Controller + 게이트 패턴.
- [ ] `CmsContentMediaRef` DTO/Input/Event/Id (4종 inner class) in `now-cms-cmm`.
- [ ] GraphQL schema 추가 (`graphqlall/cms/cms.content.media_ref.graphqls`).
- [ ] `CmsContentMediaRefGenTest` 작성 (다른 도메인 패턴 동일).
- [ ] `node scripts/dbml-sync.mjs diff --file cms.dbml` 결과 "without GenTest" 0건.
- [ ] 통합 빌드 + 멀티테넌시 격리 테스트 + 미디어 참조 단위 테스트 통과.

## Blocked by

- `02-gentest-13tables.md` (GenTest 패턴 동일하게 적용)

## Comments
