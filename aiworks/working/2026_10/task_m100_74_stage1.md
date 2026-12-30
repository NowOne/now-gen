# CMS 콘텐츠 메타·리비전·포인터 구현 단계 1 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#74](https://github.com/NowOne/now-msa/issues/74) `[CMS] 콘텐츠 메타·리비전·작업중/서비스중 포인터 구현`
- 브랜치: `local/task74`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_74.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_74_impl.md`
- 단계: 1~4 완료

## 2. 구현 내용

### 단계 1: CMM 및 persistence 계약 확장

- `CmsConst`에 콘텐츠 상태(`DRAFT`, `REVIEW`, `PUBLISHED`, `ARCHIVED`)와 본문 포맷(`HTML`, `MARKDOWN`, `JSON`) 상수를 추가했다.
- `CmsContentDraft`를 추가해 콘텐츠 메타 Input과 리비전 Input을 하나의 도메인 입력으로 묶었다.
- `CmsContentRepository`에 다음 SPI를 추가했다.
  - `get(compOid, oid)` — tenant 범위 단건 조회
  - `updateDraftRevision(compOid, oid, draftRevOid)` — 작업중 리비전 포인터 갱신
  - `updateLiveRevision(compOid, oid, liveRevOid)` — 서비스중 리비전 포인터 갱신
- `CmsContentRevisionRepository`에 다음 SPI를 추가했다.
  - `listByContent(compOid, cntOid)` — tenant+content 범위 이력 조회
  - `nextVersionNo(compOid, cntOid)` — 다음 버전 번호 할당
- JPA Entity에 DBML의 unique/index 대응을 반영했다.
  - `uq_now_cms_cnt_rev_cnt_oid_version_no`
  - `idx_now_cms_cnt_rev_comp_cnt_insert_time`
  - `now_cms_cnt`의 4개 복합 index
- `CmsContentJPARepository`에 `PESSIMISTIC_WRITE` 기반 row lock 조회 메서드를 추가했다.
- `CmsContentRevisionJPARepository`에 tenant+content 범위 이력 조회와 `max(version_no)+1` 쿼리를 추가했다.

### 단계 2: service-default 도메인 규칙 구현

- `CmsContentService`에 다음 operation을 추가했다.
  - `get(compOid, oid)`
  - `addWithRevision(content, revision)`
  - `editWithRevision(content, revision)`
  - `publishRevision(compOid, oid, liveRevOid)`
- `CmsContentRevisionService`에 `listByContent(compOid, cntOid)`를 추가했다.
- `DefaultCmsContentService` 구현:
  - 최초 생성 시 version 1 리비전을 저장하고 `draft_rev_oid`를 설정한다.
  - 수정 시 기존 리비전을 보존하고 새 버전의 리비전을 저장한 뒤 `draft_rev_oid`를 갱신한다.
  - 일반 `edit`로 `live_rev_oid`를 변경하려 하면 거부한다.
  - `publishRevision`만 `live_rev_oid`를 변경하고 `cnt_status=PUBLISHED`을 반영한다.
  - tenant 불일치, 필수값 누락, 존재하지 않는 콘텐츠를 검증한다.
- `DefaultCmsContentRevisionService`에서 revision edit을 `UNSUPPORTED_OPERATION`으로 거부하여 append-only를 보장한다.

### 단계 3: GraphQL·InterService·REST 계약 연결

- `CmsContentInterService`를 신규 추가했다.
  - content 조회, draft revision 조회, live revision 조회, revision 이력 조회 capability를 tenant OID 범위로 공개한다.
- `DefaultCmsContentInterService`를 신규 추가했다.
- GraphQL service/default/controller에 다음 operation을 연결했다.
  - `cmsContent.getByTenant(oid)`
  - `cmsContent.revisions(cntOid)`
  - `cmsContent.addWithRevision(draft)`
  - `cmsContent.editWithRevision(draft)`
- GraphQL controller에서 로그인 사용자의 `comp_oid`, 사용자 OID를 서버 소유 값으로 주입한다.
- CMS GraphQL schema `now-cms/now-cms-webmvc-server/src/main/resources/graphqlall/cms.graphqls`를 신규 작성했다.
- CMS 서버의 GraphQL 구현 모듈 dependency 주석을 해제해 실제 조합을 활성화했다.
- persistence REST client/controller에 tenant 조회, draft/live 포인터 갱신, revision 이력/버전 조회 endpoint를 쌍으로 추가했다.

### 단계 4: 테스트 및 검증

- `DefaultCmsContentServiceTest`를 신규 작성했다. 7개 테스트를 추가했다.
  - 최초 리비전 생성 및 draft 포인터 이동
  - version 1 할당
  - 수정 시 이력 보존 및 draft 포인터 이동
  - 일반 edit의 live 포인터 변경 거부
  - tenant 불일치 거부
  - publish 시 live 포인터/상태 변경
  - tenant 누락 거부
- `CmsContentRevisionConstraintTest`를 신규 작성했다. 2개 테스트를 추가했다.
  - `(cnt_oid, version_no)` unique constraint 위반
  - tenant 범위 이력 조회와 버전 순 정렬

## 3. 변경 파일

| 영역 | 파일 |
| --- | --- |
| CMM | `CmsConst.java`, `CmsContentDraft.java` |
| persistence | `CmsContentRepository.java`, `CmsContentRevisionRepository.java` |
| persistence-jpa | content/revision entity, repository, adapter, constraint test, build.gradle |
| persistence-rest | content/revision RestRepository |
| persistence-rest-controller | content/revision controller |
| service | `CmsContentService.java`, `CmsContentRevisionService.java` |
| service-default | `DefaultCmsContentService.java`, `DefaultCmsContentRevisionService.java`, service test |
| inter | `CmsContentInterService.java`, `DefaultCmsContentInterService.java` |
| graphql | content service/default/controller, `cms.graphqls`, webmvc-server build.gradle |
| 문서 | 수행계획서, 구현계획서, 본 보고서 |

## 4. 검증 결과

### 4.1 컴파일

다음 모듈 컴파일 성공:

- `now-cms-cmm`
- `now-cms-persistence`
- `now-cms-persistence-jpa`
- `now-cms-persistence-rest`
- `now-cms-persistence-rest-controller`
- `now-cms-service`
- `now-cms-service-default`
- `now-cms-inter`
- `now-cms-inter-default`
- `now-cms-graphql-service`
- `now-cms-graphql-service-default`
- `now-cms-graphql-service-default-controller`
- `now-cms-webmvc-server`

### 4.2 테스트

- `:now-cms:now-cms-service-default:test --tests "com.nowone.cms.service.impl.DefaultCmsContentServiceTest"` — 성공 (7 tests)
- `:now-cms:now-cms-persistence-jpa:test --tests "com.nowone.cms.persistence.jpa.CmsContentRevisionConstraintTest"` — 성공 (2 tests)

### 4.3 정적 검사

- `git diff --check` — 통과
- `graphify update .` — 완료

## 5. 남은 사항과 제약

- 실제 동시 요청을 사용하는 스레드 기반 동시성 테스트는 추가하지 않았다. 현재 검증은 content row lock + DB unique constraint 조합의 구현과 unique constraint 재현으로 구성한다.
- InterService는 CMS capability를 공개하지만, 해당 capability를 호출하는 실제 외부 도메인 소비 코드는 아직 없다.
- GraphQL schema는 CMS 서버의 `graphqlall` 위치에 추가했다. 통합 서버 조합의 schema 수집/검증은 이슈 #84 범위다.
- 예약 발행 worker와 publish 이벤트의 `live_rev_oid` 연결은 이슈 #77 범위다.
- revision 간 media reference/taxon 매핑은 이슈 #79, #80 범위다.

## 6. 승인 요청

단계 1~4의 구현과 검증 결과를 확인해 주세요. 승인하면 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit과 GitHub 이슈 종료는 최종 승인 후 별도 승인 절차로 수행합니다.
