# CMS 콘텐츠 미디어 참조 구현 단계 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#80](https://github.com/NowOne/now-msa/issues/80) `[CMS] 콘텐츠 미디어 참조 구현`
- 브랜치: `local/task80`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_80.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_80_impl.md`
- 단계: 1~4 완료

## 2. 구현 내용

### 단계 1: 계약·상수 및 persistence 기반

**`now-cms-cmm` — `CmsConst.MediaRef` 신규**

- `MAX_FIELD_KEY_LENGTH = 100` (DBML `field_key VARCHAR(100)`)
- `MAX_MEDIA_OID_LENGTH = 50` (DBML `media_oid VARCHAR(50)`)
- `OG_IMAGE_FIELD_KEY = "og_image"`

**`now-cms-service` — `CmsMediaValidator` 포트 신규**

CMS 소유의 outbound 포트다. `now-flm`에 직접 의존하지 않는다.

```java
boolean exists(String compOid, String mediaOid);
String findOwnerCompOid(String mediaOid);
```

**`now-cms-persistence` — `CmsContentMediaRefRepository` SPI 확장 (8종 추가)**

`get`, `listByContent`, `listByRevision`, `listByField`, `listByMedia`, `existsByRef`, `getForUpdate`, `listDisabledByRef`.

- `existsByRef`의 중복 판정 조합은 `(comp_oid, cnt_oid, rev_oid, field_key, media_oid)`이며 `sort_order`는 포함하지 않는다.
- `existsByRef`는 `item_status` 무관하게 검사한다. (비활성 행 재활성화 경로 필요)

**`now-cms-persistence-jpa`**

- `CmsContentMediaRefEntity`에 DBML 인덱스 3종 반영 (신규).
  - `idx_now_cms_cnt_media_ref_comp_rev_sort` (`comp_oid,cnt_oid,rev_oid,sort_order`)
  - `idx_now_cms_cnt_media_ref_media` (`media_oid`)
  - `idx_now_cms_cnt_media_ref_field` (`field_key`)
- `CmsContentMediaRefJPARepository`에 쿼리 7종 추가. 모든 쿼리는 tenant 조건을 포함하고 정렬은 `sort_order → insert_time → oid`로 결정적이다.
  - `findByCompOidAndOidForUpdate` (`@Lock(PESSIMISTIC_WRITE)`)
  - `findAllActiveByCompOidAndCntOid`
  - `findAllActiveByCompOidAndCntOidAndRevOid`
  - `findAllActiveByCompOidAndCntOidAndRevOidAndFieldKey`
  - `findAllActiveByCompOidAndMediaOid`
  - `countByCompOidAndCntOidAndRevOidAndFieldKeyAndMediaOid`
  - `findAllDisabledByRef` (비활성 행 최신순 — 재활성화 대상 선택용)
- `CmsContentMediaRefJPAdapterRepository`에 SPI 8종 구현.

### 단계 2: 서비스 도메인 규칙

**`now-cms-service` — `CmsContentMediaRefService` operation 10종 추가**

`get`, `listByContent`, `listByRevision`, `listByField`, `listByMedia`, `disable`, `enable`, `reorder`.

**`now-cms-service-default` — `DefaultCmsContentMediaRefService` 전면 재작성**

생성자: `IdGenerator`, `CmsContentMediaRefRepository`, `CmsContentRepository`, `CmsContentRevisionRepository`, `ObjectProvider<CmsMediaValidator>`, `EventPublisher`.

`ObjectProvider.getIfAvailable()`로 포트 유무를 판정해 **포트가 있으면 검증 강제, 없으면 통과**한다.

**`add(dto)` 검증 체인 (9단계)**

1. 필수값 5종 (`compOid`/`cntOid`/`revOid`/`fieldKey`/`mediaOid`) → `REQUIRED_ERROR`
2. 길이 검증 (`fieldKey` ≤ 100, `mediaOid` ≤ 50) → `DATA_VALIDATE_ERROR`
3. `sortOrder` 음수 → `DATA_VALIDATE_ERROR` (null은 0으로 정규화)
4. 콘텐츠 존재·tenant 검증 → `DATA_NOT_FOUND` / `ACCESS_DENIED`
5. 리비전 존재·tenant·콘텐츠 일치 검증 → `DATA_NOT_FOUND` / `ACCESS_DENIED`
6. `og_image` 필드는 리비전의 `og_image_media_oid`와 일치 검증 → `DATA_VALIDATE_ERROR`
7. 미디어 존재·tenant 검증 (포트 있을 때만) → `DATA_NOT_FOUND` / `ACCESS_DENIED`
8. 중복 검사 → `ALREADY_REGISTERED_VALUE`
9. 비활성 행이 있으면 **재활성화**(`insert_time` 최신 1건), 없으면 신규 생성

**`edit(dto)`**

- `cnt_oid`/`rev_oid` 변경 시도 → `INVALID_STATUS` (참조 안정성)
- `field_key`/`media_oid` 변경 시 1~7번 검증 재실행
- 중복 검사에서 자기 자신은 제외 (`excludeOid`)

**`disable`/`enable`/`reorder`** — `item_status`·`sort_order` 전환, tenant 검증.

### 단계 3: flm 어댑터·GraphQL·InterService·REST 계약 연결

**flm 어댑터 (`now-cms-webmvc-server`)**

- `FlmMediaValidator` 구현 (`CmsMediaValidator` 어댑터).
  - `FlmFileInterService.getFile(mediaOid)`는 tenant 범위가 없는 조회이므로, `FlmFile.DTO.getCompOid()`(`CmmDTO.DTO` 상속 필드)로 소유 tenant를 CMS tenant와 비교한다.
  - 소유 tenant를 확인할 수 없으면 통과시키지 않는다.
- `now-cms-webmvc-server/build.gradle`에 `now-flm-inter`, `now-flm-inter-default` 의존 추가.

**GraphQL**

- `CmsContentMediaRefGqlService`에 operation 8종, `DefaultCmsContentMediaRefGqlService`에 서비스 위임 구현.
- `CmsContentMediaRefQueryGqlController`: `getByTenant`, `listByContent`, `listByRevision`, `listByField`, `listByMedia`.
- `CmsContentMediaRefMutationGqlController`: `disable`, `enable`, `reorder`. `inputToDTO`가 클라이언트가 보낸 `comp_oid`를 로그인 사용자의 tenant OID로 **덮어쓴다**.
- `cms.graphqls`에 `CmsContentMediaRef`/`CmsContentMediaRefInput`/`CmsContentMediaRefPageResult`/`CmsContentMediaRefQuery`/`CmsContentMediaRefMutation` 타입과 `Query`/`Mutation` 연결 추가. (기존에 스키마 타입 자체가 없었다)

**InterService**

- `CmsContentInterService`에 미디어 capability 4종 추가.
  - `listMediaRefs`, `listMediaRefsByRevision`, `listMediaRefsByField`, `listMediaRefsByMedia`
- `DefaultCmsContentInterService` 생성자 시그니처가 10개 인자로 변경되었다 (`CmsContentMediaRefService` 추가).

**persistence REST**

- `CmsContentMediaRefRestRepository`에 SPI 구현 8종, Controller에 대응 endpoint 8쌍 추가.

### 단계 4: 테스트 및 검증

- `DefaultCmsContentMediaRefServiceTest` 신규. **40 tests**.
  - 조회 6종, 등록 15종(필수값·길이·음수 sortOrder·콘텐츠/리비전 미존재·tenant 불일치·중복·재활성화·미디어 미존재·다른 tenant 미디어·**포트 미제공 시 통과**·og_image 불일치/일치/스냅샷 없음), 수정 5종(`cntOid`/`revOid` 변경 거부·필드 키/정렬 변경 허용·중복), 비활성화/활성화 3종, 정렬 4종.
- `CmsContentMediaRefPersistenceTest` 신규. **11 tests**.
  - tenant 범위 조회, 활성만 조회, 비활성 제외, 리비전 범위, 필드 범위, `sort_order` 정렬, 미디어 범위, 중복 검사(5종 조합), 비활성 포함 중복 검사, 비활성 최신순, row lock.
- `CmsContentMediaRefGqlControllerTest` 신규. **9 tests** — 서버 소유 tenant 주입, mutation input의 클라이언트 tenant 무시.
- `FlmMediaValidatorTest` 신규. **8 tests** — 같은 tenant/다른 tenant/파일 없음/소유 tenant 확인 불가/blank 인자/소유 tenant 조회.
- `DefaultCmsContentInterServiceTest` 수정 — 생성자 변경 반영, 미디어 capability 4종 위임 검증 추가. 19 → **23 tests**.

### 문서 갱신

- `now-cms/GLOSSARY.md`에 §5.9 미디어(Media) 참조와 외부 파일 연동 신설.
  - 5.9.1 참조 단위
  - 5.9.2 참조 안정성 — 리비전 불변성
  - 5.9.3 정렬과 필드 위치
  - 5.9.4 중복 방지
  - 5.9.5 비활성화와 재연결
  - 5.9.6 now-flm 연동 방식 — CMS 소유 검증 포트
  - 5.9.7 본문 필드와 참조의 일관성
  - 5.9.8 미사용 미디어 정리 전략
- §8 외부 도메인 의존성에 CMS 소유 포트 원칙과 `FlmFileInterService`의 tenant 비범위 특성 명시.
- §13.2 검증 표 `Media Reference` 행 보강.
- §15 질문 6번 확장(정리 전략 보류), 신규 질문 16~20번 등록(중복 UNIQUE 부재, field_key 정규식, 본문 등재 검증, `biz_type` CMS 값, DBML 주석 정정 여부).

## 3. 변경 파일

| 영역 | 파일 |
| --- | --- |
| CMM | `CmsConst.java` |
| service | `CmsMediaValidator.java`(신규), `CmsContentMediaRefService.java` |
| service-default | `DefaultCmsContentMediaRefService.java` |
| persistence | `CmsContentMediaRefRepository.java` |
| persistence-jpa | `CmsContentMediaRefEntity.java`, `CmsContentMediaRefJPARepository.java`, `CmsContentMediaRefJPAdapterRepository.java` |
| persistence-rest | `CmsContentMediaRefRestRepository.java` |
| persistence-rest-controller | `CmsContentMediaRefRestRepositoryController.java` |
| graphql | `CmsContentMediaRefGqlService.java`, `DefaultCmsContentMediaRefGqlService.java`, query/mutation controller 2종, `cms.graphqls` |
| inter | `CmsContentInterService.java` |
| inter-default | `DefaultCmsContentInterService.java` |
| webmvc-server | `FlmMediaValidator.java`(신규), `build.gradle` |
| 테스트 | `DefaultCmsContentMediaRefServiceTest`, `CmsContentMediaRefPersistenceTest`, `CmsContentMediaRefGqlControllerTest`, `FlmMediaValidatorTest`, `DefaultCmsContentInterServiceTest` |
| 문서 | `GLOSSARY.md`, 수행계획서, 구현계획서, 본 보고서 |

## 4. 검증 결과

### 4.1 컴파일

다음 14개 모듈 `compileJava` 성공:

`now-cms-cmm`, `now-cms-service`, `now-cms-service-default`, `now-cms-persistence`, `now-cms-persistence-jpa`, `now-cms-persistence-rest`, `now-cms-persistence-rest-controller`, `now-cms-inter`, `now-cms-inter-default`, `now-cms-graphql-service`, `now-cms-graphql-service-default`, `now-cms-graphql-service-default-controller`, `now-cms-webmvc-server`, (flm inter/inter-default 연쇄)

### 4.2 테스트

| 테스트 클래스 | 결과 |
| --- | --- |
| `DefaultCmsContentMediaRefServiceTest` | 40 tests 성공 |
| `CmsContentMediaRefPersistenceTest` | 11 tests 성공 |
| `CmsContentMediaRefGqlControllerTest` | 9 tests 성공 |
| `FlmMediaValidatorTest` | 8 tests 성공 |
| `DefaultCmsContentInterServiceTest` | 23 tests 성공 (기존 19 + 미디어 4) |
| **#80 소계** | **72 tests** (신규 클래스 68 + InterService 추가 4) |

전체 합계는 아래 4.4 참조.

### 4.3 회귀 검증

`#79`까지의 기존 CMS 테스트가 모두 통과했다. 주요 회귀 항목:

