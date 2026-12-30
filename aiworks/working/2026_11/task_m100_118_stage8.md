# Stage 8 완료보고서 — 서버 도메인(리비전 기준 해석 + rev 갱신)

> Issue: [#120](https://github.com/NowOne/now-msa/issues/120) · 선행 [#118](https://github.com/NowOne/now-msa/issues/118)
> 수행계획서: `aiworks/plans/2026_11/task_m100_118_v3.md` · 구현계획서: `aiworks/plans/2026_11/task_m100_118_impl_v3.md`
> 브랜치: `local/task120` · 위험도 HIGH · 모드 Interactive

## 1. Stage 목표

관리자 taxon 별 콘텐츠 목록이 **매핑 `rev_oid`(지금 수정하는 리비전)** 기준 내용을 보여주고,
콘텐츠가 수정되면 활성 매핑의 `rev_oid` 도 같은 트랜잭션에서 새 작업중 리비전으로 이동한다.

## 2. 변경 내용

### 2.1 DTO (`now-cms-cmm`)

- `CmsContentTaxon.DTO.cmsContentRevision` 추가 — 매핑이 가리키는 리비전 내용.

### 2.2 영속 (`now-cms-persistence`, `now-cms-persistence-jpa`)

| 파일 | 변경 |
|---|---|
| `CmsContentTaxonRepository` | `updateRevOidByCntOid(cntOid, revOid, updateTime)` 선언 |
| `CmsContentTaxonJPARepository` | 활성(ENABLED) 매핑 `rev_oid` 일괄 갱신 JPQL (`@Modifying(flushAutomatically = true)`) |
| `CmsContentTaxonJPAdapterRepository` | `getFetchJoin` 에 `cmsContentRevision` INNER fetch 추가(목록 N+1 방지)<br>`getJoinName` 을 리비전 기준으로 재지정(제목·요약·본문 → `cmsContentRevision`, 상태·유형·작성자 → `cmsContent`)<br>`convertToDTO` 에 리비전 DTO 조립 및 콘텐츠 DTO 의 제목·요약을 **리비전 값 우선**으로 채움<br>`updateRevOidByCntOid` 구현 |

### 2.3 서비스 (`now-cms-service-default`)

- `DefaultCmsContentService.save`(수정 경로): 콘텐츠 저장과 **같은 트랜잭션**에서 활성 매핑 `rev_oid` 를 새 draft 리비전으로 갱신(생성 경로에서는 갱신하지 않음).
- `DefaultCmsContentService` 생성자에 `CmsContentTaxonRepository` 주입(매핑 ↔ 콘텐츠 순환 의존을 피하려고 서비스가 아닌 저장소를 사용).

## 3. 결정 반영 (계획서 대비)

| 결정 | 반영 |
|---|---|
| D1 관리자 = `rev_oid` | 어댑터 `getJoinName`·`convertToDTO` 가 매핑 리비전을 기준으로 제목·요약을 채움 |
| D2 rev 갱신 | `DefaultCmsContentService.save` → `updateRevOidByCntOid` |
| D3 응답 구성 | 매핑 DTO = `cmsContent`(상태·타입) + `cmsContentRevision`(리비전 내용) |
| D5 taxon 선택 선행 | 서버는 `taxonOid` 필수값을 유지(미선택 호출 시 `REQUIRED_ERROR`). 화면 차원에서 조회 차단은 Stage 3 |
| D10 동일 트랜잭션 | 콘텐츠 저장 트랜잭션 안에서 일괄 갱신 수행 |

## 4. 검증

| 대상 | 결과 |
|---|---|
| `:now-cms:now-cms-cmm:test` | PASS |
| `:now-cms:now-cms-persistence-jpa:test` | PASS |
| `:now-cms:now-cms-service-default:test` | PASS (신규 테스트 4건 포함) |
| `:now-cms:now-cms-graphql-service-default-controller:test` | PASS |
| `spotlessCheck` (cmm·persistence·persistence-jpa·service-default) | PASS |

신규 테스트:

- `DefaultCmsContentServiceTest.수정은_활성_분류_매핑의_리비전을_새_작업중_리비전으로_옮긴다`
- `DefaultCmsContentServiceTest.최초_저장은_분류_매핑의_리비전을_옮기지_않는다`
- `DefaultCmsContentTaxonServiceTest.관리자_목록은_매핑의_리비전_내용을_보여준다`
- `DefaultCmsContentTaxonServiceTest.활성_매핑의_리비전을_옮기면_목록도_새_리비전을_따른다`

## 5. 잔여·주의

- **정적 서식 변경**: `spotlessApply` 로 이전 커밋의 서식 위반 파일(`CmsContentTaxonEntity`, `DefaultCmsContentTaxonService`)이 함께 정리되었다.
- `getFetchJoin` 에 `cmsContentRevision` INNER fetch 가 추가되어, 리비전이 없는 매핑 행은 목록에서 제외된다. `rev_oid` 는 NOT NULL FK 이므로 정상 데이터에서는 발생하지 않는다.
- D13(삭제 콘텐츠 상태 구분 표시)과 taxon 선택 선행(미선택 시 조회 안 함)은 화면 단계(Stage 3) 대상.
- 일반 사용자(live_oid) 기준 조회는 D4 에 따라 이번 이슈 범위 밖.

## 6. 다음 단계

Stage 2 — GraphQL 계약(신규 operation · `CmsContentTaxon.cmsContentRevision` SDL 필드). Stage 1 완료 승인을 요청한다.
