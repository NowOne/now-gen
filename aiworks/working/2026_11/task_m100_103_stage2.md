# #103 Stage 2 완료보고서 — 콘텐츠-분류 매핑 서비스

- Issue: [#103](https://github.com/NowOne/now-msa/issues/103) / 마일스톤 `V1.0.0` (= `m100`)
- 브랜치: `local/task103` (기준 `8ddbe9e26` = `local/devel`)
- 수행계획서: [task_m100_103.md](../../plans/2026_11/task_m100_103.md) v1 (승인 완료 2026-11-09)
- 구현계획서: [task_m100_103_impl.md](../../plans/2026_11/task_m100_103_impl.md) v1 (승인 완료 2026-11-09)
- 단계: Stage 2 / 4
- 상태: **구현·검증 완료 · 승인 대기**

## 1. 이번 단계의 결과

`now_cms_cnt_taxon` 매핑에 **리비전 귀속 규칙**과 **멱등 연결·해제·정렬**을 구현했다. 게시판 매핑(`DefaultCmsContentBoardService`)을 모델로 삼아 계약·이벤트·오류 코드 체계를 맞췄다.

- **리비전 귀속 검증** — `rev_oid` 는 해당 콘텐츠의 실제 리비전이어야 한다. 부재는 `DATA_NOT_FOUND`, 다른 콘텐츠의 리비전은 `ACCESS_DENIED`
- **멱등 연결** — 활성 중복은 `ALREADY_REGISTERED_VALUE`, `DISABLED` 행은 같은 행을 재활성화
- **물리 삭제 없는 해제** — `item_status='DISABLED'` 전환
- **결정적 정렬** — `sort_order` → `insert_time` → `oid` 오름차순
- **재작성 비발생** — 분류·매핑 변경이 `live_rev_oid`·`cnt_status`·리비전 수를 바꾸지 않음을 검증

## 2. 변경 파일

| 파일 | 변경 내용 |
| --- | --- |
| `now-cms/now-cms-persistence/.../CmsContentTaxonRepository.java` | `findByCntOidAndRevOidAndTaxonOid` · `findByCntOidAndRevOid` · `findActiveByTaxonOid` 선언 |
| `now-cms/now-cms-persistence-jpa/.../entity/CmsContentTaxonEntity.java` | DBML 인덱스 3종 `@Index` 선언 반영 |
| `now-cms/now-cms-persistence-jpa/.../repository/CmsContentTaxonJPARepository.java` | 조합 조회 · 콘텐츠·리비전 범위 조회 · 분류 활성 조회 쿼리 3종 추가 |
| `now-cms/now-cms-persistence-jpa/.../CmsContentTaxonJPAdapterRepository.java` | 위 쿼리 어댑터 구현 |
| `now-cms/now-cms-service/.../CmsContentTaxonService.java` | `connect` · `unlink` · `reorder` · `listByTaxon` 선언 |
| `now-cms/now-cms-service-default/.../util/CmsContentTaxonGuard.java` | **신규** — 필수 식별자·정렬 값 검증 |
| `now-cms/now-cms-service-default/.../impl/DefaultCmsContentTaxonService.java` | 매핑 도메인 operation 구현. `add`·`edit`·`remove` 는 도메인 operation 으로 위임 |
| `now-cms/now-cms-service-default/src/test/.../DefaultCmsContentTaxonServiceTest.java` | **신규** 11건 |

## 3. 설계 결정 반영

| # | 반영 내용 |
| --- | --- |
| D8 | 리비전 귀속 검증 — 콘텐츠 잠금(`getForUpdate`) → 리비전 조회 → `cnt_oid` 일치 확인 → 분류 검증 순서. 리비전 부재 `DATA_NOT_FOUND`, 불일치 `ACCESS_DENIED` |
| D9 | 활성 중복 `ALREADY_REGISTERED_VALUE`, `DISABLED` 행 재활성화(멱등 connect), 해제는 `DISABLED` 전환, `sort_order` 결정적 정렬 |
| D10 | 매핑 쓰기는 `now_cms_cnt_taxon` 만 변경. `live_rev_oid`·`cnt_status` 를 읽거나 쓰지 않음 — 테스트로 재조회 확인 |
| D11 | 단일 tenant — `comp_oid` 는 저장 속성으로만 취급하고 조회 조건에 쓰지 않음. `comp_oid` 미지정 시 콘텐츠 값을 복사 |
| D14 | `CmsContentTaxonGuard` 규칙 계층 신설 |
| D12 (GraphQL) | **미착수** — Stage 3 |

## 4. 검증 결과

| 명령 | 결과 | 근거 |
| --- | --- | --- |
| `./gradlew :now-cms:now-cms-cmm:test` | **PASS** | 28건 / 실패 0 |
| `./gradlew :now-cms:now-cms-persistence-jpa:test` | **PASS** | 33건 / 실패 0 |
| `./gradlew :now-cms:now-cms-service-default:test` | **PASS** | 172건 / 실패 0 (기존 161 + 신규 11) |
| `./gradlew :now-cms:now-cms-graphql-service-default:test` | **PASS** | 3건 / 실패 0 |
| `./gradlew :now-cms:now-cms-graphql-service-default-controller:test` | **PASS** | 58건 / 실패 0 |
| `spotlessApply` | **PASS** | 포맷 위반 0. 범위 밖 파일 변경 없음 |

**회귀 합계: 294건 / 실패 0** (Stage 1 시점 283건 + 신규 11건)

### 4.1 수락 조건 대응 (Stage 2 담당분)

| 수락 조건 | 상태 | 증거 |
| --- | --- | --- |
| 8 매핑이 실제 리비전에 귀속 | **충족** | `DefaultCmsContentTaxonServiceTest` — 부재 리비전 `DATA_NOT_FOUND`, 다른 콘텐츠 리비전 `ACCESS_DENIED`, 정상 연결 성공 확인 |
| 9 중복 거부·멱등 재연결 | **충족** | 같은 테스트 — 활성 중복 `ALREADY_REGISTERED_VALUE`, 해제 후 재연결이 **같은 OID** 를 재사용하고 `ENABLED` 로 복구됨을 확인. 해제 후 재연결이 신규 행을 만들지 않음을 OID 동일성으로 증명 |
| 10 매핑 정렬 결정성 | **충족** | 같은 테스트 — `reorder` 반영 후 조회 결과가 저장 값과 일치, `listByTaxon` 이 정렬 값·등록 시각·OID 순으로 반환 |
| 11 재작성 비발생 | **충족** | 같은 테스트 — 연결·해제 후 `live_rev_oid`·`cnt_status` 불변, 리비전 수 불변을 재조회로 확인 |
| 1 DBML ↔ 엔티티 정합 (매핑 측) | **충족** | `CmsContentTaxonEntity` 인덱스 3종 반영. H2 DDL 은 Stage 4 최종 검증에서 재확인 |
| 13 계층 계약 일치 (서비스·저장소) | **충족** | 서비스·저장소 선언과 구현 1:1. GraphQL 계약은 Stage 3 |
| 14 회귀 없음 | **충족 (Stage 2 범위)** | 294건 / 실패 0 |

## 5. 위험 · 미해결 · 잔여 위험

1. **매핑 동시 중복은 방어 불가** — DBML 에 `(comp_oid, cnt_oid, rev_oid, taxon_oid)` UNIQUE 가 없어 동시 `connect` 요청이 모두 통과할 수 있다. (D9, §14 계약 공백). 최종 보고서 잔여 위험으로 기록한다.
2. **`comp_oid` 는 스코핑에 쓰지 않는다** — D11(단일 tenant)의 필연적 결과. `findByCntOidAndRevOidAndTaxonOid` 는 `comp_oid` 조건이 없다.
3. **`now_cms_cnt_taxon` 인덱스가 H2 DDL 에서 실제 생성되는지는 Stage 4 최종 검증에서 확인한다** — Stage 2 에서는 엔티티 선언만 반영했고 별도 DDL 테스트를 추가하지 않았다(Stage 1 의 `CmsTaxonConstraintTest` 는 분류 트리 측이다).
4. **브라우저 E2E 미실행** — 관리자 서버 테스트까지만 수행했다.
5. **그래프QL 미연결** — SDL·컨트롤러에 아직 `connect`·`unlink`·`reorder`·`listByTaxon` 이 없다. Stage 3 에서 연결한다.

## 6. Stage 3 로의 진입 조건

- [x] Stage 2 승인 범위의 파일만 변경했다
- [x] 관련 모듈 `compileJava` 통과
- [x] 관련 모듈 테스트 294건 통과 · 실패 0
- [x] `spotlessCheck` 통과
- [x] 금지 명령 미실행
- [ ] **작업지시자의 Stage 2 승인** ← 현재 대기 중

Stage 3 는 GraphQL 계약(SDL·gql 서비스·컨트롤러)과 UI 쿼리 등록을 구현하며, 구현계획서 §5 의 파일·규칙을 따른다.

## 7. 이번 단계 커밋

- (커밋은 Stage 2 승인 후 수행한다)