| 테스트 클래스 | 결과 |
| --- | --- |
| `CmsTaxonPathTest` (#79) | 15 |
| `DefaultCmsTaxonServiceTest` (#79) | 34 |
| `DefaultCmsContentTaxonServiceTest` (#79) | 21 |
| `CmsTaxonPersistenceTest` (#79) | 16 |
| `CmsTaxonGqlControllerTest` (#79) | 17 |
| `CmsBoardPathTest` (#78) | 28 |
| `DefaultCmsBoardServiceTest` (#78) | 34 |
| `DefaultCmsContentBoardServiceTest` (#78) | 24 |
| `CmsBoardPersistenceTest` (#78) | 21 |
| `CmsBoardGqlControllerTest` (#78) | 18 |
| `CmsRoutePathTest` (#76) | 18 |
| `DefaultCmsRouteServiceTest` (#76) | 34 |
| `CmsContentPubEventWorkerTest` (#77) | 8 |
| `DefaultCmsContentPubEventServiceTest` (#77) | 29 |
| `DefaultCmsContentWorkflowTest` (#75) | 19 |

### 4.4 전체 테스트 합계

**486 tests 성공** — #79 완료 시점 414개 + #80 신규 72개.

### 4.5 기타

- `git diff --check` — 통과
- `docs/db/dbml/cms.dbml` 변경 없음 (기존 엔티티 기능 개발)
- GenTest 실행 없음
- `graphify update .` 완료

## 5. 남은 사항과 제약

- **`now_cms_cnt_media_ref`에 UNIQUE 제약이 없다.** 중복은 서비스 사전 검사(`existsByRef`)만으로 막는다. 동시 요청이 중복을 만들 수 있다. GLOSSARY.md §15 질문 16번.
- **본문 문자열 등재 여부를 검증하지 않는다.** `body_format`이 3종이라 포맷별 해석기가 필요하다. §15 질문 18번.
- **`field_key` 형식 규칙이 없다.** 자유 형식을 허용한다. §15 질문 17번.
- **미사용 미디어 정리를 수행하지 않는다.** 읽기 전용 조회 계약만 제공한다. 정리는 `now-flm` 소유의 미디어 삭제 정책과 함께 결정해야 한다. §15 질문 6번.
- **검증 포트가 없으면 미디어 검증을 생략한다.** 단독 CMS 서버에서 CMS 기능이 전부 막히지 않도록 한 선택이다. `now-flm`과 함께 뜨는 통합 서버에서는 항상 검증이 적용된다. §5.9.6.
- **실제 다중 인스턴스 동시성 테스트는 추가하지 않았다.** row lock 메커니즘과 단위 테스트 수준까지만 검증했다.
- **DBML Note가 사실과 다르다.** `now_cms_cnt_media_ref` Note가 `[현행화 미대상] entity 미존재`라고 되어 있으나 entity는 이미 존재한다. §15 질문 20번.
- **now-am 권한 문자열이 아직 확정되지 않았다**(#75~#79와 동일). 서버 소유 tenant 주입 + tenant 경계 검증으로 대응했고, 권한 문자열 연동은 후속 보안 이슈에서 처리한다.
- `now_flm_attach.biz_type`에 CMS용 값(`CMS.CONTENT` 등) 추가 여부는 미결정. §15 질문 19번.
- CMS WebUI 미디어 관리 화면은 이슈 #83 범위다.

## 6. 승인 요청

단계 1~4의 구현과 검증 결과를 확인해 주세요. 승인하면 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit과 GitHub 이슈 종료는 최종 승인 후 별도 승인 절차로 수행합니다.
