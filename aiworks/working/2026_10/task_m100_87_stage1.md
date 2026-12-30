# Board 공통 Tree 전환 Stage 1 완료보고서

## 1. 작업 식별·승인 범위

- 이슈: [#87](https://github.com/NowOne/now-msa/issues/87)
- 마일스톤: `V1.0.0` / `m100`
- 브랜치: `local/task87`
- 수행계획서: `aiworks/plans/2026_10/task_m100_87.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_87_impl.md`
- 작업지시자의 구현계획서 `승인` 후 Stage 1(계약 확정·기준 증거 확보)을 수행했다.
- 이 문서는 Stage 1의 결과와 다음 단계 설계를 제시한다. Stage 2 착수·결과 승인이나 커밋 승인을 받은 것으로 간주하지 않는다.

## 2. 요약

1. Board/HrGroup 계약 비교 및 후속 변경 서명을 확정했다. 제품 소스와 DBML은 변경하지 않았다.
2. JPA 기준 테스트에 테스트 전용 H2 URL·DDL 설정을 명시하고, 테이블 정리 전에 실제 JDBC URL을 확인하도록 보강했다.
3. Java 대상 테스트 **101건**, Node 화면 계약 테스트 **8건**이 모두 통과했다. 실패·오류·skip은 없다.
4. 기존 테스트 통과를 신규 Tree 전환 완료 증거로 확대하지 않는다. 특히 루트 이동의 실제 저장, 구조 변경 전체 롤백, REST 왕복, GraphQL schema 응답은 후속 검증 대상이다.

## 3. 실제 변경 파일

### 3.1 테스트 코드

`now-cms/now-cms-persistence-jpa/src/test/java/com/nowone/cms/persistence/jpa/CmsBoardPersistenceTest.java`

- `@SpringBootTest(properties=...)`에 다음 값을 명시했다.
  - URL: `jdbc:h2:mem:cms_board_task87;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE`
  - driver: `org.h2.Driver`
  - 사용자: `sa`, 비밀번호: 빈 값
  - Hibernate DDL: `create-drop`
  - SQL 초기화: `never`
- `DataSource`를 주입받아 `@BeforeEach`의 세 테이블 삭제 전에 실제 연결 URL이 `jdbc:h2:mem:cms_board_task87`인지 검사한다.
- 기존 21개 테스트의 업무 기대값·assertion은 변경하지 않았다. 테스트 DB 격리 조건과 삭제 전 안전 검사만 추가했다.
- 이 검사는 테이블 정리 전 검사다. Hibernate의 컨텍스트 초기화보다 앞선 검사라고 주장하지 않는다. 컨텍스트 초기화의 DB 선택은 위 테스트 전용 properties와 확인한 클래스패스 구성으로 통제했다.

### 3.2 문서

- 본 Stage 1 보고서 작성
- 구현계획서 승인 이력·확정 설계 참조 갱신
- 오늘 할 일의 #87 상태 갱신

계획 문서 두 개와 오늘 할 일은 아직 미커밋 상태다. 사용자 작성 scratch 자료를 일괄 stage하거나 수정하지 않았다.

## 4. 현행 계약 비교표

아래는 변경 전 현행 코드의 비교이며, 목표 계약은 §5에 별도로 적는다.

| 경계 | Board 현행 | HrGroup/공통 Tree 현행 | 적용 판단 |
| --- | --- | --- | --- |
| DTO/Input | `CmmDTO.DTO/Input`, Tree 필드 직접 선언, 깊이 `Long` | `CmmTree.DTO/Input`, 깊이 `Integer`, `useYn` 존재 | 공통 상속 + Board 변환 경계 필요 |
| Entity/DB | `Long nodeDepth`, BIGINT, root=0, 경로 500자 | 공통 DTO는 DB 타입과 분리 | Board Entity/DBML의 BIGINT 유지 |
| Repository | `CmRepository`, 회사별 부모/경로/기본 게시판/slug 계약 | `CmTreeRepository`의 순서·경로·상태·잠금 계약 | 상속 적용하되 회사 없는 집합 쓰기 차단 |
| JPA Adapter | `AbstractJPAAdapter`, 명시적 DTO 변환, 부모는 non-null일 때만 갱신 | `AbstractTreeJPAAdapter`, 공통 상태/경로 native query 지원 | Tree Adapter 적용, Board 구조 저장·회사 범위 연산 override |
| Service | `AbstractCmService`, add/edit/move/enable/disable/setDefault 직접 구현 | `AbstractTreeService`, 공통 위치 계산·검증·순서/상태 변경 | 공통 계산·구조 검증 재사용, Board 정책 유지 |
| 루트 이동 | 서비스 DTO는 null 부모를 만든다 | 공통 `processParentOrder`는 빈 문자열로 저장값 생성 | DBML에 맞춰 Board 구조 저장에서는 null 명시 |
| 신규 순서 | 요청 sortOrder 보존, 공통 마지막 순서 계산 미사용 | `getLastChild(parentOid)`에 회사 조건 없음 | 새 회사 인자 overload로 마지막 순서 조회 |
| 형제 그룹/정렬 | 회사+부모, 타입 혼합 허용, 순서/생성시간/OID 정렬 | HrGroup 이동에는 groupType 일치 조건 존재 | HrGroup 타입 제한을 Board로 복사하지 않음 |
| 이동 검증 | 자기/자손·부모 회사/활성 검사, 앞 형제 계약 없음 | `validateTreeMove`에 앞 형제·동일 부모 검사 포함 | 앞 형제 회사·활성 부모 등 Board 검증을 더해 재사용 |
| 자손 갱신 | 서비스에서 기존 경로 prefix로 조회 후 DTO별 edit | 공통 `updateChildrenPath(parentOid, offset)` | 회사·기존/신규 prefix를 명시하는 Board 계약 필요 |
| 상태 | 자기 게시판만 변경, 하위 게시판 비전파 | `changeUseYn`은 자손 비활성화·조상 활성 제한 | Board는 기존 enable/disable 유지, 공통 전파 명령 미지원 |
| 기본 게시판 | 회사별 clearDefault 후 지정, 이벤트 EDIT | 공통 Tree에는 업무 정책 없음 | 기존 로직·동시성 한계 보존 |
| REST | 일반 Adapter/Controller, getForUpdate·clearDefault 등 개별 라우트 | Tree REST base의 lockByOid는 no-op | 필드/회사 범위 계약만 정합화, #86 미해결 유지 |
| GraphQL | add/edit/remove/enable/disable/setDefault/move, 깊이 Long scalar | HrGroup에는 changeParentOrder/changeUseYn | 기존 계약 유지, 회사 강제 재정렬 operation만 추가 |
| 관리자 Tree | CMS 보강 모듈이 drag 진입 차단, move 버튼 호출 | 공통 Tree는 changeParentOrder GraphQL 경로 보유 | Board 전용 query/검증 연결 후에만 재정렬 제공 |
| 복합 화면 | 콘텐츠 기준 게시판 선택·연결/해제/대표 지정 | 공통 Tree만으로 업무 계약 대체 불가 | 기존 동작 보존 |

주요 근거 경로:

- `now-cms/now-cms-cmm/src/main/java/com/nowone/cms/cmm/dto/CmsBoard.java`
- `now-hr/now-hr-cmm/src/main/java/com/nowone/hr/cmm/dto/HrGroup.java`
- `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmTree.java`
- `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java`
- `now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmTreeRepository.java`
- `now-cms/now-cms-persistence-jpa/src/main/java/com/nowone/cms/persistence/jpa/CmsBoardJPAdapterRepository.java`
- `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsBoardService.java`
- `now-cm/now-cm-restclient-service/src/main/java/com/nowone/cm/restclient/AbstractTreeRestRepository.java`
- `now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/cms/cms.board.graphqls`
- `now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/ui/cm/cm.cms.js`

## 5. 후속 단계에 적용할 최소 변경 서명과 동작

아래 서명은 설계 확정 사항이며, 이번 단계에서 제품 소스에 구현한 것은 아니다. Stage 1 결과 승인 후 단계별로 적용한다.

### 5.1 공통 서비스 — 추가 helper만 도입

`AbstractTreeService<D extends CmmTree.DTO>`에 다음 protected overload/helper를 추가한다.

```java
protected D getLastChild(String compOid, String parentOid);
protected long nextSortOrder(String compOid, String parentOid);
protected D prepareTreePosition(D dto, D parentDTO, long sortOrder);
```

- 앞 두 메서드는 `compOid + 정규화된 parentOid`를 조회 조건에 포함한다. 회사 누락은 거부한다. 기존 회사 없는 overload와 HrGroup의 호출 동작은 변경하지 않는다.
- `prepareTreePosition`은 저장·조회·이벤트 없이, 이미 검증된 DTO와 부모를 사용해 부모/경로/깊이/순서를 계산한 DTO를 만든다. 루트는 null 부모·깊이 0이다. OID 생성은 호출자가 완료한다.
- Board add/move/재정렬에서 이 helper와 기존 `validateTreeMove`를 재사용한다. 회사·업무 상태·경로 길이/최대 깊이 검증은 Board에서 수행한다.
- 공통 `processChangeParentOrder`를 그대로 호출해 회사 없는 순서 변경이나 빈 문자열 루트 저장이 발생하지 않게 한다.
- 공통 `CmTreeRepository`에는 이번 타스크 때문에 새로운 필수 메서드를 추가하지 않는다. 회사 범위 쓰기는 Board 하위 인터페이스에서 확장한다. 공통 API 파괴나 ThreadLocal 도입은 없다.

검토한 대안은 공통 Tree 전체를 회사 범위 필수 계약으로 일괄 변경하는 방식이다. 기존 사용처 변경이 #87 밖으로 확산되므로 선택하지 않았다. 이번 방식은 Board의 단일 재정렬 명령 뒤에 회사·구조·감사 검증을 모으는 대신, 기존 공통 계약 중 지원하지 않는 명령을 명확히 거부해야 한다는 제약이 있다. 이 제약을 조용한 no-op이나 비전파 상태 변경으로 숨기지 않는다.

### 5.2 Board Repository — 회사 범위 구조 쓰기

`CmsBoardRepository extends CmTreeRepository<CmsBoard.DTO, String>`에 다음 계약을 추가한다.

```java
CmsBoard.DTO updateTreePosition(CmsBoard.DTO dto);
int plusChildSortOrder(String compOid, String parentOid, long sortOrder, int value);
int updateChildrenPath(String compOid, String oldFullPath, String newFullPath, int depthOffset);
```

- `updateTreePosition`은 회사+OID로 대상을 확인하고 부모·순서·경로·깊이를 명시적으로 저장한다. 부모 null은 초기화 명령이다. `ownerUserOid/defaultYn/slug/itemStatus` 등 업무 값은 변경하지 않는다. 지정된 updateUser와 저장 시각은 감사 필드 기준으로 반영한다.
- 일반 `edit`의 null 필드를 곧바로 초기화 명령으로 바꾸지 않는다. 부분 수정과 루트 이동을 구분한다.
- 순서 증가는 회사+부모 그룹에서 기준값보다 큰 형제에만 적용한다. 루트 조건은 `IS NULL`이다. 이동 대상 최종 순서는 별도 구조 저장으로 확정한다.
- 자손 갱신은 회사 조건과 `oldFullPath + '/'` 경계를 포함하며 자기 자신은 제외한다. 새 prefix와 깊이 offset을 적용한다. 서비스에서 전체 자손의 경로/깊이를 사전 검증하고, 실패는 같은 트랜잭션에서 롤백한다.
- 경로 검사/읽기 계약을 하나로 맞춘다. 현행 서비스의 자손 조회는 후행 `/`를 보내지만 JPA query는 다시 `'/%'`를 붙인다. 이 경계는 Mock 기준 테스트가 가리고 있어, 후속 단계에서 후행 구분자를 정규화한 실제 저장/조회 테스트로 검증한다.
- 기존 `get(compOid, oid)`, `getForUpdate`, `listByParent`, `listByFullPathPrefix`, 기본 게시판·slug 계약은 유지한다.
- 회사 없는 `plusChildSortOrder`와 변경 전 prefix를 표현할 수 없는 기존 `updateChildrenPath(parentOid, offset)`는 Board에서 명시적으로 미지원 처리한다. 자동 무회사 쓰기로 fallback하지 않는다.
- 공통 상태 count 연산을 구현할 경우 기준 OID 조회로 회사를 확인하고 회사 조건을 적용한다. `changeSelfAndChildrenUseYn`은 Board 서비스 정책상 사용하지 않고 미지원 처리하며 새 REST 상태 전파 라우트를 노출하지 않는다.

### 5.3 Board 서비스·GraphQL — 권한과 감사 문맥을 잃지 않는 재정렬

```java
// CmsBoardService 및 CmsBoardGqlService에 추가
CmsBoard.DTO changeParentOrder(CmsBoard.DTO request, String parentOid, String preOid);
```

외부 GraphQL 계약:

```graphql
changeParentOrder(oid: String!, parentOid: String, preOid: String): CmsBoard
```

- Controller가 로그인 회사·사용자와 대상 OID로 최소 request DTO를 구성한다. 클라이언트가 보내는 회사/감사 사용자 값을 신뢰하지 않는다.
- Service는 request의 회사·OID·작업 사용자 외 업무 필드를 복사하지 않고, 저장된 대상·부모·앞 형제를 다시 조회해 검증한다.
- 빈 parent/pre 인자는 null로 정규화한다. 앞 형제는 자기 자신이 아니며 같은 회사·같은 부모여야 한다.
- `preOid=null`은 첫 위치, 값이 있으면 해당 형제 다음이다. 순서 계산의 null/음수/overflow 등 잘못된 기존 데이터는 숨기지 않고 오류로 처리한다.
- 상속으로 생기는 회사 문맥 없는 `changeParentOrder(String, String, String)`와 서비스 `updateChildrenPath(String, Integer)`는 Board 공개 경로에서 미지원으로 거부한다. 회사 없는 명령을 새 GraphQL/UI에 연결하지 않는다.
- `changeUseYn`은 전파 계약과 Board 비전파 정책이 충돌하므로 명시적 미지원으로 거부한다. 기존 `enable/disable`을 유지한다. `now-cms` 내 현행 `changeUseYn/changeParentOrder` 사용처는 검색 결과 없다.
- `CmsBoard.DTO.getUseYn()`은 itemStatus가 null이면 null, ENABLED면 Y, 나머지 행 상태면 N인 파생 표현으로 정한다. Input의 useYn은 별도 상태 원본으로 저장하지 않는다.

### 5.4 업무·이벤트 보존 기준

| 명령 | 현재 코드의 발행 | 전환 후 기준 |
| --- | --- | --- |
| add | ADD 1회 | 유지. 순서는 회사·부모별 마지막 다음에 서버 계산 |
| edit (부모 동일/변경) | EDIT 1회 | 유지. 내부 구조 helper가 중복 발행하지 않음 |
| 독립 move | 명시적 Board 이벤트 없음 | 기존 동작 유지. 이동 자체로 새로운 이벤트를 자동 도입하지 않음 |
| enable/disable/setDefault | EDIT 1회 | 유지. 자손 상태 비전파 |
| remove | 대상 존재 시 REMOVE 1회 | 기존 삭제/연결 처리 유지, 새 cascade 자동 도입 금지 |
| 신규 changeParentOrder | 기존 명령 없음 | 성공 시 대상 EDIT 1회. 자손/형제별 이벤트 추가 발행 없음. 실패 시 이벤트 없음 |

- 독립 move는 기존 sortOrder를 보존한다. 새 재정렬 명령은 명시적 앞 형제 기준 순서를 적용한다.
- 운영자·기본 게시판·slug·콘텐츠 매핑/대표 지정·업무 상태는 구조 변경으로 바뀌지 않는다.
- 신규 재정렬은 Controller의 작업 사용자와 DB updateTime을 남긴다. 기존 명령의 감사 문맥을 무관한 정리 작업으로 변경하지 않는다.
- 회사별 기본 게시판 동시성은 clear→지정만으로 완전한 단일성을 입증할 수 없다. 이번 단계에서는 개선·보장을 주장하지 않는다.

### 5.5 DBML·#85·#86 경계

- Board DBML의 Tree 컬럼과 BIGINT 저장값을 유지하므로 현재 설계에는 DBML 변경이 필요 없다. 데이터 타입 변환은 Adapter에서 한다.
- #85의 로컬 이슈 문서를 확인했고 `aiworks/plans`에는 #85 계획서가 없다. 기존 공통 소스에 본 설계의 회사 인자 overload는 없다. 다른 브랜치 구현 여부까지 확인했다고 주장하지 않는다.
- #85가 재사용할 후보는 §5.1의 helper다. Taxon 저장 컬럼·조회 DTO·데이터 보정은 #87에서 변경하지 않는다.
- #86의 REST 요청 간 원자성은 여전히 미보장이다. REST Board 인터페이스 동기화를 구조 변경의 원자적 성공 근거로 사용하지 않는다.

## 6. 테스트 DB와 실행 안전성 확인

1. JDK: OpenJDK 25.0.2.
2. Gradle wrapper: 9.1.0.
3. JPA 모듈의 testRuntimeOnly에 H2가 있으며 실행 로그의 실제 DB 버전은 2.4.240이다.
4. JPA 모듈에는 기존 `src/test/resources`와 `src/main/resources`가 없다. `@ActiveProfiles("test")`만으로 명시적 DB 격리 설정이 존재하는 것으로 간주하지 않았다.
5. 테스트는 모듈 안의 `TestApplication`과 CMS JPA repository scan을 사용한다. 참조 Gradle 의존성을 확인했고 실행 서버 모듈을 이 테스트의 설정 출처로 사용하지 않는다.
6. 선택한 네 테스트에 대한 `--dry-run`에서 `now-cm-gen:test`가 포함되지 않음을 확인한 뒤 실행했다.
7. Hibernate/커넥션 로그와 각 테스트의 삭제 전 assertion 모두 `jdbc:h2:mem:cms_board_task87` 연결을 확인했다.
8. 실행 서버 재시작·배포·운영 DB 접근·데이터 보정·새 의존성 설치는 수행하지 않았다.

참고: 테스트 설정을 위해 Spring Boot 4.1.0 공식 문서의 testing/external-config 자료를 Context7으로 확인했다. 실제 프로젝트는 Spring Boot 4.1.1이며 이 결과를 더 최신 버전 전체 동작의 증거로 확대하지 않는다.

## 7. 실행 명령과 결과

### 7.1 기준 Java 테스트

아래 명령을 먼저 `--dry-run`으로 확인하고 같은 대상에 대해 실제 테스트를 실행했다.

```bash
./gradlew :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.util.CmsBoardPathTest :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest :now-cms:now-cms-persistence-jpa:test --tests com.nowone.cms.persistence.jpa.CmsBoardPersistenceTest :now-cms:now-cms-graphql-service-default-controller:test --tests com.nowone.cms.graphql.controller.CmsBoardGqlControllerTest --console=plain
```

| 테스트 | 건수 | 실패/오류/skip | 증거 |
| --- | ---: | --- | --- |
| CmsBoardPathTest | 28 | 0/0/0 | `now-cms/now-cms-cmm/build/test-results/test/TEST-com.nowone.cms.cmm.util.CmsBoardPathTest.xml` |
| DefaultCmsBoardServiceTest | 34 | 0/0/0 | `now-cms/now-cms-service-default/build/test-results/test/TEST-com.nowone.cms.service.impl.DefaultCmsBoardServiceTest.xml` |
| CmsBoardPersistenceTest | 21 | 0/0/0 | `now-cms/now-cms-persistence-jpa/build/test-results/test/TEST-com.nowone.cms.persistence.jpa.CmsBoardPersistenceTest.xml` |
| CmsBoardGqlControllerTest | 18 | 0/0/0 | `now-cms/now-cms-graphql-service-default-controller/build/test-results/test/TEST-com.nowone.cms.graphql.controller.CmsBoardGqlControllerTest.xml` |
| 합계 | **101** | **0/0/0** | 실행 결과 `BUILD SUCCESSFUL` |

- 실제 테스트는 2026-10-27 11:23 KST에 실행되었다. 네 대상 test task가 실행되었으며 단순 이전 캐시 결과를 읽은 것이 아니다.
- Gradle native access, ModelMapper Unsafe, JVM class sharing, Gradle 차기 버전 관련 경고가 있었다. 테스트 실패는 아니며 범위 밖 의존성 업그레이드는 하지 않았다.

### 7.2 화면 계약 기준 테스트

```bash
node --test scripts/test-cms-page.cjs
```

- **8건 통과**, 실패·skip 없음.
- 이 결과는 화면 모듈의 기존 Node 계약 테스트이며 실제 브라우저·Tree 이동/재정렬 검수는 아니다.

### 7.3 그래프·변경 검사

- 코드 탐색 전 scoped graphify query 실행.
- 테스트 코드 변경 후 `graphify update .`를 실행했다. 첫 실행은 AST 추출 후 120초 제한으로 중단되어, 제한을 600초로 늘려 재실행했고 완료했다. 66,189 nodes·121,152 edges·5,601 communities로 `graph.json`과 `GRAPH_REPORT.md`가 갱신되었다.
- 추출기에서 label 누락 등 225개 경고가 있었고, 5,000 nodes 제한 때문에 HTML 생성은 생략되었다. 이를 소스/테스트 오류로 간주하거나 그래프가 완전하다고 주장하지 않는다. 그래프 자체 정비는 범위 밖이다.
- `git diff --check` 통과. 미추적 보고서/계획 문서의 후행 공백·개행도 별도 검사해 통과했다. 소스·문서 외 사용자 변경은 보존한다.

## 8. 기존 테스트의 한계와 후속 필수 증거

| 미입증 사항 | 현행 증거의 한계 | 담당 단계 |
| --- | --- | --- |
| 루트 이동 후 실제 부모 null | 서비스 테스트는 repository.edit을 그대로 반환하는 Mock 사용 | Stage 2 flush/clear/재조회 |
| 자손 실제 조회·갱신 | 서비스 Mock은 후행 `/` prefix를 허용하지만 실제 JPA 경계 query와 차이 있음 | Stage 2/3 실제 자손 데이터 |
| 회사별 루트 순서 격리 | 공통 Tree 순서 계약이 아직 Board에 적용되지 않음 | Stage 2/3 두 회사 다중 루트 |
| 전체 트랜잭션 롤백 | 기존 JPA 테스트는 실제 서비스의 구조 변경 흐름을 구성하지 않음 | Stage 3 서비스+JPA 통합 |
| REST Tree/Boolean/Long 왕복 | REST Adapter는 DTO 응답을 가정하지만 서버 메서드는 Boolean/Long 반환 | Stage 4 실제 HTTP 직렬화 경계 |
| GraphQL Long scalar와 Integer DTO | 기존 컨트롤러 테스트는 직접 메서드 호출·Mock 위임 | Stage 4 schema 기반 실행 |
| 로그인 회사의 모든 변경 권한 | 현재 대상 테스트만으로 공통 CRUD 진입점 전체 안전성은 입증 안 됨 | Stage 4 기존/신규 operation 검사 |
| Board 상태 비전파·감사/이벤트 전체 회귀 | 기본 단건 결과 테스트만으로 호출 횟수·자손 상태·actor 보존 전체를 입증 못함 | Stage 3 추가 검증 |
| 기존 실제 데이터 유효성 | 격리 테스트 데이터만 사용, 실데이터 점검/보정 미실행 | Stage 5 점검·보정 방안 및 필요 시 승인 |
| 실화면 이동·정렬·연결/해제 | Node는 정적/가상 환경 검증 | Stage 5 실제 환경 검수 |

## 9. 승인 요청과 다음 단계

- Stage 1 보고 후 작업지시자의 별도 `승인`을 받아 결과와 §5의 최소 계약을 기준으로 Stage 2를 진행한다. 그래프 갱신 완료 결과도 위에 반영했다. 커밋은 별도 승인 전이므로 실행하지 않았다.
- 다음 Stage 2 범위는 DTO/Input 공통 Tree 상속, 명시적 타입 변환, 회사 범위 Repository/JPA 구조 쓰기, 필수 구현체 동기화 및 저장 검증이다.
- Stage 2 결과 승인과 Stage 3 착수 승인은 별도로 받는다.
- 커밋은 아직 하지 않았다. 승인 시 테스트 변경·계획 문서·본 단계 보고서·#87 todos 갱신만 명시적으로 stage하는 범위를 제시한다. 기존 scratch 자료 및 다른 타스크 변경을 일괄 포함하지 않는다.
