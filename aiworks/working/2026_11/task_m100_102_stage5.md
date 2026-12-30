# #102 Stage 5 완료 보고서 — 회귀 검증 · GLOSSARY 현행화 · 최종 결과보고서

> Issue: [#102](https://github.com/NowOne/now-msa/issues/102) · 마일스톤 `m100` · 브랜치 `local/task102`
> 커밋: `cc87fe099` (재작업) + Stage 5 문서 커밋
> 승인: 사전 일괄 승인(수행계획서 v1 §4 · v2 개정 반영)

## 1. 단계 목표와 결과

| 목표 | 결과 |
|---|---|
| 회귀 검증 | **266건 통과 / 실패 0 / 오류 0 / 스킵 0** (기준선 265 대비 +1) |
| 관리자 서버 SDL 검증 | 3건 통과 · 1건 실패(실패 사유는 `issue`(#106) 부재 — **#102 범위 밖**) |
| `spotlessCheck` | 변경 모듈 전부 통과 (`spotlessApply` 미실행) |
| `graphify update .` | 실행 (코드 그래프 재구축) |
| `now-cms/GLOSSARY.md` §5.7 현행화 | 완료 (§5.7.3 · §5.7.4 · §5.7.8 신설) |
| 최종 결과보고서 · todos 갱신 | 완료 |

## 2. 설계 재조정(v2) 반영 요약 — 작업지시자 지시

작업지시자 지시("모두 하나의 schema를 선택해서 단일 tenant 처럼 처리 … 최대한 기존 메소드를 이용 … `processChangeParentOrder`, `updateChildrenPath` 등 … 다시 프로그래밍")에 따라 Stage 1~4 산출물을 재작업했다.

1. **단일 tenant 처리**: 서비스·저장소·GraphQL 에서 `comp_oid` 인자·조건·주입을 제거했다. `comp_oid` 컬럼과 DBML 인덱스는 유지되나 쓰기 시 일반 속성으로만 취급한다.
2. **상위 메소드 재사용**:
   - 추가 → base `processAdd` 의 경로·깊이·형제 정렬 계산
   - 이동 → base `processChangeParentOrder` (부모 lock · 순환 거부 · 경로/깊이 재계산 · **자손 `updateChildrenPath` 일괄 갱신**)
   - 상태 전환 → base `processChangeUseYn` (비활성화 시 **자손까지 함께**, 활성화는 부모 활성 확인)
   - `processParentOrder` override 로 이동 시 `sort_order` 만 이동 전 값으로 복원
3. **자손 깊이 상한**: base 갱신 전에 **카운트만** 사전 검증하고, 경로·깊이 재계산은 base SQL 에 위임한다.
4. **base 트리 SQL 지원**: CMS 서버에 `dbquery/db.query.common.xml` · `db.query.h2.xml` 신규(기존 CMS 서버에는 해당 리소스가 없어 base SQL 이 비어 있었다). H2 2.4.240 이 선두 CTE 를 거부하므로 H2 용 SQL 은 `UPDATE ... SET full_path = (WITH RECURSIVE ... SELECT ...)` 형태다.

## 3. 실행한 검증

| 명령 | 종료 코드 | 결과 |
|---|---|---|
| 회귀 5모듈(`cmm`·`persistence-jpa`·`service-default`·`graphql-service-default-controller`·`inter-default`) | 0 | **266건 통과 / 실패 0 / 오류 0 / 스킵 0** (cmm 21 · persistence-jpa 31 · service-default 146 · graphql-controller 58 · inter-default 10) |
| `:now-mvc-server:now-admin-mvc-server:test --tests CmsGraphqlSchemaTest` (minify 5종 `-x` 제외) | 1 | SDL 조립 · WebUI gql 스키마 검증 · 루트 선언 **통과**, `cmsSchema_shouldDeclareContentDomainOperations` 는 `issue`(#106) 부재로 실패. `dist/` 무변경 |
| `spotlessCheck` 7모듈(service·service-default·persistence·persistence-jpa·graphql-service·graphql-service-default·graphql-service-default-controller) | 0 | 통과 |
| `graphify update .` | 0 | 코드 그래프 재구축 완료 |

- 오케스트레이터가 재작업 코드로 **회귀를 독립 재실행**해 확인함(266건/실패 0).
- **AC18 충족**: 관리자 서버 테스트가 요구하는 #78 게시판 operation `connect`/`unlink`/`setPrimary`/`reorder`/`listTree` 5개가 SDL 에 존재한다(잔존 실패는 `issue` 뿐).

## 4. 잔여 위험

| # | 위험 | 대응 |
|---|---|---|
| R1 | base 형제 정렬 +1 처리로 이동 후 형제 `sort_order` 에 빈 구간이 생길 수 있다 | 정렬 순서는 유지된다. 정렬 순번을 촘촘하게 유지해야 하면 별도 보정 필요(#107 화면과 함께 검토) |
| R2 | 기존 기본 게시판이 없는 상태의 서로 다른 대상 동시 `setDefault` 는 완전 직렬화를 보장하지 않는다 | 자기 조정으로 최종 1건을 유지하나, 공통 잠금 앵커 부재로 일시적 2건 가능. 코드 주석에 명시 |
| R3 | 저장소 기존 불일치: 공통 XML 의 자식 카운트 키 `query.cmm.tree.children.status.count` ↔ base 어댑터 기대 키 `query.cmm.tree.self.children.useyn.count` | 게시판 operation 은 해당 메서드를 사용하지 않아 영향 없다. `countSelfAndChildrenUseYn` 사용 시 별도 정합성 확인 필요 |
| R4 | 검증은 **단일 스키마 H2 기준**이다 | 작업지시자 지시로 다중 스키마 고려를 제거했다. 운영 DB 동작 동일성은 단정하지 않는다 |
| R5 | Spring GraphQL 자동 resolver 바인딩(실제 요청 경로)은 컨트롤러 단위 테스트까지만 확인 | 운영 검증(#108) 대상 |
| R6 | `now_cms_board.node_depth` DBML `BIGINT` ↔ `AbstractTreeEntity.nodeDepth` `Integer`, `sort_order` null 허용 | `now-cm` 공통 모듈 갭으로 본 작업 범위 밖 |
| R7 | `getByTenant` 를 SDL 필드로 노출하지 않아 WebUI 의 `getByTenant` 키는 `get` 경로를 사용한다 | 화면 구현(#107)에서 별도 필드가 필요하면 그 이슈에서 다룬다 |

## 5. 다음 단계

최종 결과보고서(`aiworks/report/2026_11/task_m100_102_report.md`)와 todos 갱신 후 **통합(merge·push)과 Issue 종료는 별도 승인 대상**이다.
