# CMS 콘텐츠 미디어 참조 구현 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#80](https://github.com/NowOne/now-msa/issues/80) `[CMS] 콘텐츠 미디어 참조 구현`
- 브랜치: `local/task80`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_80.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_80_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_80_stage1.md`

## 2. 목표와 결과

본문 리비전에 포함된 외부 미디어(now-flm) 참조를 구조화하여 저장하고, 참조 안정성과 정렬 순서를 보장하는 것이 목표였다.

최종적으로 다음 동작이 구현되었다.

1. `now_cms_cnt_media_ref`의 생성/수정/비활성화/목록/조회가 제공된다.
2. `rev_oid`, `field_key`, `media_oid`, `sort_order`가 검증된다.
3. 미디어 소유권/tenant 경계와 now-flm 연동 방식이 확정되었다.
4. 본문 필드와 미디어 참조의 일관성이 검증된다.
5. 미사용 미디어 정리 전략이 정의되었다.

**시작 시점 대비**: 스캐폴딩(엔티티·SPI·서비스·GraphQL·REST 뼈대)만 존재하고 도메인 규칙은 없었으며, GraphQL 스키마 타입 자체가 없었다. 이번 이슈에서 도메인 규칙·검증·공개 계약을 전부 구현했다.

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| 미디어 참조가 특정 콘텐츠 리비전에 귀속된다 | 완료 | `rev_oid`는 해당 콘텐츠의 실제 리비전이어야 함(존재·tenant·콘텐츠 일치 검증). `edit`에서 `cnt_oid`/`rev_oid` 변경은 `INVALID_STATUS`로 거부. 서비스 테스트 `add_shouldRejectMissingRevision`, `add_shouldRejectRevisionOfOtherContent`, `edit_shouldRejectCntOidChange`, `edit_shouldRejectRevOidChange` |
| 정렬 순서와 필드 위치가 보존된다 | 완료 | 같은 `(cnt_oid, rev_oid, field_key)` 안에서 `sort_order` 순서가 조회 시 유지. 정렬 기준 `sort_order → insert_time → oid` 결정적. persistence 테스트 `listByField_shouldOrderBySortOrder`, `listByField_shouldReturnOnlyMatchingField` |
| 존재하지 않는/다른 tenant 미디어 참조가 거부된다 | 완료 | `FlmMediaValidator`가 `FlmFile.DTO.getCompOid()`로 소유 tenant 비교. 서비스 테스트 `add_shouldRejectMissingMedia`, `add_shouldRejectTenantMismatchContent`; 어댑터 테스트 `exists_shouldReturnFalseForOtherTenant`, `exists_shouldReturnFalseForMissingFile` |
| GraphQL/InterService 조회 계약이 구현된다 | 완료 | GraphQL query 5종·mutation 3종 + 스키마 타입 5종 신설. InterService capability 4종. REST endpoint 8쌍. 컨트롤러/인터 위임 테스트 |

**공통 완료 조건**

- [x] DBML과 엔티티/필드/PK/null/default/index/FK 대응 확인 — `now_cms_cnt_media_ref` INDEX 3종을 엔티티에 처음 반영
- [x] `cmm` → `persistence` → `service` → `service-default` 계층 계약 일치 — SPI 8종, 서비스 operation 10종
- [x] `inter`, GraphQL, REST/WebMVC 계약과 구현 일치 — InterService 4종, GraphQL 8종, REST 8쌍
- [x] 정상 테스트와 통합 검증 경로 구축 — 단위 40건 + 통합 11건 + 컨트롤러 9건 + 어댑터 8건
- [x] 수행계획서 → 승인 → 구현계획서 → 승인 → 단계별 구현·보고 순서 준수

## 4. 확정된 정책

### 4.1 참조 단위

`now_cms_cnt_media_ref` 한 행 = **특정 리비전의 특정 필드에 놓인 외부 미디어 한 건**.

| 컬럼 | 의미 |
| --- | --- |
| `cnt_oid` | 콘텐츠 OID (NOT NULL) |
| `rev_oid` | 해당 콘텐츠의 실제 리비전 OID (NOT NULL) |
| `field_key` | 본문 내 미디어 위치 (NOT NULL, ≤ 100자, 자유 형식 허용) |
| `media_oid` | `now-flm` 파일 OID (NOT NULL, ≤ 50자) |
| `sort_order` | 같은 필드 안에서의 정렬 순서 (default 0, 음수 불가) |

- `field_key`는 자유 형식을 허용한다. `body_format`이 `HTML / MARKDOWN / JSON` 3종이므로 포맷마다 필드 키 규칙이 달라질 수 있다. 강한 정규식은 미결정(§15 질문 17번).

### 4.2 참조 안정성 — 리비전 불변성

- `now_cms_cnt_rev`는 append-only 리비전이다.
- **`cnt_oid`와 `rev_oid`는 수정할 수 없다.** `edit`에서 변경 시 `INVALID_STATUS`.
  - 근거: 발행된 리비전의 미디어 참조를 뒤엎으면 과거 발행본의 재현이 깨진다.
  - 변경 가능: `field_key`, `media_oid`, `sort_order`.
  - 새 리비전으로 참조를 옮기는 것은 **새 행 생성**으로 처리.

### 4.3 정렬과 중복 방지

- 정렬 기준: `sort_order` → `insert_time` → `oid`. (게시판 매핑과 동일한 결정적 규칙)
- 중복 판정 조합: `(comp_oid, cnt_oid, rev_oid, field_key, media_oid)`. **`sort_order`는 포함하지 않는다.**
  - 같은 미디어를 같은 필드에 두 번 참조하는 것은 의미가 없다.
  - 같은 미디어가 다른 필드에 있는 것은 허용한다.
- DBML에 UNIQUE 제약이 없어 **서비스 사전 검사(`existsByRef`)만 방어선**이다. 동시 요청 한계는 §15 질문 16번.

### 4.4 비활성화와 재연결

- `item_status='DISABLED'` 전환(물리 삭제 아님). 게시판·분류 매핑과 동일한 일관성.
- 재연결은 동일 조합의 비활성 행을 **재활성화**(idempotent connect).
- 비활성 행이 여러 개일 수 있어(UNIQUE 부재) **`insert_time` 최신 행 1건만 재활성화**한다.

### 4.5 now-flm 연동 방식 — CMS 소유 검증 포트

- **CMS는 `now-flm`에 직접 의존하지 않는다.**
  - `now-cms-service`에 CMS 소유 포트 `CmsMediaValidator` 정의 (`exists`, `findOwnerCompOid`).
  - 실제 flm 연동은 실행 모듈(`now-cms-webmvc-server`)의 `FlmMediaValidator` 어댑터가 담당.
  - `now-cms-service-default`는 포트만 알며 flm 구현을 알지 않는다. (GLOSSARY.md §7 레이어 책임 유지)
- `FlmFileInterService.getFile(fileOid)`는 **tenant 범위가 없는 조회**다. 어댑터는 `FlmFile.DTO.getCompOid()`(`CmmDTO.DTO` 상속 필드)로 소유 tenant를 CMS tenant와 비교한다.
  - 소유 tenant를 확인할 수 없으면 통과시키지 않는다.
- **검증 강도**: 포트가 제공되면 존재·tenant 일치를 강제, 없으면(단독 CMS 서버) 생략.

### 4.6 본문 필드와 참조의 일관성

- `field_key='og_image'`이면 리비전의 `og_image_media_oid`와 일치해야 한다. 불일치·스냅샷 부재 모두 `DATA_VALIDATE_ERROR`.
  - `og_image_media_oid`는 리비전 스냅샷이므로 어긋나면 발행본 OG 이미지와 참조 목록이 달라진다.
- `og_image`이 아닌 필드에서 동일 미디어를 쓰는 것은 허용.
- **본문 문자열 등재 여부는 검증하지 않는다.** `body_format` 3종이라 포맷별 해석기가 필요하며, 파싱 실패를 등록 API에서 걸면 저장이 불가능해진다. §15 질문 18번.

### 4.7 미사용 미디어 정리 전략

- **정리 작업을 수행하지 않는다.** CMS가 주기적으로 삭제를 실행하면 CMS가 `now-flm`의 소유권을 침범한다.
- 대신 **읽기 전용 조회 계약** `listByMedia(compOid, mediaOid)`를 제공한다.
- 실제 정리는 `now-flm` 소유의 미디어 삭제 정책과 함께 결정해야 한다. §15 질문 6번 확장.

## 5. 주요 변경

### 5.1 CMM / Service 계약

- `CmsConst.MediaRef` — 길이 상수, OG 이미지 필드 키
- `CmsMediaValidator`(신규) — CMS 소유 미디어 검증 포트
- `CmsContentMediaRefService` — operation 10종

### 5.2 Persistence

- `CmsContentMediaRefRepository` — SPI 8종
- `CmsContentMediaRefEntity` — DBML 인덱스 3종 반영 (신규)
- `CmsContentMediaRefJPARepository` — 쿼리 7종 (row lock·tenant 조건·결정적 정렬)
- `CmsContentMediaRefJPAdapterRepository` — SPI 8종 구현
- `CmsContentMediaRefRestRepository` / Controller — endpoint 8쌍

### 5.3 Service

- `DefaultCmsContentMediaRefService` — `add` 9단계 검증 체인, `edit`의 rev/cnt 변경 거부, `disable`/`enable`/`reorder`, `ObjectProvider` 기반 포트 판정

### 5.4 API

- GraphQL: `CmsContentMediaRefQuery`(5종), `CmsContentMediaRefMutation`(3종), 스키마 타입 5종 신설
- GraphQL controller: tenant을 로그인 사용자 정보로 서버 소유 값 주입
- InterService: `listMediaRefs`, `listMediaRefsByRevision`, `listMediaRefsByField`, `listMediaRefsByMedia`
- `FlmMediaValidator` — 실행 모듈의 flm 어댑터

### 5.5 문서

- `now-cms/GLOSSARY.md` §5.9 신설 (5.9.1~5.9.8)
- `now-cms/GLOSSARY.md` §8 외부 도메인 의존성 갱신
- `now-cms/GLOSSARY.md` §13.2 검증 표 `Media Reference` 행 보강
- `now-cms/GLOSSARY.md` §15 질문 6번 확장, 16~20번 신규 등록

## 6. 검증 결과

### 6.1 컴파일

`now-cms`의 cmm, service, service-default, persistence, persistence-jpa, persistence-rest, persistence-rest-controller, inter, inter-default, graphql-service, graphql-service-default, graphql-service-default-controller, webmvc-server 모듈 `compileJava` 성공. (`now-flm` inter/inter-default 연쇄 포함)

### 6.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `DefaultCmsContentMediaRefServiceTest` | 40 tests 성공 |
| `CmsContentMediaRefPersistenceTest` | 11 tests 성공 |
| `CmsContentMediaRefGqlControllerTest` | 9 tests 성공 |
| `FlmMediaValidatorTest` | 8 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 23 tests 성공 (기존 19 + 미디어 4) |
| `CmsTaxonPathTest` (#79 회귀) | 15 |
| `DefaultCmsTaxonServiceTest` (#79 회귀) | 34 |
| `DefaultCmsContentTaxonServiceTest` (#79 회귀) | 21 |
| `CmsTaxonPersistenceTest` (#79 회귀) | 16 |
| `CmsTaxonGqlControllerTest` (#79 회귀) | 17 |
| `CmsBoardPathTest` (#78 회귀) | 28 |
| `DefaultCmsBoardServiceTest` (#78 회귀) | 34 |
| `DefaultCmsContentBoardServiceTest` (#78 회귀) | 24 |
| `CmsBoardPersistenceTest` (#78 회귀) | 21 |
| `CmsBoardGqlControllerTest` (#78 회귀) | 18 |
| `CmsRoutePathTest` (#76 회귀) | 18 |
| `DefaultCmsRouteServiceTest` (#76 회귀) | 34 |
| `CmsRoutePersistenceTest` (#76 회귀) | 10 |
| `CmsRouteGqlControllerTest` (#76 회귀) | 7 |
| `CmsContentPubEventWorkerTest` (#77 회귀) | 8 |
| `DefaultCmsContentPubEventServiceTest` (#77 회귀) | 29 |
| `CmsContentPubEventPersistenceTest` (#77 회귀) | 10 |
| `CmsContentPubEventGqlControllerTest` (#77 회귀) | 9 |
| `CmsPubEventKeyTest` (#77 회귀) | 8 |
| `DefaultCmsContentWorkflowTest` (#75 회귀) | 19 |
| `DefaultCmsContentServiceTest` (#74 회귀) | 7 |
| `CmsContentReviewPersistenceTest` (#75 회귀) | 3 |
| `CmsContentRevisionConstraintTest` (#74 회귀) | 2 |
| `CmsContentReviewGqlControllerTest` (#75 회귀) | 3 |
| **합계** | **486 tests 성공** (#80 신규 72개, 기존 회귀 414개) |

검증 내용:

- **리비전 귀속**: 미존재 / 다른 콘텐츠의 리비전 / tenant 불일치 각각 거부
- **참조 안정성**: `cnt_oid`·`rev_oid` 변경 거부, `field_key`·`media_oid`·`sort_order` 변경 허용
- **미디어 검증**: 미존재 / 다른 tenant 거부, **포트 미제공 시 통과**, 소유 tenant 확인 불가 시 통과 금지
- **정렬**: 필드 범위 `sort_order` 정렬, 비활성 행 최신순
- **중복**: 5종 조합 검사, 비활성 행 포함 검사, 재활성화 시 신규 생성 안 함
- **본문 일관성**: `og_image` 스냅샷 일치/불일치/부재
- **tenant 경계**: persistence 쿼리 tenant 조건, GraphQL 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시
- **인덱스 반영**: `now_cms_cnt_media_ref` 3종

### 6.3 기타

- `git diff --check` 통과
- `docs/db/dbml/cms.dbml` 변경 없음 (기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 7. 남은 범위와 후속 연결

1. **`now_cms_cnt_media_ref` UNIQUE 부재**: 서비스 사전 검사만 방어선이며 동시 요청 중복 가능. GLOSSARY.md §15 질문 16번
2. **본문 문자열 등재 미검증**: 포맷별 본문 해석기가 필요. §15 질문 18번
3. **`field_key` 형식 규칙 미정**: 현재 자유 형식 허용. §15 질문 17번
4. **미사용 미디어 정리 미구현**: 읽기 전용 조회만 제공. 정리는 `now-flm` 소유 정책과 함께 결정. §15 질문 6번
5. **`now_flm_attach.biz_type` CMS용 값 추가 여부** 미정. §15 질문 19번
6. **DBML Note 정정 필요**: `now_cms_cnt_media_ref` Note가 `[현행화 미대상] entity 미존재`라 되어 있으나 entity는 존재. §15 질문 20번
7. now-am 권한 resource/action 문자열 확정 및 CMS 권한 연동: 후속 보안 이슈. 현재는 서버 소유 tenant 주입 + tenant 경계 검증
8. 실제 다중 인스턴스 동시성 스레드 테스트: row lock 메커니즘과 단위 테스트 수준까지만 검증
9. CMS WebUI 미디어 관리 화면: 이슈 #83
10. 통합 서버 GraphQL schema 수집 검증: 이슈 #84

## 8. 최종 상태

- 이슈 #80 요구사항: 완료
- 소스/테스트 변경: 완료
- 관련 컴파일/테스트: 통과
- 단계별·최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
