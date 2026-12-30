# Stage 9 완료보고서 — GraphQL 계약(리비전 필드 노출)

> Issue: [#120](https://github.com/NowOne/now-msa/issues/120) · 브랜치 `local/task120` · Stage 2

## 1. 목표

관리자 화면이 매핑이 가리키는 **지금 수정하는 리비전 내용**을 받을 수 있도록 GraphQL 계약을 확장한다.

## 2. 변경 내용

| 파일 | 변경 |
|---|---|
| `now-mvc-server/now-admin-mvc-server/.../graphqlall/cms/cms.contenttaxon.graphqls` | `type CmsContentTaxon` 에 `cmsContentRevision: CmsContentRevision` 추가 (기존 `cmsContent` 는 유지) |

## 3. 신규 operation 을 추가하지 않은 이유

- 관리자 목록 operation `cmsContent.listWithPageByTaxon` 은 이미 **CmsContentTaxon 어댑터**를 거치므로, Stage 1 어댑터 변경(제목·요약을 리비전 값으로 채움)만으로 목록 semantics 가 리비전 기준으로 정합화된다.
- 동일한 동작을 하는 operation 을 하나 더 두면 공개 API 를 불필요하게 늘리고(D6 파괴 없음 원칙과 반대 방향) 이후 두 operation 이 갈라질 위험이 있다.
- 따라서 **추가 필드만 추가**하고 operation 은 기존 것을 재사용한다. (계획서의 "신규 operation 추가" 예정을 변경 — 본 보고서에 근거 기록)

## 4. 검증

- `:now-mvc-server:now-admin-mvc-server:test --tests *CmsGraphqlSchemaTest*` — CMS SDL 조립 + WebUI 쿼리 검증: PASS
- `:now-cms:now-cms-graphql-service-default-controller:test` — PASS (Stage 1 검증)

## 5. 다음 단계

Stage 3 — 관리자 UI(목록 쿼리·taxon 선택 선행·리비전 제목 컬럼·dist 재생성).
